package com.zghonnyk.plateau.data

import com.zghonnyk.domain.HourlyWeighingStat
import com.zghonnyk.domain.Measurement
import com.zghonnyk.domain.MeasurementId
import com.zghonnyk.domain.MonthlyStatItem
import com.zghonnyk.domain.Plant
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.PlantPeakWeighingHourStat
import com.zghonnyk.domain.PlantPeakWeight
import com.zghonnyk.domain.Species
import com.zghonnyk.domain.SpeciesId
import com.zghonnyk.domain.SpeciesMeasurementStats
import com.zghonnyk.domain.state.PlantSort
import com.zghonnyk.domain.state.SortDirection
import com.zghonnyk.plateau.data.db.GetHourlyWeighingDistribution
import com.zghonnyk.plateau.data.db.GetMonthlyMeasurementStats
import com.zghonnyk.plateau.data.db.GetPeakWeighingHourPerPlant
import com.zghonnyk.plateau.data.db.GetPlantsWithMinPeakWeight
import com.zghonnyk.plateau.data.db.GetSpeciesMeasurementStats
import com.zghonnyk.plateau.data.db.Measurements
import com.zghonnyk.plateau.data.db.SelectAllPlantsWithSpecies
import java.time.Instant

fun com.zghonnyk.plateau.data.db.Species.toDomain() = Species(
    id = SpeciesId(id),
    name = name,
    family = family,
    commonName = common_name,
    soilId = soil_id,
    soilName = null,
    dryDownPct = dry_down_pct,
    extraDays = extra_days?.toInt(),
    targetPotType = target_pot_type,
    wateringMethod = watering_method,
    maxIntervalDays = max_interval_days?.toInt(),
    origin = origin,
    source = source,
)

fun Measurements.toDomain() = Measurement(
    id = MeasurementId(id),
    plantId = PlantId(plant_id),
    timestamp = Instant.ofEpochMilli(timestamp),
    weightGrams = weight_grams
)

fun SelectAllPlantsWithSpecies.toDomainPlant() = Plant(
    id = PlantId(id),
    name = plant_name,
    speciesId = species_id?.let { SpeciesId(it) },
    potId = null,
    substrateId = null,
    locationId = null,
    acquiredDate = null,
    notes = null
)

fun GetSpeciesMeasurementStats.toDomain() = SpeciesMeasurementStats(
    speciesName = species_name,
    activePlantsCount = active_plants_count,
    totalMeasurements = total_measurements,
    avgWeightGrams = avg_weight_grams,
    maxWeightGrams = max_weight_grams
)

fun GetPlantsWithMinPeakWeight.toDomain() = PlantPeakWeight(
    id = PlantId(id),
    plantName = plant_name,
    speciesName = species_name,
    peakWeight = peak_weight,
    totalMeasurements = total_measurements
)

fun GetMonthlyMeasurementStats.toDomain(): MonthlyStatItem = MonthlyStatItem(
    monthYear = month_year,
    totalMeasurements = total_measurements,
    avgWeightGrams = avg_weight_grams ?: 0.0,
    maxWeightGrams = max_weight_recorded,
)

fun PlantSort.toSqlKey(): String = when (this) {
    is PlantSort.ByName -> if (direction == SortDirection.Asc) "name_asc" else "name_desc"
    is PlantSort.ByLastWeighed -> if (direction == SortDirection.Asc) "weighed_asc" else "weighed_desc"
    is PlantSort.ByWeightingInterval -> "default"
}

fun GetHourlyWeighingDistribution.toDomain(): HourlyWeighingStat = HourlyWeighingStat(
    hourOfDay = hour_of_day.toInt(),
    measurementsCount = measurements_count,
    avgWeightGrams = avg_weight_grams ?: 0.0,
)

fun GetPeakWeighingHourPerPlant.toDomain(): PlantPeakWeighingHourStat = PlantPeakWeighingHourStat(
    plantId = plant_id,
    plantName = plant_name,
    peakHour = peak_hour.toInt(),
    peakHourCount = peak_hour_count,
    totalMeasurements = (total_measurements as? Number)?.toLong() ?: 0L,
)