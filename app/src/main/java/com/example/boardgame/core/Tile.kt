package com.example.boardgame.core

enum class Suit {
    MAN,    // 萬子 (m)
    PIN,    // 筒子 (p)
    SOU,    // 索子 (s)
    HONOR   // 字牌 (z: 1=東, 2=南, 3=西, 4=北, 5=白, 6=發, 7=中)
}

/**
 * 牌1枚を表すデータクラス
 * @property id 136枚を個別に識別する通し番号 (0..135)
 * @property suit 牌の種類
 * @property number 数牌は 1..9、字牌は 1..7
 * @property isRed 赤ドラかどうか (5m, 5p, 5s の各1枚)
 */
data class Tile(
    val id: Int,
    val suit: Suit,
    val number: Int,
    val isRed: Boolean = false
) : Comparable<Tile> {

    /** 手牌を自動で並べ替える（理牌する）ための比較ルール */
    override fun compareTo(other: Tile): Int {
        val suitCompare = this.suit.ordinal.compareTo(other.suit.ordinal)
        if (suitCompare != 0) return suitCompare

        val numberCompare = this.number.compareTo(other.number)
        if (numberCompare != 0) return numberCompare

        // 同じ牌なら赤ドラを左（または右）に寄せて安定させる
        return other.isRed.compareTo(this.isRed)
    }

    /** デバッグ・ログ表示用の短い表記 (例: 5m, r5p, 1z) */
    fun toShortString(): String {
        val suitChar = when (suit) {
            Suit.MAN -> "m"
            Suit.PIN -> "p"
            Suit.SOU -> "s"
            Suit.HONOR -> "z"
        }
        val prefix = if (isRed) "r" else ""
        return "$prefix$number$suitChar"
    }

    companion object {
        /** 136枚の牌セットを生成する（赤ドラON/OFF対応） */
        fun createFullSet(useRedDora: Boolean = true): List<Tile> {
            val tiles = mutableListOf<Tile>()
            var id = 0

            // 数牌 (萬子・筒子・索子)
            val numberSuits = listOf(Suit.MAN, Suit.PIN, Suit.SOU)
            for (suit in numberSuits) {
                for (num in 1..9) {
                    repeat(4) { copyIndex ->
                        val isRed = useRedDora && num == 5 && copyIndex == 0
                        tiles.add(Tile(id = id++, suit = suit, number = num, isRed = isRed))
                    }
                }
            }

            // 字牌 (東南西北白發中)
            for (num in 1..7) {
                repeat(4) {
                    tiles.add(Tile(id = id++, suit = Suit.HONOR, number = num, isRed = false))
                }
            }

            return tiles
        }
    }
}
