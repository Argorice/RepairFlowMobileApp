@file:OptIn(ExperimentalMaterial3Api::class)

package com.argorice.repairflow.feature.users

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Format
import com.argorice.repairflow.core.appLocale
import com.argorice.repairflow.core.asString
import com.argorice.repairflow.core.parseInstant
import com.argorice.repairflow.data.model.UserDto
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.ui.components.Avatar
import com.argorice.repairflow.ui.components.EmptyState
import com.argorice.repairflow.ui.components.ErrorState
import com.argorice.repairflow.ui.components.PasswordField
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.components.RfCard
import com.argorice.repairflow.ui.components.RfSheet
import com.argorice.repairflow.ui.components.RfTextField
import com.argorice.repairflow.ui.components.SearchField
import com.argorice.repairflow.ui.components.SegmentedControl
import com.argorice.repairflow.ui.components.SelectablePill
import com.argorice.repairflow.ui.components.SkeletonCard
import com.argorice.repairflow.ui.components.ToneBadge
import com.argorice.repairflow.ui.components.labelRes
import com.argorice.repairflow.ui.components.pluralLabelRes
import com.argorice.repairflow.ui.components.readable
import com.argorice.repairflow.ui.components.tone
import com.argorice.repairflow.ui.shell.LocalScreenInsets
import com.argorice.repairflow.ui.theme.Rf

@Composable
fun UsersScreen() {
    val container = LocalAppContainer.current
    val vm: UsersViewModel = viewModel { UsersViewModel(container) }
    val state by vm.state.collectAsStateWithLifecycle()
    val c = Rf.colors
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    var openUserId by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex < 2 } }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = c.canvas,
        contentWindowInsets = LocalScreenInsets.current,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.nav_users)) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(containerColor = c.canvas, scrolledContainerColor = c.surface, titleContentColor = c.ink),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.users_add)) },
                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                onClick = { creating = true },
                expanded = fabExpanded,
                containerColor = c.accent,
                contentColor = c.onAccent,
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = vm::refresh,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "header") {
                    Column(Modifier.readable()) {
                        Text(stringResource(R.string.users_subtitle), style = MaterialTheme.typography.bodyMedium, color = c.ink2)
                        Spacer(Modifier.height(14.dp))
                        SearchField(state.query, vm::onQuery, stringResource(R.string.users_search_placeholder))
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                SelectablePill(stringResource(R.string.users_all), selected = state.role == null, onClick = { vm.setRole(null) })
                            }
                            items(UserRole.entries.toList()) { role ->
                                SelectablePill(
                                    stringResource(role.pluralLabelRes()),
                                    selected = state.role == role,
                                    onClick = { vm.setRole(if (state.role == role) null else role) },
                                    dotColor = role.tone().solid,
                                )
                            }
                        }
                    }
                }

                val users = state.users
                val error = state.error
                when {
                    users == null && error != null -> item(key = "error") { ErrorState(error.asString(), onRetry = { vm.load() }) }
                    users == null -> items(6, key = { "s$it" }) { SkeletonCard(Modifier.readable()) }
                    users.isEmpty() -> item(key = "empty") {
                        EmptyState(Icons.Rounded.People, stringResource(R.string.users_empty_title), stringResource(R.string.users_empty_text))
                    }
                    else -> items(users, key = { it.id }) { user ->
                        UserCard(user, isMe = user.id == vm.meId, onClick = { openUserId = user.id }, modifier = Modifier.readable().animateItem())
                    }
                }
            }
        }
    }

    val opened = state.users?.firstOrNull { it.id == openUserId }
    if (opened != null) {
        UserSheet(
            user = opened,
            isMe = opened.id == vm.meId,
            busy = state.busy,
            onRole = { vm.changeRole(opened, it) },
            onActive = { vm.setActive(opened, it) },
            onDismiss = { openUserId = null },
        )
    }

    if (creating) {
        CreateStaffSheet(
            busy = state.busy,
            onCreate = { name, email, phone, password, role, close -> vm.create(name, email, phone, password, role, close) },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun UserCard(user: UserDto, isMe: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = Rf.colors
    RfCard(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(user.fullName, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        user.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (user.isActive) c.ink else c.ink3,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isMe) {
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.users_you), style = MaterialTheme.typography.labelSmall, color = c.accentInk)
                    }
                }
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = c.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            ToneBadge(stringResource(user.role.labelRes()), user.role.tone())
            if (!user.isActive) ToneBadge(stringResource(R.string.users_inactive), c.danger, dot = false)
            Spacer(Modifier.weight(1f))
            Text(
                user.phone ?: stringResource(R.string.users_no_phone),
                style = MaterialTheme.typography.bodySmall,
                color = c.ink3,
            )
        }
    }
}

