package com.pokesim.api.dto;

import com.pokesim.battle.BattleMode;
import com.pokesim.engine.model.PlayerSide;

import java.util.List;

public record BattleResponseDTO(
        String battleId,
        String roomCode,
        BattleMode mode,
        PlayerSide side,
        String playerToken,
        BattleStateDTO battleState,
        List<BattleEventDTO> initialEvents
) {
    public BattleResponseDTO(
            String battleId,
            String roomCode,
            BattleMode mode,
            PlayerSide side,
            String playerToken,
            BattleStateDTO battleState
    ) {
        this(battleId, roomCode, mode, side, playerToken, battleState, List.of());
    }
}
