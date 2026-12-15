package com.pokesim.engine.calc;

import com.pokesim.engine.model.*;

import java.util.random.RandomGenerator;

public class DamageCalculator {

    public record DamageResult(int damage, double effectiveness, boolean critical) {
    }

    public static int pokeRound(int base, int modifier4096) {
        return (base * modifier4096 + 2047) / 4096;
    }

    public DamageResult calculate(
            PokemonInstance attacker,
            PokemonInstance defender,
            Move move,
            RandomGenerator rng
    ) {
        return calculate(attacker, defender, move, move.power(), true, false, Weather.NONE, Terrain.NONE, rng);
    }

    public DamageResult calculate(
            PokemonInstance attacker,
            PokemonInstance defender,
            Move move,
            int effectivePower,
            boolean allowStabAndEffectiveness,
            boolean spreadTarget,
            RandomGenerator rng
    ) {
        return calculate(attacker, defender, move, effectivePower, allowStabAndEffectiveness, spreadTarget, Weather.NONE, Terrain.NONE, rng);
    }

    public DamageResult calculate(
            PokemonInstance attacker,
            PokemonInstance defender,
            Move move,
            int effectivePower,
            boolean allowStabAndEffectiveness,
            boolean spreadTarget,
            Weather weather,
            Terrain terrain,
            RandomGenerator rng
    ) {
        if (move.category() == MoveCategory.STATUS || effectivePower <= 0) {
            return new DamageResult(0, 1.0, false);
        }

        double effectiveness = allowStabAndEffectiveness
                ? TypeChart.multiplier(move.type(), defender.getTypes())
                : 1.0;

        if (effectiveness == 0.0) {
            return new DamageResult(0, 0.0, false);
        }

        boolean ignoreDefenderAbility = attacker.hasAbility("mold-breaker");
        boolean critical = rollCritical(move.critStage(), rng);

        // Effective Base Power modifiers
        int modPower = effectivePower;
        if (attacker.hasAbility("technician") && modPower <= 60) {
            modPower = pokeRound(modPower, 6144);
        }
        if (attacker.hasAbility("sheer-force") && move.hasSecondaryEffect()) {
            modPower = pokeRound(modPower, 5325);
        }
        if (isPinchAbilityActive(attacker, move.type())) {
            modPower = pokeRound(modPower, 6144);
        }
        if (attacker.isFlashFireBoosted() && move.type() == PokemonType.FIRE) {
            modPower = pokeRound(modPower, 6144);
        }
        if ("solar-beam".equals(move.id()) && weather != null && weather != Weather.NONE && weather != Weather.SUN) {
            modPower = pokeRound(modPower, 2048);
        }
        if (terrain != null && terrain != Terrain.NONE && attacker.isGrounded(false)) {
            if ((terrain == Terrain.ELECTRIC && move.type() == PokemonType.ELECTRIC)
                    || (terrain == Terrain.GRASSY && move.type() == PokemonType.GRASS)
                    || (terrain == Terrain.PSYCHIC && move.type() == PokemonType.PSYCHIC)) {
                modPower = pokeRound(modPower, 5325);
            }
        }
        if (terrain == Terrain.GRASSY && ("earthquake".equals(move.id()) || "bulldoze".equals(move.id()))
                && defender.isGrounded(ignoreDefenderAbility)) {
            modPower = pokeRound(modPower, 2048);
        }
        if (terrain == Terrain.MISTY && move.type() == PokemonType.DRAGON
                && defender.isGrounded(ignoreDefenderAbility)) {
            modPower = pokeRound(modPower, 2048);
        }

        boolean physical = move.category() == MoveCategory.PHYSICAL;
        int rawAtk = physical ? attacker.getStats().atk() : attacker.getStats().spa();
        int rawDef = physical ? defender.getStats().def() : defender.getStats().spd();

        int rawAtkStage = attacker.getStages().get(physical ? StatType.ATK : StatType.SPA);
        int rawDefStage = defender.getStages().get(physical ? StatType.DEF : StatType.SPD);
        if (!ignoreDefenderAbility && defender.hasAbility("unaware")) {
            rawAtkStage = 0;
        }
        if (attacker.hasAbility("unaware")) {
            rawDefStage = 0;
        }

        int atkStage = critical ? Math.max(0, rawAtkStage) : rawAtkStage;
        int defStage = critical ? Math.min(0, rawDefStage) : rawDefStage;

        int effectiveAtk = Math.max(1, (int) Math.floor(rawAtk * StatCalculator.stageMultiplier(atkStage)));
        int effectiveDef = Math.max(1, (int) Math.floor(rawDef * StatCalculator.stageMultiplier(defStage)));

        if (physical) {
            if (attacker.hasAbility("huge-power")) {
                effectiveAtk *= 2;
            }
            if (attacker.hasAbility("guts") && attacker.getStatus() != StatusCondition.NONE) {
                effectiveAtk = pokeRound(effectiveAtk, 6144);
            }
            if (attacker.hasActiveItem("choice-band")) {
                effectiveAtk = pokeRound(effectiveAtk, 6144);
            }
        } else {
            if (attacker.hasActiveItem("choice-specs")) {
                effectiveAtk = pokeRound(effectiveAtk, 6144);
            }
        }

        if (physical) {
            if (weather == Weather.SNOW && defender.hasType(PokemonType.ICE)) {
                effectiveDef = pokeRound(effectiveDef, 6144);
            }
        } else {
            if (weather == Weather.SANDSTORM && defender.hasType(PokemonType.ROCK)) {
                effectiveDef = pokeRound(effectiveDef, 6144);
            }
            if (defender.hasActiveItem("assault-vest")) {
                effectiveDef = pokeRound(effectiveDef, 6144);
            }
        }
        if (defender.hasActiveItem("eviolite") && defender.isHasEvolution()) {
            effectiveDef = pokeRound(effectiveDef, 6144);
        }

        int levelTerm = (2 * attacker.getLevel()) / 5 + 2;
        int damage = ((levelTerm * Math.max(1, modPower) * effectiveAtk) / Math.max(1, effectiveDef)) / 50 + 2;

        if (spreadTarget) {
            damage = pokeRound(damage, 3072);
        }

        if (weather == Weather.SUN) {
            if (move.type() == PokemonType.FIRE) {
                damage = pokeRound(damage, 6144);
            } else if (move.type() == PokemonType.WATER) {
                damage = pokeRound(damage, 2048);
            }
        } else if (weather == Weather.RAIN) {
            if (move.type() == PokemonType.WATER) {
                damage = pokeRound(damage, 6144);
            } else if (move.type() == PokemonType.FIRE) {
                damage = pokeRound(damage, 2048);
            }
        }

        if (critical) {
            damage = pokeRound(damage, 6144);
        }

        int roll = 85 + rng.nextInt(16);
        damage = (damage * roll) / 100;

        if (allowStabAndEffectiveness && attacker.hasType(move.type())) {
            int stabMod = attacker.hasAbility("adaptability") ? 8192 : 6144;
            damage = pokeRound(damage, stabMod);
        }

        if (effectiveness > 1.0) {
            damage *= (int) Math.round(effectiveness);
        } else if (effectiveness < 1.0) {
            int divisor = (int) Math.round(1.0 / effectiveness);
            damage /= divisor;
        }

        if (attacker.getStatus() == StatusCondition.BURN && physical && !attacker.hasAbility("guts")) {
            damage = pokeRound(damage, 2048);
        }

        if (attacker.hasActiveItem("life-orb")) {
            damage = pokeRound(damage, 5325);
        }
        if (attacker.hasActiveItem("expert-belt") && effectiveness > 1.0) {
            damage = pokeRound(damage, 4915);
        }
        if (!ignoreDefenderAbility && defender.hasAbility("multiscale") && defender.getCurrentHp() == defender.getMaxHp()) {
            damage = pokeRound(damage, 2048);
        }

        return new DamageResult(Math.max(1, damage), effectiveness, critical);
    }

