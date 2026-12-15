"use client";

import { SlidersHorizontal } from "lucide-react";
import { NATURES } from "@/lib/typeColors";
import {
  AbilityCatalogItem,
  ItemCatalogItem,
  PokemonConfigDTO,
  StarterCatalogItem,
  StatBlock,
} from "@/types/battle";

interface CompetitiveSlotEditorProps {
  slotIndex: number;
  species: StarterCatalogItem | null;
  config: PokemonConfigDTO | null;
  abilities: AbilityCatalogItem[];
  items: ItemCatalogItem[];
  onChange: (updated: PokemonConfigDTO) => void;
}

const DEFAULT_EVS: StatBlock = { hp: 0, atk: 0, def: 0, spa: 0, spd: 0, spe: 0 };
const DEFAULT_IVS: StatBlock = { hp: 31, atk: 31, def: 31, spa: 31, spd: 31, spe: 31 };

const STAT_KEYS: { key: keyof StatBlock; label: string }[] = [
  { key: "hp", label: "HP" },
  { key: "atk", label: "Atk" },
  { key: "def", label: "Def" },
  { key: "spa", label: "SpA" },
  { key: "spd", label: "SpD" },
  { key: "spe", label: "Spe" },
];

export function CompetitiveSlotEditor({
  slotIndex,
  species,
  config,
  abilities,
  items,
  onChange,
}: CompetitiveSlotEditorProps) {
  if (!species || !config) {
    return (
      <div className="rounded-2xl border border-dashed border-slate-800 bg-slate-900/40 p-4 text-xs text-slate-500">
        Select a Pokémon in Party Slot #{slotIndex + 1} to customize its Ability,
        Held Item, Nature, and EVs.
      </div>
    );
  }

  const evs = config.evs ?? DEFAULT_EVS;
  const ivs = config.ivs ?? DEFAULT_IVS;
  const evTotal = STAT_KEYS.reduce((acc, s) => acc + (evs[s.key] ?? 0), 0);
  const remaining = Math.max(0, 510 - evTotal);

  const updateField = (patch: Partial<PokemonConfigDTO>) => {
    onChange({
      ...config,
      ...patch,
    });
  };

  const updateEv = (key: keyof StatBlock, nextRaw: number) => {
    const clamped = Math.max(0, Math.min(252, nextRaw));
    const otherTotal = evTotal - (evs[key] ?? 0);
    const maxAllowed = Math.min(252, 510 - otherTotal);
    const finalVal = Math.min(clamped, maxAllowed);
    updateField({
      evs: {
        ...evs,
        [key]: finalVal,
      },
    });
  };

  const applyEvPreset = (preset: "PHYS" | "SPEC" | "WALL" | "CLEAR") => {
    if (preset === "PHYS") {
      updateField({
        nature: "ADAMANT",
        evs: { hp: 4, atk: 252, def: 0, spa: 0, spd: 0, spe: 252 },
      });
    } else if (preset === "SPEC") {
      updateField({
        nature: "TIMID",
        evs: { hp: 4, atk: 0, def: 0, spa: 252, spd: 0, spe: 252 },
      });
    } else if (preset === "WALL") {
      updateField({
        nature: "BOLD",
        evs: { hp: 252, atk: 0, def: 252, spa: 0, spd: 4, spe: 0 },
      });
    } else {
      updateField({ nature: "HARDY", evs: { ...DEFAULT_EVS } });
    }
  };

  const abilityById = new Map(abilities.map((a) => [a.id, a]));
  const speciesAbilityIds = species.abilities ?? [];
  const formatSlug = (slug: string) =>
    slug
      .split("-")
      .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
      .join(" ");
  const activeAbilityId =
    config.abilityId && speciesAbilityIds.includes(config.abilityId)
      ? config.abilityId
      : speciesAbilityIds[0] ?? "";
  const activeAbilityMeta = abilityById.get(activeAbilityId);

  return (
    <div className="rounded-2xl border border-slate-800 bg-slate-900/80 p-4 space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <SlidersHorizontal className="h-4 w-4 text-amber-300" />
          <span className="text-xs font-bold uppercase tracking-wider text-amber-300">
            Competitive Setup · Slot #{slotIndex + 1} ({species.name})
          </span>
        </div>
        <div className="flex flex-wrap gap-1.5">
          <button
            type="button"
            onClick={() => applyEvPreset("PHYS")}
            className="rounded-md border border-slate-700 bg-slate-950 px-2 py-1 text-[11px] font-semibold text-slate-300 hover:border-amber-400/50 hover:text-amber-200"
          >
            Physical Sweeper
          </button>
          <button
            type="button"
            onClick={() => applyEvPreset("SPEC")}
            className="rounded-md border border-slate-700 bg-slate-950 px-2 py-1 text-[11px] font-semibold text-slate-300 hover:border-sky-400/50 hover:text-sky-200"
          >
            Special Sweeper
          </button>
          <button
            type="button"
            onClick={() => applyEvPreset("WALL")}
            className="rounded-md border border-slate-700 bg-slate-950 px-2 py-1 text-[11px] font-semibold text-slate-300 hover:border-emerald-400/50 hover:text-emerald-200"
          >
            Bulky Wall
          </button>
          <button
            type="button"
            onClick={() => applyEvPreset("CLEAR")}
            className="rounded-md border border-slate-800 bg-slate-950 px-2 py-1 text-[11px] text-slate-400 hover:text-white"
          >
            Reset
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
        <label className="space-y-1 text-xs">
          <span className="block font-semibold text-slate-300">Ability</span>
          <select
            value={activeAbilityId}
            onChange={(e) => updateField({ abilityId: e.target.value || null })}
            aria-label="Ability"
            className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white focus:border-amber-400 focus:outline-none"
          >
            {speciesAbilityIds.length === 0 ? (
              <option value="">None</option>
            ) : (
              speciesAbilityIds.map((abId) => {
                const meta = abilityById.get(abId);
                return (
                  <option key={abId} value={abId}>
                    {meta ? meta.name : `${formatSlug(abId)} (Passive)`}
                  </option>
                );
              })
            )}
          </select>
          {activeAbilityMeta ? (
            <span className="block text-[11px] text-slate-400">
              {activeAbilityMeta.description}
            </span>
          ) : null}
        </label>

        <label className="space-y-1 text-xs">
          <span className="block font-semibold text-slate-300">Held Item</span>
          <select
            value={config.itemId ?? ""}
            onChange={(e) => updateField({ itemId: e.target.value || null })}
            className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white focus:border-amber-400 focus:outline-none"
          >
            <option value="">No Item</option>
            {items.map((it) => (
              <option key={it.id} value={it.id}>
                {it.name}
              </option>
            ))}
          </select>
        </label>

        <label className="space-y-1 text-xs">
          <span className="block font-semibold text-slate-300">Nature</span>
          <select
            value={config.nature ?? "HARDY"}
            onChange={(e) => updateField({ nature: e.target.value })}
            className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3 py-2 text-xs text-white focus:border-amber-400 focus:outline-none"
          >
            {NATURES.map((n) => (
              <option key={n.id} value={n.id}>
                {n.label}
              </option>
            ))}
          </select>
        </label>
      </div>

      {/* EVs */}
      <div className="rounded-xl border border-slate-800 bg-slate-950/75 p-3">
        <div className="mb-2 flex items-center justify-between text-xs">
          <span className="font-semibold text-slate-300">EV Spread (0–252)</span>
          <span className="font-mono text-slate-400">
            Used:{" "}
            <strong className={remaining === 0 ? "text-amber-300" : "text-emerald-300"}>
              {evTotal}
            </strong>{" "}
            / 510 ({remaining} left)
          </span>
        </div>
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 md:grid-cols-3">
          {STAT_KEYS.map(({ key, label }) => {
            const val = evs[key] ?? 0;
            const ivVal = ivs[key] ?? 31;
            return (
              <div key={key} className="flex items-center gap-2 text-xs">
                <span className="w-8 font-mono font-bold text-slate-300">{label}</span>
                <input
                  type="range"
                  min={0}
                  max={252}
                  step={4}
                  value={val}
                  onChange={(e) => updateEv(key, Number(e.target.value))}
                  aria-label={`${label} EV`}
                  className="flex-1 accent-amber-400"
                />
                <span className="w-8 text-right font-mono text-slate-200">{val}</span>
                <input
                  type="number"
                  min={0}
                  max={31}
                  value={ivVal}
                  onChange={(e) =>
                    updateField({
                      ivs: {
                        ...ivs,
                        [key]: Math.max(0, Math.min(31, Number(e.target.value) || 0)),
                      },
                    })
                  }
                  title={`${label} IV (0-31)`}
                  aria-label={`${label} IV`}
                  className="w-11 rounded border border-slate-700 bg-slate-900 px-1 py-0.5 text-center font-mono text-[11px] text-slate-300"
                />
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
