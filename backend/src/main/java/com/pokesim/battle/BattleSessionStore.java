package com.pokesim.battle;

import java.util.Optional;

public interface BattleSessionStore {
    BattleSession save(BattleSession session);

    Optional<BattleSession> findById(String battleId);

    Optional<BattleSession> findByRoomCode(String roomCode);
}
