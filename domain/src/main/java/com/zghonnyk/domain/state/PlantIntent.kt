package com.zghonnyk.domain.state

import com.zghonnyk.domain.CareStatistics
import com.zghonnyk.domain.FilterDateField
import com.zghonnyk.domain.Measurement
import com.zghonnyk.domain.MeasurementId
import com.zghonnyk.domain.PhotoSource
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.SoilType
import com.zghonnyk.domain.SpeciesId
import com.zghonnyk.domain.SpeciesSelection
import com.zghonnyk.domain.Watering
import com.zghonnyk.domain.WateringEventId
import java.time.Instant
import java.time.YearMonth
import com.zghonnyk.domain.Species as DomainSpecies

sealed interface PlantIntent {
    data object Refresh : PlantIntent
    data object Back : PlantIntent
    data class ExportCsv(val uri: PhotoSource) : PlantIntent
    data class ImportCsv(val uri: PhotoSource) : PlantIntent

    sealed interface Loaded : PlantIntent {
        data class Species(val species: List<DomainSpecies>) : Loaded
        data class EditingSpecies(val species: List<DomainSpecies>) : Loaded
        data class MeasurementHistory(val plantId: PlantId, val elements: List<Measurement>) : Loaded

        data class WateringHistory(val plantId: PlantId, val elements: List<Watering>) : Loaded
        data class SoilTypes(val soilTypes: List<SoilType>) : Loaded
        data class CreatingSpecies(val species: List<DomainSpecies>) : Loaded
    }

    sealed interface Overview : PlantIntent {
        data class SelectPlant(val plantId: PlantId) : Overview
        data object OpenAddPlant : Overview

        data object OpenStats : Overview
        data object OpenSpecies : Overview
        data object OpenFilter : Overview
        data class ChangeSort(val sort: PlantSort) : Overview
        data class StartEditingPlantName(val plantId: PlantId) : Overview
        data class AddPhoto(val plantId: PlantId, val uri: PhotoSource) : Overview
        data class PhotoCopied(val plantId: PlantId, val relativePath: String) : Overview
        sealed interface Deletion : Overview {
            data class Request(val plantId: PlantId) : Deletion
            data class Undo(val plantId: PlantId) : Deletion
            data class Commit(val plantId: PlantId) : Deletion
        }
        data class ChangeSearch(val query: String) : Overview
    }

    sealed interface EditingName : PlantIntent {
        data class Save(val name: String) : EditingName
        data class ToggleDropdown(val expanded: Boolean) : EditingName
        data class SelectSpecies(val speciesId: Long?) : EditingName
    }

    sealed interface Stats : PlantIntent{
        data class StatsLoaded(val statistics: CareStatistics) : Stats
    }

    sealed interface Creating : PlantIntent {
        data object Save : Creating
        data class ToggleDropdown(val expanded: Boolean) : Creating
        data class SelectSpecies(val selection: SpeciesSelection) : Creating
        data object UnknownSpecies : Creating
        data class AddPhoto(val uri: PhotoSource) : Creating
        data class AddPhotoCopied(val relativePath: String) : Creating
        data object GenerateName : Creating
        data class NameChanged(val name: String) : Creating
    }
    sealed interface Details : PlantIntent {
        data class GoTo(val index: Int) : Details
        data object GoLeft : Details
        data object GoRight : Details
        data class CopyMonth(val month: YearMonth) : Details
        data class ExportPlantReport(val plantId: PlantId) : Details
        data object OpenPruning : Details
        data object OpenRepottingDialog : Details
        data object OpenAddMeasurement : Details
        data object OpenWateringDialog : Details
        data object OpenMeasurementHistory : Details
        data object OpenWateringHistory : Details

        data object StartEditingPlant : Details

        data class StartEditingMeasurement(
            val id: MeasurementId,
            val currentWeightString: String,
            val timestamp: Instant,
        ) : Details

        data class StartEditingWatering(
            val wateringEventId: WateringEventId,
            val currentMl: String,
            val timestamp: Instant,
        ) : Details

        data class DeleteMeasurement(val id: MeasurementId) : Details
        data class DeleteWatering(val id: WateringEventId) : Details

    }

