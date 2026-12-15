import { BattleEventDTO, PlayerSide } from "@/types/battle";

export interface FormattedLogEntry {
  text: string;
  tone: "neutral" | "effective" | "resist" | "crit" | "status" | "faint" | "victory";
}

function sideLabel(side: PlayerSide | undefined, viewerSide: PlayerSide): string {
  if (!side) return "Pokémon";
  return side === viewerSide ? "Your" : "Foe's";
}

export function formatBattleEvent(
  event: BattleEventDTO,
  viewerSide: PlayerSide,
  names: { PLAYER_1: string; PLAYER_2: string }
): FormattedLogEntry {
  switch (event.type) {
    case "TURN_STARTED":
      return { text: `— Turn ${event.turnNumber ?? "?"} —`, tone: "neutral" };
    case "POKEMON_SWITCHED_OUT": {
      const prefix = event.actorSide === viewerSide ? "Come back, " : "Foe withdrew ";
      return {
        text: `${prefix}${event.pokemonName ?? "Pokémon"}!`,
        tone: "neutral",
      };
    }
    case "POKEMON_SWITCHED_IN": {
      const prefix = event.actorSide === viewerSide ? "Go! " : "Foe sent out ";
      return {
        text: `${prefix}${event.pokemonName ?? "Pokémon"}!`,
        tone: "effective",
      };
    }
    case "MOVE_USED": {
      const prefix = event.actorSide === viewerSide ? "" : "Foe ";
      return {
        text: `${prefix}${event.pokemonName ?? "Pokémon"} used ${event.moveName ?? "a move"}!`,
        tone: "neutral",
      };
    }
    case "MOVE_MISSED":
      return {
        text: `${event.actorSide === viewerSide ? "" : "Foe "}${event.pokemonName ?? "Pokémon"}'s attack missed!`,
        tone: "resist",
      };
    case "ACTION_PREVENTED":
      return {
        text: `${event.actorSide === viewerSide ? "" : "Foe "}${event.pokemonName ?? "Pokémon"} ${event.reason ?? "couldn't move!"}`,
        tone: "status",
      };
    case "DAMAGE_DEALT": {
      const targetName = event.targetSide ? names[event.targetSide] : "Target";
      const prefix = sideLabel(event.targetSide, viewerSide);
      const eff = event.effectiveness ?? 1;
      const parts: string[] = [];
      if (event.critical) parts.push("A critical hit!");
      if (eff >= 2) parts.push("It's super effective!");
      else if (eff > 0 && eff < 1) parts.push("It's not very effective...");
      else if (eff === 0) parts.push(`It doesn't affect ${targetName}...`);

      const dmgText = eff === 0 ? "" : `${prefix} ${targetName} took ${event.damage ?? 0} damage.`;
      const combined = [...parts, dmgText].filter(Boolean).join(" ");
      const tone = event.critical
        ? "crit"
        : eff >= 2
          ? "effective"
          : eff < 1
            ? "resist"
            : "neutral";
      return { text: combined, tone };
    }
    case "HP_HEALED": {
      const targetName = event.targetSide ? names[event.targetSide] : "Target";
      const prefix = sideLabel(event.targetSide, viewerSide);
      return {
        text: `${prefix} ${targetName} restored ${event.amount ?? 0} HP!`,
        tone: "effective",
      };
    }
    case "RECOIL_DAMAGE": {
      const targetName = event.targetSide ? names[event.targetSide] : "Target";
      const prefix = sideLabel(event.targetSide, viewerSide);
      return {
        text: `${prefix} ${targetName} took ${event.damage ?? 0} damage (${event.reason ?? "recoil"})!`,
        tone: "resist",
      };
    }
    case "STAT_CHANGED": {
      const targetName = event.targetSide ? names[event.targetSide] : "Target";
      const prefix = sideLabel(event.targetSide, viewerSide);
      const dir = (event.stagesDelta ?? 0) > 0 ? "rose" : "fell";
      return {
        text: `${prefix} ${targetName}'s ${event.stat ?? "stat"} ${dir}!`,
        tone: "status",
      };
    }
    case "STATUS_APPLIED": {
      const targetName = event.targetSide ? names[event.targetSide] : "Target";
      const prefix = sideLabel(event.targetSide, viewerSide);
      const labelMap: Record<string, string> = {
        BURN: "was burned",
        POISON: "was poisoned",
        BADLY_POISONED: "was badly poisoned",
        PARALYSIS: "was paralyzed",
        SLEEP: "fell asleep",
        FREEZE: "was frozen solid",
      };
      const label = labelMap[event.status ?? ""] ?? "was afflicted";
      return {
        text: `${prefix} ${targetName} ${label}!`,
        tone: "status",
      };
    }
    case "STATUS_CURED": {
      const targetName = event.targetSide ? names[event.targetSide] : "Target";
      const prefix = sideLabel(event.targetSide, viewerSide);
      const curedLabel =
        event.status === "SLEEP"
          ? "woke up"
          : event.status === "FREEZE"
            ? "thawed out"
            : "was cured";
      return {
        text: `${prefix} ${targetName} ${curedLabel}!`,
        tone: "effective",
      };
    }
    case "VOLATILE_APPLIED": {
      const targetName = event.targetSide ? names[event.targetSide] : "Target";
      const prefix = sideLabel(event.targetSide, viewerSide);
      const text =
        event.volatileStatus === "CONFUSION"
          ? `${prefix} ${targetName} became confused!`
          : event.volatileStatus === "PROTECTED"
            ? `${prefix} ${event.pokemonName ?? targetName} protected itself!`
            : `${prefix} ${targetName} is charging its attack!`;
      return { text, tone: "status" };
    }
    case "VOLATILE_CURED": {
      const targetName = event.targetSide ? names[event.targetSide] : "Target";
      const prefix = sideLabel(event.targetSide, viewerSide);
      return {
        text: `${prefix} ${targetName} snapped out of its confusion!`,
        tone: "effective",
      };
    }
    case "STATUS_DAMAGE": {
      const targetName = event.targetSide ? names[event.targetSide] : "Target";
      const prefix = sideLabel(event.targetSide, viewerSide);
      const source = event.status === "BURN" ? "burn" : "poison";
      return {
        text: `${prefix} ${targetName} is hurt by its ${source}! (-${event.damage ?? 0} HP)`,
        tone: "status",
      };
    }
    case "POKEMON_FAINTED":
      return {
        text: `${event.targetSide === viewerSide ? "" : "Foe "}${event.pokemonName ?? "Pokémon"} fainted!`,
        tone: "faint",
      };
    case "BATTLE_ENDED": {
      const won = event.winnerSide === viewerSide;
      const reason = event.reason ? ` (${event.reason})` : "";
      return {
        text: (won ? "Victory! You won the battle!" : "Defeat! Your Pokémon fainted.") + reason,
        tone: "victory",
      };
    }
    case "WEATHER_CHANGED": {
      const labels: Record<string, string> = {
        RAIN: "It started to rain!",
        SUN: "The sunlight turned harsh!",
        SANDSTORM: "A sandstorm kicked up!",
        SNOW: "It started to snow!",
        NONE: event.reason ?? "The weather cleared.",
      };
      return {
        text: labels[event.weather ?? "NONE"] ?? "Weather changed.",
        tone: "status",
      };
    }
    case "TERRAIN_CHANGED": {
      const labels: Record<string, string> = {
        ELECTRIC: "An electric current ran across the battlefield!",
        GRASSY: "Grass grew to cover the battlefield!",
        PSYCHIC: "The battlefield got weird!",
        MISTY: "Mist swirled around the battlefield!",
        NONE: event.reason ?? "The terrain returned to normal.",
      };
      return {
        text: labels[event.terrain ?? "NONE"] ?? "Terrain changed.",
        tone: "status",
      };
    }
    case "HAZARD_CHANGED": {
      const targetLabel = event.targetSide === viewerSide ? "your team" : "the opposing team";
      const hazardNames: Record<string, string> = {
        STEALTH_ROCK: "Pointed stones",
        SPIKES: "Spikes",
        TOXIC_SPIKES: "Poison spikes",
        STICKY_WEB: "Sticky Web",
      };
      const name = hazardNames[event.hazard ?? ""] ?? "Hazards";
      if (event.added === false) {
        return {
          text: `${event.reason ?? "Pokémon"} cleared entry hazards from ${targetLabel}'s side!`,
          tone: "effective",
        };
      }
      return {
        text: `${name} now surround ${targetLabel}!`,
        tone: "status",
      };
    }
    case "ABILITY_TRIGGERED": {
      const prefix = event.actorSide === viewerSide ? "Your" : "Foe's";
      return {
        text: `[${event.abilityName ?? "Ability"}] ${prefix} ${event.pokemonName ?? "Pokémon"} ${event.detail ?? "activated its ability!"}`,
        tone: "status",
      };
    }
    case "ITEM_TRIGGERED": {
      const prefix = event.actorSide === viewerSide ? "Your" : "Foe's";
      return {
        text: `[${event.itemName ?? "Item"}] ${prefix} ${event.pokemonName ?? "Pokémon"} ${event.detail ?? "used its item!"}`,
        tone: "effective",
      };
    }
    default:
      return { text: "Battle updated.", tone: "neutral" };
  }
}
