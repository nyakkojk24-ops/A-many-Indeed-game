package com.example.boardgame.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.boardgame.core.GamePhase
import com.example.boardgame.core.GameState
import com.example.boardgame.core.Meld
import com.example.boardgame.core.PlayerState
import com.example.boardgame.core.Tile
import com.example.boardgame.core.Wind
import com.example.boardgame.core.WinChecker
import com.example.boardgame.core.ClaimHelper
import com.example.boardgame.core.ClaimType
import com.example.boardgame.core.MeldType



@Composable
fun GameScreen(viewModel: GameViewModel) {
    val state by viewModel.gameState.collectAsState()
    val selectedTileId by viewModel.selectedTileId.collectAsState()
    val isRiichiMode by viewModel.isRiichiMode.collectAsState()

    val isSanma = state.players.size == 3
    val self = state.players.getOrNull(0)
    val rightCpu = state.players.getOrNull(1)
    val topCpu = if (isSanma) null else state.players.getOrNull(2)
    val leftCpu = if (isSanma) state.players.getOrNull(2) else state.players.getOrNull(3)

        val roundResultText by viewModel.roundResultText.collectAsState()
        val lastYakuResult by viewModel.lastYakuResult.collectAsState()
        val lastScoreResult by viewModel.lastScoreResult.collectAsState()


    // 割り込み待ちのとき、自分の可能なアクション一覧を取る
    val availableClaims = if (state.phase == GamePhase.CLAIM_WAIT_PHASE) {
        ClaimHelper.getAvailableClaims(state, seatIndex = 0)
    } else {
        emptyList()
    }
    val canRon = availableClaims.any { it.type == ClaimType.RON }
    val canPon = availableClaims.any { it.type == ClaimType.PON }
    val canKan = availableClaims.any { it.type == ClaimType.OPEN_KAN }
    val canChi = availableClaims.any { it.type == ClaimType.CHI }

    // 河で光らせる牌ID（他家の直前の捨て牌）
    val highlightedDiscardId: Int? = if (availableClaims.isNotEmpty()) {
        state.lastDiscardTile?.id
    } else {
        null
    }
    val discardHighlightColor: Color? = when {
        canRon -> Color(0xFFFF1744) // ロン：赤
        canKan -> Color(0xFFAB47BC) // カン：紫
        canPon -> Color(0xFFFFEB3B) // ポン：黄
        canChi -> Color(0xFF40C4FF) // チー：水色
        else -> null
    }

    // 自分の手牌で光らせる牌ID（ポン・カン・チーに使う牌）
    val highlightedHandColors: Map<Int, Color> = buildMap {
        availableClaims.forEach { option ->
            val color = when (option.type) {
                ClaimType.OPEN_KAN -> Color(0xFFAB47BC)
                ClaimType.PON -> Color(0xFFFFEB3B)
                ClaimType.CHI -> Color(0xFF40C4FF)
                ClaimType.RON -> return@forEach
            }
            option.tilesFromHand.forEach { tile ->
                put(tile.id, color)
            }
        }
    }
    

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1B5E20)) // 卓のマット色
            .padding(12.dp)
    ) {
        // 左上：ドラ表示牌
        state.doraIndicators.firstOrNull()?.let { dora ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF0F3D13),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ドラ表示 ", color = Color(0xFFFFE082), fontSize = 12.sp)
                    TileView(tile = dora, width = 26.dp, height = 36.dp)
                }
            }
        }

        // 中央：スコア盤＋4辺に密着する4人分の河
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 52.dp),
            contentAlignment = Alignment.Center
        ) {
            CenterBoardWithDiscards(
                state = state,
                self = self,
                rightCpu = rightCpu,
                topCpu = topCpu,
                leftCpu = leftCpu
            )
        }

        // 下：自分の手牌＋ツモ牌＋副露（ポンした牌）
        self?.let { me ->
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                                // ターン表示＆リーチボタン
                if (state.currentTurnIndex == me.seatIndex && state.phase == GamePhase.DISCARD_PHASE) {
                    // 今の14枚からどれか1枚を切ってテンパイになるか判定
                    val allTiles = if (me.drawnTile != null) me.hand + me.drawnTile else me.hand
                    val canTenpai = allTiles.indices.any { idx ->
                        val remaining13 = allTiles.filterIndexed { i, _ -> i != idx }
                        WinChecker.isTenpai(remaining13, meldCount = 0)
                    }
                    val canRiichi = !me.isRiichi &&
                        me.melds.isEmpty() &&
                        me.score >= 1000 &&
                        state.remainingDraws >= 4 &&
                        canTenpai

                                            // 暗槓できる牌（4枚揃い）
                        val closedKanTarget = allTiles
                            .groupBy { it.suit to it.number }
                            .entries
                            .firstOrNull { it.value.size == 4 }
                            ?.key

                        // 加槓できる牌（ポン済み＋同じ牌を所持）
                        val addedKanTarget = me.melds
                            .firstOrNull { meld ->
                                meld.type == MeldType.PON &&
                                allTiles.any { t ->
                                    t.suit == meld.tiles.first().suit &&
                                    t.number == meld.tiles.first().number
                                }
                            }
                            ?.let { it.tiles.first().suit to it.tiles.first().number }

                        if (!me.isRiichi && state.remainingDraws > 0) {
                            closedKanTarget?.let { (suit, number) ->
                                Button(
                                    onClick = { viewModel.onClosedKan(suit, number) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA))
                                ) {
                                    Text("暗槓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            addedKanTarget?.let { (suit, number) ->
                                Button(
                                    onClick = { viewModel.onAddedKan(suit, number) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA))
                                ) {
                                    Text("加槓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        val canNorthDora = viewModel.isNorthDoraEnabled() &&
                            state.remainingDraws > 0 &&
                            allTiles.any { it.suit == com.example.boardgame.core.Suit.HONOR && it.number == 4 }

                        if (canNorthDora) {
                            Button(
                                onClick = { viewModel.onNorthDora() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B))
                            ) {
                                Text("北抜き", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = if (isRiichiMode) {
                                "リーチ宣言牌を選んで2回タップ"
                            } else {
                                "あなたの番（2回タップで打牌）"
                            },
                            color = if (isRiichiMode) Color(0xFFFFAB91) else Color(0xFFFFF59D),
                            fontSize = 12.sp,
                            fontWeight = if (isRiichiMode) FontWeight.Bold else FontWeight.Normal
                        )

                        if (canRiichi) {
                            Button(
                                onClick = { viewModel.toggleRiichiMode() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRiichiMode) Color(0xFFD32F2F) else Color(0xFFFFB300),
                                    contentColor = if (isRiichiMode) Color.White else Color(0xFF1B1B1B)
                                )
                            ) {
                                Text(
                                    text = if (isRiichiMode) "リーチ解除" else "リーチ",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (me.isRiichi) {

                    Text(
                        text = "リーチ中（自動ツモ切り）",
                        color = Color(0xFFFF8A80),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                // 手牌＋ツモ牌＋副露
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    me.hand.forEach { tile ->
                        TileView(
                            tile = tile,
                            isSelected = selectedTileId == tile.id,
                            width = 44.dp,
                            height = 62.dp,
                            onClick = { viewModel.onTileTapped(tile.id) }
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }

                    me.drawnTile?.let { drawn ->
                        Spacer(modifier = Modifier.width(14.dp))
                        TileView(
                            tile = drawn,
                            isSelected = selectedTileId == drawn.id,
                            width = 44.dp,
                            height = 62.dp,
                            onClick = { viewModel.onTileTapped(drawn.id) }
                        )
                    }

                    // 副露（ポンした3枚などを右端に並べる）
                    if (me.melds.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(18.dp))
                        MeldArea(melds = me.melds)
                    }
                    if (me.nukidora.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            me.nukidora.forEach { tile ->
                                TileView(tile = tile, width = 28.dp, height = 39.dp)
                            }
                        }
                    }
                }
            }
            // 上（対面CPU）の副露
            topCpu?.takeIf { it.melds.isNotEmpty() }?.let { cpu ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .graphicsLayer { rotationZ = 180f }
                ) {
                    MeldArea(melds = cpu.melds)
                }
            }

            // 左（上家CPU）の副露
            leftCpu?.takeIf { it.melds.isNotEmpty() }?.let { cpu ->
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                        .graphicsLayer { rotationZ = 90f }
                ) {
                    MeldArea(melds = cpu.melds)
                }
            }

            // 右（下家CPU）の副露
            rightCpu?.takeIf { it.melds.isNotEmpty() }?.let { cpu ->
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp)
                        .graphicsLayer { rotationZ = -90f }
                ) {
                    MeldArea(melds = cpu.melds)
                }
            }
        }

                // ロン・カン・ポン・チー・スキップの割り込みボタン
        if (state.phase == GamePhase.CLAIM_WAIT_PHASE) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (canRon) {
                    Button(
                        onClick = { viewModel.onClaimRon() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000))
                    ) {
                        Text("ロン", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                if (canKan) {
                    Button(
                        onClick = { viewModel.onClaimKan() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8E24AA))
                    ) {
                        Text("カン", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (canPon) {
                    Button(
                        onClick = { viewModel.onClaimPon() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBC02D))
                    ) {
                        Text("ポン", color = Color(0xFF1B1B1B), fontWeight = FontWeight.Bold)
                    }
                }

                // ★ここがチーボタン（複数パターンあるときは自動で2つ以上並ぶ）
                val chiOptions = availableClaims.filter { it.type == ClaimType.CHI }
                chiOptions.forEachIndexed { index, option ->
                    val label = if (chiOptions.size == 1) {
                        "チー"
                    } else {
                        val nums = option.tilesFromHand.sortedBy { it.number }.joinToString("・") { it.number.toString() }
                        "チー($nums)"
                    }
                    Button(
                        onClick = { viewModel.onClaimChi(index) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF03A9F4))
                    ) {
                        Text(label, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Button(onClick = { viewModel.onClaimSkip() }) {
                    Text("スキップ")
                }
            }
        }
            // 自分のターンでツモ和了できるときの「ツモ」ボタン
        if (state.phase == GamePhase.DISCARD_PHASE && state.currentTurnIndex == 0 && viewModel.canTsumo(state)) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { viewModel.onTsumo() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000))
                ) {
                    Text("ツモ", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        

        // 流局・終了時のオーバーレイ
        if (state.phase == GamePhase.ROUND_END || state.phase == GamePhase.MATCH_END) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF263238)
                ) {
                                        Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = roundResultText,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        // ロン和了時の役一覧と点数
                        lastYakuResult?.let { eval ->
                            Spacer(modifier = Modifier.height(12.dp))
                            eval.yakuList.forEach { yaku ->
                                Row(
                                    modifier = Modifier.width(240.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(yaku.name, color = Color(0xFFE0E0E0), fontSize = 14.sp)
                                    Text(
                                        text = if (yaku.isYakuman) "役満" else "${yaku.han}飜",
                                        color = Color(0xFFFFE082),
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            if (eval.doraCount > 0) {
                                Row(
                                    modifier = Modifier.width(240.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("ドラ", color = Color(0xFFE0E0E0), fontSize = 14.sp)
                                    Text("${eval.doraCount}飜", color = Color(0xFFFFE082), fontSize = 14.sp)
                                }
                            }
                            if (eval.redDoraCount > 0) {
                                Row(
                                    modifier = Modifier.width(240.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("赤ドラ", color = Color(0xFFE0E0E0), fontSize = 14.sp)
                                    Text("${eval.redDoraCount}飜", color = Color(0xFFFF8A80), fontSize = 14.sp)
                                }
                            }
                            if (eval.uraDoraCount > 0) {
                                Row(
                                    modifier = Modifier.width(240.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("裏ドラ", color = Color(0xFFE0E0E0), fontSize = 14.sp)
                                    Text("${eval.uraDoraCount}飜", color = Color(0xFFFFE082), fontSize = 14.sp)
                                }
                            }
                        }

                        lastScoreResult?.let { score ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${evalLabelText(lastYakuResult?.label, score.label)}  ${score.displayText}",
                                color = Color(0xFFFFD54F),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        // 裏ドラ表示牌
                        if (state.uraDoraIndicators.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("裏ドラ表示", color = Color(0xFFFFE082), fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                state.uraDoraIndicators.forEach { ura ->
                                    TileView(tile = ura, width = 28.dp, height = 39.dp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.restartMatch() }) {
                            Text("もう一度遊ぶ")
                        }
                    }

                }
            }
        }
    }
}

/** 副露（ポン・チー・カン）の表示 */
@Composable
private fun MeldArea(melds: List<Meld>) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        melds.forEach { meld ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(1.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                meld.tiles.forEach { tile ->
                    TileView(
                        tile = tile,
                        width = 32.dp,
                        height = 45.dp
                    )
                }
            }
        }
    }
}

/** 場風を日本語1文字に変換 */
private fun Wind.toKanji(): String = when (this) {
    Wind.EAST -> "東"
    Wind.SOUTH -> "南"
    Wind.WEST -> "西"
    Wind.NORTH -> "北"
}

@Composable
private fun DiscardGrid(
    tiles: List<Tile>,
    tileWidth: Dp = 24.dp,
    tileHeight: Dp = 33.dp,
    rotationDegrees: Float = 0f,
    highlightedTileId: Int? = null,
    highlightColor: Color? = null
) {
    val rows = tiles.chunked(6)
    Column(
        modifier = Modifier.graphicsLayer { rotationZ = rotationDegrees },
        verticalArrangement = Arrangement.spacedBy(1.dp),
        horizontalAlignment = Alignment.Start
    ) {
        rows.forEach { rowTiles ->
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                rowTiles.forEach { tile ->
                    TileView(
                        tile = tile,
                        width = tileWidth,
                        height = tileHeight,
                        highlightColor = if (tile.id == highlightedTileId) highlightColor else null
                    )
                }
            }
        }
    }
}


/** 中央のスコア盤と、その4辺に密着する4人分の河 */
@Composable
private fun CenterBoardWithDiscards(
    state: GameState,
    self: PlayerState?,
    rightCpu: PlayerState?,
    topCpu: PlayerState?,
    leftCpu: PlayerState?,
    highlightedDiscardId: Int? = null,      // ★ここに追加
    discardHighlightColor: Color? = null    // ★ここに追加
) {
    val boardSize = 136.dp
    val riverGap = 6.dp // 中央盤と河のすき間（密着感の調整）

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.padding(4.dp)
    ) {
        // 中央の四角い表示盤（局・本場・残り・供託・4家の点棒）
        Surface(
            modifier = Modifier.size(boardSize),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF0A2410),
            shadowElevation = 6.dp,
            border = BorderStroke(2.dp, Color(0xFF3E6B46))
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                // 上（対面）の点数
                topCpu?.let {
                    Text(
                        text = "${it.wind.toKanji()} ${it.score}",
                        color = if (state.currentTurnIndex == it.seatIndex) Color(0xFFFFD54F) else Color(0xFFC8E6C9),
                        fontSize = 11.sp,
                        fontWeight = if (state.currentTurnIndex == it.seatIndex) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
                // 下（自分）の点数
                self?.let {
                    Text(
                        text = "${it.wind.toKanji()} ${it.score}",
                        color = if (state.currentTurnIndex == it.seatIndex) Color(0xFFFFD54F) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = if (state.currentTurnIndex == it.seatIndex) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
                // 左（上家）の点数
                leftCpu?.let {
                    Text(
                        text = "${it.wind.toKanji()}\n${it.score}",
                        color = if (state.currentTurnIndex == it.seatIndex) Color(0xFFFFD54F) else Color(0xFFC8E6C9),
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }
                // 右（下家）の点数
                rightCpu?.let {
                    Text(
                        text = "${it.wind.toKanji()}\n${it.score}",
                        color = if (state.currentTurnIndex == it.seatIndex) Color(0xFFFFD54F) else Color(0xFFC8E6C9),
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }

                // ど真ん中：東1局 / 0本場 / 残り枚数 / 供託
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${state.roundWind.toKanji()}${state.roundNumber}局",
                        color = Color(0xFFFFE082),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${state.honba}本場",
                        color = Color.White,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "残 ${state.remainingDraws}",
                        color = Color(0xFFA5D6A7),
                        fontSize = 11.sp
                    )
                    if (state.riichiSticks > 0) {
                        Text(
                            text = "供託 ${state.riichiSticks}",
                            color = Color(0xFFFF8A80),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

                // 上（対面）の河：中央盤の上辺に密着
        topCpu?.let {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = -(boardSize / 2 + riverGap + 50.dp))
            ) {
                DiscardGrid(
                    tiles = it.discards,
                    rotationDegrees = 180f,
                    highlightedTileId = highlightedDiscardId,
                    highlightColor = discardHighlightColor
                )
            }
        }

        // 下（自分）の河：中央盤の下辺に密着
        self?.let {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = boardSize / 2 + riverGap + 50.dp)
            ) {
                DiscardGrid(
                    tiles = it.discards,
                    rotationDegrees = 0f,
                    highlightedTileId = highlightedDiscardId,
                    highlightColor = discardHighlightColor
                )
            }
        }

        // 左（上家）の河：中央盤の左辺に密着
        leftCpu?.let {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = -(boardSize / 2 + riverGap + 56.dp))
            ) {
                DiscardGrid(
                    tiles = it.discards,
                    rotationDegrees = 90f,
                    highlightedTileId = highlightedDiscardId,
                    highlightColor = discardHighlightColor
                )
            }
        }

        // 右（下家）の河：中央盤の右辺に密着
        rightCpu?.let {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = boardSize / 2 + riverGap + 56.dp)
            ) {
                DiscardGrid(
                    tiles = it.discards,
                    rotationDegrees = -90f,
                    highlightedTileId = highlightedDiscardId,
                    highlightColor = discardHighlightColor
                )
            }
        }
    }
}
private fun evalLabelText(yakuLabel: String?, scoreLabel: String): String {
    return if (!yakuLabel.isNullOrBlank() && yakuLabel.contains("役満")) yakuLabel else scoreLabel
}

