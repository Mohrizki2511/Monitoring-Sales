package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.MonthlyTargetEntity
import com.example.data.local.SalesDatabase
import com.example.data.remote.AppsScriptBridgeClient
import com.example.data.repository.MutationOutcome
import com.example.data.repository.SalesRepository
import com.example.model.ChartMetric
import com.example.model.ChartMode
import com.example.model.DailySalesRow
import com.example.model.DailyStatus
import com.example.model.DayOfWeekAccumulation
import com.example.model.MonthDashboard
import com.example.model.MonthItem
import com.example.model.SortDirection
import com.example.model.StatusFilter
import com.example.model.SyncMode
import com.example.util.IndonesianFormatter
import com.example.util.SalesCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DailyInputModalState(
    val tgl: String,
    val spdDigits: String,
    val stdDigits: String,
    val isExisting: Boolean,
)

data class TargetModalState(
    val bulan: String,
    val spdDigits: String,
    val stdDigits: String,
    val apcDigits: String,
    val isManualApc: Boolean,
    val isEdit: Boolean,
)

data class SalesUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val syncMode: SyncMode = SyncMode.CHECKING,
    val scriptUrl: String = AppPreferences.DEFAULT_GAS_URL,
    val lastSyncMillis: Long = 0L,
    val months: List<MonthItem> = emptyList(),
    val currentBulan: String = IndonesianFormatter.getCurrentMonthString(),
    val dashboard: MonthDashboard? = null,
    val allTargets: List<MonthlyTargetEntity> = emptyList(),
    val chartMetric: ChartMetric = ChartMetric.SPD,
    val chartMode: ChartMode = ChartMode.HARIAN,
    val showTargetLine: Boolean = true,
    val searchKeyword: String = "",
    val statusFilter: StatusFilter = StatusFilter.SEMUA,
    val sortDirection: SortDirection = SortDirection.ASC,
    val filteredDailyRows: List<DailySalesRow> = emptyList(),
    val dayOfWeekStats: List<DayOfWeekAccumulation> = emptyList(),
    val inputModal: DailyInputModalState? = null,
    val targetModal: TargetModalState? = null,
    val deleteDailyConfirmTgl: String? = null,
    val deleteTargetConfirmBulan: String? = null,
    val bannerDismissed: Boolean = false,
    val snackbarMessage: String? = null,
)

class SalesViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SalesDatabase.getInstance(application)
    private val prefs = AppPreferences(application)
    private val bridge = AppsScriptBridgeClient()
    private val repository = SalesRepository(database.salesDao(), prefs, bridge)

    private val _uiState = MutableStateFlow(SalesUiState())
    val uiState: StateFlow<SalesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.gasUrlFlow.collect { url ->
                _uiState.update { it.copy(scriptUrl = url) }
            }
        }
        viewModelScope.launch {
            prefs.lastSyncFlow.collect { millis ->
                _uiState.update { it.copy(lastSyncMillis = millis) }
            }
        }
        loadInitial()
    }

    fun loadInitial(requestedBulan: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, syncMode = SyncMode.CHECKING) }
            val outcome = repository.loadInitial(requestedBulan)
            val targets = repository.getAllTargetsLocal()
            val resolvedBulan = outcome.dashboard?.bulan
                ?: outcome.months.firstOrNull()?.bulan
                ?: IndonesianFormatter.getCurrentMonthString()

            _uiState.update { state ->
                val next = state.copy(
                    isLoading = false,
                    syncMode = outcome.syncMode,
                    months = outcome.months,
                    currentBulan = resolvedBulan,
                    dashboard = outcome.dashboard,
                    allTargets = targets,
                    snackbarMessage = outcome.message ?: state.snackbarMessage,
                )
                recomputeDerived(next)
            }
        }
    }

    fun selectMonth(bulan: String) {
        if (bulan.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, currentBulan = bulan) }
            val outcome = repository.loadMonth(bulan)
            val targets = repository.getAllTargetsLocal()
            _uiState.update { state ->
                val next = state.copy(
                    isLoading = false,
                    syncMode = outcome.syncMode,
                    months = if (outcome.months.isNotEmpty()) outcome.months else state.months,
                    currentBulan = bulan,
                    dashboard = outcome.dashboard,
                    allTargets = targets,
                    snackbarMessage = outcome.message ?: state.snackbarMessage,
                )
                recomputeDerived(next)
            }
        }
    }

    fun stepMonth(deltaOlder: Boolean) {
        val list = _uiState.value.months
        val idx = list.indexOfFirst { it.bulan == _uiState.value.currentBulan }
        if (idx == -1) return
        val targetIdx = if (deltaOlder) idx + 1 else idx - 1
        if (targetIdx in list.indices) {
            selectMonth(list[targetIdx].bulan)
        }
    }

    fun setChartMetric(metric: ChartMetric) {
        _uiState.update { state ->
            val newMode = if (metric == ChartMetric.APC) ChartMode.HARIAN else state.chartMode
            state.copy(chartMetric = metric, chartMode = newMode)
        }
    }

    fun setChartMode(mode: ChartMode) {
        if (_uiState.value.chartMetric == ChartMetric.APC && mode == ChartMode.KUMULATIF) return
        _uiState.update { it.copy(chartMode = mode) }
    }

    fun setShowTargetLine(show: Boolean) {
        _uiState.update { it.copy(showTargetLine = show) }
    }

    fun updateSearchKeyword(keyword: String) {
        _uiState.update { recomputeDerived(it.copy(searchKeyword = keyword)) }
    }

    fun updateStatusFilter(filter: StatusFilter) {
        _uiState.update { recomputeDerived(it.copy(statusFilter = filter)) }
    }

    fun toggleSortDirection() {
        _uiState.update {
            val nextDir = if (it.sortDirection == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
            recomputeDerived(it.copy(sortDirection = nextDir))
        }
    }

    fun openInputModalForDate(tgl: String?) {
        val db = _uiState.value.dashboard
        if (db == null || !db.hasTarget) {
            _uiState.update {
                it.copy(snackbarMessage = "Target bulan ini belum diatur. Silakan atur target bulanan terlebih dahulu.")
            }
            openTargetModal(_uiState.value.currentBulan)
            return
        }
        val targetDate = tgl?.takeIf { it.isNotBlank() } ?: db.today
        val row = db.daily.find { it.tgl == targetDate }
        _uiState.update {
            it.copy(
                inputModal = DailyInputModalState(
                    tgl = targetDate,
                    spdDigits = if (row?.filled == true && row.spd != null) row.spd.toString() else "",
                    stdDigits = if (row?.filled == true && row.std != null) row.std.toString() else "",
                    isExisting = row?.filled == true,
                )
            )
        }
    }

    fun updateInputModalDate(newTgl: String) {
        val db = _uiState.value.dashboard
        val row = db?.daily?.find { it.tgl == newTgl }
        _uiState.update { state ->
            val current = state.inputModal ?: return@update state
            state.copy(
                inputModal = current.copy(
                    tgl = newTgl,
                    spdDigits = if (row?.filled == true && row.spd != null) row.spd.toString() else "",
                    stdDigits = if (row?.filled == true && row.std != null) row.std.toString() else "",
                    isExisting = row?.filled == true,
                )
            )
        }
    }

    fun updateInputModalSpd(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(13)
        _uiState.update { state ->
            state.copy(inputModal = state.inputModal?.copy(spdDigits = digits))
        }
    }

    fun updateInputModalStd(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(9)
        _uiState.update { state ->
            state.copy(inputModal = state.inputModal?.copy(stdDigits = digits))
        }
    }

    fun closeInputModal() {
        _uiState.update { it.copy(inputModal = null) }
    }

    fun saveDailyInput() {
        val modal = _uiState.value.inputModal ?: return
        val spd = modal.spdDigits.toLongOrNull() ?: 0L
        val std = modal.stdDigits.toLongOrNull() ?: 0L
        if (spd <= 0L || std <= 0L) {
            _uiState.update { it.copy(snackbarMessage = "Aktual SPD dan STD harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            when (val res = repository.saveDaily(modal.tgl, spd, std)) {
                is MutationOutcome.Success -> {
                    val targetBulan = modal.tgl.substring(0, 7)
                    val currentDash = _uiState.value.dashboard
                    val mutRow = res.dailyMutation?.row
                    val mutSummary = res.dailyMutation?.summary

                    if (currentDash != null && currentDash.hasTarget && currentDash.bulan == targetBulan && mutRow != null && mutSummary != null) {
                        val updatedDaily = currentDash.daily.map { if (it.tgl == modal.tgl) mutRow else it }
                        val updatedDash = currentDash.copy(daily = updatedDaily, summary = mutSummary)
                        _uiState.update { state ->
                            val next = state.copy(
                                isSaving = false,
                                inputModal = null,
                                syncMode = res.syncMode,
                                dashboard = updatedDash,
                                snackbarMessage = res.message,
                            )
                            recomputeDerived(next)
                        }
                    } else {
                        val outcome = repository.loadMonth(targetBulan)
                        val targets = repository.getAllTargetsLocal()
                        _uiState.update { state ->
                            val next = state.copy(
                                isSaving = false,
                                inputModal = null,
                                syncMode = outcome.syncMode,
                                months = if (outcome.months.isNotEmpty()) outcome.months else state.months,
                                currentBulan = targetBulan,
                                dashboard = outcome.dashboard,
                                allTargets = targets,
                                snackbarMessage = res.message,
                            )
                            recomputeDerived(next)
                        }
                    }
                }
                is MutationOutcome.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            isSaving = false,
                            syncMode = res.syncMode,
                            snackbarMessage = res.message,
                        )
                    }
                }
            }
        }
    }

    fun requestDeleteDaily(tgl: String) {
        _uiState.update { it.copy(deleteDailyConfirmTgl = tgl) }
    }

    fun dismissDeleteDaily() {
        _uiState.update { it.copy(deleteDailyConfirmTgl = null) }
    }

    fun confirmDeleteDaily() {
        val tgl = _uiState.value.deleteDailyConfirmTgl ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, deleteDailyConfirmTgl = null) }
            when (val res = repository.deleteDaily(tgl)) {
                is MutationOutcome.Success -> {
                    val bulan = tgl.substring(0, 7)
                    val currentDash = _uiState.value.dashboard
                    val mutSummary = res.dailyMutation?.summary

                    if (currentDash != null && currentDash.hasTarget && currentDash.bulan == bulan && mutSummary != null) {
                        val updatedDaily = currentDash.daily.map { row ->
                            if (row.tgl == tgl) {
                                SalesCalculator.buildDailyRow(
                                    tgl = row.tgl,
                                    hari = row.hari,
                                    tanggal = row.tanggal,
                                    targetSpd = row.targetSpd,
                                    targetStd = row.targetStd,
                                    targetApc = row.targetApc,
                                    spd = null,
                                    std = null,
                                )
                            } else {
                                row
                            }
                        }
                        val updatedDash = currentDash.copy(daily = updatedDaily, summary = mutSummary)
                        _uiState.update { state ->
                            val next = state.copy(
                                isSaving = false,
                                inputModal = null,
                                syncMode = res.syncMode,
                                dashboard = updatedDash,
                                snackbarMessage = res.message,
                            )
                            recomputeDerived(next)
                        }
                    } else {
                        val outcome = repository.loadMonth(bulan)
                        _uiState.update { state ->
                            val next = state.copy(
                                isSaving = false,
                                inputModal = null,
                                syncMode = outcome.syncMode,
                                dashboard = outcome.dashboard,
                                snackbarMessage = res.message,
                            )
                            recomputeDerived(next)
                        }
                    }
                }
                is MutationOutcome.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            isSaving = false,
                            syncMode = res.syncMode,
                            snackbarMessage = res.message,
                        )
                    }
                }
            }
        }
    }

    fun openTargetModal(bulanPrefill: String? = null) {
        val targetBulan = bulanPrefill?.takeIf { it.matches(Regex("\\d{4}-\\d{2}")) }
            ?: _uiState.value.currentBulan
        val existing = _uiState.value.allTargets.find { it.bulan == targetBulan }
        _uiState.update {
            it.copy(
                targetModal = TargetModalState(
                    bulan = targetBulan,
                    spdDigits = existing?.targetSpd?.toString() ?: "",
                    stdDigits = existing?.targetStd?.toString() ?: "",
                    apcDigits = existing?.targetApc?.toLong()?.takeIf { v -> v > 0L }?.toString() ?: "",
                    isManualApc = existing != null && existing.targetApc > 0.0,
                    isEdit = existing != null,
                )
            )
        }
    }

    fun updateTargetModalBulan(bulan: String) {
        val existing = _uiState.value.allTargets.find { it.bulan == bulan }
        _uiState.update { state ->
            val current = state.targetModal ?: return@update state
            if (existing != null) {
                state.copy(
                    targetModal = current.copy(
                        bulan = bulan,
                        spdDigits = existing.targetSpd.toString(),
                        stdDigits = existing.targetStd.toString(),
                        apcDigits = existing.targetApc.toLong().toString(),
                        isManualApc = true,
                        isEdit = true,
                    )
                )
            } else {
                val spd = current.spdDigits.toLongOrNull() ?: 0L
                val std = current.stdDigits.toLongOrNull() ?: 0L
                val autoApc = if (!current.isManualApc && spd > 0 && std > 0) {
                    SalesCalculator.computeAutoTargetApc(spd, std, IndonesianFormatter.getDaysInMonth(bulan))
                        .toLong().toString()
                } else {
                    current.apcDigits
                }
                state.copy(
                    targetModal = current.copy(
                        bulan = bulan,
                        apcDigits = autoApc,
                        isEdit = false,
                    )
                )
            }
        }
    }

    fun updateTargetModalSpd(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(13)
        _uiState.update { state ->
            val current = state.targetModal ?: return@update state
            val spd = digits.toLongOrNull() ?: 0L
            val std = current.stdDigits.toLongOrNull() ?: 0L
            val autoApc = if (!current.isManualApc) {
                if (spd > 0 && std > 0) {
                    SalesCalculator.computeAutoTargetApc(spd, std, IndonesianFormatter.getDaysInMonth(current.bulan))
                        .toLong().toString()
                } else ""
            } else current.apcDigits
            state.copy(targetModal = current.copy(spdDigits = digits, apcDigits = autoApc))
        }
    }

    fun updateTargetModalStd(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(9)
        _uiState.update { state ->
            val current = state.targetModal ?: return@update state
            val spd = current.spdDigits.toLongOrNull() ?: 0L
            val std = digits.toLongOrNull() ?: 0L
            val autoApc = if (!current.isManualApc) {
                if (spd > 0 && std > 0) {
                    SalesCalculator.computeAutoTargetApc(spd, std, IndonesianFormatter.getDaysInMonth(current.bulan))
                        .toLong().toString()
                } else ""
            } else current.apcDigits
            state.copy(targetModal = current.copy(stdDigits = digits, apcDigits = autoApc))
        }
    }

    fun updateTargetModalApc(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(10)
        _uiState.update { state ->
            val current = state.targetModal ?: return@update state
            if (digits.isEmpty()) {
                val spd = current.spdDigits.toLongOrNull() ?: 0L
                val std = current.stdDigits.toLongOrNull() ?: 0L
                val autoApc = if (spd > 0 && std > 0) {
                    SalesCalculator.computeAutoTargetApc(spd, std, IndonesianFormatter.getDaysInMonth(current.bulan))
                        .toLong().toString()
                } else ""
                state.copy(
                    targetModal = current.copy(
                        apcDigits = autoApc,
                        isManualApc = false,
                    )
                )
            } else {
                state.copy(
                    targetModal = current.copy(
                        apcDigits = digits,
                        isManualApc = true,
                    )
                )
            }
        }
    }

    fun closeTargetModal() {
        _uiState.update { it.copy(targetModal = null) }
    }

    fun saveMonthlyTarget() {
        val modal = _uiState.value.targetModal ?: return
        val spd = modal.spdDigits.toLongOrNull() ?: 0L
        val std = modal.stdDigits.toLongOrNull() ?: 0L
        val apc = if (modal.isManualApc) (modal.apcDigits.toDoubleOrNull() ?: 0.0) else 0.0
        if (spd <= 0L || std <= 0L) {
            _uiState.update { it.copy(snackbarMessage = "Target SPD dan Target STD harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            when (val res = repository.saveTarget(modal.bulan, spd, std, apc)) {
                is MutationOutcome.Success -> {
                    val outcome = repository.loadInitial(modal.bulan)
                    val targets = repository.getAllTargetsLocal()
                    _uiState.update { state ->
                        val next = state.copy(
                            isSaving = false,
                            targetModal = null,
                            syncMode = outcome.syncMode,
                            months = outcome.months,
                            currentBulan = modal.bulan,
                            dashboard = outcome.dashboard,
                            allTargets = targets,
                            snackbarMessage = res.message,
                        )
                        recomputeDerived(next)
                    }
                }
                is MutationOutcome.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            isSaving = false,
                            syncMode = res.syncMode,
                            snackbarMessage = res.message,
                        )
                    }
                }
            }
        }
    }

    fun requestDeleteTarget(bulan: String) {
        _uiState.update { it.copy(deleteTargetConfirmBulan = bulan) }
    }

    fun dismissDeleteTarget() {
        _uiState.update { it.copy(deleteTargetConfirmBulan = null) }
    }

    fun confirmDeleteTarget() {
        val bulan = _uiState.value.deleteTargetConfirmBulan ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, deleteTargetConfirmBulan = null) }
            when (val res = repository.deleteTarget(bulan)) {
                is MutationOutcome.Success -> {
                    val outcome = repository.loadInitial(null)
                    val targets = repository.getAllTargetsLocal()
                    val nextBulan = outcome.months.firstOrNull()?.bulan ?: IndonesianFormatter.getCurrentMonthString()
                    _uiState.update { state ->
                        val next = state.copy(
                            isSaving = false,
                            syncMode = outcome.syncMode,
                            months = outcome.months,
                            currentBulan = nextBulan,
                            dashboard = outcome.dashboard,
                            allTargets = targets,
                            snackbarMessage = res.message,
                        )
                        recomputeDerived(next)
                    }
                }
                is MutationOutcome.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            isSaving = false,
                            syncMode = res.syncMode,
                            snackbarMessage = res.message,
                        )
                    }
                }
            }
        }
    }

    fun saveScriptUrlAndTest(newUrl: String) {
        viewModelScope.launch {
            repository.saveGasUrl(newUrl)
            loadInitial(_uiState.value.currentBulan)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerDismissed = true) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun recomputeDerived(state: SalesUiState): SalesUiState {
        val daily = state.dashboard?.daily.orEmpty()
        val kw = state.searchKeyword.trim().lowercase()
        val filtered = daily.filter { row ->
            val matchKeyword = if (kw.isEmpty()) {
                true
            } else {
                row.tglLabel.lowercase().contains(kw) ||
                    row.hari.lowercase().contains(kw) ||
                    row.tgl.contains(kw)
            }
            val matchStatus = when (state.statusFilter) {
                StatusFilter.SEMUA -> true
                StatusFilter.TERCAPAI -> row.filled && row.status == DailyStatus.HIJAU
                StatusFilter.BELUM -> row.filled && (row.status == DailyStatus.KUNING || row.status == DailyStatus.MERAH)
                StatusFilter.KOSONG -> !row.filled
            }
            matchKeyword && matchStatus
        }.let { list ->
            if (state.sortDirection == SortDirection.DESC) list.reversed() else list
        }

        val dowStats = SalesCalculator.calcDayOfWeekAccumulation(daily)
        return state.copy(
            filteredDailyRows = filtered,
            dayOfWeekStats = dowStats,
        )
    }
}
