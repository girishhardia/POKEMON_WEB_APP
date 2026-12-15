package com.pokesim.api.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record JoinBattleRequest(
        @NotBlank(message = "roomCode is required") String roomCode,
        String starterId,
        List<String> teamIds,
        List<PokemonConfigDTO> teamConfigs
) {
}
