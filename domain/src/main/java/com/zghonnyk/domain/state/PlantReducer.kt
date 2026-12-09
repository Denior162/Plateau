package com.zghonnyk.domain.state

import com.zghonnyk.domain.AddPlantForm
import com.zghonnyk.domain.Either
import com.zghonnyk.domain.FilterDateField
import com.zghonnyk.domain.MeasurementId
import com.zghonnyk.domain.PlantFacts
import com.zghonnyk.domain.PlantFilter
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.SpeciesFilter
import com.zghonnyk.domain.SpeciesSelection
import com.zghonnyk.domain.flatMap
import com.zghonnyk.domain.fold
import com.zghonnyk.domain.map
import com.zghonnyk.domain.state.Cmd.CopyPhoto
import com.zghonnyk.domain.state.Cmd.CopyPlantPhoto
import com.zghonnyk.domain.state.Cmd.DeleteMeasurement
import com.zghonnyk.domain.state.Cmd.DeleteSpecies
import com.zghonnyk.domain.state.Cmd.DeleteWatering
import com.zghonnyk.domain.state.Cmd.ExportCsv
import com.zghonnyk.domain.state.Cmd.GenerateName
import com.zghonnyk.domain.state.Cmd.ImportCsv
import com.zghonnyk.domain.state.Cmd.InsertSpecies
import com.zghonnyk.domain.state.Cmd.LoadFilteredSpecies
import com.zghonnyk.domain.state.Cmd.SavePlant
import com.zghonnyk.domain.state.Cmd.SavePlantPhoto
import com.zghonnyk.domain.state.Cmd.UpdateSpecies
import com.zghonnyk.domain.state.PlantState.Creating
import com.zghonnyk.domain.state.PlantState.CreatingSpecies
import com.zghonnyk.domain.state.PlantState.Details.History
import com.zghonnyk.domain.state.PlantState.Details.HistoryMeas
import com.zghonnyk.domain.state.PlantState.Details.HistoryWaters
import com.zghonnyk.domain.state.PlantState.Details.Plant
import com.zghonnyk.domain.state.PlantState.EditingName
import com.zghonnyk.domain.state.PlantState.EditingSpecies
import com.zghonnyk.domain.state.PlantState.FilteringPlants
import com.zghonnyk.domain.state.PlantState.FilteringSpecies
import com.zghonnyk.domain.state.PlantState.Overview
import com.zghonnyk.domain.state.PlantState.PlantModal.AddMeasurement
import com.zghonnyk.domain.state.PlantState.PlantModal.EditMeasurement
import com.zghonnyk.domain.state.PlantState.PlantModal.EditPlant
import com.zghonnyk.domain.state.PlantState.PlantModal.HistoryModal
import com.zghonnyk.domain.state.PlantState.PlantModal.HistoryModal.EditWatering
import com.zghonnyk.domain.state.PlantState.PlantModal.LogWatering
import com.zghonnyk.domain.state.PlantState.PlantModal.Pruning
import com.zghonnyk.domain.state.PlantState.PlantModal.Repotting
import com.zghonnyk.domain.state.PlantState.Species
import com.zghonnyk.domain.toEither
import com.zghonnyk.vector_zipper.VectorZipper
import java.time.Instant
import java.time.YearMonth
import com.zghonnyk.domain.state.PlantIntent as I
import com.zghonnyk.domain.state.PlantState as S

const val DELETE_DELAY_MS = 10_000L

private val VALID_SPECIES_NAME = Regex("^[A-Za-z][A-Za-z .'-]*$")
private val VALID_FAMILY_NAME = Regex("^[A-Za-z]+$")
private fun sanitizeValidatedLatin(
    rawName: String,
    rawFamily: String,
): Pair<String, String?>? {
    val cleanName = rawName.trim().replace(Regex("\\s{2,}"), " ")
    val cleanFamily = rawFamily.trim().ifBlank { null }
    if (!VALID_SPECIES_NAME.matches(cleanName)) return null
    if (cleanFamily != null && !VALID_FAMILY_NAME.matches(cleanFamily)) return null
    return cleanName to cleanFamily
}

val S.Active.currentSort: PlantSort
    get() = when (this) {
        is Overview -> sort
        else -> parent?.currentSort ?: DEFAULT_SORT
    }

val S.Active.currentFilter: PlantFilter
    get() = when (this) {
        is Overview -> filter
        is S.Modal -> parent.currentFilter
        else -> PlantFilter.EMPTY
    }

val DEFAULT_SORT: PlantSort = PlantSort.ByLastWeighed(SortDirection.Desc)

private fun just(state: S.Active): Next = Next(state, Cmd.None)

private infix fun S.Active.emit(cmd: Cmd): Next = Next(this, cmd)

private inline fun <reified T : S.Active> on(state: S.Active, f: (T) -> Next): Next =
    if (state is T) f(state) else just(state)

