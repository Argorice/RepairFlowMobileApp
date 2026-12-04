package com.argorice.repairflow.ui.shell

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.argorice.repairflow.R
import com.argorice.repairflow.data.model.UserRole

object Routes {
    const val DASHBOARD = "dashboard"
    const val ORDERS = "orders"
    const val ORDER = "order/{id}"
    const val CREATE = "create"
    const val USERS = "users"
    const val PROFILE = "profile"

    fun order(id: String) = "order/$id"
}

data class TopLevel(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

fun topLevelFor(role: UserRole): List<TopLevel> {
    val orders = TopLevel(
        Routes.ORDERS,
        if (role == UserRole.Client) R.string.nav_my_orders else R.string.nav_orders,
        Icons.Outlined.Build,
        Icons.Rounded.Build,
    )
    val profile = TopLevel(Routes.PROFILE, R.string.nav_profile, Icons.Outlined.Person, Icons.Rounded.Person)

    return when (role) {
        UserRole.Manager -> listOf(
            TopLevel(Routes.DASHBOARD, R.string.nav_dashboard, Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
            orders,
            TopLevel(Routes.USERS, R.string.nav_users, Icons.Outlined.People, Icons.Rounded.People),
            profile,
        )
        else -> listOf(orders, profile)
    }
}
