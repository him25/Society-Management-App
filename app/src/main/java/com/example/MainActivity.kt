package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CivicNestApp
import com.example.ui.state.SocietyViewModel
import com.example.ui.theme.CivicNestTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CivicNestTheme {
                val societyViewModel: SocietyViewModel = viewModel()
                CivicNestApp(viewModel = societyViewModel)
            }
        }
    }
}
