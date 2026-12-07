package com.zghonnyk.plateau.ui.state.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zghonnyk.domain.DryingConfig
import com.zghonnyk.domain.PlantFacts
import com.zghonnyk.domain.PlantFilter
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.state.Cmd
import com.zghonnyk.domain.state.DEFAULT_SORT
import com.zghonnyk.domain.state.INITIAL_MODEL
import com.zghonnyk.domain.state.Model
import com.zghonnyk.domain.state.Msg
import com.zghonnyk.domain.state.PendingDelete
import com.zghonnyk.domain.state.PlantIntent
import com.zghonnyk.domain.state.PlantSort
import com.zghonnyk.domain.state.PlantState
import com.zghonnyk.domain.state.currentFilter
import com.zghonnyk.domain.state.currentSort
import com.zghonnyk.domain.state.step
import com.zghonnyk.plateau.PlateauApplication
import com.zghonnyk.plateau.feature.main.ui.components.toUi
import com.zghonnyk.plateau.feature.main.ui.extentions.toClipboardText
import com.zghonnyk.plateau.feature.main.ui.state.PlantUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private fun PlantState.observationKey(): Pair<PlantSort, PlantFilter> =
    (this as? PlantState.Active)?.let { it.currentSort to it.currentFilter }
        ?: (DEFAULT_SORT to PlantFilter.EMPTY)

private fun PlantState.searchQuery(): String =
    (this as? PlantState.Overview)?.searchQuery.orEmpty().trim()

@OptIn(ExperimentalCoroutinesApi::class)
class PlantsViewModel(
    private val effects: PlantEffects,
    private val config: DryingConfig,
    private val clock: () -> Instant,
) : ViewModel() {

    private val msgs = Channel<Msg>(Channel.UNLIMITED)

    private val _uiEffects = Channel<PlantEffect>(Channel.BUFFERED)
    val uiEffects = _uiEffects.receiveAsFlow()

    init {
        effects.attach(
            scope = viewModelScope,
            dispatch = ::handleIntent,
            emitEffect = { _uiEffects.trySend(it) },
        )
    }

    private val model: StateFlow<Model> = msgs
        .receiveAsFlow()
        .runningFold(Pair<Model, Cmd>(INITIAL_MODEL, Cmd.None)) { (m, _), msg ->
            step(m, msg, clock())
        }
        .onEach { (_, cmd) -> run(cmd) }
        .map { (m, _) -> m }
        .stateIn(viewModelScope, SharingStarted.Eagerly, INITIAL_MODEL)

    val uiState: StateFlow<PlantState> = model
        .map { it.state }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlantState.DBUninitialized)

    val ready: StateFlow<Boolean> = uiState
        .map { it !is PlantState.DBUninitialized }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val pendingDeletes: StateFlow<List<PendingDelete>> = model
        .map { it.pending }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val plantsFlow = uiState
        .map { it.observationKey() }
        .distinctUntilChanged()
        .flatMapLatest { (sort, filter) -> effects.observePlants(sort, filter) }
        .shareIn(viewModelScope, SharingStarted.Eagerly, replay = 1)
    val uiPlants: StateFlow<Map<PlantId, PlantUi>> = combine(
        plantsFlow,
        model.map { it.refreshes }.distinctUntilChanged(),
    ) { facts, _ -> toUiMap(facts, clock().truncatedTo(ChronoUnit.MINUTES)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    init {
        plantsFlow
            .onEach { send(Msg.Plants(it)) }
            .launchIn(viewModelScope)

        uiState
            .map { it.searchQuery() }
            .distinctUntilChanged()
            .flatMapLatest { effects.observeSearchPlantIds(it) }
            .onEach { send(Msg.Matched(it)) }
            .launchIn(viewModelScope)
    }

    fun handleIntent(intent: PlantIntent) = send(Msg.Ui(intent))

    private fun send(msg: Msg) {
        msgs.trySend(msg)
    }

    private fun toUiMap(facts: List<PlantFacts>, now: Instant): Map<PlantId, PlantUi> =
        facts.associate { it.id to it.toUi(now, config.epsilon, ZoneId.systemDefault(), config) }
    private fun run(cmd: Cmd) = when (cmd) {
        is Cmd.CopyMonth -> copyMonth(cmd)
        else -> effects.execute(cmd)
    }

    private fun copyMonth(cmd: Cmd.CopyMonth) {
        uiPlants.value[cmd.plantId]
            ?.records?.find { it.month == cmd.month }
            ?.let { effects.copyToClipboard(it.monthNameAndYearTitle, it.toClipboardText()) }
    }
    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PlateauApplication
                val config = DryingConfig()
                PlantsViewModel(
                    effects = PlantEffectsImpl(
                        database = app.container.database,
                        deps = app.container.plantDeps,
                        config = config,
                    ),
                    config = config,
                    clock = Instant::now,
                )
            }
        }
    }
}