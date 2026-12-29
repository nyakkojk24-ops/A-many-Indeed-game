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

    /** 画面で選択中（1回目タップで少し浮いている）の牌ID */
    private val _selectedTileId = MutableStateFlow<Int?>(null)
    val selectedTileId: StateFlow<Int?> = _selectedTileId.asStateFlow()

    init {
        // 対局開始直後のツモを進める
        proceedTurnIfNeeded()
    }

    /** 新しい対局を最初から始める */
    fun restartMatch() {
        _selectedTileId.value = null
        _gameState.value = engine.startNewMatch()
        proceedTurnIfNeeded()
    }

    /**
     * プレイヤーが自分の手牌をタップした時の処理
     * ・1回目タップ：その牌を選択状態にする
     * ・2回目タップ（同じ牌）：その牌を捨てる
     */
    fun onTileTapped(tileId: Int) {
        val state = _gameState.value
        val currentPlayer = state.players.getOrNull(state.currentTurnIndex) ?: return

        // 自分の打牌フェーズ以外は操作を受け付けない
        if (state.phase != GamePhase.DISCARD_PHASE || currentPlayer.isCpu) return

        if (_selectedTileId.value == tileId) {
            // 2回目タップで打牌
            _selectedTileId.value = null
            _gameState.value = engine.discardTile(state, tileId)
            proceedTurnIfNeeded()
        } else {
            // 1回目タップで選択
            _selectedTileId.value = tileId
        }
    }

    /** 必要に応じて自動でツモ・CPU打牌を進める */
    private fun proceedTurnIfNeeded() {
        scope.launch {
            while (true) {
                val state = _gameState.value
                if (state.phase == GamePhase.ROUND_END || state.phase == GamePhase.MATCH_END) {
                    break
                }

                // ツモフェーズなら山から1枚引く
                if (state.phase == GamePhase.DRAW_PHASE) {
                    _gameState.value = engine.drawTile(state)
                    continue
                }

                val currentPlayer = state.players.getOrNull(state.currentTurnIndex) ?: break

                // 人間の打牌フェーズになったら入力待ちでループを抜ける
                if (!currentPlayer.isCpu) {
                    break
                }

                // CPUなら少し待ってからツモ切りする
                delay(300)
                val discardId = cpuPlayer.chooseDiscardTileId(_gameState.value) ?: break
                _gameState.value = engine.discardTile(_gameState.value, discardId)
            }
        }
    }
}
