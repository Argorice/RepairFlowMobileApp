package com.argorice.repairflow.feature.orders

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Messenger
import com.argorice.repairflow.core.Outcome
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.core.apiCall
import com.argorice.repairflow.data.model.OrderListItem
import com.argorice.repairflow.data.model.OrderStatus
import com.argorice.repairflow.data.network.RepairFlowApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OrderSort(val value: String, @StringRes val label: Int) {
    Newest("-createdAt", R.string.sort_newest),
    Updated("-updatedAt", R.string.sort_updated),
    Urgent("-priority", R.string.sort_urgent),
    Oldest("createdAt", R.string.sort_oldest),
    Number("number", R.string.sort_number),
}

data class OrdersState(
    val query: String = "",
    val status: OrderStatus? = null,
    val sort: OrderSort = OrderSort.Newest,
    val items: List<OrderListItem> = emptyList(),
    val total: Int = 0,
    val page: Int = 0,
    val hasNext: Boolean = false,
    val loaded: Boolean = false,
    val reloading: Boolean = false,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val error: UiText? = null,
) {
    val filtered: Boolean get() = query.isNotBlank() || status != null
}

@OptIn(FlowPreview::class)
class OrdersViewModel(
    private val api: RepairFlowApi,
    private val filter: MutableStateFlow<OrderStatus?>,
    updates: MutableSharedFlow<String>,
    private val messenger: Messenger,
) : ViewModel() {

    private val _state = MutableStateFlow(OrdersState())
    val state: StateFlow<OrdersState> = _state.asStateFlow()

    private val query = MutableStateFlow("")
    private var loadJob: Job? = null
    private var lastLoadedAt = 0L

    init {
        filter.value?.let { pending ->
            _state.update { it.copy(status = pending) }
            filter.value = null
        }

        viewModelScope.launch {
            filter.collect { pending ->
                if (pending != null) {
                    filter.value = null
                    setStatus(pending)
                }
            }
        }

        viewModelScope.launch {
            query.debounce { if (it.isEmpty()) 0L else 350L }
                .distinctUntilChanged()
                .drop(1)
                .collectLatest { reload() }
        }

        viewModelScope.launch {
            updates.debounce(400).collect { load(reset = true, silent = true) }
        }

        reload()
    }

    fun onQuery(value: String) {
        _state.update { it.copy(query = value) }
        query.value = value
    }

    fun setStatus(status: OrderStatus?) {
        if (status == _state.value.status) return
        _state.update { it.copy(status = status) }
        reload()
    }

    fun setSort(sort: OrderSort) {
        if (sort == _state.value.sort) return
        _state.update { it.copy(sort = sort) }
        reload()
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load(reset = true, pull = true) }
    }

    fun retry() = reload()

    /** Coming back to the list after a while: pick up changes quietly. */
    fun refreshIfStale() {
        if (_state.value.loaded && System.currentTimeMillis() - lastLoadedAt > 5_000L) {
            viewModelScope.launch { load(reset = true, silent = true) }
        }
    }

    fun loadMore() {
        val s = _state.value
        if (!s.loaded || !s.hasNext || s.loadingMore || s.reloading || loadJob?.isActive == true) return
        loadJob = viewModelScope.launch { load(reset = false) }
    }

    private fun reload() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load(reset = true) }
    }

    private suspend fun load(reset: Boolean, pull: Boolean = false, silent: Boolean = false) {
        val s = _state.value
        val page = if (reset) 1 else s.page + 1

        _state.update {
            when {
                !reset -> it.copy(loadingMore = true)
                pull -> it.copy(refreshing = true, error = null)
                silent -> it
                else -> it.copy(reloading = it.loaded, error = null)
            }
        }

        val result = apiCall {
            api.orders(
                status = s.status,
                search = s.query.trim().ifEmpty { null },
                page = page,
                pageSize = PAGE_SIZE,
                sort = s.sort.value,
            )
        }

        when (result) {
            is Outcome.Ok -> {
                lastLoadedAt = System.currentTimeMillis()
                val data = result.value
                _state.update {
                    it.copy(
                        items = if (reset) data.items else (it.items + data.items).distinctBy { item -> item.id },
                        total = data.totalCount,
                        page = page,
                        hasNext = data.hasNext || page < data.totalPages,
                        loaded = true,
                        reloading = false,
                        refreshing = false,
                        loadingMore = false,
                        error = null,
                    )
                }
            }

            is Outcome.Err -> {
                val showInline = reset && !_state.value.loaded
                _state.update {
                    it.copy(
                        reloading = false,
                        refreshing = false,
                        loadingMore = false,
                        error = if (showInline) result.error else it.error,
                    )
                }
                if (!showInline && !silent) messenger.error(result.error)
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}
