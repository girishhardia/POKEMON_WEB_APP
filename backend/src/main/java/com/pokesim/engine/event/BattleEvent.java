package com.pokesim.engine.event;

import com.pokesim.engine.model.*;

public sealed interface BattleEvent permits
        BattleEvent.TurnStarted,
        BattleEvent.PokemonSwitchedOut,
        BattleEvent.PokemonSwitchedIn,
        BattleEvent.MoveUsed,
        BattleEvent.MoveMissed,
        BattleEvent.ActionPrevented,
        BattleEvent.DamageDealt,
        BattleEvent.HpHealed,
        BattleEvent.RecoilDamage,
        BattleEvent.StatChanged,
        BattleEvent.StatusApplied,
        BattleEvent.StatusCured,
        BattleEvent.VolatileStatusApplied,
        BattleEvent.VolatileStatusCured,
        BattleEvent.StatusDamage,
        BattleEvent.PokemonFainted,
        BattleEvent.BattleEnded,
        BattleEvent.WeatherChanged,
        BattleEvent.TerrainChanged,
        BattleEvent.HazardChanged,
        BattleEvent.AbilityTriggered,
        BattleEvent.ItemTriggered {

    record TurnStarted(int turnNumber) implements BattleEvent {
    }

    record PokemonSwitchedOut(PlayerSide actorSide, int actorSlot, String pokemonName) implements BattleEvent {
    }

    record PokemonSwitchedIn(PlayerSide actorSide, int actorSlot, int teamIndex, String pokemonName) implements BattleEvent {
    }

    record MoveUsed(PlayerSide actorSide, int actorSlot, String pokemonName, String moveName, PokemonType moveType) implements BattleEvent {
        public MoveUsed(PlayerSide actorSide, String pokemonName, String moveName, PokemonType moveType) {
            this(actorSide, 0, pokemonName, moveName, moveType);
        }
    }

    record MoveMissed(PlayerSide actorSide, int actorSlot, String pokemonName) implements BattleEvent {
        public MoveMissed(PlayerSide actorSide, String pokemonName) {
            this(actorSide, 0, pokemonName);
        }
    }

    record ActionPrevented(PlayerSide actorSide, int actorSlot, String pokemonName, StatusCondition status, String reason) implements BattleEvent {
        public ActionPrevented(PlayerSide actorSide, String pokemonName, StatusCondition status, String reason) {
            this(actorSide, 0, pokemonName, status, reason);
        }
    }

    record DamageDealt(
            PlayerSide targetSide,
            int targetSlot,
            int damage,
            int remainingHp,
            int maxHp,
            double effectiveness,
            boolean critical
    ) implements BattleEvent {
        public DamageDealt(PlayerSide targetSide, int damage, int remainingHp, int maxHp, double effectiveness, boolean critical) {
            this(targetSide, 0, damage, remainingHp, maxHp, effectiveness, critical);
        }
    }

    record HpHealed(
            PlayerSide targetSide,
            int targetSlot,
            String pokemonName,
            int amount,
            int remainingHp,
            int maxHp,
            String reason
    ) implements BattleEvent {
    }

    record RecoilDamage(
            PlayerSide targetSide,
            int targetSlot,
            String pokemonName,
            int damage,
            int remainingHp,
            int maxHp,
            String reason
    ) implements BattleEvent {
    }

    record StatChanged(PlayerSide targetSide, int targetSlot, StatType stat, int stagesDelta, int newStage) implements BattleEvent {
        public StatChanged(PlayerSide targetSide, StatType stat, int stagesDelta, int newStage) {
            this(targetSide, 0, stat, stagesDelta, newStage);
        }
    }

    record StatusApplied(PlayerSide targetSide, int targetSlot, StatusCondition status) implements BattleEvent {
        public StatusApplied(PlayerSide targetSide, StatusCondition status) {
            this(targetSide, 0, status);
        }
    }

    record StatusCured(PlayerSide targetSide, int targetSlot, String pokemonName, StatusCondition status) implements BattleEvent {
    }

    record VolatileStatusApplied(PlayerSide targetSide, int targetSlot, String pokemonName, String volatileStatus) implements BattleEvent {
    }

    record VolatileStatusCured(PlayerSide targetSide, int targetSlot, String pokemonName, String volatileStatus) implements BattleEvent {
    }

    record StatusDamage(
            PlayerSide targetSide,
            int targetSlot,
            StatusCondition status,
            int damage,
            int remainingHp,
            int maxHp
    ) implements BattleEvent {
        public StatusDamage(PlayerSide targetSide, StatusCondition status, int damage, int remainingHp, int maxHp) {
            this(targetSide, 0, status, damage, remainingHp, maxHp);
        }
    }

    record PokemonFainted(PlayerSide targetSide, int targetSlot, String pokemonName) implements BattleEvent {
        public PokemonFainted(PlayerSide targetSide, String pokemonName) {
            this(targetSide, 0, pokemonName);
        }
    }

    record BattleEnded(PlayerSide winnerSide, String reason) implements BattleEvent {
    }

    record WeatherChanged(Weather weather, int turns, String sourceName) implements BattleEvent {
    }

    record TerrainChanged(Terrain terrain, int turns, String sourceName) implements BattleEvent {
    }

    record HazardChanged(PlayerSide targetSide, HazardType hazard, int layers, boolean added, String sourceName) implements BattleEvent {
    }

    record AbilityTriggered(PlayerSide side, int slot, String pokemonName, String abilityName, String detail) implements BattleEvent {
    }

    record ItemTriggered(PlayerSide side, int slot, String pokemonName, String itemName, String detail) implements BattleEvent {
    }
}
