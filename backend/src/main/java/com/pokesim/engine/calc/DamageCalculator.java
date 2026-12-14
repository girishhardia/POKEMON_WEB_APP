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
        return calculate(attacker, defender, move, move.power(), true, false, rng);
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
        if (move.category() == MoveCategory.STATUS || effectivePower <= 0) {
            return new DamageResult(0, 1.0, false);
        }

        double effectiveness = allowStabAndEffectiveness
                ? TypeChart.multiplier(move.type(), defender.getTypes())
                : 1.0;

        if (effectiveness == 0.0) {
            return new DamageResult(0, 0.0, false);
        }

        boolean critical = rollCritical(move.critStage(), rng);

        boolean physical = move.category() == MoveCategory.PHYSICAL;
        int rawAtk = physical ? attacker.getStats().atk() : attacker.getStats().spa();
        int rawDef = physical ? defender.getStats().def() : defender.getStats().spd();

        int rawAtkStage = attacker.getStages().get(physical ? StatType.ATK : StatType.SPA);
        int rawDefStage = defender.getStages().get(physical ? StatType.DEF : StatType.SPD);

        int atkStage = critical ? Math.max(0, rawAtkStage) : rawAtkStage;
        int defStage = critical ? Math.min(0, rawDefStage) : rawDefStage;

        int effectiveAtk = Math.max(1, (int) Math.floor(rawAtk * StatCalculator.stageMultiplier(atkStage)));
        int effectiveDef = Math.max(1, (int) Math.floor(rawDef * StatCalculator.stageMultiplier(defStage)));

        int levelTerm = (2 * attacker.getLevel()) / 5 + 2;
        int damage = ((levelTerm * effectivePower * effectiveAtk) / effectiveDef) / 50 + 2;

        if (spreadTarget) {
            damage = pokeRound(damage, 3072); // 0.75x Doubles spread modifier
        }

        if (critical) {
            damage = pokeRound(damage, 6144);
        }

        int roll = 85 + rng.nextInt(16);
        damage = (damage * roll) / 100;

        if (allowStabAndEffectiveness && attacker.hasType(move.type())) {
            damage = pokeRound(damage, 6144);
        }

        if (effectiveness > 1.0) {
            damage *= (int) Math.round(effectiveness);
        } else if (effectiveness < 1.0) {
            int divisor = (int) Math.round(1.0 / effectiveness);
            damage /= divisor;
        }

        if (attacker.getStatus() == StatusCondition.BURN && physical) {
            damage = pokeRound(damage, 2048);
        }

        return new DamageResult(Math.max(1, damage), effectiveness, critical);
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
