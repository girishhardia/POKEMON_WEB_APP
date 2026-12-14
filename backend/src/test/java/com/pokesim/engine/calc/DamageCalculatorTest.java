package com.pokesim.engine.calc;

import com.pokesim.engine.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;

class DamageCalculatorTest {

    private final DamageCalculator calculator = new DamageCalculator();

    private static PokemonInstance bulbasaur() {
        StatBlock stats = StatCalculator.calculateStats(new StatBlock(45, 49, 49, 65, 65, 45), 50);
        return new PokemonInstance("bulbasaur", "Bulbasaur", 50, List.of(PokemonType.GRASS, PokemonType.POISON), stats, List.of());
    }

    private static PokemonInstance charmander() {
        StatBlock stats = StatCalculator.calculateStats(new StatBlock(39, 52, 43, 60, 50, 65), 50);
        return new PokemonInstance("charmander", "Charmander", 50, List.of(PokemonType.FIRE), stats, List.of());
    }

    private static PokemonInstance squirtle() {
        StatBlock stats = StatCalculator.calculateStats(new StatBlock(44, 48, 65, 50, 64, 43), 50);
        return new PokemonInstance("squirtle", "Squirtle", 50, List.of(PokemonType.WATER), stats, List.of());
    }

    private static RandomGenerator fixedRng(int critRoll, int randomRollOffset) {
        return new RandomGenerator() {
            private int call = 0;

            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(int bound) {
                if (bound == 24) {
                    return critRoll;
                }
                if (bound == 16) {
                    return randomRollOffset;
                }
                return call++;
            }
        };
    }

    @Test
    void appliesStabAndSuperEffectiveMultiplierForEmberAgainstBulbasaur() {
        PokemonInstance charmander = charmander();
        PokemonInstance bulbasaur = bulbasaur();
        Move ember = new Move("ember", "Ember", PokemonType.FIRE, MoveCategory.SPECIAL, 40, 100, 25, 0, null, null, "");

        // Max random roll (offset 15 -> 1.00), no crit (critRoll 1)
        DamageCalculator.DamageResult result = calculator.calculate(charmander, bulbasaur, ember, fixedRng(1, 15));

        assertThat(result.critical()).isFalse();
        assertThat(result.effectiveness()).isEqualTo(2.0);
        // Official integer pipeline:
        // levelTerm = (2*50)/5 + 2 = 22
        // baseDamage = ((22 * 40 * 80) / 85) / 50 + 2 = (70400 / 85) / 50 + 2 = 828 / 50 + 2 = 16 + 2 = 18
        // roll 100/100 -> 18, STAB pokeRound(18*1.5) -> 27, 2x type -> 54
        assertThat(result.damage()).isEqualTo(54);
    }

    @Test
    void usesOfficialPokeRoundHalfDownTruncationAndHighCritStage() {
        PokemonInstance attacker = charmander();
        PokemonInstance target = squirtle();
        Move slash = new Move("slash", "Slash", PokemonType.NORMAL, MoveCategory.PHYSICAL, 70, 100, 20, 0,
                1, 1, 1, 0, 0, 0, 0, false, null, false, false, List.of(), null, "");

        // critStage=1 -> 1/8 chance (rng.nextInt(8) == 0 triggers crit!)
        RandomGenerator critStage1Rng = new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(int bound) {
                if (bound == 8) return 0; // high crit hit
                if (bound == 16) return 15; // 1.00 roll
                return 1;
            }
        };

        DamageCalculator.DamageResult result = calculator.calculate(attacker, target, slash, critStage1Rng);
        assertThat(result.critical()).isTrue();
        // pokeRound(5, 6144) -> 7 (rounds 7.5 down)
        assertThat(DamageCalculator.pokeRound(5, 6144)).isEqualTo(7);
        assertThat(DamageCalculator.pokeRound(5, 2048)).isEqualTo(2);
    }

    @Test
    void burnHalvesPhysicalDamageButNotSpecialDamage() {
        PokemonInstance attacker = charmander();
        attacker.setStatus(StatusCondition.BURN);
        PokemonInstance target = squirtle();

        Move scratch = new Move("scratch", "Scratch", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35, 0, null, null, "");
        Move ember = new Move("ember", "Ember", PokemonType.FIRE, MoveCategory.SPECIAL, 40, 100, 25, 0, null, null, "");

        DamageCalculator.DamageResult physBurn = calculator.calculate(attacker, target, scratch, fixedRng(1, 15));
        attacker.setStatus(StatusCondition.NONE);
        DamageCalculator.DamageResult physClean = calculator.calculate(attacker, target, scratch, fixedRng(1, 15));

        assertThat(physBurn.damage()).isLessThan(physClean.damage());
        assertThat(physBurn.damage()).isEqualTo((int) Math.floor(physClean.damage() * 0.5));

        attacker.setStatus(StatusCondition.BURN);
        DamageCalculator.DamageResult specBurn = calculator.calculate(attacker, target, ember, fixedRng(1, 15));
        attacker.setStatus(StatusCondition.NONE);
        DamageCalculator.DamageResult specClean = calculator.calculate(attacker, target, ember, fixedRng(1, 15));

        assertThat(specBurn.damage()).isEqualTo(specClean.damage());
    }

    @Test
    void criticalHitIgnoresNegativeOffensiveAndPositiveDefensiveStages() {
        PokemonInstance attacker = squirtle();
        attacker.getStages().applyDelta(StatType.SPA, -2);
        PokemonInstance target = bulbasaur();
        target.getStages().applyDelta(StatType.SPD, 2);

        Move waterGun = new Move("water-gun", "Water Gun", PokemonType.WATER, MoveCategory.SPECIAL, 40, 100, 25, 0, null, null, "");

        DamageCalculator.DamageResult nonCrit = calculator.calculate(attacker, target, waterGun, fixedRng(1, 15));
        DamageCalculator.DamageResult crit = calculator.calculate(attacker, target, waterGun, fixedRng(0, 15));

        assertThat(crit.critical()).isTrue();
        assertThat(crit.damage()).isGreaterThan(nonCrit.damage() * 3);
    }
}
