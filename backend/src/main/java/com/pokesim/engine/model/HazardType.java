package com.pokesim.engine.model;

public enum HazardType {
    STEALTH_ROCK("Stealth Rock"),
    SPIKES("Spikes"),
    TOXIC_SPIKES("Toxic Spikes"),
    STICKY_WEB("Sticky Web");

    private final String displayName;

    HazardType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
