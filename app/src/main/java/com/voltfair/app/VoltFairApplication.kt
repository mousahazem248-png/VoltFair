package com.voltfair.app

import android.app.Application
import com.voltfair.app.data.local.VoltFairDatabase
import com.voltfair.app.data.preferences.UserPreferencesRepository
import com.voltfair.app.data.repository.VoltFairRepository

class VoltFairApplication : Application() {

    lateinit var repository: VoltFairRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = VoltFairDatabase.getInstance(this)
        val prefs = UserPreferencesRepository(this)
        repository = VoltFairRepository(database, prefs)
    }
}
