"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ArrowLeft, ChevronDown, ChevronUp, History, Trophy } from "lucide-react";
import { fetchBattleHistory, fetchBattleHistoryDetail } from "@/lib/api";
import { formatBattleEvent } from "@/lib/eventFormatter";
import {
  BattleHistoryDetailDTO,
  BattleHistorySummaryDTO,
} from "@/types/battle";

export default function HistoryPage() {
  const [matches, setMatches] = useState<BattleHistorySummaryDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [detailsById, setDetailsById] = useState<Record<string, BattleHistoryDetailDTO>>({});

  useEffect(() => {
    let active = true;
    fetchBattleHistory()
      .then((data) => {
        if (!active) return;
        setMatches(data);
        setLoading(false);
      })
      .catch((err: unknown) => {
        if (!active) return;
        setError(err instanceof Error ? err.message : "Failed to load history.");
        setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const toggleExpand = async (battleId: string) => {
    if (expandedId === battleId) {
      setExpandedId(null);
      return;
    }
    setExpandedId(battleId);
    if (!detailsById[battleId]) {
      try {
        const detail = await fetchBattleHistoryDetail(battleId);
        setDetailsById((prev) => ({ ...prev, [battleId]: detail }));
      } catch {
        // ignore detail error
      }
    }
  };

  return (
    <main className="mx-auto max-w-5xl px-4 py-8 sm:px-6 space-y-6">
      <div className="flex items-center justify-between">
        <Link
          href="/"
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-800 bg-slate-900 px-3.5 py-2 text-xs font-semibold text-slate-300 hover:border-slate-600 hover:text-white"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          Back to Home
        </Link>
        <div className="inline-flex items-center gap-2 rounded-full border border-amber-400/30 bg-amber-500/10 px-3 py-1 text-xs font-semibold uppercase tracking-wider text-amber-300">
          <History className="h-3.5 w-3.5" />
          Match History
        </div>
      </div>

      <header>
        <h1 className="text-3xl font-extrabold tracking-tight text-white">
          Completed Battles
        </h1>
        <p className="mt-1 text-sm text-slate-400">
          Recent PvE &amp; PvP battles saved by Flyway + JPA persistence, including full
          turn-by-turn logs.
        </p>
      </header>

      {loading ? (
        <div className="space-y-3">
          {[0, 1, 2].map((i) => (
            <div key={i} className="h-24 animate-pulse rounded-2xl border border-slate-800 bg-slate-900/60" />
          ))}
        </div>
      ) : error ? (
        <div className="rounded-2xl border border-rose-500/40 bg-rose-500/10 p-6 text-sm text-rose-200">
          {error}
        </div>
      ) : matches.length === 0 ? (
        <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-10 text-center space-y-3">
          <p className="text-base font-semibold text-slate-200">No completed battles recorded yet.</p>
          <p className="text-xs text-slate-400">
            Finish or forfeit any battle and it will appear here automatically.
          </p>
          <Link
            href="/select"
            className="inline-flex items-center rounded-xl bg-amber-400 px-4 py-2 text-xs font-bold text-slate-950"
          >
            Start a Battle
          </Link>
        </div>
      ) : (
        <div className="space-y-3">
          {matches.map((m) => {
            const isExpanded = expandedId === m.battleId;
            const detail = detailsById[m.battleId];
            const names = {
              PLAYER_1: m.p1Team[0]?.name ?? "Team 1",
              PLAYER_2: m.p2Team[0]?.name ?? "Team 2",
            };

            return (
              <div
                key={m.battleId}
                className="rounded-2xl border border-slate-800 bg-slate-900/75 p-4 space-y-3"
              >
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono text-xs font-bold text-amber-300">
                        #{m.battleId}
                      </span>
                      <span className="rounded border border-slate-700 bg-slate-950 px-2 py-0.5 text-[11px] font-semibold text-slate-300">
                        {m.format === "DOUBLES" ? "2v2 Doubles" : "1v1 Singles"} · {m.mode}
                      </span>
                      <span className="inline-flex items-center gap-1 rounded border border-emerald-500/30 bg-emerald-500/15 px-2 py-0.5 text-[11px] font-bold text-emerald-300">
                        <Trophy className="h-3 w-3" />
                        Winner: {m.winnerSide === "PLAYER_1" ? "Team 1" : "Team 2"}
                      </span>
                      <span className="font-mono text-xs text-slate-400">
                        {m.turnsPlayed} turns
                      </span>
                    </div>
                    {m.reason ? (
                      <p className="text-xs text-slate-400">{m.reason}</p>
                    ) : null}
                  </div>

                  <button
                    type="button"
                    onClick={() => void toggleExpand(m.battleId)}
                    className="inline-flex items-center gap-1 rounded-xl border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs font-semibold text-slate-200 hover:border-amber-400/50"
                  >
                    {isExpanded ? (
                      <>
                        Hide Log <ChevronUp className="h-3.5 w-3.5" />
                      </>
                    ) : (
                      <>
                        Turn Log <ChevronDown className="h-3.5 w-3.5" />
                      </>
                    )}
                  </button>
                </div>

                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2 text-xs">
                  <div className="rounded-xl border border-slate-800 bg-slate-950/60 p-2.5">
                    <span className="font-semibold text-sky-300">Team 1: </span>
                    <span className="text-slate-300">
                      {m.p1Team.map((p) => p.name).join(", ")}
                    </span>
                  </div>
                  <div className="rounded-xl border border-slate-800 bg-slate-950/60 p-2.5">
                    <span className="font-semibold text-rose-300">Team 2: </span>
                    <span className="text-slate-300">
                      {m.p2Team.map((p) => p.name).join(", ")}
                    </span>
                  </div>
                </div>

                {isExpanded ? (
                  <div className="max-h-64 overflow-y-auto rounded-xl border border-slate-800 bg-slate-950 p-3 font-mono text-xs space-y-1">
                    {!detail ? (
                      <span className="text-slate-500">Loading event log...</span>
                    ) : detail.events.length === 0 ? (
                      <span className="text-slate-500">No events recorded.</span>
                    ) : (
                      detail.events.map((ev, idx) => {
                        const formatted = formatBattleEvent(ev, "PLAYER_1", names);
                        return (
                          <div key={idx} className="text-slate-300">
                            {formatted.text}
                          </div>
                        );
                      })
                    )}
                  </div>
                ) : null}
              </div>
            );
          })}
        </div>
      )}
    </main>
  );
}
