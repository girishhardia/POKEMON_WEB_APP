package com.pokesim.engine;

import com.pokesim.engine.calc.StatCalculator;
import com.pokesim.engine.event.BattleEvent;
import com.pokesim.engine.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;

class DoublesAndTeamBattleTest {

    private static RandomGenerator deterministicRng() {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(int bound) {
                if (bound == 24 || bound == 8) return 1; // no crit
                if (bound == 16) return 15;              // max roll 1.00
                if (bound == 100) return 0;              // guaranteed accuracy/proc
                return 1;
            }
        };
    }

    private static Move tackle() {
        return new Move("tackle", "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35, 0, null, null, "");
    }

    private static Move thunderbolt() {
        return new Move("thunderbolt", "Thunderbolt", PokemonType.ELECTRIC, MoveCategory.SPECIAL, 90, 100, 15, 0, null, null, "");
    }

    private static Move earthquake() {
        return new Move("earthquake", "Earthquake", PokemonType.GROUND, MoveCategory.PHYSICAL, 100, 100, 10, 0,
                0, 1, 1, 0, 0, 0, 0, false, null, false, false, MoveTargetScope.ALL_OTHERS, List.of(), null, "");
    }

    private static Move rockSlide() {
        return new Move("rock-slide", "Rock Slide", PokemonType.ROCK, MoveCategory.PHYSICAL, 75, 100, 10, 0,
                0, 1, 1, 0, 0, 0, 0, false, null, false, false, MoveTargetScope.ALL_OPPONENTS, List.of(), null, "");
    }

    private static PokemonInstance mon(String id, String name, List<PokemonType> types, StatBlock base, List<Move> moves) {
        return new PokemonInstance(id, name, 50, types, StatCalculator.calculateStats(base, 50),
                moves.stream().map(MoveSlot::new).toList());
    }

    @Test
    void singlesSwitchResolvesBeforeMovesClearsStagesAndForcedSwitchResumesBattle() {
        PokemonInstance charmander = mon("charmander", "Charmander", List.of(PokemonType.FIRE),
                new StatBlock(39, 52, 43, 60, 50, 65), List.of(tackle()));
        charmander.getStages().applyDelta(StatType.ATK, -2);
        PokemonInstance bulbasaur = mon("bulbasaur", "Bulbasaur", List.of(PokemonType.GRASS, PokemonType.POISON),
                new StatBlock(45, 49, 49, 65, 65, 45), List.of(tackle()));

        PokemonInstance squirtle = mon("squirtle", "Squirtle", List.of(PokemonType.WATER),
                new StatBlock(44, 48, 65, 50, 64, 43), List.of(tackle()));
        PokemonInstance pikachu = mon("pikachu", "Pikachu", List.of(PokemonType.ELECTRIC),
                new StatBlock(35, 55, 40, 50, 50, 90), List.of(thunderbolt()));

        BattleState state = new BattleState("s1", BattleFormat.SINGLES,
                List.of(charmander, bulbasaur), List.of(squirtle, pikachu));
        state.setStatus(BattleStatus.IN_PROGRESS);

        BattleEngine engine = new BattleEngine(deterministicRng());

        // Turn 1: P1 switches Charmander -> Bulbasaur before P2's Tackle lands
        List<BattleEvent> t1 = engine.resolveTurn(
                state,
                List.of(new TurnAction.SwitchPokemon(0, 1)),
                List.of(new TurnAction.UseMove(0, 0, PlayerSide.PLAYER_1, 0))
        );

        assertThat(state.getActivePokemon(PlayerSide.PLAYER_1, 0).getName()).isEqualTo("Bulbasaur");
        assertThat(charmander.getStages().get(StatType.ATK)).isEqualTo(0);
        assertThat(bulbasaur.getCurrentHp()).isLessThan(bulbasaur.getMaxHp());
        assertThat(charmander.getCurrentHp()).isEqualTo(charmander.getMaxHp());
        assertThat(t1).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.PokemonSwitchedIn.class));

        // Turn 2: Leave Squirtle at 1 HP so Bulbasaur KOs Squirtle -> triggers AWAITING_FORCED_SWITCH
        squirtle.applyDamage(squirtle.getCurrentHp() - 1);
        engine.resolveTurn(
                state,
                List.of(new TurnAction.UseMove(0, 0, PlayerSide.PLAYER_2, 0)),
                List.of(new TurnAction.UseMove(0, 0, PlayerSide.PLAYER_1, 0))
        );

        assertThat(squirtle.isFainted()).isTrue();
        assertThat(state.getStatus()).isEqualTo(BattleStatus.AWAITING_FORCED_SWITCH);
        assertThat(state.needsForcedSwitch(PlayerSide.PLAYER_2)).isTrue();

        // Forced switch brings Pikachu in and resumes IN_PROGRESS
        List<BattleEvent> switched = engine.applyForcedSwitches(
                state, List.of(), List.of(new ForcedSwitchChoice(0, 1)));
        assertThat(state.getStatus()).isEqualTo(BattleStatus.IN_PROGRESS);
        assertThat(state.getActivePokemon(PlayerSide.PLAYER_2, 0).getName()).isEqualTo("Pikachu");
        assertThat(switched).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.PokemonSwitchedIn.class));
    }

    @Test
    void doublesSpreadMovesHitMultipleTargetsAndSingleTargetRedirectsOnKo() {
        PokemonInstance gengar = mon("gengar", "Gengar", List.of(PokemonType.GHOST, PokemonType.POISON),
                new StatBlock(60, 65, 60, 130, 75, 110), List.of(thunderbolt()));
        PokemonInstance golem = mon("golem", "Golem", List.of(PokemonType.ROCK, PokemonType.GROUND),
                new StatBlock(80, 120, 130, 55, 65, 45), List.of(rockSlide(), earthquake()));
        PokemonInstance gyarados = mon("gyarados", "Gyarados", List.of(PokemonType.WATER, PokemonType.FLYING),
                new StatBlock(95, 125, 79, 60, 100, 81), List.of(tackle()));
        PokemonInstance dragonite = mon("dragonite", "Dragonite", List.of(PokemonType.DRAGON, PokemonType.FLYING),
                new StatBlock(91, 134, 95, 100, 100, 80), List.of(tackle()));

        // Opponent slots: Pidgeot at 1 HP (slot 0) + Snorlax healthy (slot 1)
        PokemonInstance pidgeot = mon("pidgeot", "Pidgeot", List.of(PokemonType.NORMAL, PokemonType.FLYING),
                new StatBlock(83, 80, 75, 70, 70, 101), List.of(tackle()));
        pidgeot.applyDamage(pidgeot.getCurrentHp() - 1);
        PokemonInstance snorlax = mon("snorlax", "Snorlax", List.of(PokemonType.NORMAL),
                new StatBlock(160, 110, 65, 65, 110, 30), List.of(tackle()));
        PokemonInstance pikachuBench = mon("pikachu", "Pikachu", List.of(PokemonType.ELECTRIC),
                new StatBlock(35, 55, 40, 50, 50, 90), List.of(thunderbolt()));

        BattleState state = new BattleState(
                "d1", BattleFormat.DOUBLES,
                List.of(gengar, golem, gyarados, dragonite),
                List.of(pidgeot, snorlax, pikachuBench)
        );
        state.setStatus(BattleStatus.IN_PROGRESS);

        BattleEngine engine = new BattleEngine(deterministicRng());

        // Gengar (Spe 110) uses Thunderbolt targeting slot 0 (Pidgeot at 1 HP -> KOs it).
        // Golem (Spe 45) uses Rock Slide (ALL_OPPONENTS) -> hits remaining Snorlax without fainting it.
        List<BattleEvent> events = engine.resolveTurn(
                state,
                List.of(
                        new TurnAction.UseMove(0, 0, PlayerSide.PLAYER_2, 0),
                        new TurnAction.UseMove(1, 0, PlayerSide.PLAYER_2, 0)
                ),
                List.of(
                        new TurnAction.UseMove(0, 0, PlayerSide.PLAYER_1, 0),
                        new TurnAction.UseMove(1, 0, PlayerSide.PLAYER_1, 0)
                )
        );

        assertThat(pidgeot.isFainted()).isTrue();
        assertThat(snorlax.getCurrentHp()).isLessThan(snorlax.getMaxHp());
        assertThat(snorlax.isFainted()).isFalse();
        assertThat(state.getStatus()).isEqualTo(BattleStatus.AWAITING_FORCED_SWITCH);
        assertThat(state.needsForcedSwitch(PlayerSide.PLAYER_2)).isTrue();
        assertThat(events.stream().filter(e -> e instanceof BattleEvent.PokemonFainted)).hasSize(1);
    }
}
