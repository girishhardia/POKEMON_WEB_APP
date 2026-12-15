package com.pokesim.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SavedTeamRepository extends JpaRepository<SavedTeamEntity, String> {
    List<SavedTeamEntity> findAllByOrderByUpdatedAtDesc();
}
