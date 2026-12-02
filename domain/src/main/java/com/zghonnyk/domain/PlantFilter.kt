package com.zghonnyk.domain

data class PlantFilter(
    val speciesIds: Set<Long>,
    val onlyWithPhoto: Boolean,
    val acquiredFromMs: Long?,
    val acquiredToMs: Long?,
) {
    val isActive: Boolean
        get() = speciesIds.isNotEmpty() || onlyWithPhoto || acquiredFromMs != null || acquiredToMs != null

    companion object {
        val EMPTY = PlantFilter(
            speciesIds = emptySet(),
            onlyWithPhoto = false,
            acquiredFromMs = null,
            acquiredToMs = null,
        )
    }
}

enum class FilterDateField { From, To }

data class SpeciesFilter(
    val potTypes: Set<String>,
    val wateringMethods: Set<String>,
    val minIntervalDays: Int?,
    val maxIntervalDays: Int?,
) {
    val isActive: Boolean
        get() = potTypes.isNotEmpty() ||
                wateringMethods.isNotEmpty() ||
                minIntervalDays != null ||
                maxIntervalDays != null

    companion object {
        val EMPTY: SpeciesFilter = SpeciesFilter(
            potTypes = emptySet(),
            wateringMethods = emptySet(),
            minIntervalDays = null,
            maxIntervalDays = null,
        )
    }
}