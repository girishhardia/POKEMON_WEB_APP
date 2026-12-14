package com.pokesim.ai;

import com.pokesim.engine.calc.StatCalculator;
import com.pokesim.engine.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AiMoveSelectorTest {

    private final AiMoveSelector selector = new AiMoveSelector();

    @Test
    void prefersSuperEffectiveAttackingMoveOverNeutralMove() {
        Move tackle = new Move("tackle", "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35, 0, null, null, "");
        Move vineWhip = new Move("vine-whip", "Vine Whip", PokemonType.GRASS, MoveCategory.PHYSICAL, 45, 100, 25, 0, null, null, "");
        Move growl = new Move("growl", "Growl", PokemonType.NORMAL, MoveCategory.STATUS, 0, 100, 40, 0,
                new StatChangeEffect(MoveTarget.OPPONENT, StatType.ATK, -1), null, "");

        PokemonInstance bulbasaur = new PokemonInstance(
                "bulbasaur", "Bulbasaur", 50,
                List.of(PokemonType.GRASS, PokemonType.POISON),
                StatCalculator.calculateStats(new StatBlock(45, 49, 49, 65, 65, 45), 50),
                List.of(new MoveSlot(tackle), new MoveSlot(vineWhip), new MoveSlot(growl))
        );
        PokemonInstance squirtle = new PokemonInstance(
                "squirtle", "Squirtle", 50,
                List.of(PokemonType.WATER),
                StatCalculator.calculateStats(new StatBlock(44, 48, 65, 50, 64, 43), 50),
                List.of(new MoveSlot(tackle))
        );

        TurnAction.UseMove chosen = selector.selectMove(bulbasaur, squirtle);
        assertThat(chosen.moveIndex()).isEqualTo(1); // Vine Whip
    }
}
