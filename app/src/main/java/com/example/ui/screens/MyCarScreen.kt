package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CarProfile
import com.example.data.MaintenanceCalculator
import com.example.data.MaintenanceStatus
import com.example.data.ThemeMode
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.notifications.NotificationHelper
import com.example.ui.components.EgyptianLicensePlate
import com.example.ui.components.GarageOverviewCard
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.carDisplayName
import com.example.ui.theme.LocalDashboardColors

@Composable
fun MyCarScreen(
    cars: List<CarProfile>,
    car: CarProfile,
    themeMode: ThemeMode,
    language: AppLanguage,
    strings: AppStrings,
    remindersEnabled: Boolean,
    reminderDaysBefore: Int,
    onSelectCar: (Int) -> Unit,
    onAddCarClick: () -> Unit,
    onDeleteCar: (Int) -> Unit,
    onEditCarClick: () -> Unit,
    onOpenCatalog: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onRemindersEnabledChange: (Boolean) -> Unit,
    onReminderDaysChange: (Int) -> Unit,
    onSendTestReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dashColors = LocalDashboardColors.current
    var showLanguageDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onRemindersEnabledChange(true)
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = language,
            strings = strings,
            onDismiss = { showLanguageDialog = false },
            onSelectLanguage = { selected ->
                showLanguageDialog = false
                onLanguageChange(selected)
            }
        )
    }

    val licenseDays = MaintenanceCalculator.daysUntil(car.licenseExpiryMillis)
    val insuranceDays = MaintenanceCalculator.daysUntil(car.insuranceExpiryMillis)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.navCar,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FilledTonalButton(
                        onClick = onEditCarClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("edit_car_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.editData)
                    }
                }
            }

            // Multi-Car Garage Card
            item {
                GarageOverviewCard(
                    cars = cars,
                    activeCarId = car.id,
                    fallbackName = strings.myCarFallback,
                    kmUnit = strings.kmUnit,
                    onSelectCar = onSelectCar,
                    onAddCarClick = onAddCarClick,
                    onDeleteCar = { onDeleteCar(it.id) }
                )
            }

            // Studio Car Hero Card with Overlapping Egyptian License Plate
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = if (dashColors.isDark) 0.dp else 3.dp,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_car_hero_1798490881241)
                        } else null

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        ) {
                            AsyncImage(
                                model = R.drawable.img_car_hero_1798490881241,
                                contentDescription = strings.navCar,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.55f to Color.Transparent,
                                            1f to if (dashColors.isDark) Color(0xFF122227).copy(alpha = 0.72f)
                                            else Color.White.copy(alpha = 0.25f)
                                        )
                                    )
                            )
                        }

                        // Authentic Egyptian plate overlapping bottom edge of hero banner
                        EgyptianLicensePlate(
                            plateText = car.plate,
                            onClick = onEditCarClick,
                            modifier = Modifier.offset(y = (-24).dp)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 20.dp)
                                .offset(y = (-10).dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = carDisplayName(car, strings.myCarFallback),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${car.year} • ${MaintenanceCalculator.formatNumber(car.currentOdometerKm)} ${strings.kmUnit}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                CarSpecItem(label = strings.makeLabel, value = car.make.ifBlank { "—" })
                                CarSpecItem(label = strings.modelLabel, value = car.model.ifBlank { "—" })
                                CarSpecItem(label = strings.yearLabel, value = car.year.toString())
                            }
                        }
                    }
                }
            }

            // Applied Catalog Fuel, Oil & Tire Specs Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.catalogSpecsSummary,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (car.fuelSpec.isNotBlank() || car.oilSpec.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickSpecBadge(
                                    icon = Icons.Rounded.LocalGasStation,
                                    label = strings.specFuel,
                                    value = car.fuelSpec.ifBlank { "—" },
                                    modifier = Modifier.weight(1f)
                                )
                                QuickSpecBadge(
                                    icon = Icons.Rounded.OilBarrel,
                                    label = strings.specOilViscosity,
                                    value = listOf(
                                        car.oilSpec.substringBefore(" (").trim(),
                                        car.oilCapacity.trim()
                                    ).filter { it.isNotEmpty() }.joinToString(" • ").ifBlank { "—" },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (car.oilSpec.contains("(")) {
                                Text(
                                    text = car.oilSpec,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (car.tirePressure.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.TireRepair,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${strings.specTirePressure}: ${car.tirePressure}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenCatalog,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_catalog_from_car")
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.browseCatalog)
                        }
                    }
                }
            }

            // License & Insurance Dates
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpiryDateCard(
                        title = strings.licenseRenewal,
                        dateMillis = car.licenseExpiryMillis,
                        daysLeft = licenseDays,
                        leadDays = reminderDaysBefore,
                        strings = strings,
                        icon = Icons.Rounded.Badge,
                        onClick = onEditCarClick,
                        modifier = Modifier.weight(1f)
                    )
                    ExpiryDateCard(
                        title = strings.insuranceExpiry,
                        dateMillis = car.insuranceExpiryMillis,
                        daysLeft = insuranceDays,
                        leadDays = reminderDaysBefore,
                        strings = strings,
                        icon = Icons.Rounded.Shield,
                        onClick = onEditCarClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Language Selector Card (13 Global Languages with RTL/LTR auto-switch)
            item {
                Surface(
                    onClick = { showLanguageDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_selector_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.languageTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.languageSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = language.nativeName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Dark Mode Selector
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.appearanceTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val labels = mapOf(
                                ThemeMode.SYSTEM to strings.themeSystem,
                                ThemeMode.LIGHT to strings.themeLight,
                                ThemeMode.DARK to strings.themeDark
                            )
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(labels[mode] ?: mode.labelAr) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Reminders Settings Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = strings.remindersTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = strings.remindersSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = remindersEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onRemindersEnabledChange(wantEnable)
                                    }
                                },
                                modifier = Modifier.testTag("reminders_toggle")
                            )
                        }

                        if (remindersEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.remindBefore,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(7, 14, 30).forEach { days ->
                                    FilterChip(
                                        selected = reminderDaysBefore == days,
                                        onClick = { onReminderDaysChange(days) },
                                        label = { Text("$days ${strings.daysUnit}") }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSendTestReminder()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("test_notification_button")
                            ) {
                                Text(strings.testNotification)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSpecBadge(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun CarSpecItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ExpiryDateCard(
    title: String,
    dateMillis: Long,
    daysLeft: Int,
    leadDays: Int,
    strings: AppStrings,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dashColors = LocalDashboardColors.current
    val status = when {
        daysLeft <= 0 -> MaintenanceStatus.OVERDUE
        daysLeft <= leadDays -> MaintenanceStatus.DUE_SOON
        else -> MaintenanceStatus.OK
    }
    val statusLabel = when (status) {
        MaintenanceStatus.OVERDUE -> strings.statusOverdue
        MaintenanceStatus.DUE_SOON -> strings.statusDueSoon
        MaintenanceStatus.OK -> strings.statusOk
    }
    val remainingText = when {
        daysLeft < 0 -> strings.overdueDaysFormat.format(MaintenanceCalculator.formatNumber(-daysLeft))
        daysLeft == 0 -> strings.dueNowLabel
        else -> strings.remainingDaysFormat.format(MaintenanceCalculator.formatNumber(daysLeft))
    }
    val accent = dashColors.colorFor(status)

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                StatusPill(status = status, label = statusLabel)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = MaintenanceCalculator.formatShortDate(dateMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = remainingText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}
