package com.zghonnyk.domain

data class CareOverviewStat(
    val activePlants: Long,
    val totalWaterings: Long,
    val totalWaterMl: Double,
    val minWeightGrams: Double?,
    val maxWeightGrams: Double?,
)

data class SpeciesStatItem(
    val speciesName: String,
    val activePlantsCount: Long,
    val totalMeasurements: Long,
    val avgWeightGrams: Double,
    val maxWeightGrams: Double,
)

data class MonthlyStatItem(
    val monthYear: String,
    val totalMeasurements: Long,
    val avgWeightGrams: Double,
    val maxWeightGrams: Double,
)
data class HourlyWeighingStat(
    val hourOfDay: Int,
    val measurementsCount: Long,
    val avgWeightGrams: Double,
)

data class PlantPeakWeighingHourStat(
    val plantId: Long,
    val plantName: String,
    val peakHour: Int,
    val peakHourCount: Long,
    val totalMeasurements: Long,
)
data class CareStatistics(
    val overview: CareOverviewStat,
    val speciesStats: List<SpeciesStatItem>,
    val monthlyStats: List<MonthlyStatItem>,
    val medianEvaporationPerDay: Double,
    val hourlyWeighingStat: List<HourlyWeighingStat>,
    val plantPeakWeighingHourStat: List<PlantPeakWeighingHourStat>,
)