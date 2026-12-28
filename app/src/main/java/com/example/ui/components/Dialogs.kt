package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CarProfile
import com.example.data.MaintenanceCalculator
import com.example.data.MaintenanceItem

@Composable
fun UpdateOdometerDialog(
    currentKm: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    onOpenCamera: () -> Unit
) {
    var text by remember { mutableStateOf(currentKm.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "تحديث عدّاد الكيلومترات",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter { c -> c.isDigit() }.take(7) },
                    label = { Text("القراءة الحالية (كم)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("odometer_dialog_input")
                )

                // Quick increment buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(100, 500, 1000).forEach { delta ->
                        FilledTonalButton(
                            onClick = {
                                val base = text.toIntOrNull() ?: currentKm
                                text = (base + delta).coerceAtMost(999_999).toString()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("+$delta", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenCamera,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("odometer_dialog_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("اقرأ العدّاد بالكاميرا")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = text.toIntOrNull()
                    if (value != null) onConfirm(value)
                },
                enabled = text.toIntOrNull() != null,
                modifier = Modifier.testTag("odometer_dialog_save")
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMaintenanceDialog(
    existingItem: MaintenanceItem?,
    currentOdometerKm: Int,
    onDismiss: () -> Unit,
    onSave: (MaintenanceItem) -> Unit,
    onDelete: ((MaintenanceItem) -> Unit)?
) {
    val isNew = existingItem == null
    var name by remember { mutableStateOf(existingItem?.name ?: "") }
    var iconKey by remember { mutableStateOf(existingItem?.iconKey ?: "general") }
    var intervalKmText by remember { mutableStateOf(existingItem?.intervalKm?.toString() ?: "") }
    var intervalDaysText by remember { mutableStateOf(existingItem?.intervalDays?.toString() ?: "") }
    var lastDoneKmText by remember {
        mutableStateOf((existingItem?.lastDoneKm ?: currentOdometerKm).toString())
    }
    var lastDoneDateMillis by remember {
        mutableLongStateOf(existingItem?.lastDoneDateMillis ?: System.currentTimeMillis())
    }
    var remindBeforeKmText by remember {
        mutableStateOf((existingItem?.remindBeforeKm ?: 1000).toString())
    }
    var remindBeforeDaysText by remember {
        mutableStateOf((existingItem?.remindBeforeDays ?: 14).toString())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = lastDoneDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { lastDoneDateMillis = it }
                    showDatePicker = false
                }) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showDeleteConfirm && existingItem != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("مسح البند؟") },
            text = { Text("هيتشال «${existingItem.name}» من قائمة الصيانة.") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDelete(existingItem)
                }) { Text("امسح") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isNew) "إضافة بند صيانة" else "تعديل ${existingItem.name}",
                    style = MaterialTheme.typography.titleLarge
                )
                if (!isNew && onDelete != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDeleteConfirm = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "مسح البند",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم البند") },
                    placeholder = { Text("مثلاً: فلتر التكييف") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "الأيقونة",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    maintenanceIconOptions.forEach { option ->
                        val selected = iconKey == option.key
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { iconKey = option.key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.labelAr,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = intervalKmText,
                        onValueChange = { intervalKmText = it.filter { c -> c.isDigit() }.take(7) },
                        label = { Text("كل كام كم") },
                        placeholder = { Text("اختياري") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = intervalDaysText,
                        onValueChange = { intervalDaysText = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("كل كام يوم") },
                        placeholder = { Text("اختياري") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = lastDoneKmText,
                    onValueChange = { lastDoneKmText = it.filter { c -> c.isDigit() }.take(7) },
                    label = { Text("آخر مرة عند عدّاد (كم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تاريخ آخر مرة: ${MaintenanceCalculator.formatShortDate(lastDoneDateMillis)}")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = remindBeforeKmText,
                        onValueChange = { remindBeforeKmText = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("تنبيه قبل (كم)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = remindBeforeDaysText,
                        onValueChange = { remindBeforeDaysText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("تنبيه قبل (يوم)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            val kmInt = intervalKmText.toIntOrNull()?.takeIf { it > 0 }
            val daysInt = intervalDaysText.toIntOrNull()?.takeIf { it > 0 }
            Button(
                onClick = {
                    val saved = MaintenanceItem(
                        id = existingItem?.id ?: 0,
                        name = name.trim(),
                        iconKey = iconKey,
                        intervalKm = kmInt,
                        intervalDays = daysInt,
                        lastDoneKm = lastDoneKmText.toIntOrNull() ?: currentOdometerKm,
                        lastDoneDateMillis = lastDoneDateMillis,
                        remindBeforeKm = remindBeforeKmText.toIntOrNull() ?: 1000,
                        remindBeforeDays = remindBeforeDaysText.toIntOrNull() ?: 14,
                        isLicenseRenewal = existingItem?.isLicenseRenewal ?: false,
                        isCustom = existingItem?.isCustom ?: true,
                        sortOrder = existingItem?.sortOrder ?: 100
                    )
                    onSave(saved)
                },
                enabled = name.trim().isNotEmpty() && (kmInt != null || daysInt != null)
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCarProfileDialog(
    car: CarProfile,
    onDismiss: () -> Unit,
    onSave: (CarProfile) -> Unit
) {
    var make by remember { mutableStateOf(car.make) }
    var model by remember { mutableStateOf(car.model) }
    var yearText by remember { mutableStateOf(car.year.toString()) }
    var plate by remember { mutableStateOf(car.plate) }
    var licenseExpiry by remember { mutableLongStateOf(car.licenseExpiryMillis) }
    var insuranceExpiry by remember { mutableLongStateOf(car.insuranceExpiryMillis) }
    var activeDatePicker by remember { mutableStateOf<String?>(null) }

    if (activeDatePicker != null) {
        val initial = if (activeDatePicker == "license") licenseExpiry else insuranceExpiry
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = null },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { picked ->
                        if (activeDatePicker == "license") licenseExpiry = picked
                        else insuranceExpiry = picked
                    }
                    activeDatePicker = null
                }) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = null }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text("تعديل بيانات عربيتى", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = make,
                    onValueChange = { make = it },
                    label = { Text("الماركة") },
                    placeholder = { Text("مثلاً: تويوتا") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("الموديل") },
                    placeholder = { Text("مثلاً: كورولا") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { yearText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("السنة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.42f)
                    )
                    OutlinedTextField(
                        value = plate,
                        onValueChange = { plate = it },
                        label = { Text("رقم اللوحة") },
                        placeholder = { Text("س ج م ٤٨٢١") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.58f)
                    )
                }
                OutlinedButton(
                    onClick = { activeDatePicker = "license" },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("انتهاء الرخصة: ${MaintenanceCalculator.formatShortDate(licenseExpiry)}")
                }
                OutlinedButton(
                    onClick = { activeDatePicker = "insurance" },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("انتهاء التأمين: ${MaintenanceCalculator.formatShortDate(insuranceExpiry)}")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        car.copy(
                            make = make.trim(),
                            model = model.trim(),
                            year = yearText.toIntOrNull()?.coerceIn(1960, 2035) ?: car.year,
                            plate = plate.trim(),
                            licenseExpiryMillis = licenseExpiry,
                            insuranceExpiryMillis = insuranceExpiry
                        )
                    )
                }
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
