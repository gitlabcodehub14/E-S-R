package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.client.ui.screens.AuthScreen
import com.example.client.ui.screens.GameScreen
import com.example.client.ui.screens.LoadingScreen
import com.example.client.ui.theme.MyApplicationTheme
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.ScreenFlowState

class MainActivity : ComponentActivity() {
  private val viewModel: GameViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          val screenFlow by viewModel.screenFlow.collectAsState()
          when (screenFlow) {
            ScreenFlowState.LOGIN -> AuthScreen(viewModel = viewModel)
            ScreenFlowState.LOADING -> LoadingScreen(viewModel = viewModel)
            ScreenFlowState.IN_GAME -> GameScreen(viewModel = viewModel)
          }
        }
      }
    }
  }

  override fun onPause() {
    viewModel.onLifecycleDisconnect()
    super.onPause()
  }

  override fun onStop() {
    viewModel.onLifecycleDisconnect()
    super.onStop()
  }
}
