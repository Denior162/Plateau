package com.zghonnyk.plateau.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.toClipEntry
import com.zghonnyk.plateau.R
import com.zghonnyk.plateau.ui.state.viewmodel.PlantEffect
import com.zghonnyk.plateau.ui.state.viewmodel.PlantsViewModel

@Composable
fun EffectsHandler(viewModel: PlantsViewModel) {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val resources = LocalResources.current
    LaunchedEffect(viewModel) {
        viewModel.uiEffects.collect { effect ->
            when (effect) {
                is PlantEffect.CopyToClipboard -> clipboard.setClipEntry(
                    ClipData.newPlainText(effect.label, effect.text).toClipEntry()
                )
                is PlantEffect.ShowMessage -> Toast.makeText(
                    context,
                    effect.text.asString(context),
                    Toast.LENGTH_SHORT,
                ).show()

                is PlantEffect.OpenOrSharePdf -> {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(effect.uri, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, effect.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(
                        viewIntent,
                        resources.getString(R.string.report_share_chooser_title)
                    ).apply {
                        putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(shareIntent))
                    }
                    try {
                        context.startActivity(chooser)
                    } catch (_: ActivityNotFoundException) {
                        context.startActivity(
                            Intent.createChooser(
                                shareIntent,
                                resources.getString(R.string.report_share_chooser_title)
                            )
                        )
                    }
                }
            }
        }
    }
}