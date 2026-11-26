package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChartMetric
import com.example.model.ChartMode
import com.example.ui.components.ActualVsTargetLineChart
import com.example.ui.components.DayOfWeekBarChart
import com.example.ui.components.GlassCard
import com.example.ui.components.LegendDot
import com.example.ui.components.MonthNavigatorBar
import com.example.ui.theme.LocalSalesColors
import com.example.ui.viewmodel.SalesUiState

@Composable
fun ChartsScreen(
    uiState: SalesUiState,
    onSelectMonth: (String) -> Unit,
    onStepMonthOlder: () -> Unit,
    onStepMonthNewer: () -> Unit,
    onSelectMetric: (ChartMetric) -> Unit,
    onSelectMode: (ChartMode) -> Unit,
    onToggleTargetLine: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val db = uiState.dashboard

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            MonthNavigatorBar(
                months = uiState.months,
                currentBulan = uiState.currentBulan,
                onSelectMonth = onSelectMonth,
                onStepOlder = onStepMonthOlder,
                onStepNewer = onStepMonthNewer,
            )
        }

        if (db == null || !db.hasTarget) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Grafik Belum Tersedia",
                        style = MaterialTheme.typography.titleMedium,
                        color = salesColors.textPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Atur target bulanan terlebih dahulu untuk menampilkan tren Aktual vs Target.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = salesColors.textSecondary,
                    )
                }
            }
        } else {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Grafik Aktual vs Target",
                        style = MaterialTheme.typography.titleMedium,
                        color = salesColors.textPrimary,
                    )
                    Text(
                        text = "Sentuh atau geser grafik untuk melihat rincian per tanggal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = salesColors.textSecondary,
                    )
                    Spacer(Modifier.height(12.dp))

                    // Metric Segmented Row + Mode Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SegmentedSelector(
                            options = ChartMetric.entries,
                            selected = uiState.chartMetric,
                            labelFor = { it.label },
                            onSelect = onSelectMetric,
                            modifier = Modifier.weight(1.2f),
                        )

                        if (uiState.chartMetric != ChartMetric.APC) {
                            SegmentedSelector(
                                options = ChartMode.entries,
                                selected = uiState.chartMode,
                                labelFor = { it.label },
                                onSelect = onSelectMode,
                                modifier = Modifier.weight(1.3f),
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            LegendDot(salesColors.hijau, "Aktual")
                            if (uiState.showTargetLine) {
                                LegendDot(salesColors.kuning, "Target")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Garis Target",
                                style = MaterialTheme.typography.labelMedium,
                                color = salesColors.textSecondary,
                            )
                            Switch(
                                checked = uiState.showTargetLine,
                                onCheckedChange = onToggleTargetLine,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = salesColors.hijau,
                                    uncheckedThumbColor = salesColors.textSecondary,
                                    uncheckedTrackColor = salesColors.surfaceInput,
                                ),
                                modifier = Modifier.testTag("switch_target_line"),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    ActualVsTargetLineChart(
                        daily = db.daily,
                        metric = uiState.chartMetric,
                        mode = uiState.chartMode,
                        showTargetLine = uiState.showTargetLine,
                    )
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Total Akumulasi SPD per Hari",
                        style = MaterialTheme.typography.titleMedium,
                        color = salesColors.textPrimary,
                    )
                    Text(
                        text = "Urutan hari penghasil SPD terbanyak dalam satu bulan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = salesColors.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LegendDot(salesColors.hijau, "Top 2 Hari Tertinggi")
                        LegendDot(salesColors.kosong, "Hari Lainnya")
                    }
                    Spacer(Modifier.height(14.dp))
                    DayOfWeekBarChart(items = uiState.dayOfWeekStats)
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun <T> SegmentedSelector(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(salesColors.surfaceInput)
            .border(BorderStroke(1.dp, salesColors.borderGlass), RoundedCornerShape(10.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { item ->
            val isSelected = item == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .testTag("seg_${labelFor(item).lowercase()}")
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) salesColors.hijau else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelFor(item),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else salesColors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
