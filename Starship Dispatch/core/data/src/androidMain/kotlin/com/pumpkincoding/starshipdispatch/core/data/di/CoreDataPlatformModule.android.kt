package com.pumpkincoding.starshipdispatch.core.data.di

import com.pumpkincoding.starshipdispatch.core.data.datastore.DATA_STORE_FILE_NAME
import com.pumpkincoding.starshipdispatch.core.data.datastore.createDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val coreDataPlatformModule: Module = module {
    single { createDataStore { androidContext().filesDir.resolve(DATA_STORE_FILE_NAME).absolutePath } }
}
