package com.pokesim.ai;

import com.pokesim.engine.calc.TypeChart;
import com.pokesim.engine.model.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

@Component
public class AiMoveSelector {
    private final RandomGenerator rng;

    public AiMoveSelector() {
        this(new Random());
    }

    public AiMoveSelector(RandomGenerator rng) {
        this.rng = rng;
    }

    public TurnAction.UseMove selectMove(PokemonInstance aiPokemon, PokemonInstance playerPokemon) {
        return selectMoveForSlot(aiPokemon, 0, List.of(new TargetCandidate(PlayerSide.PLAYER_1, 0, playerPokemon)), List.of());
    }

    public List<TurnAction> selectActions(BattleState state, PlayerSide aiSide) {
        PlayerSide foeSide = aiSide.opposite();
        List<TargetCandidate> foes = state.getLivingActiveSlots(foeSide).stream()
                .map(slot -> new TargetCandidate(foeSide, slot, state.getActivePokemon(foeSide, slot)))
                .toList();

        List<TurnAction> actions = new ArrayList<>();
        for (int mySlot : state.getLivingActiveSlots(aiSide)) {
            PokemonInstance aiPokemon = state.getActivePokemon(aiSide, mySlot);
            List<PokemonInstance> allies = state.getLivingActiveSlots(aiSide).stream()
                    .filter(s -> s != mySlot)
                    .map(s -> state.getActivePokemon(aiSide, s))
                    .toList();
            actions.add(selectMoveForSlot(aiPokemon, mySlot, foes, allies));
        }
        return List.copyOf(actions);
    }

    public List<ForcedSwitchChoice> selectForcedSwitches(BattleState state, PlayerSide aiSide) {
        List<Integer> emptySlots = state.getEmptyOrFaintedSlots(aiSide);
        List<Integer> bench = state.getAvailableBenchIndices(aiSide);
        List<ForcedSwitchChoice> choices = new ArrayList<>();
        int count = Math.min(emptySlots.size(), bench.size());
        for (int i = 0; i < count; i++) {
            choices.add(new ForcedSwitchChoice(emptySlots.get(i), bench.get(i)));
        }
        return List.copyOf(choices);
    }

    private TurnAction.UseMove selectMoveForSlot(
            PokemonInstance aiPokemon,
            int activeSlot,
            List<TargetCandidate> foes,
            List<PokemonInstance> allies
    ) {
        if (aiPokemon.isMustRecharge()) {
            return new TurnAction.UseMove(activeSlot, 0, foes.isEmpty() ? PlayerSide.PLAYER_1 : foes.get(0).side(), foes.isEmpty() ? 0 : foes.get(0).slot());
        }
        if (aiPokemon.getChargingMoveIndex() != null) {
            int idx = aiPokemon.getChargingMoveIndex();
            TargetCandidate target = foes.isEmpty() ? null : foes.get(0);
            return new TurnAction.UseMove(activeSlot, idx, target != null ? target.side() : PlayerSide.PLAYER_1, target != null ? target.slot() : 0);
        }

        List<MoveSlot> moves = aiPokemon.getMoves();
        int bestMoveIdx = 0;
        TargetCandidate bestTarget = foes.isEmpty() ? null : foes.get(0);
        double bestScore = Double.NEGATIVE_INFINITY;

        boolean assaultVest = aiPokemon.hasActiveItem("assault-vest");
        String lockedMoveId = aiPokemon.getChoiceLockedMoveId();

        for (int i = 0; i < moves.size(); i++) {
            MoveSlot slot = moves.get(i);
            if (!slot.hasPp()) {
                continue;
            }
            Move move = slot.getMove();
            if (assaultVest && move.category() == MoveCategory.STATUS) {
                continue;
            }
            if (lockedMoveId != null && !lockedMoveId.equals(move.id())) {
                continue;
            }
            if (foes.isEmpty()) {
                return new TurnAction.UseMove(activeSlot, i, PlayerSide.PLAYER_1, 0);
            }

            if (move.targetScope() == MoveTargetScope.ALL_OPPONENTS || move.targetScope() == MoveTargetScope.ALL_OTHERS) {
                double totalScore = 0;
                for (TargetCandidate foe : foes) {
                    totalScore += scoreMove(aiPokemon, foe.pokemon(), move);
                }
                if (move.targetScope() == MoveTargetScope.ALL_OTHERS) {
                    for (PokemonInstance ally : allies) {
                        double allyEff = TypeChart.multiplier(move.type(), ally.getTypes());
                        totalScore -= allyEff * 40.0;
                    }
                }
                totalScore += rng.nextDouble(0.0, 2.5);
                if (totalScore > bestScore) {
                    bestScore = totalScore;
                    bestMoveIdx = i;
                    bestTarget = foes.get(0);
                }
            } else {
                for (TargetCandidate foe : foes) {
                    double score = scoreMove(aiPokemon, foe.pokemon(), move) + rng.nextDouble(0.0, 2.5);
                    if (score > bestScore) {
                        bestScore = score;
                        bestMoveIdx = i;
                        bestTarget = foe;
                    }
                }
            }
        }

        return new TurnAction.UseMove(
                activeSlot,
                bestMoveIdx,
                bestTarget != null ? bestTarget.side() : PlayerSide.PLAYER_1,
                bestTarget != null ? bestTarget.slot() : 0
        );
    }

    private double scoreMove(PokemonInstance ai, PokemonInstance player, Move move) {
        if (move.category() != MoveCategory.STATUS) {
            double stab = ai.hasType(move.type()) ? 1.5 : 1.0;
            double eff = TypeChart.multiplier(move.type(), player.getTypes());
            double accuracyFactor = move.accuracy() == null ? 1.0 : move.accuracy() / 100.0;
            double avgHits = (move.minHits() + move.maxHits()) / 2.0;
            double base = move.power() * avgHits * stab * eff * accuracyFactor;
            if (move.requiresCharge() || move.requiresRecharge()) {
                base *= 0.65;
            }
            if (move.statusEffect() != null && player.getStatus() == StatusCondition.NONE) {
                base += 4.0;
            }
            return base;
        }

        if (move.statusEffect() != null) {
            StatusCondition targetStatus = move.statusEffect().status();
            if (player.getStatus() != StatusCondition.NONE) {
                return -10.0;
            }
            if ((targetStatus == StatusCondition.POISON || targetStatus == StatusCondition.BADLY_POISONED)
                    && (player.hasType(PokemonType.POISON) || player.hasType(PokemonType.STEEL))) {
                return -10.0;
            }
            if (targetStatus == StatusCondition.BURN && player.hasType(PokemonType.FIRE)) {
                return -10.0;
            }
            if (targetStatus == StatusCondition.PARALYSIS && player.hasType(PokemonType.ELECTRIC)) {
                return -10.0;
            }
            if (targetStatus == StatusCondition.FREEZE && player.hasType(PokemonType.ICE)) {
                return -10.0;
            }
            return 32.0;
        }

        if (move.confusionChance() > 0) {
            return player.isConfused() ? -8.0 : 26.0;
        }

        if (!move.statChanges().isEmpty()) {
            StatChangeEffect eff = move.statChanges().get(0);
            PokemonInstance target = eff.target() == MoveTarget.SELF ? ai : player;
            int currentStage = target.getStages().get(eff.stat());
            if ((eff.stages() > 0 && currentStage >= 3) || (eff.stages() < 0 && currentStage <= -3)) {
                return -5.0;
            }
            return 18.0;
        }

        return 5.0;
    }

    private record TargetCandidate(PlayerSide side, int slot, PokemonInstance pokemon) {
    }
}
