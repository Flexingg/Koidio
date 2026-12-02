package com.koidio.app

import android.app.Application
import com.koidio.app.data.HealthConnectManager
import com.koidio.app.data.PondRepository
import com.koidio.app.data.PreferencesRepository

class KoidioApplication : Application() {

    lateinit var pondRepository: PondRepository
        private set

    override fun onCreate() {
        super.onCreate()
        pondRepository = PondRepository(
            preferencesRepository = PreferencesRepository(applicationContext),
            healthConnectManager = HealthConnectManager(applicationContext)
        )
    }
}
