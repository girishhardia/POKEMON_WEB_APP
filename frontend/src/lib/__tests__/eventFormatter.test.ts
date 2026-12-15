import { describe, expect, it } from "vitest";
import { formatBattleEvent } from "../eventFormatter";
import { getTypeEffectiveness } from "../typeColors";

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

  it("formats weather, terrain, hazard, ability, and item events", () => {
    expect(
      formatBattleEvent({ type: "WEATHER_CHANGED", weather: "RAIN" }, "PLAYER_1", names).text
    ).toContain("rain");

    expect(
      formatBattleEvent({ type: "TERRAIN_CHANGED", terrain: "ELECTRIC" }, "PLAYER_1", names).text
    ).toContain("electric current");

    expect(
      formatBattleEvent(
        { type: "HAZARD_CHANGED", targetSide: "PLAYER_2", hazard: "STEALTH_ROCK", added: true },
        "PLAYER_1",
        names
      ).text
    ).toContain("Pointed stones");

    expect(
      formatBattleEvent(
        {
          type: "ABILITY_TRIGGERED",
          actorSide: "PLAYER_1",
          pokemonName: "Gyarados",
          abilityName: "Intimidate",
          detail: "cuts Attack!",
        },
        "PLAYER_1",
        names
      ).text
    ).toContain("[Intimidate]");

    expect(
      formatBattleEvent(
        {
          type: "ITEM_TRIGGERED",
          actorSide: "PLAYER_2",
          pokemonName: "Snorlax",
          itemName: "Leftovers",
          detail: "restored HP!",
        },
        "PLAYER_1",
        names
      ).text
    ).toContain("[Leftovers]");
  });

  it("computes accurate type effectiveness multipliers", () => {
    expect(getTypeEffectiveness("ROCK", ["FIRE", "FLYING"])).toBe(4);
    expect(getTypeEffectiveness("GROUND", ["ELECTRIC", "FLYING"])).toBe(0);
    expect(getTypeEffectiveness("ICE", ["DRAGON", "GROUND"])).toBe(4);
    expect(getTypeEffectiveness("FIRE", ["WATER", "DRAGON"])).toBe(0.25);
    expect(getTypeEffectiveness("ELECTRIC", ["WATER"])).toBe(2);
  });
});
