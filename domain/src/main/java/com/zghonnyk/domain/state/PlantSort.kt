package com.zghonnyk.domain.state

enum class SortDirection { Asc, Desc }

sealed interface PlantSort {
    val direction: SortDirection

    data class ByName(override val direction: SortDirection = SortDirection.Asc) : PlantSort
    data class ByLastWeighed(override val direction: SortDirection = SortDirection.Desc) : PlantSort
    data class ByWeightingInterval(override val direction: SortDirection = SortDirection.Asc) : PlantSort

}