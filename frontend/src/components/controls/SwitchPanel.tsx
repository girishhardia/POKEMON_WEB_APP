"use client";

import { ArrowLeftRight } from "lucide-react";
import { getTypeTheme, hpColorClass } from "@/lib/typeColors";
import { PokemonStateDTO } from "@/types/battle";

interface SwitchPanelProps {
  team: PokemonStateDTO[];
  activeIndices: (number | null)[];
  reservedBenchIndices?: number[];
  disabled: boolean;
  onSwitchTo: (teamIndex: number) => void;
}

export function SwitchPanel({
  team,
  activeIndices,
  reservedBenchIndices = [],
  disabled,
  onSwitchTo,
}: SwitchPanelProps) {
  return (
    <div className="rounded-2xl border border-slate-800 bg-slate-900/80 p-4 backdrop-blur">
      <div className="mb-3 flex items-center justify-between">
        <h2 className="text-sm font-semibold uppercase tracking-wider text-slate-300">
          Switch Pokémon
        </h2>
        <span className="text-xs text-slate-400">
          Switches resolve before moves
        </span>
      </div>

      <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 lg:grid-cols-1 xl:grid-cols-2">
        {team.map((mon) => {
          const activeSlotIdx = activeIndices.findIndex(
            (idx) => idx === mon.teamIndex
          );
          const isActive = activeSlotIdx !== -1;
          const isReserved = reservedBenchIndices.includes(mon.teamIndex);
          const canSwitch = !disabled && !isActive && !mon.fainted && !isReserved;
          const ratio = mon.maxHp > 0 ? Math.max(0, mon.currentHp / mon.maxHp) : 0;

          return (
            <button
              key={mon.teamIndex}
              type="button"
              disabled={!canSwitch}
              onClick={() => onSwitchTo(mon.teamIndex)}
              className={`flex items-center gap-3 rounded-xl border p-2.5 text-left transition ${
                isActive
                  ? "border-emerald-500/40 bg-emerald-500/10"
                  : mon.fainted
                    ? "border-slate-800/70 bg-slate-950/50 opacity-50"
                    : "border-slate-800 bg-slate-950/80 hover:border-amber-400/60 hover:bg-slate-900"
              } disabled:cursor-not-allowed`}
            >
              <img
                src={mon.sprites.frontStatic}
                alt={mon.name}
                className="pixel-sprite h-12 w-12 shrink-0 object-contain"
              />
              <div className="min-w-0 flex-1">
                <div className="flex items-center justify-between gap-1">
                  <span className="truncate text-sm font-bold text-white">
                    {mon.name}
                  </span>
                  {isActive ? (
                    <span className="rounded bg-emerald-500/20 px-1.5 py-0.5 text-[10px] font-bold text-emerald-300">
                      Active
                    </span>
                  ) : mon.fainted ? (
                    <span className="rounded bg-rose-500/20 px-1.5 py-0.5 text-[10px] font-bold text-rose-300">
                      Fainted
                    </span>
                  ) : isReserved ? (
                    <span className="rounded bg-amber-500/20 px-1.5 py-0.5 text-[10px] font-bold text-amber-300">
                      Queued
                    </span>
                  ) : (
                    <ArrowLeftRight className="h-3.5 w-3.5 text-amber-300 shrink-0" />
                  )}
                </div>

                <div className="mt-1 flex gap-1">
                  {mon.types.map((t) => (
                    <span
                      key={t}
                      className={`rounded px-1 text-[9px] font-bold border ${getTypeTheme(t).badge}`}
                    >
                      {t}
                    </span>
                  ))}
                  {mon.status !== "NONE" ? (
                    <span className="rounded bg-amber-500/20 px-1 font-mono text-[9px] font-bold text-amber-200">
                      {mon.status}
                    </span>
                  ) : null}
                </div>

                <div className="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-slate-800">
                  <div
                    className={`h-full rounded-full ${hpColorClass(ratio)}`}
                    style={{ width: `${Math.round(ratio * 100)}%` }}
                  />
                </div>
                <div className="mt-0.5 font-mono text-[10px] text-slate-400">
                  {mon.currentHp}/{mon.maxHp} HP
                </div>
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
}
