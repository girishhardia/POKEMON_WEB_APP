import { FormattedLogEntry } from "@/lib/eventFormatter";
import { BattleEventType } from "@/types/battle";

export interface LogLine extends FormattedLogEntry {
  id: string;
}

export interface BattleLogState {
  fullLogs: LogLine[];
  currentTurnLogs: LogLine[];
  activeMessage: LogLine | null;
}

export function initialBattleLogState(): BattleLogState {
  return {
    fullLogs: [],
    currentTurnLogs: [],
    activeMessage: null,
  };
}

export function appendLogLine(
  state: BattleLogState,
  line: LogLine,
  eventType: BattleEventType
): BattleLogState {
  const fullLogs = [...state.fullLogs, line];
  const currentTurnLogs =
    eventType === "TURN_STARTED" ? [line] : [...state.currentTurnLogs, line];
  return {
    fullLogs,
    currentTurnLogs,
    activeMessage: line,
  };
}

export function markResolutionSeen(
  seen: Set<string>,
  resolution: { resolutionId?: string; turnNumber: number }
): boolean {
  const key = resolution.resolutionId ?? `turn:${resolution.turnNumber}`;
  if (seen.has(key)) {
    return false;
  }
  seen.add(key);
  return true;
}
