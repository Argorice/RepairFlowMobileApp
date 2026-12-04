@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.argorice.repairflow.feature.order

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Format
import com.argorice.repairflow.core.appLocale
import com.argorice.repairflow.core.asString
import com.argorice.repairflow.core.relativeTime
import com.argorice.repairflow.data.model.AttachmentDto
import com.argorice.repairflow.data.model.OrderDetails
import com.argorice.repairflow.data.model.OrderItem
import com.argorice.repairflow.data.model.OrderPriority
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.ui.components.ButtonKind
import com.argorice.repairflow.ui.components.DeviceTypes
import com.argorice.repairflow.ui.components.ErrorState
import com.argorice.repairflow.ui.components.EmptyState
import com.argorice.repairflow.ui.components.IconTile
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.components.RfCard
import com.argorice.repairflow.ui.components.SelectablePill
import com.argorice.repairflow.ui.components.SkeletonBlock
import com.argorice.repairflow.ui.components.SkeletonCard
import com.argorice.repairflow.ui.components.StatusBadge
import com.argorice.repairflow.ui.components.StatusTimeline
import com.argorice.repairflow.ui.components.UrgentBadge
import com.argorice.repairflow.ui.components.deviceLabel
import com.argorice.repairflow.ui.components.isClosed
import com.argorice.repairflow.ui.components.isDestructiveTarget
import com.argorice.repairflow.ui.components.readable
import com.argorice.repairflow.ui.components.tone
import com.argorice.repairflow.ui.components.transitionLabelRes
import com.argorice.repairflow.ui.shell.LocalScreenInsets
import com.argorice.repairflow.ui.theme.Rf

sealed interface DetailsSheet {
    data class Transition(val to: OrderStatus) : DetailsSheet

    data object Assign : DetailsSheet

    data object Decline : DetailsSheet

    data class Item(val item: OrderItem?) : DetailsSheet

    data class Viewer(val file: AttachmentDto) : DetailsSheet
}

