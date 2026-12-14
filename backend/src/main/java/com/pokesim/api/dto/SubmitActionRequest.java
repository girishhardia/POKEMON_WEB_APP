package com.pokesim.api.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record SubmitActionRequest(
        @NotBlank(message = "playerToken is required") String playerToken,
        Integer moveIndex,
        List<ActionInputDTO> actions,
        List<ForcedSwitchInputDTO> forcedSwitches
) {
}
