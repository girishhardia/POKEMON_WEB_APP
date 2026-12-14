package com.pokesim.catalog;

import com.pokesim.engine.calc.StatCalculator;
import com.pokesim.engine.model.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatalogService {

    private static final List<String> STARTER_IDS = List.of("bulbasaur", "charmander", "squirtle");

    private final PokedexRepository pokedexRepository;
    private final MoveRepository moveRepository;

    public CatalogService(PokedexRepository pokedexRepository, MoveRepository moveRepository) {
        this.pokedexRepository = pokedexRepository;
        this.moveRepository = moveRepository;
    }

    public List<StarterCatalogDTO> getStarters() {
        return STARTER_IDS.stream()
                .map(this::getSpeciesOrThrow)
                .map(this::toCatalogDTO)
                .toList();
    }

    public List<StarterCatalogDTO> getAllPokemon() {
        return pokedexRepository.findAll().stream()
                .map(this::toCatalogDTO)
                .toList();
    }

    private StarterCatalogDTO toCatalogDTO(PokemonSpecies species) {
        StatBlock lv50 = StatCalculator.calculateStats(species.baseStats(), StatCalculator.DEFAULT_LEVEL);
        List<Move> moves = species.moveIds().stream()
                .map(this::getMoveOrThrow)
                .toList();
        return new StarterCatalogDTO(
                species.id(),
                species.dexNumber(),
                species.name(),
                species.types(),
                species.baseStats(),
                lv50,
                species.sprites(),
                moves
        );
    }

    public PokemonSpecies getSpeciesOrThrow(String speciesId) {
        return pokedexRepository.findById(speciesId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown starter Pokémon: " + speciesId));
    }

    public Move getMoveOrThrow(String moveId) {
        return moveRepository.findMoveById(moveId)
                .orElseThrow(() -> new IllegalStateException("Unknown move in catalog: " + moveId));
    }

    public PokemonInstance createLevel50Instance(String speciesId) {
        PokemonSpecies species = getSpeciesOrThrow(speciesId);
        StatBlock stats = StatCalculator.calculateStats(species.baseStats(), StatCalculator.DEFAULT_LEVEL);
        List<MoveSlot> slots = species.moveIds().stream()
                .map(this::getMoveOrThrow)
                .map(MoveSlot::new)
                .toList();
        return new PokemonInstance(
                species.id(),
                species.name(),
                StatCalculator.DEFAULT_LEVEL,
                species.types(),
                stats,
                slots
        );
    }

    public record StarterCatalogDTO(
            String id,
            int dexNumber,
            String name,
            List<PokemonType> types,
            StatBlock baseStats,
            StatBlock level50Stats,
            SpriteSet sprites,
            List<Move> moves
    ) {
    }
}