private inline fun onPlant(state: S.Active, f: (Plant) -> S.Active): Next =
    on<Plant>(state) { just(f(it)) }

private inline fun onHistory(state: S.Active, f: (History) -> S.Active): Next =
    on<History>(state) { just(f(it)) }

private inline fun onPlantOf(state: S.Active, id: PlantId, f: (Plant) -> S.Active): Next =
    on<Plant>(state) { p -> just(if (p.focus.id == id) f(p) else p) }

private fun <T> List<T>.indexOfFirstOrNull(predicate: (T) -> Boolean): Int? =
    indexOfFirst(predicate).takeIf { it >= 0 }

private fun Instant?.epochMsOr(now: Instant): Long = (this ?: now).toEpochMilli()

private fun deletePhoto(path: String?): Cmd = path?.let(Cmd::DeletePhoto) ?: Cmd.None

val S.Active.canGoBack: Boolean get() = this !is Overview

fun update(state: S.Active, intent: I, now: Instant): Next = when (intent) {
    I.Back -> just(state.parent ?: state)
    I.Refresh -> just(state)
    is I.ExportCsv -> state emit ExportCsv(intent.uri)
    is I.ImportCsv -> state emit ImportCsv(intent.uri)
    is I.Loaded -> onLoaded(state, intent)
    is I.Pruning -> updatePruning(state, intent, now)
    is I.Repotting -> updateRepotting(state, intent, now)
    is I.AddingMeasurement -> updateAddingMeasurement(state, intent, now)
    is I.Creating -> updateCreating(state, intent, now)
    is I.LoggingWatering -> updateLoggingWatering(state, intent, now)
    is I.EditingPlant -> updateEditingPlant(state, intent)
    is I.EditingName -> updateEditingName(state, intent)
    is I.EditingMeasurement -> updateEditingMeasurement(state, intent)
    is I.EditingWatering -> updateEditingWatering(state, intent)
    is I.Overview -> updateOverview(state, intent)
    is I.Details -> updateDetails(state, intent)
    is I.Filter -> updateFilter(state, intent)
    is I.SpeciesIntent -> updateSpecies(state, intent)
    is I.Stats.StatsLoaded -> updateStats(state, intent)
}

private fun updateStats(
    state: S.Active,
    intent: I.Stats.StatsLoaded,
): Next = on<S.Stats>(state) { s ->
    just(s.copy(statistics = intent.statistics))
}

