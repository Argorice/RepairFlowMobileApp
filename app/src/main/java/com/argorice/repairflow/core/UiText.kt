package com.argorice.repairflow.core

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Text resolved in the UI, so view models never hold a Context or a fixed language.
 * Arguments may themselves be [UiText] (e.g. a status label inside an event message).
 */
sealed interface UiText {
    data class Plain(val value: String) : UiText

    class Res(@StringRes val id: Int, vararg val args: Any) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Plain -> value
    is UiText.Res -> {
        val resolved = args.map { arg -> if (arg is UiText) arg.asString() else arg }
        stringResource(id, *resolved.toTypedArray())
    }
}

fun UiText.resolve(context: Context): String = when (this) {
    is UiText.Plain -> value
    is UiText.Res -> context.getString(id, *args.map { arg -> if (arg is UiText) arg.resolve(context) else arg }.toTypedArray())
}
