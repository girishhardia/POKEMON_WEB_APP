package com.pokesim.persistence;

import com.pokesim.api.dto.PokemonConfigDTO;
import com.pokesim.engine.model.BattleFormat;

import java.time.Instant;
import java.util.List;

public record TeamPresetDTO(
        String id,
        String name,
        BattleFormat format,
        List<PokemonConfigDTO> slots,
        Instant createdAt,
        Instant updatedAt
) {
}
