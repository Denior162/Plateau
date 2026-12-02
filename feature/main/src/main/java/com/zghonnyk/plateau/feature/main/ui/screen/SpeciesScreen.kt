package com.zghonnyk.plateau.feature.main.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zghonnyk.domain.Species
import com.zghonnyk.domain.SpeciesFilter
import com.zghonnyk.domain.SpeciesId
import com.zghonnyk.domain.state.SpeciesSort
import com.zghonnyk.plateau.feature.main.R

@Composable
fun SpeciesScreen(
    speciesList: List<Species>,
    sort: SpeciesSort,
    filter: SpeciesFilter,
    searchQuery: String,
    matchedIds: Set<SpeciesId>,
    onSearchQueryChange: (String) -> Unit,
    onChangeSort: (SpeciesSort) -> Unit,
    onOpenFilter: () -> Unit,
    onOpenCreate: () -> Unit,
    onEditSpecies: (Species) -> Unit,
    onDeleteSpecies: (Species) -> Unit,
    onBack: () -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Species?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.species_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.back),
                            contentDescription = "повернутися",
                        )
                    }
                },
                actions = {
                    FilterChip(
                        selected = filter.isActive,
                        onClick = onOpenFilter,
                        label = { Text("Фільтр") },
                    )
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onOpenCreate) {
                Text("+")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text("Пошук виду (назва, родина)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            SpeciesSortBar(
                currentSort = sort,
                onChangeSort = onChangeSort,
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(speciesList, key = { it.id.value }) { species ->
                    SpeciesCard(
                        species = species,
                        isHighlighted = searchQuery.isNotBlank() && species.id in matchedIds,
                        onEdit = { onEditSpecies(species) },
                        onRequestDelete = { pendingDelete = species },
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Видалити вид?") },
            text = { Text("Видалити «${target.name}» зі списку видів?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteSpecies(target)
                    },
                ) {
                    Text("Видалити")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Скасувати")
                }
            },
        )
    }
}

@Composable
private fun SpeciesCard(
    species: Species,
    isHighlighted: Boolean,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
) = Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
        containerColor = if (isHighlighted) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
    ),
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = species.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.species_id_format, species.id.value),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        species.commonName?.let {
            Text(text = it, style = MaterialTheme.typography.bodyMedium)
        }
        species.family?.let {
            Text(text = "Родина: $it", style = MaterialTheme.typography.bodySmall)
        }
        species.targetPotType?.let {
            Text(text = "Горщик: $it", style = MaterialTheme.typography.bodySmall)
        }
        species.wateringMethod?.let {
            Text(text = "Полив: $it", style = MaterialTheme.typography.bodySmall)
        }
        species.maxIntervalDays?.let {
            Text(
                text = "Макс. інтервал: $it дн.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onEdit) {
                Text("Редагувати")
            }
            TextButton(onClick = onRequestDelete) {
                Text("Видалити")
            }
        }
    }
}


@Composable
private fun SpeciesSortBar(
    currentSort: SpeciesSort,
    onChangeSort: (SpeciesSort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Button(onClick = { expanded = true }) {
            Text(text = "Сортування: ${currentSort.label()}")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            SpeciesSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label()) },
                    onClick = {
                        expanded = false
                        onChangeSort(option)
                    },
                )
            }
        }
    }
}

private fun SpeciesSort.label(): String = when (this) {
    SpeciesSort.NAME_ASC -> "Назва (А → Я)"
    SpeciesSort.NAME_DESC -> "Назва (Я → А)"
    SpeciesSort.INTERVAL_ASC -> "Інтервал (↑)"
    SpeciesSort.INTERVAL_DESC -> "Інтервал (↓)"
}

@Composable
fun FilterSpeciesDialog(
    draft: SpeciesFilter,
    potTypeOptions: List<String>,
    wateringMethodOptions: List<String>,
    onTogglePotType: (String) -> Unit,
    onToggleWateringMethod: (String) -> Unit,
    onChangeMinInterval: (Int?) -> Unit,
    onChangeMaxInterval: (Int?) -> Unit,
    onApplyFilter: () -> Unit,
    onClearFilter: () -> Unit,
    onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Фільтрація видів") },
    text = {
        FilterSpeciesContent(
            draft = draft,
            potTypeOptions = potTypeOptions,
            wateringMethodOptions = wateringMethodOptions,
            onTogglePotType = onTogglePotType,
            onToggleWateringMethod = onToggleWateringMethod,
            onChangeMinInterval = onChangeMinInterval,
            onChangeMaxInterval = onChangeMaxInterval,
        )
    },
    confirmButton = {
        TextButton(onClick = onApplyFilter) {
            Text("Накласти фільтр")
        }
    },
    dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onClearFilter) {
                Text("Зняти фільтр")
            }
            TextButton(onClick = onDismiss) {
                Text("Скасувати")
            }
        }
    },
)

