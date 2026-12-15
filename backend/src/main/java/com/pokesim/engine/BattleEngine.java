package com.pokesim.engine;

import com.pokesim.engine.calc.DamageCalculator;
import com.pokesim.engine.calc.StatCalculator;
import com.pokesim.engine.calc.TypeChart;
import com.pokesim.engine.event.BattleEvent;
import com.pokesim.engine.model.*;

import java.util.*;
import java.util.random.RandomGenerator;

public class BattleEngine {
    private static final Move STRUGGLE = new Move(
            "struggle", "Struggle", PokemonType.NORMAL, MoveCategory.PHYSICAL,
            50, null, 1, 0, 0, 1, 1, 0, 0, 0, 0, false, null, false, false,
            MoveTargetScope.SINGLE_OPPONENT, List.of(), null, "A desperate attack that also hurts the user."
    );

    private final RandomGenerator rng;
    private final DamageCalculator damageCalculator;

    public BattleEngine() {
        this(new Random());
    }

    public BattleEngine(RandomGenerator rng) {
        this.rng = Objects.requireNonNull(rng, "rng must not be null");
        this.damageCalculator = new DamageCalculator();
    }

    public List<BattleEvent> triggerBattleStartAbilities(BattleState state) {
        List<BattleEvent> events = new ArrayList<>();
        List<PokemonSlotRef> active = new ArrayList<>();
        for (PlayerSide side : PlayerSide.values()) {
            for (int slot : state.getLivingActiveSlots(side)) {
                active.add(new PokemonSlotRef(side, slot));
            }
        }
        active.sort((a, b) -> compareBySpeedDesc(
                state,
                state.getActivePokemon(a.side(), a.activeSlot()),
                state.getActivePokemon(b.side(), b.activeSlot())
        ));
        for (PokemonSlotRef ref : active) {
            PokemonInstance mon = state.getActivePokemon(ref.side(), ref.activeSlot());
            if (mon != null && !mon.isFainted()) {
                onPokemonEntered(state, ref.side(), ref.activeSlot(), mon, events);
            }
        }
        return List.copyOf(events);
    }

    public List<BattleEvent> resolveTurn(BattleState state, TurnAction p1Action, TurnAction p2Action) {
        return resolveTurn(state, List.of(p1Action), List.of(p2Action));
    }

    public List<BattleEvent> resolveTurn(
            BattleState state,
            List<TurnAction> p1Actions,
            List<TurnAction> p2Actions
    ) {
        if (state.getStatus() != BattleStatus.IN_PROGRESS) {
            throw new IllegalStateException("Battle is not in progress: " + state.getStatus());
        }

        List<ValidatedAction> p1Validated = validateSideActions(state, PlayerSide.PLAYER_1, p1Actions);
        List<ValidatedAction> p2Validated = validateSideActions(state, PlayerSide.PLAYER_2, p2Actions);

        for (PlayerSide side : PlayerSide.values()) {
            for (int slot : state.getLivingActiveSlots(side)) {
                PokemonInstance mon = state.getActivePokemon(side, slot);
                mon.setFlinched(false);
                mon.setProtectedThisTurn(false);
            }
        }

        List<BattleEvent> events = new ArrayList<>();
        int turnNumber = state.incrementTurnNumber();
        events.add(new BattleEvent.TurnStarted(turnNumber));

        List<ValidatedAction> allActions = new ArrayList<>();
        allActions.addAll(p1Validated);
        allActions.addAll(p2Validated);

        // Phase 1: Switches resolve before moves
        List<ValidatedAction> switches = allActions.stream()
                .filter(a -> a.action() instanceof TurnAction.SwitchPokemon)
                .sorted((a, b) -> compareBySpeedDesc(state, a.actor(), b.actor()))
                .toList();

        for (ValidatedAction sw : switches) {
            TurnAction.SwitchPokemon switchAction = (TurnAction.SwitchPokemon) sw.action();
            executeSwitch(state, sw.side(), sw.activeSlot(), switchAction.teamIndex(), events);
            if (checkTeamWipe(state, events)) {
                return List.copyOf(events);
            }
        }

        // Phase 2: Moves sorted by priority then effective speed
        List<ValidatedAction> moves = allActions.stream()
                .filter(a -> a.action() instanceof TurnAction.UseMove)
                .sorted((a, b) -> compareMoveActors(state, a, b))
                .toList();

        for (ValidatedAction moveAct : moves) {
            if (state.getStatus() == BattleStatus.FINISHED) {
                return List.copyOf(events);
            }
            executeMove(state, moveAct, events);
            if (checkTeamWipe(state, events)) {
                return List.copyOf(events);
            }
        }

        // Phase 3: End-of-turn Weather, Terrain, Items, Status, and Speed Boost
        applyEndOfTurnFieldEffects(state, events);
        if (checkTeamWipe(state, events)) {
            return List.copyOf(events);
        }

        for (PlayerSide side : PlayerSide.values()) {
            for (int slot : state.getLivingActiveSlots(side)) {
                applyEndOfTurnPerPokemon(state, side, slot, events);
                if (checkTeamWipe(state, events)) {
                    return List.copyOf(events);
                }
            }
        }

        // Phase 4: Check if any fainted active slot needs a forced replacement from bench
        if (state.needsForcedSwitch(PlayerSide.PLAYER_1) || state.needsForcedSwitch(PlayerSide.PLAYER_2)) {
            state.setStatus(BattleStatus.AWAITING_FORCED_SWITCH);
        }

        return List.copyOf(events);
    }

    public List<BattleEvent> applyForcedSwitches(
            BattleState state,
            List<ForcedSwitchChoice> p1Switches,
            List<ForcedSwitchChoice> p2Switches
    ) {
        if (state.getStatus() != BattleStatus.AWAITING_FORCED_SWITCH) {
            throw new IllegalStateException("Battle is not awaiting forced switches");
        }
        List<BattleEvent> events = new ArrayList<>();
        applySideForcedSwitches(state, PlayerSide.PLAYER_1, p1Switches, events);
        applySideForcedSwitches(state, PlayerSide.PLAYER_2, p2Switches, events);

        if (checkTeamWipe(state, events)) {
            return List.copyOf(events);
        }
        if (!state.needsForcedSwitch(PlayerSide.PLAYER_1) && !state.needsForcedSwitch(PlayerSide.PLAYER_2)) {
            state.setStatus(BattleStatus.IN_PROGRESS);
        }
        return List.copyOf(events);
    }

    private void applySideForcedSwitches(
            BattleState state,
            PlayerSide side,
            List<ForcedSwitchChoice> choices,
            List<BattleEvent> events
    ) {
        if (choices == null || choices.isEmpty()) {
            return;
        }
        List<Integer> emptySlots = state.getEmptyOrFaintedSlots(side);
        List<Integer> availableBench = state.getAvailableBenchIndices(side);
        Set<Integer> usedSlots = new HashSet<>();
        Set<Integer> usedBench = new HashSet<>();

        for (ForcedSwitchChoice choice : choices) {
            if (!emptySlots.contains(choice.activeSlot()) || !usedSlots.add(choice.activeSlot())) {
                throw new IllegalArgumentException("Invalid forced switch slot: " + choice.activeSlot());
            }
            if (!availableBench.contains(choice.teamIndex()) || !usedBench.add(choice.teamIndex())) {
                throw new IllegalArgumentException("Invalid forced switch bench index: " + choice.teamIndex());
            }
            PokemonInstance incoming = state.getTeam(side).get(choice.teamIndex());
            state.setActiveTeamIndex(side, choice.activeSlot(), choice.teamIndex());
            events.add(new BattleEvent.PokemonSwitchedIn(side, choice.activeSlot(), choice.teamIndex(), incoming.getName()));
            applyEntryHazards(state, side, choice.activeSlot(), incoming, events);
            if (!incoming.isFainted()) {
                onPokemonEntered(state, side, choice.activeSlot(), incoming, events);
            }
        }
    }

