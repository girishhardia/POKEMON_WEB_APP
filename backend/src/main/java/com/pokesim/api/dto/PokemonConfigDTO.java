package com.pokesim.api.dto;

import com.pokesim.engine.model.StatBlock;

public record PokemonConfigDTO(
        String speciesId,
        String abilityId,
        String itemId,
        String nature,
        StatBlock ivs,
        StatBlock evs
) {
}
