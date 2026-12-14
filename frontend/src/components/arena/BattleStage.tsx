"use client";

import { Crosshair } from "lucide-react";
import { BattleStateDTO, PlayerSide, PokemonStateDTO } from "@/types/battle";
import { SlotRef } from "@/hooks/useEventQueue";
import { HealthBar } from "@/components/arena/HealthBar";
import { PokemonSprite } from "@/components/arena/PokemonSprite";

interface BattleStageProps {
  state: BattleStateDTO;
  viewerSide: PlayerSide;
  activeActor: SlotRef | null;
  hitTarget: SlotRef | null;
  commandingSlot: number | null;
  selectingTarget: boolean;
  onSelectOpponentSlot?: (slot: number) => void;
}

function TeamDots({
  team,
  label,
}: {
  team: PokemonStateDTO[];
  label: string;
}) {
  if (team.length <= 1) return null;
  return (
    <div className="flex items-center gap-1.5 rounded-full border border-slate-700/80 bg-slate-950/75 px-3 py-1">
      <span className="text-[10px] font-semibold uppercase tracking-wider text-slate-400 mr-1">
        {label}
      </span>
      {team.map((mon) => {
        const dotClass = mon.fainted
          ? "bg-slate-700 border-slate-600"
          : mon.status !== "NONE"
            ? "bg-amber-400 border-amber-200"
            : "bg-emerald-400 border-emerald-200";
        return (
          <span
            key={mon.teamIndex}
            title={`${mon.name}: ${mon.currentHp}/${mon.maxHp} HP`}
            className={`h-2.5 w-2.5 rounded-full border ${dotClass}`}
          />
        );
      })}
    </div>
  );
}

function getActiveAtSlot(
  team: PokemonStateDTO[],
  indices: (number | null)[],
  slot: number
): PokemonStateDTO | null {
  const idx = indices?.[slot];
  if (idx === null || idx === undefined) return null;
  return team[idx] ?? null;
}

