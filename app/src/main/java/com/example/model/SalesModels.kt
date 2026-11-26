package com.example.model

enum class DailyStatus {
    HIJAU,
    KUNING,
    MERAH,
    KOSONG;

    companion object {
        fun fromString(raw: String?): DailyStatus = when (raw?.lowercase()) {
            "hijau" -> HIJAU
            "kuning" -> KUNING
            "merah" -> MERAH
            else -> KOSONG
        }
    }
}

enum class ChartMetric(val label: String) {
    SPD("SPD"),
    STD("STD"),
    APC("APC"),
}

enum class ChartMode(val label: String) {
    HARIAN("Harian"),
    KUMULATIF("Kumulatif"),
}

enum class StatusFilter(val label: String) {
    SEMUA("Semua"),
    TERCAPAI("Tercapai (≥100%)"),
    BELUM("Belum (<100%)"),
    KOSONG("Kosong"),
}

enum class SortDirection(val label: String) {
    ASC("01 → 31"),
    DESC("31 → 01"),
}

enum class SyncMode {
    CHECKING,
    SHEETS_CONNECTED,
    BRIDGE_NEEDED,
    OFFLINE_ERROR,
}

data class MonthItem(
    val bulan: String,       // YYYY-MM
    val bulanLabel: String,  // e.g. "November 2026"
)

data class MonthlyTarget(
    val bulan: String,
    val bulanLabel: String,
    val hari: Int,
    val spd: Long,
    val std: Long,
    val apc: Double,
)

data class DailySalesRow(
    val tgl: String,         // YYYY-MM-DD
    val tglLabel: String,    // e.g. "01 Nov 2026"
    val hari: String,        // "Sen", "Sel", ...
    val tanggal: Int,        // 1..31
    val targetSpd: Long,
    val targetStd: Long,
    val targetApc: Double,
    val spd: Long?,
    val std: Long?,
    val apc: Double?,
    val filled: Boolean,
    val pctSpd: Double?,
    val pctStd: Double?,
    val pctApc: Double?,
    val status: DailyStatus,
)

data class MomComparison(
    val hasPrev: Boolean,
    val prevBulan: String?,
    val prevBulanLabel: String?,
    val cutoffDay: Int,
    val prevSpd: Long,
    val prevStd: Long,
    val prevApc: Double,
    val diffPctSpd: Double?,
    val diffPctStd: Double?,
    val diffPctApc: Double?,
)

data class DashboardSummary(
    val mtdSpd: Long,
    val mtdStd: Long,
    val mtdApc: Double,
    val avgSpdPerHari: Long,
    val avgStdPerHari: Double,
    val pctSpd: Double,
    val pctStd: Double,
    val pctApc: Double,
    val hariTerisi: Int,
    val hariTersisa: Int,
    val targetSpdToDate: Long,
    val targetStdToDate: Long,
    val pctSpdToDate: Double,
    val gapSpd: Long,
    val gapStd: Long,
    val needSpdPerHari: Long,
    val needStdPerHari: Long,
    val proyeksiSpd: Long,
    val proyeksiStd: Long,
    val proyeksiApc: Double,
    val mom: MomComparison?,
)

data class MonthDashboard(
    val bulan: String,
    val bulanLabel: String,
    val today: String,
    val hasTarget: Boolean,
    val target: MonthlyTarget?,
    val summary: DashboardSummary?,
    val daily: List<DailySalesRow>,
)

data class DayOfWeekAccumulation(
    val shortName: String,
    val fullName: String,
    val order: Int,
    val totalSpd: Long,
    val filledDays: Int,
    val isTop2: Boolean,
)

sealed interface SyncState {
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Connected(val lastSyncedLabel: String) : SyncState
    data class BridgeRequired(val reason: String) : SyncState
    data class Error(val message: String) : SyncState
}
