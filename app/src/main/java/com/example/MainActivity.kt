package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.game.DataStoreGameStatsStore
import com.example.game.ProceduralSoundPlayer
import com.example.game.SnakeGameViewModel
import com.example.ui.SnakeGameScreen
import com.example.ui.theme.Serpent3DTheme

class MainActivity : ComponentActivity() {
  private val gameViewModel: SnakeGameViewModel by viewModels {
    SnakeGameViewModel.Factory(
      statsStore = DataStoreGameStatsStore(applicationContext),
      soundPlayer = ProceduralSoundPlayer(),
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      Serpent3DTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
          SnakeGameScreen(viewModel = gameViewModel)
        }
      }
    }
  }
}
