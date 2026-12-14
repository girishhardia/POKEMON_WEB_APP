package com.pokesim.engine.calc;

import com.pokesim.engine.model.PokemonType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TypeChartTest {

    @Test
    void computesStarterTriangleEffectiveness() {
        assertThat(TypeChart.multiplier(PokemonType.FIRE, List.of(PokemonType.GRASS, PokemonType.POISON))).isEqualTo(2.0);
        assertThat(TypeChart.multiplier(PokemonType.WATER, List.of(PokemonType.FIRE))).isEqualTo(2.0);
        assertThat(TypeChart.multiplier(PokemonType.GRASS, List.of(PokemonType.WATER))).isEqualTo(2.0);
        assertThat(TypeChart.multiplier(PokemonType.WATER, List.of(PokemonType.GRASS, PokemonType.POISON))).isEqualTo(0.5);
    }

    @Test
    void computesDualTypeDoubleResistanceAndImmunities() {
        // Grass vs Grass/Poison = 0.5 * 0.5 = 0.25
        assertThat(TypeChart.multiplier(PokemonType.GRASS, List.of(PokemonType.GRASS, PokemonType.POISON))).isEqualTo(0.25);
        // Normal vs Ghost = 0.0
        assertThat(TypeChart.multiplier(PokemonType.NORMAL, List.of(PokemonType.GHOST))).isEqualTo(0.0);
    }
}
