package com.argorice.repairflow.feature.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.argorice.repairflow.AppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Outcome
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.core.apiCall
import com.argorice.repairflow.data.files.FileTooLargeException
import com.argorice.repairflow.data.files.PickedFile
import com.argorice.repairflow.data.model.AssignTechnicianRequest
import com.argorice.repairflow.data.model.AttachmentDto
import com.argorice.repairflow.data.model.ChangeStatusRequest
import com.argorice.repairflow.data.model.CommentDto
import com.argorice.repairflow.data.model.CreateCommentRequest
import com.argorice.repairflow.data.model.Estimate
import com.argorice.repairflow.data.model.OrderDetails
import com.argorice.repairflow.data.model.OrderEventKind
import com.argorice.repairflow.data.model.OrderItem
import com.argorice.repairflow.data.model.OrderItemType
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.data.model.RejectEstimateRequest
import com.argorice.repairflow.data.model.SaveOrderItemRequest
import com.argorice.repairflow.data.model.StatusHistoryEntry
import com.argorice.repairflow.data.model.UserDto
import com.argorice.repairflow.data.model.UserRole
import com.argorice.repairflow.ui.components.labelRes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

enum class DetailsTab { Overview, Estimate, Messages, Files, History }

data class DetailsState(
    val order: OrderDetails? = null,
    val loading: Boolean = true,
    val error: UiText? = null,
    val notFound: Boolean = false,
    val tab: DetailsTab = DetailsTab.Overview,
    val estimate: Estimate? = null,
    val comments: List<CommentDto>? = null,
    val files: List<AttachmentDto>? = null,
    val history: List<StatusHistoryEntry>? = null,
    val technicians: List<UserDto>? = null,
    val busy: Boolean = false,
    val sending: Boolean = false,
    val uploading: Boolean = false,
    val openingFileId: String? = null,
)

/**
 * One request with everything around it. All sections load together — they are small — so tabs
 * switch instantly. The hub pushes changes made by others and the screen refreshes in place.
 */
