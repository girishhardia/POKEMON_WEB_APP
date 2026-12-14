package com.pokesim.engine;

import com.pokesim.engine.calc.StatCalculator;
import com.pokesim.engine.event.BattleEvent;
import com.pokesim.engine.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BattleEngineTest {

    private static Move tackle() {
        return new Move("tackle", "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35, 0, null, null, "");
    }

    private static Move ember() {
        return new Move("ember", "Ember", PokemonType.FIRE, MoveCategory.SPECIAL, 40, 100, 25, 0, null,
                new StatusEffect(StatusCondition.BURN, 10), "");
    }

    private static Move poisonPowder() {
        return new Move("poison-powder", "Poison Powder", PokemonType.POISON, MoveCategory.STATUS, 0, 75, 35, 0, null,
                new StatusEffect(StatusCondition.POISON, 100), "");
    }

    private static Move growl() {
        return new Move("growl", "Growl", PokemonType.NORMAL, MoveCategory.STATUS, 0, 100, 40, 0,
                new StatChangeEffect(MoveTarget.OPPONENT, StatType.ATK, -1), null, "");
    }

    private static PokemonInstance createStarter(String id, String name, List<PokemonType> types, StatBlock baseStats, List<Move> moves) {
        StatBlock lv50 = StatCalculator.calculateStats(baseStats, 50);
        List<MoveSlot> slots = moves.stream().map(MoveSlot::new).toList();
        return new PokemonInstance(id, name, 50, types, lv50, slots);
    }

    private static RandomGenerator deterministicRng() {
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(int bound) {
                if (bound == 24) return 1;      // never crit
                if (bound == 16) return 15;     // max roll (1.0)
                if (bound == 100) return 0;     // 0 + 1 = 1 <= accuracy / chance
                return 0;
            }
        };
    }

    @Test
    void fasterPokemonActsFirstAndFaintedTargetDoesNotMove() {
        PokemonInstance charmander = createStarter("charmander", "Charmander", List.of(PokemonType.FIRE),
                new StatBlock(39, 52, 43, 60, 50, 65), List.of(ember()));
        PokemonInstance bulbasaur = createStarter("bulbasaur", "Bulbasaur", List.of(PokemonType.GRASS, PokemonType.POISON),
                new StatBlock(45, 49, 49, 65, 65, 45), List.of(tackle()));
        bulbasaur.applyDamage(bulbasaur.getMaxHp() - 10); // 10 HP left

        BattleState state = new BattleState("b1", bulbasaur, charmander);
        state.setStatus(BattleStatus.IN_PROGRESS);

        BattleEngine engine = new BattleEngine(deterministicRng());
        List<BattleEvent> events = engine.resolveTurn(state, new TurnAction.UseMove(0), new TurnAction.UseMove(0));

        assertThat(state.getStatus()).isEqualTo(BattleStatus.FINISHED);
        assertThat(state.getWinner()).isEqualTo(PlayerSide.PLAYER_2);
        assertThat(events).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.PokemonFainted.class));
        assertThat(events).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.BattleEnded.class));
        // Bulbasaur (PLAYER_1) fainted before moving, so only Charmander used a move
        assertThat(events.stream().filter(e -> e instanceof BattleEvent.MoveUsed).count()).isEqualTo(1);
    }

    @Test
    void poisonAppliesAndDealsEndOfTurnDamageWhilePoisonTypesAreImmune() {
        PokemonInstance bulbasaur = createStarter("bulbasaur", "Bulbasaur", List.of(PokemonType.GRASS, PokemonType.POISON),
                new StatBlock(45, 49, 49, 65, 65, 45), List.of(poisonPowder()));
        PokemonInstance squirtle = createStarter("squirtle", "Squirtle", List.of(PokemonType.WATER),
                new StatBlock(44, 48, 65, 50, 64, 43), List.of(poisonPowder()));

        BattleState state = new BattleState("b2", bulbasaur, squirtle);
        state.setStatus(BattleStatus.IN_PROGRESS);

        BattleEngine engine = new BattleEngine(deterministicRng());
        List<BattleEvent> events = engine.resolveTurn(state, new TurnAction.UseMove(0), new TurnAction.UseMove(0));

        assertThat(squirtle.getStatus()).isEqualTo(StatusCondition.POISON);
        assertThat(bulbasaur.getStatus()).isEqualTo(StatusCondition.NONE);
        // Squirtle maxHp = 119 -> poison tick = floor(119 / 8) = 14
        assertThat(squirtle.getCurrentHp()).isEqualTo(squirtle.getMaxHp() - (squirtle.getMaxHp() / 8));
        assertThat(events).anySatisfy(e -> {
            assertThat(e).isInstanceOf(BattleEvent.StatusDamage.class);
            BattleEvent.StatusDamage sd = (BattleEvent.StatusDamage) e;
            assertThat(sd.targetSide()).isEqualTo(PlayerSide.PLAYER_2);
        });
    }

    @Test
    void rejectsOutOfRangeMoveOrFinishedBattle() {
        PokemonInstance p1 = createStarter("bulbasaur", "Bulbasaur", List.of(PokemonType.GRASS, PokemonType.POISON),
                new StatBlock(45, 49, 49, 65, 65, 45), List.of(growl()));
        PokemonInstance p2 = createStarter("squirtle", "Squirtle", List.of(PokemonType.WATER),
                new StatBlock(44, 48, 65, 50, 64, 43), List.of(tackle()));

        BattleState state = new BattleState("b3", p1, p2);
        BattleEngine engine = new BattleEngine(deterministicRng());

        // Not IN_PROGRESS yet
        assertThatThrownBy(() -> engine.resolveTurn(state, new TurnAction.UseMove(0), new TurnAction.UseMove(0)))
                .isInstanceOf(IllegalStateException.class);

        state.setStatus(BattleStatus.IN_PROGRESS);
        assertThatThrownBy(() -> engine.resolveTurn(state, new TurnAction.UseMove(3), new TurnAction.UseMove(0)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void paralysisHalvesSpeedAndCanPreventAction() {
        PokemonInstance fastP1 = createStarter("pikachu", "Pikachu", List.of(PokemonType.ELECTRIC),
                new StatBlock(35, 55, 40, 50, 50, 90), List.of(tackle()));
        PokemonInstance slowP2 = createStarter("squirtle", "Squirtle", List.of(PokemonType.WATER),
                new StatBlock(44, 48, 65, 50, 64, 50), List.of(tackle()));
        fastP1.setStatus(StatusCondition.PARALYSIS); // Spe ~110 * 0.5 = 55 < Squirtle Spe 70

        BattleState state = new BattleState("b4", fastP1, slowP2);
        state.setStatus(BattleStatus.IN_PROGRESS);

        RandomGenerator paraRng = new RandomGenerator() {
            @Override
            public long nextLong() {
                return 0;
            }

            @Override
            public int nextInt(int bound) {
                if (bound == 4) return 0;   // 25% full paralysis triggered
                if (bound == 24) return 1;
                if (bound == 16) return 15;
                if (bound == 100) return 0;
                return 0;
            }
        };

        BattleEngine engine = new BattleEngine(paraRng);
        List<BattleEvent> events = engine.resolveTurn(state, new TurnAction.UseMove(0), new TurnAction.UseMove(0));

        // Squirtle acts first because Pikachu is paralyzed; Pikachu is fully paralyzed and prevented from moving
        List<BattleEvent.MoveUsed> used = events.stream()
                .filter(e -> e instanceof BattleEvent.MoveUsed)
                .map(e -> (BattleEvent.MoveUsed) e)
                .toList();
        assertThat(used).hasSize(1);
        assertThat(used.get(0).actorSide()).isEqualTo(PlayerSide.PLAYER_2);
        assertThat(events).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.ActionPrevented.class));
    }

    @Test
    void sleepPreventsActionUntilWakingUp() {
        PokemonInstance p1 = createStarter("snorlax", "Snorlax", List.of(PokemonType.NORMAL),
                new StatBlock(160, 110, 65, 65, 110, 30), List.of(tackle()));
        PokemonInstance p2 = createStarter("squirtle", "Squirtle", List.of(PokemonType.WATER),
                new StatBlock(44, 48, 65, 50, 64, 43), List.of(tackle()));
        p1.setStatus(StatusCondition.SLEEP);
        p1.setSleepTurns(1);

        BattleState state = new BattleState("b5", p1, p2);
        state.setStatus(BattleStatus.IN_PROGRESS);

        BattleEngine engine = new BattleEngine(deterministicRng());
        List<BattleEvent> turn1 = engine.resolveTurn(state, new TurnAction.UseMove(0), new TurnAction.UseMove(0));
        assertThat(p1.getStatus()).isEqualTo(StatusCondition.SLEEP);
        assertThat(turn1).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.ActionPrevented.class));

        List<BattleEvent> turn2 = engine.resolveTurn(state, new TurnAction.UseMove(0), new TurnAction.UseMove(0));
        assertThat(p1.getStatus()).isEqualTo(StatusCondition.NONE);
        assertThat(turn2).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.StatusCured.class));
        assertThat(turn2.stream().filter(e -> e instanceof BattleEvent.MoveUsed).count()).isEqualTo(2);
    }

    @Test
    void drainRecoilMultiHitAndFlinchFollowOfficialRules() {
        Move megaDrain = new Move("mega-drain", "Mega Drain", PokemonType.GRASS, MoveCategory.SPECIAL, 40, 100, 15, 0,
                0, 1, 1, 0, 50, 0, 0, false, null, false, false, List.of(), null, "");
        Move takeDown = new Move("take-down", "Take Down", PokemonType.NORMAL, MoveCategory.PHYSICAL, 90, 100, 20, 0,
                0, 1, 1, 25, 0, 0, 0, false, null, false, false, List.of(), null, "");
        Move bonemerang = new Move("bonemerang", "Bonemerang", PokemonType.GROUND, MoveCategory.PHYSICAL, 50, 90, 10, 0,
                0, 2, 2, 0, 0, 0, 0, false, null, false, false, List.of(), null, "");
        Move rockSlide = new Move("rock-slide", "Rock Slide", PokemonType.ROCK, MoveCategory.PHYSICAL, 75, 90, 10, 0,
                0, 1, 1, 0, 0, 100, 0, false, null, false, false, List.of(), null, "");

        PokemonInstance attacker = createStarter("aerodactyl", "Aerodactyl", List.of(PokemonType.ROCK, PokemonType.FLYING),
                new StatBlock(80, 105, 65, 60, 75, 130), List.of(rockSlide, megaDrain, takeDown));
        PokemonInstance defender = createStarter("snorlax", "Snorlax", List.of(PokemonType.NORMAL),
                new StatBlock(160, 110, 65, 65, 110, 30), List.of(bonemerang));

        BattleState state = new BattleState("b6", attacker, defender);
        state.setStatus(BattleStatus.IN_PROGRESS);
        BattleEngine engine = new BattleEngine(deterministicRng());

        // Turn 1: Faster Rock Slide flinches slower Snorlax (100% flinch in test move)
        List<BattleEvent> t1 = engine.resolveTurn(state, new TurnAction.UseMove(0), new TurnAction.UseMove(0));
        assertThat(t1).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.ActionPrevented.class));
        assertThat(t1.stream().filter(e -> e instanceof BattleEvent.MoveUsed).count()).isEqualTo(1);

        // Turn 2: Attacker injured -> uses Mega Drain to heal, Snorlax uses Bonemerang (2 hits)
        attacker.applyDamage(50);
        int hpBeforeDrain = attacker.getCurrentHp();
        List<BattleEvent> t2 = engine.resolveTurn(state, new TurnAction.UseMove(1), new TurnAction.UseMove(0));
        assertThat(t2).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.HpHealed.class));
        assertThat(hpBeforeDrain).isLessThan(attacker.getMaxHp());

        // Turn 3: Attacker uses Take Down -> takes recoil damage
        List<BattleEvent> t3 = engine.resolveTurn(state, new TurnAction.UseMove(2), new TurnAction.UseMove(0));
        assertThat(t3).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.RecoilDamage.class));
    }

    @Test
    void hyperBeamRequiresRechargeOnHitAndBadlyPoisonedScalesDamage() {
        Move hyperBeam = new Move("hyper-beam", "Hyper Beam", PokemonType.NORMAL, MoveCategory.SPECIAL, 150, 100, 5, 0,
                0, 1, 1, 0, 0, 0, 0, false, null, true, false, List.of(), null, "");
        Move toxic = new Move("toxic", "Toxic", PokemonType.POISON, MoveCategory.STATUS, 0, 100, 10, 0,
                0, 1, 1, 0, 0, 0, 0, false, null, false, false, List.of(),
                new StatusEffect(StatusCondition.BADLY_POISONED, 100), "");

        PokemonInstance p1 = createStarter("snorlax", "Snorlax", List.of(PokemonType.NORMAL),
                new StatBlock(160, 110, 65, 65, 110, 30), List.of(hyperBeam));
        PokemonInstance p2 = createStarter("chansey", "Chansey", List.of(PokemonType.NORMAL),
                new StatBlock(250, 5, 5, 35, 105, 50), List.of(toxic));

        BattleState state = new BattleState("b7", p1, p2);
        state.setStatus(BattleStatus.IN_PROGRESS);
        BattleEngine engine = new BattleEngine(deterministicRng());

        // Turn 1: Chansey uses Toxic, Snorlax hits Hyper Beam -> Snorlax mustRecharge, toxic counter = 1 (1/16)
        engine.resolveTurn(state, new TurnAction.UseMove(0), new TurnAction.UseMove(0));
        assertThat(p1.isMustRecharge()).isTrue();
        assertThat(p1.getStatus()).isEqualTo(StatusCondition.BADLY_POISONED);
        int expectedTick1 = Math.max(1, p1.getMaxHp() / 16);
        assertThat(p1.getCurrentHp()).isEqualTo(p1.getMaxHp() - expectedTick1);

        // Turn 2: Snorlax must recharge (cannot fire Hyper Beam), toxic tick 2 = 2 * maxHp / 16
        List<BattleEvent> t2 = engine.resolveTurn(state, new TurnAction.UseMove(0), new TurnAction.UseMove(0));
        assertThat(p1.isMustRecharge()).isFalse();
        assertThat(t2).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.ActionPrevented.class));
        int expectedTick2 = Math.max(1, (p1.getMaxHp() * 2) / 16);
        assertThat(p1.getCurrentHp()).isEqualTo(p1.getMaxHp() - expectedTick1 - expectedTick2);
    }
}
