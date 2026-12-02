package com.koidio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.health.connect.client.PermissionController
import com.koidio.app.data.HealthConnectManager
import com.koidio.app.ui.KoidioApp
import com.koidio.app.ui.KoidioViewModel
import com.koidio.app.ui.theme.KoidioTheme

class MainActivity : ComponentActivity() {

    private val viewModel: KoidioViewModel by viewModels {
        val app = application as KoidioApplication
        KoidioViewModel.Factory(app.pondRepository)
    }

    private val requestHealthPermissions = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { _ ->
        viewModel.onHealthConnectPermissionsResult()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KoidioTheme {
                KoidioApp(
                    viewModel = viewModel,
                    onRequestHealthConnectPermissions = {
                        requestHealthPermissions.launch(HealthConnectManager.REQUIRED_PERMISSIONS)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkHealthConnectStatus()
        viewModel.refreshData()
    }
}
