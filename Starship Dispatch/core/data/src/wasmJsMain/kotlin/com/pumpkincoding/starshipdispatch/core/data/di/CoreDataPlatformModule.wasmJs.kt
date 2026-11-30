package com.pumpkincoding.starshipdispatch.core.data.di

import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import org.koin.core.module.Module
import org.koin.dsl.module

// The web build keeps the run and the onboarding flag in the browser's localStorage, so a reload keeps the run.
actual val coreDataPlatformModule: Module = module {
    single { PreferenceDataStoreFactory.create(storage = WebLocalStorage(PreferencesSerializer, "starship-dispatch")) }
}
