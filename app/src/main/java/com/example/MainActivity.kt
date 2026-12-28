package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.camera.OdometerCameraDialog
import com.example.data.MaintenanceItem
import com.example.i18n.AppStrings
import com.example.ui.ArabeytiViewModel
import com.example.ui.components.AddCarNoteDialog
import com.example.ui.components.AddNewCarDialog
import com.example.ui.components.EditCarProfileDialog
import com.example.ui.components.EditMaintenanceDialog
import com.example.ui.components.ServiceLogSheet
import com.example.ui.components.StartupIgnitionScreen
import com.example.ui.components.UpdateOdometerDialog
import com.example.ui.components.carDisplayName
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LogScreen
import com.example.ui.screens.MaintenanceScreen
import com.example.ui.screens.MyCarScreen
import com.example.ui.theme.ArabeytiTheme

private enum class AppTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    MAINTENANCE(Icons.Filled.Build, Icons.Outlined.Build, "nav_maintenance"),
    CATALOG(Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_catalog"),
    LOG(Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_log"),
    MY_CAR(Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar, "nav_car");

    fun label(strings: AppStrings): String = when (this) {
        HOME -> strings.navHome
        MAINTENANCE -> strings.navMaintenance
        CATALOG -> strings.navCatalog
        LOG -> strings.navLog
        MY_CAR -> strings.navCar
    }
}

class MainActivity : ComponentActivity() {
    private val viewModel: ArabeytiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val layoutDirection = if (state.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            var showStartupSplash by rememberSaveable { mutableStateOf(true) }

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                ArabeytiTheme(themeMode = state.themeMode) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ArabeytiRoot(
                            viewModel = viewModel,
                            state = state
                        )

                        AnimatedVisibility(
                            visible = showStartupSplash,
                            exit = fadeOut(animationSpec = tween(durationMillis = 420))
                        ) {
                            StartupIgnitionScreen(
                                appName = state.strings.appName,
                                soundEnabled = state.startupSoundEnabled,
                                prefsLoaded = !state.isLoading,
                                strings = state.strings,
                                onToggleSound = viewModel::setStartupSoundEnabled,
                                onFinished = { showStartupSplash = false }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArabeytiRoot(
    viewModel: ArabeytiViewModel,
    state: com.example.ui.ArabeytiUiState
) {
    val strings = state.strings
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showUpdateOdometer by remember { mutableStateOf(false) }
    var showCameraScanner by remember { mutableStateOf(false) }
    var cameraCallback by remember { mutableStateOf<((Int) -> Unit)?>(null) }
    var showServiceSheet by remember { mutableStateOf(false) }
    var sheetInitialItem by remember { mutableStateOf<MaintenanceItem?>(null) }
    var showEditMaintenance by remember { mutableStateOf(false) }
    var editingMaintenanceItem by remember { mutableStateOf<MaintenanceItem?>(null) }
    var showEditCar by remember { mutableStateOf(false) }
    var showAddCar by remember { mutableStateOf(false) }
    var showAddNote by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back button returns to Home from secondary tabs
    BackHandler(enabled = currentTab != AppTab.HOME) {
        currentTab = AppTab.HOME
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = currentTab != AppTab.MY_CAR && currentTab != AppTab.CATALOG && !state.isLoading,
                    enter = scaleIn(),
                    exit = scaleOut()
                ) {
                    FloatingActionButton(
                        onClick = {
                            sheetInitialItem = null
                            showServiceSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("fab_log_service")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.logServiceTitle
                        )
                    }
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tab.label(strings)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tab.label(strings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (state.isLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    cars = state.cars,
                                    car = state.car,
                                    itemStates = state.maintenanceStates,
                                    carNotes = state.carNotes,
                                    strings = strings,
                                    onSelectCar = viewModel::selectCar,
                                    onAddCarClick = { showAddCar = true },
                                    onAddNoteClick = { showAddNote = true },
                                    onToggleNoteDone = viewModel::toggleCarNoteDone,
                                    onDeleteNote = viewModel::deleteCarNote,
                                    onUpdateOdometerClick = { showUpdateOdometer = true },
                                    onScanOdometerClick = {
                                        cameraCallback = { detected ->
                                            viewModel.updateOdometer(detected)
                                        }
                                        showCameraScanner = true
                                    },
                                    onLogItemClick = { item ->
                                        sheetInitialItem = item
                                        showServiceSheet = true
                                    },
                                    onSeeAllMaintenance = { currentTab = AppTab.MAINTENANCE }
                                )

                                AppTab.MAINTENANCE -> MaintenanceScreen(
                                    itemStates = state.maintenanceStates,
                                    strings = strings,
                                    onAddItemClick = {
                                        editingMaintenanceItem = null
                                        showEditMaintenance = true
                                    },
                                    onEditItemClick = { item ->
                                        editingMaintenanceItem = item
                                        showEditMaintenance = true
                                    },
                                    onLogItemClick = { item ->
                                        sheetInitialItem = item
                                        showServiceSheet = true
                                    }
                                )

                                AppTab.CATALOG -> CatalogScreen(
                                    language = state.language,
                                    strings = strings,
                                    customSpecs = state.customCarSpecs,
                                    onApplySpec = { spec ->
                                        viewModel.applyCatalogSpec(spec)
                                    },
                                    onAddCustomSpec = viewModel::saveCustomCarSpec
                                )

                                AppTab.LOG -> LogScreen(
                                    logs = state.serviceLogs,
                                    monthlySpending = state.monthlySpending,
                                    strings = strings,
                                    onDeleteLog = viewModel::deleteServiceLog
                                )

                                AppTab.MY_CAR -> MyCarScreen(
                                    cars = state.cars,
                                    car = state.car,
                                    themeMode = state.themeMode,
                                    language = state.language,
                                    strings = strings,
                                    remindersEnabled = state.remindersEnabled,
                                    reminderDaysBefore = state.reminderDaysBefore,
                                    onSelectCar = viewModel::selectCar,
                                    onAddCarClick = { showAddCar = true },
                                    onDeleteCar = viewModel::deleteCar,
                                    onEditCarClick = { showEditCar = true },
                                    onOpenCatalog = { currentTab = AppTab.CATALOG },
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onLanguageChange = viewModel::setLanguage,
                                    onRemindersEnabledChange = viewModel::setRemindersEnabled,
                                    onReminderDaysChange = viewModel::setReminderDaysBefore,
                                    onSendTestReminder = viewModel::sendTestNotification
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUpdateOdometer) {
        UpdateOdometerDialog(
            currentKm = state.car.currentOdometerKm,
            onDismiss = { showUpdateOdometer = false },
            onConfirm = { newKm ->
                showUpdateOdometer = false
                viewModel.updateOdometer(newKm)
            },
            onOpenCamera = {
                showUpdateOdometer = false
                cameraCallback = { detected ->
                    viewModel.updateOdometer(detected)
                }
                showCameraScanner = true
            }
        )
    }

    if (showServiceSheet) {
        ServiceLogSheet(
            items = state.maintenanceItems,
            initialItem = sheetInitialItem,
            currentOdometerKm = state.car.currentOdometerKm,
            onDismiss = { showServiceSheet = false },
            onOpenCameraForOdometer = { onResult ->
                cameraCallback = { detected -> onResult(detected) }
                showCameraScanner = true
            },
            onSave = { item, serviceName, dateMillis, odometerKm, costEgp, notes, invoiceUri ->
                showServiceSheet = false
                viewModel.logService(
                    maintenanceItem = item,
                    serviceName = serviceName,
                    dateMillis = dateMillis,
                    odometerKm = odometerKm,
                    costEgp = costEgp,
                    notes = notes,
                    invoiceUri = invoiceUri
                )
            }
        )
    }

    if (showEditMaintenance) {
        EditMaintenanceDialog(
            existingItem = editingMaintenanceItem,
            currentOdometerKm = state.car.currentOdometerKm,
            onDismiss = { showEditMaintenance = false },
            onSave = { item ->
                showEditMaintenance = false
                viewModel.saveMaintenanceItem(item)
            },
            onDelete = { item ->
                showEditMaintenance = false
                viewModel.deleteMaintenanceItem(item)
            }
        )
    }

    if (showEditCar) {
        EditCarProfileDialog(
            car = state.car,
            onDismiss = { showEditCar = false },
            onSave = { updated ->
                showEditCar = false
                viewModel.saveCarProfile(updated)
            }
        )
    }

    if (showAddCar) {
        AddNewCarDialog(
            onDismiss = { showAddCar = false },
            onSave = { make, model, year, plate, odometerKm, licenseExpiry, insuranceExpiry ->
                showAddCar = false
                viewModel.addNewCar(
                    make = make,
                    model = model,
                    year = year,
                    plate = plate,
                    odometerKm = odometerKm,
                    licenseExpiryMillis = licenseExpiry,
                    insuranceExpiryMillis = insuranceExpiry
                )
            }
        )
    }

    if (showAddNote) {
        AddCarNoteDialog(
            carName = carDisplayName(state.car, strings.myCarFallback),
            onDismiss = { showAddNote = false },
            onSave = { title, note, remindAtMillis ->
                showAddNote = false
                viewModel.saveCarNote(title, note, remindAtMillis)
            }
        )
    }

    if (showCameraScanner) {
        OdometerCameraDialog(
            currentOdometerKm = state.car.currentOdometerKm,
            onDismiss = { showCameraScanner = false },
            onOdometerDetected = { detectedKm ->
                showCameraScanner = false
                cameraCallback?.invoke(detectedKm)
                cameraCallback = null
            }
        )
    }
}
