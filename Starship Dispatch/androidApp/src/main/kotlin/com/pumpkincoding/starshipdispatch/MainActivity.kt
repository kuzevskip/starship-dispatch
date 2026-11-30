package com.pumpkincoding.starshipdispatch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    // The same instance App() uses: the splash stays up until it knows whether to show onboarding.
    private val mainViewModel: MainViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { mainViewModel.state.value.isCheckingOnboarding }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            App(viewModel = mainViewModel)
        }
    }
}
