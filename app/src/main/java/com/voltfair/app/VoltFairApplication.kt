package com.voltfair.app

import android.app.Application
import com.voltfair.app.data.local.VoltFairDatabase
import com.voltfair.app.data.powermonitor.PowerWindowMonitor
import com.voltfair.app.data.preferences.UserPreferencesRepository
import com.voltfair.app.data.repository.VoltFairRepository

class VoltFairApplication : Application() {

    lateinit var repository: VoltFairRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = VoltFairDatabase.getInstance(this)
        val prefs = UserPreferencesRepository(this)
        val powerMonitor = PowerWindowMonitor(this, database.powerSessionDao(), prefs)
        powerMonitor.startObservingPreference()
        repository = VoltFairRepository(database, prefs, powerMonitor)
    }
}
