package com.pokesim.engine.calc;

import com.pokesim.engine.model.Nature;
import com.pokesim.engine.model.StatBlock;
import com.pokesim.engine.model.StatType;

public final class StatCalculator {
    public static final int DEFAULT_LEVEL = 50;
    public static final int DEFAULT_IV = 31;
    public static final int DEFAULT_EV = 0;

    private StatCalculator() {
    }

    public static int calculateHp(int baseHp, int level, int iv, int ev) {
        if (baseHp == 1) {
            return 1; // Shedinja rule
        }
        return ((2 * baseHp + iv + ev / 4) * level) / 100 + level + 10;
    }

    public static int calculateStat(int baseStat, int level, int iv, int ev) {
        return ((2 * baseStat + iv + ev / 4) * level) / 100 + 5;
    }

    public static int calculateStat(int baseStat, int level, int iv, int ev, Nature nature, StatType statType) {
        int raw = calculateStat(baseStat, level, iv, ev);
        double mult = nature == null ? 1.0 : nature.multiplier(statType);
        return (int) Math.floor(raw * mult);
    }

    public static StatBlock calculateStats(StatBlock baseStats, int level) {
        return calculateStats(baseStats, level, StatBlock.uniform(DEFAULT_IV), StatBlock.ZERO, Nature.HARDY);
    }

    public static StatBlock calculateStats(
            StatBlock baseStats,
            int level,
            StatBlock ivs,
            StatBlock evs,
            Nature nature
    ) {
        StatBlock effectiveIvs = ivs == null ? StatBlock.uniform(DEFAULT_IV) : ivs;
        StatBlock effectiveEvs = evs == null ? StatBlock.ZERO : evs;
        effectiveIvs.validateIvs();
        effectiveEvs.validateEvs();
        Nature effectiveNature = nature == null ? Nature.HARDY : nature;
        return new StatBlock(
                calculateHp(baseStats.hp(), level, effectiveIvs.hp(), effectiveEvs.hp()),
                calculateStat(baseStats.atk(), level, effectiveIvs.atk(), effectiveEvs.atk(), effectiveNature, StatType.ATK),
                calculateStat(baseStats.def(), level, effectiveIvs.def(), effectiveEvs.def(), effectiveNature, StatType.DEF),
                calculateStat(baseStats.spa(), level, effectiveIvs.spa(), effectiveEvs.spa(), effectiveNature, StatType.SPA),
                calculateStat(baseStats.spd(), level, effectiveIvs.spd(), effectiveEvs.spd(), effectiveNature, StatType.SPD),
                calculateStat(baseStats.spe(), level, effectiveIvs.spe(), effectiveEvs.spe(), effectiveNature, StatType.SPE)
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