private fun updateSpecies(state: S.Active, i: I.SpeciesIntent): Next = when (i) {
    is I.SpeciesIntent.ChangeSearch -> on<Species>(state) { s ->
        val updated = s.copy(
            searchQuery = i.query,
            matchedIds = if (i.query.isBlank()) emptySet() else s.matchedIds,
        )
        updated emit LoadFilteredSpecies(
            sort = updated.sort,
            filter = updated.filter,
            query = updated.searchQuery,
        )
    }

    is I.SpeciesIntent.ChangeSort -> on<Species>(state) { s ->
        val updated = s.copy(sort = i.sort)
        updated emit LoadFilteredSpecies(
            sort = updated.sort,
            filter = updated.filter,
            query = updated.searchQuery,
        )
    }

    I.SpeciesIntent.ApplyFilter -> on<FilteringSpecies>(state) { s ->
        val updatedParent = s.parent.copy(filter = s.draft)
        updatedParent emit LoadFilteredSpecies(
            sort = updatedParent.sort,
            filter = updatedParent.filter,
            query = updatedParent.searchQuery,
        )
    }

    I.SpeciesIntent.OpenFilter -> on<Species>(state) { s ->
        just(FilteringSpecies(parent = s, draft = s.filter))
    }

    is I.SpeciesIntent.TogglePotType -> on<FilteringSpecies>(state) { s ->
        just(s.copy(draft = s.draft.togglePotType(i.potType)))
    }

    is I.SpeciesIntent.ToggleWateringMethod -> on<FilteringSpecies>(state) { s ->
        just(s.copy(draft = s.draft.toggleWateringMethod(i.method)))
    }

    is I.SpeciesIntent.ChangeMinInterval -> on<FilteringSpecies>(state) { s ->
        just(s.copy(draft = s.draft.copy(minIntervalDays = i.value)))
    }

    is I.SpeciesIntent.ChangeMaxInterval -> on<FilteringSpecies>(state) { s ->
        just(s.copy(draft = s.draft.copy(maxIntervalDays = i.value)))
    }

    I.SpeciesIntent.ClearFilter -> on<FilteringSpecies>(state) { s ->
        val updatedParent = s.parent.copy(filter = SpeciesFilter.EMPTY)
        updatedParent emit LoadFilteredSpecies(
            sort = updatedParent.sort,
            filter = updatedParent.filter,
            query = updatedParent.searchQuery,
        )
    }

    is I.SpeciesIntent.MatchedIdsLoaded -> on<Species>(state) { s ->
        just(s.copy(matchedIds = i.ids))
    }

    I.SpeciesIntent.OpenCreate -> on<Species>(state) { s ->
        just(
            CreatingSpecies(
                parent = s,
                nameInput = "",
                familyInput = "",
                commonNameInput = "",
                selectedSoilId = null,
                targetPotTypeInput = null,
                wateringMethodInput = null,
                maxIntervalDaysInput = "",
                originInput = "user",
                sourceInput = "",
            )
        )
    }

    is I.SpeciesIntent.OpenEdit -> on<Species>(state) { s ->
        just(
            EditingSpecies(
                parent = s,
                speciesId = i.species.id,
                nameInput = i.species.name,
                familyInput = i.species.family.orEmpty(),
                commonNameInput = i.species.commonName.orEmpty(),
                selectedSoilId = i.species.soilId,
                targetPotTypeInput = i.species.targetPotType,
                wateringMethodInput = i.species.wateringMethod,
                maxIntervalDaysInput = i.species.maxIntervalDays?.toString().orEmpty(),
                originInput = i.species.origin,
                sourceInput = i.species.source.orEmpty(),
            )
        )
    }

    I.SpeciesIntent.DismissEditor -> when (state) {
        is CreatingSpecies -> just(state.parent)
        is EditingSpecies -> just(state.parent)
        else -> just(state)
    }

    is I.SpeciesIntent.ChangeName -> when (state) {
        is CreatingSpecies -> just(state.copy(nameInput = i.value))
        is EditingSpecies -> just(state.copy(nameInput = i.value))
        else -> just(state)
    }

    is I.SpeciesIntent.ChangeFamily -> when (state) {
        is CreatingSpecies -> just(state.copy(familyInput = i.value))
        is EditingSpecies -> just(state.copy(familyInput = i.value))
        else -> just(state)
    }

    is I.SpeciesIntent.ChangeCommonName -> when (state) {
        is CreatingSpecies -> just(state.copy(commonNameInput = i.value))
        is EditingSpecies -> just(state.copy(commonNameInput = i.value))
        else -> just(state)
    }

    is I.SpeciesIntent.ChangeTargetPotType -> when (state) {
        is CreatingSpecies -> just(state.copy(targetPotTypeInput = i.value))
        is EditingSpecies -> just(state.copy(targetPotTypeInput = i.value))
        else -> just(state)
    }

    is I.SpeciesIntent.ChangeWateringMethod -> when (state) {
        is CreatingSpecies -> just(state.copy(wateringMethodInput = i.value))
        is EditingSpecies -> just(state.copy(wateringMethodInput = i.value))
        else -> just(state)
    }

    is I.SpeciesIntent.ChangeMaxIntervalDays -> when (state) {
        is CreatingSpecies -> just(state.copy(maxIntervalDaysInput = i.value))
        is EditingSpecies -> just(state.copy(maxIntervalDaysInput = i.value))
        else -> just(state)
    }

    is I.SpeciesIntent.ChangeOrigin -> when (state) {
        is CreatingSpecies -> just(state.copy(originInput = i.value))
        is EditingSpecies -> just(state.copy(originInput = i.value))
        else -> just(state)
    }

    is I.SpeciesIntent.ChangeSource -> when (state) {
        is CreatingSpecies -> just(state.copy(sourceInput = i.value))
        is EditingSpecies -> just(state.copy(sourceInput = i.value))
        else -> just(state)
    }

    I.SpeciesIntent.SaveEditor -> when (state) {
        is CreatingSpecies -> sanitizeValidatedLatin(
            state.nameInput,
            state.familyInput
        )?.let { (cleanName, cleanFamily) ->
                state.parent emit InsertSpecies(
                    name = cleanName,
                    family = cleanFamily,
                    commonName = state.commonNameInput.trim().ifBlank { null },
                    soilId = state.selectedSoilId,
                    targetPotType = state.targetPotTypeInput,
                    wateringMethod = state.wateringMethodInput,
                    maxIntervalDays = state.maxIntervalDaysInput.toLongOrNull(),
                    origin = state.originInput.trim(),
                    source = state.sourceInput.trim().ifBlank { null },
                    sort = state.parent.sort,
                    filter = state.parent.filter,
                    query = state.parent.searchQuery,
                )
            } ?: just(state)

        is EditingSpecies -> sanitizeValidatedLatin(
            state.nameInput,
            state.familyInput
        )?.let { (cleanName, cleanFamily) ->
                state.parent emit UpdateSpecies(
                    id = state.speciesId,
                    name = cleanName,
                    family = cleanFamily,
                    commonName = state.commonNameInput.trim().ifBlank { null },
                    soilId = state.selectedSoilId,
                    targetPotType = state.targetPotTypeInput,
                    wateringMethod = state.wateringMethodInput,
                    maxIntervalDays = state.maxIntervalDaysInput.toLongOrNull(),
                    origin = state.originInput.trim(),
                    source = state.sourceInput.trim().ifBlank { null },
                    sort = state.parent.sort,
                    filter = state.parent.filter,
                    query = state.parent.searchQuery,
                )
            } ?: just(state)

        else -> just(state)
    }

    is I.SpeciesIntent.DeleteSpecies -> on<Species>(state) { s ->
        s emit DeleteSpecies(
            id = i.id,
            sort = s.sort,
            filter = s.filter,
            query = s.searchQuery,
        )
    }

    is I.SpeciesIntent.ChangeSoilId -> when (state) {
        is CreatingSpecies -> just(state.copy(selectedSoilId = i.value))
        is EditingSpecies -> just(state.copy(selectedSoilId = i.value))
        else -> just(state)
    }
}

