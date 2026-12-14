package com.pokesim.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.pokesim.engine.model.PlayerSide;
import com.pokesim.engine.model.PokemonType;
import com.pokesim.engine.model.StatType;
import com.pokesim.engine.model.StatusCondition;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BattleEventDTO(
        String type,
        Integer turnNumber,
        PlayerSide actorSide,
        Integer actorSlot,
        PlayerSide targetSide,
        Integer targetSlot,
        Integer teamIndex,
        String pokemonName,
        String moveName,
        PokemonType moveType,
        Integer damage,
        Integer amount,
        Integer remainingHp,
        Integer maxHp,
        Double effectiveness,
        Boolean critical,
        StatType stat,
        Integer stagesDelta,
        Integer newStage,
        StatusCondition status,
        String volatileStatus,
        PlayerSide winnerSide,
        String reason
) {
}
