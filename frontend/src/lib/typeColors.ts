import { PokemonType } from "@/types/battle";

export interface TypeTheme {
  bg: string;
  border: string;
  text: string;
  glow: string;
  badge: string;
}

export const TYPE_THEMES: Record<PokemonType, TypeTheme> = {
  GRASS: {
    bg: "bg-emerald-600 hover:bg-emerald-500",
    border: "border-emerald-400/50",
    text: "text-emerald-200",
    glow: "shadow-emerald-500/25",
    badge: "bg-emerald-500/20 text-emerald-300 border-emerald-400/40",
  },
  POISON: {
    bg: "bg-purple-600 hover:bg-purple-500",
    border: "border-purple-400/50",
    text: "text-purple-200",
    glow: "shadow-purple-500/25",
    badge: "bg-purple-500/20 text-purple-300 border-purple-400/40",
  },
  FIRE: {
    bg: "bg-orange-600 hover:bg-orange-500",
    border: "border-orange-400/50",
    text: "text-orange-100",
    glow: "shadow-orange-500/25",
    badge: "bg-orange-500/20 text-orange-300 border-orange-400/40",
  },
  WATER: {
    bg: "bg-sky-600 hover:bg-sky-500",
    border: "border-sky-400/50",
    text: "text-sky-100",
    glow: "shadow-sky-500/25",
    badge: "bg-sky-500/20 text-sky-300 border-sky-400/40",
  },
  NORMAL: {
    bg: "bg-slate-600 hover:bg-slate-500",
    border: "border-slate-400/50",
    text: "text-slate-100",
    glow: "shadow-slate-500/25",
    badge: "bg-slate-500/20 text-slate-200 border-slate-400/40",
  },
  ELECTRIC: {
    bg: "bg-amber-500 hover:bg-amber-400",
    border: "border-amber-300/50",
    text: "text-slate-950",
    glow: "shadow-amber-400/25",
    badge: "bg-amber-400/20 text-amber-200 border-amber-300/40",
  },
  ICE: {
    bg: "bg-cyan-500 hover:bg-cyan-400",
    border: "border-cyan-300/50",
    text: "text-slate-950",
    glow: "shadow-cyan-400/25",
    badge: "bg-cyan-400/20 text-cyan-200 border-cyan-300/40",
  },
  FIGHTING: {
    bg: "bg-red-700 hover:bg-red-600",
    border: "border-red-400/50",
    text: "text-red-100",
    glow: "shadow-red-500/25",
    badge: "bg-red-500/20 text-red-300 border-red-400/40",
  },
  GROUND: {
    bg: "bg-yellow-700 hover:bg-yellow-600",
    border: "border-yellow-500/50",
    text: "text-yellow-100",
    glow: "shadow-yellow-600/25",
    badge: "bg-yellow-600/20 text-yellow-200 border-yellow-500/40",
  },
  FLYING: {
    bg: "bg-indigo-500 hover:bg-indigo-400",
    border: "border-indigo-300/50",
    text: "text-indigo-50",
    glow: "shadow-indigo-500/25",
    badge: "bg-indigo-400/20 text-indigo-200 border-indigo-300/40",
  },
  PSYCHIC: {
    bg: "bg-pink-600 hover:bg-pink-500",
    border: "border-pink-400/50",
    text: "text-pink-100",
    glow: "shadow-pink-500/25",
    badge: "bg-pink-500/20 text-pink-300 border-pink-400/40",
  },
  BUG: {
    bg: "bg-lime-600 hover:bg-lime-500",
    border: "border-lime-400/50",
    text: "text-lime-50",
    glow: "shadow-lime-500/25",
    badge: "bg-lime-500/20 text-lime-300 border-lime-400/40",
  },
  ROCK: {
    bg: "bg-stone-600 hover:bg-stone-500",
    border: "border-stone-400/50",
    text: "text-stone-100",
    glow: "shadow-stone-500/25",
    badge: "bg-stone-500/20 text-stone-200 border-stone-400/40",
  },
  GHOST: {
    bg: "bg-violet-700 hover:bg-violet-600",
    border: "border-violet-400/50",
    text: "text-violet-100",
    glow: "shadow-violet-500/25",
    badge: "bg-violet-500/20 text-violet-300 border-violet-400/40",
  },
  DRAGON: {
    bg: "bg-indigo-700 hover:bg-indigo-600",
    border: "border-indigo-400/50",
    text: "text-indigo-100",
    glow: "shadow-indigo-600/25",
    badge: "bg-indigo-500/20 text-indigo-200 border-indigo-400/40",
  },
  DARK: {
    bg: "bg-zinc-700 hover:bg-zinc-600",
    border: "border-zinc-500/50",
    text: "text-zinc-100",
    glow: "shadow-zinc-500/25",
    badge: "bg-zinc-600/30 text-zinc-200 border-zinc-400/40",
  },
  STEEL: {
    bg: "bg-slate-500 hover:bg-slate-400",
    border: "border-slate-300/50",
    text: "text-slate-950",
    glow: "shadow-slate-400/25",
    badge: "bg-slate-400/20 text-slate-200 border-slate-300/40",
  },
  FAIRY: {
    bg: "bg-rose-500 hover:bg-rose-400",
    border: "border-rose-300/50",
    text: "text-rose-50",
    glow: "shadow-rose-400/25",
    badge: "bg-rose-400/20 text-rose-200 border-rose-300/40",
  },
};

