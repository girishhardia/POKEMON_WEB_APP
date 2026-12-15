import { describe, expect, it } from "vitest";
import {
  appendLogLine,
  getVisibleDoublesSlotPokemon,
  initialBattleLogState,
  markResolutionSeen,
} from "../battleLogUtils";
import { PokemonStateDTO } from "@/types/battle";

describe("battleLogUtils", () => {
  it("resets currentTurnLogs on TURN_STARTED while preserving fullLogs", () => {
    let state = initialBattleLogState();

    state = appendLogLine(state, { id: "1", text: "— Turn 1 —", tone: "neutral" }, "TURN_STARTED");
    state = appendLogLine(state, { id: "2", text: "Charmander used Ember!", tone: "neutral" }, "MOVE_USED");
    expect(state.currentTurnLogs).toHaveLength(2);
    expect(state.fullLogs).toHaveLength(2);

    state = appendLogLine(state, { id: "3", text: "— Turn 2 —", tone: "neutral" }, "TURN_STARTED");
    state = appendLogLine(state, { id: "4", text: "Squirtle used Water Gun!", tone: "neutral" }, "MOVE_USED");

    expect(state.currentTurnLogs.map((l) => l.text)).toEqual([
      "— Turn 2 —",
      "Squirtle used Water Gun!",
    ]);
    expect(state.fullLogs).toHaveLength(4);
    expect(state.activeMessage?.text).toBe("Squirtle used Water Gun!");
  });

  it("deduplicates turn resolutions by resolutionId even when POKEMON_SWITCHED_IN is present", () => {
    const seen = new Set<string>();
    const res1 = { resolutionId: "res-abc-1", turnNumber: 2 };
    const res2 = { resolutionId: "res-abc-2", turnNumber: 2 };

    expect(markResolutionSeen(seen, res1)).toBe(true);
    // Duplicate arrival from REST + WebSocket must be ignored
    expect(markResolutionSeen(seen, res1)).toBe(false);
    // Distinct forced-switch resolution on the same turnNumber is allowed once
    expect(markResolutionSeen(seen, res2)).toBe(true);
    expect(markResolutionSeen(seen, res2)).toBe(false);
  });

  it("hides fallen Doubles slot Pokemon once animations complete", () => {
    const aliveMon = {
      teamIndex: 0,
      speciesId: "emolga",
      name: "Emolga",
      level: 50,
      types: ["ELECTRIC", "FLYING"],
      currentHp: 31,
      maxHp: 130,
      fainted: false,
      status: "NONE",
      stages: {},
      sprites: { frontAnimated: "", backAnimated: "", frontStatic: "", backStatic: "" },
      moves: [],
    } satisfies PokemonStateDTO;

    const fallenMon: PokemonStateDTO = {
      ...aliveMon,
      teamIndex: 1,
      speciesId: "chewtle",
      name: "Chewtle",
      currentHp: 0,
      maxHp: 125,
      fainted: true,
    };

    expect(getVisibleDoublesSlotPokemon(aliveMon, false)).toBe(aliveMon);
    expect(getVisibleDoublesSlotPokemon(fallenMon, true)).toBe(fallenMon);
    expect(getVisibleDoublesSlotPokemon(fallenMon, false)).toBeNull();
    expect(getVisibleDoublesSlotPokemon(null, false)).toBeNull();
  });
});
