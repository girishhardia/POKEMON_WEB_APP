"use client";

import { useEffect, useRef } from "react";
import { ScrollText, X } from "lucide-react";
import { LogLine } from "@/lib/battleLogUtils";

interface BattleLogProps {
  logs: LogLine[];
  open: boolean;
  onClose: () => void;
}

const TONE_CLASSES: Record<LogLine["tone"], string> = {
  neutral: "text-slate-200",
  effective: "text-emerald-300 font-semibold",
  resist: "text-slate-400",
  crit: "text-amber-300 font-semibold",
  status: "text-purple-300",
  faint: "text-rose-300 font-semibold",
  victory: "text-amber-200 font-bold",
};

export function BattleLog({ logs, open, onClose }: BattleLogProps) {
  const bottomRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (open) {
      bottomRef.current?.scrollIntoView({ behavior: "smooth" });
    }
  }, [open, logs.length]);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Full Battle Log"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-sm"
      onClick={onClose}
    >
      <div
        className="flex max-h-[80vh] w-full max-w-2xl flex-col rounded-2xl border border-slate-700 bg-slate-950 p-5 shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-3 flex items-center justify-between border-b border-slate-800 pb-3">
          <div className="flex items-center gap-2">
            <ScrollText className="h-4 w-4 text-amber-300" />
            <h2 className="text-sm font-bold uppercase tracking-wider text-white">
              Full Battle Log
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close full battle log"
            className="rounded-lg border border-slate-800 bg-slate-900 p-1.5 text-slate-300 hover:border-slate-600 hover:text-white"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="flex-1 space-y-2 overflow-y-auto pr-2 text-sm">
          {logs.length === 0 ? (
            <p className="text-slate-500 italic">
              No turns have been played yet.
            </p>
          ) : (
            logs.map((entry) => {
              const isTurnHeader = entry.text.startsWith("— Turn ");
              return (
                <div
                  key={entry.id}
                  className={
                    isTurnHeader
                      ? "pt-2 font-mono text-xs font-semibold uppercase tracking-wider text-slate-400"
                      : TONE_CLASSES[entry.tone]
                  }
                >
                  {entry.text}
                </div>
              );
            })
          )}
          <div ref={bottomRef} />
        </div>
      </div>
    </div>
  );
}
