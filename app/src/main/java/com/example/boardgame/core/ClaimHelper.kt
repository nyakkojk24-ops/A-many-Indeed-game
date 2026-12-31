package com.example.boardgame.core

enum class ClaimType {
    RON,
    PON,
    OPEN_KAN,
    CHI
}

data class ClaimOption(
    val type: ClaimType,
    val tilesFromHand: List<Tile> = emptyList() // 鳴きに使う自分の手牌
)

object ClaimHelper {

    /**
     * 他家の捨て牌に対して、seatIndex のプレイヤーが選べる鳴き・ロン一覧を返す
     */
    fun getAvailableClaims(
        state: GameState,
        seatIndex: Int,
        allowChi: Boolean = true
    ): List<ClaimOption> {
        val discard = state.lastDiscardTile ?: return emptyList()
        val discarder = state.lastDiscardPlayerIndex ?: return emptyList()
        if (seatIndex == discarder) return emptyList()

        val player = state.players.getOrNull(seatIndex) ?: return emptyList()
        val options = mutableListOf<ClaimOption>()

        // 1. ロン判定（リーチ中でもOK）
        if (WinChecker.isWinningHand(player.hand + discard, player.melds.size)) {
            options.add(ClaimOption(ClaimType.RON))
        }

        // リーチ中はロン以外の鳴きは不可
        if (player.isRiichi) return options

        val sameTiles = player.hand.filter {
            it.suit == discard.suit && it.number == discard.number
        }

        // 2. ポン（同じ牌が2枚以上）
        if (sameTiles.size >= 2) {
            options.add(
                ClaimOption(
                    type = ClaimType.PON,
                    tilesFromHand = sameTiles.take(2)
                )
            )
        }

        // 3. 大明槓（同じ牌が3枚）
        if (sameTiles.size >= 3) {
            options.add(
                ClaimOption(
                    type = ClaimType.OPEN_KAN,
                    tilesFromHand = sameTiles.take(3)
                )
            )
        }

        // 4. チー（allowChi が true かつ上家の捨て牌のみ、数牌のみ）
        val isFromLeft = (discarder + 1) % state.players.size == seatIndex
        if (allowChi && isFromLeft && discard.suit != Suit.HONOR) {
            val n = discard.number
            val combos = listOf(
                Pair(n - 2, n - 1),
                Pair(n - 1, n + 1),
                Pair(n + 1, n + 2)
            )
            for ((a, b) in combos) {
                if (a in 1..9 && b in 1..9) {
                    val t1 = player.hand.firstOrNull { it.suit == discard.suit && it.number == a }
                    val t2 = player.hand.firstOrNull { it.suit == discard.suit && it.number == b }
                    if (t1 != null && t2 != null) {
                        options.add(
                            ClaimOption(
                                type = ClaimType.CHI,
                                tilesFromHand = listOf(t1, t2)
                            )
                        )
                    }
                }
            }
        }

        return options
    }
}
