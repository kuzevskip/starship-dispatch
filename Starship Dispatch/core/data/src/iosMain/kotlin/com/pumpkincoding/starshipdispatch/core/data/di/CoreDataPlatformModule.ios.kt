package com.pumpkincoding.starshipdispatch.core.data.di

import com.pumpkincoding.starshipdispatch.core.data.datastore.DATA_STORE_FILE_NAME
import com.pumpkincoding.starshipdispatch.core.data.datastore.createDataStore
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
actual val coreDataPlatformModule: Module = module {
    single {
        createDataStore {
            val documents = NSFileManager.defaultManager.URLForDirectory(
                directory = NSDocumentDirectory,
                inDomain = NSUserDomainMask,
                appropriateForURL = null,
                create = false,
                error = null,
            )
            requireNotNull(documents).path + "/$DATA_STORE_FILE_NAME"
        }
    }
}
