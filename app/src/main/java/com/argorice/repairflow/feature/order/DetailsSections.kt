package com.argorice.repairflow.feature.order

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Format
import com.argorice.repairflow.core.appLocale
import com.argorice.repairflow.core.parseInstant
import com.argorice.repairflow.data.model.CommentDto
import com.argorice.repairflow.data.model.Estimate
import com.argorice.repairflow.data.model.OrderDetails
import com.argorice.repairflow.data.model.OrderItem
import com.argorice.repairflow.data.model.OrderItemType
import com.argorice.repairflow.data.model.StatusHistoryEntry
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.data.model.UserSummary
import com.argorice.repairflow.ui.components.Avatar
import com.argorice.repairflow.ui.components.ButtonKind
import com.argorice.repairflow.ui.components.Caption
import com.argorice.repairflow.ui.components.EmptyState
import com.argorice.repairflow.ui.components.IconTile
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.components.RfCard
import com.argorice.repairflow.ui.components.SectionTitle
import com.argorice.repairflow.ui.components.SkeletonBlock
import com.argorice.repairflow.ui.components.ToneBadge
import com.argorice.repairflow.ui.components.label
import com.argorice.repairflow.ui.components.labelRes
import com.argorice.repairflow.ui.components.readable
import com.argorice.repairflow.ui.components.tone
import com.argorice.repairflow.ui.theme.Rf
import java.time.LocalDate

// region Overview

fun LazyListScope.overviewSection(order: OrderDetails, canAssign: Boolean, onAssign: () -> Unit) {
    item(key = "problem") {
        val c = Rf.colors
        RfCard(Modifier.readable()) {
            SectionTitle(stringResource(R.string.details_problem))
            Spacer(Modifier.height(8.dp))
            Text(order.problemDescription, style = MaterialTheme.typography.bodyLarge, color = c.ink)
        }
    }

    item(key = "people") {
        val c = Rf.colors
        RfCard(Modifier.readable()) {
            SectionTitle(stringResource(R.string.details_people))
            Spacer(Modifier.height(12.dp))
            PersonRow(stringResource(R.string.details_client), order.client)
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.line)
            PersonRow(
                caption = stringResource(R.string.details_technician),
                person = order.technician,
                action = if (canAssign) {
                    {
                        RfButton(
                            text = stringResource(R.string.details_assign),
                            onClick = onAssign,
                            kind = ButtonKind.Secondary,
                            compact = true,
                        )
                    }
                } else {
                    null
                },
            )
        }
    }

    item(key = "dates") {
        val c = Rf.colors
        val locale = appLocale()
        RfCard(Modifier.readable()) {
            SectionTitle(stringResource(R.string.details_dates))
            Spacer(Modifier.height(10.dp))
            listOfNotNull(
                R.string.details_created to order.createdAt,
                R.string.details_updated to order.updatedAt,
                order.completedAt?.let { R.string.details_completed to it },
            ).forEach { (label, raw) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = c.ink2, modifier = Modifier.weight(1f))
                    Text(
                        parseInstant(raw)?.let { Format.dateTime(it, locale) }.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.ink,
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonRow(caption: String, person: UserSummary?, action: (@Composable () -> Unit)? = null) {
    val c = Rf.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (person != null) {
            Avatar(person.fullName, size = 40.dp)
        } else {
            Box(Modifier.size(40.dp).clip(CircleShape).background(c.warn.soft), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Build, contentDescription = null, tint = c.warn.ink, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Caption(caption)
            Text(
                person?.fullName ?: stringResource(R.string.details_unassigned),
                style = MaterialTheme.typography.titleSmall,
                color = if (person == null) c.warn.ink else c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (person != null && person.email.isNotBlank()) {
                Text(person.email, style = MaterialTheme.typography.bodySmall, color = c.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (action != null) action()
    }
}

// endregion

// region Estimate

fun LazyListScope.estimateSection(
    estimate: Estimate?,
    role: UserRole,
    onAdd: () -> Unit,
    onEdit: (OrderItem) -> Unit,
) {
    if (estimate == null) {
        item(key = "estimate-loading") { SkeletonBlock(Modifier.readable().height(160.dp), RoundedCornerShape(20.dp)) }
        return
    }

    if (estimate.awaitingApproval && role != UserRole.Client) {
        item(key = "estimate-sent") {
            val c = Rf.colors
            RfCard(Modifier.readable(), tone = c.info, padding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = c.info.ink)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.estimate_sent_to_client), style = MaterialTheme.typography.bodyMedium, color = c.info.ink)
                }
            }
        }
    }

    if (estimate.items.isEmpty()) {
        item(key = "estimate-empty") {
            EmptyState(
                icon = Icons.Rounded.Receipt,
                title = stringResource(R.string.estimate_empty_title),
                text = stringResource(if (estimate.isEditable) R.string.estimate_empty_editable else R.string.estimate_empty_readonly),
                action = if (estimate.isEditable) {
                    { RfButton(stringResource(R.string.estimate_add_item), onClick = onAdd, icon = Icons.Rounded.Add) }
                } else {
                    null
                },
            )
        }
        return
    }

    item(key = "estimate-items") {
        val c = Rf.colors
        RfCard(Modifier.readable(), padding = PaddingValues(vertical = 6.dp)) {
            estimate.items.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = c.line)
                ItemRow(item, editable = estimate.isEditable, onClick = { onEdit(item) })
            }
        }
    }

    item(key = "estimate-totals") {
        val c = Rf.colors
        val locale = appLocale()
        RfCard(Modifier.readable(), tone = c.accentTone) {
            TotalLine(stringResource(R.string.estimate_labor), Format.money(estimate.laborTotal, locale))
            TotalLine(stringResource(R.string.estimate_parts), Format.money(estimate.partsTotal, locale))
            HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.accentLine)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.estimate_total), style = MaterialTheme.typography.titleMedium, color = c.ink, modifier = Modifier.weight(1f))
                Text(Format.money(estimate.total, locale), style = MaterialTheme.typography.headlineSmall, color = c.accentInk)
            }
        }
    }

    if (estimate.isEditable) {
        item(key = "estimate-add") {
            RfButton(
                text = stringResource(R.string.estimate_add_item),
                onClick = onAdd,
                kind = ButtonKind.Secondary,
                icon = Icons.Rounded.Add,
                modifier = Modifier.readable(),
            )
        }
    }
}

