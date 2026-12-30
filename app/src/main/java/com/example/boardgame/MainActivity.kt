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
        gameViewModel.applyMessages(settings.ronMessage, settings.drawMessage)
        gameViewModel.setRuleSet(YakuRuleLoader.load(this, settings.ruleFileName))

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
                            initialRuleFile = settings.ruleFileName,
                            onSave = { ronMsg, drawMsg, ruleFile ->
                                settings.ronMessage = ronMsg
                                settings.drawMessage = drawMsg
                                settings.ruleFileName = ruleFile
                                gameViewModel.applyMessages(settings.ronMessage, settings.drawMessage)
                                gameViewModel.setRuleSet(YakuRuleLoader.load(this, ruleFile))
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

