package com.pokesim.api.dto;

import com.pokesim.battle.BattleSession;
import com.pokesim.catalog.CatalogService;
import com.pokesim.engine.event.BattleEvent;
import com.pokesim.engine.model.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class BattleDtoMapper {

    private final CatalogService catalogService;

    public BattleDtoMapper(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    public BattleStateDTO toBattleStateDTO(BattleSession session) {
        BattleState state = session.getState();
        List<PokemonStateDTO> p1Team = toTeamDTO(state.getTeam(PlayerSide.PLAYER_1));
        List<PokemonStateDTO> p2Team = toTeamDTO(state.getTeam(PlayerSide.PLAYER_2));
        List<Integer> p1Indices = Arrays.asList(state.getActiveIndices(PlayerSide.PLAYER_1));
        List<Integer> p2Indices = Arrays.asList(state.getActiveIndices(PlayerSide.PLAYER_2));

        PokemonStateDTO lead1 = p1Team.isEmpty() || p1Indices.get(0) == null ? null : p1Team.get(p1Indices.get(0));
        PokemonStateDTO lead2 = p2Team.isEmpty() || p2Indices.get(0) == null ? null : p2Team.get(p2Indices.get(0));

        return new BattleStateDTO(
                session.getBattleId(),
                session.getRoomCode(),
                session.getMode(),
                state.getFormat(),
                state.getStatus(),
                state.getTurnNumber(),
                state.getWinner(),
                session.getPendingActions(PlayerSide.PLAYER_1) != null || session.getPendingForcedSwitches(PlayerSide.PLAYER_1) != null,
                session.getPendingActions(PlayerSide.PLAYER_2) != null || session.getPendingForcedSwitches(PlayerSide.PLAYER_2) != null,
                state.needsForcedSwitch(PlayerSide.PLAYER_1),
                state.needsForcedSwitch(PlayerSide.PLAYER_2),
                state.getWeather(),
                state.getWeatherTurns(),
                state.getTerrain(),
                state.getTerrainTurns(),
                SideHazardsDTO.from(state.getHazards(PlayerSide.PLAYER_1)),
                SideHazardsDTO.from(state.getHazards(PlayerSide.PLAYER_2)),
                p1Indices,
                p2Indices,
                p1Team,
                p2Team,
                lead1,
                lead2
        );
    }

    private List<PokemonStateDTO> toTeamDTO(List<PokemonInstance> team) {
        List<PokemonStateDTO> result = new ArrayList<>(team.size());
        for (int i = 0; i < team.size(); i++) {
            result.add(toPokemonDTO(i, team.get(i)));
        }
        return List.copyOf(result);
    }

    public PokemonStateDTO toPokemonDTO(int teamIndex, PokemonInstance pokemon) {
        if (pokemon == null) {
            return null;
        }
        SpriteSet sprites = catalogService.getSpeciesOrThrow(pokemon.getSpeciesId()).sprites();
        List<MoveSlotDTO> moves = pokemon.getMoves().stream()
                .map(this::toMoveSlotDTO)
                .toList();
        return new PokemonStateDTO(
                teamIndex,
                pokemon.getSpeciesId(),
                pokemon.getName(),
                pokemon.getLevel(),
                pokemon.getTypes(),
                pokemon.getCurrentHp(),
                pokemon.getMaxHp(),
                pokemon.isFainted(),
                pokemon.getStatus(),
                pokemon.isConfused(),
                pokemon.isMustRecharge(),
                pokemon.getChargingMoveIndex(),
                pokemon.getAbilityId(),
                pokemon.getItemId(),
                pokemon.isItemConsumed(),
                pokemon.getNature() != null ? pokemon.getNature().name() : "HARDY",
                pokemon.getStages().asMap(),
                sprites,
                moves
        );
    }

    private MoveSlotDTO toMoveSlotDTO(MoveSlot slot) {
        Move move = slot.getMove();
        return new MoveSlotDTO(
                move.id(),
                move.name(),
                move.type(),
                move.category(),
                move.power(),
                move.accuracy(),
                slot.getCurrentPp(),
                slot.getMaxPp(),
                move.priority(),
                move.targetScope(),
                move.description()
        );
    }

    public BattleEventDTO toEventDTO(BattleEvent event) {
        if (event instanceof BattleEvent.TurnStarted e) {
            return new BattleEventDTO("TURN_STARTED", e.turnNumber(), null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        if (event instanceof BattleEvent.PokemonSwitchedOut e) {
            return new BattleEventDTO("POKEMON_SWITCHED_OUT", null, e.actorSide(), e.actorSlot(), null, null, null, e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        if (event instanceof BattleEvent.PokemonSwitchedIn e) {
            return new BattleEventDTO("POKEMON_SWITCHED_IN", null, e.actorSide(), e.actorSlot(), null, null, e.teamIndex(), e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        if (event instanceof BattleEvent.MoveUsed e) {
            return new BattleEventDTO("MOVE_USED", null, e.actorSide(), e.actorSlot(), null, null, null, e.pokemonName(), e.moveName(), e.moveType(), null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        if (event instanceof BattleEvent.MoveMissed e) {
            return new BattleEventDTO("MOVE_MISSED", null, e.actorSide(), e.actorSlot(), null, null, null, e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        if (event instanceof BattleEvent.ActionPrevented e) {
            return new BattleEventDTO("ACTION_PREVENTED", null, e.actorSide(), e.actorSlot(), null, null, null, e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, e.status(), null, null, e.reason());
        }
        if (event instanceof BattleEvent.DamageDealt e) {
            return new BattleEventDTO("DAMAGE_DEALT", null, null, null, e.targetSide(), e.targetSlot(), null, null, null, null, e.damage(), null, e.remainingHp(), e.maxHp(), e.effectiveness(), e.critical(), null, null, null, null, null, null, null);
        }
        if (event instanceof BattleEvent.HpHealed e) {
            return new BattleEventDTO("HP_HEALED", null, null, null, e.targetSide(), e.targetSlot(), null, e.pokemonName(), null, null, null, e.amount(), e.remainingHp(), e.maxHp(), null, null, null, null, null, null, null, null, e.reason());
        }
        if (event instanceof BattleEvent.RecoilDamage e) {
            return new BattleEventDTO("RECOIL_DAMAGE", null, null, null, e.targetSide(), e.targetSlot(), null, e.pokemonName(), null, null, e.damage(), null, e.remainingHp(), e.maxHp(), null, null, null, null, null, null, null, null, e.reason());
        }
        if (event instanceof BattleEvent.StatChanged e) {
            return new BattleEventDTO("STAT_CHANGED", null, null, null, e.targetSide(), e.targetSlot(), null, null, null, null, null, null, null, null, null, null, e.stat(), e.stagesDelta(), e.newStage(), null, null, null, null);
        }
        if (event instanceof BattleEvent.StatusApplied e) {
            return new BattleEventDTO("STATUS_APPLIED", null, null, null, e.targetSide(), e.targetSlot(), null, null, null, null, null, null, null, null, null, null, null, null, null, e.status(), null, null, null);
        }
        if (event instanceof BattleEvent.StatusCured e) {
            return new BattleEventDTO("STATUS_CURED", null, null, null, e.targetSide(), e.targetSlot(), null, e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, e.status(), null, null, null);
        }
        if (event instanceof BattleEvent.VolatileStatusApplied e) {
            return new BattleEventDTO("VOLATILE_APPLIED", null, null, null, e.targetSide(), e.targetSlot(), null, e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, null, e.volatileStatus(), null, null);
        }
        if (event instanceof BattleEvent.VolatileStatusCured e) {
            return new BattleEventDTO("VOLATILE_CURED", null, null, null, e.targetSide(), e.targetSlot(), null, e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, null, e.volatileStatus(), null, null);
        }
        if (event instanceof BattleEvent.StatusDamage e) {
            return new BattleEventDTO("STATUS_DAMAGE", null, null, null, e.targetSide(), e.targetSlot(), null, null, null, null, e.damage(), null, e.remainingHp(), e.maxHp(), null, null, null, null, null, e.status(), null, null, null);
        }
        if (event instanceof BattleEvent.PokemonFainted e) {
            return new BattleEventDTO("POKEMON_FAINTED", null, null, null, e.targetSide(), e.targetSlot(), null, e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
        if (event instanceof BattleEvent.BattleEnded e) {
            return new BattleEventDTO("BATTLE_ENDED", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, e.winnerSide(), e.reason());
        }
        if (event instanceof BattleEvent.WeatherChanged e) {
            return new BattleEventDTO("WEATHER_CHANGED", null, null, null, null, null, null, null, null, null, null, e.turns(), null, null, null, null, null, null, null, null, null, null, e.sourceName(), e.weather(), null, null, null, null, null, null, null);
        }
        if (event instanceof BattleEvent.TerrainChanged e) {
            return new BattleEventDTO("TERRAIN_CHANGED", null, null, null, null, null, null, null, null, null, null, e.turns(), null, null, null, null, null, null, null, null, null, null, e.sourceName(), null, e.terrain(), null, null, null, null, null, null);
        }
        if (event instanceof BattleEvent.HazardChanged e) {
            return new BattleEventDTO("HAZARD_CHANGED", null, null, null, e.targetSide(), null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, e.sourceName(), null, null, e.hazard(), e.layers(), e.added(), null, null, null);
        }
        if (event instanceof BattleEvent.AbilityTriggered e) {
            return new BattleEventDTO("ABILITY_TRIGGERED", null, e.side(), e.slot(), null, null, null, e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, e.abilityName(), null, e.detail());
        }
        if (event instanceof BattleEvent.ItemTriggered e) {
            return new BattleEventDTO("ITEM_TRIGGERED", null, e.side(), e.slot(), null, null, null, e.pokemonName(), null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, e.itemName(), e.detail());
        }
        throw new IllegalStateException("Unhandled battle event: " + event);
    }
}
