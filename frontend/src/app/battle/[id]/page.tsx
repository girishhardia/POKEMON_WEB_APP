"use client";

import { use, useCallback, useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { ArrowLeft, ArrowLeftRight, Flag, History, RotateCcw, Swords, Trophy, Wifi, WifiOff } from "lucide-react";
import {
  fetchBattleState,
  forfeitBattleRest,
  loadBattleSession,
  StoredBattleSession,
  submitActionRest,
} from "@/lib/api";
import {
  ActionInputDTO,
  BattleStateDTO,
  ForcedSwitchInputDTO,
  PlayerSide,
  PokemonStateDTO,
} from "@/types/battle";
import { useEventQueue } from "@/hooks/useEventQueue";
import { useBattleSocket } from "@/hooks/useBattleSocket";
import { BattleStage } from "@/components/arena/BattleStage";
import { MoveGrid } from "@/components/controls/MoveGrid";
import { SwitchPanel } from "@/components/controls/SwitchPanel";
import { ForcedSwitchPanel } from "@/components/controls/ForcedSwitchPanel";
import { BattleMessageBox } from "@/components/controls/BattleMessageBox";
import { BattleLog } from "@/components/controls/BattleLog";
import { RoomShareCard } from "@/components/controls/RoomShareCard";

function getLivingSlots(
  team: PokemonStateDTO[],
  indices: (number | null)[]
): number[] {
  const living: number[] = [];
  for (let s = 0; s < indices.length; s++) {
    const idx = indices[s];
    if (idx !== null && idx !== undefined && team[idx] && !team[idx].fainted) {
      living.push(s);
    }
  }
  return living;
}

function getEmptySlots(
  team: PokemonStateDTO[],
  indices: (number | null)[]
): number[] {
  const empty: number[] = [];
  for (let s = 0; s < indices.length; s++) {
    const idx = indices[s];
    const mon = idx !== null && idx !== undefined ? team[idx] : null;
    if (!mon || mon.fainted) {
      empty.push(s);
    }
  }
  return empty;
}

export default function BattleArenaPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id: battleId } = use(params);
  const [session, setSession] = useState<StoredBattleSession | null>(null);
  const [initialState, setInitialState] = useState<BattleStateDTO | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [submittingMove, setSubmittingMove] = useState(false);
  const [fullLogsOpen, setFullLogsOpen] = useState(false);
  const [confirmForfeit, setConfirmForfeit] = useState(false);
  const [controlTab, setControlTab] = useState<"FIGHT" | "SWITCH">("FIGHT");

  const [queuedActions, setQueuedActions] = useState<ActionInputDTO[]>([]);
  const [pendingTargetMove, setPendingTargetMove] = useState<{
    activeSlot: number;
    moveIndex: number;
  } | null>(null);
  const [queuedForcedSwitches, setQueuedForcedSwitches] = useState<
    ForcedSwitchInputDTO[]
  >([]);

  const viewerSide: PlayerSide = session?.side ?? "PLAYER_1";

  const {
    displayedState,
    isAnimating,
    activeActor,
    hitTarget,
    faintingSlots,
    callout,
    logs,
    currentTurnLogs,
    activeMessage,
    enqueueResolution,
    syncSnapshot,
  } = useEventQueue(initialState, viewerSide);

  useEffect(() => {
    setSession(loadBattleSession(battleId));
    let active = true;
    fetchBattleState(battleId)
      .then((state) => {
        if (!active) return;
        setInitialState(state);
        syncSnapshot(state);
      })
      .catch((err: unknown) => {
        if (!active) return;
        setLoadError(
          err instanceof Error ? err.message : "Battle not found."
        );
      });
    return () => {
      active = false;
    };
  }, [battleId, syncSnapshot]);

  const handleSocketError = useCallback((msg: string) => {
    setActionError(msg);
    setSubmittingMove(false);
  }, []);

  const handleSocketResolution = useCallback(
    (resolution: Parameters<typeof enqueueResolution>[0]) => {
      setActionError(null);
      setSubmittingMove(false);
      setQueuedActions([]);
      setPendingTargetMove(null);
      setQueuedForcedSwitches([]);
      enqueueResolution(resolution);
    },
    [enqueueResolution]
  );

  const { connected, sendPayloadViaSocket } = useBattleSocket(
    battleId,
    session?.playerToken ?? null,
    handleSocketResolution,
    handleSocketError
  );

  const myTeam = useMemo(() => {
    if (!displayedState) return [];
    return viewerSide === "PLAYER_1"
      ? displayedState.p1Team
      : displayedState.p2Team;
  }, [displayedState, viewerSide]);

  const oppTeam = useMemo(() => {
    if (!displayedState) return [];
    return viewerSide === "PLAYER_1"
      ? displayedState.p2Team
      : displayedState.p1Team;
  }, [displayedState, viewerSide]);

  const myIndices = useMemo(() => {
    if (!displayedState) return [];
    return viewerSide === "PLAYER_1"
      ? displayedState.p1ActiveIndices
      : displayedState.p2ActiveIndices;
  }, [displayedState, viewerSide]);

  const oppIndices = useMemo(() => {
    if (!displayedState) return [];
    return viewerSide === "PLAYER_1"
      ? displayedState.p2ActiveIndices
      : displayedState.p1ActiveIndices;
  }, [displayedState, viewerSide]);

  const livingMySlots = useMemo(
    () => getLivingSlots(myTeam, myIndices),
    [myTeam, myIndices]
  );
  const livingOppSlots = useMemo(
    () => getLivingSlots(oppTeam, oppIndices),
    [oppTeam, oppIndices]
  );
  const emptyMySlots = useMemo(
    () => getEmptySlots(myTeam, myIndices),
    [myTeam, myIndices]
  );

  const submitFinalPayload = async (payload: {
    actions?: ActionInputDTO[];
    forcedSwitches?: ForcedSwitchInputDTO[];
  }) => {
    if (!session || !displayedState) return;
    setActionError(null);
    setSubmittingMove(true);
    setPendingTargetMove(null);

    if (displayedState.mode === "PVP" && connected) {
      const sent = sendPayloadViaSocket(payload);
      if (sent) {
        setQueuedActions([]);
        setQueuedForcedSwitches([]);
        setSubmittingMove(false);
        return;
      }
    }

    try {
      const res = await submitActionRest(
        battleId,
        session.playerToken,
        payload
      );
      setQueuedActions([]);
      setQueuedForcedSwitches([]);
      if (res.resolved && res.resolution) {
        enqueueResolution(res.resolution);
      } else {
        syncSnapshot(res.battleState);
      }
    } catch (err: unknown) {
      setActionError(
        err instanceof Error ? err.message : "Failed to submit action."
      );
    } finally {
      setSubmittingMove(false);
    }
  };

  if (loadError) {
    return (
      <main className="mx-auto max-w-3xl px-4 py-16 text-center">
        <div className="rounded-2xl border border-rose-500/40 bg-rose-500/10 p-8">
          <h1 className="text-xl font-bold text-white">Battle Unavailable</h1>
          <p className="mt-2 text-sm text-rose-200">{loadError}</p>
          <Link
            href="/"
            className="mt-6 inline-flex items-center gap-2 rounded-xl bg-amber-400 px-5 py-2.5 text-sm font-bold text-slate-950"
          >
            <ArrowLeft className="h-4 w-4" />
            Return Home
          </Link>
        </div>
      </main>
    );
  }

  if (!displayedState) {
    return (
      <main className="mx-auto max-w-5xl px-4 py-16 text-center text-slate-400">
        Loading battle arena...
      </main>
    );
  }

  const alreadyLockedThisTurn =
    displayedState.mode === "PVP" &&
    (viewerSide === "PLAYER_1" ? displayedState.p1Ready : displayedState.p2Ready);

  const myNeedsSwitch =
    viewerSide === "PLAYER_1"
      ? displayedState.p1NeedsSwitch
      : displayedState.p2NeedsSwitch;

  const currentSlotIndex = livingMySlots[queuedActions.length] ?? null;
  const currentPokemon =
    currentSlotIndex !== null && myIndices[currentSlotIndex] !== null
      ? myTeam[myIndices[currentSlotIndex]!] ?? null
      : null;

  const canAct =
    Boolean(session) &&
    displayedState.status === "IN_PROGRESS" &&
    !isAnimating &&
    !submittingMove &&
    !alreadyLockedThisTurn &&
    currentSlotIndex !== null;

  const isForcedSwitchPhase =
    Boolean(session) &&
    displayedState.status === "AWAITING_FORCED_SWITCH" &&
    myNeedsSwitch &&
    !isAnimating &&
    !submittingMove &&
    !alreadyLockedThisTurn;

  const availableBenchCount = myTeam.filter(
    (m) => !m.fainted && !myIndices.includes(m.teamIndex)
  ).length;
  const forcedSwitchCountNeeded = Math.min(emptyMySlots.length, availableBenchCount);
  const currentForcedSlot =
    emptyMySlots[queuedForcedSwitches.length] ?? emptyMySlots[0] ?? 0;

  const queueOrSubmitAction = (action: ActionInputDTO) => {
    const nextActions = [...queuedActions, action];
    if (nextActions.length >= livingMySlots.length) {
      void submitFinalPayload({ actions: nextActions });
    } else {
      setQueuedActions(nextActions);
      setPendingTargetMove(null);
      setControlTab("FIGHT");
    }
  };

  const handleSelectMove = (moveIndex: number) => {
    if (currentSlotIndex === null || !currentPokemon) return;
    const foeSide: PlayerSide =
      viewerSide === "PLAYER_1" ? "PLAYER_2" : "PLAYER_1";
    const move = currentPokemon.moves[moveIndex];
    const needsManualTarget =
      displayedState.format === "DOUBLES" &&
      livingOppSlots.length > 1 &&
      !currentPokemon.mustRecharge &&
      currentPokemon.chargingMoveIndex === null &&
      move?.targetScope === "SINGLE_OPPONENT";

    if (needsManualTarget) {
      setPendingTargetMove({ activeSlot: currentSlotIndex, moveIndex });
      return;
    }

    queueOrSubmitAction({
      type: "MOVE",
      activeSlot: currentSlotIndex,
      moveIndex,
      targetSide: foeSide,
      targetSlot: livingOppSlots[0] ?? 0,
    });
  };

  const handleSelectTarget = (foeSlot: number) => {
    if (!pendingTargetMove) return;
    const foeSide: PlayerSide =
      viewerSide === "PLAYER_1" ? "PLAYER_2" : "PLAYER_1";
    queueOrSubmitAction({
      type: "MOVE",
      activeSlot: pendingTargetMove.activeSlot,
      moveIndex: pendingTargetMove.moveIndex,
      targetSide: foeSide,
      targetSlot: foeSlot,
    });
  };

  const handleSwitchTo = (teamIndex: number) => {
    if (currentSlotIndex === null) return;
    queueOrSubmitAction({
      type: "SWITCH",
      activeSlot: currentSlotIndex,
      teamIndex,
    });
  };

  const handleForcedSwitchChoice = (teamIndex: number) => {
    const next = [
      ...queuedForcedSwitches,
      { activeSlot: currentForcedSlot, teamIndex },
    ];
    if (next.length >= forcedSwitchCountNeeded) {
      void submitFinalPayload({ forcedSwitches: next });
    } else {
      setQueuedForcedSwitches(next);
    }
  };

  const reservedBenchForTurn = queuedActions
    .filter((a) => a.type === "SWITCH" && a.teamIndex !== undefined)
    .map((a) => a.teamIndex!);

  const waitingReason =
    displayedState.status === "WAITING_FOR_OPPONENT"
      ? "Waiting for opponent..."
      : isAnimating
        ? "Resolving turn..."
        : displayedState.status === "AWAITING_FORCED_SWITCH" && !myNeedsSwitch
          ? "Opponent choosing replacement..."
          : alreadyLockedThisTurn
            ? "Move locked — waiting for opponent"
            : !session
              ? "Spectator mode"
              : pendingTargetMove
                ? "Click a target on the field"
                : null;

  const isFinished = displayedState.status === "FINISHED" && !isAnimating;
  const userWon = displayedState.winner === viewerSide;

  const firstLivingOppIdx =
    livingOppSlots.length > 0 ? oppIndices[livingOppSlots[0]] : null;
  const firstLivingOpp =
    firstLivingOppIdx !== null && firstLivingOppIdx !== undefined
      ? oppTeam[firstLivingOppIdx] ?? null
      : null;

  const handleForfeit = async () => {
    if (!session || submittingMove) return;
    setSubmittingMove(true);
    setConfirmForfeit(false);
    setActionError(null);
    try {
      const res = await forfeitBattleRest(battleId, session.playerToken);
      if (res.resolved && res.resolution) {
        enqueueResolution(res.resolution);
      } else {
        syncSnapshot(res.battleState);
      }
    } catch (err: unknown) {
      setActionError(
        err instanceof Error ? err.message : "Failed to forfeit battle."
      );
    } finally {
      setSubmittingMove(false);
    }
  };

  return (
    <main className="mx-auto flex w-full max-w-7xl flex-col gap-2.5 px-3 py-2.5 sm:px-5 lg:h-dvh lg:overflow-hidden">
      <header className="flex shrink-0 flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <Link
            href="/"
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-800 bg-slate-900 px-3 py-1.5 text-xs font-semibold text-slate-300 hover:border-slate-600 hover:text-white"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            Home
          </Link>
          <div>
            <h1 className="text-lg font-bold text-white leading-tight">
              {displayedState.format === "DOUBLES" ? "2v2 Doubles" : "1v1 Singles"}{" "}
              {displayedState.mode === "PVE" ? "vs. AI" : "PvP Room"}
            </h1>
            <p className="font-mono text-xs text-slate-400">
              Battle #{displayedState.battleId} · Turn {displayedState.turnNumber}
              {displayedState.roomCode ? ` · Room ${displayedState.roomCode}` : ""}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {session && !isFinished && displayedState.status !== "WAITING_FOR_OPPONENT" ? (
            confirmForfeit ? (
              <div className="inline-flex items-center gap-1.5">
                <button
                  type="button"
                  disabled={submittingMove}
                  onClick={() => void handleForfeit()}
                  className="rounded-xl border border-rose-400 bg-rose-500 px-3 py-1.5 text-xs font-bold text-white hover:bg-rose-400"
                >
                  Confirm Forfeit
                </button>
                <button
                  type="button"
                  onClick={() => setConfirmForfeit(false)}
                  className="rounded-xl border border-slate-700 bg-slate-900 px-2.5 py-1.5 text-xs text-slate-300"
                >
                  Cancel
                </button>
              </div>
            ) : (
              <button
                type="button"
                onClick={() => setConfirmForfeit(true)}
                className="inline-flex items-center gap-1.5 rounded-xl border border-rose-500/40 bg-rose-500/10 px-3 py-1.5 text-xs font-semibold text-rose-200 hover:bg-rose-500/20"
              >
                <Flag className="h-3.5 w-3.5" />
                Forfeit
              </button>
            )
          ) : null}

          <span
            className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-medium ${
              connected
                ? "border-emerald-500/40 bg-emerald-500/10 text-emerald-300"
                : "border-slate-700 bg-slate-900 text-slate-400"
            }`}
          >
            {connected ? (
              <Wifi className="h-3.5 w-3.5" />
            ) : (
              <WifiOff className="h-3.5 w-3.5" />
            )}
            {connected ? "Live WS" : "REST Fallback"}
          </span>
        </div>
      </header>

      {displayedState.status === "WAITING_FOR_OPPONENT" && displayedState.roomCode ? (
        <div className="shrink-0">
          <RoomShareCard roomCode={displayedState.roomCode} />
        </div>
      ) : null}

      {isFinished ? (
        <div
          className={`flex shrink-0 flex-col sm:flex-row sm:items-center sm:justify-between gap-3 rounded-2xl border p-3 sm:px-4 sm:py-3 ${
            userWon
              ? "border-amber-400/50 bg-amber-500/15"
              : "border-rose-500/40 bg-rose-500/10"
          }`}
        >
          <div className="flex items-center gap-3">
            <Trophy
              className={`h-8 w-8 ${
                userWon ? "text-amber-300" : "text-rose-300"
              }`}
            />
            <div>
              <h2 className="text-xl font-extrabold text-white">
                {userWon ? "Victory!" : "Defeat!"}
              </h2>
              <p className="text-sm text-slate-200">
                {userWon
                  ? "Your team prevailed in the arena."
                  : "All your Pokémon fainted. Rematch anytime!"}
              </p>
            </div>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <Link
              href="/select"
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-amber-400 px-5 py-2.5 text-sm font-bold text-slate-950 hover:brightness-105"
            >
              <RotateCcw className="h-4 w-4" />
              Play Again
            </Link>
            <Link
              href="/history"
              className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-slate-700 bg-slate-900 px-4 py-2.5 text-sm font-semibold text-slate-200 hover:border-slate-500"
            >
              <History className="h-4 w-4" />
              Match History
            </Link>
            <Link
              href="/"
              className="inline-flex items-center justify-center rounded-xl border border-slate-700 bg-slate-900 px-4 py-2.5 text-sm font-semibold text-slate-200 hover:border-slate-500"
            >
              Home
            </Link>
          </div>
        </div>
      ) : null}

      <div className="grid min-h-0 flex-1 grid-cols-1 gap-4 lg:grid-cols-12">
        {/* Left: Stretched Rectangular Battle Stage */}
        <div className="min-h-0 lg:col-span-7 lg:h-full">
          <BattleStage
            state={displayedState}
            viewerSide={viewerSide}
            activeActor={activeActor}
            hitTarget={hitTarget}
            faintingSlots={faintingSlots}
            callout={callout}
            commandingSlot={canAct ? currentSlotIndex : null}
            selectingTarget={Boolean(pendingTargetMove)}
            onSelectOpponentSlot={handleSelectTarget}
          />
        </div>

        {/* Right: Move/Switch Controls on top, Battle Logs directly below */}
        <div className="flex min-h-0 flex-col gap-2.5 lg:col-span-5 lg:h-full">
          <div className="shrink-0 max-h-[52vh] overflow-y-auto space-y-2 pr-0.5">
          {actionError ? (
            <div
              role="alert"
              className="rounded-xl border border-rose-500/40 bg-rose-500/10 px-4 py-2.5 text-sm text-rose-200"
            >
              {actionError}
            </div>
          ) : null}

          {isForcedSwitchPhase ? (
            <ForcedSwitchPanel
              neededSlot={currentForcedSlot}
              team={myTeam}
              activeIndices={myIndices}
              reservedBenchIndices={queuedForcedSwitches.map((s) => s.teamIndex)}
              disabled={submittingMove}
              onChooseReplacement={handleForcedSwitchChoice}
            />
          ) : currentPokemon ? (
            <div className="space-y-3">
              {displayedState.format === "DOUBLES" && canAct ? (
                <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-amber-400/30 bg-amber-500/10 px-4 py-2 text-xs">
                  <span className="font-semibold text-amber-200">
                    Commanding Slot {(currentSlotIndex ?? 0) + 1}: {currentPokemon.name}
                  </span>
                  {queuedActions.length > 0 ? (
                    <button
                      type="button"
                      onClick={() => {
                        setQueuedActions([]);
                        setPendingTargetMove(null);
                      }}
                      className="font-semibold text-amber-300 underline"
                    >
                      Undo Slot 1 Action
                    </button>
                  ) : null}
                </div>
              ) : null}

              {pendingTargetMove ? (
                <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-amber-400 bg-amber-500/15 px-4 py-3">
                  <span className="text-sm font-bold text-amber-200">
                    Select target for {currentPokemon.moves[pendingTargetMove.moveIndex]?.name}:
                  </span>
                  <div className="flex flex-wrap gap-2">
                    {livingOppSlots.map((foeSlot) => {
                      const foeIdx = oppIndices[foeSlot];
                      const foeMon = foeIdx !== null && foeIdx !== undefined ? oppTeam[foeIdx] : null;
                      return (
                        <button
                          key={foeSlot}
                          type="button"
                          onClick={() => handleSelectTarget(foeSlot)}
                          className="rounded-lg bg-amber-400 px-3 py-1.5 text-xs font-bold text-slate-950 hover:brightness-105"
                        >
                          Slot {foeSlot + 1}: {foeMon?.name ?? "Foe"}
                        </button>
                      );
                    })}
                    <button
                      type="button"
                      onClick={() => setPendingTargetMove(null)}
                      className="rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs font-semibold text-slate-300"
                    >
                      Cancel
                    </button>
                  </div>
                </div>
              ) : null}

              {myTeam.length > 1 ? (
                <div className="inline-flex rounded-xl border border-slate-800 bg-slate-900 p-1">
                  <button
                    type="button"
                    onClick={() => setControlTab("FIGHT")}
                    className={`inline-flex items-center gap-1.5 rounded-lg px-4 py-1.5 text-xs font-bold transition ${
                      controlTab === "FIGHT"
                        ? "bg-amber-400 text-slate-950"
                        : "text-slate-300 hover:text-white"
                    }`}
                  >
                    <Swords className="h-3.5 w-3.5" />
                    Fight
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setPendingTargetMove(null);
                      setControlTab("SWITCH");
                    }}
                    className={`inline-flex items-center gap-1.5 rounded-lg px-4 py-1.5 text-xs font-bold transition ${
                      controlTab === "SWITCH"
                        ? "bg-amber-400 text-slate-950"
                        : "text-slate-300 hover:text-white"
                    }`}
                  >
                    <ArrowLeftRight className="h-3.5 w-3.5" />
                    Switch Pokémon
                  </button>
                </div>
              ) : null}

              {controlTab === "FIGHT" || myTeam.length <= 1 ? (
                <MoveGrid
                  moves={currentPokemon.moves}
                  defenderTypes={firstLivingOpp?.types}
                  mustRecharge={currentPokemon.mustRecharge}
                  chargingMoveIndex={currentPokemon.chargingMoveIndex}
                  disabled={!canAct}
                  waitingReason={waitingReason}
                  onSelectMove={handleSelectMove}
                />
              ) : (
                <SwitchPanel
                  team={myTeam}
                  activeIndices={myIndices}
                  reservedBenchIndices={reservedBenchForTurn}
                  disabled={!canAct || Boolean(currentPokemon.mustRecharge) || currentPokemon.chargingMoveIndex !== null}
                  onSwitchTo={handleSwitchTo}
                />
              )}
            </div>
          ) : null}
          </div>

          <div className="min-h-0 flex-1">
            <BattleMessageBox
              turnNumber={displayedState.turnNumber}
              status={displayedState.status}
              pokemonName={currentPokemon?.name ?? null}
              currentTurnLogs={currentTurnLogs}
              activeMessage={activeMessage}
              isAnimating={isAnimating}
              waitingForOpponentMove={alreadyLockedThisTurn}
              totalLogsCount={logs.length}
              onOpenFullLogs={() => setFullLogsOpen(true)}
            />
          </div>
        </div>
      </div>

      <BattleLog
        logs={logs}
        open={fullLogsOpen}
        onClose={() => setFullLogsOpen(false)}
      />
    </main>
  );
}
