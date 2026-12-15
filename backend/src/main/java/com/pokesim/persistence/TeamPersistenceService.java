package com.pokesim.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pokesim.api.dto.PokemonConfigDTO;
import com.pokesim.battle.ResourceNotFoundException;
import com.pokesim.catalog.CatalogService;
import com.pokesim.engine.model.BattleFormat;
import com.pokesim.engine.model.Nature;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TeamPersistenceService {

    private final SavedTeamRepository repository;
    private final CatalogService catalogService;
    private final ObjectMapper objectMapper;

    public TeamPersistenceService(
            SavedTeamRepository repository,
            CatalogService catalogService,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.catalogService = catalogService;
        this.objectMapper = objectMapper;
    }

    public List<TeamPresetDTO> listTeams() {
        return repository.findAllByOrderByUpdatedAtDesc().stream()
                .map(this::toDto)
                .toList();
    }

    public TeamPresetDTO saveTeam(SaveTeamRequest request) {
        if (request.slots().size() > 6) {
            throw new IllegalArgumentException("Team cannot exceed 6 Pokémon");
        }
        BattleFormat format = request.format() == null ? BattleFormat.SINGLES : request.format();
        for (PokemonConfigDTO slot : request.slots()) {
            if (slot == null || slot.speciesId() == null || slot.speciesId().isBlank()) {
                throw new IllegalArgumentException("Each team slot must specify speciesId");
            }
            var species = catalogService.getSpeciesOrThrow(slot.speciesId());
            catalogService.resolveAndValidateAbility(species, slot.abilityId());
            if (slot.evs() != null) {
                slot.evs().validateEvs();
            }
            if (slot.ivs() != null) {
                slot.ivs().validateIvs();
            }
            if (slot.nature() != null && !slot.nature().isBlank()) {
                Nature.fromId(slot.nature());
            }
        }

        Instant now = Instant.now();
        SavedTeamEntity entity = new SavedTeamEntity(
                UUID.randomUUID().toString(),
                request.name().trim(),
                format.name(),
                serializeSlots(request.slots()),
                now,
                now
        );
        return toDto(repository.save(entity));
    }

    public void deleteTeam(String id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Saved team not found: " + id);
        }
        repository.deleteById(id);
    }

    private TeamPresetDTO toDto(SavedTeamEntity entity) {
        return new TeamPresetDTO(
                entity.getId(),
                entity.getName(),
                BattleFormat.valueOf(entity.getFormat()),
                deserializeSlots(entity.getSlotsJson()),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private String serializeSlots(List<PokemonConfigDTO> slots) {
        try {
            return objectMapper.writeValueAsString(slots);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize team slots", ex);
        }
    }

    private List<PokemonConfigDTO> deserializeSlots(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize team slots", ex);
        }
    }
}
