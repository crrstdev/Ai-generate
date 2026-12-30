package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.InfokuStudioApp
import com.example.ui.theme.InfokuStudioTheme
import com.example.ui.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val app = application as InfokuApplication
        setContent {
            InfokuStudioTheme {
                val studioViewModel: StudioViewModel = viewModel(
                    factory = StudioViewModel.Factory(app, app.container),
                )
                InfokuStudioApp(viewModel = studioViewModel)
            }
        }
    }
}
