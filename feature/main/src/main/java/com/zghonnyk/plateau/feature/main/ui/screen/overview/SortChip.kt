package com.zghonnyk.plateau.feature.main.ui.screen.overview

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.zghonnyk.domain.state.PlantSort
import com.zghonnyk.domain.state.SortDirection
import com.zghonnyk.plateau.feature.main.R

@Composable
fun SortChip(
    sort: PlantSort,
    onChangeSort: (PlantSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        FilterChip(
            selected = true,
            onClick = { expanded = true },
            label = { Text("${sort.label()} ${sort.direction.arrow()}") },
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            val options = listOf(
                PlantSort.ByWeightingInterval(
                    if (sort is PlantSort.ByWeightingInterval) sort.direction else SortDirection.Asc
                ),
                PlantSort.ByName(
                    if (sort is PlantSort.ByName) sort.direction else SortDirection.Asc
                ),
                PlantSort.ByLastWeighed(
                    if (sort is PlantSort.ByLastWeighed) sort.direction else SortDirection.Desc
                ),
            )

            options.forEach { option ->
                val isSelected = option::class == sort::class
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isSelected) "${option.label()} ${option.direction.arrow()}"
                            else option.label()
                        )
                    },
                    trailingIcon = if (isSelected) {
                        { Icon(painterResource(R.drawable.check), contentDescription = null) }
                    } else null,
                    onClick = {
                        val nextSort = when {
                            !isSelected -> option
                            sort is PlantSort.ByWeightingInterval -> sort.copy(direction = sort.direction.toggle())
                            sort is PlantSort.ByName -> sort.copy(direction = sort.direction.toggle())
                            sort is PlantSort.ByLastWeighed -> sort.copy(direction = sort.direction.toggle())
                            else -> option
                        }
                        expanded = false
                        onChangeSort(nextSort)
                    }
                )
            }
        }
    }
}

fun PlantSort.withToggledDirection(): PlantSort = when (this) {
    is PlantSort.ByWeightingInterval -> copy(direction = direction.toggle())
    is PlantSort.ByName -> copy(direction = direction.toggle())
    is PlantSort.ByLastWeighed -> copy(direction = direction.toggle())
}

@StringRes
fun PlantSort.labelRes(): Int = when (this) {
    is PlantSort.ByWeightingInterval -> R.string.sort_by_interval
    is PlantSort.ByName -> R.string.sort_by_name
    is PlantSort.ByLastWeighed -> R.string.sort_by_last_weighed
}

@Composable
private fun PlantSort.label(): String = stringResource(labelRes())

private fun SortDirection.toggle(): SortDirection =
    if (this == SortDirection.Asc) SortDirection.Desc else SortDirection.Asc

private fun SortDirection.arrow(): String = if (this == SortDirection.Asc) "↑" else "↓"
