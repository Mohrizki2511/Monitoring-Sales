package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DailySalesRow
import com.example.model.SortDirection
import com.example.model.StatusFilter
import com.example.ui.components.GlassCard
import com.example.ui.components.MonthNavigatorBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.salesTextFieldColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSalesColors
import com.example.ui.viewmodel.SalesUiState
import com.example.util.IndonesianFormatter
import java.util.Locale

@Composable
fun DailyRecordsScreen(
    uiState: SalesUiState,
    onSelectMonth: (String) -> Unit,
    onStepMonthOlder: () -> Unit,
    onStepMonthNewer: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (StatusFilter) -> Unit,
    onToggleSort: () -> Unit,
    onEditRow: (DailySalesRow) -> Unit,
    onDeleteRow: (DailySalesRow) -> Unit,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val rows = uiState.filteredDailyRows

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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

        item {
            GlassCard(
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rincian Pencapaian Harian",
                            style = MaterialTheme.typography.titleMedium,
                            color = salesColors.textPrimary,
                        )
                        Text(
                            text = "Menampilkan ${rows.size} dari ${uiState.dashboard?.daily?.size ?: 0} hari",
                            style = MaterialTheme.typography.labelMedium,
                            color = salesColors.textSecondary,
                        )
                    }
                    OutlinedButton(
                        onClick = onToggleSort,
                        border = BorderStroke(1.dp, salesColors.borderGlass),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("btn_toggle_sort"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Urutkan Tanggal",
                            tint = salesColors.hijau,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = uiState.sortDirection.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = salesColors.textPrimary,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = uiState.searchKeyword,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari tanggal atau hari (mis. Sen, 15)...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Cari",
                            tint = salesColors.textSecondary,
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchKeyword.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Hapus Pencarian",
                                    tint = salesColors.textSecondary,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = salesTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_daily_input"),
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusFilter.entries.forEach { filter ->
                        val selected = uiState.statusFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = salesColors.hijauBg,
                                selectedLabelColor = salesColors.hijau,
                                containerColor = salesColors.surfaceInput,
                                labelColor = salesColors.textSecondary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = salesColors.borderGlass,
                                selectedBorderColor = salesColors.borderAccent,
                            ),
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        if (rows.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tidak Ada Data yang Cocok",
                        style = MaterialTheme.typography.titleMedium,
                        color = salesColors.textPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (uiState.dashboard?.hasTarget != true) {
                            "Atur target bulanan terlebih dahulu di tab Ringkasan atau Target & Sync."
                        } else {
                            "Coba ubah kata kunci pencarian atau pilih filter status 'Semua'."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = salesColors.textSecondary,
                    )
                }
            }
        } else {
            items(rows, key = { it.tgl }) { row ->
                DailyRecordCard(
                    row = row,
                    isToday = row.tgl == uiState.dashboard?.today,
                    onEdit = { onEditRow(row) },
                    onDelete = { onDeleteRow(row) },
                )
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun DailyRecordCard(
    row: DailySalesRow,
    isToday: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val salesColors = LocalSalesColors.current
    GlassCard(
        accent = isToday,
        contentPadding = PaddingValues(14.dp),
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_card_${row.tgl}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${row.tglLabel} • ${row.hari}",
                        style = MaterialTheme.typography.titleMedium,
                        color = salesColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isToday) {
                        Text(
                            text = "HARI INI",
                            style = MaterialTheme.typography.labelSmall,
                            color = salesColors.hijau,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                StatusBadge(status = row.status, pct = row.pctSpd)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_row_${row.tgl}"),
                ) {
                    Icon(
                        imageVector = if (row.filled) Icons.Default.Edit else Icons.Default.Add,
                        contentDescription = if (row.filled) "Edit ${row.tgl}" else "Input ${row.tgl}",
                        tint = salesColors.hijau,
                    )
                }
                if (row.filled) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_row_${row.tgl}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Hapus ${row.tgl}",
                            tint = salesColors.merah,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricTripletTile(
                label = "SPD",
                actual = if (row.filled) IndonesianFormatter.formatShortRupiah(row.spd) else "-",
                target = "Tgt ${IndonesianFormatter.formatShortRupiah(row.targetSpd)}",
                pct = row.pctSpd,
                modifier = Modifier.weight(1.15f),
            )
            MetricTripletTile(
                label = "STD",
                actual = if (row.filled && row.std != null) "${IndonesianFormatter.formatInt(row.std)} stk" else "-",
                target = "Tgt ${IndonesianFormatter.formatInt(row.targetStd)}",
                pct = row.pctStd,
                modifier = Modifier.weight(0.95f),
            )
            MetricTripletTile(
                label = "APC",
                actual = if (row.filled) IndonesianFormatter.formatShortRupiah(row.apc) else "-",
                target = "Tgt ${IndonesianFormatter.formatShortRupiah(row.targetApc)}",
                pct = row.pctApc,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricTripletTile(
    label: String,
    actual: String,
    target: String,
    pct: Double?,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val pctColor = when {
        pct == null -> salesColors.textMuted
        pct >= 100.0 -> salesColors.hijau
        pct >= 80.0 -> salesColors.kuning
        else -> salesColors.merah
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = salesColors.textSecondary,
            )
            Text(
                text = pct?.let { String.format(Locale.US, "%.0f%%", it) } ?: "-",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = pctColor,
            )
        }
        Text(
            text = actual,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = salesColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = target,
            style = MaterialTheme.typography.labelSmall,
            color = salesColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
