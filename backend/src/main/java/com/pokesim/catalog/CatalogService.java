package com.pokesim.catalog;

import com.pokesim.api.dto.PokemonConfigDTO;
import com.pokesim.engine.calc.StatCalculator;
import com.pokesim.engine.model.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatalogService {

    private static final List<String> STARTER_IDS = List.of("bulbasaur", "charmander", "squirtle");

    private final PokedexRepository pokedexRepository;
    private final MoveRepository moveRepository;
    private final JsonCatalogRepository jsonCatalogRepository;

    public CatalogService(
            PokedexRepository pokedexRepository,
            MoveRepository moveRepository,
            JsonCatalogRepository jsonCatalogRepository
    ) {
        this.pokedexRepository = pokedexRepository;
        this.moveRepository = moveRepository;
        this.jsonCatalogRepository = jsonCatalogRepository;
    }

    public List<StarterCatalogDTO> getStarters() {
        return STARTER_IDS.stream()
                .map(this::getSpeciesOrThrow)
                .map(this::toCatalogDTO)
                .toList();
    }

    public List<StarterCatalogDTO> getAllPokemon() {
        return getAllPokemon(null);
    }

    public List<StarterCatalogDTO> getAllPokemon(Integer generation) {
        return pokedexRepository.findAll().stream()
                .filter(s -> generation == null || s.generation() == generation)
                .map(this::toCatalogDTO)
                .toList();
    }

    public List<AbilityCatalogItem> getAllAbilities() {
        return jsonCatalogRepository.findAllAbilities();
    }

    public List<ItemCatalogItem> getAllItems() {
        return jsonCatalogRepository.findAllItems();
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
                species.generation(),
                species.types(),
                species.baseStats(),
                lv50,
                species.abilities(),
                species.hasEvolution(),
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
        return createLevel50Instance(new PokemonConfigDTO(speciesId, null, null, null, null, null));
    }

    public String resolveAndValidateAbility(PokemonSpecies species, String requestedAbilityId) {
        if (requestedAbilityId == null || requestedAbilityId.isBlank()) {
            return species.abilities().isEmpty() ? null : species.abilities().get(0);
        }
        String normalized = requestedAbilityId.trim().toLowerCase();
        if (!species.abilities().isEmpty() && !species.abilities().contains(normalized)) {
            throw new IllegalArgumentException(
                    species.name() + " cannot have ability: " + requestedAbilityId
            );
        }
        return normalized;
    }

    public PokemonInstance createLevel50Instance(PokemonConfigDTO config) {
        if (config == null || config.speciesId() == null || config.speciesId().isBlank()) {
            throw new IllegalArgumentException("speciesId is required");
        }
        PokemonSpecies species = getSpeciesOrThrow(config.speciesId());
        Nature nature = Nature.fromId(config.nature());
        StatBlock ivs = config.ivs() == null ? StatBlock.uniform(StatCalculator.DEFAULT_IV) : config.ivs();
        StatBlock evs = config.evs() == null ? StatBlock.ZERO : config.evs();
        StatBlock stats = StatCalculator.calculateStats(species.baseStats(), StatCalculator.DEFAULT_LEVEL, ivs, evs, nature);

        String abilityId = resolveAndValidateAbility(species, config.abilityId());
        String itemId = (config.itemId() != null && !config.itemId().isBlank())
                ? config.itemId().trim().toLowerCase()
                : null;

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
                slots,
                abilityId,
                itemId,
                nature,
                ivs,
                evs,
                species.hasEvolution()
        );
    }

    public record StarterCatalogDTO(
            String id,
            int dexNumber,
            String name,
            int generation,
            List<PokemonType> types,
            StatBlock baseStats,
            StatBlock level50Stats,
            List<String> abilities,
            boolean hasEvolution,
            SpriteSet sprites,
            List<Move> moves
    ) {
    }
}
