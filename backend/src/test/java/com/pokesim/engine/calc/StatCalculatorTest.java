package com.pokesim.engine.calc;

import com.pokesim.engine.model.StatBlock;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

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
