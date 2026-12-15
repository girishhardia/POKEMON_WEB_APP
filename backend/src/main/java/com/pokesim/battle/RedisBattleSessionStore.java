package com.pokesim.battle;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
@ConditionalOnProperty(name = "app.session-store", havingValue = "redis")
public class RedisBattleSessionStore implements BattleSessionStore {

    private static final Duration ROOM_TTL = Duration.ofHours(6);
    private final StringRedisTemplate redisTemplate;
    private final ConcurrentHashMap<String, BattleSession> localSessions = new ConcurrentHashMap<>();

    public RedisBattleSessionStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public BattleSession save(BattleSession session) {
        localSessions.put(session.getBattleId(), session);
        if (session.getRoomCode() != null) {
            redisTemplate.opsForValue().set(
                    "pokesim:room:" + session.getRoomCode().toUpperCase(),
                    session.getBattleId(),
                    ROOM_TTL
            );
        }
        return session;
    }

    @Override
    public Optional<BattleSession> findById(String battleId) {
        if (battleId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(localSessions.get(battleId));
    }

    @Override
    public Optional<BattleSession> findByRoomCode(String roomCode) {
        if (roomCode == null) {
            return Optional.empty();
        }
        String battleId = redisTemplate.opsForValue().get("pokesim:room:" + roomCode.trim().toUpperCase());
        return battleId == null ? Optional.empty() : findById(battleId);
    }
}