private fun SpeciesFilter.togglePotType(potType: String): SpeciesFilter =
    copy(potTypes = if (potType in potTypes) potTypes - potType else potTypes + potType)

private fun SpeciesFilter.toggleWateringMethod(method: String): SpeciesFilter = copy(
    wateringMethods = if (method in wateringMethods) wateringMethods - method
    else wateringMethods + method,
)

data class PendingDelete(val plantId: PlantId, val deadlineMs: Long)
data class DeletionNext(val pending: List<PendingDelete>, val cmd: Cmd)

private fun List<PendingDelete>.isPending(id: PlantId): Boolean = any { it.plantId == id }

private fun resolveDeletion(pending: List<PendingDelete>, id: PlantId, cmd: Cmd): DeletionNext =
    if (pending.isPending(id)) DeletionNext(pending.filterNot { it.plantId == id }, cmd)
    else DeletionNext(pending, Cmd.None)

fun updateDeletions(
    pending: List<PendingDelete>,
    intent: I.Overview.Deletion,
    nowMs: Long,
): DeletionNext = when (intent) {
    is I.Overview.Deletion.Request -> if (pending.isPending(intent.plantId)) DeletionNext(
        pending, Cmd.None
    )
    else DeletionNext(
        pending + PendingDelete(intent.plantId, nowMs + DELETE_DELAY_MS),
        Cmd.StartDeleteTimer(intent.plantId, DELETE_DELAY_MS),
    )

    is I.Overview.Deletion.Undo -> resolveDeletion(
        pending, intent.plantId, Cmd.CancelDeleteTimer(intent.plantId)
    )

    is I.Overview.Deletion.Commit -> resolveDeletion(
        pending, intent.plantId, Cmd.DeletePlant(intent.plantId)
    )
}

private fun updateOverview(state: S.Active, i: I.Overview): Next = on<Overview>(state) { s ->
    when (i) {
        I.Overview.OpenAddPlant -> Creating(
            parent = s, form = AddPlantForm.empty(), speciesList = emptyList()
        ) emit Cmd.LoadCreatingSpecies

        is I.Overview.SelectPlant -> just(s.plants.indexOfFirstOrNull { it.id == i.plantId }
            ?.let { Plant(VectorZipper(it, s.plants), sort = s.sort) } ?: s)

        is I.Overview.ChangeSort -> just(s.copy(sort = i.sort))

        is I.Overview.StartEditingPlantName -> s.plants.find { it.id == i.plantId }?.let { plant ->
            EditingName(
                parent = s,
                plantId = plant.id,
                nameInput = plant.name,
                selectedSpeciesId = plant.speciesId,
                isDropdownExpanded = false,
                speciesList = emptyList(),
            ) emit Cmd.LoadEditingSpecies
        } ?: just(s)

        is I.Overview.AddPhoto -> s emit CopyPlantPhoto(i.plantId, i.uri)
        is I.Overview.PhotoCopied -> s emit SavePlantPhoto(i.plantId, i.relativePath)
        is I.Overview.Deletion -> just(s)
        is I.Overview.ChangeSearch -> just(
            s.copy(
                searchQuery = i.query,
                matchedIds = if (i.query.isBlank()) emptySet() else s.matchedIds,
            )
        )

        I.Overview.OpenFilter -> FilteringPlants(
            parent = s,
            draft = s.filter,
            speciesList = emptyList(),
            activeDatePicker = null,
        ) emit Cmd.LoadFilterSpecies

        I.Overview.OpenSpecies -> Species(
            parent = s,
            species = emptyList(),
            soilTypes = emptyList(),
            sort = SpeciesSort.NAME_ASC,
            filter = SpeciesFilter.EMPTY,
            searchQuery = "",
            matchedIds = emptySet(),
        ).let { it emit LoadFilteredSpecies(it.sort, it.filter, it.searchQuery) }

        I.Overview.OpenStats -> S.Stats(
            parent = s,
            statistics = null,
        ) emit Cmd.LoadStats
    }
}

