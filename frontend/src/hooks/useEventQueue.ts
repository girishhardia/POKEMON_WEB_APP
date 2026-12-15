"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import {
  appendLogLine,
  BattleLogState,
  initialBattleLogState,
  LogLine,
  markResolutionSeen,
} from "@/lib/battleLogUtils";
import { formatBattleEvent } from "@/lib/eventFormatter";
import {
  BattleEventDTO,
  BattleStateDTO,
  PlayerSide,
  PokemonStateDTO,
  TurnResolutionDTO,
} from "@/types/battle";

export type { LogLine };

export interface SlotRef {
  side: PlayerSide;
  slot: number;
}

function getActiveName(
  state: BattleStateDTO,
  side: PlayerSide,
  slot: number
): string {
  const team = side === "PLAYER_1" ? state.p1Team : state.p2Team;
  const indices = side === "PLAYER_1" ? state.p1ActiveIndices : state.p2ActiveIndices;
  const idx = indices?.[slot];
  if (idx !== null && idx !== undefined && team?.[idx]) {
    return team[idx].name;
  }
  return side === "PLAYER_1"
    ? state.player1?.name ?? "Pokémon"
    : state.player2?.name ?? "Opponent";
}

function patchActiveSlot(
  state: BattleStateDTO,
  side: PlayerSide,
  slot: number,
  updater: (mon: PokemonStateDTO) => PokemonStateDTO
): BattleStateDTO {
  const isP1 = side === "PLAYER_1";
  const team = [...(isP1 ? state.p1Team : state.p2Team)];
  const indices = isP1 ? state.p1ActiveIndices : state.p2ActiveIndices;
  const idx = indices?.[slot];
  if (idx === null || idx === undefined || !team[idx]) {
    return state;
  }
  const updated = updater(team[idx]);
  team[idx] = updated;
  if (isP1) {
    return {
      ...state,
      p1Team: team,
      player1: slot === 0 ? updated : state.player1,
    };
  }
  return {
    ...state,
    p2Team: team,
    player2: slot === 0 ? updated : state.player2,
  };
}

function applySwitchIn(
  state: BattleStateDTO,
  side: PlayerSide,
  slot: number,
  teamIndex: number
): BattleStateDTO {
  const isP1 = side === "PLAYER_1";
  const indices = [...(isP1 ? state.p1ActiveIndices : state.p2ActiveIndices)];
  indices[slot] = teamIndex;
  const team = isP1 ? state.p1Team : state.p2Team;
  const mon = team[teamIndex] ?? null;
  if (isP1) {
    return {
      ...state,
      p1ActiveIndices: indices,
      player1: slot === 0 ? mon : state.player1,
    };
  }
  return {
    ...state,
    p2ActiveIndices: indices,
    player2: slot === 0 ? mon : state.player2,
  };
}

