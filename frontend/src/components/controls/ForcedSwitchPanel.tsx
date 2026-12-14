"use client";

import { ArrowUpRight } from "lucide-react";
import { getTypeTheme, hpColorClass } from "@/lib/typeColors";
import { PokemonStateDTO } from "@/types/battle";

interface ForcedSwitchPanelProps {
  neededSlot: number;
  team: PokemonStateDTO[];
  activeIndices: (number | null)[];
  reservedBenchIndices: number[];
  disabled: boolean;
  onChooseReplacement: (teamIndex: number) => void;
}

export function ForcedSwitchPanel({
  neededSlot,
  team,
  activeIndices,
  reservedBenchIndices,
  disabled,
  onChooseReplacement,
}: ForcedSwitchPanelProps) {
  const bench = team.filter(
    (mon) =>
      !mon.fainted &&
      !activeIndices.includes(mon.teamIndex) &&
      !reservedBenchIndices.includes(mon.teamIndex)
  );

  return (
    <section
      aria-label="Forced switch selection"
      className="rounded-2xl border-2 border-amber-400/60 bg-amber-500/10 p-5 backdrop-blur space-y-3"
    >
      <div>
        <span className="text-xs font-bold uppercase tracking-wider text-amber-300">
          Replacement Needed
        </span>
        <h2 className="text-lg font-extrabold text-white">
          Send out next Pokémon for Slot {neededSlot + 1}
        </h2>
      </div>

      <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-1 xl:grid-cols-2">
        {bench.map((mon) => {
          const ratio = mon.maxHp > 0 ? Math.max(0, mon.currentHp / mon.maxHp) : 0;
          return (
            <button
              key={mon.teamIndex}
              type="button"
              disabled={disabled}
              onClick={() => onChooseReplacement(mon.teamIndex)}
              className="flex items-center gap-3 rounded-xl border border-amber-400/40 bg-slate-950/90 p-3 text-left transition hover:border-amber-300 hover:bg-slate-900 disabled:opacity-50"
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
                  <ArrowUpRight className="h-4 w-4 text-amber-300 shrink-0" />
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
                </div>
                <div className="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-slate-800">
                  <div
                    className={`h-full rounded-full ${hpColorClass(ratio)}`}
                    style={{ width: `${Math.round(ratio * 100)}%` }}
                  />
                </div>
                <div className="mt-0.5 font-mono text-[10px] text-slate-300">
                  {mon.currentHp}/{mon.maxHp} HP
                </div>
              </div>
            </button>
          );
        })}
      </div>
    </section>
  );
}
