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
  PokemonType,
  TurnResolutionDTO,
} from "@/types/battle";

export type { LogLine };

export interface SlotRef {
  side: PlayerSide;
  slot: number;
  moveType?: PokemonType;
}

export interface SlotCallout {
  id: string;
  side: PlayerSide;
  slot: number;
  text: string;
  subtext?: string;
  tone: "damage" | "crit" | "heal" | "buff" | "debuff" | "status" | "neutral";
}

function eventStepDuration(event: BattleEventDTO): number {
  switch (event.type) {
    case "TURN_STARTED":
      return 320;
    case "MOVE_USED":
      return 860;
    case "DAMAGE_DEALT":
      return 960;
    case "POKEMON_FAINTED":
      return 920;
    case "POKEMON_SWITCHED_OUT":
    case "POKEMON_SWITCHED_IN":
      return 740;
    case "HP_HEALED":
    case "RECOIL_DAMAGE":
    case "STATUS_DAMAGE":
    case "STAT_CHANGED":
    case "STATUS_APPLIED":
    case "STATUS_CURED":
    case "ABILITY_TRIGGERED":
    case "ITEM_TRIGGERED":
    case "WEATHER_CHANGED":
    case "TERRAIN_CHANGED":
    case "HAZARD_CHANGED":
    case "ACTION_PREVENTED":
    case "MOVE_MISSED":
      return 780;
    case "BATTLE_ENDED":
      return 650;
    default:
      return 620;
  }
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
  const [faintingSlots, setFaintingSlots] = useState<SlotRef[]>([]);
  const [callout, setCallout] = useState<SlotCallout | null>(null);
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

  const triggerCallout = (nextCallout: Omit<SlotCallout, "id">, durationMs = 820) => {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2)}`;
    setCallout({ ...nextCallout, id });
    setTimeout(() => {
      setCallout((prev) => (prev?.id === id ? null : prev));
    }, durationMs);
  };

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
      const aSlot = event.actorSlot ?? 0;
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
        setActiveActor({ side: event.actorSide, slot: aSlot, moveType: event.moveType });
        triggerCallout(
          {
            side: event.actorSide,
            slot: aSlot,
            text: event.moveName ?? "Move",
            tone: "neutral",
          },
          780
        );
        setTimeout(() => setActiveActor(null), 650);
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
        if (event.type === "HP_HEALED") {
          triggerCallout({
            side: event.targetSide,
            slot: tSlot,
            text: `+${event.amount ?? 0} HP`,
            tone: "heal",
          });
        } else if ((event.damage ?? 0) > 0) {
          setHitTarget({ side: event.targetSide, slot: tSlot });
          const eff = event.effectiveness ?? 1;
          const subParts: string[] = [];
          if (event.critical) subParts.push("CRIT!");
          if (eff >= 2) subParts.push(`${eff}× SUPER!`);
          else if (eff > 0 && eff < 1) subParts.push("RESIST");
          triggerCallout({
            side: event.targetSide,
            slot: tSlot,
            text: `-${event.damage ?? 0}`,
            subtext: subParts.join(" ") || undefined,
            tone: event.critical || eff >= 2 ? "crit" : "damage",
          });
          setTimeout(() => setHitTarget(null), 620);
        } else if (event.type === "DAMAGE_DEALT" && event.effectiveness === 0) {
          triggerCallout({
            side: event.targetSide,
            slot: tSlot,
            text: "NO EFFECT",
            tone: "neutral",
          });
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
        if ((event.remainingHp ?? 1) <= 0) {
          setFaintingSlots((prev) =>
            prev.some((f) => f.side === event.targetSide && f.slot === tSlot)
              ? prev
              : [...prev, { side: event.targetSide!, slot: tSlot }]
          );
        }
      }

      if (event.type === "STATUS_APPLIED" && event.targetSide && event.status) {
        triggerCallout({
          side: event.targetSide,
          slot: tSlot,
          text: event.status,
          tone: "status",
        });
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
        const delta = event.stagesDelta ?? 0;
        triggerCallout({
          side: event.targetSide,
          slot: tSlot,
          text: `${event.stat} ${delta > 0 ? `+${delta} ↑` : `${delta} ↓`}`,
          tone: delta > 0 ? "buff" : "debuff",
        });
        commitState((prev) =>
          patchActiveSlot(prev, event.targetSide!, tSlot, (mon) => ({
            ...mon,
            stages: { ...mon.stages, [event.stat!]: event.newStage! },
          }))
        );
      }

      if (event.type === "POKEMON_FAINTED" && event.targetSide) {
        setFaintingSlots((prev) =>
          prev.some((f) => f.side === event.targetSide && f.slot === tSlot)
            ? prev
            : [...prev, { side: event.targetSide!, slot: tSlot }]
        );
      }

      if ((event.type === "ABILITY_TRIGGERED" || event.type === "ITEM_TRIGGERED") && event.actorSide) {
        triggerCallout({
          side: event.actorSide,
          slot: aSlot,
          text: event.abilityName ?? event.itemName ?? "Triggered",
          tone: "buff",
        });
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
        await sleep(eventStepDuration(event));
      }
      if (!cancelledRef.current) {
        setFaintingSlots([]);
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
    faintingSlots,
    callout,
    logs: logState.fullLogs,
    currentTurnLogs: logState.currentTurnLogs,
    activeMessage: logState.activeMessage,
    enqueueResolution,
    syncSnapshot,
  };
}