/** Request screen. [onBack] is null when it sits in the right pane next to the list. */
@Composable
fun OrderDetailsScreen(orderId: String, onBack: (() -> Unit)?) {
    val container = LocalAppContainer.current
    val vm: OrderDetailsViewModel = viewModel(key = "order-$orderId") { OrderDetailsViewModel(orderId, container) }
    val state by vm.state.collectAsStateWithLifecycle()
    val live by vm.live.collectAsStateWithLifecycle()
    val role = vm.me?.role ?: UserRole.Client
    val c = Rf.colors
    val listState = rememberLazyListState()
    var sheet by remember { mutableStateOf<DetailsSheet?>(null) }

    val order = state.order
    val transitions = order?.availableTransitions?.map { it.status }.orEmpty()
        // The customer decides on an estimate through the dedicated card, not through raw transitions.
        .filterNot { role == UserRole.Client && order?.status == OrderStatus.AwaitingEstimateApproval && it != OrderStatus.Cancelled }
    val forward = transitions.filterNot { it.isDestructiveTarget }
    val backward = transitions.filter { it.isDestructiveTarget }

    LaunchedEffect(state.tab, state.comments?.size) {
        if (state.tab == DetailsTab.Messages && !state.comments.isNullOrEmpty()) {
            listState.animateScrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
        }
    }

    Scaffold(
        containerColor = c.canvas,
        contentWindowInsets = LocalScreenInsets.current,
        topBar = {
            DetailsTopBar(
                order = order,
                live = live,
                onBack = onBack,
                menu = buildList<MenuAction> {
                    if (order != null && role == UserRole.Manager && !order.status.isClosed) {
                        add(MenuAction(stringResource(R.string.details_assign), Icons.Rounded.Build) { sheet = DetailsSheet.Assign })
                    }
                    backward.forEach { target ->
                        add(
                            MenuAction(stringResource(transitionLabelRes(order!!.status, target)), Icons.Rounded.Block, danger = true) {
                                sheet = DetailsSheet.Transition(target)
                            },
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (order != null) {
                when {
                    state.tab == DetailsTab.Messages -> Composer(
                        staff = role != UserRole.Client,
                        sending = state.sending,
                        onSend = vm::send,
                    )

                    forward.isNotEmpty() -> ActionBar {
                        forward.take(2).forEachIndexed { index, target ->
                            RfButton(
                                text = stringResource(transitionLabelRes(order.status, target)),
                                onClick = { sheet = DetailsSheet.Transition(target) },
                                kind = if (index == 0) ButtonKind.Primary else ButtonKind.Secondary,
                                modifier = Modifier.weight(if (index == 0) 1.4f else 1f),
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        when {
            order == null && state.loading -> DetailsSkeleton(Modifier.padding(padding))

            order == null -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.notFound) {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.details_not_found_title),
                        text = stringResource(R.string.details_not_found_text),
                    )
                } else {
                    ErrorState(
                        message = state.error?.asString() ?: stringResource(R.string.details_load_failed),
                        onRetry = vm::retry,
                    )
                }
            }

            else -> LazyColumn(
                state = listState,
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "hero") { OrderHero(order, Modifier.readable()) }

                if (role == UserRole.Client && order.status == OrderStatus.AwaitingEstimateApproval) {
                    item(key = "decision") {
                        DecisionCard(
                            total = state.estimate?.total ?: order.estimateTotal,
                            busy = state.busy,
                            onApprove = { vm.approve() },
                            onDecline = { sheet = DetailsSheet.Decline },
                            modifier = Modifier.readable(),
                        )
                    }
                }

                stickyHeader(key = "tabs") {
                    TabsBar(
                        selected = state.tab,
                        counts = mapOf(
                            DetailsTab.Estimate to (state.estimate?.items?.size ?: order.itemsCount),
                            DetailsTab.Messages to (state.comments?.size ?: order.commentsCount),
                            DetailsTab.Files to (state.files?.size ?: order.attachmentsCount),
                        ),
                        onSelect = vm::selectTab,
                    )
                }

                when (state.tab) {
                    DetailsTab.Overview -> overviewSection(
                        order = order,
                        canAssign = role == UserRole.Manager && !order.status.isClosed,
                        onAssign = { sheet = DetailsSheet.Assign },
                    )

                    DetailsTab.Estimate -> estimateSection(
                        estimate = state.estimate,
                        role = role,
                        onAdd = { sheet = DetailsSheet.Item(null) },
                        onEdit = { sheet = DetailsSheet.Item(it) },
                    )

                    DetailsTab.Messages -> messagesSection(
                        comments = state.comments,
                        meId = vm.me?.id,
                    )

                    DetailsTab.Files -> filesSection(
                        files = state.files,
                        uploading = state.uploading,
                        openingId = state.openingFileId,
                        canUpload = !order.status.isClosed || role != UserRole.Client,
                        onOpen = { file -> if (file.isImage) sheet = DetailsSheet.Viewer(file) else vm.open(file) },
                        onUpload = vm::upload,
                    )

                    DetailsTab.History -> historySection(history = state.history)
                }
            }
        }
    }

    when (val current = sheet) {
        null -> Unit
        is DetailsSheet.Transition -> TransitionSheet(
            from = order?.status ?: OrderStatus.New,
            to = current.to,
            busy = state.busy,
            onConfirm = { comment, close -> vm.changeStatus(current.to, comment, close) },
            onDismiss = { sheet = null },
        )
        DetailsSheet.Assign -> AssignSheet(
            vm = vm,
            currentId = order?.technician?.id,
            busy = state.busy,
            onDismiss = { sheet = null },
        )
        DetailsSheet.Decline -> DeclineSheet(
            busy = state.busy,
            onConfirm = { reason, close -> vm.reject(reason, close) },
            onDismiss = { sheet = null },
        )
        is DetailsSheet.Item -> ItemSheet(
            item = current.item,
            busy = state.busy,
            onSave = { type, name, quantity, price, close -> vm.saveItem(current.item, type, name, quantity, price, close) },
            onDelete = { item, close -> vm.deleteItem(item, close) },
            onDismiss = { sheet = null },
        )
        is DetailsSheet.Viewer -> ImageViewer(
            file = current.file,
            canDelete = vm.canDelete(current.file),
            onDelete = { vm.deleteFile(current.file) { sheet = null } },
            onDismiss = { sheet = null },
        )
    }
}

data class MenuAction(val label: String, val icon: ImageVector, val danger: Boolean = false, val onClick: () -> Unit)

@Composable
private fun DetailsTopBar(order: OrderDetails?, live: Boolean, onBack: (() -> Unit)?, menu: List<MenuAction>) {
    val c = Rf.colors
    var open by remember { mutableStateOf(false) }
    TopAppBar(
        title = {
            Column {
                Text(order?.number.orEmpty(), style = MaterialTheme.typography.titleLarge, color = c.ink, maxLines = 1)
                if (order != null) LiveIndicator(live)
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            }
        },
        actions = {
            if (menu.isNotEmpty()) {
                Box {
                    IconButton(onClick = { open = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more))
                    }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        menu.forEach { action ->
                            val tint = if (action.danger) c.danger.ink else c.ink
                            DropdownMenuItem(
                                text = { Text(action.label, color = tint) },
                                leadingIcon = { Icon(action.icon, contentDescription = null, tint = tint) },
                                onClick = {
                                    open = false
                                    action.onClick()
                                },
                            )
                        }
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = c.canvas,
            scrolledContainerColor = c.surface,
            navigationIconContentColor = c.ink,
            actionIconContentColor = c.ink2,
        ),
    )
}

/** Green pulsing dot while the hub connection is up: changes by others arrive by themselves. */
@Composable
private fun LiveIndicator(live: Boolean) {
    val c = Rf.colors
    val transition = rememberInfiniteTransition(label = "live")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha",
    )
    val color by animateColorAsState(if (live) c.success.solid else c.neutral.solid, label = "liveColor")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = if (live) alpha else 1f)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(if (live) R.string.details_live else R.string.details_offline),
            style = MaterialTheme.typography.labelSmall,
            color = c.ink3,
        )
    }
}

@Composable
private fun OrderHero(order: OrderDetails, modifier: Modifier = Modifier) {
    val c = Rf.colors
    val locale = appLocale()
    val tone = order.status.tone()

    RfCard(modifier, padding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(DeviceTypes.icon(order.deviceType), tone, size = 56.dp, iconSize = 28.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull(deviceLabel(order.deviceType), order.serialNumber?.let { stringResource(R.string.details_serial, it) })
                        .joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${order.brand} ${order.model}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusBadge(order.status)
            if (order.priority == OrderPriority.High && !order.status.isClosed) UrgentBadge()
        }

        if (order.status == OrderStatus.Cancelled || order.status == OrderStatus.ClientRejected) {
            Spacer(Modifier.height(14.dp))
            RfCard(
                Modifier.fillMaxWidth(),
                tone = if (order.status == OrderStatus.Cancelled) c.neutral else c.danger,
                padding = PaddingValues(12.dp),
            ) {
                Text(
                    stringResource(if (order.status == OrderStatus.Cancelled) R.string.details_closed_cancelled else R.string.details_closed_rejected),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (order.status == OrderStatus.Cancelled) c.neutral.ink else c.danger.ink,
                )
            }
        } else {
            Spacer(Modifier.height(16.dp))
            StatusTimeline(order.status)
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = c.line)
        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.details_total), style = MaterialTheme.typography.labelMedium, color = c.ink3)
                val amount = order.finalCost ?: order.estimateTotal.takeIf { it > 0 } ?: order.estimatedCost
                Text(
                    if (amount != null && amount > 0) Format.money(amount, locale) else "—",
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.ink,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.details_updated), style = MaterialTheme.typography.labelMedium, color = c.ink3)
                Text(relativeTime(order.updatedAt), style = MaterialTheme.typography.titleSmall, color = c.ink2)
            }
        }
    }
}

