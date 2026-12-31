package com.example.boardgame.core

data class YakuMatch(
    val id: String,
    val name: String,
    val han: Int,
    val isYakuman: Boolean = false
)

data class YakuEvaluationResult(
    val yakuList: List<YakuMatch>,
    val totalHan: Int,
    val doraCount: Int,
    val redDoraCount: Int,
    val uraDoraCount: Int,
    val yakumanMultiplier: Int,
    val label: String // 例：「数え2倍役満」「満貫」など
)

object YakuEvaluator {

    private data class TileKey(val suit: Suit, val number: Int) : Comparable<TileKey> {
        override fun compareTo(other: TileKey): Int {
            val suitCmp = suit.compareTo(other.suit)
            return if (suitCmp != 0) suitCmp else number.compareTo(other.number)
        }
    }

    private data class HandDecomposition(
        val pair: TileKey,
        val concealedSets: List<Pair<Boolean, TileKey>>, // first=trueなら順子(先頭牌), falseなら刻子
        val isChiitoitsu: Boolean = false
    )

    fun evaluate(
        player: PlayerState,
        winningTile: Tile,
        state: GameState,
        ruleSet: RuleSet,
        isTsumo: Boolean
    ): YakuEvaluationResult {
        val isClosed = player.melds.none { it.type != MeldType.CLOSED_KAN }
        val scoring = ruleSet.scoring

        val concealedTiles = (player.hand + winningTile).sorted()
        val allTiles = concealedTiles + player.melds.flatMap { it.tiles }
        val allKeys = allTiles.map { TileKey(it.suit, it.number) }

        val matches = mutableListOf<YakuMatch>()
        fun addYaku(id: String, forceClosed: Boolean = false) {
            val rule = ruleSet.getEnabledYaku(id) ?: return
            val han = if (isClosed || forceClosed) rule.hanClosed else rule.hanOpen
            if (han > 0) {
                matches += YakuMatch(rule.id, rule.name, han, rule.isYakuman)
            }
        }

        // --- 状態役 ---
        if (player.isRiichi) addYaku("riichi", forceClosed = true)
        if (isTsumo && isClosed) addYaku("menzen_tsumo", forceClosed = true)

        // --- 手牌全体の構成だけで決まる役 ---
        val isTanyao = allKeys.all { it.suit != Suit.HONOR && it.number in 2..8 }
        if (isTanyao) addYaku("tanyao")

        val nonHonorSuits = allKeys.filter { it.suit != Suit.HONOR }.map { it.suit }.toSet()
        val hasHonor = allKeys.any { it.suit == Suit.HONOR }
        if (nonHonorSuits.size == 1 && !hasHonor) {
            addYaku("chinitsu")
            if (scoring.allowIncompatibleYakuStacking) {
                addYaku("honitsu") // 排他解除：清一色＋混一色を重ね掛け
            }
        } else if (nonHonorSuits.size == 1 && hasHonor) {
            addYaku("honitsu")
        }

        // --- 役牌（白・發・中・場風・自風） ---
        val meldKoutsuKeys = player.melds
            .filter { it.type != MeldType.CHI }
            .map { TileKey(it.tiles.first().suit, it.tiles.first().number) }
        val decompositions = findStandardDecompositions(concealedTiles)
        val hasChiitoitsu = isClosed && isChiitoitsuHand(concealedTiles)

        val candidateTriplets = mutableSetOf<TileKey>()
        candidateTriplets += meldKoutsuKeys
        decompositions.forEach { d ->
            d.concealedSets.filterNot { it.first }.forEach { candidateTriplets += it.second }
        }

        fun checkYakuhai(targetNumber: Int, yakuId: String) {
            if (candidateTriplets.any { it.suit == Suit.HONOR && it.number == targetNumber }) {
                addYaku(yakuId)
            }
        }
        checkYakuhai(5, "yakuhai_haku")
        checkYakuhai(6, "yakuhai_hatsu")
        checkYakuhai(7, "yakuhai_chun")
        checkYakuhai(state.roundWind.toHonorNumber(), "yakuhai_round")
        checkYakuhai(player.wind.toHonorNumber(), "yakuhai_seat")

        // --- 形に依存する役 ---
        val shapeYaku = mutableListOf<YakuMatch>()
        fun addShapeYaku(list: MutableList<YakuMatch>, id: String) {
            val rule = ruleSet.getEnabledYaku(id) ?: return
            val han = if (isClosed) rule.hanClosed else rule.hanOpen
            if (han > 0) list += YakuMatch(rule.id, rule.name, han, rule.isYakuman)
        }

        if (scoring.allowIncompatibleYakuStacking) {
            // オリジナル：七対子も通常手も成立しているものをすべて加算
            if (hasChiitoitsu) addShapeYaku(shapeYaku, "chitoitsu")

            val bestStandard = decompositions
                .map { evalStandardShape(it, player.melds, winningTile, ruleSet, isClosed, true) }
                .maxByOrNull { list -> list.sumOf { it.han } }
                .orEmpty()
            shapeYaku += bestStandard
        } else {
            // 通常ルール：七対子と通常手のうち高い方を採用
            val chiitoitsuList = if (hasChiitoitsu) {
                mutableListOf<YakuMatch>().also { addShapeYaku(it, "chitoitsu") }
            } else {
                emptyList()
            }
            val bestStandard = decompositions
                .map { evalStandardShape(it, player.melds, winningTile, ruleSet, isClosed, false) }
                .maxByOrNull { list -> list.sumOf { it.han } }
                .orEmpty()

            shapeYaku += if (bestStandard.sumOf { it.han } >= chiitoitsuList.sumOf { it.han }) {
                bestStandard
            } else {
                chiitoitsuList
            }
        }
        matches += shapeYaku

        // --- ドラ・赤ドラ・裏ドラ ---
        val doraCount = countDora(allTiles, state.doraIndicators) + player.nukidora.size
        val redDoraCount = allTiles.count { it.isRed }
        val uraDoraCount = countDora(allTiles, state.uraDoraIndicators)

        val doraTotal = doraCount + redDoraCount + uraDoraCount
        val yakuHan = matches.sumOf { it.han }
        val yakumanCount = matches.count { it.isYakuman }

        // 役満と通常役を複合させない通常ルールの場合
        val effectiveMatches = if (yakumanCount > 0 && !scoring.allowYakumanWithRegularYaku) {
            matches.filter { it.isYakuman }
        } else {
            matches
        }

        val totalHan = effectiveMatches.sumOf { it.han } +
            if (yakumanCount > 0 && !scoring.allowYakumanWithRegularYaku) 0 else doraTotal

        val (multiplier, label) = computeRankLabel(totalHan, yakumanCount, scoring)

        return YakuEvaluationResult(
            yakuList = effectiveMatches,
            totalHan = totalHan,
            doraCount = doraCount,
            redDoraCount = redDoraCount,
            uraDoraCount = uraDoraCount,
            yakumanMultiplier = multiplier,
            label = label
        )
    }

