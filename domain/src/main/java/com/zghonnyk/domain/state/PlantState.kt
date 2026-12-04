package com.zghonnyk.domain.state

import com.zghonnyk.domain.AddPlantForm
import com.zghonnyk.domain.CareStatistics
import com.zghonnyk.domain.FilterDateField
import com.zghonnyk.domain.Measurement
import com.zghonnyk.domain.MeasurementId
import com.zghonnyk.domain.PlantFacts
import com.zghonnyk.domain.PlantFilter
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.SoilType
import com.zghonnyk.domain.SpeciesFilter
import com.zghonnyk.domain.SpeciesId
import com.zghonnyk.domain.Watering
import com.zghonnyk.domain.WateringEventId
import com.zghonnyk.vector_zipper.VectorZipper
import java.time.Instant
import com.zghonnyk.domain.Species as DomainSpecies

sealed interface PlantState {
    data object DBUninitialized : PlantState
    sealed interface Active : PlantState {
        val parent: Active?
    }

    sealed interface Screen : Active


    sealed interface Modal : Active {
        override val parent: Screen
    }

    data class Overview(
        val plants: List<PlantFacts>,
        val sort: PlantSort,
        val filter: PlantFilter = PlantFilter.EMPTY,
        val searchQuery: String = "",
        val matchedIds: Set<PlantId> = emptySet(),
        ) : Screen {
        override val parent: Nothing? get() = null
    }

    data class EditingName(
        override val parent: Overview,
        val plantId: PlantId,
        val nameInput: String,
        val selectedSpeciesId: Long?,
        val isDropdownExpanded: Boolean = false,
        val speciesList: List<DomainSpecies>,
    ) : Modal

    data class FilteringPlants(
        override val parent: Overview,
        val draft: PlantFilter,
        val speciesList: List<DomainSpecies>,
        val activeDatePicker: FilterDateField?,
    ) : Modal

    data class Creating(
        override val parent: Overview,
        val form: AddPlantForm,
        val speciesList: List<DomainSpecies>,
    ) : Screen


    data class Species(
        override val parent: Overview,
        val species: List<DomainSpecies>,
        val soilTypes: List<SoilType>,
        val sort: SpeciesSort,
        val filter: SpeciesFilter,
        val searchQuery: String,
        val matchedIds: Set<SpeciesId>,
    ) : Screen

    data class Stats(
        override val parent: Overview,
        val statistics: CareStatistics?,
    ) : Screen

    sealed interface Details : Screen {

        data class Plant(
            val zipper: VectorZipper<PlantFacts>,
            val sort: PlantSort,
        ) : Details {
            val focus: PlantFacts get() = zipper.focus
            override val parent: Overview get() = Overview(zipper.list, sort)
        }

        data class History(override val parent: Plant) : Details {
            val plant: PlantFacts get() = parent.focus
        }

        data class HistoryMeas(
            override val parent: Plant,
            val elements: List<Measurement>,
        ) : Details

        data class HistoryWaters(
            override val parent: Plant,
            val elements: List<Watering>,
        ) : Details
    }

    data class FilteringSpecies(
        override val parent: Species,
        val draft: SpeciesFilter,
    ) : Modal

    data class CreatingSpecies(
        override val parent: Species,
        val nameInput: String,
        val familyInput: String,
        val selectedSoilId: Long?,
        val commonNameInput: String,
        val targetPotTypeInput: String?,
        val wateringMethodInput: String?,
        val maxIntervalDaysInput: String,
        val originInput: String,
        val sourceInput: String,
    ) : Modal

    data class EditingSpecies(
        override val parent: Species,
        val speciesId: SpeciesId,
        val nameInput: String,
        val familyInput: String,
        val selectedSoilId: Long?,
        val commonNameInput: String,
        val targetPotTypeInput: String?,
        val wateringMethodInput: String?,
        val maxIntervalDaysInput: String,
        val originInput: String,
        val sourceInput: String,
    ) : Modal

    sealed interface PlantModal : Modal {
        override val parent: Details.Plant

        sealed interface HistoryModal : Modal {
            override val parent: Details.History

            data class EditMeasurement(
                override val parent: Details.History,
                val measurementId: MeasurementId,
                val weightInput: String,
                val originalTimestamp: Instant,
                val timestamp: Instant,
                val isDateTimePickerOpen: Boolean = false
            ) : HistoryModal

            data class EditWatering(
                override val parent: Details.History,
                val wateringId: WateringEventId,
                val volumeInput: String,
                val originalTimestamp: Instant,
                val timestamp: Instant,
                val isDateTimePickerOpen: Boolean
            ) : HistoryModal
        }


        data class AddMeasurement(
            override val parent: Details.Plant,
            val customTimestamp: Instant?,
            val isDateTimePickerOpen: Boolean,
        ) : PlantModal

        data class LogWatering(
            override val parent: Details.Plant,
            val customTimestamp: Instant?,
            val isDateTimePickerOpen: Boolean,
        ) : PlantModal

        data class Pruning(
            override val parent: Details.Plant,
            val customTimestamp: Instant?,
            val isDateTimePickerOpen: Boolean,
        ) : PlantModal

        data class Repotting(
            override val parent: Details.Plant,
            val customTimestamp: Instant?,
            val isDateTimePickerOpen: Boolean,
        ) : PlantModal

        data class EditMeasurement(
            override val parent: Details.Plant,
            val measurementId: MeasurementId,
            val weightInput: String,
            val timestamp: Instant,
            val isDateTimePickerOpen: Boolean,
        ) : PlantModal

        data class EditPlant(
            override val parent: Details.Plant,
            val plantId: PlantId,
            val nameInput: String,
            val selectedSpeciesId: Long?,
            val isDropdownExpanded: Boolean,
            val speciesList: List<DomainSpecies>,
        ) : PlantModal
    }
}