private fun editMeasurement(
    parent: History,
    i: I.Details.StartEditingMeasurement,
): S.Active = HistoryModal.EditMeasurement(
    parent = parent,
    measurementId = i.id,
    weightInput = i.currentWeightString,
    originalTimestamp = i.timestamp,
    timestamp = i.timestamp,
    isDateTimePickerOpen = false,
)

private fun updateDetails(state: S.Active, i: I.Details): Next = when (i) {
    is I.Details.DeleteMeasurement -> state emit DeleteMeasurement(i.id)
    is I.Details.DeleteWatering -> state emit DeleteWatering(i.id)
    is I.Details.CopyMonth -> copyMonth(state, i.month)

    I.Details.GoLeft -> onPlant(state) { it.copy(zipper = it.zipper.goBack()) }
    I.Details.GoRight -> onPlant(state) { it.copy(zipper = it.zipper.goForward()) }
    is I.Details.GoTo -> onPlant(state) { it.copy(zipper = it.zipper.goTo(i.index)) }

    I.Details.OpenAddMeasurement -> onPlant(state) {
        AddMeasurement(parent = it, customTimestamp = null, isDateTimePickerOpen = false)
    }

    I.Details.OpenWateringDialog -> onPlant(state) {
        LogWatering(parent = it, customTimestamp = null, isDateTimePickerOpen = false)
    }

    I.Details.OpenPruning -> onPlant(state) {
        Pruning(parent = it, customTimestamp = null, isDateTimePickerOpen = false)
    }

    I.Details.OpenRepottingDialog -> onPlant(state) {
        Repotting(parent = it, customTimestamp = null, isDateTimePickerOpen = false)
    }

    I.Details.OpenMeasurementHistory, I.Details.OpenWateringHistory -> onPlant(state) {
        History(
            parent = it
        )
    }

    I.Details.StartEditingPlant -> on<Plant>(state) {
        EditPlant(
            parent = it,
            plantId = it.focus.id,
            nameInput = it.focus.name,
            selectedSpeciesId = it.focus.speciesId,
            isDropdownExpanded = false,
            speciesList = emptyList(),
        ) emit Cmd.LoadEditingSpecies
    }

    is I.Details.StartEditingMeasurement -> just(
        when (state) {
            is Plant -> editMeasurement(History(parent = state), i)
            is History -> editMeasurement(state, i)
            else -> state
        }
    )

    is I.Details.StartEditingWatering -> onHistory(state) {
        EditWatering(
            parent = it,
            wateringId = i.wateringEventId,
            volumeInput = i.currentMl,
            originalTimestamp = i.timestamp,
            timestamp = i.timestamp,
            isDateTimePickerOpen = false,
        )
    }

    is I.Details.ExportPlantReport -> state emit Cmd.GeneratePlantPdfReport(i.plantId)
}

private fun copyMonth(state: S.Active, month: YearMonth): Next = on<Plant>(state) {
    state emit Cmd.CopyMonth(it.focus.id, month)
}

private val WEIGHT_REGEX = Regex("""^\d+([.,]\d+)?$""")

fun String.toPositiveDoubleOrNull(): Double? =
    trim().takeIf { WEIGHT_REGEX.matches(it) }?.replace(',', '.')?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0 }

private fun parseOptionalWeight(raw: String): Either<Unit, Double?> =
    if (raw.isBlank()) Either.Right(null)
    else raw.toPositiveDoubleOrNull().toEither { }

private fun measurementEdit(
    state: S.Active,
    id: MeasurementId,
    weightInput: String,
    timestamp: Instant,
): Next = weightInput.toPositiveDoubleOrNull()
    ?.let { w -> state emit Cmd.UpdateMeasurement(id, w, timestamp.toEpochMilli()) } ?: just(state)

private fun updateEditingMeasurement(state: S.Active, i: I.EditingMeasurement): Next =
    when (state) {
        is EditMeasurement -> when (i) {
            is I.EditingMeasurement.Save -> measurementEdit(
                state, state.measurementId, i.weight, state.timestamp
            )

            I.EditingMeasurement.OpenDateTimePicker -> just(state.copy(isDateTimePickerOpen = true))
            I.EditingMeasurement.CloseDateTimePicker -> just(state.copy(isDateTimePickerOpen = false))
            is I.EditingMeasurement.SetTimestamp -> just(
                state.copy(
                    timestamp = i.timestamp, isDateTimePickerOpen = false
                )
            )

            I.EditingMeasurement.Saved -> just(state.parent)
        }

        is HistoryModal.EditMeasurement -> when (i) {
            is I.EditingMeasurement.Save -> measurementEdit(
                state, state.measurementId, i.weight, state.timestamp
            )

            I.EditingMeasurement.OpenDateTimePicker -> just(state.copy(isDateTimePickerOpen = true))
            I.EditingMeasurement.CloseDateTimePicker -> just(state.copy(isDateTimePickerOpen = false))
            is I.EditingMeasurement.SetTimestamp -> just(
                state.copy(
                    timestamp = i.timestamp, isDateTimePickerOpen = false
                )
            )

            I.EditingMeasurement.Saved -> just(state.parent)
        }

        else -> just(state)
    }

