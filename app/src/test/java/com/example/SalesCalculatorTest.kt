package com.example

import com.example.data.local.DailySalesEntity
import com.example.data.local.MonthlyTargetEntity
import com.example.model.DailyStatus
import com.example.util.IndonesianFormatter
import com.example.util.SalesCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SalesCalculatorTest {

    @Test
    fun `computes daily apc, percentages, status, summary, and mom accurately`() {
        val target = MonthlyTargetEntity(
            bulan = "2026-11",
            targetSpd = 300_000_000L,
            targetStd = 3_000L,
            targetApc = 100_000.0,
        )
        val prevTarget = MonthlyTargetEntity(
            bulan = "2026-10",
            targetSpd = 279_000_000L,
            targetStd = 2_790L,
            targetApc = 100_000.0,
        )
        val daily = listOf(
            DailySalesEntity(tgl = "2026-11-01", bulan = "2026-11", spd = 12_000_000L, std = 100L),
            DailySalesEntity(tgl = "2026-11-02", bulan = "2026-11", spd = 8_500_000L, std = 100L),
            DailySalesEntity(tgl = "2026-11-03", bulan = "2026-11", spd = 6_000_000L, std = 100L),
        )
        val prevDaily = listOf(
            DailySalesEntity(tgl = "2026-10-01", bulan = "2026-10", spd = 10_000_000L, std = 100L),
            DailySalesEntity(tgl = "2026-10-02", bulan = "2026-10", spd = 10_000_000L, std = 100L),
        )

        val dash = SalesCalculator.buildDashboardFromLocal(
            bulan = "2026-11",
            targetEntity = target,
            dailyEntities = daily,
            prevTargetEntity = prevTarget,
            prevDailyEntities = prevDaily,
            todayStr = "2026-11-03",
        )

        assertTrue(dash.hasTarget)
        assertEquals(30, dash.daily.size)

        // Day 1: 12M / 10M target = 120% -> HIJAU
        assertEquals(DailyStatus.HIJAU, dash.daily[0].status)
        assertEquals(120_000.0, dash.daily[0].apc!!, 0.01)

        // Day 2: 8.5M / 10M target = 85% -> KUNING
        assertEquals(DailyStatus.KUNING, dash.daily[1].status)

        // Day 3: 6M / 10M target = 60% -> MERAH
        assertEquals(DailyStatus.MERAH, dash.daily[2].status)

        // Day 4: unfilled -> KOSONG
        assertEquals(DailyStatus.KOSONG, dash.daily[3].status)

        val sum = dash.summary
        assertNotNull(sum)
        assertEquals(26_500_000L, sum!!.mtdSpd)
        assertEquals(300L, sum.mtdStd)
        assertEquals(3, sum.hariTerisi)
        assertEquals(27, sum.hariTersisa) // day 3 is filled, 30 - 3 = 27
        assertEquals(-3_500_000L, sum.gapSpd)

        // MoM vs Oct 01..03 (20M): +32.5%
        val mom = sum.mom!!
        assertNotNull(mom)
        assertTrue(mom.hasPrev)
        assertEquals(32.5, mom.diffPctSpd!!, 0.1)
    }

    @Test
    fun `formats Indonesian currency and dates correctly`() {
        assertEquals("Rp 12.500.000", IndonesianFormatter.formatRupiah(12_500_000L))
        assertEquals("Rp 12,5 jt", IndonesianFormatter.formatShortRupiah(12_500_000L))
        assertEquals("November 2026", IndonesianFormatter.formatMonthLabel("2026-11"))
        assertEquals("05 Nov 2026", IndonesianFormatter.formatDateLabel("2026-11-05"))
    }

    @Test
    fun `computes updated v2 KPI helpers accurately`() {
        val avgSpd = SalesCalculator.calcAvgSpdPerHari(
            mtdSpd = 938_222_665L,
            hariTerisi = 25,
            summaryAvgSpd = 37_528_907L,
        )
        assertEquals(37_528_907L, avgSpd)

        val targetSpdHarian = SalesCalculator.calcTargetSpdHarian(
            targetSpd = 1_043_550_590L,
            hari = 30,
        )
        assertEquals(34_785_020L, targetSpdHarian)

        val avgStd = SalesCalculator.calcAvgStdPerHari(mtdStd = 11_291L, hariTerisi = 25)
        val pctAvgStd = SalesCalculator.calcPctAvgStd(avgStdVal = avgStd, targetStd = 450L)
        assertEquals(100.4, pctAvgStd, 0.01)

        val pctTargetToDate = SalesCalculator.formatPctTargetToDate(
            targetSpdToDate = 939_195_533L,
            targetSpdBulan = 1_043_550_590L,
        )
        assertEquals("90,00%", pctTargetToDate)
    }
}
