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

export interface BrowserLocationLike {
  protocol: string;
  hostname: string;
}

export function resolveApiBase(loc?: BrowserLocationLike | null): string {
  if (process.env.NEXT_PUBLIC_API_URL) {
    return process.env.NEXT_PUBLIC_API_URL;
  }
  const activeLoc =
    loc !== undefined ? loc : typeof window !== "undefined" ? window.location : null;
  if (activeLoc && activeLoc.hostname) {
    const proto = activeLoc.protocol === "https:" ? "https:" : "http:";
    return `${proto}//${activeLoc.hostname}:8080`;
  }
  return "http://localhost:8080";
}

export function resolveWsBase(loc?: BrowserLocationLike | null): string {
  if (process.env.NEXT_PUBLIC_WS_URL) {
    return process.env.NEXT_PUBLIC_WS_URL;
  }
  const activeLoc =
    loc !== undefined ? loc : typeof window !== "undefined" ? window.location : null;
  if (activeLoc && activeLoc.hostname) {
    const wsProto = activeLoc.protocol === "https:" ? "wss:" : "ws:";
    return `${wsProto}//${activeLoc.hostname}:8080/ws`;
  }
  return resolveApiBase(loc).replace(/^http/, "ws") + "/ws";
}

export function getApiBase(): string {
  return resolveApiBase();
}

export function getWsBase(): string {
  return resolveWsBase();
}

export const API_BASE = getApiBase();
export const WS_BASE = getWsBase();

export interface LanInfoDTO {
  backendPort: number;
  frontendPort: number;
  primaryIp: string | null;
  lanIps: string[];
  primaryFrontendUrl: string | null;
}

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

export async function copyTextWithFallback(text: string): Promise<boolean> {
  if (typeof navigator !== "undefined" && navigator.clipboard?.writeText) {
    try {
      await navigator.clipboard.writeText(text);
      return true;
    } catch {
      // Clipboard API requires HTTPS or localhost; fall through to execCommand fallback on HTTP LAN
    }
  }
  if (typeof document === "undefined") return false;
  try {
    const ta = document.createElement("textarea");
    ta.value = text;
    ta.style.position = "fixed";
    ta.style.left = "-9999px";
    document.body.appendChild(ta);
    ta.focus();
    ta.select();
    const ok = document.execCommand("copy");
    document.body.removeChild(ta);
    return ok;
  } catch {
    return false;
  }
}

export async function fetchLanInfo(): Promise<LanInfoDTO> {
  const res = await fetch(`${getApiBase()}/api/network/lan-info`, {
    cache: "no-store",
  });
  return handleJson<LanInfoDTO>(res);
}

export async function fetchStarters(): Promise<StarterCatalogItem[]> {
  const res = await fetch(`${getApiBase()}/api/catalog/starters`, {
    cache: "no-store",
  });
  return handleJson<StarterCatalogItem[]>(res);
}

export async function fetchAllPokemon(gen?: number): Promise<StarterCatalogItem[]> {
  const base = getApiBase();
  const url = gen
    ? `${base}/api/catalog/pokemon?gen=${gen}`
    : `${base}/api/catalog/pokemon`;
  const res = await fetch(url, {
    cache: "no-store",
  });
  return handleJson<StarterCatalogItem[]>(res);
}

export async function fetchAbilities(): Promise<AbilityCatalogItem[]> {
  const res = await fetch(`${getApiBase()}/api/catalog/abilities`, {
    cache: "no-store",
  });
  return handleJson<AbilityCatalogItem[]>(res);
}

export async function fetchItems(): Promise<ItemCatalogItem[]> {
  const res = await fetch(`${getApiBase()}/api/catalog/items`, {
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
  const res = await fetch(`${getApiBase()}/api/battles`, {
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
  const res = await fetch(`${getApiBase()}/api/battles/join`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return handleJson<BattleResponseDTO>(res);
}

export async function fetchBattleState(battleId: string): Promise<BattleStateDTO> {
  const res = await fetch(`${getApiBase()}/api/battles/${battleId}`, {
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
  const res = await fetch(`${getApiBase()}/api/battles/${battleId}/action`, {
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
  const res = await fetch(`${getApiBase()}/api/battles/${battleId}/forfeit`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ playerToken }),
  });
  return handleJson<SubmitActionResultDTO>(res);
}

export async function fetchSavedTeams(): Promise<TeamPresetDTO[]> {
  const res = await fetch(`${getApiBase()}/api/teams`, {
    cache: "no-store",
  });
  return handleJson<TeamPresetDTO[]>(res);
}

export async function saveTeamPreset(payload: {
  name: string;
  format: BattleFormat;
  slots: PokemonConfigDTO[];
}): Promise<TeamPresetDTO> {
  const res = await fetch(`${getApiBase()}/api/teams`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return handleJson<TeamPresetDTO>(res);
}

export async function deleteTeamPreset(id: string): Promise<void> {
  const res = await fetch(`${getApiBase()}/api/teams/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    throw new Error(`Failed to delete team (${res.status})`);
  }
}

export async function fetchBattleHistory(): Promise<BattleHistorySummaryDTO[]> {
  const res = await fetch(`${getApiBase()}/api/history`, {
    cache: "no-store",
  });
  return handleJson<BattleHistorySummaryDTO[]>(res);
}

export async function fetchBattleHistoryDetail(
  battleId: string
): Promise<BattleHistoryDetailDTO> {
  const res = await fetch(`${getApiBase()}/api/history/${battleId}`, {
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
