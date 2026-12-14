package com.pokesim.engine.model;

public enum PlayerSide {
    PLAYER_1,
    PLAYER_2;

    public PlayerSide opposite() {
        return this == PLAYER_1 ? PLAYER_2 : PLAYER_1;
    }
}
