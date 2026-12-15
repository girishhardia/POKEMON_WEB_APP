"use client";

import { MoveSlotDTO, PokemonType } from "@/types/battle";
import { getTypeEffectiveness, getTypeTheme } from "@/lib/typeColors";

interface MoveGridProps {
  moves: MoveSlotDTO[];
  defenderTypes?: PokemonType[];
  mustRecharge?: boolean;
  chargingMoveIndex?: number | null;
  disabled: boolean;
  waitingReason: string | null;
  onSelectMove: (index: number) => void;
}

function EffectivenessBadge({
  move,
  defenderTypes,
}: {
  move: MoveSlotDTO;
  defenderTypes?: PokemonType[];
}) {
  if (move.category === "STATUS" || !defenderTypes || defenderTypes.length === 0) {
    return null;
  }
  const eff = getTypeEffectiveness(move.type, defenderTypes);
  if (eff === 1) return null;
  const label = eff === 4 ? "4×" : eff === 2 ? "2×" : eff === 0.5 ? "0.5×" : eff === 0.25 ? "0.25×" : "0×";
  const cls =
    eff >= 2
      ? "bg-emerald-400 text-slate-950"
      : eff === 0
        ? "bg-rose-900/90 text-rose-200"
        : "bg-slate-950/75 text-amber-200";
  return (
    <span className={`rounded px-1.5 py-0.5 font-mono text-[10px] font-extrabold ${cls}`}>
      {label}
    </span>
  );
}

export function MoveGrid({
  moves,
  defenderTypes,
  mustRecharge = false,
  chargingMoveIndex = null,
  disabled,
  waitingReason,
  onSelectMove,
}: MoveGridProps) {
  const anyPpLeft = moves.some((m) => m.currentPp > 0);
  const forcedChargingMove =
    chargingMoveIndex !== null && chargingMoveIndex !== undefined
      ? moves[chargingMoveIndex] ?? null
      : null;

  return (
    <div className="rounded-2xl border border-slate-800 bg-slate-900/80 p-3 backdrop-blur">
      <div className="mb-2 flex items-center justify-between">
        <h2 className="text-sm font-semibold uppercase tracking-wider text-slate-300">
          Choose Move
        </h2>
        {waitingReason ? (
          <span className="rounded-full bg-amber-500/15 px-3 py-0.5 text-xs font-medium text-amber-300 border border-amber-400/30">
            {waitingReason}
          </span>
        ) : null}
      </div>

      {mustRecharge ? (
        <button
          type="button"
          disabled={disabled}
          onClick={() => onSelectMove(0)}
          className="w-full rounded-xl border border-amber-400/50 bg-amber-500/20 p-4 text-center text-base font-bold text-amber-200 transition hover:bg-amber-500/30 disabled:cursor-not-allowed disabled:opacity-45"
        >
          Must Recharge (Continue Turn)
        </button>
      ) : forcedChargingMove ? (
        <button
          type="button"
          disabled={disabled}
          onClick={() => onSelectMove(chargingMoveIndex!)}
          className="w-full rounded-xl border border-sky-400/50 bg-sky-500/20 p-4 text-center text-base font-bold text-sky-100 transition hover:bg-sky-500/30 disabled:cursor-not-allowed disabled:opacity-45"
        >
          Unleash {forcedChargingMove.name}!
        </button>
      ) : !anyPpLeft ? (
        <button
          type="button"
          disabled={disabled}
          onClick={() => onSelectMove(0)}
          className="w-full rounded-xl border border-rose-400/50 bg-rose-600/25 p-4 text-center text-base font-bold text-rose-100 transition hover:bg-rose-600/35 disabled:cursor-not-allowed disabled:opacity-45"
        >
          Use Struggle (Out of PP!)
        </button>
      ) : (
        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-1 xl:grid-cols-2">
          {moves.map((move, idx) => {
            const theme = getTypeTheme(move.type);
            const outOfPp = move.currentPp <= 0;
            const isDisabled = disabled || outOfPp;
            return (
              <button
                key={move.id}
                type="button"
                disabled={isDisabled}
                onClick={() => onSelectMove(idx)}
                title={move.description}
                className={`group flex flex-col justify-between rounded-xl border p-2.5 sm:p-3 text-left transition-all ${theme.bg} ${theme.border} ${theme.text} shadow-md ${theme.glow} disabled:cursor-not-allowed disabled:opacity-45`}
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-sm sm:text-base font-bold tracking-tight">{move.name}</span>
                  <div className="flex items-center gap-1">
                    <EffectivenessBadge move={move} defenderTypes={defenderTypes} />
                    {move.targetScope === "ALL_OPPONENTS" ? (
                      <span className="rounded bg-black/25 px-1.5 py-0.5 font-mono text-[10px] font-semibold">
                        ALL FOES
                      </span>
                    ) : move.targetScope === "ALL_OTHERS" ? (
                      <span className="rounded bg-black/25 px-1.5 py-0.5 font-mono text-[10px] font-semibold">
                        ALL FIELD
                      </span>
                    ) : null}
                    <span className="rounded bg-black/25 px-2 py-0.5 font-mono text-[11px] font-semibold">
                      {move.type}
                    </span>
                  </div>
                </div>
                <div className="mt-1.5 flex items-center justify-between font-mono text-[11px] opacity-90">
                  <span>
                    {move.category}
                    {move.power > 0 ? ` · PWR ${move.power}` : " · STATUS"}
                    {move.accuracy ? ` · ${move.accuracy}%` : " · —"}
                  </span>
                  <span>
                    PP {move.currentPp}/{move.maxPp}
                  </span>
                </div>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}