    sealed interface AddingMeasurement : PlantIntent {
        data class Save(val weight: String) : AddingMeasurement
        data object OpenDateTimePicker : AddingMeasurement
        data object CloseDateTimePicker : AddingMeasurement
        data class SetMeasurementTimestamp(val timestamp: Instant?) : AddingMeasurement
    }

    sealed interface LoggingWatering : PlantIntent {
        data class Save(val volume: String, val weight: String) : LoggingWatering
        data object OpenDateTimePicker : LoggingWatering
        data object CloseDateTimePicker : LoggingWatering
        data class SetWateringTimestamp(val timestamp: Instant?) : LoggingWatering
    }

    sealed interface EditingPlant : PlantIntent {
        data class Save(val name: String) : EditingPlant
        data class ToggleDropdown(val expanded: Boolean) : EditingPlant
        data class SelectSpecies(val speciesId: Long?) : EditingPlant
    }

    sealed interface EditingMeasurement : PlantIntent {
        data class Save(val weight: String) : EditingMeasurement
        data object OpenDateTimePicker : EditingMeasurement
        data object CloseDateTimePicker : EditingMeasurement
        data class SetTimestamp(val timestamp: Instant) : EditingMeasurement
        data object Saved : EditingMeasurement
    }

    sealed interface EditingWatering : PlantIntent {
        data class Save(val volume: String) : EditingWatering
        data object OpenDateTimePicker : EditingWatering
        data object CloseDateTimePicker : EditingWatering
        data class SetTimestamp(val timestamp: Instant) : EditingWatering
        data object Saved : EditingWatering
    }

    sealed interface Pruning : PlantIntent {
        data class Save(val removedWeight: String) : Pruning
        data object OpenDateTimePicker : Pruning
        data object CloseDateTimePicker : Pruning
        data class SetPruningTimestamp(val timestamp: Instant?) : Pruning
    }

    sealed interface Repotting : PlantIntent {
        data class Save(val weightAfter: String) : Repotting
        data object OpenDateTimePicker : Repotting
        data object CloseDateTimePicker : Repotting
        data class SetRepottingTimestamp(val timestamp: Instant?) : Repotting
    }

    sealed interface Filter : PlantIntent {
        data class ToggleSpecies(val speciesId: Long) : Filter
        data object ToggleOnlyWithPhoto : Filter
        data class OpenDatePicker(val field: FilterDateField) : Filter
        data object DismissDatePicker : Filter
        data class SelectDate(val timestampMs: Long) : Filter
        data class ClearDate(val field: FilterDateField) : Filter
        data object Apply : Filter
        data object Clear : Filter
        data class SpeciesLoaded(val species: List<DomainSpecies>) : Filter
    }

    sealed interface SpeciesIntent : PlantIntent {
        data class ChangeSearch(val query: String) : SpeciesIntent
        data class ChangeSoilId(val value: Long?) : SpeciesIntent
        data class ChangeSort(val sort: SpeciesSort) : SpeciesIntent
        data object OpenFilter : SpeciesIntent
        data class TogglePotType(val potType: String) : SpeciesIntent
        data class ToggleWateringMethod(val method: String) : SpeciesIntent
        data class ChangeMinInterval(val value: Int?) : SpeciesIntent
        data class ChangeMaxInterval(val value: Int?) : SpeciesIntent
        data object ApplyFilter : SpeciesIntent
        data object ClearFilter : SpeciesIntent
        data class MatchedIdsLoaded(val ids: Set<SpeciesId>) : SpeciesIntent

        data object OpenCreate : SpeciesIntent
        data class OpenEdit(val species: DomainSpecies) : SpeciesIntent
        data object DismissEditor : SpeciesIntent

        data class ChangeName(val value: String) : SpeciesIntent
        data class ChangeFamily(val value: String) : SpeciesIntent
        data class ChangeCommonName(val value: String) : SpeciesIntent
        data class ChangeTargetPotType(val value: String?) : SpeciesIntent
        data class ChangeWateringMethod(val value: String?) : SpeciesIntent
        data class ChangeMaxIntervalDays(val value: String) : SpeciesIntent
        data class ChangeOrigin(val value: String) : SpeciesIntent
        data class ChangeSource(val value: String) : SpeciesIntent

        data object SaveEditor : SpeciesIntent
        data class DeleteSpecies(val id: SpeciesId) : SpeciesIntent
    }
}