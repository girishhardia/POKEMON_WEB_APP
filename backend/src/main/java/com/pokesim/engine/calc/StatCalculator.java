package com.pokesim.engine.calc;

import com.pokesim.engine.model.StatBlock;

public final class StatCalculator {
    public static final int DEFAULT_LEVEL = 50;
    public static final int DEFAULT_IV = 31;
    public static final int DEFAULT_EV = 0;

    private StatCalculator() {
    }

    public static int calculateHp(int baseHp, int level, int iv, int ev) {
        return ((2 * baseHp + iv + ev / 4) * level) / 100 + level + 10;
    }

    public static int calculateStat(int baseStat, int level, int iv, int ev) {
        return ((2 * baseStat + iv + ev / 4) * level) / 100 + 5;
    }

    public static StatBlock calculateStats(StatBlock baseStats, int level) {
        return new StatBlock(
                calculateHp(baseStats.hp(), level, DEFAULT_IV, DEFAULT_EV),
                calculateStat(baseStats.atk(), level, DEFAULT_IV, DEFAULT_EV),
                calculateStat(baseStats.def(), level, DEFAULT_IV, DEFAULT_EV),
                calculateStat(baseStats.spa(), level, DEFAULT_IV, DEFAULT_EV),
                calculateStat(baseStats.spd(), level, DEFAULT_IV, DEFAULT_EV),
                calculateStat(baseStats.spe(), level, DEFAULT_IV, DEFAULT_EV)
        );
    }

    public static double stageMultiplier(int stage) {
        if (stage >= 0) {
            return (2.0 + stage) / 2.0;
        }
        return 2.0 / (2.0 - stage);
    }

    public static double accuracyStageMultiplier(int stage) {
        if (stage >= 0) {
            return (3.0 + stage) / 3.0;
        }
        return 3.0 / (3.0 - stage);
    }
}
