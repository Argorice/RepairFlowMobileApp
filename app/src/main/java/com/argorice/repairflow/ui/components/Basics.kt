package com.argorice.repairflow.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.argorice.repairflow.ui.theme.Rf
import com.argorice.repairflow.ui.theme.Tone
import kotlin.math.absoluteValue

val CardShape = RoundedCornerShape(20.dp)

/** Content never stretches wider than a comfortable reading column on tablets. */
fun Modifier.readable(maxWidth: Dp = 720.dp): Modifier = this.widthIn(max = maxWidth).fillMaxWidth()

@Composable
fun RfCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    tone: Tone? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Rf.colors
    val background = tone?.soft ?: c.surface
    val border = tone?.line ?: c.line
    var base = modifier
        .clip(CardShape)
        .background(background)
        .border(1.dp, border, CardShape)
    if (onClick != null) base = base.clickable(onClick = onClick)
    Column(modifier = base.padding(padding), content = content)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = Rf.colors.ink,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) trailing()
    }
}

/** Small uppercase-free caption above a value, the way native settings screens do it. */
@Composable
fun Caption(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = MaterialTheme.typography.labelMedium, color = Rf.colors.ink3, modifier = modifier)
}

enum class ButtonKind { Primary, Secondary, Danger, Ghost }

@Composable
fun RfButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
) {
    val c = Rf.colors
    val container = when (kind) {
        ButtonKind.Primary -> c.accent
        ButtonKind.Secondary -> c.surface
        ButtonKind.Danger -> c.danger.soft
        ButtonKind.Ghost -> Color.Transparent
    }
    val content = when (kind) {
        ButtonKind.Primary -> c.onAccent
        ButtonKind.Secondary -> c.ink
        ButtonKind.Danger -> c.danger.ink
        ButtonKind.Ghost -> c.accentInk
    }
    val border = when (kind) {
        ButtonKind.Secondary -> BorderStroke(1.dp, c.lineStrong)
        ButtonKind.Danger -> BorderStroke(1.dp, c.danger.line)
        else -> null
    }

    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = if (compact) 40.dp else 52.dp),
        enabled = enabled && !loading,
        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = if (loading) container else c.surface3,
            disabledContentColor = if (loading) content else c.ink3,
        ),
        border = border,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = if (compact) 14.dp else 20.dp, vertical = 0.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = content)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Status-like pill: tinted background, solid dot, readable text. */
@Composable
fun ToneBadge(text: String, tone: Tone, modifier: Modifier = Modifier, dot: Boolean = true, icon: ImageVector? = null) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(tone.soft)
            .border(1.dp, tone.line, CircleShape)
            .padding(start = if (dot || icon != null) 8.dp else 10.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when {
            icon != null -> Icon(icon, contentDescription = null, tint = tone.ink, modifier = Modifier.size(14.dp))
            dot -> Box(Modifier.size(7.dp).clip(CircleShape).background(tone.solid))
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = tone.ink, maxLines = 1)
    }
}

@Composable
fun IconTile(
    icon: ImageVector,
    tone: Tone,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(tone.soft),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tone.ink, modifier = Modifier.size(iconSize))
    }
}

/** Initials on a tinted circle; the colour is stable per name so people are easy to tell apart. */
@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val c = Rf.colors
    val tones = listOf(c.accentTone, c.info, c.success, c.warn, c.danger, c.done)
    val tone = tones[name.hashCode().absoluteValue % tones.size]
    val initials = name.split(' ', '-').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(tone.soft).border(1.dp, tone.line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials.ifEmpty { "?" },
            color = tone.ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.38f).sp,
        )
    }
}

@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(10.dp)) {
    val c = Rf.colors
    val transition = rememberInfiniteTransition(label = "skeleton")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "shift",
    )
    val brush = Brush.linearGradient(
        colors = listOf(c.surface2, c.surface3, c.surface2),
        start = Offset(shift * 500f, 0f),
        end = Offset(shift * 500f + 500f, 120f),
    )
    Box(modifier.clip(shape).background(brush))
}

@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    RfCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(Modifier.size(44.dp), RoundedCornerShape(14.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                SkeletonBlock(Modifier.width(90.dp).height(12.dp))
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(16.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        SkeletonBlock(Modifier.width(120.dp).height(22.dp), RoundedCornerShape(11.dp))
    }
}

@Composable
fun CenteredBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier, contentAlignment = Alignment.Center, content = content)
}

@Composable
fun SelectablePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    icon: ImageVector? = null,
) {
    val c = Rf.colors
    val background by animateColorAsState(if (selected) c.accentSoft else c.surface, label = "pillBg")
    val border by animateColorAsState(if (selected) c.accentLine else c.line, label = "pillBorder")
    val content = if (selected) c.accentInk else c.ink2
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        if (dotColor != null) Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        Text(text, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

/** iOS-style segmented control: equal segments, the selected one lifts onto a surface. */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (T) -> String,
) {
    val c = Rf.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface2)
            .border(1.dp, c.line, RoundedCornerShape(14.dp))
            .padding(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val background by animateColorAsState(if (isSelected) c.surface else Color.Transparent, label = "segment")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(background)
                    .then(if (isSelected) Modifier.border(1.dp, c.line, RoundedCornerShape(10.dp)) else Modifier)
                    .clickable { onSelect(option) }
                    .padding(vertical = 9.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) c.ink else c.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
