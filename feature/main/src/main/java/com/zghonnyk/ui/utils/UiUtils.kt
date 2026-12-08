package com.zghonnyk.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zghonnyk.domain.SpeciesName
import com.zghonnyk.plateau.feature.main.R

@Composable
fun SpeciesName.displayName(): String = when (this) {
    is SpeciesName.Known -> value
    SpeciesName.Unknown -> stringResource(R.string.unknown_species_label)
}