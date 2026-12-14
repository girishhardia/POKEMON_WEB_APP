"use client";

import { Suspense, useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { ArrowLeft, Sparkles } from "lucide-react";
import {
  createBattle,
  fetchAllPokemon,
  joinBattle,
  pickRandomTeamIds,
  saveBattleSession,
} from "@/lib/api";
import { BattleFormat, StarterCatalogItem } from "@/types/battle";
import { PokemonPicker } from "@/components/lobby/PokemonPicker";
import { TeamDock } from "@/components/lobby/TeamDock";
import {
  LobbyActionMode,
  ModeSelector,
} from "@/components/lobby/ModeSelector";

function SelectContent() {
  const router = useRouter();
  const searchParams = useSearchParams();

  const [pokemonList, setPokemonList] = useState<StarterCatalogItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [format, setFormat] = useState<BattleFormat>("SINGLES");
  const [teamIds, setTeamIds] = useState<(string | null)[]>([
    "charmander",
    null,
    null,
    null,
    null,
    null,
  ]);
  const [focusedSlot, setFocusedSlot] = useState<number>(1);
  const [inspectedId, setInspectedId] = useState<string>("charmander");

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
    fetchAllPokemon()
      .then((data) => {
        if (!active) return;
        setPokemonList(data);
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

  const handleSelectPokemon = (id: string) => {
    setInspectedId(id);
    setTeamIds((prev) => {
      const next = [...prev];
      const targetSlot = next[focusedSlot] === null ? focusedSlot : next.indexOf(null);
      const writeIdx = targetSlot !== -1 ? targetSlot : focusedSlot;
      next[writeIdx] = id;
      const nextEmpty = next.indexOf(null);
      setFocusedSlot(nextEmpty !== -1 ? nextEmpty : (writeIdx + 1) % 6);
      return next;
    });
  };

  const handleRemoveSlot = (slot: number) => {
    setTeamIds((prev) => {
      const next = [...prev];
      next[slot] = null;
      return next;
    });
    setFocusedSlot(slot);
  };

  const handleRandomSix = () => {
    const randomSix = pickRandomTeamIds(pokemonList, 6);
    setTeamIds(randomSix);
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
    setTeamIds((prev) =>
      prev.map((slot) => (slot ? slot : pool[cursor++] ?? pokemonList[0]?.id ?? null))
    );
  };

  const finalTeamIds = teamIds.filter((id): id is string => Boolean(id));
  const teamReady = finalTeamIds.length === 6;

  const handleStart = async () => {
    if (!teamReady) return;
    setSubmitting(true);
    setSubmitError(null);
    try {
      const response =
        actionMode === "PVP_JOIN"
          ? await joinBattle({
              roomCode: roomCode.trim().toUpperCase(),
              teamIds: finalTeamIds,
            })
          : await createBattle({
              mode: actionMode === "PVE" ? "PVE" : "PVP",
              format,
              teamIds: finalTeamIds,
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

  return (
    <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6 space-y-6">
      <div className="flex items-center justify-between">
        <Link
          href="/"
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-800 bg-slate-900 px-3.5 py-2 text-xs font-semibold text-slate-300 hover:border-slate-600 hover:text-white"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          Back to Home
        </Link>
        <div className="inline-flex items-center gap-2 rounded-full border border-amber-400/30 bg-amber-500/10 px-3 py-1 text-xs font-semibold uppercase tracking-wider text-amber-300">
          <Sparkles className="h-3.5 w-3.5" />
          6-Pokémon Team Builder
        </div>
      </div>

      <header>
        <h1 className="text-3xl font-extrabold tracking-tight text-white sm:text-4xl">
          Build Your 6-Pokémon Team
        </h1>
        <p className="mt-1 text-sm text-slate-400">
          Pick 6 Kanto Pokémon (or click Auto-Fill / Random 6), then select 1v1
          Singles or 2v2 Doubles.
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
              onSubmit={() => void handleStart()}
              error={submitError}
            />
          </section>
        </div>
      )}
    </main>
  );
}

export default function SelectPokemonPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-6xl px-4 py-12 text-center text-slate-400">
          Loading Kanto Pokédex...
        </div>
      }
    >
      <SelectContent />
    </Suspense>
  );
}
