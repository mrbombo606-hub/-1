package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MaintenanceCalculator
import com.example.data.MaintenanceItem
import com.example.data.MaintenanceItemState
import com.example.data.MaintenanceStatus
import com.example.i18n.AppStrings
import com.example.ui.components.DashboardProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.components.maintenanceIconFor
import com.example.ui.theme.LocalDashboardColors

@Composable
fun MaintenanceScreen(
    itemStates: List<MaintenanceItemState>,
    strings: AppStrings,
    onAddItemClick: () -> Unit,
    onEditItemClick: (MaintenanceItem) -> Unit,
    onLogItemClick: (MaintenanceItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf<MaintenanceStatus?>(null) }

    val filtered = remember(itemStates, selectedFilter) {
        val base = if (selectedFilter == null) itemStates else itemStates.filter { it.status == selectedFilter }
        base.sortedByDescending { it.urgencyRank }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            text = strings.maintenanceTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.trackedItemsFormat.format(itemStates.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = onAddItemClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_maintenance_item_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addItem)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("${strings.allFilter} (${itemStates.size})") }
                    )
                    MaintenanceStatus.entries.forEach { status ->
                        val count = itemStates.count { it.status == status }
                        val label = when (status) {
                            MaintenanceStatus.OVERDUE -> strings.statusOverdue
                            MaintenanceStatus.DUE_SOON -> strings.statusDueSoon
                            MaintenanceStatus.OK -> strings.statusOk
                        }
                        FilterChip(
                            selected = selectedFilter == status,
                            onClick = { selectedFilter = if (selectedFilter == status) null else status },
                            label = { Text("$label ($count)") }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.emptyCategoryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.emptyCategoryBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.item.id }) { state ->
                    MaintenanceItemCard(
                        state = state,
                        strings = strings,
                        onEditClick = { onEditItemClick(state.item) },
                        onLogClick = { onLogItemClick(state.item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MaintenanceItemCard(
    state: MaintenanceItemState,
    strings: AppStrings,
    onEditClick: () -> Unit,
    onLogClick: () -> Unit
) {
    val dashColors = LocalDashboardColors.current
    val accent = dashColors.colorFor(state.status)
    val accentBg = dashColors.containerFor(state.status)
    val itemTitle = strings.localizedItemName(state.item.iconKey, state.item.name)

    val intervalParts = buildList {
        state.item.intervalKm?.takeIf { it > 0 }?.let {
            add(strings.everyKmFormat.format(MaintenanceCalculator.formatNumber(it)))
        }
        state.item.intervalDays?.takeIf { it > 0 }?.let {
            add("${strings.everyLabel} $it ${strings.daysUnit}")
        }
    }.joinToString(" • ")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEditClick)
            .testTag("maintenance_card_${state.item.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = if (dashColors.isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = maintenanceIconFor(state.item.iconKey),
                        contentDescription = itemTitle,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = itemTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (intervalParts.isNotEmpty()) {
                        Text(
                            text = intervalParts,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val statusLabel = when (state.status) {
                    MaintenanceStatus.OVERDUE -> strings.statusOverdue
                    MaintenanceStatus.DUE_SOON -> strings.statusDueSoon
                    MaintenanceStatus.OK -> strings.statusOk
                }
                StatusPill(status = state.status, label = statusLabel)
            }

            Spacer(modifier = Modifier.height(12.dp))

            DashboardProgressBar(
                progressRemaining = state.progressRemaining,
                status = state.status,
                heightDp = 8
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.remainingKm?.let { km ->
                    val text = when {
                        km < 0 -> strings.overdueKmFormat.format(MaintenanceCalculator.formatNumber(-km))
                        km == 0 -> strings.dueNowLabel
                        else -> strings.remainingKmFormat.format(MaintenanceCalculator.formatNumber(km))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (km <= 0) dashColors.overdue else MaterialTheme.colorScheme.onSurface
                    )
                } ?: Spacer(modifier = Modifier.width(1.dp))

                state.remainingDays?.let { days ->
                    val text = when {
                        days < 0 -> strings.overdueDaysFormat.format(MaintenanceCalculator.formatNumber(-days))
                        days == 0 -> strings.dueNowLabel
                        else -> strings.remainingDaysFormat.format(MaintenanceCalculator.formatNumber(days))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (days <= 0) dashColors.overdue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.editInterval)
                }

                FilledTonalButton(
                    onClick = onLogClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.markDone)
                }
            }
        }
    }
}
