@file:OptIn(ExperimentalComposeUiApi::class)

package com.argorice.repairflow.feature.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.asString
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.data.model.UserDto
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.feature.order.OrderDetailsScreen
import com.argorice.repairflow.ui.components.EmptyState
import com.argorice.repairflow.ui.components.ErrorState
import com.argorice.repairflow.ui.components.OrderCard
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.components.SearchField
import com.argorice.repairflow.ui.components.SelectablePill
import com.argorice.repairflow.ui.components.SkeletonCard
import com.argorice.repairflow.ui.components.label
import com.argorice.repairflow.ui.components.tone
import com.argorice.repairflow.ui.shell.LocalScreenInsets
import com.argorice.repairflow.ui.shell.LocalShellLayout
import com.argorice.repairflow.ui.shell.ShellLayout
import com.argorice.repairflow.ui.theme.Rf

/**
 * Requests: one pane on phones, list and request side by side on wide screens —
 * the way mail and messenger apps behave on tablets.
 */
@Composable
fun OrdersRoute(user: UserDto, onOpen: (String) -> Unit, onCreate: () -> Unit) {
    val container = LocalAppContainer.current
    val vm: OrdersViewModel = viewModel {
        OrdersViewModel(container.api, container.ordersFilter, container.orderUpdates, container.messenger)
    }
    val layout = LocalShellLayout.current
    var selected by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { vm.refreshIfStale() }

    if (layout == ShellLayout.Expanded) {
        Row(Modifier.fillMaxSize()) {
            OrdersScreen(
                vm = vm,
                user = user,
                selectedId = selected,
                onOpen = { selected = it },
                onCreate = onCreate,
                modifier = Modifier.width(400.dp).fillMaxHeight(),
            )
            VerticalDivider(color = Rf.colors.line)
            Box(Modifier.weight(1f).fillMaxHeight()) {
                val id = selected
                if (id != null) {
                    androidx.compose.runtime.key(id) {
                        OrderDetailsScreen(orderId = id, onBack = null)
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            icon = Icons.Rounded.Build,
                            title = stringResource(R.string.orders_pick_title),
                            text = stringResource(R.string.orders_pick_text),
                        )
                    }
                }
            }
        }
    } else {
        OrdersScreen(
            vm = vm,
            user = user,
            selectedId = null,
            onOpen = onOpen,
            onCreate = onCreate,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrdersScreen(
    vm: OrdersViewModel,
    user: UserDto,
    selectedId: String?,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier,
) {
    val c = Rf.colors
    val state by vm.state.collectAsStateWithLifecycle()
    val layout = LocalShellLayout.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    val isClient = user.role == UserRole.Client

    val title = stringResource(if (isClient) R.string.nav_my_orders else R.string.nav_orders)
    val subtitle = stringResource(
        when (user.role) {
            UserRole.Client -> R.string.orders_subtitle_client
            UserRole.Technician -> R.string.orders_subtitle_technician
            UserRole.Manager -> R.string.orders_subtitle_manager
        },
    )

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 4
        }.collect { nearEnd -> if (nearEnd) vm.loadMore() }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = c.canvas,
        contentWindowInsets = LocalScreenInsets.current,
        topBar = {
            LargeTopAppBar(
                title = { Text(title, maxLines = 1) },
                actions = { SortMenu(state.sort, vm::setSort) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = c.canvas,
                    scrolledContainerColor = c.surface,
                    titleContentColor = c.ink,
                    actionIconContentColor = c.ink2,
                ),
            )
        },
        floatingActionButton = {
            if (isClient && layout == ShellLayout.Compact) {
                val expanded by remember { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex < 2 } }
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.nav_new_order)) },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    onClick = onCreate,
                    expanded = expanded,
                    containerColor = c.accent,
                    contentColor = c.onAccent,
                )
            }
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "header") {
                    Column {
                        Text(
                            text = if (state.loaded) {
                                subtitle + " · " + pluralStringResource(R.plurals.orders_count, state.total, state.total)
                            } else {
                                subtitle
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.ink2,
                        )
                        Spacer(Modifier.height(14.dp))
                        SearchField(
                            value = state.query,
                            onValueChange = vm::onQuery,
                            placeholder = stringResource(R.string.orders_search_placeholder),
                        )
                    }
                }

                item(key = "filters") {
                    StatusFilters(selected = state.status, onSelect = vm::setStatus)
                }

                if (state.reloading) {
                    item(key = "progress") {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = c.accent,
                            trackColor = c.accentSoft,
                        )
                    }
                }

                val error = state.error
                when {
                    !state.loaded && error != null -> item(key = "error") {
                        ErrorState(message = error.asString(), onRetry = vm::retry)
                    }

                    !state.loaded -> items(5, key = { "skeleton-$it" }) { SkeletonCard() }

                    state.items.isEmpty() -> item(key = "empty") {
                        EmptyState(
                            icon = if (state.filtered) Icons.Rounded.Search else Icons.Rounded.Inbox,
                            title = stringResource(R.string.orders_empty_title),
                            text = stringResource(
                                when {
                                    state.filtered -> R.string.orders_empty_filtered
                                    isClient -> R.string.orders_empty_client
                                    else -> R.string.orders_empty_staff
                                },
                            ),
                            action = if (isClient && !state.filtered) {
                                { RfButton(stringResource(R.string.nav_new_order), onClick = onCreate, icon = Icons.Rounded.Add) }
                            } else {
                                null
                            },
                        )
                    }

                    else -> {
                        items(state.items, key = { it.id }) { order ->
                            OrderCard(
                                order = order,
                                viewerRole = user.role,
                                onClick = { onOpen(order.id) },
                                selected = order.id == selectedId,
                                modifier = Modifier.animateItem(),
                            )
                        }
                        if (state.loadingMore) {
                            item(key = "more") {
                                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp, color = c.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusFilters(selected: OrderStatus?, onSelect: (OrderStatus?) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        item {
            SelectablePill(
                text = stringResource(R.string.orders_all),
                selected = selected == null,
                onClick = { onSelect(null) },
            )
        }
        items(OrderStatus.entries.toList()) { status ->
            SelectablePill(
                text = status.label(),
                selected = selected == status,
                onClick = { onSelect(if (selected == status) null else status) },
                dotColor = status.tone().solid,
            )
        }
    }
}

@Composable
private fun SortMenu(current: OrderSort, onSelect: (OrderSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = stringResource(R.string.cd_sort))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            OrderSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                    trailingIcon = {
                        if (option == current) Icon(Icons.Rounded.Check, contentDescription = null, tint = Rf.colors.accent)
                    },
                )
            }
        }
    }
}
