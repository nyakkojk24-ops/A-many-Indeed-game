package com.example.boardgame.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.boardgame.core.Suit
import com.example.boardgame.core.Tile

private val IvoryTop = Color(0xFFFFFDF7)
private val IvoryBottom = Color(0xFFECE6D8)
private val TileBackGreen = Color(0xFF1F7A3E)
private val TileSideYellow = Color(0xFFCFA54A)
private val InkRed = Color(0xFFC62828)
private val InkGreen = Color(0xFF1B5E20)
private val InkBlue = Color(0xFF0D47A1)
private val InkBlack = Color(0xFF1E1E1E)

@Composable
fun TileView(
    tile = tile,
    isSelected = selectedTileId == tile.id,
    highlightColor = highlightedHandColors[tile.id],
    width = 44.dp,
    height = 62.dp,
    onClick = { viewModel.onTileTapped(tile.id) }
) {
    val liftY = if (isSelected) (-8).dp else 0.dp
    val depth = 5.dp
    val corner = RoundedCornerShape(6.dp)

    val clickModifier = if (onClick != null) {
        Modifier.clickable { onClick() }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .offset(y = liftY)
            .width(width)
            .height(height + depth)
            .then(clickModifier)
    ) {
        // 1. 牌の背面（一番下の緑の層）
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(width)
                .height(height)
                .shadow(elevation = if (highlightColor != null) 8.dp else 3.dp, shape = corner)
                .clip(corner)
                .background(TileBackGreen)
        )

        // 2. 牌の側面（中間の竹色・黄色っぽい層）
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-2).dp)
                .width(width)
                .height(height)
                .clip(corner)
                .background(TileSideYellow)
        )

        // 3. 牌の表面（白いアイボリー面＋グラデーション＋枠線）
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(width)
                .height(height)
                .clip(corner)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(IvoryTop, IvoryBottom)
                    )
                )
                                .border(
                    width = when {
                        isSelected -> 2.dp
                        highlightColor != null -> 2.5.dp
                        else -> 1.dp
                    },
                    color = when {
                        isSelected -> Color(0xFFFFB300)
                        highlightColor != null -> highlightColor
                        else -> Color(0xFFCBC3B0)
                    },
                    shape = corner
                )
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            when (tile.suit) {
                Suit.MAN -> ManTileContent(number = tile.number, isRed = tile.isRed)
                Suit.PIN -> PinTileContent(number = tile.number, isRed = tile.isRed)
                Suit.SOU -> SouTileContent(number = tile.number, isRed = tile.isRed)
                Suit.HONOR -> HonorTileContent(number = tile.number)
            }
        }
    }
}

