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

data class CareStatistics(
    val overview: CareOverviewStat,
    val speciesStats: List<SpeciesStatItem>,
    val monthlyStats: List<MonthlyStatItem>,
    val medianEvaporationPerDay: Double,
)