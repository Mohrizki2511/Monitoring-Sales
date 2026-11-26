package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToLong
import com.example.R
import com.example.model.DailySalesRow
import com.example.model.DailyStatus
import com.example.model.MonthDashboard
import com.example.model.SyncMode
import com.example.ui.components.GlassCard
import com.example.ui.components.LegendDot
import com.example.ui.components.MetricProgressBar
import com.example.ui.components.MomRow
import com.example.ui.components.MonthNavigatorBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSalesColors
import com.example.ui.viewmodel.SalesUiState
import com.example.util.IndonesianFormatter
import com.example.util.SalesCalculator
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: SalesUiState,
    isExpandedWidth: Boolean,
    onSelectMonth: (String) -> Unit,
    onStepMonthOlder: () -> Unit,
    onStepMonthNewer: () -> Unit,
    onOpenInputForDate: (String?) -> Unit,
    onOpenTargetModal: (String?) -> Unit,
    onOpenSyncSetup: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val db = uiState.dashboard

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Optional Bridge Needed Banner
        if (uiState.syncMode == SyncMode.BRIDGE_NEEDED && !uiState.bannerDismissed) {
            item {
                GlassCard(
                    accent = true,
                    contentPadding = PaddingValues(14.dp),
                    onClick = onOpenSyncSetup,
                    modifier = Modifier.testTag("bridge_setup_banner"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Setup Bridge Google Sheets",
                            tint = salesColors.kuning,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hubungkan JSON Bridge Google Sheets",
                                style = MaterialTheme.typography.titleMedium,
                                color = salesColors.kuning,
                            )
                            Text(
                                text = "Apps Script Anda masih mode HTML. Ketuk untuk salin 1 blok kode agar CRUD langsung sinkron ke Google Sheet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = salesColors.textSecondary,
                            )
                        }
                        IconButton(onClick = onDismissBanner) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup Info",
                                tint = salesColors.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Month Navigator + Quick Action Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonthNavigatorBar(
                    months = uiState.months,
                    currentBulan = uiState.currentBulan,
                    onSelectMonth = onSelectMonth,
                    onStepOlder = onStepMonthOlder,
                    onStepNewer = onStepMonthNewer,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { onOpenTargetModal(uiState.currentBulan) },
                        border = BorderStroke(1.dp, salesColors.borderGlass),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = salesColors.surfaceCard,
                            contentColor = salesColors.textPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_atur_target"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Atur Target", maxLines = 1)
                    }

                    Button(
                        onClick = { onOpenInputForDate(null) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = salesColors.hijau,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("btn_input_hari_ini"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Input Hari Ini", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        // Loading indicator
        if (uiState.isLoading && db == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = salesColors.hijau)
                }
            }
        } else if (db == null || !db.hasTarget || db.summary == null || db.target == null) {
            // Empty state
            item {
                EmptyTargetCard(
                    bulanLabel = IndonesianFormatter.formatMonthLabel(uiState.currentBulan),
                    onAturTarget = { onOpenTargetModal(uiState.currentBulan) },
                )
            }
        } else {
            // 4 KPI Cards
            item {
                KpiSectionGrid(
                    db = db,
                    isExpandedWidth = isExpandedWidth,
                )
            }

            // Monthly Achievement Calendar Heatmap
            item {
                CalendarHeatmapCard(
                    db = db,
                    onDayClick = { row -> onOpenInputForDate(row.tgl) },
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun EmptyTargetCard(
    bulanLabel: String,
    onAturTarget: () -> Unit,
) {
    val salesColors = LocalSalesColors.current
    GlassCard(
        contentPadding = PaddingValues(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_sheets_sync_1795282610374),
                contentDescription = "Ilustrasi sinkronisasi Google Sheets",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Text(
                text = "Target $bulanLabel Belum Diatur",
                style = MaterialTheme.typography.titleLarge,
                color = salesColors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Atur target bulanan SPD, STD, dan APC terlebih dahulu atau hubungkan JSON bridge Google Sheets Anda untuk memantau pencapaian harian.",
                style = MaterialTheme.typography.bodyMedium,
                color = salesColors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onAturTarget,
                colors = ButtonDefaults.buttonColors(
                    containerColor = salesColors.hijau,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_empty_atur_target"),
            ) {
                Text("Atur Target Bulanan", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun KpiSectionGrid(
    db: MonthDashboard,
    isExpandedWidth: Boolean,
) {
    val s = db.summary ?: return
    val t = db.target ?: return
    val salesColors = LocalSalesColors.current
    val hasData = s.hariTerisi > 0
    val mom = s.mom

    val avgSpdVal = SalesCalculator.calcAvgSpdPerHari(s.mtdSpd, s.hariTerisi, s.avgSpdPerHari)
    val targetSpdHarianVal = SalesCalculator.calcTargetSpdHarian(t.spd, t.hari)
    val targetSpdHarianLine = buildAnnotatedString {
        withStyle(SpanStyle(color = salesColors.textSecondary)) {
            append("Target SPD Harian: ")
        }
        withStyle(
            SpanStyle(
                color = salesColors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFamily,
            )
        ) {
            append(IndonesianFormatter.formatRupiah(targetSpdHarianVal))
        }
    }

    val avgStdVal = SalesCalculator.calcAvgStdPerHari(s.mtdStd, s.hariTerisi)
    val avgStdRounded = avgStdVal.roundToLong()
    val pctAvgStd = SalesCalculator.calcPctAvgStd(avgStdVal, t.std)
    val avgStdRateLabel = if (s.hariTerisi > 0) String.format(Locale.US, "%.1f", avgStdVal) else "0"

    if (isExpandedWidth) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiMetricCard(
                    title = "SPD (Sales Per Day)",
                    mainValue = IndonesianFormatter.formatRupiah(avgSpdVal),
                    subHighlight = "Net Sales ${IndonesianFormatter.formatRupiah(s.mtdSpd)}",
                    extraSubLine = targetSpdHarianLine,
                    pct = s.pctSpd,
                    status = SalesCalculator.getStatusFromPct(s.pctSpd, hasData),
                    hasData = hasData,
                    mom = mom,
                    momDiffPct = mom?.diffPctSpd,
                    bottomLeft = "Target: ${IndonesianFormatter.formatRupiah(t.spd)}",
                    bottomRight = "${s.hariTerisi}/${t.hari} hari",
                    modifier = Modifier.weight(1f),
                )
                KpiMetricCard(
                    title = "STD (Jumlah Struk)",
                    mainValue = "${IndonesianFormatter.formatInt(avgStdRounded)} Struk",
                    subHighlight = "Net Struk ${IndonesianFormatter.formatInt(s.mtdStd)}",
                    pct = pctAvgStd,
                    status = SalesCalculator.getStatusFromPct(pctAvgStd, hasData),
                    hasData = hasData,
                    mom = mom,
                    momDiffPct = mom?.diffPctStd,
                    bottomLeft = "Target: ${IndonesianFormatter.formatInt(t.std)} struk",
                    bottomRight = "Rata2: $avgStdRateLabel/hr",
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiMetricCard(
                    title = "APC (Avg Per Customer)",
                    mainValue = IndonesianFormatter.formatRupiahDec(s.mtdApc),
                    subHighlight = "${IndonesianFormatter.formatShortRupiah(s.mtdApc)} / Target ${IndonesianFormatter.formatShortRupiah(t.apc)}",
                    pct = s.pctApc,
                    status = SalesCalculator.getStatusFromPct(s.pctApc, hasData),
                    hasData = hasData,
                    mom = mom,
                    momDiffPct = mom?.diffPctApc,
                    bottomLeft = "Target: ${IndonesianFormatter.formatRupiah(t.apc.toLong())}",
                    bottomRight = "MTD SPD / MTD STD",
                    modifier = Modifier.weight(1f),
                )
                ProjectionCard(
                    db = db,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiMetricCard(
                title = "SPD (Sales Per Day)",
                mainValue = IndonesianFormatter.formatRupiah(avgSpdVal),
                subHighlight = "Net Sales ${IndonesianFormatter.formatRupiah(s.mtdSpd)}",
                extraSubLine = targetSpdHarianLine,
                pct = s.pctSpd,
                status = SalesCalculator.getStatusFromPct(s.pctSpd, hasData),
                hasData = hasData,
                mom = mom,
                momDiffPct = mom?.diffPctSpd,
                bottomLeft = "Target: ${IndonesianFormatter.formatRupiah(t.spd)}",
                bottomRight = "${s.hariTerisi}/${t.hari} hari",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiMetricCard(
                    title = "STD (Jumlah Struk)",
                    mainValue = "${IndonesianFormatter.formatInt(avgStdRounded)} Struk",
                    subHighlight = "Net Struk ${IndonesianFormatter.formatInt(s.mtdStd)}",
                    pct = pctAvgStd,
                    status = SalesCalculator.getStatusFromPct(pctAvgStd, hasData),
                    hasData = hasData,
                    mom = mom,
                    momDiffPct = mom?.diffPctStd,
                    bottomLeft = "Tgt: ${IndonesianFormatter.formatInt(t.std)} struk",
                    bottomRight = "Rata2: $avgStdRateLabel/hr",
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
                KpiMetricCard(
                    title = "APC",
                    mainValue = IndonesianFormatter.formatShortRupiah(s.mtdApc),
                    subHighlight = "Tgt ${IndonesianFormatter.formatShortRupiah(t.apc)}",
                    pct = s.pctApc,
                    status = SalesCalculator.getStatusFromPct(s.pctApc, hasData),
                    hasData = hasData,
                    mom = mom,
                    momDiffPct = mom?.diffPctApc,
                    bottomLeft = IndonesianFormatter.formatRupiahDec(s.mtdApc),
                    bottomRight = "${String.format(Locale.US, "%.0f", s.pctApc)}%",
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
            }
            ProjectionCard(db = db)
        }
    }
}

@Composable
private fun KpiMetricCard(
    title: String,
    mainValue: String,
    subHighlight: String,
    pct: Double,
    status: DailyStatus,
    hasData: Boolean,
    mom: com.example.model.MomComparison?,
    momDiffPct: Double?,
    bottomLeft: String,
    bottomRight: String,
    extraSubLine: AnnotatedString? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    GlassCard(modifier = modifier.fillMaxWidth()) {
        if (!compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = salesColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                StatusBadge(status = status, pct = pct)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = salesColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                StatusBadge(status = status, pct = pct)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = mainValue,
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = salesColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subHighlight,
            style = MaterialTheme.typography.labelMedium,
            color = salesColors.hijau,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (extraSubLine != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = extraSubLine,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(8.dp))
        MomRow(mom = mom, diffPct = momDiffPct)
        Spacer(Modifier.height(8.dp))
        MetricProgressBar(pct = pct, hasData = hasData)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = bottomLeft,
                style = MaterialTheme.typography.labelSmall,
                color = salesColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = bottomRight,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = salesColors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ProjectionCard(
    db: MonthDashboard,
    modifier: Modifier = Modifier,
) {
    val s = db.summary ?: return
    val t = db.target
    val salesColors = LocalSalesColors.current
    val gapSign = if (s.gapSpd > 0) "+" else ""
    val gapColor = if (s.gapSpd >= 0) salesColors.hijau else salesColors.merah
    val pctTargetToDateStr = SalesCalculator.formatPctTargetToDate(
        targetSpdToDate = s.targetSpdToDate,
        targetSpdBulan = t?.spd ?: 0L,
    )

    GlassCard(
        accent = true,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PROYEKSI & KEBUTUHAN SISA",
                style = MaterialTheme.typography.labelMedium,
                color = salesColors.textSecondary,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(salesColors.kosongBg)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "Sisa ${s.hariTersisa} hr",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = salesColors.textPrimary,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProjectionSubTile(
                label = "Target s/d Hari Ini",
                value = "${IndonesianFormatter.formatShortRupiah(s.targetSpdToDate)} / $pctTargetToDateStr",
                valueColor = salesColors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            ProjectionSubTile(
                label = "Gap s/d Hari Ini",
                value = "$gapSign${IndonesianFormatter.formatShortRupiah(s.gapSpd)}",
                valueColor = gapColor,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProjectionSubTile(
                label = "Butuh / Hari (Sisa)",
                value = "${IndonesianFormatter.formatShortRupiah(s.needSpdPerHari)} (${s.needStdPerHari} STD)",
                valueColor = salesColors.kuning,
                modifier = Modifier.weight(1f),
            )
            ProjectionSubTile(
                label = "Proyeksi Akhir Bulan",
                value = IndonesianFormatter.formatShortRupiah(s.proyeksiSpd),
                valueColor = salesColors.hijau,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ProjectionSubTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(salesColors.surfaceInput.copy(alpha = 0.72f))
            .border(1.dp, salesColors.borderGlass, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = salesColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CalendarHeatmapCard(
    db: MonthDashboard,
    onDayClick: (DailySalesRow) -> Unit,
) {
    val salesColors = LocalSalesColors.current
    val daily = db.daily
    if (daily.isEmpty()) return

    val firstParts = daily.first().tgl.split("-")
    val year = firstParts.getOrNull(0)?.toIntOrNull() ?: 2026
    val month = firstParts.getOrNull(1)?.toIntOrNull() ?: 1
    val offset = (IndonesianFormatter.getMondayBasedDayOfWeek(year, month, 1) - 1).coerceIn(0, 6)

    val cells: List<DailySalesRow?> = buildList {
        repeat(offset) { add(null) }
        addAll(daily)
        while (size % 7 != 0) add(null)
    }
    val weeks = cells.chunked(7)

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Kalender Pencapaian Harian",
            style = MaterialTheme.typography.titleMedium,
            color = salesColors.textPrimary,
        )
        Text(
            text = "Ketuk tanggal untuk input, ubah, atau hapus data aktual",
            style = MaterialTheme.typography.bodyMedium,
            color = salesColors.textSecondary,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LegendDot(salesColors.hijau, "≥100%")
            LegendDot(salesColors.kuning, "80-99.9%")
            LegendDot(salesColors.merah, "<80%")
            LegendDot(salesColors.kosong, "Kosong")
        }
        Spacer(Modifier.height(12.dp))

        // Weekday headers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = salesColors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            weeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    week.forEach { row ->
                        if (row == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.95f)
                            )
                        } else {
                            CalendarDayCell(
                                row = row,
                                isToday = row.tgl == db.today,
                                onClick = { onDayClick(row) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    row: DailySalesRow,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val (bgColor, fgColor, borderColor) = when (row.status) {
        DailyStatus.HIJAU -> Triple(salesColors.hijauBg, salesColors.hijau, salesColors.hijau.copy(alpha = 0.45f))
        DailyStatus.KUNING -> Triple(salesColors.kuningBg, salesColors.kuning, salesColors.kuning.copy(alpha = 0.45f))
        DailyStatus.MERAH -> Triple(salesColors.merahBg, salesColors.merah, salesColors.merah.copy(alpha = 0.45f))
        DailyStatus.KOSONG -> Triple(salesColors.kosongBg, salesColors.textSecondary, salesColors.borderGlass)
    }
    val finalBorder = if (isToday) salesColors.hijau else borderColor

    Column(
        modifier = modifier
            .aspectRatio(0.92f)
            .testTag("cal_cell_${row.tgl}")
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(
                width = if (isToday) 1.5.dp else 1.dp,
                color = finalBorder,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = row.tanggal.toString(),
                fontSize = 11.sp,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = if (isToday) salesColors.hijau else salesColors.textPrimary,
            )
            if (isToday) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(salesColors.hijau)
                )
            }
        }

        Text(
            text = if (row.filled) IndonesianFormatter.formatShortCal(row.spd) else "-",
            fontSize = 9.sp,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}
