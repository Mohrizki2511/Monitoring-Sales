package com.example.util

import com.example.data.local.DailySalesEntity
import com.example.data.local.MonthlyTargetEntity
import com.example.model.DailySalesRow
import com.example.model.DailyStatus
import com.example.model.DashboardSummary
import com.example.model.DayOfWeekAccumulation
import com.example.model.MomComparison
import com.example.model.MonthDashboard
import com.example.model.MonthlyTarget
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object SalesCalculator {

    fun round1(value: Double): Double = (value * 10.0).roundToLong() / 10.0
    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    fun computeAutoTargetApc(targetSpd: Long, targetStd: Long, daysInMonth: Int): Double {
        if (targetSpd <= 0L || targetStd <= 0L || daysInMonth <= 0) return 0.0
        return round2((targetSpd.toDouble() / daysInMonth.toDouble()) / targetStd.toDouble())
    }

    fun calcAvgSpdPerHari(mtdSpd: Long, hariTerisi: Int, summaryAvgSpd: Long): Long {
        if (summaryAvgSpd > 0L || hariTerisi <= 0) return summaryAvgSpd
        return (mtdSpd.toDouble() / hariTerisi.toDouble()).roundToLong()
    }

    fun calcTargetSpdHarian(targetSpd: Long, hari: Int): Long {
        if (hari <= 0) return 0L
        return (targetSpd.toDouble() / hari.toDouble()).roundToLong()
    }

    fun calcAvgStdPerHari(mtdStd: Long, hariTerisi: Int): Double {
        if (hariTerisi <= 0) return 0.0
        return mtdStd.toDouble() / hariTerisi.toDouble()
    }

    fun calcPctAvgStd(avgStdVal: Double, targetStd: Long): Double {
        if (targetStd <= 0L) return 0.0
        return round1((avgStdVal / targetStd.toDouble()) * 100.0)
    }

    fun formatPctTargetToDate(targetSpdToDate: Long, targetSpdBulan: Long): String {
        if (targetSpdBulan <= 0L) return "0,00%"
        val pct = (targetSpdToDate.toDouble() / targetSpdBulan.toDouble()) * 100.0
        return String.format(Locale("id", "ID"), "%.2f%%", pct)
    }

    fun buildDashboardFromLocal(
        bulan: String,
        targetEntity: MonthlyTargetEntity?,
        dailyEntities: List<DailySalesEntity>,
        prevTargetEntity: MonthlyTargetEntity?,
        prevDailyEntities: List<DailySalesEntity>,
        todayStr: String = IndonesianFormatter.getTodayString(),
    ): MonthDashboard {
        val bulanLabel = IndonesianFormatter.formatMonthLabel(bulan)
        if (targetEntity == null) {
            return MonthDashboard(
                bulan = bulan,
                bulanLabel = bulanLabel,
                today = todayStr,
                hasTarget = false,
                target = null,
                summary = null,
                daily = emptyList(),
            )
        }

        val totalDays = IndonesianFormatter.getDaysInMonth(bulan)
        val dailyTargetSpd = (targetEntity.targetSpd.toDouble() / totalDays).roundToLong()
        val dailyTargetStd = (targetEntity.targetStd.toDouble() / totalDays).roundToLong()
        val effectiveTargetApc = if (targetEntity.targetApc > 0.0) {
            targetEntity.targetApc
        } else {
            computeAutoTargetApc(targetEntity.targetSpd, targetEntity.targetStd, totalDays)
        }

        val target = MonthlyTarget(
            bulan = bulan,
            bulanLabel = bulanLabel,
            hari = totalDays,
            spd = targetEntity.targetSpd,
            std = targetEntity.targetStd,
            apc = effectiveTargetApc,
        )

        val parts = bulan.split("-")
        val year = parts[0].toIntOrNull() ?: 2026
        val month = parts[1].toIntOrNull() ?: 1
        val dailyMap = dailyEntities.associateBy { it.tgl }

        val dailyRows = (1..totalDays).map { day ->
            val tgl = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
            val dow = IndonesianFormatter.getMondayBasedDayOfWeek(year, month, day)
            val entity = dailyMap[tgl]
            buildDailyRow(
                tgl = tgl,
                hari = IndonesianFormatter.getDayShortName(dow),
                tanggal = day,
                targetSpd = dailyTargetSpd,
                targetStd = dailyTargetStd,
                targetApc = effectiveTargetApc,
                spd = entity?.spd,
                std = entity?.std,
            )
        }

        val todayMonth = todayStr.substring(0, 7)
        val cutoffDay = when {
            bulan < todayMonth -> totalDays
            bulan > todayMonth -> 0
            else -> todayStr.split("-").getOrNull(2)?.toIntOrNull() ?: totalDays
        }

        val mom = buildMomComparison(
            bulan = bulan,
            cutoffDay = cutoffDay,
            prevTargetEntity = prevTargetEntity,
            prevDailyEntities = prevDailyEntities,
        )

        val summary = calcSummary(
            bulan = bulan,
            todayStr = todayStr,
            target = target,
            dailyList = dailyRows,
            momBase = mom,
        )

        return MonthDashboard(
            bulan = bulan,
            bulanLabel = bulanLabel,
            today = todayStr,
            hasTarget = true,
            target = target,
            summary = summary,
            daily = dailyRows,
        )
    }

    fun buildDailyRow(
        tgl: String,
        hari: String,
        tanggal: Int,
        targetSpd: Long,
        targetStd: Long,
        targetApc: Double,
        spd: Long?,
        std: Long?,
    ): DailySalesRow {
        val tglLabel = IndonesianFormatter.formatDateLabel(tgl)
        if (spd == null || std == null) {
            return DailySalesRow(
                tgl = tgl,
                tglLabel = tglLabel,
                hari = hari,
                tanggal = tanggal,
                targetSpd = targetSpd,
                targetStd = targetStd,
                targetApc = targetApc,
                spd = null,
                std = null,
                apc = null,
                filled = false,
                pctSpd = null,
                pctStd = null,
                pctApc = null,
                status = DailyStatus.KOSONG,
            )
        }
        val apc = if (std > 0L) round2(spd.toDouble() / std.toDouble()) else 0.0
        val pctSpd = if (targetSpd > 0L) round1((spd.toDouble() / targetSpd.toDouble()) * 100.0) else 0.0
        val pctStd = if (targetStd > 0L) round1((std.toDouble() / targetStd.toDouble()) * 100.0) else 0.0
        val pctApc = if (targetApc > 0.0) round1((apc / targetApc) * 100.0) else 0.0
        val status = when {
            pctSpd >= 100.0 -> DailyStatus.HIJAU
            pctSpd >= 80.0 -> DailyStatus.KUNING
            else -> DailyStatus.MERAH
        }
        return DailySalesRow(
            tgl = tgl,
            tglLabel = tglLabel,
            hari = hari,
            tanggal = tanggal,
            targetSpd = targetSpd,
            targetStd = targetStd,
            targetApc = targetApc,
            spd = spd,
            std = std,
            apc = apc,
            filled = true,
            pctSpd = pctSpd,
            pctStd = pctStd,
            pctApc = pctApc,
            status = status,
        )
    }

    private fun buildMomComparison(
        bulan: String,
        cutoffDay: Int,
        prevTargetEntity: MonthlyTargetEntity?,
        prevDailyEntities: List<DailySalesEntity>,
    ): MomComparison {
        val prevBulan = IndonesianFormatter.getPreviousMonth(bulan)
        val prevBulanLabel = IndonesianFormatter.formatMonthLabel(prevBulan)
        val prevDaysInMonth = IndonesianFormatter.getDaysInMonth(prevBulan)
        val effectiveCutoff = cutoffDay.coerceIn(0, prevDaysInMonth)

        val prevFiltered = prevDailyEntities.filter { entity ->
            val day = entity.tgl.split("-").getOrNull(2)?.toIntOrNull() ?: 0
            day in 1..effectiveCutoff
        }
        val prevSpd = prevFiltered.sumOf { it.spd }
        val prevStd = prevFiltered.sumOf { it.std }
        val prevApc = if (prevStd > 0L) round2(prevSpd.toDouble() / prevStd.toDouble()) else 0.0
        val hasPrev = (prevTargetEntity != null || prevFiltered.isNotEmpty()) && effectiveCutoff > 0

        return MomComparison(
            hasPrev = hasPrev,
            prevBulan = prevBulan,
            prevBulanLabel = prevBulanLabel,
            cutoffDay = effectiveCutoff,
            prevSpd = prevSpd,
            prevStd = prevStd,
            prevApc = prevApc,
            diffPctSpd = null,
            diffPctStd = null,
            diffPctApc = null,
        )
    }

    fun calcSummary(
        bulan: String,
        todayStr: String,
        target: MonthlyTarget,
        dailyList: List<DailySalesRow>,
        momBase: MomComparison?,
    ): DashboardSummary {
        val totalDays = dailyList.size.coerceAtLeast(1)
        var mtdSpd = 0L
        var mtdStd = 0L
        var hariTerisi = 0
        var targetSpdToDate = 0L
        var targetStdToDate = 0L
        val todayMonth = todayStr.substring(0, 7)
        val isPastMonth = bulan < todayMonth
        val isFutureMonth = bulan > todayMonth
        var todayFilled = false

        for (d in dailyList) {
            if (d.filled && d.spd != null && d.std != null) {
                mtdSpd += d.spd
                mtdStd += d.std
                hariTerisi++
                if (d.tgl == todayStr) todayFilled = true
            }
            if (isPastMonth) {
                targetSpdToDate += d.targetSpd
                targetStdToDate += d.targetStd
            } else if (!isFutureMonth && d.tgl <= todayStr) {
                targetSpdToDate += d.targetSpd
                targetStdToDate += d.targetStd
            }
        }

        val mtdApc = if (mtdStd > 0L) round2(mtdSpd.toDouble() / mtdStd.toDouble()) else 0.0
        val pctSpd = if (target.spd > 0L) round1((mtdSpd.toDouble() / target.spd.toDouble()) * 100.0) else 0.0
        val pctStd = if (target.std > 0L) round1((mtdStd.toDouble() / target.std.toDouble()) * 100.0) else 0.0
        val pctApc = if (target.apc > 0.0) round1((mtdApc / target.apc) * 100.0) else 0.0

        val hariTersisa = when {
            isPastMonth -> 0
            isFutureMonth -> totalDays
            else -> {
                val todayDayNum = todayStr.split("-").getOrNull(2)?.toIntOrNull() ?: 1
                max(0, totalDays - todayDayNum + if (todayFilled) 0 else 1)
            }
        }

        val pctSpdToDate = if (targetSpdToDate > 0L) round1((mtdSpd.toDouble() / targetSpdToDate.toDouble()) * 100.0) else 0.0
        val gapSpd = mtdSpd - targetSpdToDate
        val gapStd = mtdStd - targetStdToDate

        val sisaTargetSpd = max(0L, target.spd - mtdSpd)
        val sisaTargetStd = max(0L, target.std - mtdStd)
        val needSpdPerHari = if (hariTersisa > 0) ceil(sisaTargetSpd.toDouble() / hariTersisa).toLong() else 0L
        val needStdPerHari = if (hariTersisa > 0) ceil(sisaTargetStd.toDouble() / hariTersisa).toLong() else 0L

        val avgSpdPerHari = if (hariTerisi > 0) mtdSpd.toDouble() / hariTerisi else 0.0
        val avgStdPerHari = if (hariTerisi > 0) mtdStd.toDouble() / hariTerisi else 0.0

        val proyeksiSpd = (avgSpdPerHari * totalDays).roundToLong()
        val proyeksiStd = (avgStdPerHari * totalDays).roundToLong()
        val proyeksiApc = if (proyeksiStd > 0L) round2(proyeksiSpd.toDouble() / proyeksiStd.toDouble()) else 0.0

        val mom = momBase?.let { m ->
            m.copy(
                diffPctSpd = if (m.hasPrev && m.prevSpd > 0L) round1(((mtdSpd - m.prevSpd).toDouble() / m.prevSpd.toDouble()) * 100.0) else null,
                diffPctStd = if (m.hasPrev && m.prevStd > 0L) round1(((mtdStd - m.prevStd).toDouble() / m.prevStd.toDouble()) * 100.0) else null,
                diffPctApc = if (m.hasPrev && m.prevApc > 0.0) round1(((mtdApc - m.prevApc) / m.prevApc) * 100.0) else null,
            )
        }

        return DashboardSummary(
            mtdSpd = mtdSpd,
            mtdStd = mtdStd,
            mtdApc = mtdApc,
            avgSpdPerHari = avgSpdPerHari.roundToLong(),
            avgStdPerHari = round1(avgStdPerHari),
            pctSpd = pctSpd,
            pctStd = pctStd,
            pctApc = pctApc,
            hariTerisi = hariTerisi,
            hariTersisa = hariTersisa,
            targetSpdToDate = targetSpdToDate,
            targetStdToDate = targetStdToDate,
            pctSpdToDate = pctSpdToDate,
            gapSpd = gapSpd,
            gapStd = gapStd,
            needSpdPerHari = needSpdPerHari,
            needStdPerHari = needStdPerHari,
            proyeksiSpd = proyeksiSpd,
            proyeksiStd = proyeksiStd,
            proyeksiApc = proyeksiApc,
            mom = mom,
        )
    }

    fun calcDayOfWeekAccumulation(daily: List<DailySalesRow>): List<DayOfWeekAccumulation> {
        data class Bucket(val short: String, val full: String, val order: Int, var total: Long = 0L, var days: Int = 0)
        val buckets = listOf(
            Bucket("Sen", "Senin", 1),
            Bucket("Sel", "Selasa", 2),
            Bucket("Rab", "Rabu", 3),
            Bucket("Kam", "Kamis", 4),
            Bucket("Jum", "Jumat", 5),
            Bucket("Sab", "Sabtu", 6),
            Bucket("Min", "Minggu", 7),
        )
        val map = buckets.associateBy { it.short }
        for (row in daily) {
            if (row.filled && row.spd != null) {
                map[row.hari]?.let {
                    it.total += row.spd
                    it.days += 1
                }
            }
        }
        val sorted = buckets.sortedWith(
            compareByDescending<Bucket> { it.total }.thenBy { it.order }
        )
        return sorted.mapIndexed { index, b ->
            DayOfWeekAccumulation(
                shortName = b.short,
                fullName = b.full,
                order = b.order,
                totalSpd = b.total,
                filledDays = b.days,
                isTop2 = b.total > 0L && index < 2,
            )
        }
    }

    fun getStatusFromPct(pct: Double, hasData: Boolean): DailyStatus {
        if (!hasData) return DailyStatus.KOSONG
        return when {
            pct >= 100.0 -> DailyStatus.HIJAU
            pct >= 80.0 -> DailyStatus.KUNING
            else -> DailyStatus.MERAH
        }
    }
}