private fun updateAddingMeasurement(state: S.Active, i: I.AddingMeasurement, now: Instant): Next =
    on<AddMeasurement>(state) { s ->
        when (i) {
            is I.AddingMeasurement.Save -> {
                val weight = i.weight.toPositiveDoubleOrNull() ?: return just(s)
                s.parent emit Cmd.SaveMeasurement(
                    plantId = s.parent.focus.id,
                    timestampMs = s.customTimestamp.epochMsOr(now),
                    weightGrams = weight,
                )
            }

            I.AddingMeasurement.OpenDateTimePicker -> just(openPicker(s))
            I.AddingMeasurement.CloseDateTimePicker -> just(closePicker(s))
            is I.AddingMeasurement.SetMeasurementTimestamp -> just(
                s.copy(
                    customTimestamp = i.timestamp, isDateTimePickerOpen = false
                )
            )
        }
    }

private fun openPicker(s: AddMeasurement): AddMeasurement = s.copy(isDateTimePickerOpen = true)
private fun closePicker(s: AddMeasurement): AddMeasurement = s.copy(isDateTimePickerOpen = false)

private fun updateEditingWatering(state: S.Active, i: I.EditingWatering): Next =
    on<EditWatering>(state) { s ->
        when (i) {
            is I.EditingWatering.Save -> parseOptionalWeight(i.volume).fold(
                onRight = { volume ->
                    s emit Cmd.UpdateWatering(
                        wateringId = s.wateringId,
                        plantId = s.parent.plant.id,
                        oldTimestampMs = s.originalTimestamp.toEpochMilli(),
                        newTimestampMs = s.timestamp.toEpochMilli(),
                        volumeMl = volume,
                    )
                },
                onLeft = { just(s) },
            )

            I.EditingWatering.OpenDateTimePicker -> just(s.copy(isDateTimePickerOpen = true))
            I.EditingWatering.CloseDateTimePicker -> just(s.copy(isDateTimePickerOpen = false))
            is I.EditingWatering.SetTimestamp -> just(
                s.copy(
                    timestamp = i.timestamp, isDateTimePickerOpen = false
                )
            )

            I.EditingWatering.Saved -> just(s.parent)
        }
    }

private fun updateLoggingWatering(state: S.Active, i: I.LoggingWatering, now: Instant): Next =
    on<LogWatering>(state) { s ->
        when (i) {
            is I.LoggingWatering.Save -> parseOptionalWeight(i.volume)
                .flatMap { volume ->
                    parseOptionalWeight(i.weight).map { weight -> volume to weight }
                }
                .fold(
                    onLeft = { just(s) },
                    onRight = { (volume, weight) ->
                        s.parent emit Cmd.SaveWatering(
                            plantId = s.parent.focus.id,
                            timestampMs = s.customTimestamp.epochMsOr(now),
                            volume = volume,
                            weightGrams = weight,
                        )
                    },
                )

            I.LoggingWatering.OpenDateTimePicker -> just(s.copy(isDateTimePickerOpen = true))
            I.LoggingWatering.CloseDateTimePicker -> just(s.copy(isDateTimePickerOpen = false))
            is I.LoggingWatering.SetWateringTimestamp -> just(
                s.copy(customTimestamp = i.timestamp, isDateTimePickerOpen = false)
            )
        }
    }

private fun updatePruning(state: S.Active, i: I.Pruning, now: Instant): Next =
    on<Pruning>(state) { s ->
        when (i) {
            is I.Pruning.Save -> parseOptionalWeight(i.removedWeight).fold(
                onLeft = { just(s) },
                onRight = { removed ->
                    s.parent emit Cmd.SavePruning(
                        plantId = s.parent.focus.id,
                        timestampMs = s.customTimestamp.epochMsOr(now),
                        removedGrams = removed,
                    )
                },
            )

            I.Pruning.OpenDateTimePicker -> just(s.copy(isDateTimePickerOpen = true))
            I.Pruning.CloseDateTimePicker -> just(s.copy(isDateTimePickerOpen = false))
            is I.Pruning.SetPruningTimestamp -> just(
                s.copy(customTimestamp = i.timestamp, isDateTimePickerOpen = false)
            )
        }
    }