    private List<ValidatedAction> validateSideActions(
            BattleState state,
            PlayerSide side,
            List<TurnAction> actions
    ) {
        List<Integer> livingSlots = state.getLivingActiveSlots(side);
        if (actions == null || actions.size() != livingSlots.size()) {
            throw new IllegalArgumentException(
                    "Expected " + livingSlots.size() + " action(s) for " + side + ", got " + (actions == null ? 0 : actions.size())
            );
        }

        Set<Integer> seenSlots = new HashSet<>();
        Set<Integer> usedBenchTargets = new HashSet<>();
        List<Integer> availableBench = state.getAvailableBenchIndices(side);
        List<ValidatedAction> validated = new ArrayList<>();

        for (TurnAction action : actions) {
            int slot = action.activeSlot();
            if (!livingSlots.contains(slot) || !seenSlots.add(slot)) {
                throw new IllegalArgumentException("Invalid or duplicate activeSlot: " + slot);
            }
            PokemonInstance actor = state.getActivePokemon(side, slot);
            if (action instanceof TurnAction.SwitchPokemon sw) {
                if (actor.getChargingMoveIndex() != null || actor.isMustRecharge()) {
                    throw new IllegalStateException(actor.getName() + " cannot switch right now");
                }
                if (!availableBench.contains(sw.teamIndex()) || !usedBenchTargets.add(sw.teamIndex())) {
                    throw new IllegalArgumentException("Invalid or duplicate switch bench index: " + sw.teamIndex());
                }
                validated.add(new ValidatedAction(side, slot, actor, action, null));
            } else if (action instanceof TurnAction.UseMove useMove) {
                ResolvedSlot resolved = validateAndResolveSlot(actor, useMove);
                validated.add(new ValidatedAction(side, slot, actor, action, resolved));
            }
        }
        return validated;
    }

    private ResolvedSlot validateAndResolveSlot(PokemonInstance pokemon, TurnAction.UseMove useMove) {
        if (pokemon.isFainted()) {
            throw new IllegalStateException(pokemon.getName() + " has fainted and cannot act");
        }
        if (pokemon.isMustRecharge()) {
            return new ResolvedSlot(null, STRUGGLE, -1, false, true);
        }
        if (pokemon.getChargingMoveIndex() != null) {
            int idx = pokemon.getChargingMoveIndex();
            MoveSlot slot = pokemon.getMoves().get(idx);
            return new ResolvedSlot(slot, slot.getMove(), idx, false, false);
        }

        boolean assaultVest = pokemon.hasActiveItem("assault-vest");
        String choiceLock = pokemon.getChoiceLockedMoveId();

        boolean anyLegalMove = pokemon.getMoves().stream().anyMatch(ms -> {
            if (!ms.hasPp()) return false;
            if (assaultVest && ms.getMove().category() == MoveCategory.STATUS) return false;
            if (choiceLock != null && !choiceLock.equals(ms.getMove().id())) return false;
            return true;
        });

        if (!anyLegalMove) {
            return new ResolvedSlot(null, STRUGGLE, -1, true, false);
        }

        int moveIndex = useMove.moveIndex();
        if (moveIndex < 0 || moveIndex >= pokemon.getMoves().size()) {
            throw new IllegalArgumentException("Invalid move index: " + moveIndex);
        }
        MoveSlot slot = pokemon.getMoves().get(moveIndex);
        if (!slot.hasPp()) {
            throw new IllegalArgumentException("Move has no PP remaining: " + slot.getMove().name());
        }
        if (assaultVest && slot.getMove().category() == MoveCategory.STATUS) {
            throw new IllegalArgumentException("Assault Vest prevents selecting Status move: " + slot.getMove().name());
        }
        if (choiceLock != null && !choiceLock.equals(slot.getMove().id())) {
            throw new IllegalArgumentException(pokemon.getName() + " is locked into " + choiceLock);
        }
        return new ResolvedSlot(slot, slot.getMove(), moveIndex, false, false);
    }

    private int compareMoveActors(BattleState state, ValidatedAction a, ValidatedAction b) {
        int prioA = effectivePriority(state, a.actor(), a.resolved().move());
        int prioB = effectivePriority(state, b.actor(), b.resolved().move());
        if (prioA != prioB) {
            return Integer.compare(prioB, prioA);
        }
        return compareBySpeedDesc(state, a.actor(), b.actor());
    }

    private int effectivePriority(BattleState state, PokemonInstance actor, Move move) {
        int base = move.priority();
        if ("grassy-glide".equals(move.id()) && state.getTerrain() == Terrain.GRASSY && actor.isGrounded(false)) {
            return base + 1;
        }
        return base;
    }

    private int compareBySpeedDesc(BattleState state, PokemonInstance a, PokemonInstance b) {
        int speA = effectiveSpeed(state, a);
        int speB = effectiveSpeed(state, b);
        if (speA != speB) {
            return Integer.compare(speB, speA);
        }
        return rng.nextBoolean() ? -1 : 1;
    }

    private int effectiveSpeed(BattleState state, PokemonInstance pokemon) {
        if (pokemon == null) {
            return 1;
        }
        int stage = pokemon.getStages().get(StatType.SPE);
        double speed = pokemon.getStats().spe() * StatCalculator.stageMultiplier(stage);
        if (pokemon.getStatus() == StatusCondition.PARALYSIS) {
            speed *= 0.5;
        }
        if (pokemon.hasActiveItem("choice-scarf")) {
            speed *= 1.5;
        }
        Weather weather = state.getWeather();
        if ((weather == Weather.SUN && pokemon.hasAbility("chlorophyll"))
                || (weather == Weather.RAIN && pokemon.hasAbility("swift-swim"))
                || (weather == Weather.SANDSTORM && pokemon.hasAbility("sand-rush"))) {
            speed *= 2.0;
        }
        return Math.max(1, (int) Math.floor(speed));
    }

    private void executeSwitch(
            BattleState state,
            PlayerSide side,
            int activeSlot,
            int benchTeamIndex,
            List<BattleEvent> events
    ) {
        PokemonInstance outgoing = state.getActivePokemon(side, activeSlot);
        if (outgoing != null) {
            if (!outgoing.isFainted() && outgoing.hasAbility("regenerator") && outgoing.getCurrentHp() < outgoing.getMaxHp()) {
                int healed = outgoing.heal(Math.max(1, outgoing.getMaxHp() / 3));
                if (healed > 0) {
                    events.add(new BattleEvent.AbilityTriggered(side, activeSlot, outgoing.getName(), "Regenerator", "restored HP upon switching out!"));
                    events.add(new BattleEvent.HpHealed(side, activeSlot, outgoing.getName(), healed, outgoing.getCurrentHp(), outgoing.getMaxHp(), "Regenerator"));
                }
            }
            outgoing.clearVolatilesOnSwitchOut();
            events.add(new BattleEvent.PokemonSwitchedOut(side, activeSlot, outgoing.getName()));
        }
        PokemonInstance incoming = state.getTeam(side).get(benchTeamIndex);
        state.setActiveTeamIndex(side, activeSlot, benchTeamIndex);
        events.add(new BattleEvent.PokemonSwitchedIn(side, activeSlot, benchTeamIndex, incoming.getName()));
        applyEntryHazards(state, side, activeSlot, incoming, events);
        if (!incoming.isFainted()) {
            onPokemonEntered(state, side, activeSlot, incoming, events);
        }
    }

