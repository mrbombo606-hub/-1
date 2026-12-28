package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ArabeytiDatabase
import com.example.data.CarProfile
import com.example.data.MaintenanceCalculator
import com.example.data.MaintenanceStatus
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE)
            ?: ReminderScheduler.TYPE_DAILY_CHECK

        if (type == ReminderScheduler.TYPE_ITEM_DUE) {
            val carName = intent.getStringExtra(ReminderScheduler.EXTRA_CAR_NAME) ?: "عربيتى"
            val name = intent.getStringExtra(ReminderScheduler.EXTRA_ITEM_NAME) ?: "صيانة"
            val daysLeft = intent.getIntExtra(ReminderScheduler.EXTRA_DAYS_LEFT, 7)
            val id = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, 2001)
            NotificationHelper.showReminderNotification(
                context = context,
                notificationId = id,
                title = "$carName • تذكير $name",
                body = "${MaintenanceCalculator.formatRemainingDaysAr(daysLeft)} — افتح عربيتى علشان تتابع التفاصيل."
            )
            return
        }

        if (type == ReminderScheduler.TYPE_CUSTOM_NOTE) {
            val carName = intent.getStringExtra(ReminderScheduler.EXTRA_CAR_NAME) ?: "عربيتى"
            val title = intent.getStringExtra(ReminderScheduler.EXTRA_ITEM_NAME) ?: "تذكير صيانة"
            val body = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_BODY).orEmpty()
            val id = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, 3001)
            NotificationHelper.showReminderNotification(
                context = context,
                notificationId = id,
                title = "$carName • متنساش: $title",
                body = body.ifBlank { "افتح تطبيق عربيتى علشان تراجع وتعلّم عليها لما تخلص." }
            )
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(context)
                if (!prefs.areRemindersEnabledOnce()) return@launch

                val leadDays = prefs.getReminderDaysBeforeOnce()
                val dao = ArabeytiDatabase.getInstance(context).dao()
                val cars = dao.getAllCarsOnce()
                if (cars.isEmpty()) return@launch
                val allItems = dao.getAllMaintenanceItemsOnce()
                val itemsByCar = allItems.groupBy { it.carId }
                val pendingNotes = dao.getAllPendingCarNotesOnce()
                val now = System.currentTimeMillis()

                cars.forEach { car ->
                    val carLabel = formatCarLabel(car)
                    val carItems = itemsByCar[car.id].orEmpty()
                    val states = carItems.map { item ->
                        MaintenanceCalculator.evaluate(
                            item = item,
                            currentOdometerKm = car.currentOdometerKm,
                            carLicenseExpiryMillis = car.licenseExpiryMillis,
                            leadDaysOverride = leadDays
                        )
                    }

                    val overdue = states.filter { it.status == MaintenanceStatus.OVERDUE }
                    val dueSoon = states.filter { it.status == MaintenanceStatus.DUE_SOON }
                    val insuranceDays = MaintenanceCalculator.daysUntil(car.insuranceExpiryMillis)
                    val insuranceUrgent = insuranceDays <= leadDays
                    val dueNotes = pendingNotes.filter {
                        it.carId == car.id && it.remindAtMillis != null && it.remindAtMillis <= now + 86_400_000L
                    }
                    val notifId = NotificationHelper.DAILY_NOTIFICATION_ID + car.id

                    when {
                        overdue.isNotEmpty() -> {
                            val first = overdue.maxByOrNull { it.urgencyRank } ?: overdue.first()
                            val detail = first.remainingKm?.let { MaintenanceCalculator.formatRemainingKmAr(it) }
                                ?: first.remainingDays?.let { MaintenanceCalculator.formatRemainingDaysAr(it) }
                                ?: "محتاجة تتعمل"
                            NotificationHelper.showReminderNotification(
                                context = context,
                                notificationId = notifId,
                                title = "$carLabel: ${first.item.name} متأخرة!",
                                body = if (overdue.size > 1) {
                                    "$detail وعندك ${overdue.size} بنود متأخرة محتاجة اهتمام."
                                } else {
                                    "$detail — متنساش تسجلها أول ما تعملها."
                                }
                            )
                        }
                        dueNotes.isNotEmpty() -> {
                            val firstNote = dueNotes.first()
                            NotificationHelper.showReminderNotification(
                                context = context,
                                notificationId = notifId,
                                title = "$carLabel • متنساش: ${firstNote.title}",
                                body = firstNote.note.ifBlank { "عندك ${dueNotes.size} حاجة محتاج تراجعها للعربية." }
                            )
                        }
                        dueSoon.isNotEmpty() -> {
                            val first = dueSoon.maxByOrNull { it.urgencyRank } ?: dueSoon.first()
                            val detail = first.remainingKm?.let { MaintenanceCalculator.formatRemainingKmAr(it) }
                                ?: first.remainingDays?.let { MaintenanceCalculator.formatRemainingDaysAr(it) }
                                ?: "قرب ميعادها"
                            NotificationHelper.showReminderNotification(
                                context = context,
                                notificationId = notifId,
                                title = "$carLabel: قرب ميعاد ${first.item.name}",
                                body = "$detail — جهّز نفسك قبل الميعاد."
                            )
                        }
                        insuranceUrgent -> {
                            NotificationHelper.showReminderNotification(
                                context = context,
                                notificationId = notifId,
                                title = "$carLabel: تنبيه تجديد التأمين",
                                body = MaintenanceCalculator.formatRemainingDaysAr(insuranceDays)
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun formatCarLabel(car: CarProfile): String {
        val combined = listOf(car.make.trim(), car.model.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        return combined.ifEmpty { if (car.plate.isNotBlank()) car.plate.trim() else "عربيتى" }
    }
}