private fun updateRepotting(state: S.Active, i: I.Repotting, now: Instant): Next =
    on<Repotting>(state) { s ->
        when (i) {
            is I.Repotting.Save -> parseOptionalWeight(i.weightAfter).fold(
                onLeft = { just(s) },
                onRight = { weightAfter ->
                    s.parent emit Cmd.SaveRepotting(
                        plantId = s.parent.focus.id,
                        timestampMs = s.customTimestamp.epochMsOr(now),
                        potName = "${s.parent.focus.name} pot",
                        weightAfterGrams = weightAfter,
                    )
                },
            )

            I.Repotting.OpenDateTimePicker -> just(s.copy(isDateTimePickerOpen = true))
            I.Repotting.CloseDateTimePicker -> just(s.copy(isDateTimePickerOpen = false))
            is I.Repotting.SetRepottingTimestamp -> just(
                s.copy(customTimestamp = i.timestamp, isDateTimePickerOpen = false)
            )
        }
    }
fun canSaveName(name: String): Boolean = name.trim().isNotEmpty()

private fun updateEditingPlant(state: S.Active, i: I.EditingPlant): Next =
    on<EditPlant>(state) { s ->
        when (i) {
            is I.EditingPlant.Save -> {
                val name = i.name.trim()
                if (name.isEmpty()) return just(s)
                s.parent emit Cmd.UpdatePlant(s.plantId, name, s.selectedSpeciesId)
            }

            is I.EditingPlant.ToggleDropdown -> just(s.copy(isDropdownExpanded = i.expanded))
            is I.EditingPlant.SelectSpecies -> just(
                s.copy(
                    selectedSpeciesId = i.speciesId, isDropdownExpanded = false
                )
            )
        }
    }

private fun updateEditingName(state: S.Active, i: I.EditingName): Next =
    on<EditingName>(state) { s ->
        when (i) {
            is I.EditingName.Save -> if (canSaveName(i.name)) s.parent emit Cmd.UpdatePlant(
                s.plantId,
                i.name.trim(),
                s.selectedSpeciesId,
            )
            else just(s)

            is I.EditingName.ToggleDropdown -> just(s.copy(isDropdownExpanded = i.expanded))
            is I.EditingName.SelectSpecies -> just(
                s.copy(
                    selectedSpeciesId = i.speciesId, isDropdownExpanded = false
                )
            )
        }
    }

private fun discardOrphanPhoto(state: S.Active, i: I.Creating): Next = when (i) {
    is I.Creating.AddPhotoCopied -> state emit Cmd.DeletePhoto(i.relativePath)
    else -> just(state)
}

private fun updateCreating(state: S.Active, i: I.Creating, now: Instant): Next = when (state) {
    is Creating -> reduceCreating(state, i, now)
    else -> discardOrphanPhoto(state, i)
}

private fun updateFilter(state: S.Active, i: I.Filter): Next = on<FilteringPlants>(state) { s ->
    when (i) {
        is I.Filter.SpeciesLoaded -> just(s.copy(speciesList = i.species))
        is I.Filter.ToggleSpecies -> just(s.copy(draft = s.draft.toggleSpecies(i.speciesId)))
        I.Filter.ToggleOnlyWithPhoto -> just(s.copy(draft = s.draft.copy(onlyWithPhoto = !s.draft.onlyWithPhoto)))
        is I.Filter.OpenDatePicker -> just(s.copy(activeDatePicker = i.field))
        I.Filter.DismissDatePicker -> just(s.copy(activeDatePicker = null))
        is I.Filter.SelectDate -> just(
            s.copy(
                draft = s.draft.withDate(
                    s.activeDatePicker, i.timestampMs
                ), activeDatePicker = null
            )
        )

        is I.Filter.ClearDate -> just(s.copy(draft = s.draft.withDate(i.field, null)))
        I.Filter.Apply -> just(s.parent.copy(filter = s.draft))
        I.Filter.Clear -> just(s.parent.copy(filter = PlantFilter.EMPTY))
    }
}

private fun PlantFilter.toggleSpecies(id: Long): PlantFilter =
    copy(speciesIds = if (id in speciesIds) speciesIds - id else speciesIds + id)

private fun PlantFilter.withDate(field: FilterDateField?, value: Long?): PlantFilter =
    when (field) {
        FilterDateField.From -> copy(acquiredFromMs = value)
        FilterDateField.To -> copy(acquiredToMs = value)
        null -> this
    }