    private fun evalStandardShape(
        decomp: HandDecomposition,
        melds: List<Meld>,
        winningTile: Tile,
        ruleSet: RuleSet,
        isClosed: Boolean,
        stackIncompatible: Boolean
    ): List<YakuMatch> {
        val list = mutableListOf<YakuMatch>()
        fun add(id: String) {
            val rule = ruleSet.getEnabledYaku(id) ?: return
            val han = if (isClosed) rule.hanClosed else rule.hanOpen
            if (han > 0) list += YakuMatch(rule.id, rule.name, han, rule.isYakuman)
        }

        val meldSequences = melds.count { it.type == MeldType.CHI }
        val meldTriplets = melds.count { it.type != MeldType.CHI }
        val concealedSequences = decomp.concealedSets.filter { it.first }
        val concealedTriplets = decomp.concealedSets.filterNot { it.first }

        // 対々和：すべての面子が刻子・槓子
        if (concealedSequences.isEmpty() && meldSequences == 0) {
            add("toitoi")
        }

        // 三暗刻：暗刻が3つ以上（簡易判定：暗刻＋暗槓）
        val closedKanCount = melds.count { it.type == MeldType.CLOSED_KAN }
        if (concealedTriplets.size + closedKanCount >= 3) {
            add("sanankou")
        }

        // 一盃口・二盃口（門前のみ）
        if (isClosed && meldSequences == 0 && meldTriplets == 0) {
            val pairOfSeqCount = concealedSequences
                .groupingBy { it.second }
                .eachCount()
                .values
                .sumOf { it / 2 }

            if (pairOfSeqCount >= 2) {
                if (stackIncompatible) {
                    add("ryanpeiko")
                    add("iipeiko")
                    add("iipeiko") // 排他解除：二盃口＋一盃口×2
                } else {
                    add("ryanpeiko")
                }
            } else if (pairOfSeqCount == 1) {
                add("iipeiko")
            }
        }

        // 平和（門前・すべて順子・簡易版：両面判定は後で拡張可）
        val winKey = TileKey(winningTile.suit, winningTile.number)
        if (isClosed && concealedTriplets.isEmpty() && meldTriplets == 0 && decomp.pair != winKey) {
            add("pinfu")
        }

        return list
    }

