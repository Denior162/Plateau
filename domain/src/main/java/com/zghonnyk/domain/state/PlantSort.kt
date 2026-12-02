package com.zghonnyk.domain.state

enum class SortDirection { Asc, Desc }

sealed interface PlantSort {
    val direction: SortDirection

    data class ByName(override val direction: SortDirection = SortDirection.Asc) : PlantSort
    data class ByLastWeighed(override val direction: SortDirection = SortDirection.Desc) : PlantSort
    data class ByWeightingInterval(override val direction: SortDirection = SortDirection.Asc) : PlantSort

}

enum class SpeciesSort(val sqlKey: String) {
    NAME_ASC("name_asc"),
    NAME_DESC("name_desc"),
    INTERVAL_ASC("interval_asc"),
    INTERVAL_DESC("interval_desc"),
}