export function BattleStage({
  state,
  viewerSide,
  activeActor,
  hitTarget,
  commandingSlot,
  selectingTarget,
  onSelectOpponentSlot,
}: BattleStageProps) {
  const oppSide: PlayerSide = viewerSide === "PLAYER_1" ? "PLAYER_2" : "PLAYER_1";
  const myTeam = viewerSide === "PLAYER_1" ? state.p1Team : state.p2Team;
  const oppTeam = viewerSide === "PLAYER_1" ? state.p2Team : state.p1Team;
  const myIndices =
    viewerSide === "PLAYER_1" ? state.p1ActiveIndices : state.p2ActiveIndices;
  const oppIndices =
    viewerSide === "PLAYER_1" ? state.p2ActiveIndices : state.p1ActiveIndices;

  const myReady = viewerSide === "PLAYER_1" ? state.p1Ready : state.p2Ready;
  const oppReady = viewerSide === "PLAYER_1" ? state.p2Ready : state.p1Ready;
  const slotCount = state.format === "DOUBLES" ? 2 : 1;
  const slots = slotCount === 2 ? [0, 1] : [0];

  const isSameRef = (ref: SlotRef | null, side: PlayerSide, slot: number) =>
    ref !== null && ref.side === side && ref.slot === slot;

  return (
    <div className="relative overflow-hidden rounded-3xl border border-slate-800 bg-gradient-to-b from-indigo-950/90 via-slate-900/95 to-emerald-950/80 p-4 sm:p-6 shadow-2xl">
      <div className="pointer-events-none absolute inset-x-0 top-1/2 h-px bg-gradient-to-r from-transparent via-cyan-400/25 to-transparent" />
      <div className="pointer-events-none absolute -top-24 left-1/2 h-56 w-96 -translate-x-1/2 rounded-full bg-sky-500/10 blur-3xl" />

      {/* Team Status Dots */}
      <div className="relative mb-4 flex flex-wrap items-center justify-between gap-2">
        <TeamDots team={myTeam} label="Your Team" />
        <TeamDots team={oppTeam} label={state.mode === "PVE" ? "CPU Team" : "Foe Team"} />
      </div>

      <div className="relative space-y-6">
        {/* Opponent Row */}
        <div
          className={`grid gap-4 ${
            slotCount === 2 ? "grid-cols-1 md:grid-cols-2" : "grid-cols-1"
          }`}
        >
          {slots.map((slot) => {
            const mon = getActiveAtSlot(oppTeam, oppIndices, slot);
            const canTarget =
              selectingTarget && mon !== null && !mon.fainted && Boolean(onSelectOpponentSlot);

            return (
              <div
                key={`opp-${slot}`}
                onClick={canTarget ? () => onSelectOpponentSlot?.(slot) : undefined}
                role={canTarget ? "button" : undefined}
                tabIndex={canTarget ? 0 : undefined}
                onKeyDown={
                  canTarget
                    ? (e) => {
                        if (e.key === "Enter" || e.key === " ") {
                          e.preventDefault();
                          onSelectOpponentSlot?.(slot);
                        }
                      }
                    : undefined
                }
                className={`flex flex-col-reverse items-center justify-between gap-3 rounded-2xl p-2 sm:flex-row sm:items-start transition ${
                  canTarget
                    ? "cursor-pointer border-2 border-amber-400 bg-amber-500/10 ring-2 ring-amber-400/40 hover:bg-amber-500/20"
                    : "border border-transparent"
                }`}
              >
                <div className="w-full max-w-xs space-y-1.5">
                  {canTarget ? (
                    <div className="inline-flex items-center gap-1 rounded-full bg-amber-400 px-2.5 py-0.5 text-[11px] font-bold text-slate-950">
                      <Crosshair className="h-3 w-3" />
                      Target Slot {slot + 1}
                    </div>
                  ) : null}
                  {mon ? (
                    <HealthBar
                      pokemon={mon}
                      label={
                        slotCount === 2
                          ? `${state.mode === "PVE" ? "CPU" : "Foe"} · Slot ${slot + 1}`
                          : state.mode === "PVE"
                            ? "CPU Opponent"
                            : "Opponent"
                      }
                      isReady={state.mode === "PVP" && oppReady}
                    />
                  ) : (
                    <div className="rounded-2xl border border-dashed border-slate-700 bg-slate-950/60 p-4 text-xs text-slate-400">
                      {state.status === "WAITING_FOR_OPPONENT"
                        ? "Waiting for opponent to join..."
                        : "Empty slot"}
                    </div>
                  )}
                </div>

                <div className="relative flex flex-col items-center shrink-0">
                  {mon ? (
                    <PokemonSprite
                      key={`opp-${slot}-${mon.teamIndex}-${mon.speciesId}`}
                      name={mon.name}
                      sprites={mon.sprites}
                      perspective="front"
                      isAttacking={isSameRef(activeActor, oppSide, slot)}
                      isHit={isSameRef(hitTarget, oppSide, slot)}
                      isFainted={mon.currentHp <= 0}
                    />
                  ) : (
                    <div className="flex h-28 w-28 items-center justify-center rounded-full border border-dashed border-slate-700 text-xs text-slate-500">
                      —
                    </div>
                  )}
                  <div className="h-4 w-36 -mt-3 rounded-full bg-emerald-500/20 border border-emerald-400/30 blur-[1px]" />
                </div>
              </div>
            );
          })}
        </div>

        {/* Player Row */}
        <div
          className={`grid gap-4 ${
            slotCount === 2 ? "grid-cols-1 md:grid-cols-2" : "grid-cols-1"
          }`}
        >
          {slots.map((slot) => {
            const mon = getActiveAtSlot(myTeam, myIndices, slot);
            const isCommanding =
              slotCount === 2 && commandingSlot === slot && mon !== null && !mon.fainted;

            return (
              <div
                key={`me-${slot}`}
                className={`flex flex-col items-center justify-between gap-3 rounded-2xl p-2 sm:flex-row sm:items-end transition ${
                  isCommanding
                    ? "border border-amber-400/60 bg-amber-500/5 ring-1 ring-amber-400/30"
                    : "border border-transparent"
                }`}
              >
                <div className="relative flex flex-col items-center shrink-0">
                  {mon ? (
                    <PokemonSprite
                      key={`me-${slot}-${mon.teamIndex}-${mon.speciesId}`}
                      name={mon.name}
                      sprites={mon.sprites}
                      perspective="back"
                      isAttacking={isSameRef(activeActor, viewerSide, slot)}
                      isHit={isSameRef(hitTarget, viewerSide, slot)}
                      isFainted={mon.currentHp <= 0}
                    />
                  ) : (
                    <div className="flex h-28 w-28 items-center justify-center rounded-full border border-dashed border-slate-700 text-xs text-slate-500">
                      —
                    </div>
                  )}
                  <div className="h-5 w-40 -mt-3 rounded-full bg-emerald-500/25 border border-emerald-400/35 blur-[1px]" />
                </div>

                {mon ? (
                  <HealthBar
                    pokemon={mon}
                    label={slotCount === 2 ? `You · Slot ${slot + 1}` : "You"}
                    isReady={state.mode === "PVP" && myReady}
                  />
                ) : null}
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