private fun reduceCreating(s: Creating, i: I.Creating, now: Instant): Next = when (i) {
    is I.Creating.Save -> {
        val name = s.form.name.trim()
        if (name.isEmpty()) return just(s)
        val speciesId = when (val sel = s.form.speciesSelection) {
            is SpeciesSelection.Selected -> sel.species.id.value
            SpeciesSelection.Unknown -> null
            SpeciesSelection.Unselected -> return just(s)
        }
        s.parent emit SavePlant(name, speciesId, now.toEpochMilli(), s.form.photoPath)
    }

    is I.Creating.ToggleDropdown -> just(s.copy(form = s.form.copy(isDropdownExpanded = i.expanded)))

    is I.Creating.SelectSpecies -> just(
        s.copy(form = s.form.copy(speciesSelection = i.selection, isDropdownExpanded = false))
    )

    I.Creating.UnknownSpecies -> just(
        s.copy(
            form = s.form.copy(
                speciesSelection = SpeciesSelection.Unknown,
                isDropdownExpanded = false,
            )
        )
    )

    is I.Creating.AddPhoto -> s emit CopyPhoto(i.uri)
    is I.Creating.AddPhotoCopied -> s.copy(form = s.form.copy(photoPath = i.relativePath)) emit deletePhoto(
        s.form.photoPath
    )

    I.Creating.GenerateName -> s emit GenerateName(
        existingNames = s.parent.plants.map(PlantFacts::name).toSet()
    )
    is I.Creating.NameChanged -> just(s.copy(form = s.form.copy(name = i.name)))}

private fun onLoaded(state: S.Active, m: I.Loaded): Next = when (m) {
    is I.Loaded.Species -> on<Species>(state) {
        just(it.copy(species = m.species))
    }

    is I.Loaded.EditingSpecies -> when (state) {
        is EditingName -> just(state.copy(speciesList = m.species))
        is EditPlant -> just(state.copy(speciesList = m.species))
        else -> just(state)
    }

    is I.Loaded.CreatingSpecies -> on<Creating>(state) { just(it.copy(speciesList = m.species)) }

    is I.Loaded.MeasurementHistory -> onPlantOf(state, m.plantId) {
        HistoryMeas(
            parent = it, elements = m.elements
        )
    }

    is I.Loaded.WateringHistory -> onPlantOf(state, m.plantId) {
        HistoryWaters(
            parent = it, elements = m.elements
        )
    }

    is I.Loaded.SoilTypes -> when (state) {
        is Species -> just(state.copy(soilTypes = m.soilTypes))
        is CreatingSpecies -> just(state.copy(parent = state.parent.copy(soilTypes = m.soilTypes)))
        is EditingSpecies -> just(state.copy(parent = state.parent.copy(soilTypes = m.soilTypes)))
        is FilteringSpecies -> just(state.copy(parent = state.parent.copy(soilTypes = m.soilTypes)))
        else -> just(state)
    }
}

fun applyPlants(current: S, plants: List<PlantFacts>): S = when (current) {
    S.DBUninitialized -> Overview(plants, sort = DEFAULT_SORT)
    is S.Active -> current.withPlants(plants)
}

private fun S.Active.withPlants(plants: List<PlantFacts>): S.Active = when (this) {
    is Overview -> copy(plants = plants)

    is FilteringPlants -> copy(parent = parent.copy(plants = plants))

    is EditingName -> if (plants.none { it.id == plantId }) {
        parent.copy(plants = plants)
    } else {
        copy(parent = parent.copy(plants = plants))
    }

    is Creating -> copy(parent = parent.copy(plants = plants))
    is Species -> copy(parent = parent.copy(plants = plants))

    is Plant -> refocused(plants)
    is HistoryMeas -> parent.rebased(plants) { copy(parent = it) }
    is HistoryWaters -> parent.rebased(plants) { copy(parent = it) }
    is AddMeasurement -> parent.rebased(plants) { copy(parent = it) }
    is LogWatering -> parent.rebased(plants) { copy(parent = it) }
    is EditMeasurement -> parent.rebased(plants) { copy(parent = it) }
    is EditPlant -> parent.rebased(plants) { copy(parent = it) }
    is Pruning -> parent.rebased(plants) { copy(parent = it) }
    is Repotting -> parent.rebased(plants) { copy(parent = it) }
    is History -> parent.rebased(plants) { copy(parent = it) }
    is HistoryModal -> parent.parent.rebased(plants) { rebasedPlant ->
        val newHistory = History(rebasedPlant)
        when (this) {
            is HistoryModal.EditMeasurement -> copy(parent = newHistory)
            is EditWatering -> copy(parent = newHistory)
        }
    }

    is FilteringSpecies -> copy(parent = parent.withPlants(plants))
    is CreatingSpecies -> copy(parent = parent.withPlants(plants))
    is EditingSpecies -> copy(parent = parent.withPlants(plants))
    is S.Stats -> copy(parent = parent.copy(plants = plants))
}

private fun Plant.refocused(plants: List<PlantFacts>): Plant = Plant(
    zipper = VectorZipper(
        plants.indexOfFirstOrNull { it.id == focus.id }
            ?: zipper.index.coerceAtMost(plants.lastIndex),
        plants,
    ),
    sort = sort,
)

private fun Species.withPlants(plants: List<PlantFacts>): Species =
    copy(parent = parent.copy(plants = plants))

private inline fun Plant.rebased(
    plants: List<PlantFacts>,
    build: (Plant) -> S.Active,
): S.Active {
    val next = refocused(plants)
    return if (plants.any { it.id == focus.id }) build(next) else next
}