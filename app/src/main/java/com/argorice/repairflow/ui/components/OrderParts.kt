package com.argorice.repairflow.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Format
import com.argorice.repairflow.core.appLocale
import com.argorice.repairflow.core.relativeTime
import com.argorice.repairflow.data.model.OrderListItem
import com.argorice.repairflow.data.model.OrderPriority
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.ui.theme.Rf

@Composable
fun StatusBadge(status: OrderStatus, modifier: Modifier = Modifier) {
    ToneBadge(text = status.label(), tone = status.tone(), modifier = modifier)
}

@Composable
fun UrgentBadge(modifier: Modifier = Modifier) {
    ToneBadge(
        text = stringResource(R.string.priority_high),
        tone = Rf.colors.danger,
        icon = Icons.Rounded.FlashOn,
        dot = false,
        modifier = modifier,
    )
}

/** One request in a list: device, number, status, people and money at a glance. */
@Composable
fun OrderCard(
    order: OrderListItem,
    viewerRole: UserRole,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val c = Rf.colors
    val locale = appLocale()
    val tone = order.status.tone()

    RfCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        tone = if (selected) c.accentTone.copy(solid = c.accent) else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // On a highlighted card the tile would melt into the tint: give it a solid base.
            IconTile(DeviceTypes.icon(order.deviceType), if (selected) tone.copy(soft = c.surface) else tone)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "${order.number} · ${deviceLabel(order.deviceType)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${order.brand} ${order.model}",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(text = relativeTime(order.updatedAt), style = MaterialTheme.typography.labelSmall, color = c.ink3)
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusBadge(order.status)
            if (order.priority == OrderPriority.High && !order.status.isClosed) UrgentBadge()
            Spacer(Modifier.weight(1f))
            val cost = order.finalCost ?: order.estimatedCost
            if (cost != null && cost > 0) {
                Text(
                    text = Format.money(cost, locale),
                    style = MaterialTheme.typography.titleSmall,
                    color = c.ink,
                )
            }
        }

        // Staff care about who the customer is and who holds the job; the customer already knows.
        if (viewerRole != UserRole.Client) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(order.client.fullName, size = 24.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    order.client.fullName,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Rounded.Build, contentDescription = null, tint = c.ink3, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    order.technician?.fullName ?: stringResource(R.string.orders_unassigned),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (order.technician == null) c.warn.ink else c.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Progress along the main road. Passed steps are filled with a check, the current one pulses,
 * the rest wait in grey. The bar grows into place when the status changes.
 */
@Composable
fun StatusTimeline(status: OrderStatus, modifier: Modifier = Modifier) {
    val c = Rf.colors
    val index = MainPath.indexOf(status)
    if (index < 0) return

    val total = MainPath.size
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(index) { target = index / (total - 1f) }
    val progress by animateFloatAsState(target, tween(900, easing = FastOutSlowInEasing), label = "progress")

    val pulse = rememberInfiniteTransition(label = "pulse")
    val halo by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "halo",
    )
    val finished = status == OrderStatus.Completed

    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(30.dp)) {
            val radius = 8.dp.toPx()
            val y = size.height / 2
            val start = radius + 6.dp.toPx()
            val end = size.width - start
            val step = (end - start) / (total - 1)
            val track = 4.dp.toPx()

            drawLine(color = c.line, start = Offset(start, y), end = Offset(end, y), strokeWidth = track, cap = StrokeCap.Round)
            drawLine(
                color = c.accent,
                start = Offset(start, y),
                end = Offset(start + (end - start) * progress, y),
                strokeWidth = track,
                cap = StrokeCap.Round,
            )

            for (i in 0 until total) {
                val center = Offset(start + step * i, y)
                val reached = start + step * i <= start + (end - start) * progress + 1f
                when {
                    (i < index || (finished && i == index)) && reached -> {
                        drawCircle(color = c.accent, radius = radius, center = center)
                        val check = Path().apply {
                            moveTo(center.x - radius * 0.42f, center.y + radius * 0.02f)
                            lineTo(center.x - radius * 0.1f, center.y + radius * 0.34f)
                            lineTo(center.x + radius * 0.45f, center.y - radius * 0.3f)
                        }
                        drawPath(check, c.onAccent, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }

                    i == index && reached -> {
                        drawCircle(color = c.accent.copy(alpha = 0.25f * (1f - halo)), radius = radius * (1f + halo * 0.9f), center = center)
                        drawCircle(color = c.surface, radius = radius, center = center)
                        drawCircle(color = c.accent, radius = radius - 1.dp.toPx(), center = center, style = Stroke(width = 3.dp.toPx()))
                        drawCircle(color = c.accent, radius = radius * 0.35f, center = center)
                    }

                    else -> {
                        drawCircle(color = c.surface, radius = radius * 0.72f, center = center)
                        drawCircle(color = c.lineStrong, radius = radius * 0.72f, center = center, style = Stroke(width = 2.dp.toPx()))
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.timeline_step, index + 1, total),
                style = MaterialTheme.typography.labelMedium,
                color = c.ink3,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (finished) {
                    stringResource(R.string.timeline_finished)
                } else {
                    stringResource(R.string.timeline_next, MainPath[index + 1].label())
                },
                style = MaterialTheme.typography.labelMedium,
                color = c.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
