package com.zghonnyk.plateau.feature.main.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage
import com.zghonnyk.domain.FilterDateField
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.state.DELETE_DELAY_MS
import com.zghonnyk.domain.state.PendingDelete
import com.zghonnyk.domain.state.PlantIntent
import com.zghonnyk.domain.state.PlantSort
import com.zghonnyk.domain.state.PlantState
import com.zghonnyk.domain.state.SortDirection
import com.zghonnyk.plateau.feature.main.R
import com.zghonnyk.plateau.feature.main.ui.components.MeasurementDateTimePicker
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.L3
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.L4
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.Level
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestButton
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestCard
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestGroupRow
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestRoot
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestScope
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.S
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.inner
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.nestPaddingHorizontal
import com.zghonnyk.plateau.feature.main.ui.state.PlantUi
import com.zghonnyk.ui.theme.Nest
import com.zghonnyk.ui.theme.spacing
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId

private const val CSV_FILE_NAME = "plateau.csv"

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
            Column() {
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
fun CsvMenu(onExport: () -> Unit, onImport: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(painterResource(R.drawable.upload), contentDescription = null)
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.export_csv)) },
            onClick = { open = false; onExport() })
        DropdownMenuItem(
            text = { Text(stringResource(R.string.import_csv)) },
            onClick = { open = false; onImport() })
    }
}

@Composable
fun CsvMenuActions(
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
) {
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(onExport) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImport) }

    CsvMenu(
        onExport = { exportLauncher.launch(CSV_FILE_NAME) },
        onImport = { importLauncher.launch(CSV_MIME_TYPES) },
    )
}

private val CSV_MIME_TYPES = arrayOf(
    "text/csv",
    "text/comma-separated-values",
    "text/plain",
    "application/vnd.ms-excel",
)

@Preview
@Composable
private fun CsvMenuPreview() = CsvMenu(onExport = {}, onImport = {})


@StringRes
private fun PlantSort.labelRes(): Int = when (this) {
    is PlantSort.ByWeightingInterval -> R.string.sort_by_interval
    is PlantSort.ByName -> R.string.sort_by_name
    is PlantSort.ByLastWeighed -> R.string.sort_by_last_weighed
}

@Composable
private fun PlantSort.label(): String = stringResource(labelRes())

private fun SortDirection.toggle(): SortDirection =
    if (this == SortDirection.Asc) SortDirection.Desc else SortDirection.Asc

private fun SortDirection.arrow(): String = if (this == SortDirection.Asc) "↑" else "↓"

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
                ), PlantSort.ByName(
                    if (sort is PlantSort.ByName) sort.direction else SortDirection.Asc
                ), PlantSort.ByLastWeighed(
                    if (sort is PlantSort.ByLastWeighed) sort.direction else SortDirection.Desc
                )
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
                        val nextSort: PlantSort = when {
                            !isSelected -> option
                            sort is PlantSort.ByWeightingInterval -> sort.copy(direction = sort.direction.toggle())
                            sort is PlantSort.ByName -> sort.copy(direction = sort.direction.toggle())
                            sort is PlantSort.ByLastWeighed -> sort.copy(direction = sort.direction.toggle())
                            else -> option
                        }
                        expanded = false
                        onChangeSort(nextSort)
                    },
                )
            }
        }
    }
}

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
fun FilterPlantsDialog(
    modal: PlantState.FilteringPlants,
    onToggleSpecies: (Long) -> Unit,
    onToggleOnlyWithPhoto: () -> Unit,
    onOpenDatePicker: (FilterDateField) -> Unit,
    onDismissDatePicker: () -> Unit,
    onSelectDate: (Long) -> Unit,
    onClearDate: (FilterDateField) -> Unit,
    onApply: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.filter_dialog_title)) },
    text = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            CheckboxRow(
                label = stringResource(R.string.filter_only_with_photo),
                checked = modal.draft.onlyWithPhoto,
                onClick = onToggleOnlyWithPhoto,
            )
            HorizontalDivider()
            Text(
                text = stringResource(R.string.filter_acquired_date_title),
                style = MaterialTheme.typography.labelLarge,
            )
            DateRangeRow(
                label = stringResource(R.string.filter_date_from),
                timestampMs = modal.draft.acquiredFromMs,
                onPick = { onOpenDatePicker(FilterDateField.From) },
                onClear = { onClearDate(FilterDateField.From) },
            )
            DateRangeRow(
                label = stringResource(R.string.filter_date_to),
                timestampMs = modal.draft.acquiredToMs,
                onPick = { onOpenDatePicker(FilterDateField.To) },
                onClear = { onClearDate(FilterDateField.To) },
            )
            HorizontalDivider()
            Text(
                text = stringResource(R.string.filter_species_title),
                style = MaterialTheme.typography.labelLarge,
            )
            modal.speciesList.forEach { species ->
                CheckboxRow(
                    label = species.latinName,
                    checked = species.id.value in modal.draft.speciesIds,
                    onClick = { onToggleSpecies(species.id.value) },
                )
            }
        }
        if (modal.activeDatePicker != null) {
            MeasurementDateTimePicker(
                onDismiss = onDismissDatePicker,
                onDateTimeSelected = { instant -> onSelectDate(instant.toEpochMilli()) },
            )
        }
    },
    confirmButton = {
        TextButton(onClick = onApply) {
            Text(stringResource(R.string.filter_apply_button))
        }
    },
    dismissButton = {
        TextButton(onClick = onClear) {
            Text(stringResource(R.string.filter_clear_button))
        }
    },
)

