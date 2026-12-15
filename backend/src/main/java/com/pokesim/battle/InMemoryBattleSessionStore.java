package com.pokesim.battle;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
@ConditionalOnProperty(name = "app.session-store", havingValue = "memory", matchIfMissing = true)
public class InMemoryBattleSessionStore implements BattleSessionStore {
    private final ConcurrentHashMap<String, BattleSession> byId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> idByRoomCode = new ConcurrentHashMap<>();

    @Override
    public BattleSession save(BattleSession session) {
        byId.put(session.getBattleId(), session);
        if (session.getRoomCode() != null) {
            idByRoomCode.put(session.getRoomCode().toUpperCase(), session.getBattleId());
        }
        return session;
    }

    @Override
    public Optional<BattleSession> findById(String battleId) {
        if (battleId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byId.get(battleId));
    }

    @Override
    public Optional<BattleSession> findByRoomCode(String roomCode) {
        if (roomCode == null) {
            return Optional.empty();
        }
        String battleId = idByRoomCode.get(roomCode.trim().toUpperCase());
        return battleId == null ? Optional.empty() : findById(battleId);
    }
}
