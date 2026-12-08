package com.zghonnyk.plateau.feature.main.ui.screen.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.zghonnyk.domain.state.PlantState
import com.zghonnyk.plateau.feature.main.R
import com.zghonnyk.ui.theme.spacing

@Composable
fun EditPlantDialog(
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