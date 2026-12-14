package com.pokesim.api.dto;

public record SubmitActionResultDTO(
        boolean resolved,
        boolean waitingForOpponent,
        BattleStateDTO battleState,
        TurnResolutionDTO resolution
) {
}
