package com.argorice.repairflow.ui.shell

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.staticCompositionLocalOf

/** Width class of the window: drives bottom bar vs rail and single vs two panes. */
enum class ShellLayout { Compact, Medium, Expanded }

val LocalShellLayout = staticCompositionLocalOf { ShellLayout.Compact }

/** Insets a screen still has to handle itself, after the shell took its share (bottom bar or rail). */
val LocalScreenInsets = staticCompositionLocalOf { WindowInsets(0, 0, 0, 0) }
