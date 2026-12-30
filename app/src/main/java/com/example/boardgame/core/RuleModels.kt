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

data class RuleSet(
    val ruleId: String,
    val displayName: String,
    val yakuMap: Map<String, YakuRule>,
    val scoring: ScoringRule = ScoringRule()
) {
    fun getEnabledYaku(id: String): YakuRule? {
        return yakuMap[id]?.takeIf { it.enabled }
    }
}