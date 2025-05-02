package com.dama.plantpal.app

import android.app.Application
import com.dama.plantpal.app.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class PlantPalApplication: Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin{
            androidContext(this@PlantPalApplication)
            modules(appModule)
        }
    }
}