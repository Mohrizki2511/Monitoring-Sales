package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChartMetric
import com.example.model.ChartMode
import com.example.model.DailySalesRow
import com.example.model.DayOfWeekAccumulation
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSalesColors
import com.example.util.IndonesianFormatter
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ActualVsTargetLineChart(
    daily: List<DailySalesRow>,
    metric: ChartMetric,
    mode: ChartMode,
    showTargetLine: Boolean,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val textMeasurer = rememberTextMeasurer()
    var selectedIdx by remember(daily, metric, mode) { mutableStateOf<Int?>(null) }

    val isCumulative = mode == ChartMode.KUMULATIF && metric != ChartMetric.APC

    val points = remember(daily, metric, mode) {
        var cumActual = 0.0
        var cumTarget = 0.0
        daily.map { row ->
            val actVal: Double? = when (metric) {
                ChartMetric.SPD -> if (row.filled) row.spd?.toDouble() else null
                ChartMetric.STD -> if (row.filled) row.std?.toDouble() else null
                ChartMetric.APC -> if (row.filled) row.apc else null
            }
            val tgtVal: Double = when (metric) {
                ChartMetric.SPD -> row.targetSpd.toDouble()
                ChartMetric.STD -> row.targetStd.toDouble()
                ChartMetric.APC -> row.targetApc
            }
            if (isCumulative) {
                cumTarget += tgtVal
                if (actVal != null) {
                    cumActual += actVal
                    Triple(row, cumActual, cumTarget)
                } else {
                    Triple(row, null, cumTarget)
                }
            } else {
                Triple(row, actVal, tgtVal)
            }
        }
    }

    val maxValue = remember(points, showTargetLine) {
        var m = 1.0
        for ((_, act, tgt) in points) {
            if (act != null && act > m) m = act
            if (showTargetLine && tgt > m) m = tgt
        }
        m * 1.15
    }

    Column(modifier = modifier.fillMaxWidth()) {
        val selectedPoint = selectedIdx?.let { points.getOrNull(it) }
        if (selectedPoint != null) {
            val (row, actVal, tgtVal) = selectedPoint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(salesColors.surfaceInput)
                    .border(1.dp, salesColors.borderAccent, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "${row.tglLabel} (${row.hari})",
                        style = MaterialTheme.typography.labelMedium,
                        color = salesColors.textPrimary,
                    )
                    Text(
                        text = if (actVal != null) {
                            "Aktual: ${formatChartTooltipValue(metric, actVal)}"
                        } else {
                            "Aktual: Belum diisi"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = salesColors.hijau,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Target: ${formatChartTooltipValue(metric, tgtVal)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = salesColors.kuning,
                    )
                    if (actVal != null && tgtVal > 0) {
                        val pct = (actVal / tgtVal) * 100.0
                        Text(
                            text = String.format("%.1f%%", pct),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (pct >= 100.0) salesColors.hijau else if (pct >= 80.0) salesColors.kuning else salesColors.merah,
                        )
                    }
                }
            }
        }

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Belum ada data grafik untuk bulan ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = salesColors.textSecondary,
                )
            }
        } else {
            val axisTextStyle = TextStyle(
                color = salesColors.textSecondary,
                fontSize = 10.sp,
                fontFamily = JetBrainsMonoFamily,
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val leftPad = 54.dp.toPx()
                            val rightPad = 12.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val relX = ((offset.x - leftPad) / chartW).coerceIn(0f, 1f)
                            val idx = (relX * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                            selectedIdx = idx
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val leftPad = 54.dp.toPx()
                            val rightPad = 12.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val relX = ((change.position.x - leftPad) / chartW).coerceIn(0f, 1f)
                            val idx = (relX * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                            selectedIdx = idx
                        }
                    }
            ) {
                val leftPad = 54.dp.toPx()
                val rightPad = 12.dp.toPx()
                val topPad = 12.dp.toPx()
                val bottomPad = 24.dp.toPx()

                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                val gridSteps = 4
                for (g in 0..gridSteps) {
                    val ratio = g.toFloat() / gridSteps
                    val y = topPad + chartH - (ratio * chartH)
                    drawLine(
                        color = Color.White.copy(alpha = 0.07f),
                        start = Offset(leftPad, y),
                        end = Offset(size.width - rightPad, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                    val tickVal = maxValue * ratio
                    val tickStr = if (metric == ChartMetric.STD) {
                        IndonesianFormatter.formatInt(tickVal.toLong())
                    } else {
                        IndonesianFormatter.formatShortCal(tickVal.toLong())
                    }
                    drawAxisLabel(textMeasurer, tickStr, axisTextStyle, Offset(0f, y - 7.dp.toPx()))
                }

                fun xForIndex(i: Int): Float {
                    return if (points.size <= 1) leftPad + chartW / 2f
                    else leftPad + (i.toFloat() / (points.size - 1)) * chartW
                }

                fun yForValue(v: Double): Float {
                    val norm = (v / maxValue).toFloat().coerceIn(0f, 1f)
                    return topPad + chartH - (norm * chartH)
                }

                // Target line (dashed amber)
                if (showTargetLine) {
                    val targetPath = Path()
                    points.forEachIndexed { idx, (_, _, tgt) ->
                        val x = xForIndex(idx)
                        val y = yForValue(tgt)
                        if (idx == 0) targetPath.moveTo(x, y) else targetPath.lineTo(x, y)
                    }
                    drawPath(
                        path = targetPath,
                        color = salesColors.kuning,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                            cap = StrokeCap.Round,
                        ),
                    )
                }

                // Actual segmented line + gradient fill (skip nulls cleanly like spanGaps = false)
                var segmentPoints = mutableListOf<Offset>()
                fun flushSegment() {
                    if (segmentPoints.isEmpty()) return
                    if (segmentPoints.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(segmentPoints.first().x, segmentPoints.first().y)
                            for (k in 1 until segmentPoints.size) {
                                lineTo(segmentPoints[k].x, segmentPoints[k].y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(segmentPoints.last().x, topPad + chartH)
                            lineTo(segmentPoints.first().x, topPad + chartH)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    salesColors.hijau.copy(alpha = 0.25f),
                                    salesColors.hijau.copy(alpha = 0.01f),
                                ),
                                startY = topPad,
                                endY = topPad + chartH,
                            ),
                        )
                        drawPath(
                            path = linePath,
                            color = salesColors.hijau,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                    for (pt in segmentPoints) {
                        drawCircle(
                            color = salesColors.hijau,
                            radius = 3.2.dp.toPx(),
                            center = pt,
                        )
                    }
                    segmentPoints = mutableListOf()
                }

                points.forEachIndexed { idx, (_, act, _) ->
                    if (act != null) {
                        segmentPoints.add(Offset(xForIndex(idx), yForValue(act)))
                    } else {
                        flushSegment()
                    }
                }
                flushSegment()

                // X-axis date ticks (every ~5 days)
                val step = max(1, points.size / 6)
                points.forEachIndexed { idx, (row, _, _) ->
                    if (idx == 0 || idx == points.lastIndex || idx % step == 0) {
                        val label = if (row.tanggal < 10) "0${row.tanggal}" else "${row.tanggal}"
                        drawAxisLabel(
                            textMeasurer,
                            label,
                            axisTextStyle,
                            Offset(xForIndex(idx) - 8.dp.toPx(), topPad + chartH + 6.dp.toPx()),
                        )
                    }
                }

                // Active scrubber highlight
                selectedIdx?.let { sIdx ->
                    val x = xForIndex(sIdx)
                    drawLine(
                        color = salesColors.hijau.copy(alpha = 0.45f),
                        start = Offset(x, topPad),
                        end = Offset(x, topPad + chartH),
                        strokeWidth = 1.2.dp.toPx(),
                    )
                    points[sIdx].second?.let { act ->
                        drawCircle(
                            color = Color.White,
                            radius = 5.5.dp.toPx(),
                            center = Offset(x, yForValue(act)),
                        )
                        drawCircle(
                            color = salesColors.hijau,
                            radius = 3.8.dp.toPx(),
                            center = Offset(x, yForValue(act)),
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAxisLabel(
    textMeasurer: TextMeasurer,
    text: String,
    style: TextStyle,
    topLeft: Offset,
) {
    val result = textMeasurer.measure(text = text, style = style)
    drawText(textLayoutResult = result, topLeft = topLeft)
}

private fun formatChartTooltipValue(metric: ChartMetric, value: Double): String = when (metric) {
    ChartMetric.SPD -> IndonesianFormatter.formatRupiah(value.toLong())
    ChartMetric.STD -> "${IndonesianFormatter.formatInt(value.toLong())} struk"
    ChartMetric.APC -> IndonesianFormatter.formatRupiahDec(value)
}

@Composable
fun DayOfWeekBarChart(
    items: List<DayOfWeekAccumulation>,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val maxSpd = remember(items) { (items.maxOfOrNull { it.totalSpd } ?: 1L).coerceAtLeast(1L) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items.forEach { item ->
            val ratio = (item.totalSpd.toDouble() / maxSpd.toDouble()).toFloat().coerceIn(0f, 1f)
            val barColor = if (item.isTop2) salesColors.hijau else salesColors.mutedSlateOrDefault()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = item.fullName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (item.isTop2) salesColors.textPrimary else salesColors.textSecondary,
                    fontWeight = if (item.isTop2) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.width(64.dp),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                ) {
                    if (item.totalSpd > 0L) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceAtLeast(0.04f))
                                .height(14.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            barColor.copy(alpha = 0.65f),
                                            barColor,
                                        )
                                    )
                                )
                        )
                    }
                }

                Text(
                    text = IndonesianFormatter.formatBarValue(item.totalSpd),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = if (item.isTop2) salesColors.hijau else salesColors.textSecondary,
                    modifier = Modifier.width(62.dp),
                )
            }
        }
    }
}

private fun com.example.ui.theme.SalesSemanticColors.mutedSlateOrDefault(): Color =
    this.kosong.copy(alpha = 0.78f)
