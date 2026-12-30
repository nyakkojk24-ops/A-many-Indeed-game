package com.example.boardgame.core

import kotlin.math.ceil
import kotlin.math.pow

/** 点数計算の結果 */
data class ScoreResult(
    val totalPoints: Int,      // 和了者が受け取る合計点
    val ronPoints: Int,        // ロン時の支払い点
    val tsumoChildPay: Int,    // ツモ時の子の支払い
    val tsumoDealerPay: Int,   // ツモ時の親の支払い（和了者が親なら0）
    val fu: Int,
    val han: Int,
    val label: String,         // 例：「満貫」「数え2倍役満」「3飜30符」
    val displayText: String    // 例：「8,000点」「2,000 / 4,000」
)

object ScoreCalculator {

    /** 100点単位に切り上げ */
    private fun ceil100(value: Double): Int {
        return (ceil(value / 100.0) * 100.0).toInt()
    }

    /**
     * 符・飜数・親子・ロン/ツモから点数を計算する
     * yakumanMultiplier >= 1 のときは役満（数え役満含む）として計算する
     */
    fun calculate(
        han: Int,
        fu: Int,
        isDealer: Boolean,
        isTsumo: Boolean,
        yakumanMultiplier: Int = 0,
        kiriageMangan: Boolean = false
    ): ScoreResult {
        val roundedFu = if (fu == 25) 25 else ceil(fu / 10.0).toInt() * 10

        val basePoints: Int
        val rankLabel: String

        if (yakumanMultiplier >= 1) {
            basePoints = 8000 * yakumanMultiplier
            rankLabel = if (yakumanMultiplier == 1) "役満" else "${yakumanMultiplier}倍役満"
        } else {
            val isKiriage = kiriageMangan && (
                (han == 3 && roundedFu >= 60) || (han == 4 && roundedFu >= 30)
            )
            when {
                han >= 11 -> {
                    basePoints = 6000
                    rankLabel = "三倍満"
                }
                han >= 8 -> {
                    basePoints = 4000
                    rankLabel = "倍満"
                }
                han >= 6 -> {
                    basePoints = 3000
                    rankLabel = "跳満"
                }
                han == 5 || isKiriage -> {
                    basePoints = 2000
                    rankLabel = "満貫"
                }
                else -> {
                    val raw = roundedFu * 2.0.pow(han + 2)
                    if (raw >= 2000.0) {
                        basePoints = 2000
                        rankLabel = "満貫"
                    } else {
                        basePoints = raw.toInt()
                        rankLabel = "${han}飜${roundedFu}符"
                    }
                }
            }
        }

        return if (isDealer) {
            val ron = ceil100(basePoints * 6.0)
            val tsumoEach = ceil100(basePoints * 2.0)
            val total = if (isTsumo) tsumoEach * 3 else ron
            val text = if (isTsumo) {
                "${"%,d".format(tsumoEach)}オール"
            } else {
                "${"%,d".format(ron)}点"
            }
            ScoreResult(
                totalPoints = total,
                ronPoints = ron,
                tsumoChildPay = tsumoEach,
                tsumoDealerPay = 0,
                fu = roundedFu,
                han = han,
                label = rankLabel,
                displayText = text
            )
        } else {
            val ron = ceil100(basePoints * 4.0)
            val tsumoChild = ceil100(basePoints * 1.0)
            val tsumoDealer = ceil100(basePoints * 2.0)
            val total = if (isTsumo) tsumoChild * 2 + tsumoDealer else ron
            val text = if (isTsumo) {
                "${"%,d".format(tsumoChild)} / ${"%,d".format(tsumoDealer)}"
            } else {
                "${"%,d".format(ron)}点"
            }
            ScoreResult(
                totalPoints = total,
                ronPoints = ron,
                tsumoChildPay = tsumoChild,
                tsumoDealerPay = tsumoDealer,
                fu = roundedFu,
                han = han,
                label = rankLabel,
                displayText = text
            )
        }
    }
}
