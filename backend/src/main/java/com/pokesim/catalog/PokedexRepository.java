package com.pokesim.catalog;

import com.pokesim.engine.model.PokemonSpecies;

import java.util.List;
import java.util.Optional;

public interface PokedexRepository {
    List<PokemonSpecies> findAll();

    Optional<PokemonSpecies> findById(String id);
}
