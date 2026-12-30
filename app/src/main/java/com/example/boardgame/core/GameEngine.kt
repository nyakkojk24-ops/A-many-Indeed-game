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
        val deadWall = shuffled.takeLast(14)
        val liveWall = shuffled.dropLast(14).toMutableList()
        val doraIndicators = listOf(deadWall[4])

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

    /** リーチを宣言して牌を1枚捨てる */
    fun declareRiichi(state: GameState, tileId: Int): GameState {
        if (state.phase != GamePhase.DISCARD_PHASE) return state

        val currentPlayer = state.players[state.currentTurnIndex]
        if (currentPlayer.isRiichi || currentPlayer.score < 1000) return state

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
        return discardTile(riichiState, tileId)
    }

    /** 手番プレイヤーが牌を1枚捨てる */
    fun discardTile(state: GameState, tileId: Int): GameState {
        if (state.phase != GamePhase.DISCARD_PHASE) return state

        val currentPlayer = state.players[state.currentTurnIndex]
        val drawn = currentPlayer.drawnTile

        val discardTile: Tile
        val newHand: List<Tile>

        if (drawn != null && drawn.id == tileId) {
            discardTile = drawn
            newHand = currentPlayer.hand
        } else {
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

        val baseNextState = state.copy(
            players = updatedPlayers,
            lastDiscardTile = discardTile,
            lastDiscardPlayerIndex = currentPlayer.seatIndex
        )

        // 自分（seat 0）が他家の捨て牌にアクションできる場合は割り込み待ちにする
        if (currentPlayer.seatIndex != 0 && state.wall.isNotEmpty()) {
            val selfClaims = ClaimHelper.getAvailableClaims(baseNextState, 0)
            if (selfClaims.any { it.type == ClaimType.RON || it.type == ClaimType.PON }) {
                return baseNextState.copy(phase = GamePhase.CLAIM_WAIT_PHASE)
            }
        }



        val nextTurn = (state.currentTurnIndex + 1) % 4
        val nextPhase = if (state.wall.isEmpty()) GamePhase.ROUND_END else GamePhase.DRAW_PHASE

        return baseNextState.copy(
            phase = nextPhase,
            currentTurnIndex = nextTurn
        )
    }

    /** 鳴き・ロンをスキップして通常どおり次の人のツモへ進める */
    fun skipClaim(state: GameState): GameState {
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return state
        val discarder = state.lastDiscardPlayerIndex ?: state.currentTurnIndex
        val nextTurn = (discarder + 1) % 4
        val nextPhase = if (state.wall.isEmpty()) GamePhase.ROUND_END else GamePhase.DRAW_PHASE
        return state.copy(
            phase = nextPhase,
            currentTurnIndex = nextTurn
        )
    }

    /** ポンを実行し、ツモを挟まず自分の打牌フェーズへ移る */
    fun performPon(state: GameState, seatIndex: Int): GameState {
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return state
        val discard = state.lastDiscardTile ?: return state
        val discarder = state.lastDiscardPlayerIndex ?: return state

        val claims = ClaimHelper.getAvailableClaims(state, seatIndex)
        val ponOption = claims.firstOrNull { it.type == ClaimType.PON } ?: return state

        val usedIds = ponOption.tilesFromHand.map { it.id }.toSet()

        val updatedPlayers = state.players.map { player ->
            when (player.seatIndex) {
                seatIndex -> {
                    val newMeld = Meld(
                        type = MeldType.PON,
                        tiles = ponOption.tilesFromHand + discard,
                        calledFromIndex = discarder
                    )
                    player.copy(
                        hand = player.hand.filterNot { it.id in usedIds },
                        drawnTile = null,
                        melds = player.melds + newMeld
                    )
                }
                discarder -> {
                    player.copy(
                        discards = if (player.discards.lastOrNull()?.id == discard.id) {
                            player.discards.dropLast(1)
                        } else {
                            player.discards
                        }
                    )
                }
                else -> player
            }
        }

        return state.copy(
            phase = GamePhase.DISCARD_PHASE,
            players = updatedPlayers,
            currentTurnIndex = seatIndex,
            lastDiscardTile = null,
            lastDiscardPlayerIndex = null
        )
    }
    /** ロン和了を実行して1局を終了する */
    fun performRon(state: GameState, seatIndex: Int): GameState {
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return state
        val claims = ClaimHelper.getAvailableClaims(state, seatIndex)
        if (claims.none { it.type == ClaimType.RON }) return state

        return state.copy(
            phase = GamePhase.ROUND_END,
            currentTurnIndex = seatIndex
        )
    }
}
