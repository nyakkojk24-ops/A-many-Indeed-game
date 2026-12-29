package com.example.boardgame.core

object WinChecker {

    /** 牌を 0..33 のインデックスに変換する（萬子0-8, 筒子9-17, 索子18-26, 字牌27-33） */
    fun toIndex(tile: Tile): Int = when (tile.suit) {
        Suit.MAN -> tile.number - 1
        Suit.PIN -> 9 + (tile.number - 1)
        Suit.SOU -> 18 + (tile.number - 1)
        Suit.HONOR -> 27 + (tile.number - 1)
    }

    /** 0..33 のインデックスから仮の Tile（表示・比較用）を作る */
    fun fromIndex(index: Int): Tile = when (index) {
        in 0..8 -> Tile(id = -1, suit = Suit.MAN, number = index + 1)
        in 9..17 -> Tile(id = -1, suit = Suit.PIN, number = index - 9 + 1)
        in 18..26 -> Tile(id = -1, suit = Suit.SOU, number = index - 18 + 1)
        else -> Tile(id = -1, suit = Suit.HONOR, number = index - 27 + 1)
    }

    /** 手牌リストを 34 種類の枚数配列に変換する */
    fun toCounts(tiles: List<Tile>): IntArray {
        val counts = IntArray(34)
        for (tile in tiles) {
            counts[toIndex(tile)]++
        }
        return counts
    }

    /**
     * 和了形（4面子1雀頭 / 七対子 / 国士無双）になっているか判定する
     * @param handTiles 副露を除いた手牌（ツモ牌またはロン牌を含めた状態）
     * @param meldCount 副露（鳴き）の数
     */
    fun isWinningHand(handTiles: List<Tile>, meldCount: Int = 0): Boolean {
        val neededSets = 4 - meldCount
        if (handTiles.size != neededSets * 3 + 2) return false

        val counts = toCounts(handTiles)

        // 門前限定の特殊役
        if (meldCount == 0) {
            if (isKokushiMusou(counts)) return true
            if (isChiitoitsu(counts)) return true
        }

        // 通常形（neededSets 面子 + 1 雀頭）
        return isStandardHand(counts, neededSets)
    }

    /**
     * 現在の手牌（ツモ前13枚相当）の待ち牌インデックス一覧を返す
     * 空でなければテンパイ状態
     */
    fun getWaitingTileIndices(handTiles: List<Tile>, meldCount: Int = 0): List<Int> {
        val neededSets = 4 - meldCount
        if (handTiles.size != neededSets * 3 + 1) return emptyList()

        val baseCounts = toCounts(handTiles)
        val waits = mutableListOf<Int>()

        for (i in 0 until 34) {
            // すでに手牌で4枚使い切っている牌は待ちから除外（簡易チェック）
            if (baseCounts[i] >= 4) continue

            baseCounts[i]++
            val wins = (meldCount == 0 && (isKokushiMusou(baseCounts) || isChiitoitsu(baseCounts))) ||
                isStandardHand(baseCounts, neededSets)
            baseCounts[i]--

            if (wins) waits.add(i)
        }
        return waits
    }

    /** テンパイしているか */
    fun isTenpai(handTiles: List<Tile>, meldCount: Int = 0): Boolean {
        return getWaitingTileIndices(handTiles, meldCount).isNotEmpty()
    }

    /** 七対子（異なる7種の対子） */
    private fun isChiitoitsu(counts: IntArray): Boolean {
        var pairCount = 0
        for (c in counts) {
            when (c) {
                0 -> continue
                2 -> pairCount++
                else -> return false
            }
        }
        return pairCount == 7
    }

    /** 国士無双（么九牌13種すべて各1枚以上、合計14枚） */
    private fun isKokushiMusou(counts: IntArray): Boolean {
        val terminalsAndHonors = intArrayOf(0, 8, 9, 17, 18, 26, 27, 28, 29, 30, 31, 32, 33)
        var sum = 0
        for (idx in terminalsAndHonors) {
            if (counts[idx] == 0) return false
            sum += counts[idx]
        }
        return sum == 14
    }

    /** 通常形（雀頭を1つ抜いて残りを面子に分解） */
    private fun isStandardHand(counts: IntArray, neededSets: Int): Boolean {
        for (i in 0 until 34) {
            if (counts[i] >= 2) {
                counts[i] -= 2
                val ok = canFormSets(counts, neededSets)
                counts[i] += 2
                if (ok) return true
            }
        }
        return false
    }

    /** 残りの枚数配列から面子を remainingSets 個作れるか再帰的に判定 */
    private fun canFormSets(counts: IntArray, remainingSets: Int): Boolean {
        if (remainingSets == 0) return true

        // 最初の 1 枚以上の牌を探す
        var first = -1
        for (i in 0 until 34) {
            if (counts[i] > 0) {
                first = i
                break
            }
        }
        if (first == -1) return false

        // 1. 刻子（同じ牌3枚）として抜く
        if (counts[first] >= 3) {
            counts[first] -= 3
            val ok = canFormSets(counts, remainingSets - 1)
            counts[first] += 3
            if (ok) return true
        }

        // 2. 順子（数牌の連続3枚）として抜く
        if (first < 27 && first % 9 <= 6) {
            if (counts[first + 1] > 0 && counts[first + 2] > 0) {
                counts[first]--
                counts[first + 1]--
                counts[first + 2]--
                val ok = canFormSets(counts, remainingSets - 1)
                counts[first]++
                counts[first + 1]++
                counts[first + 2]++
                if (ok) return true
            }
        }

        return false
    }
}
