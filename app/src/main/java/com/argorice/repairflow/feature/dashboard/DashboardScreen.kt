@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)

package com.argorice.repairflow.feature.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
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
import com.argorice.repairflow.core.parseDate
import com.argorice.repairflow.core.repairDuration
import com.argorice.repairflow.data.model.DailyCount
import com.argorice.repairflow.data.model.DashboardSummary
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.data.model.StatusCount
import com.argorice.repairflow.data.model.TechnicianLoad
import com.argorice.repairflow.ui.components.Avatar
import com.argorice.repairflow.ui.components.ButtonKind
import com.argorice.repairflow.ui.components.ErrorState
import com.argorice.repairflow.ui.components.IconTile
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.components.RfCard
import com.argorice.repairflow.ui.components.SectionTitle
import com.argorice.repairflow.ui.components.SegmentedControl
import com.argorice.repairflow.ui.components.SkeletonBlock
import com.argorice.repairflow.ui.components.label
import com.argorice.repairflow.ui.components.readable
import com.argorice.repairflow.ui.components.tone
import com.argorice.repairflow.ui.shell.LocalScreenInsets
import com.argorice.repairflow.ui.theme.Rf
import com.argorice.repairflow.ui.theme.Tone

@Composable
fun DashboardScreen(onShowOrders: () -> Unit) {
    val container = LocalAppContainer.current
    val vm: DashboardViewModel = viewModel { DashboardViewModel(container.api) }
    val state by vm.state.collectAsStateWithLifecycle()
    val c = Rf.colors
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = c.canvas,
        contentWindowInsets = LocalScreenInsets.current,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.nav_dashboard)) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(containerColor = c.canvas, scrolledContainerColor = c.surface, titleContentColor = c.ink),
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = vm::refresh,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 840.dp
                val columns = if (maxWidth >= 600.dp) 4 else 2

                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(Modifier.readable(1100.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(stringResource(R.string.dashboard_subtitle), style = MaterialTheme.typography.bodyMedium, color = c.ink2)

                        SegmentedControl(
                            options = Period.entries.toList(),
                            selected = state.period,
                            onSelect = vm::setPeriod,
                            label = { stringResource(it.label) },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        val summary = state.summary
                        val error = state.error
                        when {
                            summary == null && error != null -> ErrorState(error.asString(), onRetry = { vm.load() })
                            summary == null -> DashboardSkeleton(columns)
                            else -> DashboardContent(
                                summary = summary,
                                columns = columns,
                                wide = wide,
                                onShowOverdue = {
                                    container.ordersFilter.value = OrderStatus.AwaitingEstimateApproval
                                    onShowOrders()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardContent(summary: DashboardSummary, columns: Int, wide: Boolean, onShowOverdue: () -> Unit) {
    val c = Rf.colors
    val locale = appLocale()

    if (summary.overdueEstimates > 0) {
        RfCard(Modifier.fillMaxWidth(), tone = c.warn) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = c.warn.ink)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        pluralStringResource(R.plurals.dashboard_overdue, summary.overdueEstimates, summary.overdueEstimates),
                        style = MaterialTheme.typography.titleSmall,
                        color = c.ink,
                    )
                    Text(stringResource(R.string.dashboard_overdue_hint), style = MaterialTheme.typography.bodySmall, color = c.ink2)
                }
            }
            Spacer(Modifier.height(10.dp))
            RfButton(stringResource(R.string.dashboard_show_orders), onClick = onShowOverdue, kind = ButtonKind.Secondary, compact = true)
        }
    }

    val tiles = listOf(
        Tile(Icons.Rounded.Build, c.accentTone, stringResource(R.string.dashboard_open), summary.openOrders.toString(),
            pluralStringResource(R.plurals.dashboard_total, summary.totalOrders, summary.totalOrders)),
        Tile(Icons.Rounded.CheckCircle, c.success, stringResource(R.string.dashboard_completed), summary.completedInPeriod.toString(),
            stringResource(R.string.dashboard_completed_hint)),
        Tile(Icons.Rounded.AttachMoney, c.done, stringResource(R.string.dashboard_revenue), Format.money(summary.revenueInPeriod, locale),
            stringResource(R.string.dashboard_completed_hint)),
        Tile(Icons.Rounded.Schedule, c.info, stringResource(R.string.dashboard_avg_repair),
            summary.averageRepairHours?.let { repairDuration(it) } ?: "—", stringResource(R.string.dashboard_avg_repair_hint)),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { tile -> StatTile(tile, Modifier.weight(1f)) }
            }
        }
    }

    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ChartCard(summary.daily, Modifier.weight(1.5f))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                StatusCard(summary.byStatus)
                TechniciansCard(summary.technicianLoad)
            }
        }
    } else {
        ChartCard(summary.daily, Modifier.fillMaxWidth())
        StatusCard(summary.byStatus)
        TechniciansCard(summary.technicianLoad)
    }
}

private data class Tile(val icon: ImageVector, val tone: Tone, val label: String, val value: String, val hint: String)

