package com.pokesim.api.dto;

import jakarta.validation.constraints.NotBlank;

public record ForfeitRequest(
        @NotBlank(message = "playerToken is required") String playerToken
) {
}
