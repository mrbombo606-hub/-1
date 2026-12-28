package com.example

import android.app.Application
import com.example.data.ArabeytiDatabase
import com.example.data.ArabeytiRepository
import com.example.data.PreferencesRepository
import com.example.notifications.NotificationHelper

class ArabeytiApp : Application() {
    lateinit var repository: ArabeytiRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        val db = ArabeytiDatabase.getInstance(this)
        val prefs = PreferencesRepository(this)
        repository = ArabeytiRepository(
            context = this,
            dao = db.dao(),
            preferences = prefs
        )
    }
}
