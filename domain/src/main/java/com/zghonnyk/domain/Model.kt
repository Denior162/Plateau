package com.zghonnyk.domain

import java.time.Instant
import java.time.LocalDate

@JvmInline value class SpeciesId(val value: Long)
@JvmInline value class PotId(val value: Long)
@JvmInline value class SubstrateId(val value: Long)
@JvmInline value class LocationId(val value: Long)
@JvmInline value class PlantId(val value: Long)

@JvmInline value class MeasurementId(val value: Long)
@JvmInline value class WateringEventId(val value: Long)
@JvmInline value class PruningEventId(val value: Long)
@JvmInline value class CalibrationId(val value: Long)
@JvmInline
value class RepottingEventId(val value: Long)

@JvmInline
value class PhotoSource(val value: String)
@JvmInline
value class ActiveDryingPhase(val measurements: List<Measurement>)

data class Species(
    val id: SpeciesId,
    val name: String,
    val family: String?,
    val commonName: String?,
    val soilId: Long?,
    val soilName: String?,
    val dryDownPct: Double?,
    val extraDays: Int?,
    val targetPotType: String?,
    val wateringMethod: String?,
    val maxIntervalDays: Int?,
    val origin: String,
    val source: String?,
) {
    val latinName: String get() = name
}

data class Pot(
    val id: PotId,
    val name: String,
    val material: String? = null,
    val volumeMl: Int? = null,
    val diameterCm: Double? = null,
    val hasDrainage: Boolean,
    val tareWeightGrams: Double? = null
)

data class Substrate(
    val id: SubstrateId,
    val name: String,
    val perliteRatioPct: Double? = null,
    val soilRatioPct: Double? = null,
    val description: String? = null
)

data class Location(
    val id: LocationId,
    val roomName: String,
    val lightExposure: String? = null,
    val avgHumidityNote: String? = null
)

data class Plant(
    val id: PlantId,
    val name: String,
    val speciesId: SpeciesId? = null,
    val potId: PotId? = null,
    val substrateId: SubstrateId? = null,
    val locationId: LocationId? = null,
    val acquiredDate: LocalDate? = null,
    val notes: String? = null
)

sealed interface PlantTemporalEvent {
    val plantId: PlantId
    val timestamp: Instant
}

data class Measurement(
    val id: MeasurementId,
    override val plantId: PlantId,
    override val timestamp: Instant,
    val weightGrams: Double
) : PlantTemporalEvent

data class WateringEvent(
    val id: WateringEventId,
    override val plantId: PlantId,
    override val timestamp: Instant,
    val waterVolumeMl: Double? = null,
    val notes: String? = null
) : PlantTemporalEvent

data class DryWeightCalibration(
    val id: CalibrationId,
    override val plantId: PlantId,
    override val timestamp: Instant,
    val calibratedWeightGrams: Double,
    val method: String? = null
) : PlantTemporalEvent

data class RepottingEvent(
    val id: RepottingEventId,
    override val plantId: PlantId,
    override val timestamp: Instant,
    val potId: PotId
) : PlantTemporalEvent

data class PruningEvent(
    val id: PruningEventId,
    override val plantId: PlantId,
    override val timestamp: Instant,
    val removedGrams: Double? = null,
    val notes: String? = null
) : PlantTemporalEvent

sealed interface TimelineEntry {
    val at: Instant
    val key: String
}

data class Weighing(val m: MeasurementWithRate) : TimelineEntry {
    override val at: Instant = m.timestamp
    override val key: String = "m:${m.id.value}"
}

data class Watering(
    val id: WateringEventId,
    override val at: Instant,
    val volumeMl: Double?
) : TimelineEntry {
    override val key: String = "w:${id.value}"
}

data class PhaseBreak(
    val id: String,
    override val at: Instant,
    val startedBy: PhaseStart
) : TimelineEntry {
    override val key: String = "b:$id"
}

data class SpeciesMeasurementStats(
    val speciesName: String,
    val activePlantsCount: Long,
    val totalMeasurements: Long,
    val avgWeightGrams: Double?,
    val maxWeightGrams: Double?
)

data class PlantPeakWeight(
    val id: PlantId,
    val plantName: String,
    val speciesName: String?,
    val peakWeight: Double?,
    val totalMeasurements: Long
)
sealed interface SpeciesName {
    data class Known(val value: String) : SpeciesName
    data object Unknown : SpeciesName
}
data class PlantFacts(
    val id: PlantId,
    val name: String,
    val latinName: SpeciesName,
    val dryingForecast: DryingForecast?,
    val lastWeighedAt: Instant?,
    val speciesId: Long?,
    val hasWatering: Boolean,
    val activeMeasurements: List<Measurement>,
    val readyAt: Instant?,
    val moisture: MoistureReading?,
    val timeline: List<TimelineEntry>,
    val plantPhoto: String?,
)


data class AddPlantForm(
    val isDropdownExpanded: Boolean,
    val speciesSelection: SpeciesSelection,
    val photoPath: String?,
) {
    companion object {
        fun empty() = AddPlantForm(
            isDropdownExpanded = false,
            speciesSelection = SpeciesSelection.Unselected,
            photoPath = null,
        )
    }
}

sealed interface SpeciesSelection {
    data object Unselected : SpeciesSelection
    data object Unknown : SpeciesSelection
    data class Selected(val species: Species) : SpeciesSelection
}

enum class PotType(val dbValue: String) {
    CLASSIC("classic"),
    CACHEPOT("cachepot"),
    SELF_WATERING("self_watering"),
    TECHNICAL("technical");

    companion object {
        fun fromDb(value: String?): PotType? = entries.find { it.dbValue == value }
    }
}

enum class WateringMethod(val dbValue: String) {
    ROOT("root"),
    DRIP("drip"),
    OVERHEAD("overhead"),
    SUBSURFACE("subsurface"),
    AUTO("auto");

    companion object {
        fun fromDb(value: String?): WateringMethod? = entries.find { it.dbValue == value }
    }
}

data class SoilType(
    val id: Long,
    val name: String,
)

enum class SpeciesOrigin(val dbValue: String) {
    CURATED("curated"),
    USER("user");

    companion object {
        fun fromDb(value: String?): SpeciesOrigin =
            entries.find { it.dbValue == value } ?: USER
    }
}