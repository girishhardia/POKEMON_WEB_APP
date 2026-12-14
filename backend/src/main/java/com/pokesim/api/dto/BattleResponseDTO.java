package com.pokesim.api.dto;

import com.pokesim.battle.BattleMode;
import com.pokesim.engine.model.PlayerSide;

public record BattleResponseDTO(
        String battleId,
        String roomCode,
        BattleMode mode,
        PlayerSide side,
        String playerToken,
        BattleStateDTO battleState
) {
}
