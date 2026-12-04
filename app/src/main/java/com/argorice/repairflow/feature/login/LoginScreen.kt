package com.argorice.repairflow.feature.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.asString
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.ui.components.ButtonKind
import com.argorice.repairflow.ui.components.IconTile
import com.argorice.repairflow.ui.components.LightStatusBarIcons
import com.argorice.repairflow.ui.components.LogoMark
import com.argorice.repairflow.ui.components.PasswordField
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.components.RfCard
import com.argorice.repairflow.ui.components.RfTextField
import com.argorice.repairflow.ui.components.labelRes
import com.argorice.repairflow.ui.components.tone
import com.argorice.repairflow.ui.theme.Rf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val HeroTop = Color(0xFF4F46E5)
private val HeroBottom = Color(0xFF3730A3)

@Composable
fun LoginScreen() {
    val container = LocalAppContainer.current
    val vm: LoginViewModel = viewModel { LoginViewModel(container.auth) }
    val state by vm.state.collectAsStateWithLifecycle()

    BoxWithConstraints(Modifier.fillMaxSize().background(Rf.colors.canvas)) {
        val wide = maxWidth >= 840.dp || (maxWidth >= 600.dp && maxWidth > maxHeight)

        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Hero(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = Modifier.windowInsetsPadding(WindowInsets.systemBars).padding(48.dp),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.systemBars)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Panel(state, vm, Modifier.widthIn(max = 440.dp))
                }
            }
        } else {
            LightStatusBarIcons(enabled = true)
            Column(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
            ) {
                Hero(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 56.dp),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .offset(y = (-28).dp)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(Rf.colors.canvas)
                        .padding(horizontal = 20.dp)
                        .padding(top = 24.dp)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Panel(state, vm, Modifier.widthIn(max = 520.dp))
                }
            }
        }
    }
}

@Composable
private fun Hero(modifier: Modifier, contentPadding: Modifier) {
    Box(modifier.background(Brush.linearGradient(listOf(HeroTop, HeroBottom), start = Offset.Zero, end = Offset(900f, 1400f)))) {
        HexPattern(Modifier.matchParentSize())
        Column(contentPadding) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoMark(markSize = 44.dp, inverted = true)
                Spacer(Modifier.width(12.dp))
                Text("RepairFlow", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.login_headline), style = MaterialTheme.typography.headlineLarge, color = Color.White)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.login_lead), style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.82f))
            Spacer(Modifier.height(22.dp))
            Feature(Icons.Rounded.CheckCircle, stringResource(R.string.login_feature_1))
            Feature(Icons.Rounded.Schedule, stringResource(R.string.login_feature_2))
            Feature(Icons.Rounded.FlashOn, stringResource(R.string.login_feature_3))
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, text: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Color.White)
    }
}

/** Faint hexagons — the logo's nut, repeated as a texture. */
@Composable
private fun HexPattern(modifier: Modifier) {
    Canvas(modifier) {
        val stroke = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
        val color = Color.White.copy(alpha = 0.07f)
        val specs = listOf(
            Triple(0.92f, 0.12f, 110.dp.toPx()),
            Triple(0.78f, 0.62f, 70.dp.toPx()),
            Triple(1.02f, 0.86f, 150.dp.toPx()),
            Triple(0.12f, 0.95f, 60.dp.toPx()),
        )
        specs.forEach { (fx, fy, r) ->
            val path = Path()
            for (i in 0 until 6) {
                val a = (30.0 + 60.0 * i) * PI / 180.0
                val x = size.width * fx + r * cos(a).toFloat()
                val y = size.height * fy + r * sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color, style = stroke)
        }
    }
}

@Composable
private fun Panel(state: LoginState, vm: LoginViewModel, modifier: Modifier) {
    val c = Rf.colors
    Column(modifier.fillMaxWidth().animateContentSize()) {
        Text(stringResource(R.string.login_demo_title), style = MaterialTheme.typography.headlineSmall, color = c.ink)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.login_demo_subtitle), style = MaterialTheme.typography.bodyMedium, color = c.ink2)
        Spacer(Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RoleCard(UserRole.Client, Icons.Rounded.Person, R.string.login_demo_client_hint, state, vm)
            RoleCard(UserRole.Technician, Icons.Rounded.Build, R.string.login_demo_technician_hint, state, vm)
            RoleCard(UserRole.Manager, Icons.Rounded.Dashboard, R.string.login_demo_manager_hint, state, vm)
        }

        AnimatedVisibility(visible = state.slow) {
            RfCard(Modifier.fillMaxWidth().padding(top = 12.dp), tone = c.warn, padding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HourglassEmpty, contentDescription = null, tint = c.warn.ink, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.login_waking), style = MaterialTheme.typography.bodySmall, color = c.warn.ink)
                }
            }
        }

        val error = state.error
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error.asString(), style = MaterialTheme.typography.bodyMedium, color = c.danger.ink)
        }

        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f), color = c.line)
            Text(
                stringResource(R.string.login_or_password),
                style = MaterialTheme.typography.labelMedium,
                color = c.ink3,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            HorizontalDivider(Modifier.weight(1f), color = c.line)
        }
        Spacer(Modifier.height(16.dp))

        if (state.register) {
            RfTextField(
                value = state.fullName,
                onValueChange = vm::onFullName,
                label = stringResource(R.string.field_full_name),
                leadingIcon = Icons.Rounded.Person,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(10.dp))
        }
        RfTextField(
            value = state.email,
            onValueChange = vm::onEmail,
            label = stringResource(R.string.field_email),
            leadingIcon = Icons.Rounded.Email,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(10.dp))
        PasswordField(
            value = state.password,
            onValueChange = vm::onPassword,
            label = stringResource(R.string.field_password),
            supporting = if (state.register) stringResource(R.string.field_password_hint) else null,
            onDone = vm::submit,
        )
        Spacer(Modifier.height(16.dp))
        RfButton(
            text = stringResource(if (state.register) R.string.login_register else R.string.login_sign_in),
            onClick = vm::submit,
            loading = state.busyForm,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.register) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.login_register_note), style = MaterialTheme.typography.bodySmall, color = c.ink3)
        }
        TextButton(onClick = vm::toggleMode, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(
                stringResource(if (state.register) R.string.login_have_account else R.string.login_need_account),
                color = c.accentInk,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun RoleCard(role: UserRole, icon: ImageVector, hint: Int, state: LoginState, vm: LoginViewModel) {
    val c = Rf.colors
    RfCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { vm.demo(role) },
        padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, role.tone(), size = 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(role.labelRes()), style = MaterialTheme.typography.titleMedium, color = c.ink)
                Text(stringResource(hint), style = MaterialTheme.typography.bodySmall, color = c.ink2)
            }
            if (state.busyRole == role) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = c.accent)
            } else {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.ink3)
            }
        }
    }
}
