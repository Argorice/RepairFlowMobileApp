package com.argorice.repairflow.ui.shell

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.MessageTone
import com.argorice.repairflow.core.resolve
import com.argorice.repairflow.data.auth.Session
import com.argorice.repairflow.data.model.UserDto
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.feature.create.CreateOrderScreen
import com.argorice.repairflow.feature.dashboard.DashboardScreen
import com.argorice.repairflow.feature.order.OrderDetailsScreen
import com.argorice.repairflow.feature.orders.OrdersRoute
import com.argorice.repairflow.feature.profile.ProfileScreen
import com.argorice.repairflow.feature.users.UsersScreen
import com.argorice.repairflow.ui.components.LogoMark
import com.argorice.repairflow.ui.theme.Rf

private class ToneVisuals(
    override val message: String,
    val tone: MessageTone,
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Short
}

/**
 * The signed-in app. Phones get a bottom bar, tablets and unfolded foldables a navigation rail;
 * on wide screens the request list and the request open side by side.
 */
@Composable
fun MainShell() {
    val container = LocalAppContainer.current
    val session by container.auth.session.collectAsStateWithLifecycle()

    // Keep the last user while the shell fades out after sign-out.
    val current = (session as? Session.SignedIn)?.user
    var lastUser by remember { mutableStateOf(current) }
    SideEffect { if (current != null) lastUser = current }
    val user = current ?: lastUser ?: return

    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        container.messenger.messages.collect { message ->
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(ToneVisuals(message.text.resolve(context), message.tone))
        }
    }

    val items = remember(user.role) { topLevelFor(user.role) }
    val start = items.first().route
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTopLevel = route == null || items.any { it.route == route }

    val select: (String) -> Unit = { target ->
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Rf.colors.canvas)) {
        val layout = when {
            maxWidth >= 840.dp -> ShellLayout.Expanded
            maxWidth >= 600.dp -> ShellLayout.Medium
            else -> ShellLayout.Compact
        }
        val showBottomBar = layout == ShellLayout.Compact && isTopLevel
        val screenInsets = when {
            layout != ShellLayout.Compact -> WindowInsets.systemBars.only(WindowInsetsSides.End + WindowInsetsSides.Top + WindowInsetsSides.Bottom)
            showBottomBar -> WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
            else -> WindowInsets.systemBars
        }

        CompositionLocalProvider(
            LocalShellLayout provides layout,
            LocalScreenInsets provides screenInsets,
        ) {
            Row(Modifier.fillMaxSize()) {
                if (layout != ShellLayout.Compact) {
                    AppRail(
                        items = items,
                        route = route,
                        role = user.role,
                        onSelect = select,
                        onCreate = { nav.navigate(Routes.CREATE) },
                    )
                    VerticalDivider(color = Rf.colors.line)
                }

                Box(Modifier.weight(1f)) {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            AppNavHost(nav = nav, start = start, user = user, onSelectTab = select)
                        }
                        AnimatedVisibility(
                            visible = showBottomBar,
                            enter = expandVertically(tween(220)) + fadeIn(),
                            exit = shrinkVertically(tween(220)) + fadeOut(),
                        ) {
                            AppBottomBar(items = items, route = route, onSelect = select)
                        }
                    }

                    SnackbarHost(
                        hostState = snackbar,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
                            .padding(bottom = if (showBottomBar) 84.dp else 12.dp),
                    ) { data ->
                        val tone = (data.visuals as? ToneVisuals)?.tone ?: MessageTone.Info
                        AppSnackbar(data.visuals.message, tone)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(nav: NavHostController, start: String, user: UserDto, onSelectTab: (String) -> Unit) {
    NavHost(
        navController = nav,
        startDestination = start,
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = { fadeOut(tween(160)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(160)) },
    ) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(onShowOrders = { onSelectTab(Routes.ORDERS) })
        }

        composable(Routes.ORDERS) {
            OrdersRoute(
                user = user,
                onOpen = { id -> nav.navigate(Routes.order(id)) },
                onCreate = { nav.navigate(Routes.CREATE) },
            )
        }

        composable(
            route = Routes.ORDER,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300)) + fadeIn(tween(300)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(280)) + fadeOut(tween(280)) },
        ) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            OrderDetailsScreen(orderId = id, onBack = { nav.popBackStack() })
        }

        composable(
            route = Routes.CREATE,
            enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(320)) + fadeIn(tween(320)) },
            popExitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, tween(280)) + fadeOut(tween(280)) },
        ) {
            CreateOrderScreen(
                onBack = { nav.popBackStack() },
                onCreated = { id ->
                    nav.popBackStack()
                    nav.navigate(Routes.order(id))
                },
            )
        }

        composable(Routes.USERS) { UsersScreen() }

        composable(Routes.PROFILE) { ProfileScreen() }
    }
}

@Composable
private fun AppBottomBar(items: List<TopLevel>, route: String?, onSelect: (String) -> Unit) {
    val c = Rf.colors
    Column {
        HorizontalDivider(color = c.line)
        NavigationBar(containerColor = c.surface, tonalElevation = 0.dp) {
            items.forEach { item ->
                val selected = route == item.route
                NavigationBarItem(
                    selected = selected,
                    onClick = { if (!selected) onSelect(item.route) },
                    icon = { Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null) },
                    label = { Text(stringResource(item.label), style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = c.accentInk,
                        selectedTextColor = c.accentInk,
                        indicatorColor = c.accentSoft,
                        unselectedIconColor = c.ink3,
                        unselectedTextColor = c.ink3,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AppRail(
    items: List<TopLevel>,
    route: String?,
    role: UserRole,
    onSelect: (String) -> Unit,
    onCreate: () -> Unit,
) {
    val c = Rf.colors
    NavigationRail(
        containerColor = c.surface,
        header = {
            Spacer(Modifier.height(8.dp))
            LogoMark(markSize = 40.dp)
            if (role == UserRole.Client) {
                Spacer(Modifier.height(16.dp))
                FloatingActionButton(
                    onClick = onCreate,
                    containerColor = c.accent,
                    contentColor = c.onAccent,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.nav_new_order))
                }
            }
            Spacer(Modifier.height(12.dp))
        },
    ) {
        items.forEach { item ->
            val selected = route == item.route
            NavigationRailItem(
                selected = selected,
                onClick = { if (!selected) onSelect(item.route) },
                icon = { Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null) },
                label = { Text(stringResource(item.label), style = MaterialTheme.typography.labelMedium) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = c.accentInk,
                    selectedTextColor = c.accentInk,
                    indicatorColor = c.accentSoft,
                    unselectedIconColor = c.ink3,
                    unselectedTextColor = c.ink3,
                ),
            )
        }
    }
}

@Composable
private fun AppSnackbar(message: String, tone: MessageTone) {
    val c = Rf.colors
    val icon = when (tone) {
        MessageTone.Error -> Icons.Rounded.ErrorOutline
        else -> Icons.Rounded.CheckCircle
    }
    val iconTint = when (tone) {
        MessageTone.Error -> c.danger.solid
        MessageTone.Success -> c.success.solid
        MessageTone.Info -> c.accentLine
    }
    Snackbar(
        modifier = Modifier.padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        containerColor = c.ink,
        contentColor = c.surface,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (tone != MessageTone.Info) {
                Icon(icon, contentDescription = null, tint = iconTint)
                Spacer(Modifier.width(10.dp))
            }
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
