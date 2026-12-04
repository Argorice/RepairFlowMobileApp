package com.argorice.repairflow.feature.order

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Format
import com.argorice.repairflow.core.appLocale
import com.argorice.repairflow.data.model.AttachmentDto
import com.argorice.repairflow.data.model.OrderItem
import com.argorice.repairflow.data.model.OrderItemType
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.ui.components.Avatar
import com.argorice.repairflow.ui.components.ButtonKind
import com.argorice.repairflow.ui.components.RfButton
import com.argorice.repairflow.ui.components.RfSheet
import com.argorice.repairflow.ui.components.RfTextField
import com.argorice.repairflow.ui.components.SegmentedControl
import com.argorice.repairflow.ui.components.isDestructiveTarget
import com.argorice.repairflow.ui.components.label
import com.argorice.repairflow.ui.components.labelRes
import com.argorice.repairflow.ui.components.transitionLabelRes
import com.argorice.repairflow.ui.theme.Rf

@Composable
fun TransitionSheet(
    from: OrderStatus,
    to: OrderStatus,
    busy: Boolean,
    onConfirm: (String, () -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var comment by rememberSaveable { mutableStateOf("") }
    RfSheet(
        onDismiss = onDismiss,
        title = stringResource(transitionLabelRes(from, to)),
        subtitle = stringResource(R.string.details_confirm_text, to.label()),
    ) { close ->
        RfTextField(
            value = comment,
            onValueChange = { comment = it },
            label = stringResource(R.string.details_comment),
            supporting = stringResource(R.string.details_comment_hint),
            singleLine = false,
            minLines = 3,
        )
        Spacer(Modifier.height(16.dp))
        SheetButtons(
            confirm = stringResource(transitionLabelRes(from, to)),
            danger = to.isDestructiveTarget,
            busy = busy,
            onCancel = close,
            onConfirm = { onConfirm(comment, close) },
        )
    }
}

@Composable
fun DeclineSheet(busy: Boolean, onConfirm: (String, () -> Unit) -> Unit, onDismiss: () -> Unit) {
    var reason by rememberSaveable { mutableStateOf("") }
    RfSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.details_decline_title),
        subtitle = stringResource(R.string.details_decline_text),
    ) { close ->
        RfTextField(
            value = reason,
            onValueChange = { reason = it },
            label = stringResource(R.string.details_reason),
            supporting = stringResource(R.string.optional),
            singleLine = false,
            minLines = 3,
        )
        Spacer(Modifier.height(16.dp))
        SheetButtons(
            confirm = stringResource(R.string.details_decline),
            danger = true,
            busy = busy,
            onCancel = close,
            onConfirm = { onConfirm(reason, close) },
        )
    }
}

@Composable
fun AssignSheet(vm: OrderDetailsViewModel, currentId: String?, busy: Boolean, onDismiss: () -> Unit) {
    val c = Rf.colors
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.loadTechnicians() }

    RfSheet(onDismiss = onDismiss, title = stringResource(R.string.details_assign)) { close ->
        val technicians = state.technicians
        if (technicians == null) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent)
            }
        } else {
            technicians.forEach { tech ->
                val selected = tech.id == currentId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) c.accentSoft else Color.Transparent)
                        .clickable(enabled = !busy && !selected) { vm.assign(tech.id, close) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(tech.fullName, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tech.fullName, style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Text(tech.email, style = MaterialTheme.typography.bodySmall, color = c.ink3)
                    }
                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = c.accent)
                }
            }
            if (currentId != null) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.line)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !busy) { vm.assign(null, close) }
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = c.danger.ink)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.details_unassign), style = MaterialTheme.typography.titleSmall, color = c.danger.ink)
                }
            }
        }
    }
}

@Composable
fun ItemSheet(
    item: OrderItem?,
    busy: Boolean,
    onSave: (OrderItemType, String, Double, Double, () -> Unit) -> Unit,
    onDelete: (OrderItem, () -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val locale = appLocale()
    var type by rememberSaveable { mutableStateOf(item?.type ?: OrderItemType.Labor) }
    var name by rememberSaveable { mutableStateOf(item?.name.orEmpty()) }
    var quantity by rememberSaveable { mutableStateOf(item?.quantity?.let { Format.number(it, locale) } ?: "1") }
    var price by rememberSaveable { mutableStateOf(item?.unitPrice?.let { Format.number(it, locale) } ?: "") }
    var tried by remember { mutableStateOf(false) }

    val quantityValue = quantity.toDecimal()
    val priceValue = price.toDecimal()
    val nameError = tried && name.isBlank()
    val quantityError = tried && (quantityValue == null || quantityValue <= 0)
    val priceError = tried && (priceValue == null || priceValue < 0)

    RfSheet(
        onDismiss = onDismiss,
        title = stringResource(if (item == null) R.string.estimate_add_item else R.string.estimate_edit_item),
    ) { close ->
        SegmentedControl(
            options = listOf(OrderItemType.Labor, OrderItemType.Part),
            selected = type,
            onSelect = { type = it },
            label = { stringResource(it.labelRes()) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))
        RfTextField(
            value = name,
            onValueChange = { name = it },
            label = stringResource(R.string.estimate_name),
            placeholder = stringResource(if (type == OrderItemType.Labor) R.string.estimate_name_labor_hint else R.string.estimate_name_part_hint),
            error = if (nameError) " " else null,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RfTextField(
                value = quantity,
                onValueChange = { quantity = it },
                label = stringResource(R.string.estimate_quantity),
                error = if (quantityError) " " else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            RfTextField(
                value = price,
                onValueChange = { price = it },
                label = stringResource(R.string.estimate_unit_price),
                error = if (priceError) " " else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1.4f),
            )
        }
        Spacer(Modifier.height(16.dp))
        RfButton(
            text = stringResource(R.string.action_save),
            onClick = {
                tried = true
                val q = quantityValue
                val p = priceValue
                if (name.isNotBlank() && q != null && q > 0 && p != null && p >= 0) onSave(type, name, q, p, close)
            },
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
        )
        if (item != null) {
            Spacer(Modifier.height(8.dp))
            RfButton(
                text = stringResource(R.string.action_delete),
                onClick = { onDelete(item, close) },
                kind = ButtonKind.Danger,
                icon = Icons.Rounded.Delete,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Accepts "1 234,50" and "1234.5" alike: people type prices the way their locale writes them. */
internal fun String.toDecimal(): Double? =
    filterNot { it.isWhitespace() || it == '\u00A0' || it == '\u202F' }.replace(',', '.').toDoubleOrNull()

@Composable
private fun SheetButtons(confirm: String, danger: Boolean, busy: Boolean, onCancel: () -> Unit, onConfirm: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RfButton(
            text = stringResource(R.string.action_cancel),
            onClick = onCancel,
            kind = ButtonKind.Secondary,
            enabled = !busy,
            modifier = Modifier.weight(1f),
        )
        RfButton(
            text = confirm,
            onClick = onConfirm,
            kind = if (danger) ButtonKind.Danger else ButtonKind.Primary,
            loading = busy,
            modifier = Modifier.weight(1.4f),
        )
    }
}

/** Full-screen photo with pinch to zoom; delete for the uploader and managers. */
@Composable
fun ImageViewer(file: AttachmentDto, canDelete: Boolean, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val container = LocalAppContainer.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(
                model = container.client.baseUrl + file.url,
                contentDescription = file.fileName,
                imageLoader = container.imageLoader,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (scale == 1f) Offset.Zero else offset + pan
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = Color.White)
                }
                Text(
                    file.fileName,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete), tint = Color.White)
                    }
                }
            }
        }
    }
}
