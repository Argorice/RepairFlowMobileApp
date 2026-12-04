package com.argorice.repairflow.feature.dashboard

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.argorice.repairflow.R
import com.argorice.repairflow.core.Outcome
import com.argorice.repairflow.core.UiText
import com.argorice.repairflow.core.apiCall
import com.argorice.repairflow.data.model.DashboardSummary
import com.argorice.repairflow.data.network.RepairFlowApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit

enum class Period(val days: Long, @StringRes val label: Int) {
    Week(7, R.string.period_week),
    Month(30, R.string.period_month),
    Quarter(90, R.string.period_quarter),
}

data class DashboardState(
    val period: Period = Period.Month,
    val summary: DashboardSummary? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: UiText? = null,
)

class DashboardViewModel(private val api: RepairFlowApi) : ViewModel() {
    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        load()
    }

    fun setPeriod(period: Period) {
        if (period == _state.value.period) return
        _state.update { it.copy(period = period) }
        load()
    }

    fun refresh() = load(pull = true)

    fun load(pull: Boolean = false) {
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(loading = it.summary == null, refreshing = pull, error = null) }
            val to = Instant.now()
            val from = to.minus(_state.value.period.days, ChronoUnit.DAYS)
            when (val r = apiCall { api.dashboard(from.toString(), to.toString()) }) {
                is Outcome.Ok -> _state.update { it.copy(summary = r.value, loading = false, refreshing = false) }
                is Outcome.Err -> _state.update { it.copy(loading = false, refreshing = false, error = r.error) }
            }
        }
    }
}
