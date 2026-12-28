package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "car_profile")
data class CarProfile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val make: String = "",
    val model: String = "",
    val year: Int = 2022,
    val plate: String = "",
    val currentOdometerKm: Int = 42350,
    val licenseExpiryMillis: Long = System.currentTimeMillis() + 22L * DAY_MILLIS,
    val insuranceExpiryMillis: Long = System.currentTimeMillis() + 135L * DAY_MILLIS,
    val fuelSpec: String = "",
    val oilSpec: String = "",
    val oilCapacity: String = "",
    val tirePressure: String = ""
)

@Entity(tableName = "maintenance_items")
data class MaintenanceItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val carId: Int = 1,
    val name: String,
    val iconKey: String,
    val intervalKm: Int? = null,
    val intervalDays: Int? = null,
    val lastDoneKm: Int = 0,
    val lastDoneDateMillis: Long = System.currentTimeMillis(),
    val remindBeforeKm: Int = 1000,
    val remindBeforeDays: Int = 14,
    val isLicenseRenewal: Boolean = false,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "service_logs")
data class ServiceLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val carId: Int = 1,
    val maintenanceItemId: Int? = null,
    val serviceName: String,
    val dateMillis: Long,
    val odometerKm: Int,
    val costEgp: Double,
    val notes: String = "",
    val invoicePhotoPath: String? = null
)

/**
 * Custom per-car maintenance reminder note (e.g., "أغير مساحات", "أكشف على صوت الفرامل").
 */
@Entity(tableName = "car_notes")
data class CarNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val carId: Int = 1,
    val title: String,
    val note: String = "",
    val remindAtMillis: Long? = null,
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class MaintenanceStatus(val labelAr: String) {
    OVERDUE("متأخر"),
    DUE_SOON("قرب ميعاده"),
    OK("تمام")
}

enum class ThemeMode(val labelAr: String) {
    SYSTEM("تلقائي"),
    LIGHT("فاتح"),
    DARK("داكن")
}

data class MaintenanceItemState(
    val item: MaintenanceItem,
    val status: MaintenanceStatus,
    val progressRemaining: Float, // 1.0 = brand new, 0.0 = due/overdue
    val remainingKm: Int?,
    val remainingDays: Int?,
    val nextDueKm: Int?,
    val nextDueDateMillis: Long?,
    val urgencyRank: Double // higher = more urgent
)

data class MonthlySpending(
    val year: Int,
    val monthZeroIndexed: Int,
    val labelAr: String,
    val totalEgp: Double,
    val count: Int
)

const val DAY_MILLIS = 86_400_000L
