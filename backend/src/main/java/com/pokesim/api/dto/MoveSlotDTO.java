package com.pokesim.api.dto;

import com.pokesim.engine.model.MoveCategory;
import com.pokesim.engine.model.MoveTargetScope;
import com.pokesim.engine.model.PokemonType;

public record MoveSlotDTO(
        String id,
        String name,
        PokemonType type,
        MoveCategory category,
        int power,
        Integer accuracy,
        int currentPp,
        int maxPp,
        int priority,
        MoveTargetScope targetScope,
        String description
) {
}
