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
}
