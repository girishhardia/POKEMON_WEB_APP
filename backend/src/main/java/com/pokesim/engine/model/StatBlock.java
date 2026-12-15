package com.pokesim.engine.model;

public record StatBlock(int hp, int atk, int def, int spa, int spd, int spe) {
    public static final StatBlock ZERO = new StatBlock(0, 0, 0, 0, 0, 0);

    public static StatBlock uniform(int value) {
        return new StatBlock(value, value, value, value, value, value);
    }

    public int total() {
        return hp + atk + def + spa + spd + spe;
    }

    public void validateIvs() {
        checkRange("HP IV", hp, 0, 31);
        checkRange("Attack IV", atk, 0, 31);
        checkRange("Defense IV", def, 0, 31);
        checkRange("Sp. Atk IV", spa, 0, 31);
        checkRange("Sp. Def IV", spd, 0, 31);
        checkRange("Speed IV", spe, 0, 31);
    }

    public void validateEvs() {
        checkRange("HP EV", hp, 0, 252);
        checkRange("Attack EV", atk, 0, 252);
        checkRange("Defense EV", def, 0, 252);
        checkRange("Sp. Atk EV", spa, 0, 252);
        checkRange("Sp. Def EV", spd, 0, 252);
        checkRange("Speed EV", spe, 0, 252);
        if (total() > 510) {
            throw new IllegalArgumentException("Total EVs cannot exceed 510 (got " + total() + ")");
        }
    }

    private static void checkRange(String label, int val, int min, int max) {
        if (val < min || val > max) {
            throw new IllegalArgumentException(label + " must be between " + min + " and " + max + " (got " + val + ")");
        }
    }
}
