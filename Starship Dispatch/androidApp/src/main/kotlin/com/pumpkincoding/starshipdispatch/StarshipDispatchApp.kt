package com.pumpkincoding.starshipdispatch

import android.app.Application
import android.content.pm.ApplicationInfo
import com.pumpkincoding.starshipdispatch.core.domain.game.GameSettings
import com.pumpkincoding.starshipdispatch.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

class StarshipDispatchApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        initKoin {
            androidContext(this@StarshipDispatchApp)
            // Debug builds run ship time 60x faster, so a 10-minute mission takes 10 seconds (GDD v1.5 F37).
            if (debuggable) modules(module { single { GameSettings(timeScale = DEBUG_TIME_SCALE) } })
        }
    }

    private companion object {
        const val DEBUG_TIME_SCALE = 60L
    }
}
