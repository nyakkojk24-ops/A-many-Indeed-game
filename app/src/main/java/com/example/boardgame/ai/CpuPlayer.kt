package com.example.boardgame.ai

import com.example.boardgame.core.GameState

class CpuPlayer {
    fun chooseDiscardTileId(state: GameState): Int? {
        val currentPlayer = state.players.getOrNull(state.currentTurnIndex) ?: return null
        currentPlayer.drawnTile?.let { return it.id }
        return currentPlayer.hand.lastOrNull()?.id
    }
}

