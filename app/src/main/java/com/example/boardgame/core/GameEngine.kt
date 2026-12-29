package com.example.boardgame.core

import kotlin.random.Random

class GameEngine(
    private val useRedDora: Boolean = true,
    private val random: Random = Random.Default
) {
    /** 対局の初期状態（プレイヤー4人＋東1局開始）を作る */
    fun startNewMatch(playerNames: List<String> = listOf("あなた", "CPU 1", "CPU 2", "CPU 3")): GameState {
        require(playerNames.size == 4) { "プレイヤーは4人必要です" }

        val winds = listOf(Wind.EAST, Wind.SOUTH, Wind.WEST, Wind.NORTH)
        val players = playerNames.mapIndexed { index, name ->
            PlayerState(
                seatIndex = index,
                name = name,
                isCpu = index != 0,
                wind = winds[index],
                score = 25000
            )
        }

        val initialState = GameState(
            phase = GamePhase.WAITING,
            roundWind = Wind.EAST,
            roundNumber = 1,
            players = players
        )
        return startRound(initialState, dealerIndex = 0)
    }

    /** 1局を開始する（洗牌・王牌切り分け・配牌・親の第一ツモ前まで） */
    fun startRound(state: GameState, dealerIndex: Int = 0): GameState {
        val shuffled = Tile.createFullSet(useRedDora).shuffled(random)

        // 末尾14枚を王牌、残りをツモ山に分ける
        val deadWall = shuffled.takeLast(14)
        val liveWall = shuffled.dropLast(14).toMutableList()

        // ドラ表示牌（王牌の5枚目、index 4）
        val doraIndicators = listOf(deadWall[4])

        // 4人に13枚ずつ配牌して理牌する
        val dealtPlayers = state.players.map { player ->
            val hand = MutableList(13) { liveWall.removeAt(0) }.sorted()
            player.copy(
                hand = hand,
                drawnTile = null,
                discards = emptyList(),
                melds = emptyList(),
                isRiichi = false
            )
        }

        return state.copy(
            phase = GamePhase.DRAW_PHASE,
            players = dealtPlayers,
            currentTurnIndex = dealerIndex,
            wall = liveWall,
            deadWall = deadWall,
            doraIndicators = doraIndicators,
            lastDiscardTile = null,
            lastDiscardPlayerIndex = null
        )
    }

    /** 現在の手番プレイヤーが山から1枚ツモる */
    fun drawTile(state: GameState): GameState {
        if (state.phase != GamePhase.DRAW_PHASE) return state

        // 山が尽きたら流局
        if (state.wall.isEmpty()) {
            return state.copy(phase = GamePhase.ROUND_END)
        }

        val drawn = state.wall.first()
        val remainingWall = state.wall.drop(1)

        val updatedPlayers = state.players.map { player ->
            if (player.seatIndex == state.currentTurnIndex) {
                player.copy(drawnTile = drawn)
            } else {
                player
            }
        }

        return state.copy(
            phase = GamePhase.DISCARD_PHASE,
            players = updatedPlayers,
            wall = remainingWall
        )
    }

    /**
     * 手番プレイヤーが牌を1枚捨てる
     * @param tileId 捨てる牌の id（hand または drawnTile に含まれる牌）
     */
    fun discardTile(state: GameState, tileId: Int): GameState {
        if (state.phase != GamePhase.DISCARD_PHASE) return state

        val currentPlayer = state.players[state.currentTurnIndex]
        val drawn = currentPlayer.drawnTile

        val discardTile: Tile
        val newHand: List<Tile>

        if (drawn != null && drawn.id == tileId) {
            // ツモ切り
            discardTile = drawn
            newHand = currentPlayer.hand
        } else {
            // 手出し（手牌から捨てて、ツモ牌を手牌に戻して理牌）
            val target = currentPlayer.hand.find { it.id == tileId } ?: return state
            discardTile = target
            newHand = currentPlayer.hand
                .filterNot { it.id == tileId }
                .let { list -> if (drawn != null) list + drawn else list }
                .sorted()
        }

        val updatedPlayer = currentPlayer.copy(
            hand = newHand,
            drawnTile = null,
            discards = currentPlayer.discards + discardTile
        )

        val updatedPlayers = state.players.map { player ->
            if (player.seatIndex == currentPlayer.seatIndex) updatedPlayer else player
        }

        // Phase 3 でここに「他家のロン・鳴き確認 (CLAIM_WAIT_PHASE)」を挟む
        val baseNextState = state.copy(
            players = updatedPlayers,
            lastDiscardTile = discardTile,
            lastDiscardPlayerIndex = currentPlayer.seatIndex
        )

        // 自分（seat 0）が他家の捨て牌をポンできる場合は割り込み待ちにする
        if (currentPlayer.seatIndex != 0 && state.wall.isNotEmpty()) {
            val selfClaims = ClaimHelper.getAvailableClaims(baseNextState, 0)
            if (selfClaims.any { it.type == ClaimType.PON }) {
                return baseNextState.copy(phase = GamePhase.CLAIM_WAIT_PHASE)
            }
        }

        val nextTurn = (state.currentTurnIndex + 1) % 4
        val nextPhase = if (state.wall.isEmpty()) GamePhase.ROUND_END else GamePhase.DRAW_PHASE

        return baseNextState.copy(
            phase = nextPhase,
            currentTurnIndex = nextTurn
        )

        return state.copy(
            phase = nextPhase,
            players = updatedPlayers,
            currentTurnIndex = nextTurn,
            lastDiscardTile = discardTile,
            lastDiscardPlayerIndex = currentPlayer.seatIndex
        )
    }

        /** リーチを宣言して牌を1枚捨てる */
    fun declareRiichi(state: GameState, tileId: Int): GameState {
        if (state.phase != GamePhase.DISCARD_PHASE) return state

        val currentPlayer = state.players[state.currentTurnIndex]
        if (currentPlayer.isRiichi || currentPlayer.score < 1000) return state

        // 先にリーチ状態にして1000点を供託へ移す
        val updatedPlayers = state.players.map { player ->
            if (player.seatIndex == currentPlayer.seatIndex) {
                player.copy(
                    score = player.score - 1000,
                    isRiichi = true
                )
            } else {
                player
            }
        }

        val riichiState = state.copy(
            players = updatedPlayers,
            riichiSticks = state.riichiSticks + 1
        )

        // 宣言牌を捨てる
        return discardTile(riichiState, tileId)
    }

}
