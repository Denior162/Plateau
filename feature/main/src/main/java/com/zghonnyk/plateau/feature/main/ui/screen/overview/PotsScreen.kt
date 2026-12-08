package com.zghonnyk.plateau.feature.main.ui.screen.overview

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.state.PendingDelete
import com.zghonnyk.domain.state.PlantIntent
import com.zghonnyk.domain.state.PlantSort
import com.zghonnyk.domain.state.PlantState
import com.zghonnyk.plateau.feature.main.R
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestRoot
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.inner
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.nestPaddingHorizontal
import com.zghonnyk.plateau.feature.main.ui.state.PlantUi
import com.zghonnyk.ui.theme.spacing
import kotlinx.coroutines.flow.distinctUntilChanged


@Composable
fun PotsScreen(
    plants: List<PlantUi>,
    sort: PlantSort,
    onChangeSort: (PlantSort) -> Unit,
    isFilterActive: Boolean,
    onOpenFilter: () -> Unit,
    filteringPlants: PlantState.FilteringPlants?,
    onFilterIntent: (PlantIntent.Filter) -> Unit,
    editingPlant: PlantState.EditingName?,
    onSelect: (PlantId) -> Unit,
    onEdit: (PlantId) -> Unit,
    onDelete: (PlantId) -> Unit,
    onAddPlantClick: () -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
    onSave: (String) -> Unit,
    onCancelEdit: () -> Unit,
    onToggleDropdown: (Boolean) -> Unit,
    onSelectSpecies: (Long?) -> Unit,
    pendingDeletes: List<PendingDelete>,
    onUndoDelete: (PlantId) -> Unit,
    onAddPhoto: (PlantId, Uri) -> Unit,
    matchedIds: Set<PlantId>,
    onSearchQueryChange: (String) -> Unit,
    onOpenSpecies: () -> Unit,
    onOpenStats: () -> Unit
) {
    val searchBarState = rememberSearchBarState()
    val searchFieldState = rememberTextFieldState()
    LaunchedEffect(searchFieldState) {
        snapshotFlow { searchFieldState.text.toString() }.distinctUntilChanged()
            .collect(onSearchQueryChange)
    }
    val lazyListState = rememberLazyListState()
    val isFabExpanded by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset == 0
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            PlantsSearchTopBar(
                searchBarState = searchBarState,
                textFieldState = searchFieldState,
                onExport = onExport,
                onImport = onImport,
                plants = plants,
                onSelectPlant = onSelect,
                modifier = Modifier,
                sort = sort,
                onChangeSort = onChangeSort,
                matchedIds = matchedIds,
                isFilterActive = isFilterActive,
                onOpenFilter = onOpenFilter,
            )
        },
        floatingActionButton = {
            Column {
                FilledIconButton(onClick = onOpenStats) {
                    Icon(
                        painter = painterResource(R.drawable.analytics),
                        contentDescription = "Статистика догляду",
                    )
                }
                Button(onOpenSpecies) {
                    Text(stringResource(R.string.species_guide))
                }
                AddPlantFab(
                    onClick = onAddPlantClick, expanded = isFabExpanded
                )
            }

        },
    ) { innerPadding ->
        NestRoot {
            inner().PotsContent(
                modifier = Modifier
                    .padding(innerPadding)
                    .nestPaddingHorizontal(this),
                plants = plants,
                matchedIds = matchedIds,
                pendingDeletes = pendingDeletes,
                onSelect = onSelect,
                onEdit = onEdit,
                onDelete = onDelete,
                onUndoDelete = onUndoDelete,
                lazyListState = lazyListState,
                onAddPhoto = onAddPhoto,
            )
        }


        editingPlant?.let {
            EditPlantDialog(
                editing = it,
                onToggleDropdown = onToggleDropdown,
                onSelectSpecies = onSelectSpecies,
                onSave = onSave,
                onCancel = onCancelEdit,
            )
        }

        filteringPlants?.let { modal ->
            FilterPlantsDialog(
                modal = modal,
                onToggleSpecies = { id -> onFilterIntent(PlantIntent.Filter.ToggleSpecies(id)) },
                onToggleOnlyWithPhoto = { onFilterIntent(PlantIntent.Filter.ToggleOnlyWithPhoto) },
                onOpenDatePicker = { field -> onFilterIntent(PlantIntent.Filter.OpenDatePicker(field)) },
                onDismissDatePicker = { onFilterIntent(PlantIntent.Filter.DismissDatePicker) },
                onSelectDate = { ms -> onFilterIntent(PlantIntent.Filter.SelectDate(ms)) },
                onClearDate = { field -> onFilterIntent(PlantIntent.Filter.ClearDate(field)) },
                onApply = { onFilterIntent(PlantIntent.Filter.Apply) },
                onClear = { onFilterIntent(PlantIntent.Filter.Clear) },
                onDismiss = { onFilterIntent(PlantIntent.Filter.Apply) },
            )
        }
    }
}

@Composable
fun AddPlantFab(onClick: () -> Unit, expanded: Boolean) = ExtendedFloatingActionButton(
    onClick = onClick,
    expanded = expanded,
    icon = { Icon(painterResource(R.drawable.add), contentDescription = null) },
    text = { Text(stringResource(R.string.add_plant)) },
)













@Composable
private fun PlantNameField(state: TextFieldState) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    OutlinedTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
    )
}

@Composable
private fun SpeciesDropdown(
    editing: PlantState.EditingName,
    onToggle: (Boolean) -> Unit,
    onSelect: (Long?) -> Unit,
) = ExposedDropdownMenuBox(
    expanded = editing.isDropdownExpanded,
    onExpandedChange = onToggle,
    modifier = Modifier.fillMaxWidth(),
) {
    OutlinedTextField(
        value = editing.speciesList.find { it.id.value == editing.selectedSpeciesId }?.latinName
            ?: stringResource(R.string.unknown_species_label),
        onValueChange = {},
        readOnly = true,
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(editing.isDropdownExpanded) },
        modifier = Modifier
            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            .fillMaxWidth(),
    )
    ExposedDropdownMenu(
        expanded = editing.isDropdownExpanded,
        onDismissRequest = { onToggle(false) },
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.unknown_species_label)) },
            onClick = { onSelect(null) },
        )
        editing.speciesList.forEach { species ->
            DropdownMenuItem(
                text = { Text(species.latinName) },
                onClick = { onSelect(species.id.value) },
            )
        }
    }
}




@Composable
fun highlightQuery(
    text: String,
    query: String,
    highlightBackground: Color = MaterialTheme.colorScheme.primaryContainer,
    highlightContent: Color = MaterialTheme.colorScheme.onPrimaryContainer,
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return AnnotatedString(text)

    return buildAnnotatedString {
        var startIndex = 0
        while (startIndex < text.length) {
            val matchIndex = text.indexOf(cleanQuery, startIndex, ignoreCase = true)
            if (matchIndex == -1) {
                append(text.substring(startIndex))
                break
            }
            if (matchIndex > startIndex) {
                append(text.substring(startIndex, matchIndex))
            }
            withStyle(
                SpanStyle(
                    background = highlightBackground,
                    color = highlightContent,
                    fontWeight = FontWeight.Bold,
                )
            ) {
                append(text.substring(matchIndex, matchIndex + cleanQuery.length))
            }
            startIndex = matchIndex + cleanQuery.length
        }
    }
}