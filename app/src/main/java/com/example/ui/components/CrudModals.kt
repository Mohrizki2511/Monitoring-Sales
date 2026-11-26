package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSalesColors
import com.example.ui.viewmodel.DailyInputModalState
import com.example.ui.viewmodel.TargetModalState
import com.example.util.IndonesianFormatter
import com.example.util.SalesCalculator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class IndonesianThousandsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val num = raw.toLongOrNull() ?: return TransformedText(text, OffsetMapping.Identity)
        val formatted = IndonesianFormatter.formatInt(num)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                if (offset >= raw.length) return formatted.length
                var digitsSeen = 0
                for (i in formatted.indices) {
                    if (formatted[i].isDigit()) {
                        digitsSeen++
                        if (digitsSeen == offset) return i + 1
                    }
                }
                return formatted.length
            }

            override fun transformedToOriginal(offset: Int): Int {
                var digitsBefore = 0
                for (i in 0 until offset.coerceAtMost(formatted.length)) {
                    if (formatted[i].isDigit()) digitsBefore++
                }
                return digitsBefore.coerceIn(0, raw.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyInputBottomSheet(
    state: DailyInputModalState,
    isSaving: Boolean,
    onDateChange: (String) -> Unit,
    onSpdChange: (String) -> Unit,
    onStdChange: (String) -> Unit,
    onSave: () -> Unit,
    onDeleteRequest: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val salesColors = LocalSalesColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDatePicker by remember { mutableStateOf(false) }

    val spdVal = state.spdDigits.toLongOrNull() ?: 0L
    val stdVal = state.stdDigits.toLongOrNull() ?: 0L
    val liveApc = if (stdVal > 0L) SalesCalculator.round2(spdVal.toDouble() / stdVal.toDouble()) else 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = salesColors.surfaceCardElevated,
        contentColor = salesColors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (state.isExisting) "Edit Data Harian" else "Input Data Harian",
                        style = MaterialTheme.typography.titleLarge,
                        color = salesColors.textPrimary,
                    )
                    Text(
                        text = "Simpan aktual SPD & STD ke Google Sheets",
                        style = MaterialTheme.typography.bodyMedium,
                        color = salesColors.textSecondary,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_daily_modal")) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = salesColors.textSecondary,
                    )
                }
            }

            // Date selector trigger
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tanggal",
                    style = MaterialTheme.typography.labelLarge,
                    color = salesColors.textSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_date_picker_btn")
                        .clip(RoundedCornerShape(12.dp))
                        .background(salesColors.surfaceInput)
                        .border(1.dp, salesColors.borderGlass, RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${IndonesianFormatter.formatDateLabel(state.tgl)} (${state.tgl})",
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = JetBrainsMonoFamily,
                        color = salesColors.textPrimary,
                    )
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = "Pilih Tanggal",
                        tint = salesColors.hijau,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            OutlinedTextField(
                value = state.spdDigits,
                onValueChange = onSpdChange,
                label = { Text("Aktual SPD (Rp)") },
                placeholder = { Text("Contoh: 12.500.000") },
                prefix = { Text("Rp ", fontFamily = JetBrainsMonoFamily, color = salesColors.textSecondary) },
                visualTransformation = remember { IndonesianThousandsTransformation() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = salesTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_spd_field"),
            )

            OutlinedTextField(
                value = state.stdDigits,
                onValueChange = onStdChange,
                label = { Text("Aktual STD (Struk)") },
                placeholder = { Text("Contoh: 145") },
                suffix = { Text("struk", color = salesColors.textSecondary) },
                visualTransformation = remember { IndonesianThousandsTransformation() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = salesTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_std_field"),
            )

            // Auto-calculated APC preview
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Aktual APC (Otomatis = SPD / STD)",
                    style = MaterialTheme.typography.labelLarge,
                    color = salesColors.textSecondary,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(salesColors.hijauBg)
                        .border(1.dp, salesColors.borderAccent, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = IndonesianFormatter.formatRupiahDec(liveApc),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = salesColors.hijau,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.isExisting) {
                    OutlinedButton(
                        onClick = { onDeleteRequest(state.tgl) },
                        enabled = !isSaving,
                        border = BorderStroke(1.dp, salesColors.merah.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = salesColors.merahBg,
                            contentColor = salesColors.merah,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_delete_daily"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Hapus Data",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus")
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, salesColors.borderGlass),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = salesColors.textPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_cancel_daily"),
                ) {
                    Text("Batal")
                }

                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = salesColors.hijau,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("btn_save_daily"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(state.tgl) {
            runCatching {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(state.tgl)?.time
            }.getOrNull()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            onDateChange(sdf.format(Date(millis)))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Pilih", color = salesColors.hijau)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal", color = salesColors.textSecondary)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyTargetBottomSheet(
    state: TargetModalState,
    isSaving: Boolean,
    onBulanChange: (String) -> Unit,
    onSpdChange: (String) -> Unit,
    onStdChange: (String) -> Unit,
    onApcChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val salesColors = LocalSalesColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun shiftMonth(delta: Int): String {
        val parts = state.bulan.split("-")
        var year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        var month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        month += delta
        while (month < 1) {
            month += 12
            year -= 1
        }
        while (month > 12) {
            month -= 12
            year += 1
        }
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = salesColors.surfaceCardElevated,
        contentColor = salesColors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (state.isEdit) "Ubah Target Bulanan" else "Atur Target Bulanan",
                        style = MaterialTheme.typography.titleLarge,
                        color = salesColors.textPrimary,
                    )
                    Text(
                        text = "Target SPD, STD & APC untuk ${IndonesianFormatter.formatMonthLabel(state.bulan)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = salesColors.textSecondary,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_target_modal")) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = salesColors.textSecondary,
                    )
                }
            }

            // Month Stepper Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Bulan Target",
                    style = MaterialTheme.typography.labelLarge,
                    color = salesColors.textSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(salesColors.surfaceInput)
                        .border(1.dp, salesColors.borderGlass, RoundedCornerShape(12.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onBulanChange(shiftMonth(-1)) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Kurangi Bulan",
                            tint = salesColors.textPrimary,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = IndonesianFormatter.formatMonthLabel(state.bulan),
                            style = MaterialTheme.typography.titleMedium,
                            color = salesColors.textPrimary,
                        )
                        Text(
                            text = "${IndonesianFormatter.getDaysInMonth(state.bulan)} hari (${state.bulan})",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = salesColors.hijau,
                        )
                    }
                    IconButton(onClick = { onBulanChange(shiftMonth(1)) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Tambah Bulan",
                            tint = salesColors.textPrimary,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.spdDigits,
                onValueChange = onSpdChange,
                label = { Text("Target SPD Bulanan (Rp)") },
                placeholder = { Text("350.000.000") },
                prefix = { Text("Rp ", fontFamily = JetBrainsMonoFamily, color = salesColors.textSecondary) },
                visualTransformation = remember { IndonesianThousandsTransformation() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = salesTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_target_spd"),
            )

            OutlinedTextField(
                value = state.stdDigits,
                onValueChange = onStdChange,
                label = { Text("Target STD Bulanan (Struk)") },
                placeholder = { Text("4.500") },
                suffix = { Text("struk", color = salesColors.textSecondary) },
                visualTransformation = remember { IndonesianThousandsTransformation() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = salesTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_target_std"),
            )

            OutlinedTextField(
                value = state.apcDigits,
                onValueChange = onApcChange,
                label = { Text("Target APC (Kosongkan = Otomatis)") },
                placeholder = { Text("Otomatis: (Target SPD / Hari) / STD") },
                prefix = { Text("Rp ", fontFamily = JetBrainsMonoFamily, color = salesColors.textSecondary) },
                visualTransformation = remember { IndonesianThousandsTransformation() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                supportingText = {
                    Text(
                        text = if (state.isManualApc) "Mode manual aktif (hapus isi untuk kembali otomatis)"
                        else "Dihitung otomatis: (Target SPD ÷ hari) ÷ Target STD",
                        style = MaterialTheme.typography.labelSmall,
                        color = salesColors.textSecondary,
                    )
                },
                colors = salesTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_target_apc"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, salesColors.borderGlass),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = salesColors.textPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_cancel_target"),
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = salesColors.hijau,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("btn_save_target"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("Simpan Target", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val salesColors = LocalSalesColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = salesColors.surfaceCardElevated,
        titleContentColor = salesColors.textPrimary,
        textContentColor = salesColors.textSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = salesColors.merah,
                    contentColor = salesColors.textPrimary,
                ),
                modifier = Modifier.testTag("btn_confirm_delete"),
            ) {
                Text("Ya, Hapus", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_delete"),
            ) {
                Text("Batal", color = salesColors.textSecondary)
            }
        },
    )
}

@Composable
fun salesTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalSalesColors.current.hijau,
    unfocusedBorderColor = LocalSalesColors.current.borderGlass,
    focusedLabelColor = LocalSalesColors.current.hijau,
    unfocusedLabelColor = LocalSalesColors.current.textSecondary,
    cursorColor = LocalSalesColors.current.hijau,
    focusedContainerColor = LocalSalesColors.current.surfaceInput,
    unfocusedContainerColor = LocalSalesColors.current.surfaceInput,
    focusedTextColor = LocalSalesColors.current.textPrimary,
    unfocusedTextColor = LocalSalesColors.current.textPrimary,
)