    private static boolean isPinchAbilityActive(PokemonInstance attacker, PokemonType moveType) {
        if (attacker.getCurrentHp() > attacker.getMaxHp() / 3) {
            return false;
        }
        return (attacker.hasAbility("overgrow") && moveType == PokemonType.GRASS)
                || (attacker.hasAbility("blaze") && moveType == PokemonType.FIRE)
                || (attacker.hasAbility("torrent") && moveType == PokemonType.WATER);
    }

    public int calculateConfusionSelfDamage(PokemonInstance pokemon, RandomGenerator rng) {
        int atkStage = pokemon.getStages().get(StatType.ATK);
        int defStage = pokemon.getStages().get(StatType.DEF);
        int effectiveAtk = Math.max(1, (int) Math.floor(pokemon.getStats().atk() * StatCalculator.stageMultiplier(atkStage)));
        int effectiveDef = Math.max(1, (int) Math.floor(pokemon.getStats().def() * StatCalculator.stageMultiplier(defStage)));

        int levelTerm = (2 * pokemon.getLevel()) / 5 + 2;
        int damage = ((levelTerm * 40 * effectiveAtk) / effectiveDef) / 50 + 2;
        int roll = 85 + rng.nextInt(16);
        damage = (damage * roll) / 100;

        if (pokemon.getStatus() == StatusCondition.BURN) {
            damage = pokeRound(damage, 2048);
        }
        return Math.max(1, damage);
    }

    private boolean rollCritical(int critStage, RandomGenerator rng) {
        if (critStage >= 3) {
            return true;
        }
        int bound = switch (critStage) {
            case 2 -> 2;
            case 1 -> 8;
            default -> 24;
        };
        return rng.nextInt(bound) == 0;
    }
}
