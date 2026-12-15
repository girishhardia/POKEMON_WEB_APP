package com.pokesim.api.dto;

import com.pokesim.engine.model.PokemonType;
import com.pokesim.engine.model.SpriteSet;
import com.pokesim.engine.model.StatType;
import com.pokesim.engine.model.StatusCondition;

import java.util.List;
import java.util.Map;

public record PokemonStateDTO(
        int teamIndex,
        String speciesId,
        String name,
        int level,
        List<PokemonType> types,
        int currentHp,
        int maxHp,
        boolean fainted,
        StatusCondition status,
        boolean confused,
        boolean mustRecharge,
        Integer chargingMoveIndex,
        String abilityId,
        String itemId,
        boolean itemConsumed,
        String nature,
        Map<StatType, Integer> stages,
        SpriteSet sprites,
        List<MoveSlotDTO> moves
) {
}
