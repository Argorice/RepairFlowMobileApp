package com.argorice.repairflow.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.argorice.repairflow.AppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Outcome
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.core.apiCall
import com.argorice.repairflow.data.model.ChangePasswordRequest
import com.argorice.repairflow.data.model.UpdateProfileRequest
import com.argorice.repairflow.data.prefs.AppLanguage
import com.argorice.repairflow.data.prefs.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileState(
    val fullName: String = "",
    val phone: String = "",
    val currentPassword: String = "",
    val newPassword: String = "",
    val savingProfile: Boolean = false,
    val savingPassword: Boolean = false,
    val signingOut: Boolean = false,
)

class ProfileViewModel(private val app: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(
        ProfileState(fullName = app.auth.user?.fullName.orEmpty(), phone = app.auth.user?.phone.orEmpty()),
    )
    val state: StateFlow<ProfileState> = _state.asStateFlow()

    val theme: StateFlow<ThemeMode> = app.preferences.theme
    val language: AppLanguage get() = app.preferences.language()

    fun update(transform: (ProfileState) -> ProfileState) = _state.update(transform)

    val profileChanged: Boolean
        get() {
            val user = app.auth.user ?: return false
            val s = _state.value
            return s.fullName.trim() != user.fullName || s.phone.trim() != user.phone.orEmpty()
        }

    fun saveProfile() {
        val s = _state.value
        if (s.savingProfile || s.fullName.isBlank()) return
        _state.update { it.copy(savingProfile = true) }
        viewModelScope.launch {
            when (val r = apiCall { app.api.updateProfile(UpdateProfileRequest(s.fullName.trim(), s.phone.trim().ifEmpty { null })) }) {
                is Outcome.Ok -> {
                    app.auth.updateUser(r.value)
                    app.messenger.success(UiText.Res(R.string.profile_saved))
                }
                is Outcome.Err -> app.messenger.error(r.error)
            }
            _state.update { it.copy(savingProfile = false) }
        }
    }

    fun changePassword() {
        val s = _state.value
        if (s.savingPassword || s.currentPassword.isEmpty() || s.newPassword.length < 8) return
        _state.update { it.copy(savingPassword = true) }
        viewModelScope.launch {
            when (val r = apiCall { app.api.changePassword(ChangePasswordRequest(s.currentPassword, s.newPassword)) }) {
                is Outcome.Ok -> {
                    if (r.value.isSuccessful) {
                        _state.update { it.copy(currentPassword = "", newPassword = "") }
                        app.messenger.success(UiText.Res(R.string.profile_password_changed))
                    } else {
                        app.messenger.error(UiText.Res(R.string.profile_password_failed))
                    }
                }
                is Outcome.Err -> app.messenger.error(r.error)
            }
            _state.update { it.copy(savingPassword = false) }
        }
    }

    fun setTheme(mode: ThemeMode) = app.preferences.setTheme(mode)

    fun setLanguage(language: AppLanguage) = app.preferences.setLanguage(language)

    fun signOut() {
        if (_state.value.signingOut) return
        _state.update { it.copy(signingOut = true) }
        viewModelScope.launch { app.auth.logout() }
    }
}
