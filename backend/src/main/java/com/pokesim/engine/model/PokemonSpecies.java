package com.pokesim.engine.model;

import java.util.List;

public record PokemonSpecies(
        String id,
        int dexNumber,
        String name,
        int generation,
        List<PokemonType> types,
        StatBlock baseStats,
        List<String> abilities,
        boolean hasEvolution,
        List<String> moveIds,
        SpriteSet sprites
) {
    public PokemonSpecies {
        generation = Math.max(1, generation);
        types = types == null ? List.of() : List.copyOf(types);
        abilities = abilities == null ? List.of() : List.copyOf(abilities);
        moveIds = moveIds == null ? List.of() : List.copyOf(moveIds);
    }

    public PokemonSpecies(
            String id,
            int dexNumber,
            String name,
            List<PokemonType> types,
            StatBlock baseStats,
            List<String> moveIds,
            SpriteSet sprites
    ) {
        this(id, dexNumber, name, 1, types, baseStats, List.of(), false, moveIds, sprites);
    }
}
