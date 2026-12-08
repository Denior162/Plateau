package com.zghonnyk.plateau.feature.main.ui.screen.overview

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zghonnyk.domain.PlantId
import com.zghonnyk.domain.state.PendingDelete
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.L4
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.NestScope
import com.zghonnyk.plateau.feature.main.ui.nesting_experiments.inner
import com.zghonnyk.plateau.feature.main.ui.screen.rememberPhotoFile
import com.zghonnyk.plateau.feature.main.ui.state.PlantUi
import com.zghonnyk.ui.theme.spacing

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