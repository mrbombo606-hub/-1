package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CarNote
import com.example.data.CarProfile
import com.example.data.MaintenanceCalculator
import com.example.data.MaintenanceItem
import com.example.data.MaintenanceItemState
import com.example.data.MaintenanceStatus
import com.example.i18n.AppStrings
import com.example.ui.components.CarSwitcherStrip
import com.example.ui.components.DashboardProgressBar
import com.example.ui.components.MaintenanceNotesCard
import com.example.ui.components.RollingOdometerCard
import com.example.ui.components.StatusPill
import com.example.ui.components.carDisplayName
import com.example.ui.components.maintenanceIconFor
import com.example.ui.theme.LocalDashboardColors

private fun fmtKm(km: Int, s: AppStrings): String = when {
    km < 0 -> s.overdueKmFormat.format(MaintenanceCalculator.formatNumber(-km))
    km == 0 -> s.dueNowLabel
    else -> s.remainingKmFormat.format(MaintenanceCalculator.formatNumber(km))
}

private fun fmtDays(days: Int, s: AppStrings): String = when {
    days < 0 -> s.overdueDaysFormat.format(MaintenanceCalculator.formatNumber(-days))
    days == 0 -> s.dueNowLabel
    else -> s.remainingDaysFormat.format(MaintenanceCalculator.formatNumber(days))
}

