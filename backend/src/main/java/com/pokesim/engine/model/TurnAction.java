package com.pokesim.engine.model;

public sealed interface TurnAction permits TurnAction.UseMove, TurnAction.SwitchPokemon {

    int activeSlot();

    record UseMove(int activeSlot, int moveIndex, PlayerSide targetSide, int targetSlot) implements TurnAction {
        public UseMove(int moveIndex) {
            this(0, moveIndex, null, 0);
        }
    }

    record SwitchPokemon(int activeSlot, int teamIndex) implements TurnAction {
    }
}
