package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.CarNote
import com.example.data.CarProfile
import com.example.data.DAY_MILLIS
import com.example.data.MaintenanceItem
import java.util.Calendar

object ReminderScheduler {
    private const val DAILY_CHECK_REQ_CODE = 5000
    private const val ITEM_REQ_BASE = 6000
    private const val NOTE_REQ_BASE = 7000
    private const val MAX_ITEM_SLOTS = 120
    private const val MAX_NOTE_SLOTS = 80

    const val EXTRA_TYPE = "extra_type"
    const val TYPE_DAILY_CHECK = "daily_check"
    const val TYPE_ITEM_DUE = "item_due"
    const val TYPE_CUSTOM_NOTE = "custom_note"
    const val EXTRA_ITEM_NAME = "extra_item_name"
    const val EXTRA_CAR_NAME = "extra_car_name"
    const val EXTRA_NOTE_BODY = "extra_note_body"
    const val EXTRA_DAYS_LEFT = "extra_days_left"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    /**
     * Uses inexact alarms (Google Play compliant, zero special exact-alarm permissions needed).
     */
    fun scheduleDailyCheck(context: Context, enabled: Boolean) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_DAILY_CHECK)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            DAILY_CHECK_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            alarmManager.cancel(pi)
            return
        }

        val triggerAt = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    /**
     * Schedules local reminder notifications across ALL cars in the garage,
     * covering maintenance items, license/insurance expiry dates, and custom CarNote reminders.
     */
    fun scheduleAllCarReminders(
        context: Context,
        cars: List<CarProfile>,
        allItems: List<MaintenanceItem>,
        pendingNotes: List<CarNote>,
        leadDaysDefault: Int,
        enabled: Boolean
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()

        // Clear previously scheduled slots for items and notes
        clearSlots(alarmManager, context, ITEM_REQ_BASE, MAX_ITEM_SLOTS)
        clearSlots(alarmManager, context, NOTE_REQ_BASE, MAX_NOTE_SLOTS)

        if (!enabled) return

        val carMap = cars.associateBy { it.id }
        val itemsByCar = allItems.groupBy { it.carId }

        var itemSlot = 0
        cars.forEach { car ->
            val carName = formatCarLabel(car)
            val carItems = itemsByCar[car.id].orEmpty()

            carItems.forEach { item ->
                val dueMillis = when {
                    item.isLicenseRenewal -> car.licenseExpiryMillis
                    item.intervalDays != null && item.intervalDays > 0 ->
                        item.lastDoneDateMillis + item.intervalDays.toLong() * DAY_MILLIS
                    else -> null
                } ?: return@forEach

                val leadDays = maxOf(item.remindBeforeDays, leadDaysDefault).coerceAtLeast(1)
                val remindAt = dueMillis - leadDays.toLong() * DAY_MILLIS
                if (remindAt > now && itemSlot < MAX_ITEM_SLOTS) {
                    scheduleItemSingle(
                        alarmManager = alarmManager,
                        context = context,
                        reqCode = ITEM_REQ_BASE + itemSlot,
                        triggerMillis = remindAt,
                        carName = carName,
                        itemName = item.name,
                        daysLeft = leadDays
                    )
                    itemSlot++
                }
            }

            // Insurance expiry per car
            val insuranceRemindAt = car.insuranceExpiryMillis - leadDaysDefault.toLong() * DAY_MILLIS
            if (insuranceRemindAt > now && itemSlot < MAX_ITEM_SLOTS) {
                scheduleItemSingle(
                    alarmManager = alarmManager,
                    context = context,
                    reqCode = ITEM_REQ_BASE + itemSlot,
                    triggerMillis = insuranceRemindAt,
                    carName = carName,
                    itemName = "تأمين العربية",
                    daysLeft = leadDaysDefault
                )
                itemSlot++
            }
        }

        // Custom per-car reminder notes ("حاجات أفتكرها")
        var noteSlot = 0
        pendingNotes.filter { !it.isDone && it.remindAtMillis != null }.forEach { note ->
            val remindAt = note.remindAtMillis ?: return@forEach
            if (remindAt > now && noteSlot < MAX_NOTE_SLOTS) {
                val carName = carMap[note.carId]?.let { formatCarLabel(it) } ?: "عربيتى"
                scheduleNoteSingle(
                    alarmManager = alarmManager,
                    context = context,
                    reqCode = NOTE_REQ_BASE + noteSlot,
                    triggerMillis = remindAt,
                    carName = carName,
                    title = note.title,
                    body = note.note
                )
                noteSlot++
            }
        }
    }

    private fun formatCarLabel(car: CarProfile): String {
        val combined = listOf(car.make.trim(), car.model.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        return combined.ifEmpty { if (car.plate.isNotBlank()) car.plate.trim() else "عربيتى" }
    }

    private fun clearSlots(alarmManager: AlarmManager, context: Context, base: Int, count: Int) {
        val cancelIntent = Intent(context, ReminderReceiver::class.java)
        for (i in 0 until count) {
            val pi = PendingIntent.getBroadcast(
                context,
                base + i,
                cancelIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun scheduleItemSingle(
        alarmManager: AlarmManager,
        context: Context,
        reqCode: Int,
        triggerMillis: Long,
        carName: String,
        itemName: String,
        daysLeft: Int
    ) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_ITEM_DUE)
            putExtra(EXTRA_CAR_NAME, carName)
            putExtra(EXTRA_ITEM_NAME, itemName)
            putExtra(EXTRA_DAYS_LEFT, daysLeft)
            putExtra(EXTRA_NOTIFICATION_ID, reqCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
    }

    private fun scheduleNoteSingle(
        alarmManager: AlarmManager,
        context: Context,
        reqCode: Int,
        triggerMillis: Long,
        carName: String,
        title: String,
        body: String
    ) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_CUSTOM_NOTE)
            putExtra(EXTRA_CAR_NAME, carName)
            putExtra(EXTRA_ITEM_NAME, title)
            putExtra(EXTRA_NOTE_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, reqCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
    }
}
