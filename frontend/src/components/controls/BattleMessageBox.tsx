"use client";

import { AnimatePresence, motion } from "framer-motion";
import { ScrollText } from "lucide-react";
import { LogLine } from "@/lib/battleLogUtils";
import { BattleStatus } from "@/types/battle";

interface BattleMessageBoxProps {
  turnNumber: number;
  status: BattleStatus;
  pokemonName: string | null;
  currentTurnLogs: LogLine[];
  activeMessage: LogLine | null;
  isAnimating: boolean;
  waitingForOpponentMove: boolean;
  totalLogsCount: number;
  onOpenFullLogs: () => void;
}

const TONE_TEXT_CLASSES: Record<LogLine["tone"], string> = {
  neutral: "text-slate-100",
  effective: "text-emerald-300 font-semibold",
  resist: "text-slate-300",
  crit: "text-amber-300 font-semibold",
  status: "text-purple-300",
  faint: "text-rose-300 font-semibold",
  victory: "text-amber-200 font-bold",
};

export function BattleMessageBox({
  turnNumber,
  status,
  pokemonName,
  currentTurnLogs,
  activeMessage,
  isAnimating,
  waitingForOpponentMove,
  totalLogsCount,
  onOpenFullLogs,
}: BattleMessageBoxProps) {
  const displayEvents = currentTurnLogs.filter(
    (entry) => !entry.text.startsWith("— Turn ")
  );

  const idlePrompt =
    status === "WAITING_FOR_OPPONENT"
      ? "Waiting for an opponent to join the room..."
      : status === "AWAITING_FORCED_SWITCH"
        ? "A Pokémon fainted! Choose the next Pokémon to send out."
        : waitingForOpponentMove
          ? "Waiting for opponent's move..."
          : status === "FINISHED"
            ? "Battle complete!"
            : `What will ${pokemonName ?? "your Pokémon"} do?`;

  return (
    <section
      aria-label="Battle message box"
      className="relative flex h-full min-h-0 flex-col rounded-2xl border-2 border-slate-300/25 bg-slate-950/95 p-3 sm:p-4 shadow-2xl ring-1 ring-inset ring-white/10 backdrop-blur"
    >
      <div className="mb-2 flex shrink-0 items-center justify-between gap-3 border-b border-slate-800/90 pb-2">
        <div className="flex items-center gap-2">
          <span
            className={`h-2 w-2 rounded-full ${
              isAnimating
                ? "animate-pulse bg-amber-400"
                : status === "IN_PROGRESS"
                  ? "bg-emerald-400"
                  : "bg-slate-500"
            }`}
          />
          <span className="font-mono text-xs font-semibold uppercase tracking-wider text-slate-300">
            {turnNumber > 0 ? `Turn ${turnNumber}` : "Battle Ready"}
          </span>
        </div>

        <button
          type="button"
          onClick={onOpenFullLogs}
          className="inline-flex items-center gap-1.5 rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs font-semibold text-slate-200 transition hover:border-amber-400/60 hover:text-white"
        >
          <ScrollText className="h-3.5 w-3.5 text-amber-300" />
          Full Logs
          {totalLogsCount > 0 ? (
            <span className="rounded bg-slate-800 px-1.5 py-0.5 font-mono text-[10px] text-amber-300">
              {totalLogsCount}
            </span>
          ) : null}
        </button>
      </div>

      <div className="flex min-h-0 flex-1 flex-col justify-between gap-2 overflow-y-auto pr-1">
        {displayEvents.length > 0 ? (
          <div className="space-y-1">
            {displayEvents.slice(0, -1).map((entry) => (
              <p
                key={entry.id}
                className="text-sm text-slate-400 leading-snug"
              >
                {entry.text}
              </p>
            ))}

            {activeMessage ? (
              <AnimatePresence mode="wait">
                <motion.p
                  key={activeMessage.id}
                  initial={{ opacity: 0, y: 4 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ duration: 0.18 }}
                  className={`text-base sm:text-lg font-medium leading-snug ${TONE_TEXT_CLASSES[activeMessage.tone]}`}
                >
                  {activeMessage.text}
                  {isAnimating ? (
                    <span className="ml-2 inline-block animate-bounce text-xs text-amber-300">
                      ▼
                    </span>
                  ) : null}
                </motion.p>
              </AnimatePresence>
            ) : null}
          </div>
        ) : (
          <p className="text-base sm:text-lg font-medium text-slate-100">
            {idlePrompt}
          </p>
        )}

        {displayEvents.length > 0 && !isAnimating ? (
          <div className="flex items-center gap-2 pt-1 text-sm font-medium text-amber-300">
            <span>▶</span>
            <span>{idlePrompt}</span>
          </div>
        ) : null}
      </div>
    </section>
  );
}
