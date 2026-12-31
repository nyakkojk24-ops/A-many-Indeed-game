package com.example.boardgame.core

import kotlin.random.Random

class GameEngine(
    private val useRedDora: Boolean = true,
    private val random: Random = Random.Default
) {
    private var tableRule: TableRule = TableRule()

    fun setTableRule(rule: TableRule) {
        tableRule = rule
    }
    /** 対局の初期状態（プレイヤー4人＋東1局開始）を作る */
    fun startNewMatch(playerNames: List<String>? = null): GameState {
        val count = tableRule.playerCount
        val names = playerNames ?: if (count == 3) {
            listOf("あなた", "CPU 1", "CPU 2")
        } else {
            listOf("あなた", "CPU 1", "CPU 2", "CPU 3")
        }
        require(names.size == count) { "プレイヤーは${count}人必要です" }

        val winds = listOf(Wind.EAST, Wind.SOUTH, Wind.WEST, Wind.NORTH).take(count)
        val initialScore = if (count == 3) 35000 else 25000
        val players = names.mapIndexed { index, name ->
            PlayerState(
                seatIndex = index,
                name = name,
                isCpu = index != 0,
                wind = winds[index],
                score = initialScore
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
        val baseTiles = Tile.createFullSet(useRedDora).filterNot { tile ->
            tile.suit == Suit.MAN && tile.number in tableRule.excludeManzu
        }
        val shuffled = baseTiles.shuffled(random)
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
            val selfClaims = ClaimHelper.getAvailableClaims(
                baseNextState,
                0,
                allowChi = tableRule.allowChi
            )
            if (selfClaims.isNotEmpty()) {
                return baseNextState.copy(phase = GamePhase.CLAIM_WAIT_PHASE)
            }
        }

        val nextTurn = (state.currentTurnIndex + 1) % state.players.size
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
        val nextTurn = (discarder + 1) % state.players.size
        val nextPhase = if (state.wall.isEmpty()) GamePhase.ROUND_END else GamePhase.DRAW_PHASE
        return state.copy(
            phase = nextPhase,
            currentTurnIndex = nextTurn
        )
    }

    /** ポンを実行し、ツモを挟まず自分の打牌フェーズへ移る */
    fun performPon(state: GameState, seatIndex: Int): GameState {
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE &&
            state.phase != GamePhase.DRAW_PHASE
        ) return state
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

    /** チーを実行し、ツモを挟まず自分の打牌フェーズへ移る */
    fun performChi(state: GameState, seatIndex: Int, chiIndex: Int = 0): GameState {
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return state
        val discard = state.lastDiscardTile ?: return state
        val discarder = state.lastDiscardPlayerIndex ?: return state

        val chiOptions = ClaimHelper.getAvailableClaims(state, seatIndex)
            .filter { it.type == ClaimType.CHI }
        val chiOption = chiOptions.getOrNull(chiIndex) ?: return state

        val usedIds = chiOption.tilesFromHand.map { it.id }.toSet()

        val updatedPlayers = state.players.map { player ->
            when (player.seatIndex) {
                seatIndex -> {
                    val newMeld = Meld(
                        type = MeldType.CHI,
                        tiles = (chiOption.tilesFromHand + discard).sorted(),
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
        /** 現在の卓全体のカン回数（0〜4）を数える */
    private fun totalKanCount(state: GameState): Int {
        return state.players.sumOf { player ->
            player.melds.count {
                it.type == MeldType.OPEN_KAN ||
                it.type == MeldType.CLOSED_KAN ||
                it.type == MeldType.ADDED_KAN
            }
        }
    }

    /** ツモ和了を実行してラウンドを終了する */
    fun performTsumo(state: GameState, seatIndex: Int): GameState {
        if (state.phase != GamePhase.DISCARD_PHASE || state.currentTurnIndex != seatIndex) {
            return state
        }
        val player = state.players.getOrNull(seatIndex) ?: return state
        if (player.drawnTile == null) return state

        // リーチ中なら、現在の表ドラ数と同じだけ裏ドラ表示牌をめくる
        val newUraDora = if (player.isRiichi) {
            state.doraIndicators.indices.mapNotNull { i ->
                state.deadWall.getOrNull(5 + i * 2)
            }
        } else {
            state.uraDoraIndicators
        }

        return state.copy(
            phase = GamePhase.ROUND_END,
            uraDoraIndicators = newUraDora
        )
    }

    /** 大明槓（ミンカン）：他家の捨て牌をカンして嶺上牌を引き、新ドラをめくる */
    fun performOpenKan(state: GameState, seatIndex: Int): GameState {
        if (state.phase != GamePhase.CLAIM_WAIT_PHASE) return state
        val kanCount = totalKanCount(state)
        if (kanCount >= 4 || state.wall.isEmpty()) return state

        val discard = state.lastDiscardTile ?: return state
        val discarder = state.lastDiscardPlayerIndex ?: return state
        val claims = ClaimHelper.getAvailableClaims(state, seatIndex)
        val kanOption = claims.firstOrNull { it.type == ClaimType.OPEN_KAN } ?: return state

        val usedIds = kanOption.tilesFromHand.map { it.id }.toSet()
        val rinshanTile = state.deadWall.getOrNull(kanCount) ?: return state

        val updatedPlayers = state.players.map { player ->
            when (player.seatIndex) {
                seatIndex -> {
                    val newMeld = Meld(
                        type = MeldType.OPEN_KAN,
                        tiles = kanOption.tilesFromHand + discard,
                        calledFromIndex = discarder
                    )
                    player.copy(
                        hand = player.hand.filterNot { it.id in usedIds },
                        drawnTile = rinshanTile,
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

        val afterKan = state.copy(
            phase = GamePhase.DISCARD_PHASE,
            players = updatedPlayers,
            currentTurnIndex = seatIndex,
            wall = state.wall.dropLast(1),
            lastDiscardTile = null,
            lastDiscardPlayerIndex = null
        )
        return revealNextKanDora(afterKan)
    }

    /** 暗槓（アンカン）：自分のターンで同じ牌4枚をカンする（門前維持） */
    fun performClosedKan(state: GameState, seatIndex: Int, suit: Suit, number: Int): GameState {
        if (state.phase != GamePhase.DISCARD_PHASE) return state
        if (state.currentTurnIndex != seatIndex) return state
        val kanCount = totalKanCount(state)
        if (kanCount >= 4 || state.wall.isEmpty()) return state

        val player = state.players.getOrNull(seatIndex) ?: return state
        val allTiles = if (player.drawnTile != null) player.hand + player.drawnTile else player.hand
        val targets = allTiles.filter { it.suit == suit && it.number == number }
        if (targets.size != 4) return state

        val usedIds = targets.map { it.id }.toSet()
        val rinshanTile = state.deadWall.getOrNull(kanCount) ?: return state

        val updatedPlayers = state.players.map { p ->
            if (p.seatIndex == seatIndex) {
                val newMeld = Meld(
                    type = MeldType.CLOSED_KAN,
                    tiles = targets,
                    calledFromIndex = null
                )
                p.copy(
                    hand = allTiles.filterNot { it.id in usedIds }.sorted(),
                    drawnTile = rinshanTile,
                    melds = p.melds + newMeld
                )
            } else {
                p
            }
        }

        val afterKan = state.copy(
            players = updatedPlayers,
            wall = state.wall.dropLast(1)
        )
        return revealNextKanDora(afterKan)
    }

    /** 加槓（カカン）：既存のポンに4枚目を足してカンする */
    fun performAddedKan(state: GameState, seatIndex: Int, suit: Suit, number: Int): GameState {
        if (state.phase != GamePhase.DISCARD_PHASE) return state
        if (state.currentTurnIndex != seatIndex) return state
        val kanCount = totalKanCount(state)
        if (kanCount >= 4 || state.wall.isEmpty()) return state

        val player = state.players.getOrNull(seatIndex) ?: return state
        val ponIndex = player.melds.indexOfFirst {
            it.type == MeldType.PON && it.tiles.first().suit == suit && it.tiles.first().number == number
        }
        if (ponIndex == -1) return state

        val allTiles = if (player.drawnTile != null) player.hand + player.drawnTile else player.hand
        val addTile = allTiles.firstOrNull { it.suit == suit && it.number == number } ?: return state
        val rinshanTile = state.deadWall.getOrNull(kanCount) ?: return state

        val updatedMelds = player.melds.toMutableList()
        val oldPon = updatedMelds[ponIndex]
        updatedMelds[ponIndex] = oldPon.copy(
            type = MeldType.ADDED_KAN,
            tiles = oldPon.tiles + addTile
        )

        val updatedPlayers = state.players.map { p ->
            if (p.seatIndex == seatIndex) {
                p.copy(
                    hand = allTiles.filterNot { it.id == addTile.id }.sorted(),
                    drawnTile = rinshanTile,
                    melds = updatedMelds
                )
            } else {
                p
            }
        }

        val afterKan = state.copy(
            players = updatedPlayers,
            wall = state.wall.dropLast(1)
        )
        return revealNextKanDora(afterKan)
    }
    /** カンが成立したときに新ドラ（表）を1枚増やす */
    fun revealNextKanDora(state: GameState): GameState {
        val nextCount = state.doraIndicators.size + 1
        if (nextCount > 5) return state // ドラは最大5枚まで

        val indicatorIndex = 4 + (nextCount - 1) * 2
        val newIndicator = state.deadWall.getOrNull(indicatorIndex) ?: return state

        return state.copy(
            doraIndicators = state.doraIndicators + newIndicator
        )
    }
    /** 三人麻雀の「北抜き（ペー抜き）」を実行して嶺上牌を引く */
    fun performNorthDora(state: GameState, seatIndex: Int): GameState {
        if (!tableRule.northDora) return state
        if (state.phase != GamePhase.DISCARD_PHASE || state.currentTurnIndex != seatIndex) return state
        if (state.wall.isEmpty()) return state

        val player = state.players.getOrNull(seatIndex) ?: return state
        val allTiles = if (player.drawnTile != null) player.hand + player.drawnTile else player.hand
        val northTile = allTiles.firstOrNull { it.suit == Suit.HONOR && it.number == 4 } ?: return state

        // 嶺上牌（すでにカン＋北抜きされた枚数ぶんの次を使う）
        val usedRinshan = state.players.sumOf { p ->
            p.melds.count {
                it.type == MeldType.OPEN_KAN ||
                it.type == MeldType.CLOSED_KAN ||
                it.type == MeldType.ADDED_KAN
            } + p.nukidora.size
        }
        val rinshanTile = state.deadWall.getOrNull(usedRinshan) ?: return state

        val updatedPlayers = state.players.map { p ->
            if (p.seatIndex == seatIndex) {
                p.copy(
                    hand = allTiles.filterNot { it.id == northTile.id }.sorted(),
                    drawnTile = rinshanTile,
                    nukidora = p.nukidora + northTile
                )
            } else {
                p
            }
        }

        return state.copy(
            players = updatedPlayers,
            wall = state.wall.dropLast(1)
        )
    }
    
}