@Composable
fun HomeScreen(
    cars: List<CarProfile>,
    car: CarProfile,
    itemStates: List<MaintenanceItemState>,
    carNotes: List<CarNote>,
    strings: AppStrings,
    onSelectCar: (Int) -> Unit,
    onAddCarClick: () -> Unit,
    onAddNoteClick: () -> Unit,
    onToggleNoteDone: (CarNote) -> Unit,
    onDeleteNote: (CarNote) -> Unit,
    onUpdateOdometerClick: () -> Unit,
    onScanOdometerClick: () -> Unit,
    onLogItemClick: (MaintenanceItem) -> Unit,
    onSeeAllMaintenance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dashColors = LocalDashboardColors.current
    val overdueCount = itemStates.count { it.status == MaintenanceStatus.OVERDUE }
    val soonCount = itemStates.count { it.status == MaintenanceStatus.DUE_SOON }
    val okCount = itemStates.count { it.status == MaintenanceStatus.OK }

    val sortedByUrgency = itemStates.sortedByDescending { it.urgencyRank }
    val mostUrgent = sortedByUrgency.firstOrNull()
    val upcomingItems = sortedByUrgency.drop(1).take(5)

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
            // Calm Dashboard Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.greeting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = carDisplayName(car, strings.myCarFallback),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = car.plate.trim().ifEmpty { "${car.year}" },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Multi-car quick switcher strip
            item {
                CarSwitcherStrip(
                    cars = cars,
                    activeCarId = car.id,
                    fallbackName = strings.myCarFallback,
                    onSelectCar = onSelectCar,
                    onAddCarClick = onAddCarClick
                )
            }

            // Rolling Digit Odometer Card
            item {
                RollingOdometerCard(
                    odometerKm = car.currentOdometerKm,
                    strings = strings,
                    onUpdateClick = onUpdateOdometerClick,
                    onCameraScanClick = onScanOdometerClick
                )
            }

            // Compact Instrument Status Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusCounterTile(
                        label = strings.statusOverdue,
                        count = overdueCount,
                        color = dashColors.overdue,
                        containerColor = dashColors.overdueContainer,
                        icon = Icons.Rounded.WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    StatusCounterTile(
                        label = strings.statusSoonShort,
                        count = soonCount,
                        color = dashColors.soon,
                        containerColor = dashColors.soonContainer,
                        icon = Icons.Rounded.Schedule,
                        modifier = Modifier.weight(1f)
                    )
                    StatusCounterTile(
                        label = strings.statusOk,
                        count = okCount,
                        color = dashColors.ok,
                        containerColor = dashColors.okContainer,
                        icon = Icons.Rounded.CheckCircleOutline,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Most Urgent Maintenance Hero Card
            if (mostUrgent != null) {
                item {
                    Text(
                        text = if (mostUrgent.status == MaintenanceStatus.OVERDUE) strings.urgentNow else strings.nextDue,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                item {
                    UrgentMaintenanceCard(
                        state = mostUrgent,
                        strings = strings,
                        onLogClick = { onLogItemClick(mostUrgent.item) }
                    )
                }
            }

            // Upcoming Maintenance Section
            if (upcomingItems.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.upcomingMaintenance,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(
                            onClick = onSeeAllMaintenance,
                            modifier = Modifier.testTag("see_all_maintenance_button")
                        ) {
                            Text(strings.seeAll)
                        }
                    }
                }

                items(upcomingItems, key = { it.item.id }) { state ->
                    UpcomingMaintenanceRow(
                        state = state,
                        strings = strings,
                        onClick = { onLogItemClick(state.item) }
                    )
                }
            }
            // Per-car Maintenance Reminder Notes ("حاجات أفتكرها")
            item {
                MaintenanceNotesCard(
                    notes = carNotes,
                    onAddNoteClick = onAddNoteClick,
                    onToggleDone = onToggleNoteDone,
                    onDeleteNote = onDeleteNote,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusCounterTile(
    label: String,
    count: Int,
    color: Color,
    containerColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun UrgentMaintenanceCard(
    state: MaintenanceItemState,
    strings: AppStrings,
    onLogClick: () -> Unit
) {
    val dashColors = LocalDashboardColors.current
    val accent = dashColors.colorFor(state.status)
    val accentBg = dashColors.containerFor(state.status)
    val itemTitle = strings.localizedItemName(state.item.iconKey, state.item.name)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("urgent_maintenance_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (dashColors.isDark) 0.dp else 3.dp,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = if (dashColors.isDark) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        Color(0xFFE7EFF1)
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 7.dp.toPx()
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        val topLeft = Offset(stroke / 2f, stroke / 2f)
                        drawArc(
                            color = trackColor,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        val sweep = if (state.status == MaintenanceStatus.OVERDUE) {
                            270f
                        } else {
                            (270f * state.progressRemaining.coerceIn(0.04f, 1f))
                        }
                        drawArc(
                            color = accent,
                            startAngle = 135f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = maintenanceIconFor(state.item.iconKey),
                            contentDescription = itemTitle,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = itemTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val statusLabel = when (state.status) {
                            MaintenanceStatus.OVERDUE -> strings.statusOverdue
                            MaintenanceStatus.DUE_SOON -> strings.statusDueSoon
                            MaintenanceStatus.OK -> strings.statusOk
                        }
                        StatusPill(status = state.status, label = statusLabel)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val primaryDetail = state.remainingKm?.let { fmtKm(it, strings) }
                        ?: state.remainingDays?.let { fmtDays(it, strings) }
                        ?: ""

                    Text(
                        text = primaryDetail,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )

                    if (state.remainingKm != null && state.remainingDays != null) {
                        Text(
                            text = fmtDays(state.remainingDays, strings),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onLogClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.status == MaintenanceStatus.OVERDUE) accent else MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("log_urgent_service_button")
            ) {
                Text(
                    text = strings.logNow,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun UpcomingMaintenanceRow(
    state: MaintenanceItemState,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val dashColors = LocalDashboardColors.current
    val accent = dashColors.colorFor(state.status)
    val accentBg = dashColors.containerFor(state.status)
    val itemTitle = strings.localizedItemName(state.item.iconKey, state.item.name)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = maintenanceIconFor(state.item.iconKey),
                    contentDescription = itemTitle,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = itemTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val detail = state.remainingKm?.let { fmtKm(it, strings) }
                        ?: state.remainingDays?.let { fmtDays(it, strings) }
                        ?: ""
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                DashboardProgressBar(
                    progressRemaining = state.progressRemaining,
                    status = state.status,
                    heightDp = 6
                )
            }
        }
    }
}
