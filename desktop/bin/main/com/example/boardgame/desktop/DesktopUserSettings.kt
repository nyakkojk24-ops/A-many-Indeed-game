package com.example.boardgame.desktop

import java.util.prefs.Preferences

class DesktopUserSettings {
    private val prefs = Preferences.userRoot().node("mahjong_settings")

    var ronMessage: String
        get() = prefs.get(KEY_RON_MESSAGE, DEFAULT_RON_MESSAGE)
        set(value) {
            prefs.put(KEY_RON_MESSAGE, value.ifBlank { DEFAULT_RON_MESSAGE })
        }

    var drawMessage: String
        get() = prefs.get(KEY_DRAW_MESSAGE, DEFAULT_DRAW_MESSAGE)
        set(value) {
            prefs.put(KEY_DRAW_MESSAGE, value.ifBlank { DEFAULT_DRAW_MESSAGE })
        }

    var ruleFileName: String
        get() = prefs.get(KEY_RULE_FILE, DEFAULT_RULE_FILE)
        set(value) {
            prefs.put(KEY_RULE_FILE, value)
        }

    companion object {
        private const val KEY_RON_MESSAGE = "ron_message"
        private const val KEY_DRAW_MESSAGE = "draw_message"
        private const val KEY_RULE_FILE = "rule_file_name"

        const val DEFAULT_RON_MESSAGE = "ロン和了！（おめでとう）"
        const val DEFAULT_DRAW_MESSAGE = "流局（山終了）"
        const val DEFAULT_RULE_FILE = "Japan_majang.json"
    }
}