    private void onPokemonEntered(
            BattleState state,
            PlayerSide side,
            int activeSlot,
            PokemonInstance incoming,
            List<BattleEvent> events
    ) {
        String ability = incoming.getAbilityId();
        if (ability == null) {
            return;
        }
        switch (ability) {
            case "drizzle" -> setWeatherFromAbility(state, side, activeSlot, incoming, "Drizzle", Weather.RAIN, events);
            case "drought" -> setWeatherFromAbility(state, side, activeSlot, incoming, "Drought", Weather.SUN, events);
            case "sand-stream" -> setWeatherFromAbility(state, side, activeSlot, incoming, "Sand Stream", Weather.SANDSTORM, events);
            case "snow-warning" -> setWeatherFromAbility(state, side, activeSlot, incoming, "Snow Warning", Weather.SNOW, events);
            case "electric-surge" -> setTerrainFromAbility(state, side, activeSlot, incoming, "Electric Surge", Terrain.ELECTRIC, events);
            case "grassy-surge" -> setTerrainFromAbility(state, side, activeSlot, incoming, "Grassy Surge", Terrain.GRASSY, events);
            case "psychic-surge" -> setTerrainFromAbility(state, side, activeSlot, incoming, "Psychic Surge", Terrain.PSYCHIC, events);
            case "misty-surge" -> setTerrainFromAbility(state, side, activeSlot, incoming, "Misty Surge", Terrain.MISTY, events);
            case "intimidate" -> {
                PlayerSide foeSide = side.opposite();
                List<Integer> foeSlots = state.getLivingActiveSlots(foeSide);
                if (!foeSlots.isEmpty()) {
                    events.add(new BattleEvent.AbilityTriggered(side, activeSlot, incoming.getName(), "Intimidate", "cuts the opposing Pokémon's Attack!"));
                    for (int foeSlot : foeSlots) {
                        PokemonInstance foe = state.getActivePokemon(foeSide, foeSlot);
                        if (foe != null && !foe.isFainted()) {
                            int delta = foe.getStages().applyDelta(StatType.ATK, -1);
                            if (delta != 0) {
                                events.add(new BattleEvent.StatChanged(foeSide, foeSlot, StatType.ATK, delta, foe.getStages().get(StatType.ATK)));
                            }
                        }
                    }
                }
            }
            default -> {
            }
        }
    }

    private void setWeatherFromAbility(
            BattleState state,
            PlayerSide side,
            int slot,
            PokemonInstance source,
            String abilityName,
            Weather weather,
            List<BattleEvent> events
    ) {
        if (state.getWeather() == weather) {
            return;
        }
        state.setWeather(weather, 5);
        events.add(new BattleEvent.AbilityTriggered(side, slot, source.getName(), abilityName, "summoned " + weather.getDisplayName() + "!"));
        events.add(new BattleEvent.WeatherChanged(weather, 5, source.getName()));
    }

    private void setTerrainFromAbility(
            BattleState state,
            PlayerSide side,
            int slot,
            PokemonInstance source,
            String abilityName,
            Terrain terrain,
            List<BattleEvent> events
    ) {
        if (state.getTerrain() == terrain) {
            return;
        }
        state.setTerrain(terrain, 5);
        events.add(new BattleEvent.AbilityTriggered(side, slot, source.getName(), abilityName, "created " + terrain.getDisplayName() + "!"));
        events.add(new BattleEvent.TerrainChanged(terrain, 5, source.getName()));
    }

    private void applyEntryHazards(
            BattleState state,
            PlayerSide side,
            int activeSlot,
            PokemonInstance incoming,
            List<BattleEvent> events
    ) {
        SideHazards hazards = state.getHazards(side);
        if (!hazards.hasAny() || incoming.isFainted()) {
            return;
        }
        if (incoming.hasActiveItem("heavy-duty-boots")) {
            events.add(new BattleEvent.ItemTriggered(side, activeSlot, incoming.getName(), "Heavy-Duty Boots", "protected it from entry hazards!"));
            return;
        }

        if (hazards.hasStealthRock() && !incoming.hasAbility("magic-guard")) {
            double rockEff = TypeChart.multiplier(PokemonType.ROCK, incoming.getTypes());
            int dmg = Math.max(1, (int) Math.floor(incoming.getMaxHp() * rockEff / 8.0));
            incoming.applyDamage(dmg);
            events.add(new BattleEvent.HazardChanged(side, HazardType.STEALTH_ROCK, 1, true, incoming.getName()));
            events.add(new BattleEvent.DamageDealt(side, activeSlot, dmg, incoming.getCurrentHp(), incoming.getMaxHp(), rockEff, false));
            checkAndTriggerSitrusBerry(side, activeSlot, incoming, events);
            if (incoming.isFainted()) {
                events.add(new BattleEvent.PokemonFainted(side, activeSlot, incoming.getName()));
                return;
            }
        }

        boolean grounded = incoming.isGrounded(false);
        if (grounded && hazards.getSpikesLayers() > 0 && !incoming.hasAbility("magic-guard")) {
            int layers = hazards.getSpikesLayers();
            double fraction = switch (layers) {
                case 1 -> 1.0 / 8.0;
                case 2 -> 1.0 / 6.0;
                default -> 1.0 / 4.0;
            };
            int dmg = Math.max(1, (int) Math.floor(incoming.getMaxHp() * fraction));
            incoming.applyDamage(dmg);
            events.add(new BattleEvent.HazardChanged(side, HazardType.SPIKES, layers, true, incoming.getName()));
            events.add(new BattleEvent.DamageDealt(side, activeSlot, dmg, incoming.getCurrentHp(), incoming.getMaxHp(), 1.0, false));
            checkAndTriggerSitrusBerry(side, activeSlot, incoming, events);
            if (incoming.isFainted()) {
                events.add(new BattleEvent.PokemonFainted(side, activeSlot, incoming.getName()));
                return;
            }
        }

        if (grounded && hazards.getToxicSpikesLayers() > 0) {
            if (incoming.hasType(PokemonType.POISON)) {
                hazards.clearToxicSpikes();
                events.add(new BattleEvent.HazardChanged(side, HazardType.TOXIC_SPIKES, 0, false, incoming.getName()));
            } else if (!incoming.hasType(PokemonType.STEEL)
                    && incoming.getStatus() == StatusCondition.NONE
                    && state.getTerrain() != Terrain.MISTY) {
                StatusCondition cond = hazards.getToxicSpikesLayers() >= 2 ? StatusCondition.BADLY_POISONED : StatusCondition.POISON;
                incoming.setStatus(cond);
                events.add(new BattleEvent.StatusApplied(side, activeSlot, cond));
                checkAndTriggerLumBerry(side, activeSlot, incoming, events);
            }
        }

        if (grounded && hazards.hasStickyWeb()) {
            int delta = incoming.getStages().applyDelta(StatType.SPE, -1);
            events.add(new BattleEvent.HazardChanged(side, HazardType.STICKY_WEB, 1, true, incoming.getName()));
            if (delta != 0) {
                events.add(new BattleEvent.StatChanged(side, activeSlot, StatType.SPE, delta, incoming.getStages().get(StatType.SPE)));
            }
        }
    }