@Composable
private fun CheckboxRow(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick),
    verticalAlignment = Alignment.CenterVertically,
) {
    Checkbox(checked = checked, onCheckedChange = { onClick() })
    Text(text = label, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun DateRangeRow(
    label: String,
    timestampMs: Long?,
    onPick: () -> Unit,
    onClear: () -> Unit,
) = Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    TextButton(onClick = onPick) {
        val formatted = timestampMs?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        } ?: stringResource(R.string.filter_date_any)
        Text("$label: $formatted")
    }
    if (timestampMs != null) {
        TextButton(onClick = onClear) {
            Text("✕")
        }
    }
}

private fun filterPlants(plants: List<PlantUi>, query: CharSequence): List<PlantUi> =
    if (query.isBlank()) plants
    else plants.filter {
        it.name.contains(query, ignoreCase = true) || it.latinName.contains(
            query, ignoreCase = true
        )
    }

private val SEARCH_PHOTO_NEST = Nest(2)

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
                                rememberPhotoFile(plant.plantPhoto)?.let {
                                    PlantPhoto(it, spacing.large, SEARCH_PHOTO_NEST.innerShape)
                                }
                            },
                supportingContent = { Text(highlightQuery(plant.latinName, query)) },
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

@Composable
fun AddPlantFab(onClick: () -> Unit, expanded: Boolean) = ExtendedFloatingActionButton(
    onClick = onClick,
    expanded = expanded,
    icon = { Icon(painterResource(R.drawable.add), contentDescription = null) },
    text = { Text(stringResource(R.string.add_plant)) },
)

private const val HOURS_PER_DAY = 24

sealed interface PlantCardState {
    data object Default : PlantCardState
    data class Deletion(val deadlineMs: Long) : PlantCardState
}

@Composable
private fun Long.formatElapsedTime(): String = when {
    this >= HOURS_PER_DAY -> stringResource(R.string.elapsed_days, this / HOURS_PER_DAY)
    else -> stringResource(R.string.elapsed_hours, this)
}

@Composable
private fun plantCardColors(
    isReadyForAction: Boolean,
    isMatched: Boolean,
): CardColors = when {
    isMatched -> MaterialTheme.colorScheme.secondaryContainer
    isReadyForAction -> MaterialTheme.colorScheme.tertiaryContainer
    else -> CardDefaults.cardColors().containerColor
}.let { container ->
    CardDefaults.cardColors(
        containerColor = container,
        disabledContainerColor = container,
        disabledContentColor = contentColorFor(container),
    )
}

@Composable
fun NestScope<L4>.PotsContent(
    modifier: Modifier,
    plants: List<PlantUi>,
    matchedIds: Set<PlantId>,
    pendingDeletes: List<PendingDelete>,
    onSelect: (PlantId) -> Unit,
    onEdit: (PlantId) -> Unit,
    onDelete: (PlantId) -> Unit,
    onUndoDelete: (PlantId) -> Unit,
    onAddPhoto: (PlantId, Uri) -> Unit,
    lazyListState: LazyListState,
) = LazyColumn(
    modifier = modifier.fillMaxSize(),
    state = lazyListState,
    verticalArrangement = Arrangement.spacedBy(padding),
    contentPadding = PaddingValues(bottom = spacing.massive),
) {
    items(items = plants, key = { it.id.value }) { plant ->
        inner().PlantItem(
            plant = plant,
            isMatched = plant.id in matchedIds,
            photoFile = rememberPhotoFile(plant.plantPhoto),
            state = pendingDeletes.firstOrNull { it.plantId == plant.id }
                ?.let { PlantCardState.Deletion(it.deadlineMs) } ?: PlantCardState.Default,
            onSelect = { onSelect(plant.id) },
            onEdit = { onEdit(plant.id) },
            onDelete = { onDelete(plant.id) },
            onUndoDelete = { onUndoDelete(plant.id) },
            onAddPhoto = { uri -> onAddPhoto(plant.id, uri) },
            modifier = Modifier,
        )
    }
}