@Composable
private fun ItemRow(item: OrderItem, editable: Boolean, onClick: () -> Unit) {
    val c = Rf.colors
    val locale = appLocale()
    val tone = if (item.type == OrderItemType.Labor) c.info else c.accentTone
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (editable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(if (item.type == OrderItemType.Labor) Icons.Rounded.Build else Icons.Rounded.Memory, tone, size = 38.dp, iconSize = 19.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(R.string.estimate_qty_price, Format.number(item.quantity, locale), Format.money(item.unitPrice, locale)) +
                    " · " + stringResource(item.type.labelRes()),
                style = MaterialTheme.typography.bodySmall,
                color = c.ink3,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(Format.money(item.total, locale), style = MaterialTheme.typography.titleSmall, color = c.ink)
    }
}

@Composable
private fun TotalLine(label: String, value: String) {
    val c = Rf.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.ink2, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = c.ink)
    }
}

// endregion

// region Messages

fun LazyListScope.messagesSection(comments: List<CommentDto>?, meId: String?) {
    if (comments == null) {
        items(3) { index ->
            Row(Modifier.readable(), horizontalArrangement = if (index % 2 == 0) Arrangement.Start else Arrangement.End) {
                SkeletonBlock(Modifier.width(220.dp).height(56.dp), RoundedCornerShape(18.dp))
            }
        }
        return
    }

    if (comments.isEmpty()) {
        item(key = "messages-empty") {
            EmptyState(
                icon = Icons.Rounded.Forum,
                title = stringResource(R.string.comments_empty_title),
                text = stringResource(R.string.comments_empty_text),
            )
        }
        return
    }

    var previousDay: LocalDate? = null
    comments.sortedBy { it.createdAt }.forEach { comment ->
        val instant = parseInstant(comment.createdAt)
        val day = instant?.let { Format.localDate(it) }
        if (day != null && day != previousDay) {
            previousDay = day
            item(key = "day-$day") { DaySeparator(day) }
        }
        item(key = comment.id) {
            Bubble(comment, mine = comment.author.id == meId)
        }
    }
}