    private void executeMove(
            BattleState state,
            ValidatedAction moveAct,
            List<BattleEvent> events
    ) {
        PlayerSide actorSide = moveAct.side();
        int actorSlot = moveAct.activeSlot();
        PokemonInstance attacker = moveAct.actor();
        ResolvedSlot resolved = moveAct.resolved();
        TurnAction.UseMove useMove = (TurnAction.UseMove) moveAct.action();

        if (attacker.isFainted() || !state.hasHealthyPokemon(actorSide.opposite())) {
            return;
        }

        if (resolved.recharging()) {
            attacker.setMustRecharge(false);
            events.add(new BattleEvent.ActionPrevented(actorSide, actorSlot, attacker.getName(), StatusCondition.NONE, "must recharge!"));
            return;
        }

        if (!canActThisTurn(state, actorSide, actorSlot, attacker, events)) {
            attacker.setChargingMoveIndex(null);
            attacker.setSemiInvulnerable(null);
            return;
        }

        Move move = resolved.move();
        if (!move.isProtect()) {
            attacker.setConsecutiveProtectCount(0);
        }

        boolean finishingCharge = attacker.getChargingMoveIndex() != null;
        if (!finishingCharge) {
            if (resolved.slot() != null) {
                resolved.slot().decrementPp();
            }
            if (!resolved.struggle() && (attacker.hasActiveItem("choice-band")
                    || attacker.hasActiveItem("choice-specs")
                    || attacker.hasActiveItem("choice-scarf"))
                    && attacker.getChoiceLockedMoveId() == null) {
                attacker.setChoiceLockedMoveId(move.id());
            }

            boolean sunSolarBeam = "solar-beam".equals(move.id()) && state.getWeather() == Weather.SUN;
            if (move.requiresCharge() && !sunSolarBeam) {
                attacker.setChargingMoveIndex(resolved.moveIndex());
                attacker.setSemiInvulnerable(move.semiInvulnerableState());
                events.add(new BattleEvent.MoveUsed(actorSide, actorSlot, attacker.getName(), move.name(), move.type()));
                events.add(new BattleEvent.VolatileStatusApplied(actorSide, actorSlot, attacker.getName(), "CHARGING"));
                return;
            }
        } else {
            attacker.setChargingMoveIndex(null);
            attacker.setSemiInvulnerable(null);
        }

        events.add(new BattleEvent.MoveUsed(actorSide, actorSlot, attacker.getName(), move.name(), move.type()));

        // Field, Protect, Hazard, and Recovery utility moves
        if (move.isProtect()) {
            int count = attacker.getConsecutiveProtectCount();
            int chanceDenominator = count <= 0 ? 1 : (int) Math.min(27, Math.pow(3, count));
            if (rng.nextInt(chanceDenominator) == 0) {
                attacker.setProtectedThisTurn(true);
                attacker.setConsecutiveProtectCount(count + 1);
                events.add(new BattleEvent.VolatileStatusApplied(actorSide, actorSlot, attacker.getName(), "PROTECTED"));
            } else {
                attacker.setConsecutiveProtectCount(0);
                events.add(new BattleEvent.MoveMissed(actorSide, actorSlot, attacker.getName()));
            }
            return;
        }

        if (move.setsWeather() != null) {
            state.setWeather(move.setsWeather(), 5);
            events.add(new BattleEvent.WeatherChanged(move.setsWeather(), 5, attacker.getName()));
            return;
        }

        if (move.setsTerrain() != null) {
            state.setTerrain(move.setsTerrain(), 5);
            events.add(new BattleEvent.TerrainChanged(move.setsTerrain(), 5, attacker.getName()));
            return;
        }

        if (move.setsHazard() != null) {
            PlayerSide targetSide = actorSide.opposite();
            int newLayers = state.getHazards(targetSide).addHazard(move.setsHazard());
            if (newLayers > 0) {
                events.add(new BattleEvent.HazardChanged(targetSide, move.setsHazard(), newLayers, true, attacker.getName()));
            } else {
                events.add(new BattleEvent.MoveMissed(actorSide, actorSlot, attacker.getName()));
            }
            return;
        }

        if (move.healPercent() > 0) {
            int healPct = move.healPercent();
            if ("synthesis".equals(move.id()) || "moonlight".equals(move.id())) {
                if (state.getWeather() == Weather.SUN) {
                    healPct = 67;
                } else if (state.getWeather() != Weather.NONE) {
                    healPct = 25;
                }
            }
            int healTarget = Math.max(1, (attacker.getMaxHp() * healPct + 50) / 100);
            int healed = attacker.heal(healTarget);
            if (healed > 0) {
                events.add(new BattleEvent.HpHealed(actorSide, actorSlot, attacker.getName(), healed, attacker.getCurrentHp(), attacker.getMaxHp(), "restored HP"));
            } else {
                events.add(new BattleEvent.MoveMissed(actorSide, actorSlot, attacker.getName()));
            }
            return;
        }

        if ("defog".equals(move.id())) {
            for (PlayerSide s : PlayerSide.values()) {
                if (state.getHazards(s).hasAny()) {
                    state.getHazards(s).clearAll();
                    events.add(new BattleEvent.HazardChanged(s, HazardType.STEALTH_ROCK, 0, false, attacker.getName()));
                }
            }
        }

        List<PokemonSlotRef> targets = resolveTargets(state, actorSide, actorSlot, move, useMove);
        if (targets.isEmpty()) {
            events.add(new BattleEvent.MoveMissed(actorSide, actorSlot, attacker.getName()));
            return;
        }

        boolean spread = targets.size() > 1;
        int totalDamageDealt = 0;
        boolean anyTargetHit = false;
        boolean ignoreDefenderAbility = attacker.hasAbility("mold-breaker");
        boolean sheerForceSuppressed = attacker.hasAbility("sheer-force") && move.hasSecondaryEffect();

        for (PokemonSlotRef targetRef : targets) {
            PokemonInstance defender = state.getActivePokemon(targetRef.side(), targetRef.activeSlot());
            if (defender == null || defender.isFainted()) {
                continue;
            }

            // Psychic Terrain blocks opponent priority moves against grounded defenders
            int effPrio = effectivePriority(state, attacker, move);
            if (state.getTerrain() == Terrain.PSYCHIC
                    && effPrio > 0
                    && targetRef.side() != actorSide
                    && defender.isGrounded(ignoreDefenderAbility)) {
                events.add(new BattleEvent.ActionPrevented(actorSide, actorSlot, attacker.getName(), StatusCondition.NONE, "is blocked by Psychic Terrain!"));
                continue;
            }

            // Protect blocks incoming opposing moves
            if (defender.isProtectedThisTurn() && targetRef.side() != actorSide) {
                events.add(new BattleEvent.ActionPrevented(targetRef.side(), targetRef.activeSlot(), defender.getName(), StatusCondition.NONE, "protected itself!"));
                continue;
            }

            // Ability / Item immunities
            if (handleImmunityOrAbsorption(actorSide, actorSlot, targetRef, defender, move, ignoreDefenderAbility, events)) {
                continue;
            }

            if (!hitsSemiInvulnerable(move, defender) || !checkAccuracy(attacker, defender, move)) {
                events.add(new BattleEvent.MoveMissed(actorSide, actorSlot, attacker.getName()));
                if (move.crashOnMiss() && !spread) {
                    applyCrashDamage(actorSide, actorSlot, attacker, events);
                }
                continue;
            }

            anyTargetHit = true;
            double lastEffectiveness = 1.0;

            if (move.category() != MoveCategory.STATUS) {
                int hits = rollHitCount(move);
                int powerOverride = semiInvulnerableBonusPower(move, defender);
                boolean allowTypeCalc = !resolved.struggle();

                for (int hit = 0; hit < hits; hit++) {
                    if (defender.isFainted()) {
                        break;
                    }
                    DamageCalculator.DamageResult result = damageCalculator.calculate(
                            attacker, defender, move, powerOverride, allowTypeCalc, spread,
                            state.getWeather(), state.getTerrain(), rng
                    );
                    lastEffectiveness = result.effectiveness();

                    if (result.effectiveness() == 0.0) {
                        events.add(new BattleEvent.DamageDealt(
                                targetRef.side(), targetRef.activeSlot(), 0,
                                defender.getCurrentHp(), defender.getMaxHp(), 0.0, false
                        ));
                        if (move.crashOnMiss() && !spread) {
                            applyCrashDamage(actorSide, actorSlot, attacker, events);
                        }
                        break;
                    }

                    int actualDamage = result.damage();
                    String survivalReason = null;
                    boolean survivedBySturdy = false;
                    boolean survivedBySash = false;

                    if (actualDamage >= defender.getCurrentHp() && defender.getCurrentHp() == defender.getMaxHp() && defender.getMaxHp() > 1) {
                        if (!ignoreDefenderAbility && defender.hasAbility("sturdy")) {
                            actualDamage = defender.getMaxHp() - 1;
                            survivedBySturdy = true;
                            survivalReason = "Sturdy";
                        } else if (defender.hasActiveItem("focus-sash")) {
                            actualDamage = defender.getMaxHp() - 1;
                            survivedBySash = true;
                            defender.consumeItem();
                            survivalReason = "Focus Sash";
                        }
                    }

                    totalDamageDealt += actualDamage;
                    defender.applyDamage(actualDamage);
                    events.add(new BattleEvent.DamageDealt(
                            targetRef.side(),
                            targetRef.activeSlot(),
                            actualDamage,
                            defender.getCurrentHp(),
                            defender.getMaxHp(),
                            result.effectiveness(),
                            result.critical()
                    ));

                    if (survivedBySturdy) {
                        events.add(new BattleEvent.AbilityTriggered(targetRef.side(), targetRef.activeSlot(), defender.getName(), survivalReason, "endured the lethal hit!"));
                    } else if (survivedBySash) {
                        events.add(new BattleEvent.ItemTriggered(targetRef.side(), targetRef.activeSlot(), defender.getName(), survivalReason, "hung on at 1 HP!"));
                    }

                    if (actualDamage > 0 && defender.hasActiveItem("air-balloon") && !defender.isAirBalloonPopped()) {
                        defender.popAirBalloon();
                        events.add(new BattleEvent.ItemTriggered(targetRef.side(), targetRef.activeSlot(), defender.getName(), "Air Balloon", "popped!"));
                    }

                    if (move.type() == PokemonType.FIRE && defender.getStatus() == StatusCondition.FREEZE && !defender.isFainted()) {
                        defender.setStatus(StatusCondition.NONE);
                        events.add(new BattleEvent.StatusCured(targetRef.side(), targetRef.activeSlot(), defender.getName(), StatusCondition.FREEZE));
                    }

                    if (!defender.isFainted()) {
                        checkAndTriggerSitrusBerry(targetRef.side(), targetRef.activeSlot(), defender, events);
                    }

                    // Contact triggers
                    if (move.makesContact() && actualDamage > 0 && !attacker.isFainted()) {
                        applyContactEffects(state, actorSide, actorSlot, attacker, targetRef, defender, ignoreDefenderAbility, events);
                    }

                    if (defender.isFainted()) {
                        events.add(new BattleEvent.PokemonFainted(targetRef.side(), targetRef.activeSlot(), defender.getName()));
                        break;
                    }
                }
            }

            if (lastEffectiveness > 0.0 && !move.statChanges().isEmpty()) {
                boolean applyMoveStatChanges = move.category() == MoveCategory.STATUS
                        || !sheerForceSuppressed
                        || move.statChanges().stream().allMatch(sc -> sc.target() == MoveTarget.SELF);
                if (applyMoveStatChanges) {
                    for (StatChangeEffect effect : move.statChanges()) {
                        if (sheerForceSuppressed && effect.target() == MoveTarget.OPPONENT) {
                            continue;
                        }
                        if (rollPercent(effect.chance())) {
                            applyStatChange(state, actorSide, actorSlot, targetRef, effect, events);
                        }
                    }
                }
            }

            if (lastEffectiveness > 0.0 && move.statusEffect() != null && !defender.isFainted() && !sheerForceSuppressed) {
                applySecondaryStatus(state, targetRef.side(), targetRef.activeSlot(), defender, move.statusEffect(), events);
            }

            if (lastEffectiveness > 0.0 && move.confusionChance() > 0 && !defender.isFainted() && !defender.isConfused() && !sheerForceSuppressed) {
                if (!(state.getTerrain() == Terrain.MISTY && defender.isGrounded(false)) && rollPercent(move.confusionChance())) {
                    defender.setConfusionTurns(rng.nextInt(4) + 2);
                    events.add(new BattleEvent.VolatileStatusApplied(targetRef.side(), targetRef.activeSlot(), defender.getName(), "CONFUSION"));
                    checkAndTriggerLumBerry(targetRef.side(), targetRef.activeSlot(), defender, events);
                }
            }

            if (lastEffectiveness > 0.0 && move.flinchChance() > 0 && !defender.isFainted() && !sheerForceSuppressed) {
                if (rollPercent(move.flinchChance())) {
                    defender.setFlinched(true);
                }
            }
        }

        if ("rapid-spin".equals(move.id()) && anyTargetHit && !attacker.isFainted()) {
            if (state.getHazards(actorSide).hasAny()) {
                state.getHazards(actorSide).clearAll();
                events.add(new BattleEvent.HazardChanged(actorSide, HazardType.STEALTH_ROCK, 0, false, attacker.getName()));
            }
        }

        if (totalDamageDealt > 0 && move.drainPercent() > 0 && !attacker.isFainted()) {
            int healAmount = Math.max(1, (totalDamageDealt * move.drainPercent() + 49) / 100);
            int healed = attacker.heal(healAmount);
            if (healed > 0) {
                events.add(new BattleEvent.HpHealed(
                        actorSide, actorSlot, attacker.getName(), healed,
                        attacker.getCurrentHp(), attacker.getMaxHp(), "drained energy"
                ));
            }
        }

        if (!attacker.isFainted()) {
            if (resolved.struggle()) {
                int struggleRecoil = Math.max(1, attacker.getMaxHp() / 4);
                applyRecoil(actorSide, actorSlot, attacker, struggleRecoil, "Struggle recoil", events);
            } else if (totalDamageDealt > 0 && move.recoilPercent() > 0) {
                int recoilDamage = Math.max(1, (int) Math.round(totalDamageDealt * move.recoilPercent() / 100.0));
                applyRecoil(actorSide, actorSlot, attacker, recoilDamage, "recoil", events);
            } else if (totalDamageDealt > 0 && attacker.hasActiveItem("life-orb") && !sheerForceSuppressed && !attacker.hasAbility("magic-guard")) {
                int lifeOrbRecoil = Math.max(1, attacker.getMaxHp() / 10);
                applyRecoil(actorSide, actorSlot, attacker, lifeOrbRecoil, "Life Orb recoil", events);
            }
        }

        if (anyTargetHit && move.requiresRecharge() && !attacker.isFainted()) {
            attacker.setMustRecharge(true);
        }
    }

