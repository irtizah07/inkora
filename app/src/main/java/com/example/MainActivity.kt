package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PreferencesManager
import com.example.ui.InkoraApp
import com.example.ui.InkoraViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val initialDark = PreferencesManager(applicationContext).getInitialSnapshot().isDarkTheme
    applyEdgeToEdge(initialDark)

    setContent {
      val viewModel: InkoraViewModel = viewModel()
      val prefs by viewModel.preferences.collectAsStateWithLifecycle()

      LaunchedEffect(prefs.isDarkTheme) {
        applyEdgeToEdge(prefs.isDarkTheme)
      }

      InkoraApp(viewModel = viewModel)
    }
  }

  private fun applyEdgeToEdge(isDark: Boolean) {
    val style =
      if (isDark) {
        SystemBarStyle.dark(Color.TRANSPARENT)
      } else {
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
      }
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
  }
}
