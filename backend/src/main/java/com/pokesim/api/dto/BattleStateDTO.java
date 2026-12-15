package com.pokesim.api.dto;

import com.pokesim.battle.BattleMode;
import com.pokesim.engine.model.*;

import java.util.List;

public record BattleStateDTO(
        String battleId,
        String roomCode,
        BattleMode mode,
        BattleFormat format,
        BattleStatus status,
        int turnNumber,
        PlayerSide winner,
        boolean p1Ready,
        boolean p2Ready,
        boolean p1NeedsSwitch,
        boolean p2NeedsSwitch,
        Weather weather,
        int weatherTurns,
        Terrain terrain,
        int terrainTurns,
        SideHazardsDTO p1Hazards,
        SideHazardsDTO p2Hazards,
        List<Integer> p1ActiveIndices,
        List<Integer> p2ActiveIndices,
        List<PokemonStateDTO> p1Team,
        List<PokemonStateDTO> p2Team,
        PokemonStateDTO player1,
        PokemonStateDTO player2
) {
}
