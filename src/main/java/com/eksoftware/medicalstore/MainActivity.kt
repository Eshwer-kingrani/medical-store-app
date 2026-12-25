package com.eksoftware.medicalstore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eksoftware.medicalstore.ui.navigation.AppNavHost
import com.eksoftware.medicalstore.ui.theme.MedicalStoreTheme
import com.eksoftware.medicalstore.ui.viewmodel.StoreViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MedicalStoreTheme {
                val storeViewModel: StoreViewModel = viewModel()
                AppNavHost(viewModel = storeViewModel)
            }
        }
    }
}
