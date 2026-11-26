package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MonthlyTargetEntity
import com.example.data.remote.GasBridgeCodeProvider
import com.example.model.SyncMode
import com.example.ui.components.GlassCard
import com.example.ui.components.salesTextFieldColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSalesColors
import com.example.ui.viewmodel.SalesUiState
import com.example.util.IndonesianFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsSyncScreen(
    uiState: SalesUiState,
    onOpenTargetModal: (String?) -> Unit,
    onDeleteTarget: (String) -> Unit,
    onSaveUrlAndTest: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val salesColors = LocalSalesColors.current
    val clipboard = LocalClipboardManager.current
    var editableUrl by remember(uiState.scriptUrl) { mutableStateOf(uiState.scriptUrl) }
    var showCodeSnippet by remember { mutableStateOf(uiState.syncMode == SyncMode.BRIDGE_NEEDED) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Google Sheets Connection Card
        item {
            GlassCard(
                accent = uiState.syncMode == SyncMode.SHEETS_CONNECTED,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Database Google Sheets",
                            style = MaterialTheme.typography.titleLarge,
                            color = salesColors.textPrimary,
                        )
                        val statusLabel = when (uiState.syncMode) {
                            SyncMode.CHECKING -> "Memeriksa koneksi Apps Script..."
                            SyncMode.SHEETS_CONNECTED -> "Terhubung real-time ke Google Sheets (tanpa auto-sync)"
                            SyncMode.BRIDGE_NEEDED -> "Perlu aktifkan JSON bridge di Code.gs untuk CRUD real-time"
                            SyncMode.OFFLINE_ERROR -> "Gagal terhubung ke Google Sheets"
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when (uiState.syncMode) {
                                SyncMode.SHEETS_CONNECTED -> salesColors.hijau
                                SyncMode.BRIDGE_NEEDED -> salesColors.kuning
                                SyncMode.OFFLINE_ERROR -> salesColors.merah
                                SyncMode.CHECKING -> salesColors.textSecondary
                            },
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = if (uiState.syncMode == SyncMode.SHEETS_CONNECTED) salesColors.hijau else salesColors.textSecondary,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Image(
                    painter = painterResource(id = R.drawable.img_sheets_sync_1795282610374),
                    contentDescription = "Integrasi Google Sheets Apps Script",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = editableUrl,
                    onValueChange = { editableUrl = it },
                    label = { Text("URL Web App Google Apps Script (/exec)") },
                    singleLine = false,
                    maxLines = 3,
                    colors = salesTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_gas_url"),
                )

                if (uiState.lastSyncMillis > 0L) {
                    Spacer(Modifier.height(6.dp))
                    val formattedTime = remember(uiState.lastSyncMillis) {
                        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
                            .format(Date(uiState.lastSyncMillis))
                    }
                    Text(
                        text = "Sinkronisasi terakhir: $formattedTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = salesColors.textSecondary,
                    )
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = { onSaveUrlAndTest(editableUrl) },
                    enabled = !uiState.isLoading && !uiState.isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = salesColors.hijau,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_test_sync"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Muat Ulang & Uji Koneksi Sheets", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // Apps Script Code.gs Bridge Setup Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            tint = salesColors.kuning,
                        )
                        Column {
                            Text(
                                text = "Kode Bridge Google Apps Script",
                                style = MaterialTheme.typography.titleMedium,
                                color = salesColors.textPrimary,
                            )
                            Text(
                                text = "Pasang di Code.gs agar APK CRUD langsung ke Sheet",
                                style = MaterialTheme.typography.labelMedium,
                                color = salesColors.textSecondary,
                            )
                        }
                    }
                    IconButton(
                        onClick = { showCodeSnippet = !showCodeSnippet },
                        modifier = Modifier.testTag("btn_toggle_bridge_code"),
                    ) {
                        Icon(
                            imageVector = if (showCodeSnippet) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Buka/Tutup Kode Bridge",
                            tint = salesColors.textPrimary,
                        )
                    }
                }

                AnimatedVisibility(visible = showCodeSnippet) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "1. Buka project Apps Script Anda → file Code.gs\n2. Ganti doGet(e) & tambahkan doPost(e) di bawah ini (fungsi lama Anda tetap dipakai!)\n3. Klik Deploy → Manage deployments → Edit → New version → Deploy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = salesColors.textSecondary,
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(salesColors.surfaceInput)
                                .border(1.dp, salesColors.borderGlass, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                        ) {
                            Text(
                                text = GasBridgeCodeProvider.BRIDGE_SNIPPET,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = salesColors.hijau,
                            )
                        }

                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(GasBridgeCodeProvider.BRIDGE_SNIPPET))
                                onShowMessage("Kode bridge Code.gs berhasil disalin!")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = salesColors.kuning,
                                contentColor = MaterialTheme.colorScheme.background,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_copy_bridge_code"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Salin Kode Code.gs", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Monthly Targets CRUD Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Daftar Target Bulanan",
                        style = MaterialTheme.typography.titleMedium,
                        color = salesColors.textPrimary,
                    )
                    Text(
                        text = "Tambah, ubah, atau hapus target per bulan",
                        style = MaterialTheme.typography.labelMedium,
                        color = salesColors.textSecondary,
                    )
                }
                Button(
                    onClick = { onOpenTargetModal(null) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = salesColors.hijau,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_add_target"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (uiState.allTargets.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Belum ada target bulanan tersimpan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = salesColors.textSecondary,
                    )
                }
            }
        } else {
            items(uiState.allTargets, key = { it.bulan }) { target ->
                MonthlyTargetCard(
                    target = target,
                    onEdit = { onOpenTargetModal(target.bulan) },
                    onDelete = { onDeleteTarget(target.bulan) },
                )
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun MonthlyTargetCard(
    target: MonthlyTargetEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val salesColors = LocalSalesColors.current
    GlassCard(
        contentPadding = PaddingValues(14.dp),
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("target_card_${target.bulan}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = IndonesianFormatter.formatMonthLabel(target.bulan),
                    style = MaterialTheme.typography.titleMedium,
                    color = salesColors.textPrimary,
                )
                Text(
                    text = "Real-time Google Sheets",
                    style = MaterialTheme.typography.labelSmall,
                    color = salesColors.hijau,
                )
            }
            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_target_${target.bulan}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Ubah Target ${target.bulan}",
                        tint = salesColors.hijau,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_target_${target.bulan}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Hapus Target ${target.bulan}",
                        tint = salesColors.merah,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Target SPD", style = MaterialTheme.typography.labelSmall, color = salesColors.textSecondary)
                Text(
                    text = IndonesianFormatter.formatShortRupiah(target.targetSpd),
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFamily,
                    color = salesColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(modifier = Modifier.weight(0.8f)) {
                Text("Target STD", style = MaterialTheme.typography.labelSmall, color = salesColors.textSecondary)
                Text(
                    text = "${IndonesianFormatter.formatInt(target.targetStd)} stk",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFamily,
                    color = salesColors.textPrimary,
                    maxLines = 1,
                )
            }
            Column(modifier = Modifier.weight(0.9f)) {
                Text("Target APC", style = MaterialTheme.typography.labelSmall, color = salesColors.textSecondary)
                Text(
                    text = IndonesianFormatter.formatShortRupiah(target.targetApc),
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFamily,
                    color = salesColors.hijau,
                    maxLines = 1,
                )
            }
        }
    }
}
