package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object IndonesianFormatter {
    private val localeId = Locale("id", "ID")
    private val symbolsId = DecimalFormatSymbols(localeId).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val intFormat = DecimalFormat("#,##0", symbolsId)
    private val decFormat = DecimalFormat("#,##0.##", symbolsId)

    private val monthNamesFull = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    private val monthNamesShort = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    fun parseDigits(raw: String): Long {
        val clean = raw.filter { it.isDigit() }
        return clean.toLongOrNull() ?: 0L
    }

    fun formatRibuan(value: Long): String {
        return if (value > 0L) intFormat.format(value) else ""
    }

    fun formatInt(value: Long): String = intFormat.format(value)

    fun formatRupiah(value: Long?): String {
        if (value == null) return "-"
        val sign = if (value < 0) "-" else ""
        return "${sign}Rp ${intFormat.format(abs(value))}"
    }

    fun formatRupiahDec(value: Double?): String {
        if (value == null || value.isNaN()) return "-"
        val sign = if (value < 0) "-" else ""
        return "${sign}Rp ${decFormat.format(abs(value))}"
    }

    fun formatShortRupiah(value: Double?): String {
        if (value == null || value.isNaN()) return "Rp 0"
        val absVal = abs(value)
        val sign = if (value < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000.0 -> {
                val m = String.format(localeId, "%.2f", absVal / 1_000_000_000.0)
                "${sign}Rp $m M"
            }
            absVal >= 1_000_000.0 -> {
                val jt = String.format(localeId, "%.1f", absVal / 1_000_000.0).removeSuffix(",0")
                "${sign}Rp $jt jt"
            }
            absVal >= 1_000.0 -> {
                val rb = (absVal / 1_000.0).roundToLong()
                "${sign}Rp $rb rb"
            }
            else -> "${sign}Rp ${intFormat.format(absVal.roundToLong())}"
        }
    }

    fun formatShortRupiah(value: Long?): String = formatShortRupiah(value?.toDouble())

    fun formatShortCal(value: Long?): String {
        if (value == null) return "-"
        return when {
            value >= 1_000_000_000L -> {
                val m = String.format(Locale.US, "%.1f", value / 1_000_000_000.0).removeSuffix(".0")
                "${m}M"
            }
            value >= 1_000_000L -> {
                val jt = String.format(Locale.US, "%.1f", value / 1_000_000.0).removeSuffix(".0")
                "${jt}jt"
            }
            value >= 1_000L -> "${(value / 1_000.0).roundToLong()}rb"
            else -> value.toString()
        }
    }

    fun formatBarValue(value: Long): String {
        if (value == 0L) return "0,0K"
        val absVal = abs(value).toDouble()
        val sign = if (value < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000.0 -> "${sign}${String.format(localeId, "%.1f", absVal / 1_000_000_000.0)}M"
            absVal >= 1_000_000.0 -> "${sign}${String.format(localeId, "%.1f", absVal / 1_000_000.0)}Jt"
            absVal >= 1_000.0 -> "${sign}${String.format(localeId, "%.1f", absVal / 1_000.0)}K"
            else -> "${sign}${intFormat.format(value)}"
        }
    }

    fun formatMonthLabel(bulan: String): String {
        val parts = bulan.split("-")
        if (parts.size != 2) return bulan
        val year = parts[0].toIntOrNull() ?: return bulan
        val monthIdx = (parts[1].toIntOrNull() ?: return bulan) - 1
        if (monthIdx !in 0..11) return bulan
        return "${monthNamesFull[monthIdx]} $year"
    }

    fun formatDateLabel(tgl: String): String {
        val parts = tgl.split("-")
        if (parts.size != 3) return tgl
        val year = parts[0].toIntOrNull() ?: return tgl
        val monthIdx = (parts[1].toIntOrNull() ?: return tgl) - 1
        val day = parts[2].toIntOrNull() ?: return tgl
        if (monthIdx !in 0..11) return tgl
        val dd = if (day < 10) "0$day" else "$day"
        return "$dd ${monthNamesShort[monthIdx]} $year"
    }

    fun getTodayString(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun getCurrentMonthString(): String = getTodayString().substring(0, 7)

    fun getDaysInMonth(bulan: String): Int {
        val parts = bulan.split("-")
        if (parts.size != 2) return 30
        val year = parts[0].toIntOrNull() ?: return 30
        val month = parts[1].toIntOrNull() ?: return 30
        if (month !in 1..12) return 30
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 1 for Monday .. 7 for Sunday */
    fun getMondayBasedDayOfWeek(year: Int, month: Int, day: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun getDayShortName(dayOfWeekMon1: Int): String = when (dayOfWeekMon1) {
        1 -> "Sen"
        2 -> "Sel"
        3 -> "Rab"
        4 -> "Kam"
        5 -> "Jum"
        6 -> "Sab"
        7 -> "Min"
        else -> "Sen"
    }

    fun getPreviousMonth(bulan: String): String {
        val parts = bulan.split("-")
        if (parts.size != 2) return bulan
        var year = parts[0].toIntOrNull() ?: return bulan
        var month = parts[1].toIntOrNull() ?: return bulan
        month -= 1
        if (month < 1) {
            month = 12
            year -= 1
        }
        return String.format(Locale.US, "%04d-%02d", year, month)
    }
}
