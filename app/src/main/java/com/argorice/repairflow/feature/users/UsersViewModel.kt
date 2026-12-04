package com.argorice.repairflow.feature.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.argorice.repairflow.AppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Outcome
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.core.apiCall
import com.argorice.repairflow.data.model.CreateUserRequest
import com.argorice.repairflow.data.model.UpdateUserRequest
import com.argorice.repairflow.data.model.UserDto
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.ui.components.labelRes
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UsersState(
    val role: UserRole? = null,
    val query: String = "",
    val users: List<UserDto>? = null,
    val refreshing: Boolean = false,
    val error: UiText? = null,
    val busy: Boolean = false,
)

@OptIn(FlowPreview::class)
class UsersViewModel(private val app: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(UsersState())
    val state: StateFlow<UsersState> = _state.asStateFlow()
    private val query = MutableStateFlow("")
    private var job: Job? = null

    val meId: String? get() = app.auth.user?.id

    init {
        load()
        viewModelScope.launch { query.debounce(300).drop(1).collect { load() } }
    }

    fun onQuery(value: String) {
        _state.update { it.copy(query = value) }
        query.value = value
    }

    fun setRole(role: UserRole?) {
        if (role == _state.value.role) return
        _state.update { it.copy(role = role) }
        load()
    }

    fun refresh() = load(pull = true)

    fun load(pull: Boolean = false) {
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(refreshing = pull, error = null) }
            val s = _state.value
            when (val r = apiCall { app.api.users(s.role, s.query.trim().ifEmpty { null }) }) {
                is Outcome.Ok -> _state.update { it.copy(users = r.value, refreshing = false) }
                is Outcome.Err -> {
                    _state.update { it.copy(refreshing = false, error = if (it.users == null) r.error else null) }
                    if (_state.value.users != null) app.messenger.error(r.error)
                }
            }
        }
    }

    fun changeRole(user: UserDto, role: UserRole) = mutate(
        call = { app.api.updateUser(user.id, UpdateUserRequest(role = role)) },
        success = UiText.Res(R.string.users_role_changed, user.fullName, UiText.Res(role.labelRes())),
        failure = UiText.Res(R.string.users_role_failed),
    )

    fun setActive(user: UserDto, active: Boolean) = mutate(
        call = { app.api.updateUser(user.id, UpdateUserRequest(isActive = active)) },
        success = UiText.Res(if (active) R.string.users_enabled else R.string.users_disabled),
        failure = UiText.Res(R.string.users_status_failed),
    )

    fun create(fullName: String, email: String, phone: String, password: String, role: UserRole, onDone: () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val request = CreateUserRequest(email.trim(), password, fullName.trim(), phone.trim().ifEmpty { null }, role)
            when (val r = apiCall { app.api.createUser(request) }) {
                is Outcome.Ok -> {
                    _state.update { s -> s.copy(busy = false, users = (listOf(r.value) + s.users.orEmpty()).distinctBy { it.id }) }
                    app.messenger.success(UiText.Res(R.string.users_created))
                    onDone()
                }
                is Outcome.Err -> {
                    _state.update { it.copy(busy = false) }
                    app.messenger.error(r.error)
                }
            }
        }
    }

    private fun mutate(call: suspend () -> UserDto, success: UiText, failure: UiText) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val r = apiCall { call() }) {
                is Outcome.Ok -> {
                    _state.update { s -> s.copy(busy = false, users = s.users?.map { if (it.id == r.value.id) r.value else it }) }
                    app.messenger.success(success)
                }
                is Outcome.Err -> {
                    _state.update { it.copy(busy = false) }
                    app.messenger.error(if (r.error is UiText.Plain) r.error else failure)
                }
            }
        }
    }
}
