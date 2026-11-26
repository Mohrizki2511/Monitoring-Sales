package com.example.data.repository

import com.example.data.local.AppPreferences
import com.example.data.local.DailySalesEntity
import com.example.data.local.MonthlyTargetEntity
import com.example.data.local.SalesDao
import com.example.data.remote.ApiResult
import com.example.data.remote.AppsScriptBridgeClient
import com.example.model.MonthDashboard
import com.example.model.MonthItem
import com.example.model.SyncMode
import com.example.util.IndonesianFormatter
import com.example.util.SalesCalculator
import kotlinx.coroutines.flow.Flow

data class SyncOutcome(
    val syncMode: SyncMode,
    val months: List<MonthItem>,
    val dashboard: MonthDashboard?,
    val message: String? = null,
)

sealed class MutationOutcome {
    data class Success(
        val syncMode: SyncMode = SyncMode.SHEETS_CONNECTED,
        val message: String,
        val dailyMutation: com.example.data.remote.DailyMutationResult? = null,
    ) : MutationOutcome()

    data class Failure(
        val syncMode: SyncMode,
        val message: String,
    ) : MutationOutcome()
}

class SalesRepository(
    private val dao: SalesDao,
    private val prefs: AppPreferences,
    private val bridge: AppsScriptBridgeClient,
) {
    val gasUrlFlow: Flow<String> = prefs.gasUrlFlow
    val lastSyncFlow: Flow<Long> = prefs.lastSyncFlow

    suspend fun getGasUrl(): String = prefs.getGasUrl()

    suspend fun saveGasUrl(url: String) {
        val current = prefs.getGasUrl().trim()
        val next = url.trim()
        if (next.isNotBlank() && next != current) {
            dao.deleteAllDaily()
            dao.deleteAllTargets()
        }
        prefs.saveGasUrl(url)
    }

    suspend fun getAllTargetsLocal(): List<MonthlyTargetEntity> = dao.getAllTargets()

    suspend fun getLocalMonthList(): List<MonthItem> {
        return dao.getAllTargets().map {
            MonthItem(bulan = it.bulan, bulanLabel = IndonesianFormatter.formatMonthLabel(it.bulan))
        }
    }

    suspend fun getLocalDashboard(bulan: String): MonthDashboard {
        val target = dao.getTargetByBulan(bulan)
        val daily = dao.getDailyByBulan(bulan)
        val prevBulan = IndonesianFormatter.getPreviousMonth(bulan)
        val prevTarget = dao.getTargetByBulan(prevBulan)
        val prevDaily = dao.getDailyByBulan(prevBulan)
        return SalesCalculator.buildDashboardFromLocal(
            bulan = bulan,
            targetEntity = target,
            dailyEntities = daily,
            prevTargetEntity = prevTarget,
            prevDailyEntities = prevDaily,
        )
    }

    suspend fun loadInitial(requestedBulan: String? = null): SyncOutcome {
        val url = prefs.getGasUrl()
        when (val monthsRes = bridge.fetchMonthList(url)) {
            is ApiResult.Success -> {
                val remoteMonths = monthsRes.data
                val selectedBulan = requestedBulan?.takeIf { b -> remoteMonths.any { it.bulan == b } }
                    ?: remoteMonths.firstOrNull()?.bulan
                    ?: IndonesianFormatter.getCurrentMonthString()

                if (remoteMonths.isEmpty()) {
                    prefs.updateLastSync()
                    return SyncOutcome(
                        syncMode = SyncMode.SHEETS_CONNECTED,
                        months = emptyList(),
                        dashboard = getLocalDashboard(selectedBulan),
                    )
                }

                return when (val dashRes = bridge.fetchDashboardData(url, selectedBulan)) {
                    is ApiResult.Success -> {
                        cacheRemoteDashboard(dashRes.data)
                        prefs.updateLastSync()
                        SyncOutcome(
                            syncMode = SyncMode.SHEETS_CONNECTED,
                            months = remoteMonths,
                            dashboard = dashRes.data,
                        )
                    }
                    is ApiResult.BridgeNotInstalled -> {
                        val localMonths = getLocalMonthList()
                        val b = requestedBulan ?: localMonths.firstOrNull()?.bulan ?: IndonesianFormatter.getCurrentMonthString()
                        SyncOutcome(
                            syncMode = SyncMode.BRIDGE_NEEDED,
                            months = localMonths,
                            dashboard = getLocalDashboard(b),
                        )
                    }
                    is ApiResult.Error -> {
                        val localMonths = getLocalMonthList()
                        val b = requestedBulan ?: localMonths.firstOrNull()?.bulan ?: IndonesianFormatter.getCurrentMonthString()
                        SyncOutcome(
                            syncMode = SyncMode.OFFLINE_ERROR,
                            months = localMonths,
                            dashboard = getLocalDashboard(b),
                            message = dashRes.message,
                        )
                    }
                }
            }
            is ApiResult.BridgeNotInstalled -> {
                val localMonths = getLocalMonthList()
                val b = requestedBulan ?: localMonths.firstOrNull()?.bulan ?: IndonesianFormatter.getCurrentMonthString()
                return SyncOutcome(
                    syncMode = SyncMode.BRIDGE_NEEDED,
                    months = localMonths,
                    dashboard = getLocalDashboard(b),
                )
            }
            is ApiResult.Error -> {
                val localMonths = getLocalMonthList()
                val b = requestedBulan ?: localMonths.firstOrNull()?.bulan ?: IndonesianFormatter.getCurrentMonthString()
                return SyncOutcome(
                    syncMode = SyncMode.OFFLINE_ERROR,
                    months = localMonths,
                    dashboard = getLocalDashboard(b),
                    message = monthsRes.message,
                )
            }
        }
    }

    suspend fun loadMonth(bulan: String): SyncOutcome {
        val url = prefs.getGasUrl()
        val localMonths = getLocalMonthList()
        return when (val dashRes = bridge.fetchDashboardData(url, bulan)) {
            is ApiResult.Success -> {
                cacheRemoteDashboard(dashRes.data)
                prefs.updateLastSync()
                val updatedMonths = getLocalMonthList()
                SyncOutcome(
                    syncMode = SyncMode.SHEETS_CONNECTED,
                    months = updatedMonths,
                    dashboard = dashRes.data,
                )
            }
            is ApiResult.BridgeNotInstalled -> {
                SyncOutcome(
                    syncMode = SyncMode.BRIDGE_NEEDED,
                    months = localMonths,
                    dashboard = getLocalDashboard(bulan),
                )
            }
            is ApiResult.Error -> {
                SyncOutcome(
                    syncMode = SyncMode.OFFLINE_ERROR,
                    months = localMonths,
                    dashboard = getLocalDashboard(bulan),
                    message = dashRes.message,
                )
            }
        }
    }

    suspend fun saveDaily(tgl: String, spd: Long, std: Long): MutationOutcome {
        val url = prefs.getGasUrl()
        return when (val res = bridge.saveDailyInput(url, tgl, spd, std)) {
            is ApiResult.Success -> {
                val bulan = tgl.substring(0, 7)
                dao.upsertDaily(
                    DailySalesEntity(
                        tgl = tgl,
                        bulan = bulan,
                        spd = spd,
                        std = std,
                        syncedWithSheets = true,
                    )
                )
                prefs.updateLastSync()
                MutationOutcome.Success(
                    message = res.message.ifBlank { "Data tanggal $tgl tersimpan ke Google Sheets." },
                    dailyMutation = res.data,
                )
            }
            is ApiResult.BridgeNotInstalled -> {
                MutationOutcome.Failure(
                    syncMode = SyncMode.BRIDGE_NEEDED,
                    message = "Gagal simpan ke Google Sheets: JSON bridge belum aktif di Code.gs.",
                )
            }
            is ApiResult.Error -> {
                MutationOutcome.Failure(
                    syncMode = SyncMode.OFFLINE_ERROR,
                    message = "Gagal simpan ke Google Sheets: ${res.message}",
                )
            }
        }
    }

    suspend fun deleteDaily(tgl: String): MutationOutcome {
        val url = prefs.getGasUrl()
        return when (val res = bridge.deleteDailyInput(url, tgl)) {
            is ApiResult.Success -> {
                dao.deleteDailyByTgl(tgl)
                prefs.updateLastSync()
                MutationOutcome.Success(
                    message = res.message.ifBlank { "Data tanggal $tgl dihapus dari Google Sheets." },
                    dailyMutation = res.data,
                )
            }
            is ApiResult.BridgeNotInstalled -> {
                MutationOutcome.Failure(
                    syncMode = SyncMode.BRIDGE_NEEDED,
                    message = "Gagal hapus di Google Sheets: JSON bridge belum aktif di Code.gs.",
                )
            }
            is ApiResult.Error -> {
                MutationOutcome.Failure(
                    syncMode = SyncMode.OFFLINE_ERROR,
                    message = "Gagal hapus di Google Sheets: ${res.message}",
                )
            }
        }
    }

    suspend fun saveTarget(
        bulan: String,
        targetSpd: Long,
        targetStd: Long,
        targetApc: Double,
    ): MutationOutcome {
        val url = prefs.getGasUrl()
        return when (val res = bridge.saveMonthlyTarget(url, bulan, targetSpd, targetStd, targetApc)) {
            is ApiResult.Success -> {
                val daysInMonth = IndonesianFormatter.getDaysInMonth(bulan)
                val resolvedApc = if (targetApc > 0.0) {
                    targetApc
                } else {
                    SalesCalculator.computeAutoTargetApc(targetSpd, targetStd, daysInMonth)
                }
                dao.upsertTarget(
                    MonthlyTargetEntity(
                        bulan = bulan,
                        targetSpd = targetSpd,
                        targetStd = targetStd,
                        targetApc = resolvedApc,
                        syncedWithSheets = true,
                    )
                )
                prefs.updateLastSync()
                MutationOutcome.Success(
                    message = res.message.ifBlank { "Target $bulan tersimpan ke Google Sheets." },
                )
            }
            is ApiResult.BridgeNotInstalled -> {
                MutationOutcome.Failure(
                    syncMode = SyncMode.BRIDGE_NEEDED,
                    message = "Gagal simpan target: JSON bridge belum aktif di Code.gs.",
                )
            }
            is ApiResult.Error -> {
                MutationOutcome.Failure(
                    syncMode = SyncMode.OFFLINE_ERROR,
                    message = "Gagal simpan target ke Google Sheets: ${res.message}",
                )
            }
        }
    }

    suspend fun deleteTarget(bulan: String): MutationOutcome {
        val url = prefs.getGasUrl()
        return when (val res = bridge.deleteMonthlyTarget(url, bulan)) {
            is ApiResult.Success -> {
                dao.deleteTargetByBulan(bulan)
                dao.deleteDailyByBulan(bulan)
                prefs.updateLastSync()
                MutationOutcome.Success(
                    message = res.message.ifBlank { "Target bulan $bulan dihapus dari Google Sheets." },
                )
            }
            is ApiResult.BridgeNotInstalled -> {
                MutationOutcome.Failure(
                    syncMode = SyncMode.BRIDGE_NEEDED,
                    message = "Gagal hapus target: JSON bridge belum aktif di Code.gs.",
                )
            }
            is ApiResult.Error -> {
                MutationOutcome.Failure(
                    syncMode = SyncMode.OFFLINE_ERROR,
                    message = "Gagal hapus target di Google Sheets: ${res.message}",
                )
            }
        }
    }

    private suspend fun cacheRemoteDashboard(dashboard: MonthDashboard) {
        val targetEntity = dashboard.target?.let {
            MonthlyTargetEntity(
                bulan = it.bulan,
                targetSpd = it.spd,
                targetStd = it.std,
                targetApc = it.apc,
                syncedWithSheets = true,
            )
        }
        val dailyEntities = dashboard.daily
            .filter { it.filled && it.spd != null && it.std != null }
            .map {
                DailySalesEntity(
                    tgl = it.tgl,
                    bulan = dashboard.bulan,
                    spd = it.spd!!,
                    std = it.std!!,
                    syncedWithSheets = true,
                )
            }
        dao.replaceMonthFromRemote(
            bulan = dashboard.bulan,
            target = targetEntity,
            dailyList = dailyEntities,
        )
    }
}
