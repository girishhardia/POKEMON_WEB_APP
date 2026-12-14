package com.pokesim.engine.model;

import java.util.List;

public record PokemonSpecies(
        String id,
        int dexNumber,
        String name,
        List<PokemonType> types,
        StatBlock baseStats,
        List<String> moveIds,
        SpriteSet sprites
) {
}
