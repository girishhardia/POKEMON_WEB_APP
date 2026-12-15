"use client";

import { useState } from "react";
import { motion } from "framer-motion";
import { SpriteSet } from "@/types/battle";

interface PokemonSpriteProps {
  name: string;
  sprites: SpriteSet;
  perspective: "front" | "back";
  isAttacking: boolean;
  isHit: boolean;
  isFainted: boolean;
  compact?: boolean;
}

export function PokemonSprite({
  name,
  sprites,
  perspective,
  isAttacking,
  isHit,
  isFainted,
  compact = false,
}: PokemonSpriteProps) {
  const candidates =
    perspective === "back"
      ? [sprites.backAnimated, sprites.backStatic, sprites.frontAnimated, sprites.frontStatic]
      : [sprites.frontAnimated, sprites.frontStatic];

  const [fallbackIdx, setFallbackIdx] = useState(0);
  const currentSrc = candidates[Math.min(fallbackIdx, candidates.length - 1)] ?? sprites.frontStatic;

  // If rendering player's side ("back") and we fell back to a front-facing URL
  // that isn't an actual back sprite, mirror horizontally so it faces the opponent.
  const isDistinctBackSprite =
    currentSrc !== sprites.frontStatic && currentSrc !== sprites.frontAnimated;
  const shouldMirrorForBack = perspective === "back" && !isDistinctBackSprite;

  const lungeX = isAttacking ? (perspective === "back" ? 24 : -24) : 0;
  const lungeY = isAttacking ? (perspective === "back" ? -10 : 10) : 0;

  const sizeClass = compact
    ? perspective === "back"
      ? "h-28 w-28 sm:h-32 sm:w-32"
      : "h-24 w-24 sm:h-28 sm:w-28"
    : perspective === "back"
      ? "h-36 w-36 sm:h-40 sm:w-40"
      : "h-32 w-32 sm:h-36 sm:w-36";

  return (
    <motion.div
      initial={{ opacity: 0, y: -10, scale: 0.92 }}
      animate={{
        x: lungeX,
        y: isFainted ? 32 : lungeY,
        opacity: isFainted ? 0 : 1,
        scale: isFainted ? 0.85 : 1,
      }}
      transition={{ duration: isFainted ? 0.45 : 0.18, ease: "easeOut" }}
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
        className={`pixel-sprite select-none object-contain drop-shadow-[0_12px_16px_rgba(0,0,0,0.65)] ${sizeClass} ${
          shouldMirrorForBack ? "-scale-x-100" : ""
        }`}
      />
    </motion.div>
  );
}
