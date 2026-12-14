import { describe, expect, it } from "vitest";
import { formatBattleEvent } from "../eventFormatter";

describe("formatBattleEvent", () => {
  const names = { PLAYER_1: "Charmander", PLAYER_2: "Bulbasaur" };

  it("formats critical super-effective hits clearly", () => {
    const entry = formatBattleEvent(
      {
        type: "DAMAGE_DEALT",
        targetSide: "PLAYER_2",
        damage: 54,
        remainingHp: 66,
        maxHp: 120,
        effectiveness: 2,
        critical: true,
      },
      "PLAYER_1",
      names
    );

    expect(entry.tone).toBe("crit");
    expect(entry.text).toContain("A critical hit!");
    expect(entry.text).toContain("It's super effective!");
    expect(entry.text).toContain("Foe's Bulbasaur took 54 damage.");
  });

  it("formats end-of-turn status damage and victory message", () => {
    const statusEntry = formatBattleEvent(
      {
        type: "STATUS_DAMAGE",
        targetSide: "PLAYER_1",
        status: "POISON",
        damage: 14,
      },
      "PLAYER_1",
      names
    );
    expect(statusEntry.tone).toBe("status");
    expect(statusEntry.text).toContain("Your Charmander is hurt by its poison!");

    const winEntry = formatBattleEvent(
      {
        type: "BATTLE_ENDED",
        winnerSide: "PLAYER_1",
      },
      "PLAYER_1",
      names
    );
    expect(winEntry.tone).toBe("victory");
    expect(winEntry.text).toContain("Victory!");
  });

  it("formats switch out and switch in events", () => {
    const outEntry = formatBattleEvent(
      { type: "POKEMON_SWITCHED_OUT", actorSide: "PLAYER_1", pokemonName: "Charmander" },
      "PLAYER_1",
      names
    );
    expect(outEntry.text).toBe("Come back, Charmander!");

    const inEntry = formatBattleEvent(
      { type: "POKEMON_SWITCHED_IN", actorSide: "PLAYER_2", pokemonName: "Squirtle" },
      "PLAYER_1",
      names
    );
    expect(inEntry.text).toBe("Foe sent out Squirtle!");
  });
});
