package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.core.MindCareAppContainer
import com.example.core.designsystem.MindCareTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private lateinit var appContainer: MindCareAppContainer

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    // Protection anti-capture en production ; désactivée en debug pour permettre l'aperçu émulateur
    if (!BuildConfig.DEBUG) {
      window.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE,
      )
    }

    appContainer = MindCareAppContainer(applicationContext)
    appContainer.startNetworkMonitoring()

    setContent {
      MindCareTheme {
        MindCareAppRoot(container = appContainer)
      }
    }
  }

  override fun onStart() {
    super.onStart()
    appContainer.appScope.launch {
      val state = runCatching { appContainer.clinicStore.read() }.getOrNull()
      if (state != null && !state.sessionCookie.isNullOrBlank()) {
        appContainer.realtimeClient.start()
      }
    }
  }

  override fun onStop() {
    super.onStop()
    appContainer.realtimeClient.stop()
  }
}