export function useEventQueue(
  initialState: BattleStateDTO | null,
  viewerSide: PlayerSide
) {
  const [displayedState, setDisplayedState] = useState<BattleStateDTO | null>(
    initialState
  );
  const [isAnimating, setIsAnimating] = useState(false);
  const [activeActor, setActiveActor] = useState<SlotRef | null>(null);
  const [hitTarget, setHitTarget] = useState<SlotRef | null>(null);
  const [logState, setLogState] = useState<BattleLogState>(
    initialBattleLogState
  );

  const queueRef = useRef<TurnResolutionDTO[]>([]);
  const processingRef = useRef(false);
  const seenResolutionIdsRef = useRef<Set<string>>(new Set());
  const displayedStateRef = useRef<BattleStateDTO | null>(initialState);
  const cancelledRef = useRef(false);

  useEffect(() => {
    displayedStateRef.current = displayedState;
  }, [displayedState]);

  useEffect(() => {
    if (initialState && !displayedStateRef.current) {
      setDisplayedState(initialState);
      displayedStateRef.current = initialState;
    }
  }, [initialState]);

  useEffect(() => {
    cancelledRef.current = false;
    return () => {
      cancelledRef.current = true;
    };
  }, []);

  const sleep = (ms: number) =>
    new Promise<void>((resolve) => setTimeout(resolve, ms));

  const commitState = (updater: (prev: BattleStateDTO) => BattleStateDTO) => {
    const prev = displayedStateRef.current;
    if (!prev) return;
    const next = updater(prev);
    displayedStateRef.current = next;
    setDisplayedState(next);
  };

  const applySingleEvent = useCallback(
    (event: BattleEventDTO) => {
      const current = displayedStateRef.current;
      if (!current) return;

      const tSlot = event.targetSlot ?? 0;
      const names = {
        PLAYER_1:
          event.targetSide === "PLAYER_1"
            ? getActiveName(current, "PLAYER_1", tSlot)
            : getActiveName(current, "PLAYER_1", 0),
        PLAYER_2:
          event.targetSide === "PLAYER_2"
            ? getActiveName(current, "PLAYER_2", tSlot)
            : getActiveName(current, "PLAYER_2", 0),
      };
      const formatted = formatBattleEvent(event, viewerSide, names);
      const line: LogLine = {
        id: `${Date.now()}-${Math.random().toString(36).slice(2)}`,
        ...formatted,
      };
      setLogState((prev) => appendLogLine(prev, line, event.type));

      if (event.type === "MOVE_USED" && event.actorSide) {
        setActiveActor({ side: event.actorSide, slot: event.actorSlot ?? 0 });
        setTimeout(() => setActiveActor(null), 350);
      }

      if (
        event.type === "POKEMON_SWITCHED_IN" &&
        event.actorSide &&
        event.actorSlot !== undefined &&
        event.teamIndex !== undefined
      ) {
        commitState((prev) =>
          applySwitchIn(prev, event.actorSide!, event.actorSlot!, event.teamIndex!)
        );
      }

      if (
        (event.type === "DAMAGE_DEALT" ||
          event.type === "STATUS_DAMAGE" ||
          event.type === "RECOIL_DAMAGE" ||
          event.type === "HP_HEALED") &&
        event.targetSide
      ) {
        if (event.type !== "HP_HEALED" && (event.damage ?? 0) > 0) {
          setHitTarget({ side: event.targetSide, slot: tSlot });
          setTimeout(() => setHitTarget(null), 400);
        }
        commitState((prev) =>
          patchActiveSlot(prev, event.targetSide!, tSlot, (mon) => {
            const nextHp = event.remainingHp ?? mon.currentHp;
            return {
              ...mon,
              currentHp: nextHp,
              fainted: nextHp <= 0,
            };
          })
        );
      }

      if (event.type === "STATUS_APPLIED" && event.targetSide && event.status) {
        commitState((prev) =>
          patchActiveSlot(prev, event.targetSide!, tSlot, (mon) => ({
            ...mon,
            status: event.status ?? mon.status,
          }))
        );
      }

      if (event.type === "STATUS_CURED" && event.targetSide) {
        commitState((prev) =>
          patchActiveSlot(prev, event.targetSide!, tSlot, (mon) => ({
            ...mon,
            status: "NONE",
          }))
        );
      }

      if (event.type === "VOLATILE_APPLIED" && event.targetSide && event.volatileStatus === "CONFUSION") {
        commitState((prev) =>
          patchActiveSlot(prev, event.targetSide!, tSlot, (mon) => ({
            ...mon,
            confused: true,
          }))
        );
      }

      if (event.type === "VOLATILE_CURED" && event.targetSide && event.volatileStatus === "CONFUSION") {
        commitState((prev) =>
          patchActiveSlot(prev, event.targetSide!, tSlot, (mon) => ({
            ...mon,
            confused: false,
          }))
        );
      }

      if (event.type === "WEATHER_CHANGED" && event.weather) {
        commitState((prev) => ({
          ...prev,
          weather: event.weather,
          weatherTurns: event.amount ?? 0,
        }));
      }

      if (event.type === "TERRAIN_CHANGED" && event.terrain) {
        commitState((prev) => ({
          ...prev,
          terrain: event.terrain,
          terrainTurns: event.amount ?? 0,
        }));
      }

      if (
        event.type === "STAT_CHANGED" &&
        event.targetSide &&
        event.stat &&
        event.newStage !== undefined
      ) {
        commitState((prev) =>
          patchActiveSlot(prev, event.targetSide!, tSlot, (mon) => ({
            ...mon,
            stages: { ...mon.stages, [event.stat!]: event.newStage! },
          }))
        );
      }
    },
    [viewerSide]
  );

  const processQueue = useCallback(async () => {
    if (processingRef.current) return;
    processingRef.current = true;
    setIsAnimating(true);

    while (queueRef.current.length > 0 && !cancelledRef.current) {
      const next = queueRef.current.shift()!;
      for (const event of next.events) {
        if (cancelledRef.current) break;
        applySingleEvent(event);
        await sleep(560);
      }
      if (!cancelledRef.current) {
        setDisplayedState(next.battleState);
        displayedStateRef.current = next.battleState;
      }
    }

    processingRef.current = false;
    if (!cancelledRef.current) {
      setIsAnimating(false);
    }
  }, [applySingleEvent]);

  const enqueueResolution = useCallback(
    (resolution: TurnResolutionDTO) => {
      if (resolution.events.length === 0) {
        if (!processingRef.current) {
          setDisplayedState(resolution.battleState);
          displayedStateRef.current = resolution.battleState;
        }
        return;
      }

      if (!markResolutionSeen(seenResolutionIdsRef.current, resolution)) {
        return;
      }
      queueRef.current.push(resolution);
      void processQueue();
    },
    [processQueue]
  );

  const syncSnapshot = useCallback((state: BattleStateDTO) => {
    if (processingRef.current) return;
    setDisplayedState(state);
    displayedStateRef.current = state;
  }, []);

  return {
    displayedState,
    isAnimating,
    activeActor,
    hitTarget,
    logs: logState.fullLogs,
    currentTurnLogs: logState.currentTurnLogs,
    activeMessage: logState.activeMessage,
    enqueueResolution,
    syncSnapshot,
  };
}
