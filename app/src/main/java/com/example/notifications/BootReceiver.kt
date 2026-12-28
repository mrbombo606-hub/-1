package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ArabeytiDatabase
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(context)
                val enabled = prefs.areRemindersEnabledOnce()
                val leadDays = prefs.getReminderDaysBeforeOnce()
                val dao = ArabeytiDatabase.getInstance(context).dao()
                val cars = dao.getAllCarsOnce()
                val allItems = dao.getAllMaintenanceItemsOnce()
                val pendingNotes = dao.getAllPendingCarNotesOnce()

                ReminderScheduler.scheduleDailyCheck(context, enabled)
                ReminderScheduler.scheduleAllCarReminders(
                    context = context,
                    cars = cars,
                    allItems = allItems,
                    pendingNotes = pendingNotes,
                    leadDaysDefault = leadDays,
                    enabled = enabled
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
