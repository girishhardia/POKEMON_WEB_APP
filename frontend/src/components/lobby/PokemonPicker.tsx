"use client";

import { useMemo, useState } from "react";
import { Search, Shuffle } from "lucide-react";
import { getTypeTheme } from "@/lib/typeColors";
import { PokemonType, StarterCatalogItem } from "@/types/battle";

interface PokemonPickerProps {
  pokemon: StarterCatalogItem[];
  selectedId: string;
  onSelect: (id: string) => void;
}

const FILTER_TYPES: ("ALL" | PokemonType)[] = [
  "ALL",
  "GRASS",
  "FIRE",
  "WATER",
  "ELECTRIC",
  "NORMAL",
  "PSYCHIC",
  "FIGHTING",
  "POISON",
  "GROUND",
  "FLYING",
  "BUG",
  "ROCK",
  "GHOST",
  "ICE",
  "DRAGON",
  "DARK",
  "STEEL",
  "FAIRY",
];

const GEN_FILTERS: { gen: number | "ALL"; label: string }[] = [
  { gen: "ALL", label: "All Gens" },
  { gen: 1, label: "Gen 1" },
  { gen: 2, label: "Gen 2" },
  { gen: 3, label: "Gen 3" },
  { gen: 4, label: "Gen 4" },
  { gen: 5, label: "Gen 5" },
  { gen: 6, label: "Gen 6" },
  { gen: 7, label: "Gen 7" },
  { gen: 8, label: "Gen 8" },
  { gen: 9, label: "Gen 9" },
];

