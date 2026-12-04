package com.zghonnyk.plateau.ui.state.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zghonnyk.domain.DryingConfig
import com.zghonnyk.domain.PlantFilter
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.state.Cmd
import com.zghonnyk.domain.state.DEFAULT_SORT
import com.zghonnyk.domain.state.PendingDelete
import com.zghonnyk.domain.state.PlantIntent
import com.zghonnyk.domain.state.PlantState
import com.zghonnyk.domain.state.applyPlants
import com.zghonnyk.domain.state.currentFilter
import com.zghonnyk.domain.state.currentSort
import com.zghonnyk.domain.state.update
import com.zghonnyk.domain.state.updateDeletions
import com.zghonnyk.plateau.PlateauApplication
import com.zghonnyk.plateau.feature.main.ui.components.toUi
import com.zghonnyk.plateau.feature.main.ui.extentions.toClipboardText
import com.zghonnyk.plateau.feature.main.ui.state.PlantUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.Instant.now
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalCoroutinesApi::class)
class PlantsViewModel(
    private val effects: PlantEffects,
    initialNow: Instant,
) : ViewModel() {
    private val _now = MutableStateFlow(initialNow)
    private val _uiState = MutableStateFlow<PlantState>(PlantState.DBUninitialized)
    val uiState: StateFlow<PlantState> = _uiState.asStateFlow()

    private val _uiPlants = MutableStateFlow<Map<PlantId, PlantUi>>(emptyMap())
    val uiPlants: StateFlow<Map<PlantId, PlantUi>> = _uiPlants.asStateFlow()

    sealed interface UiText {
        data class DynamicString(val value: String) : UiText
        data class Resource(
            val resId: Int, val args: List<Any> = emptyList()
        ) : UiText

        fun asString(context: android.content.Context): String = when (this) {
            is DynamicString -> value
            is Resource -> context.getString(resId, *args.toTypedArray())
        }
    }

    sealed interface PlantEffect {
        data class ShowMessage(val text: UiText) : PlantEffect
        data class CopyToClipboard(val label: String, val text: String) : PlantEffect
        data class OpenOrSharePdf(val uri: Uri) : PlantEffect
    }

    private val _uiEffects = Channel<PlantEffect>(Channel.BUFFERED)
    val uiEffects = _uiEffects.receiveAsFlow()

    fun onIntent(intent: PlantIntent, now: Instant) {
        _now.value = now.truncatedTo(ChronoUnit.MINUTES)
        handleIntent(intent)
    }

    private val _pendingDeletes = MutableStateFlow<List<PendingDelete>>(emptyList())
    val pendingDeletes: StateFlow<List<PendingDelete>> = _pendingDeletes.asStateFlow()

    fun handleIntent(intent: PlantIntent) =
        if (intent is PlantIntent.Overview.Deletion) dispatchDeletion(intent) else dispatch(intent)

    private fun dispatchDeletion(intent: PlantIntent.Overview.Deletion) {
        val (pending, cmd) = updateDeletions(_pendingDeletes.value, intent, now().toEpochMilli())
        _pendingDeletes.value = pending
        run(cmd)
    }

    init {
        effects.attach(
            scope = viewModelScope,
            dispatch = ::handleIntent,
            emitEffect = { _uiEffects.trySend(it) }
        )

        val plantsFlow = _uiState
            .map { state ->
                val active = state as? PlantState.Active
                (active?.currentSort ?: DEFAULT_SORT) to (active?.currentFilter ?: PlantFilter.EMPTY)
            }
            .distinctUntilChanged()
            .flatMapLatest { (sort, filter) -> effects.observePlants(sort, filter) }
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)


        viewModelScope.launch {
            plantsFlow.collect { facts ->
                _uiState.update { current -> applyPlants(current, facts) }
            }
        }
        viewModelScope.launch {
            val config = DryingConfig()
            val zoneId = ZoneId.systemDefault()
            combine(plantsFlow, _now) { facts, now ->
                facts.associate { it.id to it.toUi(now, config.epsilon, zoneId, config) }
            }.collect { _uiPlants.value = it }
        }
        viewModelScope.launch {
            _uiState
                .map { (it as? PlantState.Overview)?.searchQuery.orEmpty().trim() }
                .distinctUntilChanged()
                .flatMapLatest { query -> effects.observeSearchPlantIds(query) }
                .collect { ids ->
                    _uiState.update { state ->
                        if (state is PlantState.Overview) state.copy(matchedIds = ids) else state
                    }
                }
        }
        viewModelScope.launch {
            _uiState
                .map { state: PlantState ->
                    val active = state as? PlantState.Active
                    val speciesScreen = generateSequence<PlantState.Active>(active) { it.parent }
                        .filterIsInstance<PlantState.Species>()
                        .firstOrNull()
                    speciesScreen?.let { Triple(it.sort, it.filter, it.searchQuery) }
                }
                .distinctUntilChanged()
                .collect { params ->
                    if (params != null) {
                        val (sort, filter, query) = params
                        effects.loadFilteredSpecies(
                            Cmd.LoadFilteredSpecies(
                                sort = sort,
                                filter = filter,
                                query = query,
                            )
                        )
                    }
                }
        }
    }

    private fun dispatch(intent: PlantIntent) {
        val s = _uiState.value as? PlantState.Active ?: return
        val (next, cmd) = update(s, intent, now())
        _uiState.value = next
        run(cmd)
    }

    private fun run(cmd: Cmd) =
        when (cmd) {
            Cmd.None -> Unit
            is Cmd.ExportCsv -> effects.exportCsv(cmd)
            is Cmd.ImportCsv -> effects.importCsv(cmd)
            is Cmd.SavePruning -> effects.savePruning(cmd)
            is Cmd.SaveRepotting -> effects.saveRepotting(cmd)
            is Cmd.SaveMeasurement -> effects.saveMeasurement(cmd)
            is Cmd.SaveWatering -> effects.saveWatering(cmd)
            is Cmd.SavePlant -> effects.savePlant(cmd)
            is Cmd.CopyPhoto -> effects.copyPhoto(cmd)
            is Cmd.DeletePhoto -> effects.deletePhoto(cmd)
            is Cmd.UpdatePlant -> effects.updatePlant(cmd)
            is Cmd.UpdateMeasurement -> effects.updateMeasurement(cmd)
            is Cmd.UpdateWatering -> effects.updateWatering(cmd)
            is Cmd.DeleteMeasurement -> effects.deleteMeasurement(cmd)
            is Cmd.DeleteWatering -> effects.deleteWatering(cmd)
            is Cmd.CopyMonth -> uiPlants.value[cmd.plantId]
                ?.records?.find { it.month == cmd.month }
                ?.let { effects.copyToClipboard(it.monthNameAndYearTitle, it.toClipboardText()) }
            is Cmd.StartDeleteTimer -> effects.startDeleteTimer(cmd)
            is Cmd.CancelDeleteTimer -> effects.cancelDeleteTimer(cmd)
            is Cmd.DeletePlant -> effects.deletePlant(cmd)

            is Cmd.CopyPlantPhoto -> effects.copyPlantPhoto(cmd)
            is Cmd.SavePlantPhoto -> effects.savePlantPhoto(cmd)
            is Cmd.LoadEditingSpecies -> effects.loadEditingSpecies(
                cmd
            )
            is Cmd.LoadCreatingSpecies -> effects.loadCreatingSpecies(cmd)
            is Cmd.LoadFilterSpecies -> effects.loadFilterSpecies(cmd)
            is Cmd.LoadSpecies -> effects.loadSpecies(cmd)
            is Cmd.LoadFilteredSpecies -> effects.loadFilteredSpecies(cmd)
            is Cmd.DeleteSpecies -> effects.deleteSpecies(cmd)
            is Cmd.InsertSpecies -> effects.insertSpecies(cmd)
            is Cmd.UpdateSpecies -> effects.updateSpecies(cmd)
            is Cmd.LoadStats -> effects.loadStats(cmd)
            is Cmd.GeneratePlantPdfReport -> effects.savePdf(cmd)
        }


    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PlateauApplication
                PlantsViewModel(
                    effects = PlantEffectsImpl(
                        database = app.container.database,
                        deps = app.container.plantDeps,
                    ),
                    initialNow = now(),
                )
            }
        }
    }
}