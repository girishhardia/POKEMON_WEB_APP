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

    public JsonCatalogRepository(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    void loadCatalog() {
        try (InputStream movesStream = new ClassPathResource("data/moves.json").getInputStream();
             InputStream pokedexStream = new ClassPathResource("data/pokedex.json").getInputStream()) {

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
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load Pokédex or Moves catalog JSON", ex);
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
            List<StatChangeEffect> statChanges,
            StatusEffect statusEffect,
            String description
    ) {
    }
}
