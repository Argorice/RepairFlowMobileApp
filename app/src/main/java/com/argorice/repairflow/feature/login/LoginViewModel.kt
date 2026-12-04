package com.argorice.repairflow.feature.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Outcome
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.data.auth.AuthRepository
import com.argorice.repairflow.data.model.UserRole
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginState(
    val busyRole: UserRole? = null,
    val busyForm: Boolean = false,
    val register: Boolean = false,
    val email: String = "",
    val password: String = "",
    val fullName: String = "",
    val error: UiText? = null,
    val slow: Boolean = false,
) {
    val busy: Boolean get() = busyRole != null || busyForm
}

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    fun onEmail(value: String) = _state.update { it.copy(email = value, error = null) }

    fun onPassword(value: String) = _state.update { it.copy(password = value, error = null) }

    fun onFullName(value: String) = _state.update { it.copy(fullName = value, error = null) }

    fun toggleMode() = _state.update { it.copy(register = !it.register, error = null) }

    fun demo(role: UserRole) {
        if (_state.value.busy) return
        _state.update { it.copy(busyRole = role, error = null) }
        perform { auth.demo(role) }
    }

    fun submit() {
        val s = _state.value
        if (s.busy) return
        if (s.email.isBlank() || s.password.isBlank() || (s.register && s.fullName.isBlank())) {
            _state.update { it.copy(error = UiText.Res(R.string.error_bad_request)) }
            return
        }
        _state.update { it.copy(busyForm = true, error = null) }
        perform {
            if (s.register) auth.register(s.email, s.password, s.fullName) else auth.login(s.email, s.password)
        }
    }

    /** The demo server may be asleep: after a few seconds, say so instead of spinning silently. */
    private fun perform(block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            val hint = launch {
                delay(4000)
                _state.update { it.copy(slow = true) }
            }
            val result = block()
            hint.cancel()
            _state.update {
                it.copy(
                    busyRole = null,
                    busyForm = false,
                    slow = false,
                    error = (result as? Outcome.Err)?.error,
                )
            }
        }
    }
}
