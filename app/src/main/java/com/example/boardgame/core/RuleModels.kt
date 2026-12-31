package com.example.boardgame.core

data class YakuRule(
    val id: String,
    val name: String,
    val hanClosed: Int,
    val hanOpen: Int,
    val enabled: Boolean = true,
    val isYakuman: Boolean = false
)

data class KazoeYakumanRule(
    val enabled: Boolean = true,
    val minHan: Int = 13,
    val stepHan: Int? = null,      // nullなら倍率アップなし
    val maxMultiplier: Int? = 1    // nullなら上限なし
)

data class ScoringRule(
    val kiriageMangan: Boolean = false,
    val allowIncompatibleYakuStacking: Boolean = false,
    val allowYakumanWithRegularYaku: Boolean = false,
    val kazoeYakuman: KazoeYakumanRule = KazoeYakumanRule()
)

data class TableRule(
    val playerCount: Int = 4,
    val excludeManzu: List<Int> = emptyList(),
    val allowChi: Boolean = true,
    val northDora: Boolean = false,
    val tsumoLoss: Boolean = true
)

data class RuleSet(
    val ruleId: String,
    val displayName: String,
    val yakuMap: Map<String, YakuRule>,
    val scoring: ScoringRule = ScoringRule(),
    val table: TableRule = TableRule() // ★追加
) {
    fun getEnabledYaku(id: String): YakuRule? {
        return yakuMap[id]?.takeIf { it.enabled }
    }
}