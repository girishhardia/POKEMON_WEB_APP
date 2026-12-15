import {
  AbilityCatalogItem,
  ActionInputDTO,
  BattleFormat,
  BattleHistoryDetailDTO,
  BattleHistorySummaryDTO,
  BattleMode,
  BattleResponseDTO,
  BattleStateDTO,
  ForcedSwitchInputDTO,
  ItemCatalogItem,
  PlayerSide,
  PokemonConfigDTO,
  StarterCatalogItem,
  SubmitActionResultDTO,
  TeamPresetDTO,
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

export async function fetchAllPokemon(gen?: number): Promise<StarterCatalogItem[]> {
  const url = gen
    ? `${API_BASE}/api/catalog/pokemon?gen=${gen}`
    : `${API_BASE}/api/catalog/pokemon`;
  const res = await fetch(url, {
    cache: "no-store",
  });
  return handleJson<StarterCatalogItem[]>(res);
}

export async function fetchAbilities(): Promise<AbilityCatalogItem[]> {
  const res = await fetch(`${API_BASE}/api/catalog/abilities`, {
    cache: "no-store",
  });
  return handleJson<AbilityCatalogItem[]>(res);
}

export async function fetchItems(): Promise<ItemCatalogItem[]> {
  const res = await fetch(`${API_BASE}/api/catalog/items`, {
    cache: "no-store",
  });
  return handleJson<ItemCatalogItem[]>(res);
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
  teamConfigs?: PokemonConfigDTO[];
  opponentStarterId?: string;
  opponentTeamIds?: string[];
  opponentTeamConfigs?: PokemonConfigDTO[];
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
  teamConfigs?: PokemonConfigDTO[];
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

export async function forfeitBattleRest(
  battleId: string,
  playerToken: string
): Promise<SubmitActionResultDTO> {
  const res = await fetch(`${API_BASE}/api/battles/${battleId}/forfeit`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ playerToken }),
  });
  return handleJson<SubmitActionResultDTO>(res);
}

export async function fetchSavedTeams(): Promise<TeamPresetDTO[]> {
  const res = await fetch(`${API_BASE}/api/teams`, {
    cache: "no-store",
  });
  return handleJson<TeamPresetDTO[]>(res);
}

export async function saveTeamPreset(payload: {
  name: string;
  format: BattleFormat;
  slots: PokemonConfigDTO[];
}): Promise<TeamPresetDTO> {
  const res = await fetch(`${API_BASE}/api/teams`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return handleJson<TeamPresetDTO>(res);
}

export async function deleteTeamPreset(id: string): Promise<void> {
  const res = await fetch(`${API_BASE}/api/teams/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    throw new Error(`Failed to delete team (${res.status})`);
  }
}

export async function fetchBattleHistory(): Promise<BattleHistorySummaryDTO[]> {
  const res = await fetch(`${API_BASE}/api/history`, {
    cache: "no-store",
  });
  return handleJson<BattleHistorySummaryDTO[]>(res);
}

export async function fetchBattleHistoryDetail(
  battleId: string
): Promise<BattleHistoryDetailDTO> {
  const res = await fetch(`${API_BASE}/api/history/${battleId}`, {
    cache: "no-store",
  });
  return handleJson<BattleHistoryDetailDTO>(res);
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
