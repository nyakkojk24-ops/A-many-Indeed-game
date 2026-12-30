package com.example.boardgame.ai

import com.example.boardgame.core.ClaimHelper
import com.example.boardgame.core.ClaimOption
import com.example.boardgame.core.ClaimType
import com.example.boardgame.core.GameState
import com.example.boardgame.core.Suit
import com.example.boardgame.core.Tile

class CpuPlayer {

    /** 自分の手牌＋ツモ牌から、一番不要な牌（孤立牌）を選んで切る */
    fun chooseDiscardTileId(state: GameState): Int? {
        val currentPlayer = state.players.getOrNull(state.currentTurnIndex) ?: return null
        val allTiles = if (currentPlayer.drawnTile != null) {
            currentPlayer.hand + currentPlayer.drawnTile
        } else {
            currentPlayer.hand
        }
        if (allTiles.isEmpty()) return null

        // 同じ牌（suit + number）の枚数を数える
        val counts = allTiles.groupingBy { it.suit to it.number }.eachCount()

        // 一番「残す価値（keepScore）」が低い牌を選ぶ
        return allTiles.minByOrNull { tile ->
            evaluateKeepScore(tile, allTiles, counts, state)
        }?.id
    }

    /** 他家の捨て牌に対して、CPUがロン・ポンするか判断する */
    fun chooseClaim(state: GameState, seatIndex: Int): ClaimOption? {
        val options = ClaimHelper.getAvailableClaims(state, seatIndex)
        if (options.isEmpty()) return null

        // ロンできるなら最優先でロン
        options.firstOrNull { it.type == ClaimType.RON }?.let { return it }

        val player = state.players.getOrNull(seatIndex) ?: return null
        // リーチ中は鳴かない
        if (player.isRiichi) return null

        // 役牌（白・發・中・場風・自風）のポンなら積極的に鳴く
        val roundHonor = state.roundWind.ordinal + 1
        val seatHonor = player.wind.ordinal + 1
        val discardTile = state.lastDiscardTile
        val yakuhaiPon = options.firstOrNull { opt ->
            opt.type == ClaimType.PON &&
                discardTile != null &&
                discardTile.suit == Suit.HONOR &&
                discardTile.number in setOf(5, 6, 7, roundHonor, seatHonor)
        }
        if (yakuhaiPon != null) return yakuhaiPon

        // 通常のポンも少しだけ鳴く（見える化テスト用に50%など調整可）
        return options.firstOrNull { it.type == ClaimType.PON }
    }

    private fun evaluateKeepScore(
        tile: Tile,
        allTiles: List<Tile>,
        counts: Map<Pair<Suit, Int>, Int>,
        state: GameState
    ): Int {
        var score = 0
        val count = counts[tile.suit to tile.number] ?: 1

        // 同じ牌の枚数による評価
        score += when (count) {
            1 -> 0
            2 -> 40 // 対子
            3 -> 90 // 刻子
            else -> 100
        }

        // 数牌は隣の牌・1つ飛びの牌とのつながりを評価
        if (tile.suit != Suit.HONOR) {
            val n = tile.number
            val hasMinus1 = (counts[tile.suit to (n - 1)] ?: 0) > 0
            val hasPlus1 = (counts[tile.suit to (n + 1)] ?: 0) > 0
            val hasMinus2 = (counts[tile.suit to (n - 2)] ?: 0) > 0
            val hasPlus2 = (counts[tile.suit to (n + 2)] ?: 0) > 0

            if (hasMinus1) score += 25
            if (hasPlus1) score += 25
            if (hasMinus2) score += 10
            if (hasPlus2) score += 10

            // 真ん中の牌（3〜7）は少し残しやすい
            if (n in 3..7) score += 8
            else if (n == 2 || n == 8) score += 4
        } else {
            // 孤立字牌は一番切りやすいように低めに設定
            if (count == 1) score -= 10
        }

        // 赤ドラ・ドラは切りにくくする
        if (tile.isRed) score += 15
        if (isDora(tile, state.doraIndicators)) score += 15

        return score
    }

    private fun isDora(tile: Tile, indicators: List<Tile>): Boolean {
        return indicators.any { ind ->
            if (ind.suit != tile.suit) return@any false
            val nextNum = when (ind.suit) {
                Suit.MAN, Suit.PIN, Suit.SOU -> if (ind.number == 9) 1 else ind.number + 1
                Suit.HONOR -> when (ind.number) {
                    in 1..3 -> ind.number + 1
                    4 -> 1
                    5 -> 6
                    6 -> 7
                    else -> 5
                }
            }
            tile.number == nextNum
        }
    }
}
