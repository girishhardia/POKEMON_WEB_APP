package com.pokesim.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BattleHistoryRepository extends JpaRepository<BattleHistoryEntity, String> {
    List<BattleHistoryEntity> findTop50ByOrderByCompletedAtDesc();

    Optional<BattleHistoryEntity> findByBattleId(String battleId);
}
