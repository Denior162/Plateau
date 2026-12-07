package com.zghonnyk.plateau

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.zghonnyk.plateau.ui.PlateauApp
import com.zghonnyk.plateau.ui.state.viewmodel.PlantsViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PlantsViewModel by viewModels { PlantsViewModel.Factory }
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splash.setKeepOnScreenCondition { !viewModel.ready.value }
        setContent { PlateauApp(viewModel) }
    }
}