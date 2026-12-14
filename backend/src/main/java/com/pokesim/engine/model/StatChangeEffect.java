package com.pokesim.engine.model;

public record StatChangeEffect(MoveTarget target, StatType stat, int stages, int chance) {
    public StatChangeEffect(MoveTarget target, StatType stat, int stages) {
        this(target, stat, stages, 100);
    }
}