    private boolean handleImmunityOrAbsorption(
            PlayerSide actorSide,
            int actorSlot,
            PokemonSlotRef targetRef,
            PokemonInstance defender,
            Move move,
            boolean ignoreDefenderAbility,
            List<BattleEvent> events
    ) {
        if (move.category() == MoveCategory.STATUS && !move.id().equals("thunder-wave")) {
            return false;
        }
        if (move.type() == PokemonType.GROUND && move.category() != MoveCategory.STATUS) {
            if (!ignoreDefenderAbility && defender.hasAbility("levitate")) {
                events.add(new BattleEvent.AbilityTriggered(targetRef.side(), targetRef.activeSlot(), defender.getName(), "Levitate", "makes it immune to Ground moves!"));
                return true;
            }
            if (defender.hasActiveItem("air-balloon") && !defender.isAirBalloonPopped()) {
                events.add(new BattleEvent.ItemTriggered(targetRef.side(), targetRef.activeSlot(), defender.getName(), "Air Balloon", "makes it immune to Ground moves!"));
                return true;
            }
        }
        if (ignoreDefenderAbility || targetRef.side() == actorSide) {
            return false;
        }
        if (move.type() == PokemonType.FIRE && defender.hasAbility("flash-fire")) {
            defender.setFlashFireBoosted(true);
            events.add(new BattleEvent.AbilityTriggered(targetRef.side(), targetRef.activeSlot(), defender.getName(), "Flash Fire", "absorbed Fire to power up!"));
            return true;
        }
        if (move.type() == PokemonType.WATER && defender.hasAbility("water-absorb")) {
            int healed = defender.heal(Math.max(1, defender.getMaxHp() / 4));
            events.add(new BattleEvent.AbilityTriggered(targetRef.side(), targetRef.activeSlot(), defender.getName(), "Water Absorb", "absorbed the Water attack!"));
            if (healed > 0) {
                events.add(new BattleEvent.HpHealed(targetRef.side(), targetRef.activeSlot(), defender.getName(), healed, defender.getCurrentHp(), defender.getMaxHp(), "Water Absorb"));
            }
            return true;
        }
        if (move.type() == PokemonType.ELECTRIC && defender.hasAbility("volt-absorb")) {
            int healed = defender.heal(Math.max(1, defender.getMaxHp() / 4));
            events.add(new BattleEvent.AbilityTriggered(targetRef.side(), targetRef.activeSlot(), defender.getName(), "Volt Absorb", "absorbed the Electric attack!"));
            if (healed > 0) {
                events.add(new BattleEvent.HpHealed(targetRef.side(), targetRef.activeSlot(), defender.getName(), healed, defender.getCurrentHp(), defender.getMaxHp(), "Volt Absorb"));
            }
            return true;
        }
        if (move.type() == PokemonType.ELECTRIC && defender.hasAbility("lightning-rod")) {
            events.add(new BattleEvent.AbilityTriggered(targetRef.side(), targetRef.activeSlot(), defender.getName(), "Lightning Rod", "drew in the Electric attack!"));
            int delta = defender.getStages().applyDelta(StatType.SPA, 1);
            if (delta != 0) {
                events.add(new BattleEvent.StatChanged(targetRef.side(), targetRef.activeSlot(), StatType.SPA, delta, defender.getStages().get(StatType.SPA)));
            }
            return true;
        }
        return false;
    }

