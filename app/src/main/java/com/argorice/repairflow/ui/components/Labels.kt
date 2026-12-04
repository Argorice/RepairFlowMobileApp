package com.argorice.repairflow.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.argorice.repairflow.R
import com.argorice.repairflow.data.model.OrderItemType
import com.argorice.repairflow.data.model.OrderPriority
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.ui.theme.Rf
import com.argorice.repairflow.ui.theme.Tone

/** The main road of a request; the timeline is drawn along it. */
val MainPath = listOf(
    OrderStatus.New,
    OrderStatus.Diagnostics,
    OrderStatus.AwaitingEstimateApproval,
    OrderStatus.InProgress,
    OrderStatus.ReadyForPickup,
    OrderStatus.Completed,
)

val OrderStatus.isClosed: Boolean
    get() = this == OrderStatus.Completed || this == OrderStatus.Cancelled || this == OrderStatus.ClientRejected

/** Cancel and decline are steps back: they never get the primary button. */
val OrderStatus.isDestructiveTarget: Boolean
    get() = this == OrderStatus.Cancelled || this == OrderStatus.ClientRejected

@StringRes
fun OrderStatus.labelRes(): Int = when (this) {
    OrderStatus.New -> R.string.status_new
    OrderStatus.Diagnostics -> R.string.status_diagnostics
    OrderStatus.AwaitingEstimateApproval -> R.string.status_awaiting
    OrderStatus.InProgress -> R.string.status_in_progress
    OrderStatus.ReadyForPickup -> R.string.status_ready
    OrderStatus.Completed -> R.string.status_completed
    OrderStatus.Cancelled -> R.string.status_cancelled
    OrderStatus.ClientRejected -> R.string.status_rejected
}

@Composable
@ReadOnlyComposable
fun OrderStatus.label(): String = stringResource(labelRes())

@Composable
@ReadOnlyComposable
fun OrderStatus.tone(): Tone {
    val c = Rf.colors
    return when (this) {
        OrderStatus.New -> c.neutral
        OrderStatus.Diagnostics -> c.info
        OrderStatus.AwaitingEstimateApproval -> c.warn
        OrderStatus.InProgress -> c.accentTone
        OrderStatus.ReadyForPickup -> c.success
        OrderStatus.Completed -> c.done
        OrderStatus.Cancelled -> c.neutral
        OrderStatus.ClientRejected -> c.danger
    }
}

/** A transition button names the action, not the status: "Start diagnostics", not "Diagnostics". */
@StringRes
fun transitionLabelRes(from: OrderStatus, to: OrderStatus): Int {
    if (from == OrderStatus.AwaitingEstimateApproval && to == OrderStatus.Diagnostics) return R.string.transition_revise
    return when (to) {
        OrderStatus.New -> R.string.transition_new
        OrderStatus.Diagnostics -> R.string.transition_diagnostics
        OrderStatus.AwaitingEstimateApproval -> R.string.transition_awaiting
        OrderStatus.InProgress -> R.string.transition_in_progress
        OrderStatus.ReadyForPickup -> R.string.transition_ready
        OrderStatus.Completed -> R.string.transition_completed
        OrderStatus.Cancelled -> R.string.transition_cancelled
        OrderStatus.ClientRejected -> R.string.transition_rejected
    }
}

@StringRes
fun OrderPriority.labelRes(): Int = when (this) {
    OrderPriority.Low -> R.string.priority_low
    OrderPriority.Normal -> R.string.priority_normal
    OrderPriority.High -> R.string.priority_high
}

@StringRes
fun UserRole.labelRes(): Int = when (this) {
    UserRole.Client -> R.string.role_client
    UserRole.Technician -> R.string.role_technician
    UserRole.Manager -> R.string.role_manager
}

@StringRes
fun UserRole.pluralLabelRes(): Int = when (this) {
    UserRole.Client -> R.string.role_clients
    UserRole.Technician -> R.string.role_technicians
    UserRole.Manager -> R.string.role_managers
}

@Composable
@ReadOnlyComposable
fun UserRole.tone(): Tone {
    val c = Rf.colors
    return when (this) {
        UserRole.Client -> c.neutral
        UserRole.Technician -> c.info
        UserRole.Manager -> c.accentTone
    }
}

@StringRes
fun OrderItemType.labelRes(): Int = when (this) {
    OrderItemType.Labor -> R.string.item_labor
    OrderItemType.Part -> R.string.item_part
}

/** Device types are stored as codes; anything else is the customer's own words, shown as is. */
object DeviceTypes {
    val codes = listOf("laptop", "phone", "tablet", "tv", "monitor", "console", "printer")

    @StringRes
    fun labelRes(code: String): Int? = when (code.lowercase()) {
        "laptop" -> R.string.device_laptop
        "phone" -> R.string.device_phone
        "tablet" -> R.string.device_tablet
        "tv" -> R.string.device_tv
        "monitor" -> R.string.device_monitor
        "console" -> R.string.device_console
        "printer" -> R.string.device_printer
        else -> null
    }

    fun icon(code: String): ImageVector = when (code.lowercase()) {
        "laptop" -> Icons.Rounded.Laptop
        "phone" -> Icons.Rounded.Smartphone
        "tablet" -> Icons.Rounded.TabletAndroid
        "tv" -> Icons.Rounded.Tv
        "monitor" -> Icons.Rounded.DesktopWindows
        "console" -> Icons.Rounded.VideogameAsset
        "printer" -> Icons.Rounded.Print
        else -> Icons.Rounded.DevicesOther
    }
}

@Composable
@ReadOnlyComposable
fun deviceLabel(code: String): String = DeviceTypes.labelRes(code)?.let { stringResource(it) } ?: code
