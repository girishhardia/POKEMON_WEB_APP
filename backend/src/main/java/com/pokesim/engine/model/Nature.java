package com.pokesim.engine.model;

import java.util.Locale;

public enum Nature {
    HARDY("Hardy", null, null),
    LONELY("Lonely", StatType.ATK, StatType.DEF),
    BRAVE("Brave", StatType.ATK, StatType.SPE),
    ADAMANT("Adamant", StatType.ATK, StatType.SPA),
    NAUGHTY("Naughty", StatType.ATK, StatType.SPD),
    BOLD("Bold", StatType.DEF, StatType.ATK),
    DOCILE("Docile", null, null),
    RELAXED("Relaxed", StatType.DEF, StatType.SPE),
    IMPISH("Impish", StatType.DEF, StatType.SPA),
    LAX("Lax", StatType.DEF, StatType.SPD),
    TIMID("Timid", StatType.SPE, StatType.ATK),
    HASTY("Hasty", StatType.SPE, StatType.DEF),
    SERIOUS("Serious", null, null),
    JOLLY("Jolly", StatType.SPE, StatType.SPA),
    NAIVE("Naive", StatType.SPE, StatType.SPD),
    MODEST("Modest", StatType.SPA, StatType.ATK),
    MILD("Mild", StatType.SPA, StatType.DEF),
    QUIET("Quiet", StatType.SPA, StatType.SPE),
    BASHFUL("Bashful", null, null),
    RASH("Rash", StatType.SPA, StatType.SPD),
    CALM("Calm", StatType.SPD, StatType.ATK),
    GENTLE("Gentle", StatType.SPD, StatType.DEF),
    SASSY("Sassy", StatType.SPD, StatType.SPE),
    CAREFUL("Careful", StatType.SPD, StatType.SPA),
    QUIRKY("Quirky", null, null);

    private final String displayName;
    private final StatType boosted;
    private final StatType nerfed;

    Nature(String displayName, StatType boosted, StatType nerfed) {
        this.displayName = displayName;
        this.boosted = boosted;
        this.nerfed = nerfed;
    }

    public String getDisplayName() {
        return displayName;
    }

    public StatType getBoosted() {
        return boosted;
    }

    public StatType getNerfed() {
        return nerfed;
    }

    public double multiplier(StatType stat) {
        if (stat == null) {
            return 1.0;
        }
        if (stat == boosted) {
            return 1.1;
        }
        if (stat == nerfed) {
            return 0.9;
        }
        return 1.0;
    }

    public static Nature fromId(String id) {
        if (id == null || id.isBlank()) {
            return HARDY;
        }
        try {
            return Nature.valueOf(id.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return HARDY;
        }
    }
}
