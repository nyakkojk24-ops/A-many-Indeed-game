package com.example.boardgame.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.boardgame.ui.GameScreen
import com.example.boardgame.ui.GameViewModel
import com.example.boardgame.ui.SettingsScreen

private enum class DesktopScreen {
    GAME,
    SETTINGS
}

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Mahjong (Desktop)",
        state = rememberWindowState(width = 1280.dp, height = 720.dp)
    ) {
        val settings = remember { DesktopUserSettings() }
        val viewModel = remember {
            val ruleSet = DesktopYakuRuleLoader.load(settings.ruleFileName)
            GameViewModel().apply {
                setRuleSet(ruleSet)
                applyMessages(settings.ronMessage, settings.drawMessage)
            }
        }
        var currentScreen by remember { mutableStateOf(DesktopScreen.GAME) }

        when (currentScreen) {
            DesktopScreen.GAME -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    GameScreen(viewModel = viewModel)

                    // 右上に設定画面を開くボタンを配置
                    Button(
                        onClick = { currentScreen = DesktopScreen.SETTINGS },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF263238)
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Text("設定", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            DesktopScreen.SETTINGS -> {
                SettingsScreen(
                    initialRonMessage = settings.ronMessage,
                    initialDrawMessage = settings.drawMessage,
                    initialRuleFile = settings.ruleFileName,
                    onSave = { ronMsg, drawMsg, ruleFile ->
                        settings.ronMessage = ronMsg
                        settings.drawMessage = drawMsg
                        settings.ruleFileName = ruleFile
                        viewModel.applyMessages(settings.ronMessage, settings.drawMessage)
                        viewModel.setRuleSet(DesktopYakuRuleLoader.load(ruleFile))
                        currentScreen = DesktopScreen.GAME
                    },
                    onBack = {
                        currentScreen = DesktopScreen.GAME
                    }
                )
            }
        }
    }
}