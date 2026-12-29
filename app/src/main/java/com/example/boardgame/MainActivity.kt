package com.example.boardgame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.example.boardgame.ui.GameScreen
import com.example.boardgame.ui.GameViewModel

class MainActivity : ComponentActivity() {
    private val gameViewModel = GameViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                GameScreen(viewModel = gameViewModel)
            }
        }
    }
}
