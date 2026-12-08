package com.zghonnyk.plateau.feature.main.ui.screen.overview

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.SpeciesName
import com.zghonnyk.domain.state.PlantSort
import com.zghonnyk.plateau.feature.main.R
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestLeaf
import com.zghonnyk.plateau.feature.main.ui.screen.rememberPhotoFile
import com.zghonnyk.plateau.feature.main.ui.state.PlantUi
import com.zghonnyk.ui.theme.spacing
import kotlinx.coroutines.launch

@Composable
fun PlantsSearchTopBar(
    searchBarState: SearchBarState,
    textFieldState: TextFieldState,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
    plants: List<PlantUi>,
    onSelectPlant: (PlantId) -> Unit,
    modifier: Modifier,
    sort: PlantSort,
    onChangeSort: (PlantSort) -> Unit,
    matchedIds: Set<PlantId>,
    isFilterActive: Boolean,
    onOpenFilter: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val collapse: () -> Unit = { scope.launch { searchBarState.animateToCollapsed() } }
    val inputField: @Composable () -> Unit = {
        PlantSearchInputField(searchBarState, textFieldState, collapse, onExport, onImport)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        SearchBar(
            state = searchBarState,
            inputField = inputField,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.large, vertical = spacing.small),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.large),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            SortChip(sort = sort, onChangeSort = onChangeSort)
            FilterChip(
                selected = isFilterActive,
                onClick = onOpenFilter,
                label = { Text(stringResource(R.string.filter_chip_label)) },
            )
        }
    }
    ExpandedFullScreenSearchBar(state = searchBarState, inputField = inputField) {
        PlantSearchResults(
            plants,
            query = textFieldState.text.toString(),
            onSelect = { collapse(); onSelectPlant(it) },
            matchedIds = matchedIds,
        )
    }
}
@Composable
private fun PlantSearchResults(
    plants: List<PlantUi>,
    query: String,
    matchedIds: Set<PlantId>,
    onSelect: (PlantId) -> Unit,
) {
    val ordered = remember(plants, matchedIds) {
        if (matchedIds.isEmpty()) plants
        else {
            val byId = plants.associateBy { it.id }
            val matched = matchedIds.mapNotNull { byId[it] }
            val rest = plants.filterNot { it.id in matchedIds }
            matched + rest
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacing.medium),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        items(ordered, key = { it.id.value }) { plant ->
            val isMatched = plant.id in matchedIds
            ListItem(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onSelect(plant.id) },
                leadingContent = {
                    rememberPhotoFile(plant.plantPhoto)?.let { file ->
                        NestLeaf {
                            PlantPhoto(file, spacing.large)
                        }
                    }
                },
                supportingContent = {
                    val speciesLabel = when (val species = plant.species) {
                        is SpeciesName.Known -> species.value
                        SpeciesName.Unknown -> stringResource(R.string.unknown_species_label)
                    }
                    Text(highlightQuery(speciesLabel, query))
                },
                colors = ListItemDefaults.colors(
                    containerColor = if (isMatched) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        Color.Transparent
                    }
                ),
                content = { Text(highlightQuery(plant.name, query)) },
            )
        }
    }
}

@Composable
private fun PlantSearchInputField(
    searchBarState: SearchBarState,
    textFieldState: TextFieldState,
    onCollapse: () -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
) = SearchBarDefaults.InputField(
    textFieldState = textFieldState,
    searchBarState = searchBarState,
    onSearch = { onCollapse() },
    leadingIcon = {
        when (searchBarState.targetValue) {
            SearchBarValue.Expanded -> IconButton(
                onClick = { textFieldState.clearText(); onCollapse() },
            ) {
                Icon(painterResource(R.drawable.back), stringResource(R.string.go_back))
            }

            SearchBarValue.Collapsed -> Icon(
                painterResource(R.drawable.pot), contentDescription = null
            )
        }
    },
    trailingIcon = {
        when {
            textFieldState.text.isNotEmpty() -> IconButton(onClick = { textFieldState.clearText() }) {
                Icon(painterResource(R.drawable.close), stringResource(R.string.cd_cancel))
            }

            searchBarState.targetValue == SearchBarValue.Collapsed -> CsvMenuActions(
                onExport, onImport
            )
        }
    },
)