@Composable
private fun StatTile(tile: Tile, modifier: Modifier) {
    val c = Rf.colors
    RfCard(modifier) {
        IconTile(tile.icon, tile.tone, size = 38.dp, iconSize = 20.dp)
        Spacer(Modifier.height(12.dp))
        Text(tile.label, style = MaterialTheme.typography.labelMedium, color = c.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(tile.value, style = MaterialTheme.typography.headlineMedium, color = c.ink, maxLines = 1)
        Text(tile.hint, style = MaterialTheme.typography.bodySmall, color = c.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Created vs handed over per day: paired rounded bars that grow in when the period changes. */
@Composable
private fun ChartCard(daily: List<DailyCount>, modifier: Modifier) {
    val c = Rf.colors
    val locale = appLocale()
    val created = daily.sumOf { it.created }
    val completed = daily.sumOf { it.completed }
    val max = (daily.maxOfOrNull { maxOf(it.created, it.completed) } ?: 0).coerceAtLeast(1)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(daily) {
        grow.snapTo(0f)
        grow.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }

    RfCard(modifier) {
        SectionTitle(stringResource(R.string.dashboard_chart_title))
        Text(stringResource(R.string.dashboard_chart_totals, created, completed), style = MaterialTheme.typography.bodySmall, color = c.ink3)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Legend(c.chart1, stringResource(R.string.series_created))
            Legend(c.chart2, stringResource(R.string.series_completed))
        }
        Spacer(Modifier.height(14.dp))

        Canvas(Modifier.fillMaxWidth().height(170.dp)) {
            if (daily.isEmpty()) return@Canvas
            val gridColor = c.chartGrid
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            for (i in 0..3) {
                val y = size.height * i / 3f
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = if (i == 3) null else dash)
            }

            val slot = size.width / daily.size
            val gap = (slot * 0.18f).coerceAtMost(4.dp.toPx())
            val barWidth = ((slot - gap * 3) / 2f).coerceAtLeast(1f)
            val radius = (barWidth / 2f).coerceAtMost(4.dp.toPx())

            daily.forEachIndexed { index, day ->
                val x = slot * index + gap
                val h1 = size.height * day.created / max * grow.value
                val h2 = size.height * day.completed / max * grow.value
                if (h1 > 0f) {
                    drawRoundRect(c.chart1, Offset(x, size.height - h1), Size(barWidth, h1), CornerRadius(radius, radius))
                }
                if (h2 > 0f) {
                    drawRoundRect(c.chart2, Offset(x + barWidth + gap, size.height - h2), Size(barWidth, h2), CornerRadius(radius, radius))
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        if (daily.isNotEmpty()) {
            val labels = listOf(daily.first(), daily[daily.size / 2], daily.last())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                labels.forEach { day ->
                    Text(
                        parseDate(day.date)?.let { Format.dayMonth(it, locale) }.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = c.ink3,
                    )
                }
            }
        }
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Rf.colors.ink2)
    }
}

@Composable
private fun StatusCard(byStatus: List<StatusCount>) {
    val c = Rf.colors
    val total = byStatus.sumOf { it.count }.coerceAtLeast(1)
    val visible = byStatus.filter { it.count > 0 }.sortedBy { it.status.ordinal }

    RfCard(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.dashboard_by_status))
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(c.surface2)) {
            visible.forEach { entry ->
                Box(Modifier.weight(entry.count.toFloat()).fillMaxSize().background(entry.status.tone().solid))
            }
        }
        Spacer(Modifier.height(12.dp))
        visible.forEach { entry ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(entry.status.tone().solid))
                Spacer(Modifier.width(10.dp))
                Text(entry.status.label(), style = MaterialTheme.typography.bodyMedium, color = c.ink2, modifier = Modifier.weight(1f))
                Text(entry.count.toString(), style = MaterialTheme.typography.titleSmall, color = c.ink)
                Spacer(Modifier.width(8.dp))
                Text(
                    "${entry.count * 100 / total}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.ink3,
                    modifier = Modifier.width(36.dp),
                )
            }
        }
    }
}

@Composable
private fun TechniciansCard(load: List<TechnicianLoad>) {
    val c = Rf.colors
    val locale = appLocale()
    val maxActive = (load.maxOfOrNull { it.activeOrders } ?: 0).coerceAtLeast(1)

    RfCard(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.dashboard_load_title))
        Text(stringResource(R.string.dashboard_load_subtitle), style = MaterialTheme.typography.bodySmall, color = c.ink3)
        Spacer(Modifier.height(12.dp))
        if (load.isEmpty()) {
            Text(stringResource(R.string.dashboard_no_technicians), style = MaterialTheme.typography.bodyMedium, color = c.ink3)
        }
        load.sortedByDescending { it.activeOrders }.forEach { tech ->
            Column(Modifier.padding(vertical = 7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(tech.fullName, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tech.fullName, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            pluralStringResource(R.plurals.dashboard_active_orders, tech.activeOrders, tech.activeOrders) + " · " +
                                pluralStringResource(R.plurals.dashboard_handed_over, tech.completedInPeriod, tech.completedInPeriod),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.ink3,
                        )
                    }
                    Text(Format.money(tech.revenueInPeriod, locale), style = MaterialTheme.typography.titleSmall, color = c.ink)
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(c.surface2)) {
                    Box(
                        Modifier
                            .fillMaxWidth(tech.activeOrders.toFloat() / maxActive)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(c.accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardSkeleton(columns: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(if (columns == 4) 1 else 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(columns) { SkeletonBlock(Modifier.weight(1f).height(124.dp), RoundedCornerShape(20.dp)) }
            }
        }
        SkeletonBlock(Modifier.fillMaxWidth().height(260.dp), RoundedCornerShape(20.dp))
    }
}
