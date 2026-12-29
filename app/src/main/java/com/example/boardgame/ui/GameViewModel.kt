package com.example.boardgame.ui

import com.example.boardgame.ai.CpuPlayer
import com.example.boardgame.core.GameEngine
import com.example.boardgame.core.GamePhase
import com.example.boardgame.core.GameState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel {
    private val engine = GameEngine(useRedDora = true)
    private val cpuPlayer = CpuPlayer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _gameState = MutableStateFlow(engine.startNewMatch())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _selectedTileId = MutableStateFlow<Int?>(null)
    val selectedTileId: StateFlow<Int?> = _selectedTileId.asStateFlow()

    init {
        proceedTurnIfNeeded()
    }

    fun restartMatch() {
        _selectedTileId.value = null
        _gameState.value = engine.startNewMatch()
        proceedTurnIfNeeded()
    }

    fun onTileTapped(tileId: Int) {
        val state = _gameState.value
        val currentPlayer = state.players.getOrNull(state.currentTurnIndex) ?: return
        if (state.phase != GamePhase.DISCARD_PHASE || currentPlayer.isCpu) return

        if (_selectedTileId.value == tileId) {
            _selectedTileId.value = null
            _gameState.value = engine.discardTile(state, tileId)
            proceedTurnIfNeeded()
        } else {
            _selectedTileId.value = tileId
        }
    }

    private fun proceedTurnIfNeeded() {
        scope.launch {
            while (true) {
                val state = _gameState.value
                if (state.phase == GamePhase.ROUND_END || state.phase == GamePhase.MATCH_END) {
                    break
                }
                if (state.phase == GamePhase.DRAW_PHASE) {
                    _gameState.value = engine.drawTile(state)
                    continue
                }
                val currentPlayer = state.players.getOrNull(state.currentTurnIndex) ?: break
                if (!currentPlayer.isCpu) {
                    break
                }
                delay(300)
                val discardId = cpuPlayer.chooseDiscardTileId(_gameState.value) ?: break
                _gameState.value = engine.discardTile(_gameState.value, discardId)
            }
        }
    }
}
