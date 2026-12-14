"use client";

import { motion } from "framer-motion";
import { SpriteSet } from "@/types/battle";

interface PokemonSpriteProps {
  name: string;
  sprites: SpriteSet;
  perspective: "front" | "back";
  isAttacking: boolean;
  isHit: boolean;
  isFainted: boolean;
}

export function PokemonSprite({
  name,
  sprites,
  perspective,
  isAttacking,
  isHit,
  isFainted,
}: PokemonSpriteProps) {
  const primarySrc =
    perspective === "back" ? sprites.backAnimated : sprites.frontAnimated;
  const fallbackSrc =
    perspective === "back" ? sprites.backStatic : sprites.frontStatic;

  const lungeX = isAttacking ? (perspective === "back" ? 28 : -28) : 0;
  const lungeY = isAttacking ? (perspective === "back" ? -12 : 12) : 0;

  return (
    <motion.div
      initial={{ opacity: 0, y: -10, scale: 0.92 }}
      animate={{
        x: lungeX,
        y: isFainted ? 36 : lungeY,
        opacity: isFainted ? 0 : 1,
        scale: isFainted ? 0.85 : 1,
      }}
      transition={{ duration: isFainted ? 0.45 : 0.18, ease: "easeOut" }}
      className={`relative flex items-center justify-center ${
        isHit ? "animate-hit-flash" : ""
      }`}
    >
      <img
        src={primarySrc}
        alt={name}
        onError={(e) => {
          if (e.currentTarget.src !== fallbackSrc) {
            e.currentTarget.src = fallbackSrc;
          }
        }}
        className={`pixel-sprite select-none object-contain drop-shadow-[0_12px_16px_rgba(0,0,0,0.65)] ${
          perspective === "back" ? "h-36 w-36 sm:h-44 sm:w-44" : "h-32 w-32 sm:h-40 sm:w-40"
        }`}
      />
    </motion.div>
  );
}