@Composable
private fun UserSheet(
    user: UserDto,
    isMe: Boolean,
    busy: Boolean,
    onRole: (UserRole) -> Unit,
    onActive: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Rf.colors
    val locale = appLocale()
    RfSheet(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(user.fullName, size = 56.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(user.fullName, style = MaterialTheme.typography.headlineSmall, color = c.ink)
                parseInstant(user.createdAt)?.let {
                    Text(stringResource(R.string.users_since, Format.date(it, locale)), style = MaterialTheme.typography.bodySmall, color = c.ink3)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        ContactLine(Icons.Rounded.Email, user.email)
        ContactLine(Icons.Rounded.Phone, user.phone ?: stringResource(R.string.users_no_phone))
        Spacer(Modifier.height(18.dp))

        Text(stringResource(R.string.field_role), style = MaterialTheme.typography.titleSmall, color = c.ink)
        Spacer(Modifier.height(8.dp))
        SegmentedControl(
            options = UserRole.entries.toList(),
            selected = user.role,
            onSelect = { if (!isMe && !busy && it != user.role) onRole(it) },
            label = { stringResource(it.labelRes()) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(18.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.users_access), style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text(stringResource(R.string.users_access_hint), style = MaterialTheme.typography.bodySmall, color = c.ink3)
            }
            Switch(
                checked = user.isActive,
                onCheckedChange = { if (!isMe && !busy) onActive(it) },
                enabled = !isMe,
                colors = SwitchDefaults.colors(checkedTrackColor = c.accent),
            )
        }
    }
}

@Composable
private fun ContactLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val c = Rf.colors
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = c.ink3, modifier = Modifier.padding(end = 10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = c.ink2)
    }
}

@Composable
private fun CreateStaffSheet(
    busy: Boolean,
    onCreate: (String, String, String, String, UserRole, () -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(UserRole.Technician) }

    RfSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.users_new_title),
        subtitle = stringResource(R.string.users_new_text),
    ) { close ->
        SegmentedControl(
            options = listOf(UserRole.Technician, UserRole.Manager),
            selected = role,
            onSelect = { role = it },
            label = { stringResource(it.labelRes()) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        RfTextField(name, { name = it }, stringResource(R.string.field_full_name), leadingIcon = Icons.Rounded.Person,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
        Spacer(Modifier.height(10.dp))
        RfTextField(email, { email = it }, stringResource(R.string.field_email), leadingIcon = Icons.Rounded.Email,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
        Spacer(Modifier.height(10.dp))
        RfTextField(phone, { phone = it }, stringResource(R.string.field_phone), leadingIcon = Icons.Rounded.Phone,
            supporting = stringResource(R.string.optional),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next))
        Spacer(Modifier.height(10.dp))
        PasswordField(password, { password = it }, stringResource(R.string.field_password), supporting = stringResource(R.string.field_password_hint))
        Spacer(Modifier.height(16.dp))
        RfButton(
            text = stringResource(R.string.users_add),
            onClick = { onCreate(name, email, phone, password, role, close) },
            enabled = name.isNotBlank() && email.isNotBlank() && password.length >= 8,
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
