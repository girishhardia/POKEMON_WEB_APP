package com.pokesim.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pokesim.api.dto.BattleEventDTO;
import com.pokesim.battle.BattleMode;
import com.pokesim.battle.BattleSession;
import com.pokesim.battle.ResourceNotFoundException;
import com.pokesim.engine.model.BattleFormat;
import com.pokesim.engine.model.BattleState;
import com.pokesim.engine.model.BattleStatus;
import com.pokesim.engine.model.PlayerSide;
import com.pokesim.engine.model.PokemonInstance;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class BattleHistoryService {

    private final BattleHistoryRepository repository;
    private final ObjectMapper objectMapper;

    public BattleHistoryService(BattleHistoryRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public void recordCompletedBattle(BattleSession session, String reason) {
        BattleState state = session.getState();
        if (state.getStatus() != BattleStatus.FINISHED) {
            return;
        }
        if (repository.findByBattleId(session.getBattleId()).isPresent()) {
            return;
        }
        List<TeamMemberSummary> p1Summary = summarizeTeam(state.getTeam(PlayerSide.PLAYER_1));
        List<TeamMemberSummary> p2Summary = summarizeTeam(state.getTeam(PlayerSide.PLAYER_2));
        BattleHistoryEntity entity = new BattleHistoryEntity(
                UUID.randomUUID().toString(),
                session.getBattleId(),
                session.getMode().name(),
                state.getFormat().name(),
                state.getWinner() == null ? null : state.getWinner().name(),
                reason,
                state.getTurnNumber(),
                toJson(p1Summary),
                toJson(p2Summary),
                toJson(session.getRecordedEvents()),
                Instant.now()
        );
        repository.save(entity);
    }

    public List<BattleHistorySummaryDTO> listRecent() {
        return repository.findTop50ByOrderByCompletedAtDesc().stream()
                .map(this::toSummaryDTO)
                .toList();
    }

    public BattleHistoryDetailDTO getByBattleId(String battleId) {
        BattleHistoryEntity entity = repository.findByBattleId(battleId)
                .orElseThrow(() -> new ResourceNotFoundException("Battle history not found: " + battleId));
        return toDetailDTO(entity);
    }

    private List<TeamMemberSummary> summarizeTeam(List<PokemonInstance> team) {
        return team.stream()
                .map(m -> new TeamMemberSummary(
                        m.getSpeciesId(),
                        m.getName(),
                        m.getCurrentHp(),
                        m.getMaxHp(),
                        m.isFainted(),
                        m.getAbilityId(),
                        m.getItemId(),
                        m.getNature() != null ? m.getNature().name() : "HARDY"
                ))
                .toList();
    }

    private BattleHistorySummaryDTO toSummaryDTO(BattleHistoryEntity e) {
        return new BattleHistorySummaryDTO(
                e.getBattleId(),
                BattleMode.valueOf(e.getMode()),
                BattleFormat.valueOf(e.getFormat()),
                e.getWinnerSide() == null ? null : PlayerSide.valueOf(e.getWinnerSide()),
                e.getReason(),
                e.getTurnsPlayed(),
                fromJson(e.getP1TeamJson(), new TypeReference<>() {}),
                fromJson(e.getP2TeamJson(), new TypeReference<>() {}),
                e.getCompletedAt()
        );
    }

    private BattleHistoryDetailDTO toDetailDTO(BattleHistoryEntity e) {
        return new BattleHistoryDetailDTO(
                e.getBattleId(),
                BattleMode.valueOf(e.getMode()),
                BattleFormat.valueOf(e.getFormat()),
                e.getWinnerSide() == null ? null : PlayerSide.valueOf(e.getWinnerSide()),
                e.getReason(),
                e.getTurnsPlayed(),
                fromJson(e.getP1TeamJson(), new TypeReference<>() {}),
                fromJson(e.getP2TeamJson(), new TypeReference<>() {}),
                e.getEventsJson() == null ? List.of() : fromJson(e.getEventsJson(), new TypeReference<>() {}),
                e.getCompletedAt()
        );
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize history payload", ex);
        }
    }

    private <T> T fromJson(String json, TypeReference<T> ref) {
        try {
            return objectMapper.readValue(json, ref);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize history payload", ex);
        }
    }

    public record TeamMemberSummary(
            String speciesId,
            String name,
            int remainingHp,
            int maxHp,
            boolean fainted,
            String abilityId,
            String itemId,
            String nature
    ) {
    }

    public record BattleHistorySummaryDTO(
            String battleId,
            BattleMode mode,
            BattleFormat format,
            PlayerSide winnerSide,
            String reason,
            int turnsPlayed,
            List<TeamMemberSummary> p1Team,
            List<TeamMemberSummary> p2Team,
            Instant completedAt
    ) {
    }

    public record BattleHistoryDetailDTO(
            String battleId,
            BattleMode mode,
            BattleFormat format,
            PlayerSide winnerSide,
            String reason,
            int turnsPlayed,
            List<TeamMemberSummary> p1Team,
            List<TeamMemberSummary> p2Team,
            List<BattleEventDTO> events,
            Instant completedAt
    ) {
    }
}