    private void applyContactEffects(
            BattleState state,
            PlayerSide actorSide,
            int actorSlot,
            PokemonInstance attacker,
            PokemonSlotRef defenderRef,
            PokemonInstance defender,
            boolean ignoreDefenderAbility,
            List<BattleEvent> events
    ) {
        if (defender.hasActiveItem("rocky-helmet") && !attacker.hasAbility("magic-guard")) {
            int chip = Math.max(1, attacker.getMaxHp() / 6);
            events.add(new BattleEvent.ItemTriggered(defenderRef.side(), defenderRef.activeSlot(), defender.getName(), "Rocky Helmet", "hurt the attacker on contact!"));
            applyRecoil(actorSide, actorSlot, attacker, chip, "Rocky Helmet", events);
            if (attacker.isFainted()) return;
        }

        if (ignoreDefenderAbility) {
            return;
        }

        if ((defender.hasAbility("rough-skin") || defender.hasAbility("iron-barbs")) && !attacker.hasAbility("magic-guard")) {
            String abName = defender.hasAbility("rough-skin") ? "Rough Skin" : "Iron Barbs";
            int chip = Math.max(1, attacker.getMaxHp() / 8);
            events.add(new BattleEvent.AbilityTriggered(defenderRef.side(), defenderRef.activeSlot(), defender.getName(), abName, "hurt the attacker on contact!"));
            applyRecoil(actorSide, actorSlot, attacker, chip, abName, events);
            if (attacker.isFainted()) return;
        }

        if (defender.hasAbility("static") && attacker.getStatus() == StatusCondition.NONE && rollPercent(30)) {
            events.add(new BattleEvent.AbilityTriggered(defenderRef.side(), defenderRef.activeSlot(), defender.getName(), "Static", "triggered on contact!"));
            applySecondaryStatus(state, actorSide, actorSlot, attacker, new StatusEffect(StatusCondition.PARALYSIS, 100), events);
        } else if (defender.hasAbility("flame-body") && attacker.getStatus() == StatusCondition.NONE && rollPercent(30)) {
            events.add(new BattleEvent.AbilityTriggered(defenderRef.side(), defenderRef.activeSlot(), defender.getName(), "Flame Body", "triggered on contact!"));
            applySecondaryStatus(state, actorSide, actorSlot, attacker, new StatusEffect(StatusCondition.BURN, 100), events);
        } else if (defender.hasAbility("poison-point") && attacker.getStatus() == StatusCondition.NONE && rollPercent(30)) {
            events.add(new BattleEvent.AbilityTriggered(defenderRef.side(), defenderRef.activeSlot(), defender.getName(), "Poison Point", "triggered on contact!"));
            applySecondaryStatus(state, actorSide, actorSlot, attacker, new StatusEffect(StatusCondition.POISON, 100), events);
        }
    }

    private void checkAndTriggerSitrusBerry(PlayerSide side, int slot, PokemonInstance mon, List<BattleEvent> events) {
        if (!mon.isFainted() && mon.hasActiveItem("sitrus-berry") && mon.getCurrentHp() <= mon.getMaxHp() / 2) {
            mon.consumeItem();
            int healed = mon.heal(Math.max(1, mon.getMaxHp() / 4));
            events.add(new BattleEvent.ItemTriggered(side, slot, mon.getName(), "Sitrus Berry", "restored HP!"));
            if (healed > 0) {
                events.add(new BattleEvent.HpHealed(side, slot, mon.getName(), healed, mon.getCurrentHp(), mon.getMaxHp(), "Sitrus Berry"));
            }
        }
    }

    private void checkAndTriggerLumBerry(PlayerSide side, int slot, PokemonInstance mon, List<BattleEvent> events) {
        if (mon.isFainted() || !mon.hasActiveItem("lum-berry")) {
            return;
        }
        StatusCondition st = mon.getStatus();
        boolean confused = mon.isConfused();
        if (st == StatusCondition.NONE && !confused) {
            return;
        }
        mon.consumeItem();
        events.add(new BattleEvent.ItemTriggered(side, slot, mon.getName(), "Lum Berry", "cured its status condition!"));
        if (st != StatusCondition.NONE) {
            mon.setStatus(StatusCondition.NONE);
            events.add(new BattleEvent.StatusCured(side, slot, mon.getName(), st));
        }
        if (confused) {
            mon.setConfusionTurns(0);
            events.add(new BattleEvent.VolatileStatusCured(side, slot, mon.getName(), "CONFUSION"));
        }
    }