@Composable
private fun ManTileContent(number: Int, isRed: Boolean) {
    val kanji = when (number) {
        1 -> "一"
        2 -> "二"
        3 -> "三"
        4 -> "四"
        5 -> "五"
        6 -> "六"
        7 -> "七"
        8 -> "八"
        9 -> "九"
        else -> number.toString()
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = kanji,
            color = if (isRed) InkRed else InkBlack,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 18.sp
        )
        Text(
            text = "萬",
            color = InkRed,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun HonorTileContent(number: Int) {
    val (label, color) = when (number) {
        1 -> "東" to InkBlack
        2 -> "南" to InkBlack
        3 -> "西" to InkBlack
        4 -> "北" to InkBlack
        5 -> "白" to InkBlue
        6 -> "發" to InkGreen
        7 -> "中" to InkRed
        else -> "?" to InkBlack
    }

    if (number == 5) {
        // 白は青い二重枠っぽく描画
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
                .border(1.5.dp, Color(0xFF90CAF9), RoundedCornerShape(3.dp))
        )
    } else {
        Text(
            text = label,
            color = color,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun PinTileContent(number: Int, isRed: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
        val w = size.width
        val h = size.height
        val rSmall = minOf(w, h) * 0.16f
        val rMid = minOf(w, h) * 0.21f

        val positions: List<Triple<Float, Float, Color>> = when (number) {
            1 -> listOf(Triple(0.5f, 0.5f, InkRed))
            2 -> listOf(
                Triple(0.5f, 0.25f, InkBlue),
                Triple(0.5f, 0.75f, InkGreen)
            )
            3 -> listOf(
                Triple(0.25f, 0.2f, InkBlue),
                Triple(0.5f, 0.5f, InkRed),
                Triple(0.75f, 0.8f, InkGreen)
            )
            4 -> listOf(
                Triple(0.28f, 0.25f, InkBlue),
                Triple(0.72f, 0.25f, InkGreen),
                Triple(0.28f, 0.75f, InkGreen),
                Triple(0.72f, 0.75f, InkBlue)
            )
            5 -> {
                val c = if (isRed) InkRed else InkBlue
                listOf(
                    Triple(0.26f, 0.22f, c),
                    Triple(0.74f, 0.22f, if (isRed) InkRed else InkGreen),
                    Triple(0.5f, 0.5f, InkRed),
                    Triple(0.26f, 0.78f, if (isRed) InkRed else InkGreen),
                    Triple(0.74f, 0.78f, c)
                )
            }
            6 -> listOf(
                Triple(0.28f, 0.2f, InkGreen),
                Triple(0.72f, 0.2f, InkGreen),
                Triple(0.28f, 0.55f, InkRed),
                Triple(0.72f, 0.55f, InkRed),
                Triple(0.28f, 0.82f, InkRed),
                Triple(0.72f, 0.82f, InkRed)
            )
            7 -> listOf(
                Triple(0.22f, 0.16f, InkGreen),
                Triple(0.5f, 0.25f, InkGreen),
                Triple(0.78f, 0.34f, InkGreen),
                Triple(0.28f, 0.6f, InkRed),
                Triple(0.72f, 0.6f, InkRed),
                Triple(0.28f, 0.85f, InkRed),
                Triple(0.72f, 0.85f, InkRed)
            )
            8 -> listOf(
                Triple(0.28f, 0.14f, InkBlue),
                Triple(0.72f, 0.14f, InkBlue),
                Triple(0.28f, 0.38f, InkBlue),
                Triple(0.72f, 0.38f, InkBlue),
                Triple(0.28f, 0.62f, InkBlue),
                Triple(0.72f, 0.62f, InkBlue),
                Triple(0.28f, 0.86f, InkBlue),
                Triple(0.72f, 0.86f, InkBlue)
            )
            9 -> listOf(
                Triple(0.2f, 0.18f, InkGreen), Triple(0.5f, 0.18f, InkGreen), Triple(0.8f, 0.18f, InkGreen),
                Triple(0.2f, 0.5f, InkRed), Triple(0.5f, 0.5f, InkRed), Triple(0.8f, 0.5f, InkRed),
                Triple(0.2f, 0.82f, InkBlue), Triple(0.5f, 0.82f, InkBlue), Triple(0.8f, 0.82f, InkBlue)
            )
            else -> emptyList()
        }

        val radius = when (number) {
            1 -> minOf(w, h) * 0.38f
            2, 3 -> rMid
            else -> rSmall
        }

        for ((px, py, color) in positions) {
            val center = Offset(w * px, h * py)
            drawPinCircle(center = center, radius = radius, color = color)
        }
    }
}

private fun DrawScope.drawPinCircle(center: Offset, radius: Float, color: Color) {
    drawCircle(color = color, radius = radius, center = center)
    drawCircle(color = IvoryTop, radius = radius * 0.72f, center = center, style = Stroke(width = radius * 0.18f))
    drawCircle(color = IvoryTop, radius = radius * 0.24f, center = center)
}

@Composable
private fun SouTileContent(number: Int, isRed: Boolean) {
    if (number == 1) {
        // 一索は分かりやすく緑＋赤の紋章風デザイン
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(30.dp)) {
                val c = center
                drawCircle(color = InkGreen, radius = size.minDimension * 0.42f, center = c)
                drawCircle(color = InkRed, radius = size.minDimension * 0.22f, center = c)
                drawCircle(color = IvoryTop, radius = size.minDimension * 0.1f, center = c)
            }
        }
        return
    }

    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 3.dp)) {
        val w = size.width
        val h = size.height
        val stickW = w * 0.17f
        val stickH = if (number <= 3) h * 0.38f else h * 0.27f

        val sticks: List<Triple<Float, Float, Color>> = when (number) {
            2 -> listOf(
                Triple(0.5f, 0.25f, InkGreen),
                Triple(0.5f, 0.75f, InkGreen)
            )
            3 -> listOf(
                Triple(0.5f, 0.25f, InkGreen),
                Triple(0.28f, 0.75f, InkGreen),
                Triple(0.72f, 0.75f, InkGreen)
            )
            4 -> listOf(
                Triple(0.28f, 0.25f, InkGreen),
                Triple(0.72f, 0.25f, InkGreen),
                Triple(0.28f, 0.75f, InkGreen),
                Triple(0.72f, 0.75f, InkGreen)
            )
            5 -> {
                val c = if (isRed) InkRed else InkGreen
                listOf(
                    Triple(0.22f, 0.22f, c),
                    Triple(0.78f, 0.22f, c),
                    Triple(0.5f, 0.5f, InkRed),
                    Triple(0.22f, 0.78f, c),
                    Triple(0.78f, 0.78f, c)
                )
            }
            6 -> listOf(
                Triple(0.2f, 0.25f, InkGreen), Triple(0.5f, 0.25f, InkGreen), Triple(0.8f, 0.25f, InkGreen),
                Triple(0.2f, 0.75f, InkGreen), Triple(0.5f, 0.75f, InkGreen), Triple(0.8f, 0.75f, InkGreen)
            )
            7 -> listOf(
                Triple(0.5f, 0.16f, InkRed),
                Triple(0.2f, 0.5f, InkGreen), Triple(0.5f, 0.5f, InkGreen), Triple(0.8f, 0.5f, InkGreen),
                Triple(0.2f, 0.84f, InkGreen), Triple(0.5f, 0.84f, InkGreen), Triple(0.8f, 0.84f, InkGreen)
            )
            8 -> listOf(
                Triple(0.2f, 0.18f, InkGreen), Triple(0.4f, 0.34f, InkGreen), Triple(0.6f, 0.34f, InkGreen), Triple(0.8f, 0.18f, InkGreen),
                Triple(0.2f, 0.82f, InkGreen), Triple(0.4f, 0.66f, InkGreen), Triple(0.6f, 0.66f, InkGreen), Triple(0.8f, 0.82f, InkGreen)
            )
            9 -> listOf(
                Triple(0.2f, 0.17f, InkGreen), Triple(0.5f, 0.17f, InkRed), Triple(0.8f, 0.17f, InkGreen),
                Triple(0.2f, 0.5f, InkGreen), Triple(0.5f, 0.5f, InkRed), Triple(0.8f, 0.5f, InkGreen),
                Triple(0.2f, 0.83f, InkGreen), Triple(0.5f, 0.83f, InkRed), Triple(0.8f, 0.83f, InkGreen)
            )
            else -> emptyList()
        }

        for ((px, py, color) in sticks) {
            drawBambooStick(
                center = Offset(w * px, h * py),
                width = stickW,
                height = stickH,
                color = color
            )
        }
    }
}

private fun DrawScope.drawBambooStick(center: Offset, width: Float, height: Float, color: Color) {
    val topLeft = Offset(center.x - width / 2f, center.y - height / 2f)
    drawRoundRect(
        color = color,
        topLeft = topLeft,
        size = Size(width, height),
        cornerRadius = CornerRadius(width / 2f, width / 2f)
    )
    // 竹の節（真ん中の白い線）
    drawLine(
        color = IvoryTop,
        start = Offset(topLeft.x + 1f, center.y),
        end = Offset(topLeft.x + width - 1f, center.y),
        strokeWidth = 2f
    )
}