export function getTypeTheme(type: PokemonType): TypeTheme {
  return TYPE_THEMES[type] ?? TYPE_THEMES.NORMAL;
}

export function hpColorClass(ratio: number): string {
  if (ratio > 0.5) return "bg-emerald-400";
  if (ratio > 0.2) return "bg-amber-400";
  return "bg-rose-500";
}

const TYPE_CHART: Record<PokemonType, Partial<Record<PokemonType, number>>> = {
  NORMAL: { ROCK: 0.5, GHOST: 0, STEEL: 0.5 },
  FIRE: { FIRE: 0.5, WATER: 0.5, GRASS: 2, ICE: 2, BUG: 2, ROCK: 0.5, DRAGON: 0.5, STEEL: 2 },
  WATER: { FIRE: 2, WATER: 0.5, GRASS: 0.5, GROUND: 2, ROCK: 2, DRAGON: 0.5 },
  ELECTRIC: { WATER: 2, ELECTRIC: 0.5, GRASS: 0.5, GROUND: 0, FLYING: 2, DRAGON: 0.5 },
  GRASS: { FIRE: 0.5, WATER: 2, GRASS: 0.5, POISON: 0.5, GROUND: 2, FLYING: 0.5, BUG: 0.5, ROCK: 2, DRAGON: 0.5, STEEL: 0.5 },
  ICE: { FIRE: 0.5, WATER: 0.5, GRASS: 2, ICE: 0.5, GROUND: 2, FLYING: 2, DRAGON: 2, STEEL: 0.5 },
  FIGHTING: { NORMAL: 2, ICE: 2, POISON: 0.5, FLYING: 0.5, PSYCHIC: 0.5, BUG: 0.5, ROCK: 2, GHOST: 0, DARK: 2, STEEL: 2, FAIRY: 0.5 },
  POISON: { GRASS: 2, POISON: 0.5, GROUND: 0.5, ROCK: 0.5, GHOST: 0.5, STEEL: 0, FAIRY: 2 },
  GROUND: { FIRE: 2, ELECTRIC: 2, GRASS: 0.5, POISON: 2, FLYING: 0, BUG: 0.5, ROCK: 2, STEEL: 2 },
  FLYING: { ELECTRIC: 0.5, GRASS: 2, FIGHTING: 2, BUG: 2, ROCK: 0.5, STEEL: 0.5 },
  PSYCHIC: { FIGHTING: 2, POISON: 2, PSYCHIC: 0.5, DARK: 0, STEEL: 0.5 },
  BUG: { FIRE: 0.5, GRASS: 2, FIGHTING: 0.5, POISON: 0.5, FLYING: 0.5, PSYCHIC: 2, GHOST: 0.5, DARK: 2, STEEL: 0.5, FAIRY: 0.5 },
  ROCK: { FIRE: 2, ICE: 2, FIGHTING: 0.5, GROUND: 0.5, FLYING: 2, BUG: 2, STEEL: 0.5 },
  GHOST: { NORMAL: 0, PSYCHIC: 2, GHOST: 2, DARK: 0.5 },
  DRAGON: { DRAGON: 2, STEEL: 0.5, FAIRY: 0 },
  DARK: { FIGHTING: 0.5, PSYCHIC: 2, GHOST: 2, DARK: 0.5, FAIRY: 0.5 },
  STEEL: { FIRE: 0.5, WATER: 0.5, ELECTRIC: 0.5, ICE: 2, ROCK: 2, STEEL: 0.5, FAIRY: 2 },
  FAIRY: { FIRE: 0.5, FIGHTING: 2, POISON: 0.5, DRAGON: 2, DARK: 2, STEEL: 0.5 },
};

