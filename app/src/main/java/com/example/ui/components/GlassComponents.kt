package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DailyStatus
import com.example.model.MomComparison
import com.example.model.MonthItem
import com.example.model.SyncMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSalesColors
import java.util.Locale

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val salesColors = LocalSalesColors.current
    val borderColor = if (accent) salesColors.borderAccent else salesColors.borderGlass
    val bgBrush = if (accent) {
        Brush.linearGradient(
            colors = listOf(
                salesColors.hijau.copy(alpha = 0.10f),
                salesColors.surfaceCard,
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                salesColors.surfaceCardElevated.copy(alpha = 0.85f),
                salesColors.surfaceCard,
            )
        )
    }

    val shape = MaterialTheme.shapes.large
    Surface(
        modifier = modifier
            .clip(shape)
            .background(brush = bgBrush, shape = shape)
            .border(BorderStroke(1.dp, borderColor), shape = shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        color = Color.Transparent,
        shape = shape,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun StatusBadge(
    status: DailyStatus,
    pct: Double?,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val (bg, fg, label) = when (status) {
        DailyStatus.HIJAU -> Triple(
            salesColors.hijauBg,
            salesColors.hijau,
            "${pct?.let { String.format(Locale.US, "%.1f%% ", it) } ?: ""}Tercapai"
        )
        DailyStatus.KUNING -> Triple(
            salesColors.kuningBg,
            salesColors.kuning,
            "${pct?.let { String.format(Locale.US, "%.1f%% ", it) } ?: ""}Hampir"
        )
        DailyStatus.MERAH -> Triple(
            salesColors.merahBg,
            salesColors.merah,
            "${pct?.let { String.format(Locale.US, "%.1f%% ", it) } ?: ""}Kurang"
        )
        DailyStatus.KOSONG -> Triple(
            salesColors.kosongBg,
            salesColors.textSecondary,
            "Kosong"
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFamily,
            maxLines = 1,
        )
    }
}

@Composable
fun MomRow(
    mom: MomComparison?,
    diffPct: Double?,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val hasValid = mom != null && mom.hasPrev && diffPct != null

    val labelText = if (hasValid && mom != null) {
        val dayPad = if (mom.cutoffDay < 10) "0${mom.cutoffDay}" else "${mom.cutoffDay}"
        "MoM (s/d tgl $dayPad ${mom.prevBulanLabel ?: ""})"
    } else {
        "vs ${mom?.prevBulanLabel ?: "bulan lalu"}"
    }

    val (pillBg, pillFg, pillText) = when {
        !hasValid || diffPct == null -> Triple(salesColors.kosongBg, salesColors.textSecondary, "N/A")
        diffPct > 0.0 -> Triple(
            salesColors.hijauBg,
            salesColors.hijau,
            "▲ +${String.format(Locale.US, "%.1f", diffPct)}%"
        )
        diffPct < 0.0 -> Triple(
            salesColors.merahBg,
            salesColors.merah,
            "▼ ${String.format(Locale.US, "%.1f", diffPct)}%"
        )
        else -> Triple(salesColors.kosongBg, salesColors.textSecondary, "→ 0.0%")
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelSmall,
            color = salesColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(pillBg)
                .border(1.dp, pillFg.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = pillText,
                color = pillFg,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SyncStatusChip(
    syncMode: SyncMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val (bg, fg, icon, text) = when (syncMode) {
        SyncMode.CHECKING -> Quad(
            salesColors.kosongBg,
            salesColors.textSecondary,
            Icons.Default.CloudSync,
            "Sync..."
        )
        SyncMode.SHEETS_CONNECTED -> Quad(
            salesColors.hijauBg,
            salesColors.hijau,
            Icons.Default.CloudDone,
            "Sheets"
        )
        SyncMode.BRIDGE_NEEDED -> Quad(
            salesColors.kuningBg,
            salesColors.kuning,
            Icons.Default.CloudSync,
            "Setup API"
        )
        SyncMode.OFFLINE_ERROR -> Quad(
            salesColors.merahBg,
            salesColors.merah,
            Icons.Default.CloudOff,
            "Lokal"
        )
    }

    Surface(
        modifier = modifier
            .testTag("sync_status_chip")
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Status Sinkronisasi: $text",
                tint = fg,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = text,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun MonthNavigatorBar(
    months: List<MonthItem>,
    currentBulan: String,
    onSelectMonth: (String) -> Unit,
    onStepOlder: () -> Unit,
    onStepNewer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    var dropdownExpanded by remember { mutableStateOf(false) }

    val currentIdx = months.indexOfFirst { it.bulan == currentBulan }
    val canGoNewer = currentIdx > 0
    val canGoOlder = currentIdx != -1 && currentIdx < months.lastIndex
    val activeLabel = months.getOrNull(currentIdx)?.bulanLabel ?: "Pilih Bulan"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(salesColors.surfaceCard)
            .border(1.dp, salesColors.borderGlass, RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onStepOlder,
            enabled = canGoOlder,
            modifier = Modifier.testTag("btn_prev_month"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Bulan Sebelumnya",
                tint = if (canGoOlder) salesColors.textPrimary else salesColors.textMuted,
            )
        }

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .testTag("month_dropdown_trigger")
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = months.isNotEmpty()) { dropdownExpanded = true }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = activeLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = salesColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Daftar Bulan",
                    tint = salesColors.hijau,
                )
            }

            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                containerColor = salesColors.surfaceCardElevated,
            ) {
                months.forEach { m ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = m.bulanLabel,
                                color = if (m.bulan == currentBulan) salesColors.hijau else salesColors.textPrimary,
                                fontWeight = if (m.bulan == currentBulan) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                        onClick = {
                            dropdownExpanded = false
                            onSelectMonth(m.bulan)
                        },
                    )
                }
            }
        }

        IconButton(
            onClick = onStepNewer,
            enabled = canGoNewer,
            modifier = Modifier.testTag("btn_next_month"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Bulan Berikutnya",
                tint = if (canGoNewer) salesColors.textPrimary else salesColors.textMuted,
            )
        }
    }
}

@Composable
fun MetricProgressBar(
    pct: Double,
    hasData: Boolean,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val fillColor = when {
        !hasData -> salesColors.kosong
        pct >= 100.0 -> salesColors.hijau
        pct >= 80.0 -> salesColors.kuning
        else -> salesColors.merah
    }
    val fraction = (pct / 100.0).toFloat().coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.08f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(fillColor)
        )
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    val salesColors = LocalSalesColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = salesColors.textSecondary,
        )
    }
}
