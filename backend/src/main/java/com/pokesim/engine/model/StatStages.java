package com.pokesim.engine.model;

import java.util.EnumMap;
import java.util.Map;

public class StatStages {
    public static final int MIN_STAGE = -6;
    public static final int MAX_STAGE = 6;

    private final EnumMap<StatType, Integer> stages = new EnumMap<>(StatType.class);

    public StatStages() {
        for (StatType stat : StatType.values()) {
            if (stat != StatType.HP) {
                stages.put(stat, 0);
            }
        }
    }

    public int get(StatType stat) {
        return stages.getOrDefault(stat, 0);
    }

    public int applyDelta(StatType stat, int delta) {
        if (stat == StatType.HP) {
            return 0;
        }
        int current = get(stat);
        int updated = Math.max(MIN_STAGE, Math.min(MAX_STAGE, current + delta));
        stages.put(stat, updated);
        return updated - current;
    }

    public Map<StatType, Integer> asMap() {
        return Map.copyOf(stages);
    }

    public void reset() {
        for (StatType stat : StatType.values()) {
            if (stat != StatType.HP) {
                stages.put(stat, 0);
            }
        }
    }
}
