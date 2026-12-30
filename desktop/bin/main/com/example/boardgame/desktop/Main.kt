package com.example.boardgame.desktop

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.boardgame.ui.GameScreen
import com.example.boardgame.ui.GameViewModel

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Mahjong (Desktop)",
        state = rememberWindowState(width = 1280.dp, height = 720.dp)
    ) {
        val viewModel = remember {
            val settings = DesktopUserSettings()
            val ruleSet = DesktopYakuRuleLoader.load(settings.ruleFileName)
            GameViewModel().apply {
                setRuleSet(ruleSet)
                applyMessages(settings.ronMessage, settings.drawMessage)
            }
        }

        GameScreen(viewModel = viewModel)
    }
}