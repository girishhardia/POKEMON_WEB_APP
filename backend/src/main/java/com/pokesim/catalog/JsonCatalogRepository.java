package com.pokesim.catalog;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pokesim.engine.model.*;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JsonCatalogRepository implements PokedexRepository, MoveRepository {

    private final ObjectMapper objectMapper;
    private final Map<String, PokemonSpecies> speciesById = new LinkedHashMap<>();
    private final Map<String, Move> movesById = new LinkedHashMap<>();
    private final Map<String, AbilityCatalogItem> abilitiesById = new LinkedHashMap<>();
    private final Map<String, ItemCatalogItem> itemsById = new LinkedHashMap<>();

    public JsonCatalogRepository(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    void loadCatalog() {
        try (InputStream movesStream = new ClassPathResource("data/moves.json").getInputStream();
             InputStream pokedexStream = new ClassPathResource("data/pokedex.json").getInputStream();
             InputStream abilitiesStream = new ClassPathResource("data/abilities.json").getInputStream();
             InputStream itemsStream = new ClassPathResource("data/items.json").getInputStream()) {

            List<MoveJsonRecord> moveRecords = objectMapper.readValue(movesStream, new TypeReference<>() {
            });
            for (MoveJsonRecord rec : moveRecords) {
                Move move = new Move(
                        rec.id(),
                        rec.name(),
                        rec.type(),
                        rec.category(),
                        rec.power(),
                        rec.accuracy(),
                        rec.pp(),
                        rec.priority(),
                        rec.critStage(),
                        rec.minHits() <= 0 ? 1 : rec.minHits(),
                        rec.maxHits() <= 0 ? 1 : rec.maxHits(),
                        rec.recoilPercent(),
                        rec.drainPercent(),
                        rec.flinchChance(),
                        rec.confusionChance(),
                        rec.requiresCharge(),
                        rec.semiInvulnerableState(),
                        rec.requiresRecharge(),
                        rec.crashOnMiss(),
                        rec.makesContact(),
                        rec.setsWeather(),
                        rec.setsTerrain(),
                        rec.setsHazard(),
                        rec.clearsHazards(),
                        rec.healPercent(),
                        rec.isProtect(),
                        rec.targetScope(),
                        rec.statChanges() == null ? List.of() : rec.statChanges(),
                        rec.statusEffect(),
                        rec.description()
                );
                movesById.put(move.id(), move);
            }

            List<PokemonSpecies> speciesList = objectMapper.readValue(pokedexStream, new TypeReference<>() {
            });
            for (PokemonSpecies species : speciesList) {
                speciesById.put(species.id(), species);
            }

            List<AbilityCatalogItem> abilityList = objectMapper.readValue(abilitiesStream, new TypeReference<>() {
            });
            for (AbilityCatalogItem ability : abilityList) {
                abilitiesById.put(ability.id(), ability);
            }

            List<ItemCatalogItem> itemList = objectMapper.readValue(itemsStream, new TypeReference<>() {
            });
            for (ItemCatalogItem item : itemList) {
                itemsById.put(item.id(), item);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load Pokédex, Moves, Abilities, or Items catalog JSON", ex);
        }
    }

    @Override
    public List<PokemonSpecies> findAll() {
        return List.copyOf(speciesById.values());
    }

    @Override
    public Optional<PokemonSpecies> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(speciesById.get(id.toLowerCase()));
    }

    @Override
    public List<Move> findAllMoves() {
        return List.copyOf(movesById.values());
    }

    @Override
    public Optional<Move> findMoveById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(movesById.get(id.toLowerCase()));
    }

    public List<AbilityCatalogItem> findAllAbilities() {
        return List.copyOf(abilitiesById.values());
    }

    public Optional<AbilityCatalogItem> findAbilityById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(abilitiesById.get(id.toLowerCase()));
    }

    public List<ItemCatalogItem> findAllItems() {
        return List.copyOf(itemsById.values());
    }

    public Optional<ItemCatalogItem> findItemById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(itemsById.get(id.toLowerCase()));
    }

    private record MoveJsonRecord(
            String id,
            String name,
            PokemonType type,
            MoveCategory category,
            int power,
            Integer accuracy,
            int pp,
            int priority,
            int critStage,
            int minHits,
            int maxHits,
            int recoilPercent,
            int drainPercent,
            int flinchChance,
            int confusionChance,
            boolean requiresCharge,
            String semiInvulnerableState,
            boolean requiresRecharge,
            boolean crashOnMiss,
            boolean makesContact,
            Weather setsWeather,
            Terrain setsTerrain,
            HazardType setsHazard,
            boolean clearsHazards,
            int healPercent,
            boolean isProtect,
            MoveTargetScope targetScope,
            List<StatChangeEffect> statChanges,
            StatusEffect statusEffect,
            String description
    ) {
    }
}
