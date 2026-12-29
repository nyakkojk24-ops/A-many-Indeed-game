package com.example.boardgame.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.boardgame.core.GamePhase
import com.example.boardgame.core.PlayerState

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val state by viewModel.gameState.collectAsState()
    val selectedTileId by viewModel.selectedTileId.collectAsState()

    val self = state.players.getOrNull(0)
    val rightCpu = state.players.getOrNull(1)
    val topCpu = state.players.getOrNull(2)
    val leftCpu = state.players.getOrNull(3)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1B5E20)) // 卓のマット色
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 上：対面 (CPU 2) の情報と河
            topCpu?.let { cpu ->
                CpuDiscardArea(
                    player = cpu,
                    isCurrentTurn = state.currentTurnIndex == cpu.seatIndex
                )
            }

            // 中段：左CPU・中央ステータス・右CPU
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                leftCpu?.let { cpu ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        CpuDiscardArea(
                            player = cpu,
                            isCurrentTurn = state.currentTurnIndex == cpu.seatIndex
                        )
                    }
                }

                // 中央情報パネル
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0F3D13),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${state.roundWind} ${state.roundNumber}局",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "残り ${state.remainingDraws} 枚",
                            color = Color(0xFFC8E6C9),
                            fontSize = 14.sp
                        )
                        state.doraIndicators.firstOrNull()?.let { dora ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("ドラ表示 ", color = Color(0xFFFFE082), fontSize = 12.sp)
                                TileView(tile = dora, width = 26.dp, height = 36.dp)
                            }
                        }
                    }
                }

                rightCpu?.let { cpu ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        CpuDiscardArea(
                            player = cpu,
                            isCurrentTurn = state.currentTurnIndex == cpu.seatIndex
                        )
                    }
                }
            }

            // 下：自分の河と手牌
            self?.let { me ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 自分の河
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (state.currentTurnIndex == me.seatIndex && state.phase == GamePhase.DISCARD_PHASE) {
                                "あなたの番（2回タップで打牌）"
                            } else {
                                "あなたの河"
                            },
                            color = Color(0xFFFFF59D),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(me.discards, key = { it.id }) { tile ->
                                TileView(tile = tile, width = 26.dp, height = 36.dp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 自分の手牌（最大13枚）＋ ツモ牌（少し右に離して表示）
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
                    }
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
                            text = "流局（山終了）",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { viewModel.restartMatch() }) {
                            Text("もう一度遊ぶ")
                        }
                    }
                }
            }
                    if (state.phase == GamePhase.CLAIM_WAIT_PHASE) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(onClick = { viewModel.onClaimPon() }) {
                    Text("ポン")
                }
                Button(onClick = { viewModel.onClaimSkip() }) {
                    Text("スキップ")
                }
            }
        }
        }
    }
}

@Composable
private fun CpuDiscardArea(
    player: PlayerState,
    isCurrentTurn: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "${player.name} (${player.score})",
            color = if (isCurrentTurn) Color(0xFFFFD54F) else Color.White,
            fontSize = 12.sp,
            fontWeight = if (isCurrentTurn) FontWeight.Bold else FontWeight.Normal
        )
        Spacer(modifier = Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            items(player.discards.takeLast(8), key = { it.id }) { tile ->
                TileView(tile = tile, width = 22.dp, height = 31.dp)
            }
        }
    }
}
