package com.pokesim.engine.model;

import java.util.List;
import java.util.Set;

public record Move(
        String id,
        String name,
        PokemonType type,
        MoveCategory category,
        int power,
        Integer accuracy,
        int maxPp,
        int priority,
        int critStage,
        int minHits,
        int maxHits,
        int recoilPercent,
        int drainPercent,
        int flinchChance,
        int confusionChance,
        boolean requiresCharge,
        String semiInvulnerableState,
        boolean requiresRecharge,
        boolean crashOnMiss,
        boolean makesContact,
        Weather setsWeather,
        Terrain setsTerrain,
        HazardType setsHazard,
        boolean clearsHazards,
        int healPercent,
        boolean isProtect,
        MoveTargetScope targetScope,
        List<StatChangeEffect> statChanges,
        StatusEffect statusEffect,
        String description
) {
    private static final Set<String> ALL_OTHERS_IDS = Set.of("earthquake", "discharge", "lava-plume", "bulldoze");
    private static final Set<String> ALL_OPPONENTS_IDS = Set.of(
            "rock-slide", "blizzard", "razor-leaf", "acid", "swift",
            "dazzling-gleam", "disarming-voice", "growl", "tail-whip", "leer",
            "string-shot", "heat-wave", "muddy-water", "breaking-swipe"
    );

    public Move {
        statChanges = statChanges == null ? List.of() : List.copyOf(statChanges);
        minHits = Math.max(1, minHits);
        maxHits = Math.max(minHits, maxHits);
        if (targetScope == null) {
            targetScope = inferTargetScope(id, category, statChanges, setsWeather, setsTerrain, setsHazard);
        }
    }

    public Move(
            String id,
            String name,
            PokemonType type,
            MoveCategory category,
            int power,
            Integer accuracy,
            int maxPp,
            int priority,
            int critStage,
            int minHits,
            int maxHits,
            int recoilPercent,
            int drainPercent,
            int flinchChance,
            int confusionChance,
            boolean requiresCharge,
            String semiInvulnerableState,
            boolean requiresRecharge,
            boolean crashOnMiss,
            MoveTargetScope targetScope,
            List<StatChangeEffect> statChanges,
            StatusEffect statusEffect,
            String description
    ) {
        this(
                id, name, type, category, power, accuracy, maxPp, priority,
                critStage, minHits, maxHits, recoilPercent, drainPercent,
                flinchChance, confusionChance, requiresCharge, semiInvulnerableState,
                requiresRecharge, crashOnMiss,
                category == MoveCategory.PHYSICAL,
                null, null, null, false, 0, "protect".equals(id),
                targetScope, statChanges, statusEffect, description
        );
    }

    public Move(
            String id,
            String name,
            PokemonType type,
            MoveCategory category,
            int power,
            Integer accuracy,
            int maxPp,
            int priority,
            int critStage,
            int minHits,
            int maxHits,
            int recoilPercent,
            int drainPercent,
            int flinchChance,
            int confusionChance,
            boolean requiresCharge,
            String semiInvulnerableState,
            boolean requiresRecharge,
            boolean crashOnMiss,
            List<StatChangeEffect> statChanges,
            StatusEffect statusEffect,
            String description
    ) {
        this(
                id, name, type, category, power, accuracy, maxPp, priority,
                critStage, minHits, maxHits, recoilPercent, drainPercent,
                flinchChance, confusionChance, requiresCharge, semiInvulnerableState,
                requiresRecharge, crashOnMiss, null, statChanges, statusEffect, description
        );
    }

    public Move(
            String id,
            String name,
            PokemonType type,
            MoveCategory category,
            int power,
            Integer accuracy,
            int maxPp,
            int priority,
            StatChangeEffect statChange,
            StatusEffect statusEffect,
            String description
    ) {
        this(
                id, name, type, category, power, accuracy, maxPp, priority,
                0, 1, 1, 0, 0, 0, 0, false, null, false, false, null,
                statChange == null ? List.of() : List.of(statChange),
                statusEffect, description
        );
    }

    public boolean hasSecondaryEffect() {
        return flinchChance > 0
                || confusionChance > 0
                || statusEffect != null
                || (category != MoveCategory.STATUS && statChanges.stream().anyMatch(sc -> sc.target() == MoveTarget.OPPONENT));
    }

    public static MoveTargetScope inferTargetScope(
            String id,
            MoveCategory category,
            List<StatChangeEffect> statChanges,
            Weather setsWeather,
            Terrain setsTerrain,
            HazardType setsHazard
    ) {
        if (setsWeather != null || setsTerrain != null) {
            return MoveTargetScope.FIELD;
        }
        if (setsHazard != null) {
            return MoveTargetScope.OPPONENT_SIDE;
        }
        if (id != null && ALL_OTHERS_IDS.contains(id)) {
            return MoveTargetScope.ALL_OTHERS;
        }
        if (id != null && ALL_OPPONENTS_IDS.contains(id)) {
            return MoveTargetScope.ALL_OPPONENTS;
        }
        if (category == MoveCategory.STATUS
                && statChanges != null
                && !statChanges.isEmpty()
                && statChanges.stream().allMatch(sc -> sc.target() == MoveTarget.SELF)) {
            return MoveTargetScope.SELF;
        }
        return MoveTargetScope.SINGLE_OPPONENT;
    }
}
