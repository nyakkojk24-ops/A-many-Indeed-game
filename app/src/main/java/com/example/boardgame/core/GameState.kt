package com.example.boardgame.core

enum class Wind {
    EAST,   // 東
    SOUTH,  // 南
    WEST,   // 西
    NORTH   // 北
}

/** 1局の中での進行状態 */
enum class GamePhase {
    WAITING,            // 開始前
    DRAW_PHASE,         // 手番プレイヤーがツモする前
    DISCARD_PHASE,      // 手番プレイヤーが打牌（またはツモ和了・暗カン等）を選ぶ
    CLAIM_WAIT_PHASE,   // 打牌に対して他家のロン・ポン・チー・カンを待つ
    ROUND_END,          // 和了または流局で1局終了
    MATCH_END           // 半荘・東風戦の終了
}

/** 鳴き（副露）の種類 */
enum class MeldType {
    CHI,        // チー
    PON,        // ポン
    OPEN_KAN,   // 大明槓
    ADDED_KAN,  // 加槓
    CLOSED_KAN  // 暗槓
}

data class Meld(
    val type: MeldType,
    val tiles: List<Tile>,
    val calledFromIndex: Int? = null // 誰から鳴いたか（暗槓は null）
)

/** 各プレイヤー（席 index: 0〜3）の状態 */
data class PlayerState(
    val seatIndex: Int,
    val name: String,
    val isCpu: Boolean,
    val wind: Wind,
    val score: Int = 25000,
    val hand: List<Tile> = emptyList(),        // 手牌（ツモ牌を除く最大13枚、またはツモ込み14枚）
    val drawnTile: Tile? = null,               // 今ツモってきたばかりの牌（UIで少し離して表示するため分離）
    val discards: List<Tile> = emptyList(),    // 河（捨て牌）
    val melds: List<Meld> = emptyList(),       // 副露（鳴いた面子）
    val isRiichi: Boolean = false,
    val nukidora: List<Tile> = emptyList()
)

/** 卓全体の現在の状態 */
data class GameState(
    val phase: GamePhase = GamePhase.WAITING,
    val roundWind: Wind = Wind.EAST,           // 場風（東場 / 南場）
    val roundNumber: Int = 1,                  // 局（1〜4局）
    val honba: Int = 0,                        // 本場
    val riichiSticks: Int = 0,                 // 供託リーチ棒の本数
    val players: List<PlayerState> = emptyList(),
    val currentTurnIndex: Int = 0,             // 現在手番の席番号 (0〜3)
    val wall: List<Tile> = emptyList(),        // ツモ山（残りの引く牌）
    val deadWall: List<Tile> = emptyList(),    // 王牌（14枚固定：ドラ表示牌・嶺上牌）
    val doraIndicators: List<Tile> = emptyList(),
    val uraDoraIndicators: List<Tile> = emptyList(),
    val lastDiscardTile: Tile? = null,         // 直前に捨てられた牌（鳴き・ロン判定用）
    val lastDiscardPlayerIndex: Int? = null
) {
    /** 残りツモ枚数（画面表示用） */
    val remainingDraws: Int
        get() = wall.size
}
