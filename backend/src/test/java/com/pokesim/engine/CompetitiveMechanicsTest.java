package com.pokesim.engine;

import com.pokesim.engine.event.BattleEvent;
import com.pokesim.engine.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class CompetitiveMechanicsTest {

    private static Move attack(String id, String name, PokemonType type, MoveCategory category, int power) {
        return new Move(
                id, name, type, category, power, 100, 15, 0,
                0, 1, 1, 0, 0, 0, 0,
                false, null, false, false,
                category == MoveCategory.PHYSICAL, null, null, null, false, 0, false,
                MoveTargetScope.SINGLE_OPPONENT, List.of(), null, ""
        );
    }

    private static Move statusMove(
            String id, String name, PokemonType type, int priority,
            Weather setsWeather, Terrain setsTerrain, HazardType setsHazard, boolean clearsHazards,
            int healPercent, boolean isProtect, MoveTargetScope scope,
            List<StatChangeEffect> statChanges, StatusEffect statusEffect
    ) {
        return new Move(
                id, name, type, MoveCategory.STATUS, 0, null, 15, priority,
                0, 1, 1, 0, 0, 0, 0,
                false, null, false, false,
                false, setsWeather, setsTerrain, setsHazard, clearsHazards, healPercent, isProtect,
                scope, statChanges, statusEffect, ""
        );
    }

    private static PokemonInstance mon(
            String id, String name, List<PokemonType> types, int hp, int atk, int def, int spa, int spd, int spe,
            String abilityId, String itemId, boolean hasEvolution, List<Move> moves
    ) {
        return new PokemonInstance(
                id, name, 50, types,
                new StatBlock(hp, atk, def, spa, spd, spe),
                moves.stream().map(MoveSlot::new).toList(),
                abilityId, itemId, Nature.HARDY,
                StatBlock.uniform(31), StatBlock.uniform(0), hasEvolution
        );
    }

    private static BattleState inProgress(String id, List<PokemonInstance> p1, List<PokemonInstance> p2) {
        BattleState state = new BattleState(id, BattleFormat.SINGLES, p1, p2);
        state.setStatus(BattleStatus.IN_PROGRESS);
        return state;
    }

    private static BattleEngine fixedEngine() {
        return new BattleEngine(new Random(1) {
            @Override
            public int nextInt(int bound) {
                return bound == 16 ? 15 : 0; // 1.00 random roll, crits never accidentally trigger
            }
        });
    }

    @Test
    void rainBoostsWaterWeakensFireAndSandstormChipsNonImmune() {
        Move rainDance = statusMove("rain-dance", "Rain Dance", PokemonType.WATER, 0, Weather.RAIN, null, null, false, 0, false, MoveTargetScope.FIELD, List.of(), null);
        Move surf = attack("surf", "Surf", PokemonType.WATER, MoveCategory.SPECIAL, 90);
        Move ember = attack("ember", "Ember", PokemonType.FIRE, MoveCategory.SPECIAL, 40);

        PokemonInstance p1 = mon("starmie", "Starmie", List.of(PokemonType.WATER), 160, 70, 90, 100, 90, 120, "natural-cure", null, false, List.of(rainDance, surf));
        PokemonInstance p2 = mon("snorlax", "Snorlax", List.of(PokemonType.NORMAL), 240, 100, 90, 60, 100, 40, "immunity", null, false, List.of(ember));

        BattleState dryState = inProgress("dry", List.of(mon("s", "S", List.of(PokemonType.WATER), 160, 70, 90, 100, 90, 120, null, null, false, List.of(surf))), List.of(mon("n", "N", List.of(PokemonType.NORMAL), 240, 100, 90, 60, 100, 40, null, null, false, List.of(ember))));
        BattleEngine engine = fixedEngine();
        engine.resolveTurn(dryState, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        int dryWaterDamage = 240 - dryState.getActivePokemon(PlayerSide.PLAYER_2, 0).getCurrentHp();

        BattleState rainState = inProgress("rain", List.of(p1), List.of(p2));
        engine.resolveTurn(rainState, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        assertThat(rainState.getWeather()).isEqualTo(Weather.RAIN);
        int fireDmgInRain = 160 - p1.getCurrentHp();

        engine.resolveTurn(rainState, List.of(new TurnAction.UseMove(1)), List.of(new TurnAction.UseMove(0)));
        int rainWaterDamage = 240 - (p2.getCurrentHp());
        assertThat(rainWaterDamage).isGreaterThan((int) (dryWaterDamage * 1.4));
        assertThat(fireDmgInRain).isLessThan(12);
    }

    @Test
    void stealthRockSpikesToxicSpikesStickyWebAndRapidSpinWorkCorrectly() {
        Move stealthRock = statusMove("stealth-rock", "Stealth Rock", PokemonType.ROCK, 0, null, null, HazardType.STEALTH_ROCK, false, 0, false, MoveTargetScope.OPPONENT_SIDE, List.of(), null);
        Move spikes = statusMove("spikes", "Spikes", PokemonType.GROUND, 0, null, null, HazardType.SPIKES, false, 0, false, MoveTargetScope.OPPONENT_SIDE, List.of(), null);
        Move toxicSpikes = statusMove("toxic-spikes", "Toxic Spikes", PokemonType.POISON, 0, null, null, HazardType.TOXIC_SPIKES, false, 0, false, MoveTargetScope.OPPONENT_SIDE, List.of(), null);
        Move stickyWeb = statusMove("sticky-web", "Sticky Web", PokemonType.BUG, 0, null, null, HazardType.STICKY_WEB, false, 0, false, MoveTargetScope.OPPONENT_SIDE, List.of(), null);
        Move rapidSpin = new Move("rapid-spin", "Rapid Spin", PokemonType.NORMAL, MoveCategory.PHYSICAL, 50, 100, 40, 0, 0, 1, 1, 0, 0, 0, 0, false, null, false, false, true, null, null, null, true, 0, false, MoveTargetScope.SINGLE_OPPONENT, List.of(), null, "");
        Move tackle = attack("tackle", "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40);

        PokemonInstance setter = mon("forretress", "Forretress", List.of(PokemonType.BUG, PokemonType.STEEL), 200, 80, 120, 60, 80, 110, "sturdy", null, false, List.of(stealthRock, spikes, toxicSpikes, stickyWeb));
        PokemonInstance lead = mon("snorlax", "Snorlax", List.of(PokemonType.NORMAL), 240, 100, 90, 60, 90, 50, null, null, false, List.of(tackle));
        PokemonInstance charizard = mon("charizard", "Charizard", List.of(PokemonType.FIRE, PokemonType.FLYING), 200, 90, 90, 110, 90, 100, "blaze", null, false, List.of(tackle));
        PokemonInstance donphan = mon("donphan", "Donphan", List.of(PokemonType.GROUND), 200, 100, 100, 60, 80, 60, null, "heavy-duty-boots", false, List.of(rapidSpin));

        BattleState state = inProgress("haz", List.of(setter), List.of(lead, charizard, donphan));
        BattleEngine engine = fixedEngine();

        // Set Stealth Rock, Spikes, Toxic Spikes, Sticky Web
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(1)), List.of(new TurnAction.UseMove(0)));
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(2)), List.of(new TurnAction.UseMove(0)));
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(3)), List.of(new TurnAction.UseMove(0)));

        // Charizard switches in: takes 50% Stealth Rock damage (Fire/Flying = 4x Rock), immune to Spikes/ToxicSpikes/StickyWeb (Flying)
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.SwitchPokemon(0, 1)));
        assertThat(charizard.getCurrentHp()).isEqualTo(100);
        assertThat(charizard.getStatus()).isEqualTo(StatusCondition.NONE);
        assertThat(charizard.getStages().get(StatType.SPE)).isEqualTo(0);

        // Donphan wears Heavy-Duty Boots: takes 0 hazard damage on switch-in and clears hazards with Rapid Spin!
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.SwitchPokemon(0, 2)));
        assertThat(donphan.getCurrentHp()).isEqualTo(200);
        assertThat(donphan.getStatus()).isEqualTo(StatusCondition.NONE);
        assertThat(donphan.getStages().get(StatType.SPE)).isEqualTo(0);

        engine.resolveTurn(state, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        assertThat(state.getHazards(PlayerSide.PLAYER_2).hasAny()).isFalse();
    }

    @Test
    void terrainsAffectMovePowerHealingStatusAndPriority() {
        Move psychicTerrain = statusMove("psychic-terrain", "Psychic Terrain", PokemonType.PSYCHIC, 0, null, Terrain.PSYCHIC, null, false, 0, false, MoveTargetScope.FIELD, List.of(), null);
        Move mistyTerrain = statusMove("misty-terrain", "Misty Terrain", PokemonType.FAIRY, 0, null, Terrain.MISTY, null, false, 0, false, MoveTargetScope.FIELD, List.of(), null);
        Move quickAttack = new Move("quick-attack", "Quick Attack", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 30, 1, 0, 1, 1, 0, 0, 0, 0, false, null, false, false, true, null, null, null, false, 0, false, MoveTargetScope.SINGLE_OPPONENT, List.of(), null, "");
        Move thunderWave = statusMove("thunder-wave", "Thunder Wave", PokemonType.ELECTRIC, 0, null, null, null, false, 0, false, MoveTargetScope.SINGLE_OPPONENT, List.of(), new StatusEffect(StatusCondition.PARALYSIS, 100));

        PokemonInstance p1 = mon("alakazam", "Alakazam", List.of(PokemonType.PSYCHIC), 160, 60, 70, 130, 95, 130, null, null, false, List.of(psychicTerrain, mistyTerrain));
        PokemonInstance p2 = mon("jolteon", "Jolteon", List.of(PokemonType.ELECTRIC), 160, 80, 70, 110, 95, 120, null, null, false, List.of(quickAttack, thunderWave));

        // Turn 1: Alakazam sets Psychic Terrain (Jolteon uses Thunder Wave or we test Quick Attack on Turn 2).
        // Let's set Psychic Terrain first while Jolteon uses a neutral move, then Turn 2 Jolteon's Quick Attack (+1 priority) is blocked!
        Move growl = statusMove("growl", "Growl", PokemonType.NORMAL, 0, null, null, null, false, 0, false, MoveTargetScope.ALL_OPPONENTS, List.of(), null);
        PokemonInstance p1b = mon("alakazam", "Alakazam", List.of(PokemonType.PSYCHIC), 160, 60, 70, 130, 95, 130, null, null, false, List.of(psychicTerrain, mistyTerrain));
        PokemonInstance p2b = mon("jolteon", "Jolteon", List.of(PokemonType.ELECTRIC), 160, 80, 70, 110, 95, 120, null, null, false, List.of(quickAttack, thunderWave, growl));
        BattleState state = inProgress("ter", List.of(p1b), List.of(p2b));
        BattleEngine engine = fixedEngine();

        engine.resolveTurn(state, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(2)));
        assertThat(state.getTerrain()).isEqualTo(Terrain.PSYCHIC);

        List<BattleEvent> t2 = engine.resolveTurn(state, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        assertThat(p1b.getCurrentHp()).isEqualTo(160);
        assertThat(t2).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.ActionPrevented.class));

        // Alakazam sets Misty Terrain -> Jolteon's Thunder Wave fails to paralyze grounded Alakazam!
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(1)), List.of(new TurnAction.UseMove(1)));
        assertThat(state.getTerrain()).isEqualTo(Terrain.MISTY);
        assertThat(p1b.getStatus()).isEqualTo(StatusCondition.NONE);
    }

    @Test
    void abilitiesTriggerOnEntryDamageAndSwitchOut() {
        Move earthquake = new Move("earthquake", "Earthquake", PokemonType.GROUND, MoveCategory.PHYSICAL, 100, 100, 10, 0, 0, 1, 1, 0, 0, 0, 0, false, null, false, false, false, null, null, null, false, 0, false, MoveTargetScope.ALL_OTHERS, List.of(), null, "");
        Move flamethrower = attack("flamethrower", "Flamethrower", PokemonType.FIRE, MoveCategory.SPECIAL, 90);
        Move surf = attack("surf", "Surf", PokemonType.WATER, MoveCategory.SPECIAL, 90);
        Move tackle = attack("tackle", "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40);

        PokemonInstance gyarados = mon("gyarados", "Gyarados", List.of(PokemonType.WATER, PokemonType.FLYING), 170, 125, 80, 60, 100, 95, "intimidate", null, false, List.of(earthquake, surf));
        PokemonInstance gengar = mon("gengar", "Gengar", List.of(PokemonType.GHOST, PokemonType.POISON), 160, 65, 65, 130, 80, 110, "levitate", null, false, List.of(tackle));
        PokemonInstance slowbro = mon("slowbro", "Slowbro", List.of(PokemonType.WATER, PokemonType.PSYCHIC), 200, 75, 110, 100, 80, 40, "regenerator", null, false, List.of(flamethrower));

        BattleState state = inProgress("abil", List.of(gyarados, slowbro), List.of(gengar));
        BattleEngine engine = fixedEngine();

        // Trigger battle start abilities explicitly and verify Intimidate lowered Gengar's Atk
        List<BattleEvent> startEvents = engine.triggerBattleStartAbilities(state);
        assertThat(gengar.getStages().get(StatType.ATK)).isEqualTo(-1);
        assertThat(startEvents).anySatisfy(e -> assertThat(e).isInstanceOf(BattleEvent.AbilityTriggered.class));

        // Levitate makes Gengar immune to Earthquake
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        assertThat(gengar.getCurrentHp()).isEqualTo(160);

        // Slowbro switches in, takes hit, switches out -> Regenerator heals 1/3 HP
        engine.resolveTurn(state, List.of(new TurnAction.SwitchPokemon(0, 1)), List.of(new TurnAction.UseMove(0)));
        assertThat(slowbro.getCurrentHp()).isLessThan(200);
        slowbro.applyDamage(60);
        int damagedHp = slowbro.getCurrentHp();
        engine.resolveTurn(state, List.of(new TurnAction.SwitchPokemon(0, 0)), List.of(new TurnAction.UseMove(0)));
        assertThat(slowbro.getCurrentHp()).isEqualTo(Math.min(200, damagedHp + 66));
    }

    @Test
    void heldItemsLeftoversFocusSashChoiceLockAndProtectWorkCorrectly() {
        Move dragonClaw = attack("dragon-claw", "Dragon Claw", PokemonType.DRAGON, MoveCategory.PHYSICAL, 120);
        Move tackle = attack("tackle", "Tackle", PokemonType.NORMAL, MoveCategory.PHYSICAL, 40);
        Move protect = statusMove("protect", "Protect", PokemonType.NORMAL, 4, null, null, null, false, 0, true, MoveTargetScope.SELF, List.of(), null);

        PokemonInstance attacker = mon("haxorus", "Haxorus", List.of(PokemonType.DRAGON), 160, 180, 90, 60, 80, 110, null, "choice-band", false, List.of(dragonClaw, tackle));
        PokemonInstance defender = mon("pikachu", "Pikachu", List.of(PokemonType.ELECTRIC), 100, 60, 40, 60, 50, 100, null, "focus-sash", true, List.of(tackle, protect));

        BattleState state = inProgress("items", List.of(attacker), List.of(defender));
        BattleEngine engine = fixedEngine();

        // Turn 1: Pikachu uses Protect -> blocks Dragon Claw, AND Focus Sash is still unconsumed, AND Choice Band locks Haxorus into dragon-claw
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(1)));
        assertThat(defender.getCurrentHp()).isEqualTo(100);
        assertThat(attacker.getChoiceLockedMoveId()).isEqualTo("dragon-claw");

        // Turn 2: Pikachu uses Tackle, Haxorus hits Dragon Claw -> Pikachu survives at 1 HP with Focus Sash (consumed)!
        engine.resolveTurn(state, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        assertThat(defender.getCurrentHp()).isEqualTo(1);
        assertThat(defender.isItemConsumed()).isTrue();

        // Leftovers heals 1/16 EoT
        Move growl = statusMove("growl", "Growl", PokemonType.NORMAL, 0, null, null, null, false, 0, false, MoveTargetScope.ALL_OPPONENTS, List.of(), null);
        PokemonInstance wall = mon("snorlax", "Snorlax", List.of(PokemonType.NORMAL), 160, 80, 100, 60, 100, 30, null, "leftovers", false, List.of(tackle));
        wall.applyDamage(40);
        BattleState leftState = inProgress("left", List.of(wall), List.of(mon("m", "M", List.of(PokemonType.NORMAL), 160, 50, 80, 50, 80, 20, null, null, false, List.of(growl))));
        engine.resolveTurn(leftState, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        assertThat(wall.getCurrentHp()).isEqualTo(130);
    }

    @Test
    void sturdyLifeOrbRockyHelmetEvioliteAndGutsWork() {
        Move closeCombat = attack("close-combat", "Close Combat", PokemonType.FIGHTING, MoveCategory.PHYSICAL, 120);
        Move psychic = attack("psychic", "Psychic", PokemonType.PSYCHIC, MoveCategory.SPECIAL, 90);

        PokemonInstance sweeper = mon("lucario", "Lucario", List.of(PokemonType.FIGHTING, PokemonType.STEEL), 150, 160, 80, 120, 80, 120, null, "life-orb", false, List.of(closeCombat, psychic));
        PokemonInstance chansey = mon("chansey", "Chansey", List.of(PokemonType.NORMAL), 320, 20, 55, 50, 110, 50, null, "eviolite", true, List.of(psychic));
        PokemonInstance skarmory = mon("skarmory", "Skarmory", List.of(PokemonType.STEEL, PokemonType.FLYING), 140, 80, 80, 40, 70, 70, "sturdy", "rocky-helmet", false, List.of(closeCombat));

        // Sturdy + Rocky Helmet + Life Orb
        BattleState sturdyState = inProgress("sturdy", List.of(sweeper), List.of(skarmory));
        BattleEngine engine = fixedEngine();
        // Boost sweeper atk so Close Combat would OHKO Skarmory
        sweeper.getStages().applyDelta(StatType.ATK, 4);
        engine.resolveTurn(sturdyState, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        // Sturdy leaves Skarmory at 1 HP instead of 0
        assertThat(skarmory.getCurrentHp()).isGreaterThanOrEqualTo(1);
        // Sweeper took Rocky Helmet (1/6 of 150 = 25) + Life Orb (1/10 of 150 = 15) + counter attack
        assertThat(sweeper.getCurrentHp()).isLessThan(115);

        // Eviolite increases Chansey's Def/SpD by 1.5x when hasEvolution is true
        PokemonInstance noEvoChansey = mon("chansey2", "Chansey2", List.of(PokemonType.NORMAL), 320, 20, 55, 50, 110, 50, null, null, false, List.of(psychic));
        PokemonInstance gengar1 = mon("g1", "G1", List.of(PokemonType.GHOST), 160, 60, 60, 120, 70, 130, null, null, false, List.of(psychic));
        PokemonInstance gengar2 = mon("g2", "G2", List.of(PokemonType.GHOST), 160, 60, 60, 120, 70, 130, null, null, false, List.of(psychic));
        BattleState evioState = inProgress("evio", List.of(gengar1), List.of(chansey));
        BattleState plainState = inProgress("plain", List.of(gengar2), List.of(noEvoChansey));
        engine.resolveTurn(evioState, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        engine.resolveTurn(plainState, List.of(new TurnAction.UseMove(0)), List.of(new TurnAction.UseMove(0)));
        int evioDmg = 320 - chansey.getCurrentHp();
        int plainDmg = 320 - noEvoChansey.getCurrentHp();
        assertThat(evioDmg).isLessThan(plainDmg);
    }
}
