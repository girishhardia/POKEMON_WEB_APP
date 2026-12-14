package com.pokesim.engine;

import com.pokesim.engine.calc.DamageCalculator;
import com.pokesim.engine.calc.StatCalculator;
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
                state.getActivePokemon(side, slot).setFlinched(false);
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
                .sorted((a, b) -> compareBySpeedDesc(a.actor(), b.actor()))
                .toList();

        for (ValidatedAction sw : switches) {
            TurnAction.SwitchPokemon switchAction = (TurnAction.SwitchPokemon) sw.action();
            executeSwitch(state, sw.side(), sw.activeSlot(), switchAction.teamIndex(), events);
        }

        // Phase 2: Moves sorted by priority then effective speed
        List<ValidatedAction> moves = allActions.stream()
                .filter(a -> a.action() instanceof TurnAction.UseMove)
                .sorted(this::compareMoveActors)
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

        // Phase 3: End-of-turn status effects
        for (PlayerSide side : PlayerSide.values()) {
            for (int slot : state.getLivingActiveSlots(side)) {
                applyEndOfTurnStatus(state, side, slot, events);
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

        boolean anyPpLeft = pokemon.getMoves().stream().anyMatch(MoveSlot::hasPp);
        if (!anyPpLeft) {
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
        return new ResolvedSlot(slot, slot.getMove(), moveIndex, false, false);
    }

    private int compareMoveActors(ValidatedAction a, ValidatedAction b) {
        int prioA = a.resolved().move().priority();
        int prioB = b.resolved().move().priority();
        if (prioA != prioB) {
            return Integer.compare(prioB, prioA);
        }
        return compareBySpeedDesc(a.actor(), b.actor());
    }

    private int compareBySpeedDesc(PokemonInstance a, PokemonInstance b) {
        int speA = effectiveSpeed(a);
        int speB = effectiveSpeed(b);
        if (speA != speB) {
            return Integer.compare(speB, speA);
        }
        return rng.nextBoolean() ? -1 : 1;
    }

    private int effectiveSpeed(PokemonInstance pokemon) {
        int stage = pokemon.getStages().get(StatType.SPE);
        double speed = pokemon.getStats().spe() * StatCalculator.stageMultiplier(stage);
        if (pokemon.getStatus() == StatusCondition.PARALYSIS) {
            speed *= 0.5;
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
            outgoing.clearVolatilesOnSwitchOut();
            events.add(new BattleEvent.PokemonSwitchedOut(side, activeSlot, outgoing.getName()));
        }
        PokemonInstance incoming = state.getTeam(side).get(benchTeamIndex);
        state.setActiveTeamIndex(side, activeSlot, benchTeamIndex);
        events.add(new BattleEvent.PokemonSwitchedIn(side, activeSlot, benchTeamIndex, incoming.getName()));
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
        boolean finishingCharge = attacker.getChargingMoveIndex() != null;

        if (!finishingCharge) {
            if (resolved.slot() != null) {
                resolved.slot().decrementPp();
            }
            if (move.requiresCharge()) {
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

        List<PokemonSlotRef> targets = resolveTargets(state, actorSide, actorSlot, move, useMove);
        if (targets.isEmpty()) {
            events.add(new BattleEvent.MoveMissed(actorSide, actorSlot, attacker.getName()));
            return;
        }

        boolean spread = targets.size() > 1;
        int totalDamageDealt = 0;
        boolean anyTargetHit = false;

        for (PokemonSlotRef targetRef : targets) {
            PokemonInstance defender = state.getActivePokemon(targetRef.side(), targetRef.activeSlot());
            if (defender == null || defender.isFainted()) {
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
            int damageToThisTarget = 0;

            if (move.category() != MoveCategory.STATUS) {
                int hits = rollHitCount(move);
                int powerOverride = semiInvulnerableBonusPower(move, defender);
                boolean allowTypeCalc = !resolved.struggle();

                for (int hit = 0; hit < hits; hit++) {
                    if (defender.isFainted()) {
                        break;
                    }
                    DamageCalculator.DamageResult result = damageCalculator.calculate(
                            attacker, defender, move, powerOverride, allowTypeCalc, spread, rng
                    );
                    lastEffectiveness = result.effectiveness();
                    damageToThisTarget += result.damage();
                    totalDamageDealt += result.damage();
                    defender.applyDamage(result.damage());
                    events.add(new BattleEvent.DamageDealt(
                            targetRef.side(),
                            targetRef.activeSlot(),
                            result.damage(),
                            defender.getCurrentHp(),
                            defender.getMaxHp(),
                            result.effectiveness(),
                            result.critical()
                    ));

                    if (result.effectiveness() == 0.0 && move.crashOnMiss() && !spread) {
                        applyCrashDamage(actorSide, actorSlot, attacker, events);
                        break;
                    }

                    if (move.type() == PokemonType.FIRE && defender.getStatus() == StatusCondition.FREEZE && !defender.isFainted()) {
                        defender.setStatus(StatusCondition.NONE);
                        events.add(new BattleEvent.StatusCured(targetRef.side(), targetRef.activeSlot(), defender.getName(), StatusCondition.FREEZE));
                    }

                    if (defender.isFainted()) {
                        events.add(new BattleEvent.PokemonFainted(targetRef.side(), targetRef.activeSlot(), defender.getName()));
                        break;
                    }
                }
            }

            if (lastEffectiveness > 0.0 && !move.statChanges().isEmpty()) {
                for (StatChangeEffect effect : move.statChanges()) {
                    if (rollPercent(effect.chance())) {
                        applyStatChange(state, actorSide, actorSlot, targetRef, effect, events);
                    }
                }
            }

            if (lastEffectiveness > 0.0 && move.statusEffect() != null && !defender.isFainted()) {
                applySecondaryStatus(targetRef.side(), targetRef.activeSlot(), defender, move.statusEffect(), events);
            }

            if (lastEffectiveness > 0.0 && move.confusionChance() > 0 && !defender.isFainted() && !defender.isConfused()) {
                if (rollPercent(move.confusionChance())) {
                    defender.setConfusionTurns(rng.nextInt(4) + 2);
                    events.add(new BattleEvent.VolatileStatusApplied(targetRef.side(), targetRef.activeSlot(), defender.getName(), "CONFUSION"));
                }
            }

            if (lastEffectiveness > 0.0 && move.flinchChance() > 0 && !defender.isFainted()) {
                if (rollPercent(move.flinchChance())) {
                    defender.setFlinched(true);
                }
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
            }
        }

        if (anyTargetHit && move.requiresRecharge() && !attacker.isFainted()) {
            attacker.setMustRecharge(true);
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
            case SELF -> List.of(new PokemonSlotRef(actorSide, actorSlot));
            case ALL_OPPONENTS -> state.getLivingActiveSlots(foeSide).stream()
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
                // Official Doubles KO redirection to another living opponent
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
            PlayerSide targetSide,
            int targetSlot,
            PokemonInstance defender,
            StatusEffect effect,
            List<BattleEvent> events
    ) {
        if (defender.getStatus() != StatusCondition.NONE) {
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
        }
    }

    private void applyEndOfTurnStatus(
            BattleState state,
            PlayerSide side,
            int activeSlot,
            List<BattleEvent> events
    ) {
        PokemonInstance pokemon = state.getActivePokemon(side, activeSlot);
        if (pokemon == null || pokemon.isFainted() || pokemon.getStatus() == StatusCondition.NONE) {
            return;
        }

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
            if (pokemon.isFainted()) {
                events.add(new BattleEvent.PokemonFainted(side, activeSlot, pokemon.getName()));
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
