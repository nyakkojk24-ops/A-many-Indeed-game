package com.example.boardgame.core

import com.example.boardgame.core.TableRule
import android.content.Context
import org.json.JSONObject

object YakuRuleLoader {
    private const val RULES_DIR = "rules"

    fun load(context: Context, fileName: String = "Japan_majang.json"): RuleSet {
        return loadInternal(context, fileName, visited = mutableSetOf())
    }

    private fun loadInternal(
        context: Context,
        fileName: String,
        visited: MutableSet<String>
    ): RuleSet {
        require(visited.add(fileName)) { "JSONのextendsが循環しています: $fileName" }

        val jsonText = context.assets.open("$RULES_DIR/$fileName")
            .bufferedReader()
            .use { it.readText() }
        val root = JSONObject(jsonText)

        val extendsFile = root.optString("extends", "").takeIf { it.isNotBlank() && it != "null" }
        val baseRuleSet = if (extendsFile != null) {
            loadInternal(context, extendsFile, visited)
        } else {
            null
        }

        val mergedYaku = baseRuleSet?.yakuMap?.toMutableMap() ?: mutableMapOf()
        val yakuArray = root.optJSONArray("yaku")
        if (yakuArray != null) {
            for (i in 0 until yakuArray.length()) {
                val obj = yakuArray.getJSONObject(i)
                val id = obj.getString("id")
                val base = mergedYaku[id]

                mergedYaku[id] = YakuRule(
                    id = id,
                    name = if (obj.has("name")) obj.getString("name") else (base?.name ?: id),
                    hanClosed = if (obj.has("hanClosed")) obj.getInt("hanClosed") else (base?.hanClosed ?: 0),
                    hanOpen = if (obj.has("hanOpen")) obj.getInt("hanOpen") else (base?.hanOpen ?: 0),
                    enabled = if (obj.has("enabled")) obj.getBoolean("enabled") else (base?.enabled ?: true),
                    isYakuman = if (obj.has("isYakuman")) obj.getBoolean("isYakuman") else (base?.isYakuman ?: false)
                )
            }
        }

        val baseScoring = baseRuleSet?.scoring ?: ScoringRule()
        val scoringObj = root.optJSONObject("scoring")
        val mergedScoring = if (scoringObj != null) {
            val baseKazoe = baseScoring.kazoeYakuman
            val kazoeObj = scoringObj.optJSONObject("kazoeYakuman")
            val mergedKazoe = if (kazoeObj != null) {
                KazoeYakumanRule(
                    enabled = if (kazoeObj.has("enabled")) kazoeObj.getBoolean("enabled") else baseKazoe.enabled,
                    minHan = if (kazoeObj.has("minHan")) kazoeObj.getInt("minHan") else baseKazoe.minHan,
                    stepHan = when {
                        !kazoeObj.has("stepHan") -> baseKazoe.stepHan
                        kazoeObj.isNull("stepHan") -> null
                        else -> kazoeObj.getInt("stepHan")
                    },
                    maxMultiplier = when {
                        !kazoeObj.has("maxMultiplier") -> baseKazoe.maxMultiplier
                        kazoeObj.isNull("maxMultiplier") -> null
                        else -> kazoeObj.getInt("maxMultiplier")
                    }
                )
            } else {
                baseKazoe
            }

            ScoringRule(
                kiriageMangan = if (scoringObj.has("kiriageMangan")) {
                    scoringObj.getBoolean("kiriageMangan")
                } else {
                    baseScoring.kiriageMangan
                },
                allowIncompatibleYakuStacking = if (scoringObj.has("allowIncompatibleYakuStacking")) {
                    scoringObj.getBoolean("allowIncompatibleYakuStacking")
                } else {
                    baseScoring.allowIncompatibleYakuStacking
                },
                allowYakumanWithRegularYaku = if (scoringObj.has("allowYakumanWithRegularYaku")) {
                    scoringObj.getBoolean("allowYakumanWithRegularYaku")
                } else {
                    baseScoring.allowYakumanWithRegularYaku
                },
                kazoeYakuman = mergedKazoe
            )


        } else {
            baseScoring
        }

        val baseTable = baseRuleSet?.table ?: TableRule()
        val tableObj = root.optJSONObject("table")
        val mergedTable = if (tableObj != null) {
            val excludeArr = tableObj.optJSONArray("excludeManzu")
            val mergedExclude = if (excludeArr != null) {
                (0 until excludeArr.length()).map { excludeArr.getInt(it) }
            } else {
                baseTable.excludeManzu
            }
            TableRule(
                playerCount = if (tableObj.has("playerCount")) tableObj.getInt("playerCount") else baseTable.playerCount,
                excludeManzu = mergedExclude,
                allowChi = if (tableObj.has("allowChi")) tableObj.getBoolean("allowChi") else baseTable.allowChi,
                northDora = if (tableObj.has("northDora")) tableObj.getBoolean("northDora") else baseTable.northDora,
                tsumoLoss = if (tableObj.has("tsumoLoss")) tableObj.getBoolean("tsumoLoss") else baseTable.tsumoLoss
            )
        } else {
            baseTable
        }

        return RuleSet(
            ruleId = root.getString("ruleId"),
            displayName = root.getString("displayName"),
            yakuMap = mergedYaku,
            scoring = mergedScoring
        )
    }
}