@Composable
private fun DecisionCard(
    total: Double,
    busy: Boolean,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Rf.colors
    val locale = appLocale()
    RfCard(modifier, tone = c.warn, padding = PaddingValues(18.dp)) {
        Text(stringResource(R.string.estimate_decision_title), style = MaterialTheme.typography.titleLarge, color = c.ink)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.estimate_decision_text), style = MaterialTheme.typography.bodyMedium, color = c.ink2)
        Spacer(Modifier.height(12.dp))
        Text(Format.money(total, locale), style = MaterialTheme.typography.headlineMedium, color = c.warn.ink)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RfButton(
                text = stringResource(R.string.details_decline),
                onClick = onDecline,
                kind = ButtonKind.Secondary,
                enabled = !busy,
                modifier = Modifier.weight(1f),
            )
            RfButton(
                text = stringResource(R.string.details_approve),
                onClick = onApprove,
                loading = busy,
                modifier = Modifier.weight(1.4f),
            )
        }
    }
}

@Composable
private fun TabsBar(selected: DetailsTab, counts: Map<DetailsTab, Int>, onSelect: (DetailsTab) -> Unit) {
    val c = Rf.colors
    Box(Modifier.fillMaxWidth().background(c.canvas).padding(vertical = 6.dp)) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.readable().align(Alignment.Center),
        ) {
            items(DetailsTab.entries.toList()) { tab ->
                val count = counts[tab]
                val label = stringResource(
                    when (tab) {
                        DetailsTab.Overview -> R.string.tab_overview
                        DetailsTab.Estimate -> R.string.tab_estimate
                        DetailsTab.Messages -> R.string.tab_comments
                        DetailsTab.Files -> R.string.tab_files
                        DetailsTab.History -> R.string.tab_history
                    },
                )
                SelectablePill(
                    text = if (count != null && count > 0) "$label  $count" else label,
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                )
            }
        }
    }
}

@Composable
private fun ActionBar(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val c = Rf.colors
    Column(Modifier.background(c.surface)) {
        HorizontalDivider(color = c.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(LocalScreenInsets.current.only(WindowInsetsSides.Bottom))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
private fun DetailsSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SkeletonCard()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) { SkeletonBlock(Modifier.width(76.dp).height(34.dp)) }
        }
        SkeletonBlock(Modifier.fillMaxWidth().height(120.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(80.dp))
    }
}

@Composable
internal fun FadeVisibility(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) { content() }
}
