package com.pokesim.engine.calc;

import com.pokesim.engine.model.Nature;
import com.pokesim.engine.model.StatBlock;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatCalculatorTest {

    @Test
    void calculatesLevel50BulbasaurStatsWithFlat31Ivs() {
        StatBlock base = new StatBlock(45, 49, 49, 65, 65, 45);
        StatBlock lv50 = StatCalculator.calculateStats(base, 50);

        // HP: floor((2*45 + 31)*50/100) + 50 + 10 = floor(60.5) + 60 = 120
        assertThat(lv50.hp()).isEqualTo(120);
        // Atk/Def/Spe (49): floor((2*49 + 31)*50/100) + 5 = floor(64.5) + 5 = 69
        assertThat(lv50.atk()).isEqualTo(69);
        assertThat(lv50.def()).isEqualTo(69);
        // SpA/SpD (65): floor((2*65 + 31)*50/100) + 5 = floor(80.5) + 5 = 85
        assertThat(lv50.spa()).isEqualTo(85);
        assertThat(lv50.spd()).isEqualTo(85);
        // Spe (45): floor((2*45 + 31)*50/100) + 5 = 60 + 5 = 65
        assertThat(lv50.spe()).isEqualTo(65);
    }

    @Test
    void calculatesLevel50StatsWithEvsIvsAndNature() {
        // Garchomp base: HP 108, Atk 130, Def 95, SpA 80, SpD 85, Spe 102
        StatBlock base = new StatBlock(108, 130, 95, 80, 85, 102);
        StatBlock ivs = new StatBlock(31, 31, 31, 31, 31, 31);
        StatBlock evs = new StatBlock(4, 252, 0, 0, 0, 252);

        StatBlock jolly = StatCalculator.calculateStats(base, 50, ivs, evs, Nature.JOLLY);
        // HP: ((216 + 31 + 1)*50)/100 + 60 = 124 + 60 = 184
        assertThat(jolly.hp()).isEqualTo(184);
        // Atk (252 EV -> 63): ((260 + 31 + 63)*50)/100 + 5 = 177 + 5 = 182 (neutral)
        assertThat(jolly.atk()).isEqualTo(182);
        // SpA (-10%): floor((80*2 + 31)*50/100 + 5) * 0.9 = floor((95 + 5)*0.9) = 90
        assertThat(jolly.spa()).isEqualTo(90);
        // Spe (+10%, 252 EV -> 63): floor((((204 + 31 + 63)*50)/100 + 5) * 1.1) = floor((149 + 5)*1.1) = 169
        assertThat(jolly.spe()).isEqualTo(169);
    }

    @Test
    void rejectsInvalidEvSpreadAboveCaps() {
        StatBlock base = new StatBlock(100, 100, 100, 100, 100, 100);
        StatBlock ivs = StatBlock.uniform(31);
        assertThatThrownBy(() -> StatCalculator.calculateStats(
                base, 50, ivs, new StatBlock(256, 0, 0, 0, 0, 0), Nature.HARDY
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> StatCalculator.calculateStats(
                base, 50, ivs, new StatBlock(252, 252, 12, 0, 0, 0), Nature.HARDY
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void calculatesStatStageMultipliersCorrectly() {
        assertThat(StatCalculator.stageMultiplier(0)).isEqualTo(1.0);
        assertThat(StatCalculator.stageMultiplier(1)).isEqualTo(1.5);
        assertThat(StatCalculator.stageMultiplier(2)).isEqualTo(2.0);
        assertThat(StatCalculator.stageMultiplier(-1)).isCloseTo(2.0 / 3.0, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(StatCalculator.stageMultiplier(-2)).isEqualTo(0.5);
    }

    @Test
    void calculatesAccuracyStageMultipliersCorrectly() {
        assertThat(StatCalculator.accuracyStageMultiplier(0)).isEqualTo(1.0);
        assertThat(StatCalculator.accuracyStageMultiplier(-1)).isEqualTo(0.75);
        assertThat(StatCalculator.accuracyStageMultiplier(1)).isCloseTo(4.0 / 3.0, org.assertj.core.data.Offset.offset(1e-9));
    }
}
