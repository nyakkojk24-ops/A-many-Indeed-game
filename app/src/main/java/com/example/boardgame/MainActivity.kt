package com.example.boardgame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.boardgame.ui.GameScreen
import com.example.boardgame.ui.GameViewModel
import com.example.boardgame.ui.MenuScreen

private enum class AppScreen {
    MENU,
    GAME
}

class MainActivity : ComponentActivity() {
    private val gameViewModel = GameViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.MENU) }

                when (currentScreen) {
                    AppScreen.MENU -> {
                        MenuScreen(
                            onStartGame = {
                                gameViewModel.restartMatch()
                                currentScreen = AppScreen.GAME
                            }
                        )
                    }
                    AppScreen.GAME -> {
                        GameScreen(viewModel = gameViewModel)
                    }
                }
            }
        }
    }
}
