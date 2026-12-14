package com.pokesim.engine.model;

public enum BattleFormat {
    SINGLES(1),
    DOUBLES(2);

    private final int activeSlots;

    BattleFormat(int activeSlots) {
        this.activeSlots = activeSlots;
    }

    public int activeSlots() {
        return activeSlots;
    }
}
