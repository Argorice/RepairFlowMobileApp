package com.argorice.repairflow

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.argorice.repairflow.ui.shell.RepairFlowRoot
import com.argorice.repairflow.ui.theme.RepairFlowTheme

/** AppCompat activity so that in-app language and theme switches work on every Android version. */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as RepairFlowApp).container

        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                RepairFlowTheme {
                    RepairFlowRoot()
                }
            }
        }
    }
}
