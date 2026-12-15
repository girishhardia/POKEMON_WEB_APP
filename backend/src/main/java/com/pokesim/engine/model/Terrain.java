package com.pokesim.engine.model;

public enum Terrain {
    NONE("None"),
    ELECTRIC("Electric Terrain"),
    GRASSY("Grassy Terrain"),
    PSYCHIC("Psychic Terrain"),
    MISTY("Misty Terrain");

    private final String displayName;

    Terrain(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
