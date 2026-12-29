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
                if (_selectedTileId.value == tileId) {
            // 2回目タップで打牌（リーチモードなら宣言打牌）
            _selectedTileId.value = null
            if (_isRiichiMode.value) {
                _isRiichiMode.value = false
                _gameState.value = engine.declareRiichi(state, tileId)
            } else {
                _gameState.value = engine.discardTile(state, tileId)
            }
            proceedTurnIfNeeded()
        } else {
            _selectedTileId.value = tileId
        }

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
            /** 「ポン」ボタンが押されたとき */
    fun onClaimPon() {
        val state = _gameState.value
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return
        _selectedTileId.value = null
        _gameState.value = engine.performPon(state, seatIndex = 0)
    }

    /** 「スキップ」ボタンが押されたとき */
    fun onClaimSkip() {
        val state = _gameState.value
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return
        _gameState.value = engine.skipClaim(state)
        proceedTurnIfNeeded()
    }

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
                                // 人間かつリーチしていない時だけ入力待ちにする
                if (!currentPlayer.isCpu && !currentPlayer.isRiichi) {
                    break
                }

                // CPUまたはリーチ中なら少し待ってからツモ切りする
                delay(300)
                val discardId = if (currentPlayer.isCpu) {
                    cpuPlayer.chooseDiscardTileId(_gameState.value)
                } else {
                    currentPlayer.drawnTile?.id
                } ?: break
                _gameState.value = engine.discardTile(_gameState.value, discardId)
            }
                            if (state.phase == GamePhase.ROUND_END ||
                    state.phase == GamePhase.MATCH_END ||
                    state.phase == GamePhase.CLAIM_WAIT_PHASE
                ) {
                    break
                }
        }
    }
        /** リーチ宣言ボタンを押して宣言牌を選んでいる状態か */
    private val _isRiichiMode = MutableStateFlow(false)
    val isRiichiMode: StateFlow<Boolean> = _isRiichiMode.asStateFlow()

    /** リーチボタンのON/OFF切り替え */
    fun toggleRiichiMode() {
        val state = _gameState.value
        val self = state.players.getOrNull(state.currentTurnIndex) ?: return
        if (state.phase != GamePhase.DISCARD_PHASE || self.isCpu || self.isRiichi || self.score < 1000) {
            return
        }
        _isRiichiMode.value = !_isRiichiMode.value
    }

}
