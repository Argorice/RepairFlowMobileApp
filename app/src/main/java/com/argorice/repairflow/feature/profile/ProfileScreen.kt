@file:OptIn(ExperimentalMaterial3Api::class)

package com.argorice.repairflow.feature.profile

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.argorice.repairflow.BuildConfig
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.data.auth.Session
import com.argorice.repairflow.data.prefs.AppLanguage
import com.argorice.repairflow.data.prefs.ThemeMode
import com.argorice.repairflow.ui.components.Avatar
import com.argorice.repairflow.ui.components.ButtonKind
import com.argorice.repairflow.ui.components.LogoMark
import com.argorice.repairflow.ui.components.PasswordField
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.components.RfCard
import com.argorice.repairflow.ui.components.RfTextField
import com.argorice.repairflow.ui.components.SectionTitle
import com.argorice.repairflow.ui.components.SegmentedControl
import com.argorice.repairflow.ui.components.ToneBadge
import com.argorice.repairflow.ui.components.labelRes
import com.argorice.repairflow.ui.components.readable
import com.argorice.repairflow.ui.components.tone
import com.argorice.repairflow.ui.shell.LocalScreenInsets
import com.argorice.repairflow.ui.shell.LocalShellLayout
import com.argorice.repairflow.ui.shell.ShellLayout
import com.argorice.repairflow.ui.theme.Rf

@Composable
fun ProfileScreen() {
    val container = LocalAppContainer.current
    val vm: ProfileViewModel = viewModel { ProfileViewModel(container) }
    val state by vm.state.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val session by container.auth.session.collectAsStateWithLifecycle()
    val user = (session as? Session.SignedIn)?.user
    val c = Rf.colors
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val twoColumns = LocalShellLayout.current == ShellLayout.Expanded

    val open: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = c.canvas,
        contentWindowInsets = LocalScreenInsets.current,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.nav_profile)) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(containerColor = c.canvas, scrolledContainerColor = c.surface, titleContentColor = c.ink),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val account: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (user != null) {
                        RfCard(Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(user.fullName, size = 60.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(user.fullName, style = MaterialTheme.typography.headlineSmall, color = c.ink)
                                    Text(user.email, style = MaterialTheme.typography.bodyMedium, color = c.ink3)
                                    Spacer(Modifier.height(6.dp))
                                    ToneBadge(stringResource(user.role.labelRes()), user.role.tone())
                                }
                            }
                        }
                    }

                    RfCard(Modifier.fillMaxWidth()) {
                        SectionTitle(stringResource(R.string.profile_contacts))
                        Spacer(Modifier.height(12.dp))
                        RfTextField(
                            value = state.fullName,
                            onValueChange = { v -> vm.update { it.copy(fullName = v) } },
                            label = stringResource(R.string.field_full_name),
                            leadingIcon = Icons.Rounded.Person,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        )
                        Spacer(Modifier.height(10.dp))
                        RfTextField(
                            value = state.phone,
                            onValueChange = { v -> vm.update { it.copy(phone = v) } },
                            label = stringResource(R.string.field_phone),
                            leadingIcon = Icons.Rounded.Phone,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                        )
                        Spacer(Modifier.height(12.dp))
                        RfButton(
                            text = stringResource(R.string.action_save),
                            onClick = vm::saveProfile,
                            loading = state.savingProfile,
                            enabled = vm.profileChanged && state.fullName.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    RfCard(Modifier.fillMaxWidth()) {
                        SectionTitle(stringResource(R.string.profile_password))
                        Text(stringResource(R.string.profile_password_hint), style = MaterialTheme.typography.bodySmall, color = c.ink3)
                        Spacer(Modifier.height(12.dp))
                        PasswordField(
                            value = state.currentPassword,
                            onValueChange = { v -> vm.update { it.copy(currentPassword = v) } },
                            label = stringResource(R.string.profile_current_password),
                            imeAction = ImeAction.Next,
                        )
                        Spacer(Modifier.height(10.dp))
                        PasswordField(
                            value = state.newPassword,
                            onValueChange = { v -> vm.update { it.copy(newPassword = v) } },
                            label = stringResource(R.string.profile_new_password),
                            supporting = stringResource(R.string.field_password_hint),
                            onDone = vm::changePassword,
                        )
                        Spacer(Modifier.height(12.dp))
                        RfButton(
                            text = stringResource(R.string.profile_change_password),
                            onClick = vm::changePassword,
                            kind = ButtonKind.Secondary,
                            loading = state.savingPassword,
                            enabled = state.currentPassword.isNotEmpty() && state.newPassword.length >= 8,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            val settings: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    RfCard(Modifier.fillMaxWidth()) {
                        SectionTitle(stringResource(R.string.settings_title))
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.labelLarge, color = c.ink2)
                        Spacer(Modifier.height(8.dp))
                        SegmentedControl(
                            options = ThemeMode.entries.toList(),
                            selected = theme,
                            onSelect = vm::setTheme,
                            label = {
                                stringResource(
                                    when (it) {
                                        ThemeMode.System -> R.string.settings_theme_system
                                        ThemeMode.Light -> R.string.settings_theme_light
                                        ThemeMode.Dark -> R.string.settings_theme_dark
                                    },
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.labelLarge, color = c.ink2)
                        Spacer(Modifier.height(8.dp))
                        SegmentedControl(
                            options = AppLanguage.entries.toList(),
                            selected = vm.language,
                            onSelect = vm::setLanguage,
                            label = {
                                stringResource(
                                    when (it) {
                                        AppLanguage.System -> R.string.settings_language_system
                                        AppLanguage.English -> R.string.language_en
                                        AppLanguage.Russian -> R.string.language_ru
                                    },
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.settings_language_hint), style = MaterialTheme.typography.bodySmall, color = c.ink3)
                    }

                    RfCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LogoMark(markSize = 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("RepairFlow", style = MaterialTheme.typography.titleLarge, color = c.ink)
                                Text(
                                    stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.ink3,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(stringResource(R.string.about_server), style = MaterialTheme.typography.bodySmall, color = c.ink3)
                        Spacer(Modifier.height(6.dp))
                        LinkRow(Icons.Rounded.Language, stringResource(R.string.about_web)) { open(BuildConfig.WEB_URL) }
                        HorizontalDivider(color = c.line)
                        LinkRow(Icons.Rounded.Code, stringResource(R.string.about_source)) { open(BuildConfig.SOURCE_URL) }
                    }

                    RfButton(
                        text = stringResource(R.string.profile_sign_out),
                        onClick = vm::signOut,
                        kind = ButtonKind.Danger,
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        loading = state.signingOut,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (twoColumns) {
                Row(Modifier.readable(1100.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) { account() }
                    Column(Modifier.weight(1f)) { settings() }
                }
            } else {
                Column(Modifier.readable(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    account()
                    settings()
                }
            }
        }
    }
}

@Composable
private fun LinkRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    val c = Rf.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = c.accentInk)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.ink3)
    }
}
