package com.pokesim.api.dto;

import com.pokesim.engine.model.PlayerSide;

public record ActionInputDTO(
        String type,
        Integer activeSlot,
        Integer moveIndex,
        PlayerSide targetSide,
        Integer targetSlot,
        Integer teamIndex
) {
}