@Composable
private fun DaySeparator(day: LocalDate) {
    val c = Rf.colors
    val locale = appLocale()
    val today = LocalDate.now()
    val text = when (day) {
        today -> stringResource(R.string.time_today)
        today.minusDays(1) -> stringResource(R.string.time_yesterday)
        else -> Format.dayMonth(day, locale)
    }
    Box(Modifier.readable().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = c.ink3,
            modifier = Modifier
                .clip(CircleShape)
                .background(c.surface2)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun Bubble(comment: CommentDto, mine: Boolean) {
    val c = Rf.colors
    val locale = appLocale()
    val time = parseInstant(comment.createdAt)?.let { Format.time(it, locale) }.orEmpty()

    val background = when {
        comment.isInternal -> c.warn.soft
        mine -> c.accent
        else -> c.surface
    }
    val content = when {
        comment.isInternal -> c.ink
        mine -> c.onAccent
        else -> c.ink
    }
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (mine) 18.dp else 6.dp,
        bottomEnd = if (mine) 6.dp else 18.dp,
    )

    Row(
        modifier = Modifier.readable(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) {
            Avatar(comment.author.fullName, size = 30.dp)
            Spacer(Modifier.width(8.dp))
        }
        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
            if (!mine) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(comment.author.fullName, style = MaterialTheme.typography.labelMedium, color = c.ink2)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(comment.author.role.labelRes()), style = MaterialTheme.typography.labelSmall, color = c.ink3)
                }
                Spacer(Modifier.height(3.dp))
            }
            Column(
                Modifier
                    .widthIn(max = 300.dp)
                    .clip(shape)
                    .background(background)
                    .then(
                        if (!mine && !comment.isInternal) {
                            Modifier.border(1.dp, c.line, shape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (comment.isInternal) {
                    ToneBadge(
                        text = stringResource(R.string.comments_internal_badge),
                        tone = c.warn,
                        icon = Icons.Rounded.Lock,
                        dot = false,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(comment.text, style = MaterialTheme.typography.bodyMedium, color = content)
            }
            Spacer(Modifier.height(3.dp))
            Text(time, style = MaterialTheme.typography.labelSmall, color = c.ink3)
        }
    }
}

// endregion

// region History

fun LazyListScope.historySection(history: List<StatusHistoryEntry>?) {
    if (history == null) {
        item(key = "history-loading") { SkeletonBlock(Modifier.readable().height(200.dp), RoundedCornerShape(20.dp)) }
        return
    }
    if (history.isEmpty()) {
        item(key = "history-empty") {
            EmptyState(icon = Icons.Rounded.History, title = stringResource(R.string.history_empty), text = "")
        }
        return
    }

    item(key = "history") {
        val c = Rf.colors
        val locale = appLocale()
        val entries = history.sortedByDescending { it.changedAt }
        RfCard(Modifier.readable()) {
            entries.forEachIndexed { index, entry ->
                val tone = entry.toStatus.tone()
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .padding(top = 4.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(tone.solid),
                        )
                        if (index < entries.lastIndex) {
                            Box(
                                Modifier
                                    .padding(vertical = 4.dp)
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(c.line),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f).padding(bottom = 14.dp)) {
                        Text(
                            if (entry.fromStatus == null) stringResource(R.string.history_created) else entry.toStatus.label(),
                            style = MaterialTheme.typography.titleSmall,
                            color = c.ink,
                        )
                        Text(
                            listOfNotNull(
                                entry.changedBy.fullName,
                                parseInstant(entry.changedAt)?.let { Format.dateTime(it, locale) },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.ink3,
                        )
                        val comment = entry.comment
                        if (!comment.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "“$comment”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.ink2,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.surface2)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

// endregion
