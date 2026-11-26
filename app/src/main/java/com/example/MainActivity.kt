package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DailyInputBottomSheet
import com.example.ui.components.MonthlyTargetBottomSheet
import com.example.ui.components.SyncStatusChip
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.DailyRecordsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsSyncScreen
import com.example.ui.theme.BgMidnight
import com.example.ui.theme.LocalSalesColors
import com.example.ui.theme.SalesHarianTheme
import com.example.ui.viewmodel.SalesViewModel

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD("Ringkasan", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    CHARTS("Grafik", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    RECORDS("Data Harian", Icons.Filled.ListAlt, Icons.Outlined.ListAlt),
    SETTINGS("Target & Sync", Icons.Filled.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkScrim = BgMidnight.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkScrim),
            navigationBarStyle = SystemBarStyle.dark(darkScrim),
        )
        setContent {
            SalesHarianTheme {
                SalesHarianApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesHarianApp(
    viewModel: SalesViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val salesColors = LocalSalesColors.current
    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    if (currentTab != AppTab.DASHBOARD) {
        BackHandler { currentTab = AppTab.DASHBOARD }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val atmosphericBrush = Brush.radialGradient(
        colors = listOf(
            salesColors.bgAtmospheric,
            salesColors.bgMidnight,
        ),
        center = Offset(120f, 80f),
        radius = 1400f,
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = atmosphericBrush)
    ) {
        val isExpandedWidth = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isExpandedWidth) {
                NavigationRail(
                    containerColor = salesColors.surfaceCard.copy(alpha = 0.95f),
                    contentColor = salesColors.textPrimary,
                    windowInsets = WindowInsets.safeDrawing,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Spacer(Modifier.weight(0.15f))
                    AppTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = salesColors.hijau,
                                indicatorColor = salesColors.hijau,
                                unselectedIconColor = salesColors.textSecondary,
                                unselectedTextColor = salesColors.textSecondary,
                            ),
                            modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = salesColors.bgMidnight.copy(alpha = 0.85f),
                            titleContentColor = salesColors.textPrimary,
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(salesColors.hijau)
                                )
                                Column {
                                    Text(
                                        text = "Monitoring Sales Harian",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Dashboard SPD, STD & APC",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = salesColors.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        },
                        actions = {
                            SyncStatusChip(
                                syncMode = uiState.syncMode,
                                onClick = { currentTab = AppTab.SETTINGS },
                            )
                            IconButton(
                                onClick = { viewModel.loadInitial(uiState.currentBulan) },
                                modifier = Modifier.testTag("btn_refresh_sync"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Muat Ulang Data Google Sheets",
                                    tint = salesColors.textPrimary,
                                )
                            }
                        },
                    )
                },
                bottomBar = {
                    if (!isExpandedWidth) {
                        NavigationBar(
                            containerColor = salesColors.surfaceCard,
                            contentColor = salesColors.textPrimary,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = salesColors.hijau,
                                        indicatorColor = salesColors.hijau,
                                        unselectedIconColor = salesColors.textSecondary,
                                        unselectedTextColor = salesColors.textSecondary,
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (currentTab != AppTab.SETTINGS) {
                        FloatingActionButton(
                            onClick = { viewModel.openInputModalForDate(null) },
                            containerColor = salesColors.hijau,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_input_daily"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Input Data Harian",
                            )
                        }
                    }
                },
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = salesColors.surfaceCardElevated,
                            contentColor = salesColors.textPrimary,
                            actionColor = salesColors.hijau,
                        )
                    }
                },
                modifier = Modifier.weight(1f),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            uiState = uiState,
                            isExpandedWidth = isExpandedWidth,
                            onSelectMonth = viewModel::selectMonth,
                            onStepMonthOlder = { viewModel.stepMonth(deltaOlder = true) },
                            onStepMonthNewer = { viewModel.stepMonth(deltaOlder = false) },
                            onOpenInputForDate = viewModel::openInputModalForDate,
                            onOpenTargetModal = viewModel::openTargetModal,
                            onOpenSyncSetup = { currentTab = AppTab.SETTINGS },
                            onDismissBanner = viewModel::dismissBanner,
                        )
                        AppTab.CHARTS -> ChartsScreen(
                            uiState = uiState,
                            onSelectMonth = viewModel::selectMonth,
                            onStepMonthOlder = { viewModel.stepMonth(deltaOlder = true) },
                            onStepMonthNewer = { viewModel.stepMonth(deltaOlder = false) },
                            onSelectMetric = viewModel::setChartMetric,
                            onSelectMode = viewModel::setChartMode,
                            onToggleTargetLine = viewModel::setShowTargetLine,
                        )
                        AppTab.RECORDS -> DailyRecordsScreen(
                            uiState = uiState,
                            onSelectMonth = viewModel::selectMonth,
                            onStepMonthOlder = { viewModel.stepMonth(deltaOlder = true) },
                            onStepMonthNewer = { viewModel.stepMonth(deltaOlder = false) },
                            onSearchChange = viewModel::updateSearchKeyword,
                            onFilterChange = viewModel::updateStatusFilter,
                            onToggleSort = viewModel::toggleSortDirection,
                            onEditRow = { row -> viewModel.openInputModalForDate(row.tgl) },
                            onDeleteRow = { row -> viewModel.requestDeleteDaily(row.tgl) },
                        )
                        AppTab.SETTINGS -> SettingsSyncScreen(
                            uiState = uiState,
                            onOpenTargetModal = viewModel::openTargetModal,
                            onDeleteTarget = viewModel::requestDeleteTarget,
                            onSaveUrlAndTest = viewModel::saveScriptUrlAndTest,
                            onShowMessage = { msg ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    // CRUD Modals & Dialogs
    uiState.inputModal?.let { modalState ->
        DailyInputBottomSheet(
            state = modalState,
            isSaving = uiState.isSaving,
            onDateChange = viewModel::updateInputModalDate,
            onSpdChange = viewModel::updateInputModalSpd,
            onStdChange = viewModel::updateInputModalStd,
            onSave = viewModel::saveDailyInput,
            onDeleteRequest = viewModel::requestDeleteDaily,
            onDismiss = viewModel::closeInputModal,
        )
    }

    uiState.targetModal?.let { targetState ->
        MonthlyTargetBottomSheet(
            state = targetState,
            isSaving = uiState.isSaving,
            onBulanChange = viewModel::updateTargetModalBulan,
            onSpdChange = viewModel::updateTargetModalSpd,
            onStdChange = viewModel::updateTargetModalStd,
            onApcChange = viewModel::updateTargetModalApc,
            onSave = viewModel::saveMonthlyTarget,
            onDismiss = viewModel::closeTargetModal,
        )
    }

    uiState.deleteDailyConfirmTgl?.let { tgl ->
        ConfirmDeleteDialog(
            title = "Konfirmasi Hapus Data",
            message = "Hapus data aktual untuk tanggal $tgl? Tindakan ini tidak dapat dibatalkan.",
            onConfirm = viewModel::confirmDeleteDaily,
            onDismiss = viewModel::dismissDeleteDaily,
        )
    }

    uiState.deleteTargetConfirmBulan?.let { bulan ->
        ConfirmDeleteDialog(
            title = "Hapus Target Bulanan",
            message = "Hapus target bulan ${com.example.util.IndonesianFormatter.formatMonthLabel(bulan)} beserta data lokal bulan tersebut?",
            onConfirm = viewModel::confirmDeleteTarget,
            onDismiss = viewModel::dismissDeleteTarget,
        )
    }
}
