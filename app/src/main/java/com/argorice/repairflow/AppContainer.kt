package com.argorice.repairflow

import android.app.Application
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import coil.ImageLoader
import com.argorice.repairflow.core.Messenger
import com.argorice.repairflow.data.auth.AuthRepository
import com.argorice.repairflow.data.auth.Session
import com.argorice.repairflow.data.files.FileHelper
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.data.network.ApiClient
import com.argorice.repairflow.data.network.RepairFlowApi
import com.argorice.repairflow.data.network.SecureStore
import com.argorice.repairflow.data.prefs.AppPreferences
import com.argorice.repairflow.data.realtime.OrdersRealtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Hand-rolled dependency graph: small enough that a DI framework would only add build time. */
class AppContainer(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val messenger = Messenger()
    val preferences = AppPreferences(app)
    val client = ApiClient(SecureStore(app))
    val api: RepairFlowApi get() = client.api
    val auth = AuthRepository(client, messenger)
    val realtime = OrdersRealtime(client.http, client.baseUrl, auth, scope)
    val files = FileHelper(app, client)

    /** Attachment previews need the bearer token, so images go through the same HTTP client. */
    val imageLoader: ImageLoader = ImageLoader.Builder(app)
        .okHttpClient(client.http)
        .crossfade(true)
        .build()

    /** "Show requests" on the dashboard opens the list pre-filtered; the list picks this up. */
    val ordersFilter = MutableStateFlow<OrderStatus?>(null)

    /** A request changed here (status, estimate, people): lists refresh without a pull. */
    val orderUpdates = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private var foreground = false

    init {
        scope.launch { auth.session.collect { syncRealtime() } }

        // Keep the socket only while the app is on screen: no battery drain in the background.
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    foreground = true
                    syncRealtime()
                }

                override fun onStop(owner: LifecycleOwner) {
                    foreground = false
                    syncRealtime()
                }
            },
        )
    }

    private fun syncRealtime() {
        if (foreground && auth.session.value is Session.SignedIn) realtime.start() else realtime.stop()
    }
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer is not provided") }
