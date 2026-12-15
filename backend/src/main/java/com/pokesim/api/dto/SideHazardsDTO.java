package com.pokesim.api.dto;

import com.pokesim.engine.model.SideHazards;

public record SideHazardsDTO(
        boolean stealthRock,
        int spikesLayers,
        int toxicSpikesLayers,
        boolean stickyWeb
) {
    public static SideHazardsDTO from(SideHazards hazards) {
        if (hazards == null) {
            return new SideHazardsDTO(false, 0, 0, false);
        }
        return new SideHazardsDTO(
                hazards.hasStealthRock(),
                hazards.getSpikesLayers(),
                hazards.getToxicSpikesLayers(),
                hazards.hasStickyWeb()
        );
    }
}