@Composable
private fun FilterSpeciesContent(
    draft: SpeciesFilter,
    potTypeOptions: List<String>,
    wateringMethodOptions: List<String>,
    onTogglePotType: (String) -> Unit,
    onToggleWateringMethod: (String) -> Unit,
    onChangeMinInterval: (Int?) -> Unit,
    onChangeMaxInterval: (Int?) -> Unit,
) = Column(
    modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    OptionCheckboxesSection(
        sectionTitle = "Тип горщика",
        options = potTypeOptions,
        selected = draft.potTypes,
        onToggle = onTogglePotType,
    )
    OptionCheckboxesSection(
        sectionTitle = "Спосіб поливу",
        options = wateringMethodOptions,
        selected = draft.wateringMethods,
        onToggle = onToggleWateringMethod,
    )
    IntervalRangeSection(
        minIntervalDays = draft.minIntervalDays,
        maxIntervalDays = draft.maxIntervalDays,
        onChangeMinInterval = onChangeMinInterval,
        onChangeMaxInterval = onChangeMaxInterval,
    )
}

@Composable
private fun OptionCheckboxesSection(
    sectionTitle: String,
    options: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
) = Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    Text(text = sectionTitle, style = MaterialTheme.typography.titleSmall)
    options.forEach { option ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = option in selected,
                onCheckedChange = { onToggle(option) },
            )
            Text(
                text = option,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
private fun IntervalRangeSection(
    minIntervalDays: Int?,
    maxIntervalDays: Int?,
    onChangeMinInterval: (Int?) -> Unit,
    onChangeMaxInterval: (Int?) -> Unit,
) {
    var minText by remember(minIntervalDays) {
        mutableStateOf(minIntervalDays?.toString() ?: "")
    }
    var maxText by remember(maxIntervalDays) {
        mutableStateOf(maxIntervalDays?.toString() ?: "")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Макс. інтервал поливу (днів)",
            style = MaterialTheme.typography.titleSmall,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = minText,
                onValueChange = { raw ->
                    val digitsOnly = raw.filter { it.isDigit() }
                    minText = digitsOnly
                    onChangeMinInterval(digitsOnly.toIntOrNull())
                },
                label = { Text("Від") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = maxText,
                onValueChange = { raw ->
                    val digitsOnly = raw.filter { it.isDigit() }
                    maxText = digitsOnly
                    onChangeMaxInterval(digitsOnly.toIntOrNull())
                },
                label = { Text("До") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun SpeciesEditorDialog(
    title: String,
    nameInput: String,
    familyInput: String,
    commonNameInput: String,
    targetPotTypeInput: String?,
    wateringMethodInput: String?,
    maxIntervalDaysInput: String,
    originInput: String,
    sourceInput: String,
    potTypeOptions: List<String>,
    wateringMethodOptions: List<String>,
    onNameChange: (String) -> Unit,
    onFamilyChange: (String) -> Unit,
    onCommonNameChange: (String) -> Unit,
    onTargetPotTypeChange: (String?) -> Unit,
    onWateringMethodChange: (String?) -> Unit,
    onMaxIntervalDaysChange: (String) -> Unit,
    onOriginChange: (String) -> Unit,
    onSourceChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = onNameChange,
                label = { Text("Латинська назва *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = commonNameInput,
                onValueChange = onCommonNameChange,
                label = { Text("Звичайна назва") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = familyInput,
                onValueChange = onFamilyChange,
                label = { Text("Родина") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            SpeciesDropdownField(
                label = "Тип горщика",
                selectedValue = targetPotTypeInput,
                options = potTypeOptions,
                onSelect = onTargetPotTypeChange,
            )
            SpeciesDropdownField(
                label = "Спосіб поливу",
                selectedValue = wateringMethodInput,
                options = wateringMethodOptions,
                onSelect = onWateringMethodChange,
            )
            OutlinedTextField(
                value = maxIntervalDaysInput,
                onValueChange = { raw -> onMaxIntervalDaysChange(raw.filter { it.isDigit() }) },
                label = { Text("Макс. інтервал поливу (днів)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = originInput,
                onValueChange = onOriginChange,
                label = { Text("Походження") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = sourceInput,
                onValueChange = onSourceChange,
                label = { Text("Джерело") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    },
    confirmButton = {
        TextButton(
            onClick = onSave,
            enabled = nameInput.isNotBlank(),
        ) {
            Text("Зберегти")
        }
    },
    dismissButton = {
        TextButton(onClick = onDismiss) {
            Text("Скасувати")
        }
    },
)

@Composable
private fun SpeciesDropdownField(
    label: String,
    selectedValue: String?,
    options: List<String>,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedValue ?: "Не вибрано",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                TextButton(onClick = { expanded = true }) {
                    Text("▾")
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("Не вибрано") },
                onClick = {
                    expanded = false
                    onSelect(null)
                },
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}