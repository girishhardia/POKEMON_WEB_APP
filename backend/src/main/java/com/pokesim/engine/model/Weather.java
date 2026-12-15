package com.pokesim.engine.model;

public enum Weather {
    NONE("Clear"),
    SUN("Harsh Sunlight"),
    RAIN("Rain"),
    SANDSTORM("Sandstorm"),
    SNOW("Snow");

    private final String displayName;

    Weather(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
