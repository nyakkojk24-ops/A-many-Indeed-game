package com.example.boardgame.core

import android.content.Context

class UserSettings(context: Context) {
    private val prefs = context.getSharedPreferences("mahjong_settings", Context.MODE_PRIVATE)

    var ronMessage: String
        get() = prefs.getString("ron_message", "ロン和了！（おめでとう）") ?: "ロン和了！（おめでとう）"
        set(value) = prefs.edit().putString("ron_message", value.ifBlank { "ロン和了！（おめでとう）" }).apply()

    var drawMessage: String
        get() = prefs.getString("draw_message", "流局（山終了）") ?: "流局（山終了）"
        set(value) = prefs.edit().putString("draw_message", value.ifBlank { "流局（山終了）" }).apply()
    var ruleFileName: String
        get() = prefs.getString(KEY_RULE_FILE, DEFAULT_RULE_FILE) ?: DEFAULT_RULE_FILE
        set(value) {
            prefs.edit().putString(KEY_RULE_FILE, value).apply()
        }
    companion object {
        private const val KEY_RULE_FILE = "rule_file_name"
        const val DEFAULT_RULE_FILE = "Japan_majang.json"
    }
}
