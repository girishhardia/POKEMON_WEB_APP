package com.pokesim.persistence;

import com.pokesim.api.dto.PokemonConfigDTO;
import com.pokesim.engine.model.BattleFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record SaveTeamRequest(
        @NotBlank(message = "name is required") String name,
        BattleFormat format,
        @NotEmpty(message = "slots is required") List<PokemonConfigDTO> slots
) {
}
