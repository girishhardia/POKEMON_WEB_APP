import {
  ActionInputDTO,
  BattleFormat,
  BattleMode,
  BattleResponseDTO,
  BattleStateDTO,
  ForcedSwitchInputDTO,
  PlayerSide,
  StarterCatalogItem,
  SubmitActionResultDTO,
} from "@/types/battle";

export const API_BASE =
  process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

export const WS_BASE =
  process.env.NEXT_PUBLIC_WS_URL ??
  API_BASE.replace(/^http/, "ws") + "/ws";

export interface StoredBattleSession {
  battleId: string;
  playerToken: string;
  side: PlayerSide;
  mode: BattleMode;
  roomCode: string | null;
}

async function handleJson<T>(res: Response): Promise<T> {
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const err = (await res.json()) as { message?: string };
      if (err.message) message = err.message;
    } catch {
      // ignore non-JSON body
    }
    throw new Error(message);
  }
  return (await res.json()) as T;
}

export async function fetchStarters(): Promise<StarterCatalogItem[]> {
  const res = await fetch(`${API_BASE}/api/catalog/starters`, {
    cache: "no-store",
  });
  return handleJson<StarterCatalogItem[]>(res);
}

export async function fetchAllPokemon(): Promise<StarterCatalogItem[]> {
  const res = await fetch(`${API_BASE}/api/catalog/pokemon`, {
    cache: "no-store",
  });
  return handleJson<StarterCatalogItem[]>(res);
}

export function pickRandomTeamIds(
  pokemon: StarterCatalogItem[],
  count = 6
): string[] {
  const pool = [...pokemon];
  for (let i = pool.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [pool[i], pool[j]] = [pool[j], pool[i]];
  }
  return pool.slice(0, Math.min(count, pool.length)).map((p) => p.id);
}

export async function createBattle(payload: {
  mode: BattleMode;
  format?: BattleFormat;
  starterId?: string;
  teamIds?: string[];
  opponentStarterId?: string;
  opponentTeamIds?: string[];
}): Promise<BattleResponseDTO> {
  const res = await fetch(`${API_BASE}/api/battles`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return handleJson<BattleResponseDTO>(res);
}

export async function joinBattle(payload: {
  roomCode: string;
  starterId?: string;
  teamIds?: string[];
}): Promise<BattleResponseDTO> {
  const res = await fetch(`${API_BASE}/api/battles/join`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return handleJson<BattleResponseDTO>(res);
}

export async function fetchBattleState(battleId: string): Promise<BattleStateDTO> {
  const res = await fetch(`${API_BASE}/api/battles/${battleId}`, {
    cache: "no-store",
  });
  return handleJson<BattleStateDTO>(res);
}

export async function submitActionRest(
  battleId: string,
  playerToken: string,
  payload: {
    moveIndex?: number;
    actions?: ActionInputDTO[];
    forcedSwitches?: ForcedSwitchInputDTO[];
  }
): Promise<SubmitActionResultDTO> {
  const res = await fetch(`${API_BASE}/api/battles/${battleId}/action`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ playerToken, ...payload }),
  });
  return handleJson<SubmitActionResultDTO>(res);
}

export function saveBattleSession(session: StoredBattleSession): void {
  if (typeof window === "undefined") return;
  window.sessionStorage.setItem(
    `pokesim_session_${session.battleId}`,
    JSON.stringify(session)
  );
}

export function loadBattleSession(battleId: string): StoredBattleSession | null {
  if (typeof window === "undefined") return null;
  const raw = window.sessionStorage.getItem(`pokesim_session_${battleId}`);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as StoredBattleSession;
  } catch {
    return null;
  }
}
