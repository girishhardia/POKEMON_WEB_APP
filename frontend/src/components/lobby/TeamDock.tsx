"use client";

import { Shuffle, Sparkles, X } from "lucide-react";
import { getTypeTheme } from "@/lib/typeColors";
import { BattleFormat, StarterCatalogItem } from "@/types/battle";

interface TeamDockProps {
  format: BattleFormat;
  teamIds: (string | null)[];
  focusedSlot: number;
  pokemonById: Map<string, StarterCatalogItem>;
  onFocusSlot: (slot: number) => void;
  onRemoveSlot: (slot: number) => void;
  onRandomSix: () => void;
  onAutoFill: () => void;
}

export function TeamDock({
  format,
  teamIds,
  focusedSlot,
  pokemonById,
  onFocusSlot,
  onRemoveSlot,
  onRandomSix,
  onAutoFill,
}: TeamDockProps) {
  const filledCount = teamIds.filter(Boolean).length;

  return (
    <div className="rounded-2xl border border-slate-800 bg-slate-900/85 p-4 backdrop-blur">
      <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-amber-300">
            Your 6-Pokémon Party ({filledCount}/6)
          </span>
          <p className="text-xs text-slate-400">
            {format === "DOUBLES"
              ? "Slots 1 & 2 start active on the field in 2v2 Doubles."
              : "Slot 1 starts active on the field in 1v1 Singles."}
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          {filledCount < 6 ? (
            <button
              type="button"
              onClick={onAutoFill}
              className="inline-flex items-center gap-1.5 rounded-lg border border-sky-400/40 bg-sky-500/15 px-3 py-1.5 text-xs font-semibold text-sky-200 hover:bg-sky-500/25"
            >
              <Sparkles className="h-3.5 w-3.5" />
              Auto-Fill Rest
            </button>
          ) : null}
          <button
            type="button"
            onClick={onRandomSix}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-semibold text-amber-300 hover:border-amber-400/60"
          >
            <Shuffle className="h-3.5 w-3.5" />
            Random 6
          </button>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-2 sm:grid-cols-3 md:grid-cols-6">
        {teamIds.map((id, idx) => {
          const mon = id ? pokemonById.get(id) ?? null : null;
          const isLead = format === "DOUBLES" ? idx < 2 : idx === 0;
          const isFocused = focusedSlot === idx;

          return (
            <div
              key={idx}
              onClick={() => onFocusSlot(idx)}
              role="button"
              tabIndex={0}
              onKeyDown={(e) => {
                if (e.key === "Enter" || e.key === " ") {
                  e.preventDefault();
                  onFocusSlot(idx);
                }
              }}
              className={`relative flex cursor-pointer flex-col items-center rounded-xl border p-2.5 text-center transition ${
                isFocused
                  ? "border-amber-400 bg-amber-500/15 ring-2 ring-amber-400/40"
                  : mon
                    ? "border-slate-700/80 bg-slate-950/75 hover:border-slate-500"
                    : "border-dashed border-slate-700 bg-slate-950/40 hover:border-slate-500"
              }`}
            >
              <div className="flex w-full items-center justify-between">
                <span
                  className={`rounded px-1.5 py-0.5 font-mono text-[10px] font-bold ${
                    isLead
                      ? "bg-amber-400/20 text-amber-300"
                      : "bg-slate-800 text-slate-400"
                  }`}
                >
                  {isLead ? `LEAD ${idx + 1}` : `#${idx + 1}`}
                </span>
                {mon ? (
                  <button
                    type="button"
                    aria-label={`Remove slot ${idx + 1}`}
                    onClick={(e) => {
                      e.stopPropagation();
                      onRemoveSlot(idx);
                    }}
                    className="rounded p-0.5 text-slate-400 hover:bg-slate-800 hover:text-rose-300"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                ) : null}
              </div>

              {mon ? (
                <>
                  <img
                    src={mon.sprites.frontStatic}
                    alt={mon.name}
                    className="pixel-sprite mt-1 h-12 w-12 object-contain"
                  />
                  <span className="mt-1 w-full truncate text-xs font-semibold text-white">
                    {mon.name}
                  </span>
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
                </>
              ) : (
                <div className="flex h-20 items-center justify-center text-[11px] text-slate-500">
                  Pick Slot {idx + 1}
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
