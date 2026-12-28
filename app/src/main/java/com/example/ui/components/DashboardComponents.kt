package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.CarProfile
import com.example.data.MaintenanceStatus
import com.example.ui.theme.LocalDashboardColors
import java.io.File

data class MaintenanceIconOption(
    val key: String,
    val labelAr: String,
    val icon: ImageVector
)

val maintenanceIconOptions = listOf(
    MaintenanceIconOption("oil", "زيت", Icons.Rounded.OilBarrel),
    MaintenanceIconOption("filter", "فلتر", Icons.Rounded.FilterAlt),
    MaintenanceIconOption("air", "هوا", Icons.Rounded.Air),
    MaintenanceIconOption("spark", "بوجيهات", Icons.Rounded.ElectricBolt),
    MaintenanceIconOption("brake", "فرامل", Icons.Rounded.WarningAmber),
    MaintenanceIconOption("coolant", "ردياتير", Icons.Rounded.WaterDrop),
    MaintenanceIconOption("tire", "كاوتش", Icons.Rounded.TireRepair),
    MaintenanceIconOption("battery", "بطارية", Icons.Rounded.BatteryChargingFull),
    MaintenanceIconOption("license", "رخصة", Icons.Rounded.Badge),
    MaintenanceIconOption("ac", "تكييف", Icons.Rounded.AcUnit),
    MaintenanceIconOption("general", "عامة", Icons.Rounded.Build)
)

fun maintenanceIconFor(key: String): ImageVector {
    return maintenanceIconOptions.find { it.key == key }?.icon ?: Icons.Rounded.Build
}

fun carDisplayName(car: CarProfile, fallback: String = "عربيتى"): String {
    val combined = listOf(car.make.trim(), car.model.trim())
        .filter { it.isNotEmpty() }
        .joinToString(" ")
    return if (combined.isNotEmpty()) combined else fallback
}

@Composable
fun StatusPill(
    status: MaintenanceStatus,
    modifier: Modifier = Modifier,
    label: String = status.labelAr
) {
    val dashColors = LocalDashboardColors.current
    val fg = dashColors.colorFor(status)
    val bg = dashColors.containerFor(status)

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(99.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun DashboardProgressBar(
    progressRemaining: Float,
    status: MaintenanceStatus,
    modifier: Modifier = Modifier,
    heightDp: Int = 8
) {
    val dashColors = LocalDashboardColors.current
    val target = progressRemaining.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 480),
        label = "progress_bar"
    )
    val barColor = dashColors.colorFor(status)
    val trackColor = if (dashColors.isDark) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color(0xFFE4ECEF)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(trackColor)
    ) {
        val displayFraction = if (status == MaintenanceStatus.OVERDUE) 1f else animated.coerceAtLeast(0.03f)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(displayFraction)
                .clip(RoundedCornerShape(99.dp))
                .background(barColor.copy(alpha = if (status == MaintenanceStatus.OVERDUE) 0.92f else 1f))
        )
    }
}

@Composable
fun EgyptianLicensePlate(
    plateText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayPlate = plateText.trim().ifEmpty { "أ ب ج ١٢٣٤" }
    val isPlaceholder = plateText.isBlank()

    Column(
        modifier = modifier
            .width(196.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .border(width = 2.dp, color = Color(0xFF1A2A30), shape = RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        // Iconic Egyptian license plate blue top strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A66C2))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EGYPT",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                text = "مصر",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayPlate,
                color = if (isPlaceholder) Color(0xFF7B9097) else Color(0xFF12232A),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                letterSpacing = 1.5.sp
            )
        }
    }
}

@Composable
fun InvoicePhotoViewerDialog(
    photoPath: String,
    title: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(onClick = onDismiss)
        ) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = "صورة الفاتورة - $title",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 32.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "فاتورة $title",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إغلاق",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