class OrderDetailsViewModel(
    private val orderId: String,
    private val app: AppContainer,
) : ViewModel() {

    private val api = app.api
    private val _state = MutableStateFlow(DetailsState())
    val state: StateFlow<DetailsState> = _state.asStateFlow()

    val live: StateFlow<Boolean> = app.realtime.connected
    val me: UserDto? get() = app.auth.user

    private var lastLocalChange = 0L

    init {
        loadAll()
        app.realtime.watch(orderId)
        viewModelScope.launch {
            app.realtime.events.collect { event ->
                if (event.orderId != orderId) return@collect
                onRemoteEvent(event.kind, event.status, event.number)
            }
        }
    }

    override fun onCleared() {
        app.realtime.unwatch(orderId)
    }

    fun selectTab(tab: DetailsTab) = _state.update { it.copy(tab = tab) }

    fun retry() {
        _state.update { it.copy(loading = true, error = null) }
        loadAll()
    }

    private fun loadAll() {
        viewModelScope.launch {
            when (val result = apiCall { api.order(orderId) }) {
                is Outcome.Ok -> _state.update { it.copy(order = result.value, loading = false, error = null) }
                is Outcome.Err -> {
                    _state.update {
                        it.copy(loading = false, error = result.error, notFound = result.code == 404 || result.code == 403)
                    }
                    return@launch
                }
            }
            val estimate = async { apiCall { api.estimate(orderId) } }
            val comments = async { apiCall { api.comments(orderId) } }
            val files = async { apiCall { api.attachments(orderId) } }
            val history = async { apiCall { api.history(orderId) } }
            applyEstimate(estimate.await())
            applyComments(comments.await())
            applyFiles(files.await())
            applyHistory(history.await())
        }
    }

    private fun onRemoteEvent(kind: OrderEventKind, status: OrderStatus, number: String) {
        val mine = System.currentTimeMillis() - lastLocalChange < 4_000L
        viewModelScope.launch {
            when (kind) {
                OrderEventKind.CommentAdded -> refreshComments()
                OrderEventKind.StatusChanged -> {
                    refreshOrder()
                    refreshHistory()
                    refreshEstimate()
                }
                OrderEventKind.TechnicianAssigned -> refreshOrder()
            }
        }
        if (!mine) {
            val text = when (kind) {
                OrderEventKind.StatusChanged -> UiText.Res(R.string.event_status, number, UiText.Res(status.labelRes()))
                OrderEventKind.TechnicianAssigned -> UiText.Res(R.string.event_assigned, number)
                OrderEventKind.CommentAdded -> UiText.Res(R.string.event_comment, number)
            }
            // A message in the open conversation speaks for itself.
            if (!(kind == OrderEventKind.CommentAdded && _state.value.tab == DetailsTab.Messages)) app.messenger.show(text)
        }
        app.orderUpdates.tryEmit(orderId)
    }

    // region Status

    fun changeStatus(target: OrderStatus, comment: String, onDone: () -> Unit) = action(onDone) {
        when (val r = apiCall { api.changeStatus(orderId, ChangeStatusRequest(target, comment.trim().ifEmpty { null })) }) {
            is Outcome.Ok -> {
                afterOrderChange(r.value)
                app.messenger.success(UiText.Res(R.string.details_status_changed, UiText.Res(target.labelRes())))
                true
            }
            is Outcome.Err -> fail(r.error)
        }
    }

    fun approve(onDone: () -> Unit = {}) = action(onDone) {
        // Plain notation: Double.toString() would turn a large total into "1.25E7".
        val seenTotal = _state.value.order?.estimateTotal?.let { BigDecimal.valueOf(it).toPlainString() }

        when (val r = apiCall { api.approveEstimate(orderId, seenTotal) }) {
            is Outcome.Ok -> {
                afterOrderChange(r.value)
                app.messenger.success(UiText.Res(R.string.details_approved))
                true
            }
            is Outcome.Err -> {
                // 409: the estimate was revised while the screen was open. Show the current one.
                if (r.code == 409) {
                    refreshOrder()
                    refreshEstimate()
                }
                fail(r.error)
            }
        }
    }

    fun reject(reason: String, onDone: () -> Unit) = action(onDone) {
        when (val r = apiCall { api.rejectEstimate(orderId, RejectEstimateRequest(reason.trim().ifEmpty { null })) }) {
            is Outcome.Ok -> {
                afterOrderChange(r.value)
                app.messenger.show(UiText.Res(R.string.details_declined))
                true
            }
            is Outcome.Err -> fail(r.error)
        }
    }

    // endregion

    // region People

    fun loadTechnicians() {
        if (_state.value.technicians != null) return
        viewModelScope.launch {
            when (val r = apiCall { api.users(role = UserRole.Technician) }) {
                is Outcome.Ok -> _state.update { it.copy(technicians = r.value.filter { u -> u.isActive }) }
                is Outcome.Err -> app.messenger.error(r.error)
            }
        }
    }

    fun assign(technicianId: String?, onDone: () -> Unit) = action(onDone) {
        when (val r = apiCall { api.assign(orderId, AssignTechnicianRequest(technicianId)) }) {
            is Outcome.Ok -> {
                afterOrderChange(r.value, history = false)
                app.messenger.success(UiText.Res(if (technicianId == null) R.string.details_unassigned_done else R.string.details_assigned))
                true
            }
            is Outcome.Err -> fail(UiText.Res(R.string.details_assign_failed))
        }
    }

    // endregion

    // region Estimate

    fun saveItem(item: OrderItem?, type: OrderItemType, name: String, quantity: Double, unitPrice: Double, onDone: () -> Unit) =
        action(onDone) {
            val body = SaveOrderItemRequest(type, name.trim(), quantity, unitPrice)
            val result = apiCall {
                if (item == null) api.addItem(orderId, body) else api.updateItem(orderId, item.id, body)
            }
            when (result) {
                is Outcome.Ok -> {
                    refreshEstimate()
                    refreshOrder()
                    true
                }
                is Outcome.Err -> fail(result.error)
            }
        }

    fun deleteItem(item: OrderItem, onDone: () -> Unit) = action(onDone) {
        when (val r = apiCall { api.deleteItem(orderId, item.id) }) {
            is Outcome.Ok -> {
                refreshEstimate()
                refreshOrder()
                app.messenger.show(UiText.Res(R.string.estimate_removed, item.name))
                true
            }
            is Outcome.Err -> fail(r.error)
        }
    }

    // endregion

    // region Conversation

    fun send(text: String, internal: Boolean, onSent: () -> Unit) {
        if (text.isBlank() || _state.value.sending) return
        lastLocalChange = System.currentTimeMillis()
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            when (val r = apiCall { api.addComment(orderId, CreateCommentRequest(text.trim(), internal)) }) {
                is Outcome.Ok -> {
                    _state.update { s -> s.copy(sending = false, comments = (s.comments.orEmpty() + r.value).distinctBy { it.id }) }
                    onSent()
                }
                is Outcome.Err -> {
                    _state.update { it.copy(sending = false) }
                    app.messenger.error(r.error)
                }
            }
        }
    }

    // endregion

    // region Files

    fun upload(files: List<PickedFile>) {
        if (files.isEmpty()) return
        lastLocalChange = System.currentTimeMillis()
        _state.update { it.copy(uploading = true) }
        viewModelScope.launch {
            for (file in files) {
                val part = try {
                    app.files.toPart(file)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: FileTooLargeException) {
                    app.messenger.error(UiText.Res(R.string.files_too_large, file.name))
                    continue
                } catch (e: Exception) {
                    app.messenger.error(UiText.Res(R.string.files_upload_failed, file.name))
                    continue
                }
                when (val r = apiCall { api.upload(orderId, part) }) {
                    is Outcome.Ok -> _state.update { s -> s.copy(files = (s.files.orEmpty() + r.value).distinctBy { it.id }) }
                    is Outcome.Err -> app.messenger.error(r.error)
                }
            }
            _state.update { it.copy(uploading = false) }
            refreshOrder()
        }
    }

    fun deleteFile(file: AttachmentDto, onDone: () -> Unit) = action(onDone) {
        when (val r = apiCall { api.deleteAttachment(file.id) }) {
            is Outcome.Ok -> {
                _state.update { s -> s.copy(files = s.files.orEmpty().filterNot { it.id == file.id }) }
                app.messenger.show(UiText.Res(R.string.files_removed))
                refreshOrder()
                true
            }
            is Outcome.Err -> fail(r.error)
        }
    }

    fun open(file: AttachmentDto) {
        if (_state.value.openingFileId != null) return
        _state.update { it.copy(openingFileId = file.id) }
        viewModelScope.launch {
            val ok = app.files.open(file)
            _state.update { it.copy(openingFileId = null) }
            if (!ok) app.messenger.error(UiText.Res(R.string.files_open_failed))
        }
    }

    fun canDelete(file: AttachmentDto): Boolean {
        val user = me ?: return false
        return user.role == UserRole.Manager || file.uploadedBy.id == user.id
    }

    // endregion

    // region Plumbing

    /** Runs a mutation with a busy flag; [onDone] fires only on success (closes the sheet). */
    private fun action(onDone: () -> Unit, block: suspend () -> Boolean) {
        if (_state.value.busy) return
        lastLocalChange = System.currentTimeMillis()
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val ok = block()
            _state.update { it.copy(busy = false) }
            if (ok) onDone()
        }
    }

    private fun fail(error: UiText): Boolean {
        app.messenger.error(error)
        return false
    }

    private suspend fun afterOrderChange(order: OrderDetails, history: Boolean = true) {
        lastLocalChange = System.currentTimeMillis()
        _state.update { it.copy(order = order) }
        app.orderUpdates.tryEmit(orderId)
        if (history) refreshHistory()
        refreshEstimate()
    }

    private suspend fun refreshOrder() {
        val r = apiCall { api.order(orderId) }
        if (r is Outcome.Ok) _state.update { it.copy(order = r.value) }
    }

    private suspend fun refreshEstimate() = applyEstimate(apiCall { api.estimate(orderId) })

    private suspend fun refreshComments() = applyComments(apiCall { api.comments(orderId) })

    private suspend fun refreshHistory() = applyHistory(apiCall { api.history(orderId) })

    private fun applyEstimate(r: Outcome<Estimate>) {
        if (r is Outcome.Ok) _state.update { it.copy(estimate = r.value) }
    }

    private fun applyComments(r: Outcome<List<CommentDto>>) {
        if (r is Outcome.Ok) _state.update { it.copy(comments = r.value) }
    }

    private fun applyFiles(r: Outcome<List<AttachmentDto>>) {
        if (r is Outcome.Ok) _state.update { it.copy(files = r.value) }
    }

    private fun applyHistory(r: Outcome<List<StatusHistoryEntry>>) {
        if (r is Outcome.Ok) _state.update { it.copy(history = r.value) }
    }

    // endregion
}
