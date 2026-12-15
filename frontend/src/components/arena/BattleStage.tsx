"use client";

import { CloudRain, CloudSnow, Crosshair, Flame, Mountain, Sparkles, Wind } from "lucide-react";
import { BattleStateDTO, PlayerSide, PokemonStateDTO, SideHazardsDTO, Terrain, Weather } from "@/types/battle";
import { SlotCallout, SlotRef } from "@/hooks/useEventQueue";
import { getVisibleDoublesSlotPokemon } from "@/lib/battleLogUtils";
import { HealthBar } from "@/components/arena/HealthBar";
import { PokemonSprite } from "@/components/arena/PokemonSprite";

interface BattleStageProps {
  state: BattleStateDTO;
  viewerSide: PlayerSide;
  activeActor: SlotRef | null;
  hitTarget: SlotRef | null;
  faintingSlots?: SlotRef[];
  callout?: SlotCallout | null;
  commandingSlot: number | null;
  selectingTarget: boolean;
  onSelectOpponentSlot?: (slot: number) => void;
}

function WeatherBadge({ weather, turns }: { weather?: Weather; turns?: number }) {
  if (!weather || weather === "NONE") return null;
  const meta: Record<Exclude<Weather, "NONE">, { label: string; cls: string; icon: React.ReactNode }> = {
    SUN: { label: "Sun", cls: "border-orange-400/40 bg-orange-500/20 text-orange-200", icon: <Flame className="h-3 w-3" /> },
    RAIN: { label: "Rain", cls: "border-sky-400/40 bg-sky-500/20 text-sky-200", icon: <CloudRain className="h-3 w-3" /> },
    SANDSTORM: { label: "Sandstorm", cls: "border-amber-400/40 bg-amber-500/20 text-amber-200", icon: <Wind className="h-3 w-3" /> },
    SNOW: { label: "Snow", cls: "border-cyan-400/40 bg-cyan-500/20 text-cyan-200", icon: <CloudSnow className="h-3 w-3" /> },
  };
  const cfg = meta[weather];
  return (
    <span className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-bold ${cfg.cls}`}>
      {cfg.icon}
      {cfg.label}
      {turns ? ` (${turns}t)` : ""}
    </span>
  );
}

function TerrainBadge({ terrain, turns }: { terrain?: Terrain; turns?: number }) {
  if (!terrain || terrain === "NONE") return null;
  const labels: Record<Exclude<Terrain, "NONE">, string> = {
    ELECTRIC: "Electric Terrain",
    GRASSY: "Grassy Terrain",
    PSYCHIC: "Psychic Terrain",
    MISTY: "Misty Terrain",
  };
  return (
    <span className="inline-flex items-center gap-1 rounded-full border border-violet-400/40 bg-violet-500/20 px-2.5 py-0.5 text-[11px] font-bold text-violet-200">
      <Sparkles className="h-3 w-3" />
      {labels[terrain]}
      {turns ? ` (${turns}t)` : ""}
    </span>
  );
}

function HazardPills({ hazards, sideLabel }: { hazards?: SideHazardsDTO; sideLabel: string }) {
  if (!hazards) return null;
  const chips: string[] = [];
  if (hazards.stealthRock) chips.push("Stealth Rock");
  if (hazards.spikesLayers > 0) chips.push(`Spikes ×${hazards.spikesLayers}`);
  if (hazards.toxicSpikesLayers > 0) chips.push(`T-Spikes ×${hazards.toxicSpikesLayers}`);
  if (hazards.stickyWeb) chips.push("Sticky Web");
  if (chips.length === 0) return null;
  return (
    <span className="inline-flex items-center gap-1 rounded-full border border-stone-500/40 bg-stone-800/80 px-2.5 py-0.5 text-[11px] font-semibold text-stone-200">
      <Mountain className="h-3 w-3 text-amber-300" />
      {sideLabel}: {chips.join(", ")}
    </span>
  );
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
      <span className="mr-1 text-[10px] font-semibold uppercase tracking-wider text-slate-400">
        {label}
      </span>
      {team.map((mon) => {
        const dotClass = mon.fainted
          ? "border-slate-600 bg-slate-700"
          : mon.status !== "NONE"
            ? "border-amber-200 bg-amber-400"
            : "border-emerald-200 bg-emerald-400";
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

const WEATHER_BG_TINT: Record<Weather, string> = {
  NONE: "from-indigo-950/90 via-slate-900/95 to-emerald-950/85",
  SUN: "from-orange-950/80 via-slate-900/95 to-amber-950/80",
  RAIN: "from-sky-950/90 via-slate-900/95 to-indigo-950/85",
  SANDSTORM: "from-amber-950/80 via-stone-900/95 to-yellow-950/75",
  SNOW: "from-cyan-950/85 via-slate-900/95 to-sky-950/85",
};

export function BattleStage({
  state,
  viewerSide,
  activeActor,
  hitTarget,
  faintingSlots = [],
  callout = null,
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
  const isDoubles = state.format === "DOUBLES";
  const slots = isDoubles ? [0, 1] : [0];

  const isSameRef = (ref: SlotRef | null, side: PlayerSide, slot: number) =>
    ref !== null && ref.side === side && ref.slot === slot;

  const isFainting = (side: PlayerSide, slot: number) =>
    faintingSlots.some((ref) => ref.side === side && ref.slot === slot);

  const calloutFor = (side: PlayerSide, slot: number) =>
    callout && callout.side === side && callout.slot === slot ? callout : null;

  const hasFieldConditions =
    (state.weather && state.weather !== "NONE") ||
    (state.terrain && state.terrain !== "NONE") ||
    state.p1Hazards?.stealthRock ||
    (state.p1Hazards?.spikesLayers ?? 0) > 0 ||
    (state.p1Hazards?.toxicSpikesLayers ?? 0) > 0 ||
    state.p1Hazards?.stickyWeb ||
    state.p2Hazards?.stealthRock ||
    (state.p2Hazards?.spikesLayers ?? 0) > 0 ||
    (state.p2Hazards?.toxicSpikesLayers ?? 0) > 0 ||
    state.p2Hazards?.stickyWeb;

  const weatherClass = WEATHER_BG_TINT[state.weather ?? "NONE"] ?? WEATHER_BG_TINT.NONE;

  return (
    <div
      className={`relative flex h-full min-h-[380px] w-full flex-col justify-between overflow-hidden rounded-3xl border border-slate-800 bg-gradient-to-b ${weatherClass} p-3 sm:p-4 shadow-2xl`}
    >
      {/* Stadium atmosphere */}
      <div className="pointer-events-none absolute -top-24 left-1/2 h-56 w-96 -translate-x-1/2 rounded-full bg-sky-500/10 blur-3xl" />

      {/* Top Roster Status Dots & Field HUD */}
      <div>
        <div className="relative mb-2 flex flex-wrap items-center justify-between gap-2">
          <TeamDots team={myTeam} label="Your Team" />
          <TeamDots team={oppTeam} label={state.mode === "PVE" ? "CPU Team" : "Foe Team"} />
        </div>

        {hasFieldConditions ? (
          <div className="relative mb-3 flex flex-wrap items-center gap-1.5">
            <WeatherBadge weather={state.weather} turns={state.weatherTurns} />
            <TerrainBadge terrain={state.terrain} turns={state.terrainTurns} />
            <HazardPills
              hazards={viewerSide === "PLAYER_1" ? state.p1Hazards : state.p2Hazards}
              sideLabel="Your Side"
            />
            <HazardPills
              hazards={viewerSide === "PLAYER_1" ? state.p2Hazards : state.p1Hazards}
              sideLabel="Foe Side"
            />
          </div>
        ) : null}
      </div>

      {isDoubles ? (
        /* 2v2 DOUBLES: Stretched Rectangular Stage — Opponents shifted Right, Player shifted Left */
        <div className="relative flex flex-1 flex-col justify-between gap-2.5 py-1">
          {/* Opponent Row (nudged slightly right) */}
          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 sm:gap-3 sm:pl-12 lg:pl-16">
            {slots.map((slot) => {
              const mon = getVisibleDoublesSlotPokemon(
                getActiveAtSlot(oppTeam, oppIndices, slot),
                isFainting(oppSide, slot)
              );
              const canTarget =
                selectingTarget && mon !== null && !mon.fainted && Boolean(onSelectOpponentSlot);

              if (!mon) {
                return (
                  <div
                    key={`opp-${slot}`}
                    className="min-w-0 flex min-h-[136px] items-center justify-center rounded-2xl border border-dashed border-slate-800/70 bg-slate-950/20 p-2 text-xs text-slate-500"
                  >
                    {state.status === "WAITING_FOR_OPPONENT" ? "Waiting for foe..." : "Empty slot"}
                  </div>
                );
              }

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
                  className={`min-w-0 flex flex-col items-center justify-between gap-2 rounded-2xl border p-2.5 transition ${
                    canTarget
                      ? "cursor-pointer border-2 border-amber-400 bg-amber-500/15 ring-2 ring-amber-400/40 hover:bg-amber-500/25"
                      : "border-slate-800/70 bg-slate-950/30"
                  }`}
                >
                  <HealthBar
                    pokemon={mon}
                    label={`${state.mode === "PVE" ? "CPU" : "Foe"} · Slot ${slot + 1}`}
                    isReady={state.mode === "PVP" && oppReady}
                    compact
                  />

                  <div className="relative flex flex-col items-center pt-1">
                    {canTarget ? (
                      <span className="mb-1 inline-flex items-center gap-1 rounded-full bg-amber-400 px-2.5 py-0.5 text-[10px] font-bold text-slate-950 shadow">
                        <Crosshair className="h-3 w-3" />
                        Select Target
                      </span>
                    ) : null}
                    <PokemonSprite
                      key={`opp-${slot}-${mon.teamIndex}-${mon.speciesId}`}
                      name={mon.name}
                      sprites={mon.sprites}
                      perspective="front"
                      isAttacking={isSameRef(activeActor, oppSide, slot)}
                      isHit={isSameRef(hitTarget, oppSide, slot)}
                      isFainted={mon.currentHp <= 0}
                      callout={calloutFor(oppSide, slot)}
                      compact
                    />
                    <div className="h-3.5 w-32 -mt-2 rounded-full border border-indigo-400/25 bg-indigo-500/15 blur-[1px]" />
                  </div>
                </div>
              );
            })}
          </div>

          {/* Center Battlefield Horizon */}
          <div className="h-px w-full bg-gradient-to-r from-transparent via-cyan-400/35 to-transparent" />

          {/* Player Row (nudged slightly left) */}
          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 sm:gap-3 sm:pr-12 lg:pr-16">
            {slots.map((slot) => {
              const mon = getVisibleDoublesSlotPokemon(
                getActiveAtSlot(myTeam, myIndices, slot),
                isFainting(viewerSide, slot)
              );
              const isCommanding =
                commandingSlot === slot && mon !== null && !mon.fainted;

              if (!mon) {
                return (
                  <div
                    key={`me-${slot}`}
                    className="min-w-0 flex min-h-[136px] items-center justify-center rounded-2xl border border-dashed border-slate-800/70 bg-slate-950/20 p-2 text-xs text-slate-500"
                  >
                    Empty slot
                  </div>
                );
              }

              return (
                <div
                  key={`me-${slot}`}
                  className={`min-w-0 flex flex-col items-center justify-between gap-2 rounded-2xl border p-2.5 transition ${
                    isCommanding
                      ? "border-amber-400/70 bg-amber-500/10 ring-1 ring-amber-400/35"
                      : "border-slate-800/70 bg-slate-950/30"
                  }`}
                >
                  <div className="relative flex flex-col items-center">
                    <PokemonSprite
                      key={`me-${slot}-${mon.teamIndex}-${mon.speciesId}`}
                      name={mon.name}
                      sprites={mon.sprites}
                      perspective="back"
                      isAttacking={isSameRef(activeActor, viewerSide, slot)}
                      isHit={isSameRef(hitTarget, viewerSide, slot)}
                      isFainted={mon.currentHp <= 0}
                      callout={calloutFor(viewerSide, slot)}
                      compact
                    />
                    <div className="h-4 w-36 -mt-2.5 rounded-full border border-emerald-400/35 bg-emerald-500/25 blur-[1px]" />
                  </div>

                  <HealthBar
                    pokemon={mon}
                    label={`You · Slot ${slot + 1}`}
                    isReady={state.mode === "PVP" && myReady}
                    compact
                  />
                </div>
              );
            })}
          </div>
        </div>
      ) : (
        /* 1v1 SINGLES: Stretched Diagonal Rectangle — Player clearly Left, Opponent clearly Right */
        <div className="relative flex flex-1 flex-col justify-between gap-3 py-1">
          {/* Opponent Row: HUD Left, Sprite Right */}
          {(() => {
            const oppMon = getActiveAtSlot(oppTeam, oppIndices, 0);
            return (
              <div className="flex flex-col-reverse items-center justify-between gap-4 sm:flex-row sm:items-start sm:pl-6">
                <div className="w-full max-w-[290px]">
                  {oppMon ? (
                    <HealthBar
                      pokemon={oppMon}
                      label={state.mode === "PVE" ? "CPU Opponent" : "Opponent"}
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

                <div className="relative flex flex-col items-center shrink-0 sm:mr-8">
                  {oppMon ? (
                    <PokemonSprite
                      key={`opp-0-${oppMon.teamIndex}-${oppMon.speciesId}`}
                      name={oppMon.name}
                      sprites={oppMon.sprites}
                      perspective="front"
                      isAttacking={isSameRef(activeActor, oppSide, 0)}
                      isHit={isSameRef(hitTarget, oppSide, 0)}
                      isFainted={oppMon.currentHp <= 0}
                      callout={calloutFor(oppSide, 0)}
                    />
                  ) : (
                    <div className="flex h-32 w-32 items-center justify-center rounded-full border border-dashed border-slate-700 text-xs text-slate-500">
                      —
                    </div>
                  )}
                  <div className="h-4 w-40 -mt-3 rounded-full border border-indigo-400/30 bg-indigo-500/20 blur-[1px]" />
                </div>
              </div>
            );
          })()}

          <div className="h-px w-full bg-gradient-to-r from-transparent via-cyan-400/30 to-transparent" />

          {/* Player Row: Sprite clearly Left, HUD Right */}
          {(() => {
            const myMon = getActiveAtSlot(myTeam, myIndices, 0);
            return (
              <div className="flex flex-col items-center justify-between gap-4 sm:flex-row sm:items-end sm:pr-6">
                <div className="relative flex flex-col items-center shrink-0 sm:ml-8">
                  {myMon ? (
                    <PokemonSprite
                      key={`me-0-${myMon.teamIndex}-${myMon.speciesId}`}
                      name={myMon.name}
                      sprites={myMon.sprites}
                      perspective="back"
                      isAttacking={isSameRef(activeActor, viewerSide, 0)}
                      isHit={isSameRef(hitTarget, viewerSide, 0)}
                      isFainted={myMon.currentHp <= 0}
                      callout={calloutFor(viewerSide, 0)}
                    />
                  ) : (
                    <div className="flex h-32 w-32 items-center justify-center rounded-full border border-dashed border-slate-700 text-xs text-slate-500">
                      —
                    </div>
                  )}
                  <div className="h-5 w-44 -mt-3 rounded-full border border-emerald-400/35 bg-emerald-500/25 blur-[1px]" />
                </div>

                {myMon ? (
                  <HealthBar
                    pokemon={myMon}
                    label="You"
                    isReady={state.mode === "PVP" && myReady}
                  />
                ) : null}
              </div>
            );
          })()}
        </div>
      )}
    </div>
  );
}
