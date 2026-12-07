package com.zghonnyk.plateau.ui.state.viewmodel

import android.net.Uri

sealed interface UiText {
    data class DynamicString(val value: String) : UiText
    data class Resource(
        val resId: Int, val args: List<Any>
    ) : UiText

    fun asString(context: android.content.Context): String = when (this) {
        is DynamicString -> value
        is Resource -> context.getString(resId, *args.toTypedArray())
    }
}

sealed interface PlantEffect {
    data class ShowMessage(val text: UiText) : PlantEffect
    data class CopyToClipboard(val label: String, val text: String) : PlantEffect
    data class OpenOrSharePdf(val uri: Uri) : PlantEffect
}