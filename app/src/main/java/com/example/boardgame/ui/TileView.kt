package com.example.boardgame.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.boardgame.core.Suit
import com.example.boardgame.core.Tile

@Composable
fun TileView(
    tile: Tile,
    isSelected: Boolean = false,
    width: Dp = 44.dp,
    height: Dp = 62.dp,
    onClick: (() -> Unit)? = null
) {
    val liftOffset by animateDpAsState(
        targetValue = if (isSelected) (-10).dp else 0.dp,
        label = "tileLift"
    )

    val textColor = when {
        tile.isRed -> Color(0xFFD32F2F)
        tile.suit == Suit.MAN -> Color(0xFFB71C1C)
        tile.suit == Suit.PIN -> Color(0xFF1565C0)
        tile.suit == Suit.SOU -> Color(0xFF2E7D32)
        else -> when (tile.number) {
            5 -> Color(0xFF616161) // 白
            6 -> Color(0xFF2E7D32) // 發
            7 -> Color(0xFFD32F2F) // 中
            else -> Color(0xFF212121)
        }
    }

    val (topLabel, bottomLabel) = formatTileLabels(tile)
    val clickModifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier

    Surface(
        modifier = Modifier
            .offset(y = liftOffset)
            .size(width = width, height = height)
            .then(clickModifier),
        shape = RoundedCornerShape(6.dp),
        color = if (isSelected) Color(0xFFFFF8E1) else Color(0xFFFAF9F2),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color(0xFFFFA000) else Color(0xFFBDBDBD)
        ),
        shadowElevation = if (isSelected) 6.dp else 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (bottomLabel.isEmpty()) {
                Text(
                    text = topLabel,
                    color = textColor,
                    fontSize = (width.value * 0.42f).sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = topLabel,
                        color = textColor,
                        fontSize = (width.value * 0.36f).sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = bottomLabel,
                        color = textColor,
                        fontSize = (width.value * 0.25f).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun formatTileLabels(tile: Tile): Pair<String, String> {
    return when (tile.suit) {
        Suit.MAN -> "${tile.number}" to "萬"
        Suit.PIN -> "${tile.number}" to "筒"
        Suit.SOU -> "${tile.number}" to "索"
        Suit.HONOR -> when (tile.number) {
            1 -> "東" to ""
            2 -> "南" to ""
            3 -> "西" to ""
            4 -> "北" to ""
            5 -> "白" to ""
            6 -> "發" to ""
            7 -> "中" to ""
            else -> "?" to ""
        }
    }
}
