package com.pumpkincoding.starshipdispatch.core.data.di

import com.pumpkincoding.starshipdispatch.core.data.datastore.DATA_STORE_FILE_NAME
import com.pumpkincoding.starshipdispatch.core.data.datastore.createDataStore
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

// The desktop target runs the console demo and quick tests; it keeps its file in the user's home folder.
actual val coreDataPlatformModule: Module = module {
    single { createDataStore { File(System.getProperty("user.home"), ".starshipdispatch/$DATA_STORE_FILE_NAME").path } }
}
