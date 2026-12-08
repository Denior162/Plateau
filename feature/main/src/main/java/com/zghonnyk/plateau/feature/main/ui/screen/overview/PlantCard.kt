package com.zghonnyk.plateau.feature.main.ui.screen.overview

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage
import com.zghonnyk.domain.SpeciesName
import com.zghonnyk.domain.state.DELETE_DELAY_MS
import com.zghonnyk.plateau.feature.main.R
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.L3
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.Level
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestButton
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestCard
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestGroupRow
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestScope
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.S
import com.zghonnyk.plateau.feature.main.ui.state.PlantUi
import com.zghonnyk.ui.theme.spacing
import java.io.File

sealed interface PlantCardState {
    data object Default : PlantCardState
    data class Deletion(val deadlineMs: Long) : PlantCardState
}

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
    modifier: Modifier = Modifier,
) = NestGroupRow(modifier = modifier) { s ->
    val active = state is PlantCardState.Default

    if (photoFile == null) s.AddPhotoButton(onPicked = onAddPhoto, enabled = active)

    s.NestCard(
        onClick = onSelect,
        enabled = active,
        colors = plantCardColors(
            isReadyForAction = plant.isReadyForAction,
            isMatched = isMatched,
        ),
        modifier = Modifier.weight(1f),
    ) {
        NestGroupRow(modifier = Modifier.fillMaxWidth()) {
            if (photoFile != null) PlantPhoto(photoFile, spacing.huge)
            Column(Modifier.weight(1f)) {
                Text(plant.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = when (val species = plant.species) {
                        is SpeciesName.Known -> species.value
                        SpeciesName.Unknown -> stringResource(R.string.unknown_species_label)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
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

        is PlantCardState.Deletion -> s.NestButton(onClick = onUndoDelete) {
            Text(stringResource(R.string.undo_delete))
        }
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
fun <P : Level> NestScope<S<P>>.PlantPhoto(file: File, size: Dp) = AsyncImage(
    model = file,
    contentDescription = null,
    contentScale = ContentScale.Crop,
    modifier = Modifier
        .size(size)
        .clip(shape),
)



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
private const val HOURS_PER_DAY = 24
@Composable
private fun Long.formatElapsedTime(): String = when {
    this >= HOURS_PER_DAY -> stringResource(R.string.elapsed_days, this / HOURS_PER_DAY)
    else -> stringResource(R.string.elapsed_hours, this)
}

private fun remainingMs(deadlineMs: Long): Long =
    (deadlineMs - System.currentTimeMillis()).coerceIn(0L, DELETE_DELAY_MS)

private fun fractionLeft(deadlineMs: Long): Float =
    remainingMs(deadlineMs) / DELETE_DELAY_MS.toFloat()
