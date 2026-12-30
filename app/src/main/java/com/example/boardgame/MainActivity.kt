package com.example.boardgame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.boardgame.core.UserSettings
import com.example.boardgame.ui.GameScreen
import com.example.boardgame.ui.GameViewModel
import com.example.boardgame.ui.MenuScreen
import com.example.boardgame.ui.SettingsScreen
import com.example.boardgame.core.YakuRuleLoader


private enum class AppScreen {
    MENU,
    SETTINGS,
    GAME
}

class MainActivity : ComponentActivity() {
    private val gameViewModel = GameViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = UserSettings(this)
        val ruleSet = YakuRuleLoader.load(this, "Japan_majang.json")
        gameViewModel.setRuleSet(ruleSet)
        gameViewModel.applyMessages(settings.ronMessage, settings.drawMessage)

        setContent {
            MaterialTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.MENU) }

                when (currentScreen) {
                    AppScreen.MENU -> {
                        MenuScreen(
                            onStartGame = {
                                gameViewModel.restartMatch()
                                currentScreen = AppScreen.GAME
                            },
                            onOpenSettings = {
                                currentScreen = AppScreen.SETTINGS
                            }
                        )
                    }
                    AppScreen.SETTINGS -> {
                        SettingsScreen(
                            initialRonMessage = settings.ronMessage,
                            initialDrawMessage = settings.drawMessage,
                            onSave = { ronMsg, drawMsg ->
                                settings.ronMessage = ronMsg
                                settings.drawMessage = drawMsg
                                gameViewModel.applyMessages(settings.ronMessage, settings.drawMessage)
                                currentScreen = AppScreen.MENU
                            },
                            onBack = {
                                currentScreen = AppScreen.MENU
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

