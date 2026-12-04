package com.argorice.repairflow.data.auth

import com.argorice.repairflow.R
import com.argorice.repairflow.core.Messenger
import com.argorice.repairflow.core.Outcome
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.core.apiCall
import com.argorice.repairflow.core.map
import com.argorice.repairflow.data.model.AuthResponse
import com.argorice.repairflow.data.model.DemoLoginRequest
import com.argorice.repairflow.data.model.LoginRequest
import com.argorice.repairflow.data.model.RegisterRequest
import com.argorice.repairflow.data.model.UserDto
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.data.network.ApiClient
import com.argorice.repairflow.data.network.RefreshResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

sealed interface Session {
    /** Asking the server for a fresh token. [error] is set when it could not be reached. */
    data class Restoring(val error: UiText? = null) : Session

    data object SignedOut : Session

    data class SignedIn(val user: UserDto) : Session
}

class AuthRepository(private val client: ApiClient, private val messenger: Messenger) {

    private val _session = MutableStateFlow<Session>(Session.Restoring())
    val session: StateFlow<Session> = _session.asStateFlow()

    val user: UserDto? get() = (_session.value as? Session.SignedIn)?.user

    @Volatile
    private var restoring = false

    init {
        client.listener = object : ApiClient.SessionListener {
            override fun onRefreshed(auth: AuthResponse) {
                if (_session.value !is Session.SignedOut) _session.value = Session.SignedIn(auth.user)
            }

            override fun onExpired() {
                if (_session.value is Session.SignedIn) messenger.error(UiText.Res(R.string.session_expired))
                _session.value = Session.SignedOut
            }
        }
    }

    /** Called on start and on "Try again": turns a stored refresh token into a session. */
    suspend fun restore() {
        if (_session.value !is Session.Restoring || restoring) return
        restoring = true
        try {
            if (!client.hasRefreshToken()) {
                _session.value = Session.SignedOut
                return
            }
            _session.value = Session.Restoring()
            _session.value = when (val result = withContext(Dispatchers.IO) { client.refresh() }) {
                is RefreshResult.Success -> Session.SignedIn(result.auth.user)
                RefreshResult.Rejected -> Session.SignedOut
                is RefreshResult.Failed -> Session.Restoring(result.error)
            }
        } finally {
            restoring = false
        }
    }

    suspend fun login(email: String, password: String): Outcome<Unit> =
        apiCall { client.api.login(LoginRequest(email.trim(), password)) }.map(::accept)

    suspend fun register(email: String, password: String, fullName: String): Outcome<Unit> =
        apiCall { client.api.register(RegisterRequest(email.trim(), password, fullName.trim(), null)) }.map(::accept)

    suspend fun demo(role: UserRole): Outcome<Unit> =
        apiCall { client.api.demo(DemoLoginRequest(role)) }.map(::accept)

    suspend fun logout() {
        apiCall { client.api.logout() }
        client.clearSession()
        _session.value = Session.SignedOut
    }

    fun updateUser(user: UserDto) {
        if (_session.value is Session.SignedIn) _session.value = Session.SignedIn(user)
    }

    /** A token that is valid for at least another half a minute — what the realtime socket needs. */
    suspend fun validAccessToken(): String? {
        val token = client.accessToken
        if (token != null && client.accessExpiresAt - System.currentTimeMillis() > 30_000L) return token
        if (_session.value !is Session.SignedIn) return null

        return when (val result = withContext(Dispatchers.IO) { client.refresh() }) {
            is RefreshResult.Success -> result.auth.accessToken
            RefreshResult.Rejected -> {
                _session.value = Session.SignedOut
                null
            }
            is RefreshResult.Failed -> null
        }
    }

    private fun accept(auth: AuthResponse) {
        client.accept(auth)
        _session.value = Session.SignedIn(auth.user)
    }
}
