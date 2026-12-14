"use client";

import { Check, Copy, Link2 } from "lucide-react";
import { useState } from "react";

interface RoomShareCardProps {
  roomCode: string;
}

export function RoomShareCard({ roomCode }: RoomShareCardProps) {
  const [copiedType, setCopiedType] = useState<"code" | "link" | null>(null);

  const copyText = async (text: string, type: "code" | "link") => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedType(type);
      setTimeout(() => setCopiedType(null), 1800);
    } catch {
      // ignore clipboard errors in restricted browsers
    }
  };

  const inviteUrl =
    typeof window !== "undefined"
      ? `${window.location.origin}/?join=${roomCode}`
      : `/?join=${roomCode}`;

  return (
    <div className="rounded-2xl border border-amber-400/40 bg-amber-500/10 p-5 backdrop-blur">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <span className="text-xs font-semibold uppercase tracking-wider text-amber-300">
            Waiting for Opponent
          </span>
          <h3 className="mt-1 text-lg font-bold text-white">
            Share this Room Code to start the 1v1 PvP battle
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Open another tab or send the invite link to a friend.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <div className="rounded-xl border border-amber-400/50 bg-slate-950 px-4 py-2 font-mono text-2xl font-bold tracking-[0.25em] text-amber-300">
            {roomCode}
          </div>
          <button
            type="button"
            onClick={() => void copyText(roomCode, "code")}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-700 bg-slate-900 px-3 py-2 text-xs font-semibold text-white hover:border-slate-500"
          >
            {copiedType === "code" ? <Check className="h-4 w-4 text-emerald-400" /> : <Copy className="h-4 w-4" />}
            {copiedType === "code" ? "Copied" : "Copy Code"}
          </button>
          <button
            type="button"
            onClick={() => void copyText(inviteUrl, "link")}
            className="inline-flex items-center gap-1.5 rounded-xl bg-amber-400 px-3 py-2 text-xs font-bold text-slate-950 hover:brightness-105"
          >
            {copiedType === "link" ? <Check className="h-4 w-4" /> : <Link2 className="h-4 w-4" />}
            {copiedType === "link" ? "Link Copied" : "Copy Invite Link"}
          </button>
        </div>
      </div>
    </div>
  );
}
