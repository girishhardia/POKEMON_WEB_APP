package com.pokesim.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.pokesim.engine.model.*;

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
        String reason,
        Weather weather,
        Terrain terrain,
        HazardType hazard,
        Integer layers,
        Boolean added,
        String abilityName,
        String itemName,
        String detail
) {
    public BattleEventDTO(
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
        this(
                type, turnNumber, actorSide, actorSlot, targetSide, targetSlot,
                teamIndex, pokemonName, moveName, moveType, damage, amount,
                remainingHp, maxHp, effectiveness, critical, stat, stagesDelta,
                newStage, status, volatileStatus, winnerSide, reason,
                null, null, null, null, null, null, null, null
        );
    }
}
