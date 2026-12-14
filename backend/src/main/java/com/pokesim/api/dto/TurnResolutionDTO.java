package com.pokesim.api.dto;

import java.util.List;
import java.util.UUID;

public record TurnResolutionDTO(
        String resolutionId,
        String battleId,
        int turnNumber,
        List<BattleEventDTO> events,
        BattleStateDTO battleState
) {
    public TurnResolutionDTO(
            String battleId,
            int turnNumber,
            List<BattleEventDTO> events,
            BattleStateDTO battleState
    ) {
        this(UUID.randomUUID().toString(), battleId, turnNumber, events, battleState);
    }
}
