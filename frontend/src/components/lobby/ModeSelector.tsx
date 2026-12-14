"use client";

import { Bot, Swords, Users } from "lucide-react";
import { BattleFormat, BattleMode, StarterCatalogItem } from "@/types/battle";

export type LobbyActionMode = "PVE" | "PVP_CREATE" | "PVP_JOIN";

interface ModeSelectorProps {
  format: BattleFormat;
  onFormatChange: (format: BattleFormat) => void;
  actionMode: LobbyActionMode;
  onActionModeChange: (mode: LobbyActionMode) => void;
  roomCode: string;
  onRoomCodeChange: (code: string) => void;
  opponentStarterId: string;
  onOpponentStarterIdChange: (id: string) => void;
  starters: StarterCatalogItem[];
  teamReady: boolean;
  submitting: boolean;
  onSubmit: () => void;
  error: string | null;
}

export function ModeSelector({
  format,
  onFormatChange,
  actionMode,
  onActionModeChange,
  roomCode,
  onRoomCodeChange,
  opponentStarterId,
  onOpponentStarterIdChange,
  starters,
  teamReady,
  submitting,
  onSubmit,
  error,
}: ModeSelectorProps) {
  const tabs: { id: LobbyActionMode; label: string; subtitle: string; icon: React.ReactNode }[] = [
    {
      id: "PVE",
      label: "Battle AI",
      subtitle: "6-Pokémon match vs. CPU",
      icon: <Bot className="h-4 w-4" />,
    },
    {
      id: "PVP_CREATE",
      label: "Create PvP Room",
      subtitle: "Get a 6-char room code",
      icon: <Swords className="h-4 w-4" />,
    },
    {
      id: "PVP_JOIN",
      label: "Join PvP Room",
      subtitle: "Enter friend's code",
      icon: <Users className="h-4 w-4" />,
    },
  ];

  const ctaLabel =
    actionMode === "PVE"
      ? `Start ${format === "DOUBLES" ? "2v2 Doubles" : "1v1 Singles"} Battle`
      : actionMode === "PVP_CREATE"
        ? "Create Room & Enter Arena"
        : "Join Battle Room";

  return (
    <div className="rounded-2xl border border-slate-800 bg-slate-900/75 p-5 backdrop-blur space-y-4">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between rounded-xl border border-slate-800/80 bg-slate-950/60 px-4 py-3">
        <div>
          <div className="text-sm font-medium text-slate-200">Battle Format</div>
          <div className="text-xs text-slate-400">
            Both players bring 6 Pokémon (1 active in 1v1, 2 active in 2v2 Doubles).
          </div>
        </div>
        <div className="inline-flex rounded-xl border border-slate-800 bg-slate-900 p-1">
          <button
            type="button"
            onClick={() => onFormatChange("SINGLES")}
            className={`rounded-lg px-3.5 py-1.5 text-xs font-bold transition ${
              format === "SINGLES"
                ? "bg-amber-400 text-slate-950"
                : "text-slate-300 hover:text-white"
            }`}
          >
            1v1 Singles
          </button>
          <button
            type="button"
            onClick={() => onFormatChange("DOUBLES")}
            className={`rounded-lg px-3.5 py-1.5 text-xs font-bold transition ${
              format === "DOUBLES"
                ? "bg-amber-400 text-slate-950"
                : "text-slate-300 hover:text-white"
            }`}
          >
            2v2 Doubles
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
        {tabs.map((tab) => {
          const active = actionMode === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => onActionModeChange(tab.id)}
              className={`flex items-start gap-3 rounded-xl border p-3.5 text-left transition ${
                active
                  ? "border-amber-400 bg-amber-500/10 text-white"
                  : "border-slate-800 bg-slate-950/60 text-slate-300 hover:border-slate-700"
              }`}
            >
              <span
                className={`mt-0.5 rounded-lg p-1.5 ${
                  active ? "bg-amber-400 text-slate-950" : "bg-slate-800 text-slate-400"
                }`}
              >
                {tab.icon}
              </span>
              <span>
                <span className="block text-sm font-semibold">{tab.label}</span>
                <span className="block text-xs text-slate-400">{tab.subtitle}</span>
              </span>
            </button>
          );
        })}
      </div>

      {actionMode === "PVE" ? (
        <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between rounded-xl border border-slate-800/80 bg-slate-950/60 px-4 py-3">
          <div>
            <div className="text-sm font-medium text-slate-200">AI Lead Pokémon</div>
            <div className="text-xs text-slate-400">
              Choose the AI&apos;s lead (plus 5 random teammates) or leave fully Random.
            </div>
          </div>
          <select
            value={opponentStarterId}
            onChange={(e) => onOpponentStarterIdChange(e.target.value)}
            aria-label="AI opponent Pokémon"
            className="rounded-lg border border-slate-700 bg-slate-900 px-3 py-2 text-sm text-white focus:border-amber-400 focus:outline-none"
          >
            <option value="">Random 6-Pokémon Team</option>
            {starters.map((s) => (
              <option key={s.id} value={s.id}>
                #{String(s.dexNumber).padStart(3, "0")} {s.name} ({s.types.join(" / ")})
              </option>
            ))}
          </select>
        </div>
      ) : null}

      {actionMode === "PVP_JOIN" ? (
        <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between rounded-xl border border-slate-800/80 bg-slate-950/60 px-4 py-3">
          <div>
            <label htmlFor="room-code-input" className="text-sm font-medium text-slate-200">
              6-Character Room Code
            </label>
            <p className="text-xs text-slate-400">Ask your opponent for their room code.</p>
          </div>
          <input
            id="room-code-input"
            type="text"
            maxLength={6}
            value={roomCode}
            onChange={(e) => onRoomCodeChange(e.target.value.toUpperCase())}
            placeholder="e.g. K7M9P2"
            className="w-full sm:w-44 rounded-lg border border-slate-700 bg-slate-900 px-3 py-2 text-center font-mono text-base font-bold tracking-widest text-amber-300 uppercase placeholder:text-slate-600 focus:border-amber-400 focus:outline-none"
          />
        </div>
      ) : null}

      {error ? (
        <div
          role="alert"
          className="rounded-xl border border-rose-500/40 bg-rose-500/10 px-4 py-2.5 text-sm text-rose-200"
        >
          {error}
        </div>
      ) : null}

      <button
        type="button"
        disabled={
          !teamReady ||
          submitting ||
          (actionMode === "PVP_JOIN" && roomCode.trim().length < 6)
        }
        onClick={onSubmit}
        className="flex w-full items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 px-6 py-3.5 text-base font-bold text-slate-950 shadow-lg shadow-amber-500/20 transition hover:brightness-105 disabled:cursor-not-allowed disabled:opacity-50"
      >
        <Swords className="h-5 w-5" />
        {submitting
          ? "Entering Arena..."
          : !teamReady
            ? "Select all 6 Pokémon (or click Auto-Fill)"
            : ctaLabel}
      </button>
    </div>
  );
}

export function resolveBattleMode(actionMode: LobbyActionMode): BattleMode {
  return actionMode === "PVE" ? "PVE" : "PVP";
}
