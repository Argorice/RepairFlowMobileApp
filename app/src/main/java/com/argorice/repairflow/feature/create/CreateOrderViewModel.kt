package com.argorice.repairflow.feature.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.argorice.repairflow.AppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Outcome
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.core.apiCall
import com.argorice.repairflow.data.files.PickedFile
import com.argorice.repairflow.data.model.CreateOrderRequest
import com.argorice.repairflow.data.model.OrderPriority
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val OTHER_DEVICE = "other"
const val MIN_PROBLEM_LENGTH = 10

data class CreateState(
    val deviceType: String? = null,
    val otherType: String = "",
    val brand: String = "",
    val model: String = "",
    val serial: String = "",
    val problem: String = "",
    val urgent: Boolean = false,
    val photos: List<PickedFile> = emptyList(),
    val tried: Boolean = false,
    val submitting: Boolean = false,
    val uploadingPhotos: Boolean = false,
) {
    val deviceError: Int? get() = if (tried && deviceType == null) R.string.create_err_device_type else null
    val otherError: Int? get() = if (tried && deviceType == OTHER_DEVICE && otherType.isBlank()) R.string.create_err_device_other else null
    val brandError: Int? get() = if (tried && brand.isBlank()) R.string.create_err_brand else null
    val modelError: Int? get() = if (tried && model.isBlank()) R.string.create_err_model else null
    val problemEmpty: Boolean get() = tried && problem.isBlank()
    val problemShort: Boolean get() = tried && problem.isNotBlank() && problem.trim().length < MIN_PROBLEM_LENGTH

    val valid: Boolean
        get() = deviceType != null &&
            (deviceType != OTHER_DEVICE || otherType.isNotBlank()) &&
            brand.isNotBlank() && model.isNotBlank() &&
            problem.trim().length >= MIN_PROBLEM_LENGTH
}

class CreateOrderViewModel(private val app: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(CreateState())
    val state: StateFlow<CreateState> = _state.asStateFlow()

    fun update(transform: (CreateState) -> CreateState) = _state.update(transform)

    fun addPhotos(files: List<PickedFile>) = _state.update { s -> s.copy(photos = (s.photos + files).distinctBy { it.uri }.take(10)) }

    fun removePhoto(file: PickedFile) = _state.update { s -> s.copy(photos = s.photos - file) }

    fun submit(onCreated: (String) -> Unit) {
        val s = _state.value
        if (s.submitting) return
        if (!s.valid) {
            _state.update { it.copy(tried = true) }
            app.messenger.error(UiText.Res(R.string.create_check_fields))
            return
        }
        _state.update { it.copy(tried = true, submitting = true) }

        viewModelScope.launch {
            val request = CreateOrderRequest(
                deviceType = if (s.deviceType == OTHER_DEVICE) s.otherType.trim() else s.deviceType.orEmpty(),
                brand = s.brand.trim(),
                model = s.model.trim(),
                serialNumber = s.serial.trim().ifEmpty { null },
                problemDescription = s.problem.trim(),
                priority = if (s.urgent) OrderPriority.High else null,
            )

            when (val created = apiCall { app.api.createOrder(request) }) {
                is Outcome.Err -> {
                    _state.update { it.copy(submitting = false) }
                    app.messenger.error(created.error)
                }

                is Outcome.Ok -> {
                    val order = created.value
                    val failed = mutableListOf<String>()
                    if (s.photos.isNotEmpty()) {
                        _state.update { it.copy(uploadingPhotos = true) }
                        for (photo in s.photos) {
                            val ok = try {
                                val part = app.files.toPart(photo)
                                apiCall { app.api.upload(order.id, part) } is Outcome.Ok
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                false
                            }
                            if (!ok) failed += photo.name
                        }
                    }
                    if (failed.isNotEmpty()) {
                        app.messenger.error(UiText.Res(R.string.create_upload_partial, failed.joinToString()))
                    } else {
                        app.messenger.success(UiText.Res(R.string.create_created, order.number))
                    }
                    app.orderUpdates.tryEmit(order.id)
                    _state.update { it.copy(submitting = false, uploadingPhotos = false) }
                    onCreated(order.id)
                }
            }
        }
    }
}
