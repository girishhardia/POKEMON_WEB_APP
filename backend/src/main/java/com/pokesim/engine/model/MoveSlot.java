package com.pokesim.engine.model;

public class MoveSlot {
    private final Move move;
    private int currentPp;

    public MoveSlot(Move move) {
        this.move = move;
        this.currentPp = move.maxPp();
    }

    public Move getMove() {
        return move;
    }

    public int getCurrentPp() {
        return currentPp;
    }

    public int getMaxPp() {
        return move.maxPp();
    }

    public boolean hasPp() {
        return currentPp > 0;
    }

    public void decrementPp() {
        if (currentPp > 0) {
            currentPp--;
        }
    }
}