    private List<PokemonSlotRef> resolveTargets(
            BattleState state,
            PlayerSide actorSide,
            int actorSlot,
            Move move,
            TurnAction.UseMove useMove
    ) {
        PlayerSide foeSide = actorSide.opposite();
        return switch (move.targetScope()) {
            case SELF, FIELD -> List.of(new PokemonSlotRef(actorSide, actorSlot));
            case ALL_OPPONENTS, OPPONENT_SIDE -> state.getLivingActiveSlots(foeSide).stream()
                    .map(s -> new PokemonSlotRef(foeSide, s))
                    .toList();
            case ALL_OTHERS -> {
                List<PokemonSlotRef> all = new ArrayList<>();
                for (int s : state.getLivingActiveSlots(actorSide)) {
                    if (s != actorSlot) {
                        all.add(new PokemonSlotRef(actorSide, s));
                    }
                }
                for (int s : state.getLivingActiveSlots(foeSide)) {
                    all.add(new PokemonSlotRef(foeSide, s));
                }
                yield List.copyOf(all);
            }
            case SINGLE_OPPONENT -> {
                PlayerSide chosenSide = useMove.targetSide() == null ? foeSide : useMove.targetSide();
                int chosenSlot = useMove.targetSlot();
                PokemonInstance chosen = state.getActivePokemon(chosenSide, chosenSlot);
                if (chosen != null && !chosen.isFainted()) {
                    yield List.of(new PokemonSlotRef(chosenSide, chosenSlot));
                }
                List<Integer> livingFoes = state.getLivingActiveSlots(foeSide);
                if (!livingFoes.isEmpty()) {
                    yield List.of(new PokemonSlotRef(foeSide, livingFoes.get(0)));
                }
                yield List.of();
            }
        };
    }

    private boolean checkTeamWipe(BattleState state, List<BattleEvent> events) {
        boolean p1Alive = state.hasHealthyPokemon(PlayerSide.PLAYER_1);
        boolean p2Alive = state.hasHealthyPokemon(PlayerSide.PLAYER_2);
        if (p1Alive && p2Alive) {
            return false;
        }
        PlayerSide winner = p1Alive ? PlayerSide.PLAYER_1 : PlayerSide.PLAYER_2;
        state.setStatus(BattleStatus.FINISHED);
        state.setWinner(winner);
        events.add(new BattleEvent.BattleEnded(winner, winner == PlayerSide.PLAYER_1 ? "Team 2 has no usable Pokémon left!" : "Team 1 has no usable Pokémon left!"));
        return true;
    }

    private boolean hitsSemiInvulnerable(Move move, PokemonInstance defender) {
        String state = defender.getSemiInvulnerable();
        if (state == null) {
            return true;
        }
        if ("FLYING".equals(state)) {
            return "thunder".equals(move.id()) || "gust".equals(move.id());
        }
        if ("DIGGING".equals(state)) {
            return "earthquake".equals(move.id());
        }
        return false;
    }

    private int semiInvulnerableBonusPower(Move move, PokemonInstance defender) {
        String state = defender.getSemiInvulnerable();
        if ("FLYING".equals(state) && "gust".equals(move.id())) {
            return move.power() * 2;
        }
        if ("DIGGING".equals(state) && "earthquake".equals(move.id())) {
            return move.power() * 2;
        }
        return move.power();
    }

    private int rollHitCount(Move move) {
        if (move.minHits() == move.maxHits()) {
            return move.minHits();
        }
        if (move.minHits() == 2 && move.maxHits() == 5) {
            int roll = rng.nextInt(100);
            if (roll < 35) return 2;
            if (roll < 70) return 3;
            if (roll < 85) return 4;
            return 5;
        }
        return move.minHits() + rng.nextInt(move.maxHits() - move.minHits() + 1);
    }

    private boolean canActThisTurn(
            BattleState state,
            PlayerSide actorSide,
            int actorSlot,
            PokemonInstance attacker,
            List<BattleEvent> events
    ) {
        StatusCondition status = attacker.getStatus();
        if (status == StatusCondition.SLEEP) {
            if (attacker.getSleepTurns() > 0) {
                attacker.setSleepTurns(attacker.getSleepTurns() - 1);
                events.add(new BattleEvent.ActionPrevented(actorSide, actorSlot, attacker.getName(), status, "is fast asleep!"));
                return false;
            }
            attacker.setStatus(StatusCondition.NONE);
            events.add(new BattleEvent.StatusCured(actorSide, actorSlot, attacker.getName(), StatusCondition.SLEEP));
        } else if (status == StatusCondition.FREEZE) {
            if (rng.nextInt(5) == 0) {
                attacker.setStatus(StatusCondition.NONE);
                events.add(new BattleEvent.StatusCured(actorSide, actorSlot, attacker.getName(), StatusCondition.FREEZE));
            } else {
                events.add(new BattleEvent.ActionPrevented(actorSide, actorSlot, attacker.getName(), status, "is frozen solid!"));
                return false;
            }
        } else if (status == StatusCondition.PARALYSIS && rng.nextInt(4) == 0) {
            events.add(new BattleEvent.ActionPrevented(actorSide, actorSlot, attacker.getName(), status, "is paralyzed! It can't move!"));
            return false;
        }

        if (attacker.isFlinched()) {
            attacker.setFlinched(false);
            events.add(new BattleEvent.ActionPrevented(actorSide, actorSlot, attacker.getName(), StatusCondition.NONE, "flinched and couldn't move!"));
            return false;
        }

        if (attacker.isConfused()) {
            attacker.setConfusionTurns(attacker.getConfusionTurns() - 1);
            if (attacker.getConfusionTurns() == 0) {
                events.add(new BattleEvent.VolatileStatusCured(actorSide, actorSlot, attacker.getName(), "CONFUSION"));
            } else if (rng.nextInt(3) == 0) {
                int selfDamage = damageCalculator.calculateConfusionSelfDamage(attacker, rng);
                attacker.applyDamage(selfDamage);
                events.add(new BattleEvent.ActionPrevented(actorSide, actorSlot, attacker.getName(), StatusCondition.NONE, "hurt itself in its confusion!"));
                events.add(new BattleEvent.RecoilDamage(
                        actorSide, actorSlot, attacker.getName(), selfDamage,
                        attacker.getCurrentHp(), attacker.getMaxHp(), "confusion"
                ));
                if (attacker.isFainted()) {
                    events.add(new BattleEvent.PokemonFainted(actorSide, actorSlot, attacker.getName()));
                }
                return false;
            }
        }
        return true;
    }

    private void applyCrashDamage(
            PlayerSide actorSide,
            int actorSlot,
            PokemonInstance attacker,
            List<BattleEvent> events
    ) {
        int crash = Math.max(1, attacker.getMaxHp() / 2);
        applyRecoil(actorSide, actorSlot, attacker, crash, "kept going and crashed!", events);
    }

    private void applyRecoil(
            PlayerSide actorSide,
            int actorSlot,
            PokemonInstance attacker,
            int damage,
            String reason,
            List<BattleEvent> events
    ) {
        attacker.applyDamage(damage);
        events.add(new BattleEvent.RecoilDamage(
                actorSide, actorSlot, attacker.getName(), damage,
                attacker.getCurrentHp(), attacker.getMaxHp(), reason
        ));
        if (!attacker.isFainted()) {
            checkAndTriggerSitrusBerry(actorSide, actorSlot, attacker, events);
        }
        if (attacker.isFainted()) {
            events.add(new BattleEvent.PokemonFainted(actorSide, actorSlot, attacker.getName()));
        }
    }

    private boolean checkAccuracy(PokemonInstance attacker, PokemonInstance defender, Move move) {
        if (move.accuracy() == null) {
            return true;
        }
        int netStage = Math.max(-6, Math.min(6,
                attacker.getStages().get(StatType.ACCURACY) - defender.getStages().get(StatType.EVASION)));
        double effectiveAccuracy = move.accuracy() * StatCalculator.accuracyStageMultiplier(netStage);
        return rollPercent((int) Math.floor(effectiveAccuracy));
    }

