"use client";

import { Check, Copy, Link2, Wifi } from "lucide-react";
import { useEffect, useState } from "react";
import { copyTextWithFallback, fetchLanInfo, LanInfoDTO } from "@/lib/api";

interface RoomShareCardProps {
  roomCode: string;
}

export function RoomShareCard({ roomCode }: RoomShareCardProps) {
  const [copiedType, setCopiedType] = useState<"code" | "link" | "lan" | null>(null);
  const [lanInfo, setLanInfo] = useState<LanInfoDTO | null>(null);
  const [selectedLanIp, setSelectedLanIp] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    fetchLanInfo()
      .then((info) => {
        if (!active) return;
        setLanInfo(info);
        setSelectedLanIp(info.primaryIp);
      })
      .catch(() => {
        // optional metadata
      });
    return () => {
      active = false;
    };
  }, []);

  const copyText = async (text: string, type: "code" | "link" | "lan") => {
    const ok = await copyTextWithFallback(text);
    if (ok) {
      setCopiedType(type);
      setTimeout(() => setCopiedType(null), 1800);
    }
  };

  const currentOrigin =
    typeof window !== "undefined" ? window.location.origin : "";
  const inviteUrl = currentOrigin ? `${currentOrigin}/?join=${roomCode}` : `/?join=${roomCode}`;

  const port =
    typeof window !== "undefined" && window.location.port
      ? window.location.port
      : String(lanInfo?.frontendPort ?? 3000);
  const lanInviteUrl = selectedLanIp
    ? `http://${selectedLanIp}:${port}/?join=${roomCode}`
    : null;

  return (
    <div className="rounded-2xl border border-amber-400/40 bg-amber-500/10 p-5 backdrop-blur space-y-3">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <span className="text-xs font-semibold uppercase tracking-wider text-amber-300">
            Waiting for Opponent
          </span>
          <h3 className="mt-1 text-lg font-bold text-white">
            Share this Room Code to start the PvP battle
          </h3>
          <p className="mt-0.5 text-xs text-slate-300">
            Open another tab on this PC or share the Wi-Fi LAN link with a friend on the same network.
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

      {lanInviteUrl ? (
        <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-sky-400/30 bg-slate-950/75 px-3.5 py-2.5 text-xs">
          <div className="flex flex-wrap items-center gap-2 min-w-0">
            <span className="inline-flex items-center gap-1 font-semibold text-sky-300">
              <Wifi className="h-3.5 w-3.5" />
              Wi-Fi LAN Link:
            </span>
            <code className="truncate font-mono text-sky-100">{lanInviteUrl}</code>
            {(lanInfo?.lanIps.length ?? 0) > 1 ? (
              <div className="flex flex-wrap gap-1">
                {lanInfo!.lanIps.map((ip) => (
                  <button
                    key={ip}
                    type="button"
                    onClick={() => setSelectedLanIp(ip)}
                    className={`rounded px-1.5 py-0.5 font-mono text-[10px] border ${
                      selectedLanIp === ip
                        ? "border-sky-400 bg-sky-500/20 text-sky-200"
                        : "border-slate-700 text-slate-400 hover:text-white"
                    }`}
                  >
                    {ip}
                  </button>
                ))}
              </div>
            ) : null}
          </div>
          <button
            type="button"
            onClick={() => void copyText(lanInviteUrl, "lan")}
            className="inline-flex items-center gap-1 rounded-lg border border-sky-400/40 bg-sky-500/20 px-2.5 py-1 font-semibold text-sky-200 hover:bg-sky-500/30"
          >
            {copiedType === "lan" ? <Check className="h-3.5 w-3.5" /> : <Copy className="h-3.5 w-3.5" />}
            {copiedType === "lan" ? "LAN Link Copied" : "Copy LAN Link"}
          </button>
        </div>
      ) : null}
    </div>
  );
}
