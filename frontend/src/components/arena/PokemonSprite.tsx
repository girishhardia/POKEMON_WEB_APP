"use client";

import { useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { SlotCallout } from "@/hooks/useEventQueue";
import { SpriteSet } from "@/types/battle";

interface PokemonSpriteProps {
  name: string;
  sprites: SpriteSet;
  perspective: "front" | "back";
  isAttacking: boolean;
  isHit: boolean;
  isFainted: boolean;
  compact?: boolean;
  callout?: SlotCallout | null;
}

const CALLOUT_STYLES: Record<SlotCallout["tone"], string> = {
  damage: "border-rose-400/70 bg-rose-950/90 text-rose-100",
  crit: "border-amber-300 bg-amber-500 text-slate-950",
  heal: "border-emerald-300/70 bg-emerald-950/90 text-emerald-200",
  buff: "border-sky-300/70 bg-sky-950/90 text-sky-100",
  debuff: "border-orange-400/70 bg-orange-950/90 text-orange-100",
  status: "border-purple-400/70 bg-purple-950/90 text-purple-100",
  neutral: "border-slate-300/50 bg-slate-900/90 text-white",
};

export function PokemonSprite({
  name,
  sprites,
  perspective,
  isAttacking,
  isHit,
  isFainted,
  compact = false,
  callout = null,
}: PokemonSpriteProps) {
  const candidates =
    perspective === "back"
      ? [sprites.backAnimated, sprites.backStatic, sprites.frontAnimated, sprites.frontStatic]
      : [sprites.frontAnimated, sprites.frontStatic];

  const [fallbackIdx, setFallbackIdx] = useState(0);
  const currentSrc = candidates[Math.min(fallbackIdx, candidates.length - 1)] ?? sprites.frontStatic;

  const isDistinctBackSprite =
    currentSrc !== sprites.frontStatic && currentSrc !== sprites.frontAnimated;
  const shouldMirrorForBack = perspective === "back" && !isDistinctBackSprite;

  const lungeX = isAttacking ? (perspective === "back" ? 38 : -38) : 0;
  const lungeY = isAttacking ? (perspective === "back" ? -16 : 16) : 0;

  const sizeClass = compact
    ? perspective === "back"
      ? "h-24 w-24 sm:h-28 sm:w-28"
      : "h-20 w-20 sm:h-24 sm:w-24"
    : perspective === "back"
      ? "h-32 w-32 sm:h-36 sm:w-36"
      : "h-28 w-28 sm:h-32 sm:w-32";

  return (
    <div className="relative flex items-center justify-center">
      {/* Impact shockwave burst on hit */}
      {isHit ? (
        <span className="pointer-events-none absolute h-20 w-20 rounded-full border-4 border-amber-300/80 bg-rose-500/30 animate-impact-burst" />
      ) : null}

      {/* Floating battle VFX badge (damage / crit / heal / stat / move banner) */}
      <AnimatePresence>
        {callout ? (
          <motion.div
            key={callout.id}
            initial={{ opacity: 0, y: 12, scale: 0.75 }}
            animate={{ opacity: 1, y: -18, scale: 1 }}
            exit={{ opacity: 0, y: -32, scale: 0.9 }}
            transition={{ duration: 0.28, ease: "easeOut" }}
            className={`pointer-events-none absolute -top-2 z-20 whitespace-nowrap rounded-xl border px-2.5 py-1 text-center font-mono text-xs font-extrabold shadow-xl ${
              CALLOUT_STYLES[callout.tone]
            }`}
          >
            <div>{callout.text}</div>
            {callout.subtext ? (
              <div className="text-[9px] tracking-wider opacity-95">{callout.subtext}</div>
            ) : null}
          </motion.div>
        ) : null}
      </AnimatePresence>

      <motion.div
        initial={{ opacity: 0, y: -12, scale: 0.88 }}
        animate={{
          x: lungeX,
          y: isFainted ? 38 : lungeY,
          opacity: isFainted ? 0 : 1,
          scale: isFainted ? 0.8 : isAttacking ? 1.08 : 1,
        }}
        transition={{
          duration: isFainted ? 0.55 : isAttacking ? 0.22 : 0.28,
          ease: "easeOut",
        }}
        className={`relative flex items-center justify-center ${
          isHit ? "animate-hit-flash" : ""
        }`}
      >
        <img
          src={currentSrc}
          alt={name}
          onError={() => {
            setFallbackIdx((prev) =>
              prev + 1 < candidates.length ? prev + 1 : prev
            );
          }}
          className={`pixel-sprite select-none object-contain drop-shadow-[0_14px_18px_rgba(0,0,0,0.7)] ${sizeClass} ${
            shouldMirrorForBack ? "-scale-x-100" : ""
          }`}
        />
      </motion.div>
    </div>
  );
}