export function PokemonPicker({
  pokemon,
  selectedId,
  onSelect,
}: PokemonPickerProps) {
  const [query, setQuery] = useState("");
  const [typeFilter, setTypeFilter] = useState<"ALL" | PokemonType>("ALL");
  const [genFilter, setGenFilter] = useState<number | "ALL">("ALL");

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return pokemon.filter((p) => {
      const matchesGen =
        genFilter === "ALL" || (p.generation ?? 1) === genFilter;
      if (!matchesGen) return false;
      const matchesType =
        typeFilter === "ALL" || p.types.includes(typeFilter);
      if (!matchesType) return false;
      if (!q) return true;
      const dexStr = String(p.dexNumber).padStart(3, "0");
      return (
        p.name.toLowerCase().includes(q) ||
        p.id.includes(q) ||
        String(p.dexNumber) === q ||
        dexStr.includes(q)
      );
    });
  }, [pokemon, query, typeFilter, genFilter]);

  const selected = useMemo(
    () => pokemon.find((p) => p.id === selectedId) ?? pokemon[0] ?? null,
    [pokemon, selectedId]
  );

  const pickRandom = () => {
    const pool = filtered.length > 0 ? filtered : pokemon;
    if (pool.length === 0) return;
    const pick = pool[Math.floor(Math.random() * pool.length)];
    onSelect(pick.id);
  };

  return (
    <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
      {/* Left: Search + Gen Filter + Type Filter + Gen 1-9 Pokédex Grid */}
      <div className="lg:col-span-8 flex flex-col rounded-2xl border border-slate-800 bg-slate-900/75 p-4 backdrop-blur">
        <div className="flex flex-col gap-2.5 sm:flex-row sm:items-center sm:justify-between">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search Gen 1–9 Pokédex by name or # (e.g. Garchomp, 445)..."
              aria-label="Search Pokédex"
              className="w-full rounded-xl border border-slate-700 bg-slate-950/90 py-2 pl-9 pr-3 text-sm text-white placeholder:text-slate-500 focus:border-amber-400 focus:outline-none"
            />
          </div>

          <button
            type="button"
            onClick={pickRandom}
            className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2 text-xs font-semibold text-amber-300 hover:border-amber-400/60 hover:bg-slate-900"
          >
            <Shuffle className="h-3.5 w-3.5" />
            Random
          </button>
        </div>

        {/* Generation Filter */}
        <div className="mt-3 flex flex-wrap gap-1.5">
          {GEN_FILTERS.map((item) => {
            const active = genFilter === item.gen;
            return (
              <button
                key={String(item.gen)}
                type="button"
                onClick={() => setGenFilter(item.gen)}
                className={`rounded-lg border px-2.5 py-1 text-[11px] font-bold transition ${
                  active
                    ? "border-sky-400 bg-sky-400 text-slate-950"
                    : "border-slate-700 bg-slate-950 text-slate-300 hover:border-slate-500"
                }`}
              >
                {item.label}
              </button>
            );
          })}
        </div>

        {/* Type Filter */}
        <div className="mt-2 flex flex-wrap gap-1.5">
          {FILTER_TYPES.map((t) => {
            const active = typeFilter === t;
            return (
              <button
                key={t}
                type="button"
                onClick={() => setTypeFilter(t)}
                className={`rounded-full border px-2.5 py-0.5 text-[11px] font-semibold transition ${
                  active
                    ? "border-amber-400 bg-amber-400 text-slate-950"
                    : t === "ALL"
                      ? "border-slate-700 bg-slate-950 text-slate-300 hover:border-slate-500"
                      : `${getTypeTheme(t).badge} opacity-80 hover:opacity-100`
                }`}
              >
                {t}
              </button>
            );
          })}
        </div>

        <div className="mt-3 flex items-center justify-between text-xs text-slate-400">
          <span>
            Showing <strong className="text-slate-200">{filtered.length}</strong> of{" "}
            {pokemon.length} Pokémon
          </span>
          {query || typeFilter !== "ALL" || genFilter !== "ALL" ? (
            <button
              type="button"
              onClick={() => {
                setQuery("");
                setTypeFilter("ALL");
                setGenFilter("ALL");
              }}
              className="text-amber-300 hover:underline"
            >
              Clear filters
            </button>
          ) : null}
        </div>

        <div className="mt-2.5 grid max-h-[430px] grid-cols-3 gap-2 overflow-y-auto pr-1 sm:grid-cols-4 md:grid-cols-5">
          {filtered.length === 0 ? (
            <div className="col-span-full py-12 text-center text-sm text-slate-500">
              No Pokémon matched your search.
            </div>
          ) : (
            filtered.map((p) => {
              const isSelected = p.id === selectedId;
              return (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => onSelect(p.id)}
                  aria-pressed={isSelected}
                  className={`group flex flex-col items-center rounded-xl border p-2.5 text-center transition ${
                    isSelected
                      ? "border-amber-400 bg-amber-500/15 ring-2 ring-amber-400/40"
                      : "border-slate-800/90 bg-slate-950/60 hover:border-slate-600 hover:bg-slate-900"
                  }`}
                >
                  <div className="flex w-full items-center justify-between font-mono text-[10px] text-slate-500">
                    <span>#{String(p.dexNumber).padStart(3, "0")}</span>
                    <span>G{p.generation ?? 1}</span>
                  </div>
                  <img
                    src={p.sprites.frontStatic}
                    alt={p.name}
                    loading="lazy"
                    className="pixel-sprite h-14 w-14 object-contain transition-transform group-hover:scale-110"
                  />
                  <span className="mt-1 w-full truncate text-xs font-semibold text-white">
                    {p.name}
                  </span>
                  <div className="mt-1 flex flex-wrap justify-center gap-1">
                    {p.types.map((t) => (
                      <span
                        key={t}
                        className={`rounded px-1 py-0.2 text-[9px] font-bold border ${getTypeTheme(t).badge}`}
                      >
                        {t}
                      </span>
                    ))}
                  </div>
                </button>
              );
            })
          )}
        </div>
      </div>

      {/* Right: Selected Partner Spotlight */}
      <div className="lg:col-span-4">
        {selected ? (
          <div className="flex h-full flex-col justify-between rounded-2xl border border-amber-400/40 bg-slate-900/90 p-5 shadow-xl shadow-amber-500/10">
            <div>
              <div className="flex items-center justify-between gap-2">
                <span className="font-mono text-xs font-semibold text-amber-300">
                  GEN {selected.generation ?? 1} · #{String(selected.dexNumber).padStart(3, "0")}
                </span>
                <div className="flex gap-1.5">
                  {selected.types.map((t) => (
                    <span
                      key={t}
                      className={`rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${getTypeTheme(t).badge}`}
                    >
                      {t}
                    </span>
                  ))}
                </div>
              </div>

              <div className="my-4 flex h-32 items-center justify-center rounded-xl border border-slate-800 bg-gradient-to-b from-slate-800/70 to-slate-950/80">
                <img
                  src={selected.sprites.frontAnimated}
                  alt={selected.name}
                  onError={(e) => {
                    e.currentTarget.src = selected.sprites.frontStatic;
                  }}
                  className="pixel-sprite h-24 w-24 object-contain"
                />
              </div>

              <div className="flex items-baseline justify-between">
                <h3 className="text-2xl font-extrabold text-white">
                  {selected.name}
                </h3>
                <span className="font-mono text-xs text-slate-400">Lv. 50</span>
              </div>

              <div className="mt-3 grid grid-cols-3 gap-1.5 rounded-xl bg-slate-950/80 p-2.5 font-mono text-xs text-slate-200 border border-slate-800">
                <div>HP {selected.level50Stats.hp}</div>
                <div>ATK {selected.level50Stats.atk}</div>
                <div>DEF {selected.level50Stats.def}</div>
                <div>SPA {selected.level50Stats.spa}</div>
                <div>SPD {selected.level50Stats.spd}</div>
                <div>SPE {selected.level50Stats.spe}</div>
              </div>
            </div>

            <div className="mt-4 border-t border-slate-800 pt-3">
              <div className="mb-2 text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                Battle Moveset
              </div>
              <div className="grid grid-cols-1 gap-1.5">
                {selected.moves.map((m) => (
                  <div
                    key={m.id}
                    className="flex items-center justify-between rounded-lg border border-slate-800 bg-slate-950/80 px-2.5 py-1.5 text-xs"
                  >
                    <div className="flex items-center gap-2 min-w-0">
                      <span
                        className={`rounded px-1.5 py-0.5 text-[10px] font-bold border ${getTypeTheme(m.type).badge}`}
                      >
                        {m.type}
                      </span>
                      <span className="truncate font-semibold text-slate-100">
                        {m.name}
                      </span>
                    </div>
                    <span className="font-mono text-[11px] text-slate-400 shrink-0 ml-2">
                      {m.power > 0 ? `PWR ${m.power}` : m.category}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        ) : null}
      </div>
    </div>
  );
}
