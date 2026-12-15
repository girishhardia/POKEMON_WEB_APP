"use client";

import { Suspense, useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { ArrowLeft, BookmarkPlus, History, Sparkles, Trash2 } from "lucide-react";
import {
  createBattle,
  deleteTeamPreset,
  fetchAbilities,
  fetchAllPokemon,
  fetchItems,
  fetchSavedTeams,
  joinBattle,
  pickRandomTeamIds,
  saveBattleSession,
  saveTeamPreset,
} from "@/lib/api";
import {
  AbilityCatalogItem,
  BattleFormat,
  ItemCatalogItem,
  PokemonConfigDTO,
  StarterCatalogItem,
  TeamPresetDTO,
} from "@/types/battle";
import { PokemonPicker } from "@/components/lobby/PokemonPicker";
import { TeamDock } from "@/components/lobby/TeamDock";
import { CompetitiveSlotEditor } from "@/components/lobby/CompetitiveSlotEditor";
import {
  LobbyActionMode,
  ModeSelector,
} from "@/components/lobby/ModeSelector";

function defaultConfig(speciesId: string, abilities?: string[]): PokemonConfigDTO {
  return {
    speciesId,
    abilityId: abilities && abilities.length > 0 ? abilities[0] : null,
    itemId: null,
    nature: "HARDY",
    ivs: { hp: 31, atk: 31, def: 31, spa: 31, spd: 31, spe: 31 },
    evs: { hp: 0, atk: 0, def: 0, spa: 0, spd: 0, spe: 0 },
  };
}

function SelectContent() {
  const router = useRouter();
  const searchParams = useSearchParams();

  const [pokemonList, setPokemonList] = useState<StarterCatalogItem[]>([]);
  const [abilities, setAbilities] = useState<AbilityCatalogItem[]>([]);
  const [items, setItems] = useState<ItemCatalogItem[]>([]);
  const [savedTeams, setSavedTeams] = useState<TeamPresetDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [format, setFormat] = useState<BattleFormat>("SINGLES");
  const [teamConfigs, setTeamConfigs] = useState<(PokemonConfigDTO | null)[]>([
    defaultConfig("charmander", ["blaze"]),
    null,
    null,
    null,
    null,
    null,
  ]);
  const [focusedSlot, setFocusedSlot] = useState<number>(1);
  const [inspectedId, setInspectedId] = useState<string>("charmander");

  const [teamNameInput, setTeamNameInput] = useState("");
  const [savingTeam, setSavingTeam] = useState(false);

  const [actionMode, setActionMode] = useState<LobbyActionMode>("PVE");
  const [roomCode, setRoomCode] = useState("");
  const [opponentPokemonId, setOpponentPokemonId] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | null>(null);

  useEffect(() => {
    const joinParam = searchParams.get("join");
    const modeParam = searchParams.get("mode");
    const formatParam = searchParams.get("format");
    if (formatParam === "DOUBLES" || formatParam === "SINGLES") {
      setFormat(formatParam);
    }
    if (joinParam && joinParam.trim().length > 0) {
      setActionMode("PVP_JOIN");
      setRoomCode(joinParam.trim().toUpperCase().slice(0, 6));
    } else if (modeParam === "PVP") {
      setActionMode("PVP_CREATE");
    } else if (modeParam === "PVE") {
      setActionMode("PVE");
    }
  }, [searchParams]);

  useEffect(() => {
    let active = true;
    Promise.all([
      fetchAllPokemon(),
      fetchAbilities(),
      fetchItems(),
      fetchSavedTeams().catch(() => [] as TeamPresetDTO[]),
    ])
      .then(([pokes, abs, its, teams]) => {
        if (!active) return;
        setPokemonList(pokes);
        setAbilities(abs);
        setItems(its);
        setSavedTeams(teams);
        setLoading(false);
      })
      .catch((err: unknown) => {
        if (!active) return;
        setLoadError(
          err instanceof Error
            ? err.message
            : "Could not reach backend catalog API."
        );
        setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const pokemonById = useMemo(
    () => new Map(pokemonList.map((p) => [p.id, p])),
    [pokemonList]
  );

  const teamIds = useMemo(
    () => teamConfigs.map((c) => c?.speciesId ?? null),
    [teamConfigs]
  );

  const handleSelectPokemon = (id: string) => {
    setInspectedId(id);
    const sp = pokemonById.get(id);
    setTeamConfigs((prev) => {
      const next = [...prev];
      const emptyIdx = next.indexOf(null);
      const writeIdx = next[focusedSlot] === null ? focusedSlot : (emptyIdx !== -1 ? emptyIdx : focusedSlot);
      next[writeIdx] = defaultConfig(id, sp?.abilities);
      const nextEmpty = next.indexOf(null);
      setFocusedSlot(nextEmpty !== -1 ? nextEmpty : writeIdx);
      return next;
    });
  };

  const handleRemoveSlot = (slot: number) => {
    setTeamConfigs((prev) => {
      const next = [...prev];
      next[slot] = null;
      return next;
    });
    setFocusedSlot(slot);
  };

  const handleRandomSix = () => {
    const randomSix = pickRandomTeamIds(pokemonList, 6);
    setTeamConfigs(
      randomSix.map((id) => defaultConfig(id, pokemonById.get(id)?.abilities))
    );
    if (randomSix[0]) setInspectedId(randomSix[0]);
    setFocusedSlot(0);
  };

  const handleAutoFill = () => {
    const existing = new Set(teamIds.filter((id): id is string => Boolean(id)));
    const pool = pickRandomTeamIds(
      pokemonList.filter((p) => !existing.has(p.id)),
      6
    );
    let cursor = 0;
    setTeamConfigs((prev) =>
      prev.map((slot) => {
        if (slot) return slot;
        const pick = pool[cursor++] ?? pokemonList[0]?.id;
        return pick ? defaultConfig(pick, pokemonById.get(pick)?.abilities) : null;
      })
    );
  };

  const finalTeamConfigs = teamConfigs.filter((c): c is PokemonConfigDTO => Boolean(c));
  const teamReady = finalTeamConfigs.length === 6;

  const handleSavePreset = async () => {
    if (!teamReady || !teamNameInput.trim()) return;
    setSavingTeam(true);
    setSubmitError(null);
    try {
      const saved = await saveTeamPreset({
        name: teamNameInput.trim(),
        format,
        slots: finalTeamConfigs,
      });
      setSavedTeams((prev) => [saved, ...prev]);
      setTeamNameInput("");
    } catch (err: unknown) {
      setSubmitError(err instanceof Error ? err.message : "Failed to save team.");
    } finally {
      setSavingTeam(false);
    }
  };

  const handleLoadPreset = (preset: TeamPresetDTO) => {
    setFormat(preset.format);
    const padded: (PokemonConfigDTO | null)[] = Array.from({ length: 6 }, (_, i) =>
      preset.slots[i] ?? null
    );
    setTeamConfigs(padded);
    if (padded[0]) setInspectedId(padded[0].speciesId);
    setFocusedSlot(0);
  };

  const handleDeletePreset = async (id: string) => {
    try {
      await deleteTeamPreset(id);
      setSavedTeams((prev) => prev.filter((t) => t.id !== id));
    } catch {
      // ignore
    }
  };

  const handleStart = async () => {
    if (!teamReady) return;
    setSubmitting(true);
    setSubmitError(null);
    try {
      const response =
        actionMode === "PVP_JOIN"
          ? await joinBattle({
              roomCode: roomCode.trim().toUpperCase(),
              teamConfigs: finalTeamConfigs,
            })
          : await createBattle({
              mode: actionMode === "PVE" ? "PVE" : "PVP",
              format,
              teamConfigs: finalTeamConfigs,
              opponentStarterId:
                actionMode === "PVE" && opponentPokemonId
                  ? opponentPokemonId
                  : undefined,
            });

      saveBattleSession({
        battleId: response.battleId,
        playerToken: response.playerToken,
        side: response.side,
        mode: response.mode,
        roomCode: response.roomCode,
      });

      router.push(`/battle/${response.battleId}`);
    } catch (err: unknown) {
      setSubmitError(
        err instanceof Error ? err.message : "Failed to enter battle."
      );
      setSubmitting(false);
    }
  };

  const focusedConfig = teamConfigs[focusedSlot] ?? null;
  const focusedSpecies = focusedConfig
    ? pokemonById.get(focusedConfig.speciesId) ?? null
    : null;

  return (
    <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6 space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <Link
            href="/"
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-800 bg-slate-900 px-3.5 py-2 text-xs font-semibold text-slate-300 hover:border-slate-600 hover:text-white"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to Home
          </Link>
          <Link
            href="/history"
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-800 bg-slate-900 px-3.5 py-2 text-xs font-semibold text-slate-300 hover:border-slate-600 hover:text-white"
          >
            <History className="h-3.5 w-3.5" />
            Match History
          </Link>
        </div>
        <div className="inline-flex items-center gap-2 rounded-full border border-amber-400/30 bg-amber-500/10 px-3 py-1 text-xs font-semibold uppercase tracking-wider text-amber-300">
          <Sparkles className="h-3.5 w-3.5" />
          Gen 1–9 Competitive Builder
        </div>
      </div>

      <header>
        <h1 className="text-3xl font-extrabold tracking-tight text-white sm:text-4xl">
          Build Your 6-Pokémon Team
        </h1>
        <p className="mt-1 text-sm text-slate-400">
          Draft 6 Pokémon across Gen 1–9, tune Abilities, Held Items, Natures &amp; EVs,
          and save your squad for 1v1 or 2v2 battles.
        </p>
      </header>

      {loading ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          {[0, 1, 2].map((idx) => (
            <div
              key={idx}
              className="h-80 animate-pulse rounded-2xl border border-slate-800 bg-slate-900/60"
            />
          ))}
        </div>
      ) : loadError ? (
        <div className="rounded-2xl border border-rose-500/40 bg-rose-500/10 p-6 text-center text-rose-200">
          <p className="font-semibold">Backend Catalog Unavailable</p>
          <p className="mt-1 text-sm text-rose-300">{loadError}</p>
        </div>
      ) : (
        <div className="space-y-6">
          <TeamDock
            format={format}
            teamIds={teamIds}
            focusedSlot={focusedSlot}
            pokemonById={pokemonById}
            onFocusSlot={(slot) => {
              setFocusedSlot(slot);
              const id = teamIds[slot];
              if (id) setInspectedId(id);
            }}
            onRemoveSlot={handleRemoveSlot}
            onRandomSix={handleRandomSix}
            onAutoFill={handleAutoFill}
          />

          <CompetitiveSlotEditor
            slotIndex={focusedSlot}
            species={focusedSpecies}
            config={focusedConfig}
            abilities={abilities}
            items={items}
            onChange={(updated) =>
              setTeamConfigs((prev) =>
                prev.map((c, idx) => (idx === focusedSlot ? updated : c))
              )
            }
          />

          {/* Saved Team Presets Bar */}
          <div className="rounded-2xl border border-slate-800 bg-slate-900/75 p-4 space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-bold uppercase tracking-wider text-slate-300">
                Saved Squad Presets ({savedTeams.length})
              </span>
              <div className="flex items-center gap-2">
                <input
                  type="text"
                  value={teamNameInput}
                  onChange={(e) => setTeamNameInput(e.target.value)}
                  placeholder="Squad name..."
                  maxLength={50}
                  className="rounded-xl border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs text-white placeholder:text-slate-500 focus:border-amber-400 focus:outline-none"
                />
                <button
                  type="button"
                  disabled={!teamReady || !teamNameInput.trim() || savingTeam}
                  onClick={() => void handleSavePreset()}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-emerald-400/40 bg-emerald-500/20 px-3 py-1.5 text-xs font-semibold text-emerald-200 hover:bg-emerald-500/30 disabled:cursor-not-allowed disabled:opacity-45"
                >
                  <BookmarkPlus className="h-3.5 w-3.5" />
                  Save Team
                </button>
              </div>
            </div>

            {savedTeams.length > 0 ? (
              <div className="flex flex-wrap gap-2">
                {savedTeams.map((preset) => (
                  <div
                    key={preset.id}
                    className="flex items-center gap-1.5 rounded-xl border border-slate-700 bg-slate-950/80 px-3 py-1.5 text-xs"
                  >
                    <button
                      type="button"
                      onClick={() => handleLoadPreset(preset)}
                      className="font-semibold text-amber-200 hover:text-amber-100"
                    >
                      {preset.name} ({preset.format === "DOUBLES" ? "2v2" : "1v1"})
                    </button>
                    <button
                      type="button"
                      aria-label={`Delete preset ${preset.name}`}
                      onClick={() => void handleDeletePreset(preset.id)}
                      className="text-slate-500 hover:text-rose-400"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            ) : (
              <p className="text-xs text-slate-500">
                No saved presets yet. Fill all 6 slots and enter a name to save one!
              </p>
            )}
          </div>

          <section aria-label="Pokémon selection">
            <PokemonPicker
              pokemon={pokemonList}
              selectedId={inspectedId}
              onSelect={handleSelectPokemon}
            />
          </section>

          <section aria-label="Battle mode">
            <h2 className="mb-3 text-sm font-semibold uppercase tracking-wider text-slate-300">
              Format, Mode &amp; Start
            </h2>
            <ModeSelector
              format={format}
              onFormatChange={setFormat}
              actionMode={actionMode}
              onActionModeChange={(m) => {
                setActionMode(m);
                setSubmitError(null);
              }}
              roomCode={roomCode}
              onRoomCodeChange={setRoomCode}
              opponentStarterId={opponentPokemonId}
              onOpponentStarterIdChange={setOpponentPokemonId}
              starters={pokemonList}
              teamReady={teamReady}
              submitting={submitting}
              onSubmit={handleStart}
              error={submitError}
            />
          </section>
        </div>
      )}
    </main>
  );
}

export default function SelectPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-6xl px-4 py-16 text-center text-slate-400">
          Loading Team Builder...
        </div>
      }
    >
      <SelectContent />
    </Suspense>
  );
}