@Composable
private fun <P : Level> NestScope<S<P>>.AddPhotoButton(
    onPicked: (Uri) -> Unit,
    enabled: Boolean,
) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onPicked) }

    FilledTonalIconButton(
        onClick = { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        enabled = enabled,
        modifier = Modifier.size(spacing.huge),
        shape = shape,
    ) {
        Icon(painterResource(R.drawable.add_photo), stringResource(R.string.add_photo))
    }
}

@Composable
private fun PlantPhoto(file: File, size: Dp, shape: Shape) = AsyncImage(
    model = file,
    contentDescription = null,
    contentScale = ContentScale.Crop,
    modifier = Modifier
        .size(size)
        .clip(shape),
)

@Composable
fun NestScope<L3>.PlantItem(
    plant: PlantUi,
    isMatched: Boolean,
    photoFile: File?,
    state: PlantCardState,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUndoDelete: () -> Unit,
    onAddPhoto: (Uri) -> Unit,
    modifier: Modifier,
) = NestGroupRow(Alignment.Start, modifier, Alignment.CenterVertically) { s ->
    val active = state is PlantCardState.Default

    if (photoFile == null) s.AddPhotoButton(onPicked = onAddPhoto, enabled = active)

    NestCard(
        s = s,
        onClick = onSelect,
        enabled = active,
        colors = plantCardColors(
            isReadyForAction = plant.isReadyForAction,
            isMatched = isMatched,
        ),
        modifier = Modifier.weight(1f),
    ) { _ ->
        s.NestGroupRow(Alignment.Start, Modifier.fillMaxWidth(), Alignment.CenterVertically) { l1 ->
            if (photoFile != null) PlantPhoto(photoFile, spacing.huge, l1.shape)
            Column(Modifier.weight(1f)) {
                Text(plant.name, style = MaterialTheme.typography.bodyLarge)
                Text(plant.latinName, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = plant.hoursLeft?.formatElapsedTime()
                        ?: stringResource(R.string.weighting_interval_is_not_calculated),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (state is PlantCardState.Deletion) DeletionProgress(state.deadlineMs)
    }

    when (state) {
        PlantCardState.Default -> {
            FilledIconButton(
                onClick = onEdit,
                shape = s.shape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) { Icon(painterResource(R.drawable.edit), stringResource(R.string.cd_edit_plant)) }
            FilledIconButton(
                onClick = onDelete,
                shape = s.shape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) { Icon(painterResource(R.drawable.delete), stringResource(R.string.cd_delete_plant)) }
        }

        is PlantCardState.Deletion -> s.NestButton(onClick = onUndoDelete, modifier = Modifier) {
            Text(stringResource(R.string.undo_delete))
        }
    }
}

@Composable
private fun DeletionProgress(deadlineMs: Long) {
    val progress = remember(deadlineMs) { Animatable(fractionLeft(deadlineMs)) }
    LaunchedEffect(deadlineMs) {
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = remainingMs(deadlineMs).toInt(),
                easing = LinearEasing,
            ),
        )
    }
    LinearProgressIndicator(
        progress = { progress.value },
        modifier = Modifier
            .fillMaxWidth()
            .height(spacing.extraSmall)
            .graphicsLayer(scaleX = -1f),
    )
}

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
private fun EditPlantDialog(
    editing: PlantState.EditingName,
    onToggleDropdown: (Boolean) -> Unit,
    onSelectSpecies: (Long?) -> Unit,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val nameState = rememberTextFieldState(initialText = editing.nameInput)

    AlertDialog(

        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.edit_plant_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.medium),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PlantNameField(nameState)
                SpeciesDropdown(editing, onToggleDropdown, onSelectSpecies)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(nameState.text.toString()) },
                enabled = nameState.text.isNotBlank(),
            ) {
                Text(stringResource(R.string.save_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.cancel_button))
            }
        },
    )
}

private fun remainingMs(deadlineMs: Long): Long =
    (deadlineMs - System.currentTimeMillis()).coerceIn(0L, DELETE_DELAY_MS)

private fun fractionLeft(deadlineMs: Long): Float =
    remainingMs(deadlineMs) / DELETE_DELAY_MS.toFloat()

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