"use client";

import { PokemonStateDTO, StatType, StatusCondition } from "@/types/battle";
import { getTypeTheme, hpColorClass } from "@/lib/typeColors";

interface HealthBarProps {
  pokemon: PokemonStateDTO;
  label: string;
  isReady?: boolean;
  compact?: boolean;
}

const STAT_LABELS: Partial<Record<StatType, string>> = {
  ATK: "ATK",
  DEF: "DEF",
  SPA: "SPA",
  SPD: "SPD",
  SPE: "SPE",
  ACCURACY: "ACC",
  EVASION: "EVA",
};

function StatusPill({ status }: { status: StatusCondition }) {
  if (status === "NONE") return null;
  const config: Record<Exclude<StatusCondition, "NONE">, { text: string; styles: string }> = {
    BURN: {
      text: "BRN",
      styles: "bg-orange-500/25 text-orange-200 border-orange-400/50",
    },
    POISON: {
      text: "PSN",
      styles: "bg-purple-500/25 text-purple-200 border-purple-400/50",
    },
    BADLY_POISONED: {
      text: "TOX",
      styles: "bg-fuchsia-600/25 text-fuchsia-200 border-fuchsia-400/50",
    },
    PARALYSIS: {
      text: "PAR",
      styles: "bg-amber-400/25 text-amber-200 border-amber-300/50",
    },
    SLEEP: {
      text: "SLP",
      styles: "bg-indigo-500/25 text-indigo-200 border-indigo-400/50",
    },
    FREEZE: {
      text: "FRZ",
      styles: "bg-cyan-400/25 text-cyan-200 border-cyan-300/50",
    },
  };
  const { text, styles } = config[status];
  return (
    <span className={`rounded px-1.5 py-0.5 font-mono text-[10px] font-bold border ${styles}`}>
      {text}
    </span>
  );
}

export function HealthBar({ pokemon, label, isReady, compact = false }: HealthBarProps) {
  const ratio = pokemon.maxHp > 0 ? Math.max(0, pokemon.currentHp / pokemon.maxHp) : 0;
  const percent = Math.round(ratio * 100);
  const activeStages = Object.entries(pokemon.stages ?? {}).filter(
    ([, val]) => typeof val === "number" && val !== 0
  ) as [StatType, number][];

  return (
    <div
      className={`w-full min-w-0 rounded-2xl border border-slate-700/80 bg-slate-950/90 shadow-xl backdrop-blur ${
        compact ? "p-2.5 sm:p-3" : "max-w-[290px] p-3.5"
      }`}
    >
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-1.5 min-w-0">
          <span className="truncate text-[10px] font-semibold uppercase tracking-wider text-slate-400">
            {label}
          </span>
          {isReady ? (
            <span className="shrink-0 rounded-full bg-emerald-500/20 px-1.5 py-0.5 text-[9px] font-semibold text-emerald-300 border border-emerald-400/40">
              Locked
            </span>
          ) : null}
        </div>
        <span className="shrink-0 font-mono text-[11px] font-semibold text-slate-300">
          Lv.{pokemon.level}
        </span>
      </div>

      <div className="mt-1 flex flex-wrap items-center justify-between gap-1.5">
        <div className="flex items-center gap-1.5 min-w-0">
          <span
            className={`truncate font-bold text-white ${
              compact ? "text-sm" : "text-base"
            }`}
          >
            {pokemon.name}
          </span>
          <StatusPill status={pokemon.status} />
          {pokemon.confused ? (
            <span className="shrink-0 rounded px-1.5 py-0.5 font-mono text-[9px] font-bold border border-pink-400/50 bg-pink-500/20 text-pink-200">
              CONF
            </span>
          ) : null}
        </div>
        <div className="flex flex-wrap gap-1 shrink-0">
          {pokemon.types.map((t) => (
            <span
              key={t}
              className={`rounded px-1.5 py-0.5 text-[9px] font-bold border ${getTypeTheme(t).badge}`}
            >
              {t}
            </span>
          ))}
        </div>
      </div>

      <div className="mt-2">
        <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-800 p-0.5 border border-slate-700">
          <div
            className={`h-full rounded-full transition-all duration-500 ease-out ${hpColorClass(ratio)}`}
            style={{ width: `${percent}%` }}
          />
        </div>
        <div className="mt-1 flex items-center justify-between font-mono text-[11px] text-slate-300">
          <span>HP</span>
          <span>
            {pokemon.currentHp} / {pokemon.maxHp}
          </span>
        </div>
      </div>

      {(pokemon.abilityId || pokemon.itemId || activeStages.length > 0) ? (
        <div className="mt-1.5 flex flex-wrap gap-1">
          {pokemon.abilityId ? (
            <span className="rounded border border-indigo-400/30 bg-indigo-500/15 px-1.5 py-0.5 text-[10px] font-semibold text-indigo-200">
              {pokemon.abilityId.replace(/-/g, " ")}
            </span>
          ) : null}
          {pokemon.itemId ? (
            <span
              className={`rounded border px-1.5 py-0.5 text-[10px] font-semibold ${
                pokemon.itemConsumed
                  ? "border-slate-700 bg-slate-900 text-slate-500 line-through"
                  : "border-emerald-400/30 bg-emerald-500/15 text-emerald-200"
              }`}
            >
              {pokemon.itemId.replace(/-/g, " ")}
            </span>
          ) : null}
          {activeStages.map(([stat, stage]) => (
            <span
              key={stat}
              className={`rounded px-1.5 py-0.5 font-mono text-[10px] font-semibold border ${
                stage > 0
                  ? "border-sky-400/40 bg-sky-500/15 text-sky-200"
                  : "border-rose-400/40 bg-rose-500/15 text-rose-200"
              }`}
            >
              {STAT_LABELS[stat] ?? stat} {stage > 0 ? `+${stage}` : stage}
            </span>
          ))}
        </div>
      ) : null}
    </div>
  );
}
