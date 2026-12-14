"use client";

import { StarterCatalogItem } from "@/types/battle";
import { getTypeTheme } from "@/lib/typeColors";

interface StarterCardProps {
  starter: StarterCatalogItem;
  selected: boolean;
  onSelect: (id: string) => void;
}

export function StarterCard({ starter, selected, onSelect }: StarterCardProps) {
  const primaryTheme = getTypeTheme(starter.types[0]);

  return (
    <button
      type="button"
      onClick={() => onSelect(starter.id)}
      aria-pressed={selected}
      className={`group relative flex flex-col justify-between rounded-2xl border p-5 text-left transition-all duration-200 ${
        selected
          ? `border-amber-400 bg-slate-900/95 shadow-xl shadow-amber-500/15 ring-2 ring-amber-400/50 -translate-y-0.5`
          : "border-slate-800 bg-slate-900/60 hover:border-slate-600 hover:bg-slate-900/90"
      }`}
    >
      <div>
        <div className="flex items-center justify-between gap-2">
          <span className="font-mono text-xs text-slate-400">
            #{String(starter.dexNumber).padStart(3, "0")}
          </span>
          <div className="flex gap-1.5">
            {starter.types.map((t) => (
              <span
                key={t}
                className={`rounded-full border px-2.5 py-0.5 text-[11px] font-semibold tracking-wide ${getTypeTheme(t).badge}`}
              >
                {t}
              </span>
            ))}
          </div>
        </div>

        <div className="my-4 flex h-28 items-center justify-center rounded-xl bg-gradient-to-b from-slate-800/70 to-slate-950/70 border border-slate-800/80">
          <img
            src={starter.sprites.frontAnimated}
            alt={starter.name}
            onError={(e) => {
              e.currentTarget.src = starter.sprites.frontStatic;
            }}
            className="pixel-sprite h-20 w-20 object-contain transition-transform duration-200 group-hover:scale-110"
          />
        </div>

        <div className="flex items-baseline justify-between">
          <h3 className="text-xl font-bold tracking-tight text-white">
            {starter.name}
          </h3>
          <span className="font-mono text-xs text-slate-400">Lv. 50</span>
        </div>

        <div className="mt-3 grid grid-cols-3 gap-1.5 rounded-lg bg-slate-950/70 p-2 font-mono text-[11px] text-slate-300">
          <div>HP {starter.level50Stats.hp}</div>
          <div>ATK {starter.level50Stats.atk}</div>
          <div>DEF {starter.level50Stats.def}</div>
          <div>SPA {starter.level50Stats.spa}</div>
          <div>SPD {starter.level50Stats.spd}</div>
          <div>SPE {starter.level50Stats.spe}</div>
        </div>
      </div>

      <div className="mt-3 pt-3 border-t border-slate-800/80">
        <div className="text-[11px] font-medium uppercase tracking-wider text-slate-400 mb-1.5">
          Moveset
        </div>
        <div className="flex flex-wrap gap-1">
          {starter.moves.map((m) => (
            <span
              key={m.id}
              className="rounded-md bg-slate-800/90 px-2 py-0.5 text-[11px] text-slate-200 border border-slate-700/70"
            >
              {m.name}
            </span>
          ))}
        </div>
      </div>

      {selected ? (
        <span
          className={`mt-3 inline-flex w-full items-center justify-center rounded-lg py-1.5 text-xs font-semibold ${primaryTheme.badge}`}
        >
          Selected Partner
        </span>
      ) : null}
    </button>
  );
}
