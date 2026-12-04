package com.argorice.repairflow.ui.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.core.asString
import com.argorice.repairflow.data.auth.Session
import com.argorice.repairflow.feature.login.LoginScreen
import com.argorice.repairflow.ui.components.ButtonKind
import com.argorice.repairflow.ui.components.LogoMark
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.theme.Rf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Stage { Boot, SignedOut, SignedIn }

@Composable
fun RepairFlowRoot() {
    val container = LocalAppContainer.current
    val session by container.auth.session.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { container.auth.restore() }

    val stage = when (session) {
        is Session.Restoring -> Stage.Boot
        Session.SignedOut -> Stage.SignedOut
        is Session.SignedIn -> Stage.SignedIn
    }

    Box(Modifier.fillMaxSize().background(Rf.colors.canvas)) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(180)) },
            label = "stage",
        ) { current ->
            when (current) {
                Stage.Boot -> BootScreen(error = (session as? Session.Restoring)?.error)
                Stage.SignedOut -> LoginScreen()
                Stage.SignedIn -> MainShell()
            }
        }
    }
}

/**
 * Native-style launch screen: the turning nut, nothing else. Text appears only when the wait
 * gets long, and says what we are waiting for — the free demo server waking up.
 */
@Composable
private fun BootScreen(error: UiText?) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val c = Rf.colors
    var slow by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(3000)
        slow = true
    }

    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LogoMark(markSize = 72.dp, turning = error == null)

            Spacer(Modifier.height(28.dp))

            AnimatedVisibility(visible = error != null || slow, enter = fadeIn(tween(400)), exit = fadeOut()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (error != null) {
                        Text(
                            stringResource(R.string.boot_failed_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = c.ink,
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        text = error?.asString() ?: stringResource(R.string.boot_waking),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.ink3,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    if (error != null) {
                        Spacer(Modifier.height(18.dp))
                        RfButton(
                            text = stringResource(R.string.action_retry),
                            onClick = { scope.launch { container.auth.restore() } },
                            kind = ButtonKind.Secondary,
                            compact = true,
                        )
                    }
                }
            }
        }
    }
}
