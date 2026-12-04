package com.argorice.repairflow.data.network

import com.argorice.repairflow.BuildConfig
import com.argorice.repairflow.R
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.core.parseInstant
import com.argorice.repairflow.data.model.AuthResponse
import com.argorice.repairflow.data.prefs.AppPreferences
import kotlinx.serialization.SerializationException
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

sealed interface RefreshResult {
    data class Success(val auth: AuthResponse) : RefreshResult

    /** The server no longer accepts the refresh token: the user has to sign in again. */
    data object Rejected : RefreshResult

    /** Network trouble: the session may still be fine, try later. */
    data class Failed(val error: UiText) : RefreshResult
}

/**
 * HTTP stack: short-lived access token in memory, refresh token in an encrypted cookie jar,
 * and a single synchronized refresh when any call comes back with 401.
 */
class ApiClient(secure: SecureStore) {

    interface SessionListener {
        fun onRefreshed(auth: AuthResponse)

        fun onExpired()
    }

    @Volatile
    var listener: SessionListener? = null

    @Volatile
    var accessToken: String? = null
        private set

    @Volatile
    var accessExpiresAt: Long = 0L
        private set

    val baseUrl: String = BuildConfig.API_URL.trimEnd('/')

    private val cookies = RefreshCookieJar(secure)
    private val refreshLock = Any()

    /** Used for the refresh call itself: no auth header, no authenticator, so no loops. */
    private val plain: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookies)
        // The free demo server sleeps when idle and needs up to a minute to wake up.
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(75, TimeUnit.SECONDS)
        .writeTimeout(75, TimeUnit.SECONDS)
        .addInterceptor(
            Interceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("Accept-Language", AppPreferences.requestLanguage())
                        .build(),
                )
            },
        )
        .build()

    val http: OkHttpClient = plain.newBuilder()
        .addInterceptor(
            Interceptor { chain ->
                val request = chain.request()
                val token = accessToken
                chain.proceed(
                    if (token != null && request.header("Authorization") == null) {
                        request.newBuilder().header("Authorization", "Bearer $token").build()
                    } else {
                        request
                    },
                )
            },
        )
        .authenticator(
            object : Authenticator {
                override fun authenticate(route: Route?, response: Response): Request? = reauthenticate(response)
            },
        )
        .build()

    val api: RepairFlowApi = Retrofit.Builder()
        .baseUrl("$baseUrl/")
        .client(http)
        .addConverterFactory(AppJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(RepairFlowApi::class.java)

    fun hasRefreshToken(): Boolean = cookies.hasToken()

    fun accept(auth: AuthResponse) {
        accessToken = auth.accessToken
        accessExpiresAt = parseInstant(auth.accessTokenExpiresAt)?.toEpochMilli()
            ?: (System.currentTimeMillis() + 10 * 60_000L)
    }

    fun clearSession() {
        accessToken = null
        accessExpiresAt = 0L
        cookies.clear()
    }

    /** Blocking: call from a background dispatcher. */
    fun refresh(): RefreshResult = synchronized(refreshLock) { refreshLocked() }

    private fun refreshLocked(): RefreshResult {
        val request = Request.Builder()
            .url("$baseUrl/api/auth/refresh")
            .post(ByteArray(0).toRequestBody(null))
            .build()

        return try {
            plain.newCall(request).execute().use { response ->
                when {
                    response.isSuccessful -> {
                        val body = response.body?.string().orEmpty()
                        val auth = AppJson.decodeFromString(AuthResponse.serializer(), body)
                        accept(auth)
                        listener?.onRefreshed(auth)
                        RefreshResult.Success(auth)
                    }

                    response.code == 401 || response.code == 403 -> {
                        clearSession()
                        RefreshResult.Rejected
                    }

                    else -> RefreshResult.Failed(UiText.Res(R.string.error_unknown))
                }
            }
        } catch (e: SocketTimeoutException) {
            RefreshResult.Failed(UiText.Res(R.string.error_timeout))
        } catch (e: IOException) {
            RefreshResult.Failed(UiText.Res(R.string.error_network))
        } catch (e: SerializationException) {
            RefreshResult.Failed(UiText.Res(R.string.error_unknown))
        }
    }

    private fun reauthenticate(response: Response): Request? {
        if (response.request.url.encodedPath.startsWith("/api/auth/")) return null
        if (response.priorResponse != null) return null

        val sent = response.request.header("Authorization")?.removePrefix("Bearer ")

        synchronized(refreshLock) {
            // Another call may have refreshed while this one waited for the lock.
            val current = accessToken
            if (current != null && current != sent) {
                return response.request.newBuilder().header("Authorization", "Bearer $current").build()
            }

            return when (val result = refreshLocked()) {
                is RefreshResult.Success -> response.request.newBuilder()
                    .header("Authorization", "Bearer ${result.auth.accessToken}")
                    .build()

                RefreshResult.Rejected -> {
                    listener?.onExpired()
                    null
                }

                is RefreshResult.Failed -> null
            }
        }
    }
}
