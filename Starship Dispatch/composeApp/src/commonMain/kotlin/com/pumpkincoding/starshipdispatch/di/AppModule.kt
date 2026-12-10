package com.pumpkincoding.starshipdispatch.di

import com.pumpkincoding.starshipdispatch.AppShellViewModel
import com.pumpkincoding.starshipdispatch.MainViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    // The lambda form: the splash's minimum time keeps its default (a constructor reference would ask Koin for it).
    viewModel { MainViewModel(get()) }
    viewModel { AppShellViewModel(get(), get()) }
}