    private boolean rollPercent(int chance) {
        if (chance >= 100) {
            return true;
        }
        if (chance <= 0) {
            return false;
        }
        return (rng.nextInt(100) + 1) <= chance;
    }

    private void applyStatChange(
            BattleState state,
            PlayerSide actorSide,
            int actorSlot,
            PokemonSlotRef targetRef,
            StatChangeEffect effect,
            List<BattleEvent> events
    ) {
        PlayerSide side = effect.target() == MoveTarget.SELF ? actorSide : targetRef.side();
        int slot = effect.target() == MoveTarget.SELF ? actorSlot : targetRef.activeSlot();
        PokemonInstance target = state.getActivePokemon(side, slot);
        if (target == null || target.isFainted()) {
            return;
        }
        int actualDelta = target.getStages().applyDelta(effect.stat(), effect.stages());
        if (actualDelta != 0) {
            events.add(new BattleEvent.StatChanged(
                    side,
                    slot,
                    effect.stat(),
                    actualDelta,
                    target.getStages().get(effect.stat())
            ));
        }
    }

    private void applySecondaryStatus(
            BattleState state,
            PlayerSide targetSide,
            int targetSlot,
            PokemonInstance defender,
            StatusEffect effect,
            List<BattleEvent> events
    ) {
        if (defender.getStatus() != StatusCondition.NONE) {
            return;
        }
        boolean grounded = defender.isGrounded(false);
        if (grounded && state.getTerrain() == Terrain.MISTY) {
            return;
        }
        if (grounded && state.getTerrain() == Terrain.ELECTRIC && effect.status() == StatusCondition.SLEEP) {
            return;
        }
        if (effect.status() == StatusCondition.BURN && defender.hasType(PokemonType.FIRE)) {
            return;
        }
        if ((effect.status() == StatusCondition.POISON || effect.status() == StatusCondition.BADLY_POISONED)
                && (defender.hasType(PokemonType.POISON) || defender.hasType(PokemonType.STEEL))) {
            return;
        }
        if (effect.status() == StatusCondition.PARALYSIS && defender.hasType(PokemonType.ELECTRIC)) {
            return;
        }
        if (effect.status() == StatusCondition.FREEZE && defender.hasType(PokemonType.ICE)) {
            return;
        }
        if (rollPercent(effect.chance())) {
            defender.setStatus(effect.status());
            if (effect.status() == StatusCondition.SLEEP) {
                defender.setSleepTurns(rng.nextInt(3) + 1);
            }
            events.add(new BattleEvent.StatusApplied(targetSide, targetSlot, effect.status()));
            checkAndTriggerLumBerry(targetSide, targetSlot, defender, events);
        }
    }

    private void applyEndOfTurnFieldEffects(BattleState state, List<BattleEvent> events) {
        if (state.getWeather() == Weather.SANDSTORM) {
            for (PlayerSide side : PlayerSide.values()) {
                for (int slot : state.getLivingActiveSlots(side)) {
                    PokemonInstance mon = state.getActivePokemon(side, slot);
                    if (mon == null || mon.isFainted()) continue;
                    boolean immune = mon.hasType(PokemonType.ROCK)
                            || mon.hasType(PokemonType.GROUND)
                            || mon.hasType(PokemonType.STEEL)
                            || mon.hasAbility("magic-guard")
                            || mon.hasAbility("sand-rush");
                    if (!immune) {
                        int chip = Math.max(1, mon.getMaxHp() / 16);
                        mon.applyDamage(chip);
                        events.add(new BattleEvent.RecoilDamage(side, slot, mon.getName(), chip, mon.getCurrentHp(), mon.getMaxHp(), "the sandstorm"));
                        checkAndTriggerSitrusBerry(side, slot, mon, events);
                        if (mon.isFainted()) {
                            events.add(new BattleEvent.PokemonFainted(side, slot, mon.getName()));
                        }
                    }
                }
            }
        }
        if (state.decrementWeather()) {
            events.add(new BattleEvent.WeatherChanged(Weather.NONE, 0, "The weather cleared"));
        }

        if (state.getTerrain() == Terrain.GRASSY) {
            for (PlayerSide side : PlayerSide.values()) {
                for (int slot : state.getLivingActiveSlots(side)) {
                    PokemonInstance mon = state.getActivePokemon(side, slot);
                    if (mon == null || mon.isFainted() || !mon.isGrounded(false)) continue;
                    int healed = mon.heal(Math.max(1, mon.getMaxHp() / 16));
                    if (healed > 0) {
                        events.add(new BattleEvent.HpHealed(side, slot, mon.getName(), healed, mon.getCurrentHp(), mon.getMaxHp(), "Grassy Terrain"));
                    }
                }
            }
        }
        if (state.decrementTerrain()) {
            events.add(new BattleEvent.TerrainChanged(Terrain.NONE, 0, "The terrain faded"));
        }
    }

    private void applyEndOfTurnPerPokemon(
            BattleState state,
            PlayerSide side,
            int activeSlot,
            List<BattleEvent> events
    ) {
        PokemonInstance pokemon = state.getActivePokemon(side, activeSlot);
        if (pokemon == null || pokemon.isFainted()) {
            return;
        }

        if (pokemon.hasActiveItem("leftovers") && pokemon.getCurrentHp() < pokemon.getMaxHp()) {
            int healed = pokemon.heal(Math.max(1, pokemon.getMaxHp() / 16));
            if (healed > 0) {
                events.add(new BattleEvent.ItemTriggered(side, activeSlot, pokemon.getName(), "Leftovers", "restored a little HP!"));
                events.add(new BattleEvent.HpHealed(side, activeSlot, pokemon.getName(), healed, pokemon.getCurrentHp(), pokemon.getMaxHp(), "Leftovers"));
            }
        }

        if (pokemon.getStatus() != StatusCondition.NONE && !pokemon.hasAbility("magic-guard")) {
            int damage = switch (pokemon.getStatus()) {
                case BURN -> Math.max(1, pokemon.getMaxHp() / 16);
                case POISON -> Math.max(1, pokemon.getMaxHp() / 8);
                case BADLY_POISONED -> {
                    int dmg = Math.max(1, (pokemon.getMaxHp() * pokemon.getToxicCounter()) / 16);
                    pokemon.incrementToxicCounter();
                    yield dmg;
                }
                case PARALYSIS, SLEEP, FREEZE, NONE -> 0;
            };

            if (damage > 0) {
                pokemon.applyDamage(damage);
                events.add(new BattleEvent.StatusDamage(
                        side,
                        activeSlot,
                        pokemon.getStatus(),
                        damage,
                        pokemon.getCurrentHp(),
                        pokemon.getMaxHp()
                ));
                checkAndTriggerSitrusBerry(side, activeSlot, pokemon, events);
                if (pokemon.isFainted()) {
                    events.add(new BattleEvent.PokemonFainted(side, activeSlot, pokemon.getName()));
                    return;
                }
            }
        }

        if (pokemon.hasAbility("speed-boost")) {
            int delta = pokemon.getStages().applyDelta(StatType.SPE, 1);
            if (delta != 0) {
                events.add(new BattleEvent.AbilityTriggered(side, activeSlot, pokemon.getName(), "Speed Boost", "raised its Speed!"));
                events.add(new BattleEvent.StatChanged(side, activeSlot, StatType.SPE, delta, pokemon.getStages().get(StatType.SPE)));
            }
        }
    }

    private record ValidatedAction(
            PlayerSide side,
            int activeSlot,
            PokemonInstance actor,
            TurnAction action,
            ResolvedSlot resolved
    ) {
    }

    private record ResolvedSlot(MoveSlot slot, Move move, int moveIndex, boolean struggle, boolean recharging) {
    }
}
