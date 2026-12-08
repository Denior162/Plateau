package com.zghonnyk.plateau.feature.main.ui.screen.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.zghonnyk.domain.FilterDateField
import com.zghonnyk.domain.state.PlantState
import com.zghonnyk.plateau.feature.main.R
import com.zghonnyk.plateau.feature.main.ui.components.MeasurementDateTimePicker
import com.zghonnyk.ui.theme.spacing
import java.time.Instant
import java.time.ZoneId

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