export function getTypeEffectiveness(
  moveType: PokemonType,
  defenderTypes: PokemonType[]
): number {
  const row = TYPE_CHART[moveType] ?? {};
  let mult = 1;
  for (const defType of defenderTypes) {
    const val = row[defType];
    if (val !== undefined) mult *= val;
  }
  return mult;
}

export interface NatureInfo {
  id: string;
  label: string;
  boosted?: "atk" | "def" | "spa" | "spd" | "spe";
  nerfed?: "atk" | "def" | "spa" | "spd" | "spe";
}

export const NATURES: NatureInfo[] = [
  { id: "HARDY", label: "Hardy (Neutral)" },
  { id: "ADAMANT", label: "Adamant (+Atk, -SpA)", boosted: "atk", nerfed: "spa" },
  { id: "JOLLY", label: "Jolly (+Spe, -SpA)", boosted: "spe", nerfed: "spa" },
  { id: "MODEST", label: "Modest (+SpA, -Atk)", boosted: "spa", nerfed: "atk" },
  { id: "TIMID", label: "Timid (+Spe, -Atk)", boosted: "spe", nerfed: "atk" },
  { id: "BOLD", label: "Bold (+Def, -Atk)", boosted: "def", nerfed: "atk" },
  { id: "IMPISH", label: "Impish (+Def, -SpA)", boosted: "def", nerfed: "spa" },
  { id: "CALM", label: "Calm (+SpD, -Atk)", boosted: "spd", nerfed: "atk" },
  { id: "CAREFUL", label: "Careful (+SpD, -SpA)", boosted: "spd", nerfed: "spa" },
  { id: "BRAVE", label: "Brave (+Atk, -Spe)", boosted: "atk", nerfed: "spe" },
  { id: "QUIET", label: "Quiet (+SpA, -Spe)", boosted: "spa", nerfed: "spe" },
  { id: "RELAXED", label: "Relaxed (+Def, -Spe)", boosted: "def", nerfed: "spe" },
  { id: "SASSY", label: "Sassy (+SpD, -Spe)", boosted: "spd", nerfed: "spe" },
  { id: "NAIVE", label: "Naive (+Spe, -SpD)", boosted: "spe", nerfed: "spd" },
  { id: "HASTY", label: "Hasty (+Spe, -Def)", boosted: "spe", nerfed: "def" },
  { id: "LONELY", label: "Lonely (+Atk, -Def)", boosted: "atk", nerfed: "def" },
  { id: "NAUGHTY", label: "Naughty (+Atk, -SpD)", boosted: "atk", nerfed: "spd" },
  { id: "MILD", label: "Mild (+SpA, -Def)", boosted: "spa", nerfed: "def" },
  { id: "RASH", label: "Rash (+SpA, -SpD)", boosted: "spa", nerfed: "spd" },
  { id: "GENTLE", label: "Gentle (+SpD, -Def)", boosted: "spd", nerfed: "def" },
  { id: "LAX", label: "Lax (+Def, -SpD)", boosted: "def", nerfed: "spd" },
];
