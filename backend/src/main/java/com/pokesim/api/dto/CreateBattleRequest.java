package com.pokesim.api.dto;

import com.pokesim.battle.BattleMode;
import com.pokesim.engine.model.BattleFormat;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateBattleRequest(
        @NotNull(message = "mode is required") BattleMode mode,
        BattleFormat format,
        String starterId,
        List<String> teamIds,
        List<PokemonConfigDTO> teamConfigs,
        String opponentStarterId,
        List<String> opponentTeamIds,
        List<PokemonConfigDTO> opponentTeamConfigs
) {
}