    private fun computeRankLabel(
        totalHan: Int,
        yakumanCount: Int,
        scoring: ScoringRule
    ): Pair<Int, String> {
        val kazoe = scoring.kazoeYakuman
        if (yakumanCount > 0) {
            val extraKazoe = if (scoring.allowYakumanWithRegularYaku && kazoe.enabled && totalHan >= kazoe.minHan) {
                computeKazoeMultiplier(totalHan, kazoe)
            } else {
                0
            }
            val totalMult = yakumanCount + extraKazoe
            val label = if (totalMult == 1) "役満" else "${totalMult}倍役満"
            return totalMult to label
        }

        if (kazoe.enabled && totalHan >= kazoe.minHan) {
            val mult = computeKazoeMultiplier(totalHan, kazoe)
            val label = if (mult == 1) "数え役満" else "数え${mult}倍役満"
            return mult to label
        }

        val label = when {
            totalHan >= 11 -> "三倍満"
            totalHan >= 8 -> "倍満"
            totalHan >= 6 -> "跳満"
            totalHan >= 5 -> "満貫"
            else -> "${totalHan}翻"
        }
        return 0 to label
    }

    private fun computeKazoeMultiplier(totalHan: Int, rule: KazoeYakumanRule): Int {
        val raw = if (rule.stepHan != null && rule.stepHan > 0) {
            1 + (totalHan - rule.minHan) / rule.stepHan
        } else {
            1
        }
        return if (rule.maxMultiplier != null) raw.coerceAtMost(rule.maxMultiplier) else raw
    }

    private fun isChiitoitsuHand(tiles: List<Tile>): Boolean {
        if (tiles.size != 14) return false
        val counts = tiles.groupingBy { TileKey(it.suit, it.number) }.eachCount()
        return counts.size == 7 && counts.values.all { it == 2 }
    }

    private fun findStandardDecompositions(tiles: List<Tile>): List<HandDecomposition> {
        if (tiles.size % 3 != 2) return emptyList()
        val counts = mutableMapOf<TileKey, Int>()
        tiles.forEach { t ->
            val k = TileKey(t.suit, t.number)
            counts[k] = (counts[k] ?: 0) + 1
        }

        val results = mutableListOf<HandDecomposition>()
        val keys = counts.keys.sorted()

        for (pairKey in keys) {
            if ((counts[pairKey] ?: 0) < 2) continue
            counts[pairKey] = counts[pairKey]!! - 2
            backtrackSets(counts, mutableListOf(), pairKey, results)
            counts[pairKey] = counts[pairKey]!! + 2
        }
        return results
    }

    private fun backtrackSets(
        counts: MutableMap<TileKey, Int>,
        current: MutableList<Pair<Boolean, TileKey>>,
        pairKey: TileKey,
        results: MutableList<HandDecomposition>
    ) {
        val first = counts.entries.filter { it.value > 0 }.minByOrNull { it.key }?.key
        if (first == null) {
            results += HandDecomposition(pairKey, current.toList())
            return
        }

        // 刻子として抜く
        if ((counts[first] ?: 0) >= 3) {
            counts[first] = counts[first]!! - 3
            current += (false to first)
            backtrackSets(counts, current, pairKey, results)
            current.removeAt(current.lastIndex)
            counts[first] = counts[first]!! + 3
        }

        // 順子として抜く
        if (first.suit != Suit.HONOR && first.number <= 7) {
            val k2 = TileKey(first.suit, first.number + 1)
            val k3 = TileKey(first.suit, first.number + 2)
            if ((counts[first] ?: 0) > 0 && (counts[k2] ?: 0) > 0 && (counts[k3] ?: 0) > 0) {
                counts[first] = counts[first]!! - 1
                counts[k2] = counts[k2]!! - 1
                counts[k3] = counts[k3]!! - 1
                current += (true to first)
                backtrackSets(counts, current, pairKey, results)
                current.removeAt(current.lastIndex)
                counts[first] = counts[first]!! + 1
                counts[k2] = counts[k2]!! + 1
                counts[k3] = counts[k3]!! + 1
            }
        }
    }

    private fun countDora(tiles: List<Tile>, indicators: List<Tile>): Int {
        if (indicators.isEmpty()) return 0
        val doraKeys = indicators.map { ind ->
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
            TileKey(ind.suit, nextNum)
        }
        return doraKeys.sumOf { dKey -> tiles.count { TileKey(it.suit, it.number) == dKey } }
    }

    private fun Wind.toHonorNumber(): Int = when (this) {
        Wind.EAST -> 1
        Wind.SOUTH -> 2
        Wind.WEST -> 3
        Wind.NORTH -> 4
    }
}
