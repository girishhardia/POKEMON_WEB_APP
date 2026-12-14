package com.pokesim.catalog;

import com.pokesim.engine.model.Move;

import java.util.List;
import java.util.Optional;

public interface MoveRepository {
    List<Move> findAllMoves();

    Optional<Move> findMoveById(String id);
}
