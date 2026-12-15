"use client";

import { Suspense, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Bot, Check, Copy, History, Sparkles, Swords, Users, Wifi, Zap } from "lucide-react";
import {
  copyTextWithFallback,
  createBattle,
  fetchAllPokemon,
  fetchLanInfo,
  joinBattle,
  LanInfoDTO,
  pickRandomTeamIds,
  saveBattleSession,
} from "@/lib/api";
import { BattleFormat, StarterCatalogItem } from "@/types/battle";

type QuickOpponent = "AI" | "PERSON";
type QuickPvpAction = "CREATE" | "JOIN";

function LandingContent() {
  const router = useRouter();
  const searchParams = useSearchParams();

  const [pokemonList, setPokemonList] = useState<StarterCatalogItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [format, setFormat] = useState<BattleFormat>("SINGLES");
  const [quickOpponent, setQuickOpponent] = useState<QuickOpponent>("AI");
  const [quickPvpAction, setQuickPvpAction] = useState<QuickPvpAction>("CREATE");
  const [roomCode, setRoomCode] = useState("");
  const [startingQuick, setStartingQuick] = useState(false);
  const [quickError, setQuickError] = useState<string | null>(null);
  const [lanInfo, setLanInfo] = useState<LanInfoDTO | null>(null);
  const [copiedLan, setCopiedLan] = useState(false);

  useEffect(() => {
    const joinParam = searchParams.get("join");
    if (joinParam && joinParam.trim().length > 0) {
      setQuickOpponent("PERSON");
      setQuickPvpAction("JOIN");
      setRoomCode(joinParam.trim().toUpperCase().slice(0, 6));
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
    fetchLanInfo()
      .then((info) => {
        if (!active) return;
        setLanInfo(info);
      })
      .catch(() => {
        // ignore optional LAN info failure
      });
    return () => {
      active = false;
    };
  }, []);

  const handleQuickPlay = async () => {
    if (pokemonList.length === 0) return;
    setStartingQuick(true);
    setQuickError(null);

    try {
      const randomTeam = pickRandomTeamIds(pokemonList, 6);

      const response =
        quickOpponent === "PERSON" && quickPvpAction === "JOIN"
          ? await joinBattle({
              roomCode: roomCode.trim().toUpperCase(),
              teamIds: randomTeam,
            })
          : await createBattle({
              mode: quickOpponent === "AI" ? "PVE" : "PVP",
              format,
              teamIds: randomTeam,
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
      setQuickError(
        err instanceof Error ? err.message : "Failed to start quick battle."
      );
      setStartingQuick(false);
    }
  };

  const selectParams = new URLSearchParams();
  selectParams.set("format", format);
  if (quickOpponent === "PERSON" && quickPvpAction === "JOIN" && roomCode.trim()) {
    selectParams.set("join", roomCode.trim().toUpperCase());
  } else {
    selectParams.set("mode", quickOpponent === "PERSON" ? "PVP" : "PVE");
  }
  const selectHref = `/select?${selectParams.toString()}`;

  return (
    <main className="mx-auto flex min-h-screen max-w-4xl flex-col items-center justify-center px-4 py-12 sm:px-6">
      <div className="w-full space-y-8">
        <header className="text-center">
          <div className="inline-flex items-center gap-2 rounded-full border border-amber-400/30 bg-amber-500/10 px-3.5 py-1 text-xs font-semibold uppercase tracking-wider text-amber-300">
            <Sparkles className="h-3.5 w-3.5" />
            1,025 Gen 1–9 Pokémon · Competitive Abilities &amp; Items · 1v1 &amp; 2v2
          </div>
          <h1 className="mt-4 text-4xl font-extrabold tracking-tight text-white sm:text-6xl">
            PokéSim Arena
          </h1>
          <p className="mx-auto mt-3 max-w-xl text-sm text-slate-400 sm:text-base">
            Jump straight into a 6-Pokémon battle with a random squad, or build
            custom Gen 1–9 teams with Abilities, Held Items, Natures &amp; EVs.
          </p>
          <div className="mt-3 flex flex-wrap items-center justify-center gap-2">
            <Link
              href="/history"
              className="inline-flex items-center gap-1.5 rounded-full border border-slate-700 bg-slate-900/80 px-3.5 py-1 text-xs font-semibold text-slate-300 hover:border-amber-400/50 hover:text-amber-200"
            >
              <History className="h-3.5 w-3.5" />
              View Match History
            </Link>
            {lanInfo?.primaryFrontendUrl ? (
              <button
                type="button"
                onClick={async () => {
                  const ok = await copyTextWithFallback(lanInfo.primaryFrontendUrl!);
                  if (ok) {
                    setCopiedLan(true);
                    setTimeout(() => setCopiedLan(false), 1800);
                  }
                }}
                title="Copy Wi-Fi LAN URL to play from another device on the same network"
                className="inline-flex items-center gap-1.5 rounded-full border border-sky-400/40 bg-sky-500/10 px-3.5 py-1 text-xs font-semibold text-sky-200 hover:bg-sky-500/20"
              >
                <Wifi className="h-3.5 w-3.5 text-sky-300" />
                <span>LAN Wi-Fi: {lanInfo.primaryFrontendUrl}</span>
                {copiedLan ? (
                  <Check className="h-3.5 w-3.5 text-emerald-400" />
                ) : (
                  <Copy className="h-3.5 w-3.5 text-sky-300" />
                )}
              </button>
            ) : null}
          </div>
        </header>

        <div className="flex items-center justify-center gap-6 sm:gap-10 py-1">
          {[1, 4, 7, 25].map((dex) => (
            <img
              key={dex}
              src={`/sprites/${dex}-front.gif`}
              alt={`Pokémon #${dex}`}
              onError={(e) => {
                e.currentTarget.src = `/sprites/${dex}-front.png`;
              }}
              className="pixel-sprite h-16 w-16 sm:h-20 sm:w-20 object-contain drop-shadow-[0_10px_14px_rgba(0,0,0,0.6)]"
            />
          ))}
        </div>

        {loadError ? (
          <div className="rounded-2xl border border-rose-500/40 bg-rose-500/10 p-6 text-center text-rose-200">
            <p className="font-semibold">Backend Catalog Unavailable</p>
            <p className="mt-1 text-sm text-rose-300">{loadError}</p>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
            {/* Quick Play Card */}
            <section className="flex flex-col justify-between rounded-3xl border border-amber-400/40 bg-slate-900/85 p-6 shadow-2xl shadow-amber-500/10 backdrop-blur">
              <div>
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1.5 rounded-full bg-amber-400/15 px-3 py-1 text-xs font-bold uppercase tracking-wider text-amber-300 border border-amber-400/30">
                    <Zap className="h-3.5 w-3.5" />
                    Instant Match
                  </span>
                  <span className="font-mono text-xs text-slate-400">
                    Random 6 Team
                  </span>
                </div>

                <h2 className="mt-4 text-2xl font-extrabold text-white">
                  Quick Play
                </h2>
                <p className="mt-1.5 text-sm text-slate-400">
                  Assigns you 6 random Kanto Pokémon and launches straight into
                  battle.
                </p>

                <button
                  type="button"
                  disabled={
                    loading ||
                    startingQuick ||
                    (quickOpponent === "PERSON" &&
                      quickPvpAction === "JOIN" &&
                      roomCode.trim().length < 6)
                  }
                  onClick={() => void handleQuickPlay()}
                  className="mt-5 flex w-full items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-amber-400 to-orange-500 px-5 py-3.5 text-base font-bold text-slate-950 shadow-lg shadow-amber-500/20 transition hover:brightness-105 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  <Zap className="h-5 w-5" />
                  {loading
                    ? "Loading Pokédex..."
                    : startingQuick
                      ? "Starting Battle..."
                      : "Quick Play"}
                </button>
              </div>

              {/* Little options below: Format (1v1 / 2v2) + Opponent (AI / Person) */}
              <div className="mt-5 border-t border-slate-800/90 pt-4 space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-medium text-slate-400">
                    Format:
                  </span>
                  <div className="inline-flex rounded-xl border border-slate-800 bg-slate-950 p-1">
                    <button
                      type="button"
                      onClick={() => setFormat("SINGLES")}
                      className={`rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                        format === "SINGLES"
                          ? "bg-amber-400 text-slate-950"
                          : "text-slate-300 hover:text-white"
                      }`}
                    >
                      1v1 Singles
                    </button>
                    <button
                      type="button"
                      onClick={() => setFormat("DOUBLES")}
                      className={`rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                        format === "DOUBLES"
                          ? "bg-amber-400 text-slate-950"
                          : "text-slate-300 hover:text-white"
                      }`}
                    >
                      2v2 Doubles
                    </button>
                  </div>
                </div>

                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-medium text-slate-400">
                    Opponent:
                  </span>
                  <div className="inline-flex rounded-xl border border-slate-800 bg-slate-950 p-1">
                    <button
                      type="button"
                      onClick={() => {
                        setQuickOpponent("AI");
                        setQuickError(null);
                      }}
                      className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1 text-xs font-semibold transition ${
                        quickOpponent === "AI"
                          ? "bg-amber-400 text-slate-950"
                          : "text-slate-300 hover:text-white"
                      }`}
                    >
                      <Bot className="h-3.5 w-3.5" />
                      AI
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setQuickOpponent("PERSON");
                        setQuickError(null);
                      }}
                      className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1 text-xs font-semibold transition ${
                        quickOpponent === "PERSON"
                          ? "bg-amber-400 text-slate-950"
                          : "text-slate-300 hover:text-white"
                      }`}
                    >
                      <Users className="h-3.5 w-3.5" />
                      Person
                    </button>
                  </div>
                </div>

                {quickOpponent === "PERSON" ? (
                  <div className="space-y-2 rounded-xl border border-slate-800 bg-slate-950/70 p-3">
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={() => setQuickPvpAction("CREATE")}
                        className={`flex-1 rounded-lg py-1.5 text-xs font-semibold border transition ${
                          quickPvpAction === "CREATE"
                            ? "border-amber-400/60 bg-amber-500/15 text-amber-200"
                            : "border-slate-800 bg-slate-900 text-slate-400"
                        }`}
                      >
                        Create Room
                      </button>
                      <button
                        type="button"
                        onClick={() => setQuickPvpAction("JOIN")}
                        className={`flex-1 rounded-lg py-1.5 text-xs font-semibold border transition ${
                          quickPvpAction === "JOIN"
                            ? "border-amber-400/60 bg-amber-500/15 text-amber-200"
                            : "border-slate-800 bg-slate-900 text-slate-400"
                        }`}
                      >
                        Join Room
                      </button>
                    </div>

                    {quickPvpAction === "JOIN" ? (
                      <input
                        type="text"
                        maxLength={6}
                        value={roomCode}
                        onChange={(e) =>
                          setRoomCode(e.target.value.toUpperCase())
                        }
                        placeholder="Enter 6-char code"
                        aria-label="PvP room code"
                        className="w-full rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-center font-mono text-sm font-bold tracking-widest text-amber-300 uppercase placeholder:text-slate-600 focus:border-amber-400 focus:outline-none"
                      />
                    ) : null}
                  </div>
                ) : null}

                {quickError ? (
                  <p role="alert" className="text-xs text-rose-300">
                    {quickError}
                  </p>
                ) : null}
              </div>
            </section>

            {/* Play (Build 6-Pokémon Team) Card */}
            <section className="flex flex-col justify-between rounded-3xl border border-slate-800 bg-slate-900/75 p-6 shadow-xl backdrop-blur">
              <div>
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1.5 rounded-full bg-sky-500/15 px-3 py-1 text-xs font-bold uppercase tracking-wider text-sky-300 border border-sky-400/30">
                    <Swords className="h-3.5 w-3.5" />
                    Custom Squad
                  </span>
                  <span className="font-mono text-xs text-slate-400">
                    Build Team of 6
                  </span>
                </div>

                <h2 className="mt-4 text-2xl font-extrabold text-white">
                  Play &amp; Pick Pokémon
                </h2>
                <p className="mt-1.5 text-sm text-slate-400">
                  Draft your 6-Pokémon team from the Kanto Pokédex, inspect
                  movesets, and choose 1v1 Singles or 2v2 Doubles.
                </p>

                <ul className="mt-5 space-y-2 text-xs text-slate-300">
                  <li className="flex items-center gap-2">
                    <span className="h-1.5 w-1.5 rounded-full bg-sky-400" />
                    6-Pokémon rosters with mid-battle &amp; forced switching
                  </li>
                  <li className="flex items-center gap-2">
                    <span className="h-1.5 w-1.5 rounded-full bg-sky-400" />
                    2v2 Double battles with target selection &amp; spread moves
                  </li>
                  <li className="flex items-center gap-2">
                    <span className="h-1.5 w-1.5 rounded-full bg-sky-400" />
                    Official Gen 7–9 damage, status &amp; priority rules
                  </li>
                </ul>
              </div>

              <Link
                href={selectHref}
                className="mt-6 flex w-full items-center justify-center gap-2 rounded-xl border border-sky-400/40 bg-sky-500/20 px-5 py-3.5 text-base font-bold text-sky-100 transition hover:bg-sky-500/30"
              >
                <Swords className="h-5 w-5" />
                Play
              </Link>
            </section>
          </div>
        )}
      </div>
    </main>
  );
}

export default function LandingPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-4xl px-4 py-16 text-center text-slate-400">
          Loading PokéSim Arena...
        </div>
      }
    >
      <LandingContent />
    </Suspense>
  );
}
