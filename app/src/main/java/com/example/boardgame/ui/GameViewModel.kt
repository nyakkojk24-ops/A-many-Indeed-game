package com.example.boardgame.ui

import com.example.boardgame.core.WinChecker // 先頭に追加
import com.example.boardgame.ai.CpuPlayer
import com.example.boardgame.core.GameEngine
import com.example.boardgame.core.GamePhase
import com.example.boardgame.core.GameState 
import com.example.boardgame.core.Suit
import com.example.boardgame.core.RuleSet
import com.example.boardgame.core.ScoreCalculator
import com.example.boardgame.core.ScoreResult
import com.example.boardgame.core.Wind
import com.example.boardgame.core.YakuEvaluationResult
import com.example.boardgame.core.YakuEvaluator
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

    /** リーチ宣言ボタンを押して宣言牌を選んでいる状態か */
    private val _isRiichiMode = MutableStateFlow(false)
    val isRiichiMode: StateFlow<Boolean> = _isRiichiMode.asStateFlow()

    init {
        proceedTurnIfNeeded()
    }

    /** 新しい対局を最初から始める */
    fun restartMatch() {
        _lastYakuResult.value = null
        _lastScoreResult.value = null
        _roundResultText.value = drawResultMessage
        _selectedTileId.value = null
        _isRiichiMode.value = false
        _gameState.value = engine.startNewMatch()
        proceedTurnIfNeeded()
    }

    /** リーチボタンのON/OFF切り替え */
    fun toggleRiichiMode() {
        val state = _gameState.value
        val self = state.players.getOrNull(state.currentTurnIndex) ?: return
        if (state.phase != GamePhase.DISCARD_PHASE || self.isCpu || self.isRiichi || self.score < 1000) {
            return
        }
        _isRiichiMode.value = !_isRiichiMode.value
    }

    /** プレイヤーが自分の手牌をタップした時の処理 */
    fun onTileTapped(tileId: Int) {
        val state = _gameState.value
        val currentPlayer = state.players.getOrNull(state.currentTurnIndex) ?: return
        if (state.phase != GamePhase.DISCARD_PHASE || currentPlayer.isCpu) return

        if (_selectedTileId.value == tileId) {
            // 2回目タップで打牌（リーチモードなら宣言打牌）
            _selectedTileId.value = null
            if (_isRiichiMode.value) {
                _isRiichiMode.value = false
                _gameState.value = engine.declareRiichi(state, tileId)
            } else {
                _gameState.value = engine.discardTile(state, tileId)
            }
            handleCpuClaimsIfNeeded()
            proceedTurnIfNeeded()
        } else {
            // 1回目タップで選択
            _selectedTileId.value = tileId
        }
    }

    /** 「ポン」ボタンが押されたとき */
    fun onClaimPon() {
        val state = _gameState.value
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return
        _selectedTileId.value = null
        _gameState.value = engine.performPon(state, seatIndex = 0)
    }
        /** 「チー」ボタンが押されたとき */
    fun onClaimChi(chiIndex: Int = 0) {
        val state = _gameState.value
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return
        _selectedTileId.value = null
        _gameState.value = engine.performChi(state, seatIndex = 0, chiIndex = chiIndex)
    }
        /** 「カン」（大明槓）ボタンが押されたとき */
    fun onClaimKan() {
        val state = _gameState.value
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return
        _selectedTileId.value = null
        _gameState.value = engine.performOpenKan(state, seatIndex = 0)
    }

    /** 「暗槓」ボタンが押されたとき */
    fun onClosedKan(suit: Suit, number: Int) {
        val state = _gameState.value
        if (state.phase != GamePhase.DISCARD_PHASE) return
        _selectedTileId.value = null
        _gameState.value = engine.performClosedKan(state, seatIndex = 0, suit = suit, number = number)
    }

    /** 「加槓」ボタンが押されたとき */
    fun onAddedKan(suit: Suit, number: Int) {
        val state = _gameState.value
        if (state.phase != GamePhase.DISCARD_PHASE) return
        _selectedTileId.value = null
        _gameState.value = engine.performAddedKan(state, seatIndex = 0, suit = suit, number = number)
    }
    private var ronResultMessage = "ロン和了！（おめでとう）"
    private var drawResultMessage = "流局（山終了）"

    /** 個人設定から保存した見出しを反映する */
    fun applyMessages(ronMessage: String, drawMessage: String) {
        ronResultMessage = ronMessage.ifBlank { "ロン和了！（おめでとう）" }
        drawResultMessage = drawMessage.ifBlank { "流局（山終了）" }
        _roundResultText.value = drawResultMessage
    }

    /** 「ロン」ボタンが押されたとき */
    fun onClaimRon() {
        val state = _gameState.value
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return
        val winningTile = state.lastDiscardTile ?: return

        _selectedTileId.value = null
        _roundResultText.value = ronResultMessage

        val nextState = engine.performRon(state, seatIndex = 0)
        _gameState.value = nextState

        val ruleSet = currentRuleSet
        val winner = nextState.players.getOrNull(0)
        if (ruleSet != null && winner != null) {
            val eval = YakuEvaluator.evaluate(
                player = winner,
                winningTile = winningTile,
                state = nextState,
                ruleSet = ruleSet,
                isTsumo = false
            )
            val score = ScoreCalculator.calculate(
                han = eval.totalHan,
                fu = 30, // ひとまず30符固定（あとで符計算を精密化）
                isDealer = (winner.wind == Wind.EAST),
                isTsumo = false,
                yakumanMultiplier = eval.yakumanMultiplier,
                kiriageMangan = ruleSet.scoring.kiriageMangan
            )
            _lastYakuResult.value = eval
            _lastScoreResult.value = score
        }
    }

    /** 自分（seat 0）が現在ツモ和了できるか判定する */
    fun canTsumo(state: GameState = _gameState.value): Boolean {
        if (state.phase != GamePhase.DISCARD_PHASE || state.currentTurnIndex != 0) return false
        val player = state.players.getOrNull(0) ?: return false
        val drawnTile = player.drawnTile ?: return false
        val ruleSet = currentRuleSet ?: return false

        // まず本当に和了形（4面子1雀頭・七対子・国士無双）になっているか確認
        if (!WinChecker.isWinningHand(player.hand + drawnTile, player.melds.size)) {
            return false
        }

        val eval = YakuEvaluator.evaluate(
            player = player,
            winningTile = drawnTile,
            state = state,
            ruleSet = ruleSet,
            isTsumo = true
        )
        return eval.yakuList.isNotEmpty()
    }

    /** 「ツモ」ボタンが押されたとき */
    fun onTsumo() {
        val state = _gameState.value
        if (state.phase != GamePhase.DISCARD_PHASE || state.currentTurnIndex != 0) return
        val winner = state.players.getOrNull(0) ?: return
        val winningTile = winner.drawnTile ?: return
        val ruleSet = currentRuleSet ?: return

        _selectedTileId.value = null
        _roundResultText.value = "ツモ和了！"

        val nextState = engine.performTsumo(state, seatIndex = 0)
        _gameState.value = nextState

        val eval = YakuEvaluator.evaluate(
            player = winner,
            winningTile = winningTile,
            state = nextState,
            ruleSet = ruleSet,
            isTsumo = true
        )
        val score = ScoreCalculator.calculate(
            han = eval.totalHan,
            fu = 30, // ひとまず30符固定（あとで符計算を精密化）
            isDealer = (winner.wind == Wind.EAST),
            isTsumo = true,
            yakumanMultiplier = eval.yakumanMultiplier,
            kiriageMangan = ruleSet.scoring.kiriageMangan
        )
        _lastYakuResult.value = eval
        _lastScoreResult.value = score
    }


    /** 「スキップ」ボタンが押されたとき */
    fun onClaimSkip() {
        val state = _gameState.value
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return
        _gameState.value = engine.skipClaim(state)
        proceedTurnIfNeeded()
    }

    /** 必要に応じて自動でツモ・CPU打牌を進める */
    private fun proceedTurnIfNeeded() {
        scope.launch {
            while (true) {
                val state = _gameState.value
                if (state.phase == GamePhase.ROUND_END ||
                    state.phase == GamePhase.MATCH_END ||
                    state.phase == GamePhase.CLAIM_WAIT_PHASE
                ) {
                    break
                }

                if (state.phase == GamePhase.DRAW_PHASE) {
                    _gameState.value = engine.drawTile(state)
                    continue
                }

                val currentPlayer = state.players.getOrNull(state.currentTurnIndex) ?: break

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
                handleCpuClaimsIfNeeded()
            }
        }
    }
    /** 捨て牌のあと、CPUがロンまたはポンできるなら実行する（trueを返したら割り込み発生） */
    private fun handleCpuClaimsIfNeeded(): Boolean {
        val state = _gameState.value
        if (state.phase == GamePhase.CLAIM_WAIT_PHASE ||
            state.phase == GamePhase.ROUND_END ||
            state.phase == GamePhase.MATCH_END
        ) return false

        val discarder = state.lastDiscardPlayerIndex ?: return false
        val cpuSeats = state.players.filter { it.isCpu && it.seatIndex != discarder }

        // 1. まずロンを最優先でチェック
        for (cpu in cpuSeats) {
            val claim = cpuPlayer.chooseClaim(state, cpu.seatIndex) ?: continue
            if (claim.type == com.example.boardgame.core.ClaimType.RON) {
                val discard = state.lastDiscardTile ?: continue
                _roundResultText.value = "${cpu.name} がロン和了！"
                _gameState.value = state.copy(phase = GamePhase.ROUND_END)
                return true
            }
        }

        // 2. ロンがいなければポンをチェック
        for (cpu in cpuSeats) {
            val claim = cpuPlayer.chooseClaim(state, cpu.seatIndex) ?: continue
            if (claim.type == com.example.boardgame.core.ClaimType.PON) {
                _gameState.value = engine.performPon(state, cpu.seatIndex)
                return true
            }
        }

        return false
    }
    
        private var currentRuleSet: RuleSet? = null

    private val _roundResultText = MutableStateFlow("流局（山終了）")
    val roundResultText: StateFlow<String> = _roundResultText.asStateFlow()

    /** 和了時の役判定結果（流局時は null） */
    private val _lastYakuResult = MutableStateFlow<YakuEvaluationResult?>(null)
    val lastYakuResult: StateFlow<YakuEvaluationResult?> = _lastYakuResult.asStateFlow()

    /** 和了時の点数計算結果（流局時は null） */
    private val _lastScoreResult = MutableStateFlow<ScoreResult?>(null)
    val lastScoreResult: StateFlow<ScoreResult?> = _lastScoreResult.asStateFlow()

    /** JSONから読み込んだルールセットをセットする */
    fun setRuleSet(ruleSet: RuleSet) {
        currentRuleSet = ruleSet
        engine.setTableRule(ruleSet.table)
    }
    /** 現在のルールで北抜きが有効か */
    fun isNorthDoraEnabled(): Boolean = currentRuleSet?.table?.northDora == true

    /** 「北抜き」ボタンが押されたとき */
    fun onNorthDora() {
        val state = _gameState.value
        if (state.phase != GamePhase.DISCARD_PHASE || state.currentTurnIndex != 0) return
        _selectedTileId.value = null
        _gameState.value = engine.performNorthDora(state, seatIndex = 0)
    }

}
