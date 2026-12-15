import fs from "node:fs/promises";
import path from "node:path";

const ROOT = process.cwd();
const DATA_DIR = path.join(ROOT, "backend", "src", "main", "resources", "data");
const POKEDEX_OUT = path.join(DATA_DIR, "pokedex.json");
const MOVES_OUT = path.join(DATA_DIR, "moves.json");
const ABILITIES_OUT = path.join(DATA_DIR, "abilities.json");
const ITEMS_OUT = path.join(DATA_DIR, "items.json");
const SPRITES_DIR = path.join(ROOT, "frontend", "public", "sprites");

const MAX_DEX = 1025;

const CURATED_MOVE_IDS = [
  // Existing MVP & Gen 1 curated moves (preserved for backward compatibility)
  "tackle", "scratch", "vine-whip", "ember", "water-gun",
  "growl", "tail-whip", "withdraw", "smokescreen", "poison-powder",
  "pound", "quick-attack", "headbutt", "body-slam", "slash", "take-down", "double-edge", "hyper-fang",
  "mega-punch", "mega-kick", "hyper-beam", "tri-attack", "swords-dance", "screech", "leer",
  "defense-curl", "harden", "sharpen", "glare", "sing", "lovely-kiss", "swift",
  "flamethrower", "fire-blast", "fire-punch", "flame-wheel",
  "bubble-beam", "surf", "hydro-pump", "waterfall", "crabhammer", "clamp",
  "razor-leaf", "solar-beam", "mega-drain", "sleep-powder", "stun-spore", "spore", "growth",
  "thunder-shock", "thunderbolt", "thunder", "thunder-punch", "thunder-wave",
  "ice-beam", "blizzard", "ice-punch", "aurora-beam",
  "karate-chop", "submission", "high-jump-kick", "brick-break", "meditate",
  "poison-sting", "acid", "sludge", "sludge-bomb", "acid-armor", "toxic",
  "mud-slap", "dig", "earthquake", "bonemerang",
  "gust", "wing-attack", "peck", "drill-peck", "fly", "aerial-ace",
  "confusion", "psybeam", "psychic", "hypnosis", "agility", "amnesia", "barrier", "calm-mind",
  "leech-life", "pin-missile", "twineedle", "string-shot", "x-scissor",
  "rock-throw", "rock-slide",
  "lick", "shadow-ball", "confuse-ray",
  "dragon-breath", "dragon-claw",
  "bite", "crunch",
  "metal-claw", "iron-tail", "flash-cannon",
  "disarming-voice", "dazzling-gleam", "moonblast",

  // Phase 2 Competitive Field Control (Weather, Terrains, Hazards, Removal, Recovery, Protect)
  "rain-dance", "sunny-day", "sandstorm", "snowscape",
  "electric-terrain", "grassy-terrain", "psychic-terrain", "misty-terrain",
  "stealth-rock", "spikes", "toxic-spikes", "sticky-web",
  "rapid-spin", "defog",
  "protect", "recover", "roost", "synthesis", "moonlight", "slack-off", "soft-boiled", "will-o-wisp",

  // Phase 2 Gen 2-9 Competitive Coverage & Signature Moves
  "u-turn", "bug-buzz", "megahorn", "first-impression", "quiver-dance",
  "knock-off", "sucker-punch", "dark-pulse", "foul-play", "nasty-plot", "night-slash", "throat-chop",
  "draco-meteor", "outrage", "dragon-dance", "dragon-pulse", "breaking-swipe",
  "volt-switch", "wild-charge", "discharge", "thunder-fang",
  "play-rough", "draining-kiss", "spirit-break",
  "close-combat", "aura-sphere", "drain-punch", "mach-punch", "focus-blast", "bulk-up", "superpower", "body-press",
  "flare-blitz", "heat-wave", "overheat", "lava-plume", "mystical-fire", "fire-fang",
  "brave-bird", "hurricane", "air-slash", "acrobatics", "dual-wingbeat",
  "shadow-claw", "shadow-sneak", "poltergeist", "hex",
  "energy-ball", "giga-drain", "leaf-blade", "seed-bomb", "wood-hammer", "leaf-storm", "horn-leech", "grassy-glide",
  "earth-power", "high-horsepower", "stomping-tantrum", "scorching-sands", "bulldoze",
  "ice-shard", "icicle-crash", "freeze-dry", "ice-spinner", "icicle-spear", "ice-fang",
  "extreme-speed", "facade", "boomburst", "double-hit",
  "gunk-shot", "poison-jab", "venoshock", "clear-smog",
  "psyshock", "zen-headbutt", "psycho-cut", "expanding-force",
  "stone-edge", "power-gem", "rock-blast", "head-smash", "accelerock",
  "iron-head", "meteor-mash", "heavy-slam", "smart-strike", "bullet-punch",
  "scald", "liquidation", "aqua-jet", "aqua-tail", "muddy-water", "flip-turn", "wave-crash"
];

const PINNED_MOVESETS = {
  bulbasaur: ["tackle", "vine-whip", "growl", "poison-powder"],
  charmander: ["scratch", "ember", "growl", "smokescreen"],
  squirtle: ["tackle", "water-gun", "tail-whip", "withdraw"],
};

const DISPLAY_NAME_OVERRIDES = {
  "nidoran-f": "Nidoran♀",
  "nidoran-m": "Nidoran♂",
  farfetchd: "Farfetch'd",
  "mr-mime": "Mr. Mime",
  "ho-oh": "Ho-Oh",
  "porygon-z": "Porygon-Z",
  "mime-jr": "Mime Jr.",
  "type-null": "Type: Null",
  "jangmo-o": "Jangmo-o",
  "hakamo-o": "Hakamo-o",
  "kommo-o": "Kommo-o",
  "tapu-koko": "Tapu Koko",
  "tapu-lele": "Tapu Lele",
  "tapu-bulu": "Tapu Bulu",
  "tapu-fini": "Tapu Fini",
  "sirfetchd": "Sirfetch'd",
  "mr-rime": "Mr. Rime",
  "chi-yu": "Chi-Yu",
  "chien-pao": "Chien-Pao",
  "ting-lu": "Ting-Lu",
  "wo-chien": "Wo-Chien",
};

const GENERATION_MAP = {
  "generation-i": 1,
  "generation-ii": 2,
  "generation-iii": 3,
  "generation-iv": 4,
  "generation-v": 5,
  "generation-vi": 6,
  "generation-vii": 7,
  "generation-viii": 8,
  "generation-ix": 9,
};

const STAT_MAP = {
  hp: "hp",
  attack: "atk",
  defense: "def",
  "special-attack": "spa",
  "special-defense": "spd",
  speed: "spe",
};

const AILMENT_MAP = {
  burn: "BURN",
  poison: "POISON",
  paralysis: "PARALYSIS",
  sleep: "SLEEP",
  freeze: "FREEZE",
};

const STAT_STAGE_MAP = {
  attack: "ATK",
  defense: "DEF",
  "special-attack": "SPA",
  "special-defense": "SPD",
  speed: "SPE",
  accuracy: "ACCURACY",
  evasion: "EVASION",
};

const NON_CONTACT_PHYSICAL_MOVES = new Set([
  "earthquake", "rock-throw", "rock-slide", "stone-edge", "rock-blast",
  "razor-leaf", "pin-missile", "twineedle", "icicle-spear", "icicle-crash",
  "bonemerang", "seed-bomb", "gunk-shot", "poison-sting", "bulldoze",
  "poltergeist", "psycho-cut", "ice-shard", "leaf-storm", "scale-shot",
]);

const WEATHER_MOVES = {
  "rain-dance": "RAIN",
  "sunny-day": "SUN",
  sandstorm: "SANDSTORM",
  snowscape: "SNOW",
};

const TERRAIN_MOVES = {
  "electric-terrain": "ELECTRIC",
  "grassy-terrain": "GRASSY",
  "psychic-terrain": "PSYCHIC",
  "misty-terrain": "MISTY",
};

const HAZARD_MOVES = {
  "stealth-rock": "STEALTH_ROCK",
  spikes: "SPIKES",
  "toxic-spikes": "TOXIC_SPIKES",
  "sticky-web": "STICKY_WEB",
};

const HAZARD_CLEAR_MOVES = new Set(["rapid-spin", "defog"]);

const HEAL_MOVES = {
  recover: 50,
  roost: 50,
  "slack-off": 50,
  "soft-boiled": 50,
  synthesis: 50,
  moonlight: 50,
};

const ALL_OTHERS_IDS = new Set(["earthquake", "discharge", "lava-plume", "bulldoze"]);
const ALL_OPPONENTS_IDS = new Set([
  "rock-slide", "blizzard", "razor-leaf", "acid", "swift",
  "dazzling-gleam", "disarming-voice", "growl", "tail-whip", "leer",
  "string-shot", "heat-wave", "muddy-water", "breaking-swipe", "snarl",
]);

const MOVE_OVERRIDES = {
  "poison-powder": { statusEffect: { status: "POISON", chance: 100 } },
  "will-o-wisp": { statusEffect: { status: "BURN", chance: 100 } },
  ember: { statusEffect: { status: "BURN", chance: 10 } },
  withdraw: { accuracy: null },
  swift: { accuracy: null },
  "aerial-ace": { accuracy: null },
  bonemerang: { minHits: 2, maxHits: 2 },
  "double-hit": { minHits: 2, maxHits: 2 },
  "dual-wingbeat": { minHits: 2, maxHits: 2 },
  "hyper-beam": { requiresRecharge: true },
  "solar-beam": { requiresCharge: true, semiInvulnerableState: null },
  fly: { requiresCharge: true, semiInvulnerableState: "FLYING" },
  dig: { requiresCharge: true, semiInvulnerableState: "DIGGING" },
  "high-jump-kick": { crashOnMiss: true },
  toxic: { statusEffect: { status: "BADLY_POISONED", chance: 100 } },
  "sucker-punch": { priority: 1 },
  "grassy-glide": { priority: 0 },
  "rapid-spin": { statChanges: [{ target: "SELF", stat: "SPE", stages: 1, chance: 100 }] },
  "close-combat": {
    statChanges: [
      { target: "SELF", stat: "DEF", stages: -1, chance: 100 },
      { target: "SELF", stat: "SPD", stages: -1, chance: 100 },
    ],
  },
  superpower: {
    statChanges: [
      { target: "SELF", stat: "ATK", stages: -1, chance: 100 },
      { target: "SELF", stat: "DEF", stages: -1, chance: 100 },
    ],
  },
  "draco-meteor": { statChanges: [{ target: "SELF", stat: "SPA", stages: -2, chance: 100 }] },
  overheat: { statChanges: [{ target: "SELF", stat: "SPA", stages: -2, chance: 100 }] },
  "leaf-storm": { statChanges: [{ target: "SELF", stat: "SPA", stages: -2, chance: 100 }] },
};

const CURATED_ABILITIES = [
  { id: "overgrow", name: "Overgrow", description: "Powers up Grass-type moves by 50% when HP is at 1/3 or below." },
  { id: "blaze", name: "Blaze", description: "Powers up Fire-type moves by 50% when HP is at 1/3 or below." },
  { id: "torrent", name: "Torrent", description: "Powers up Water-type moves by 50% when HP is at 1/3 or below." },
  { id: "intimidate", name: "Intimidate", description: "Lowers the opposing Pokémon's Attack stat by 1 stage upon entering battle." },
  { id: "levitate", name: "Levitate", description: "Grants full immunity to Ground-type moves and non-Stealth Rock ground hazards." },
  { id: "drizzle", name: "Drizzle", description: "Summons Rain for 5 turns when the Pokémon enters battle." },
  { id: "drought", name: "Drought", description: "Summons Harsh Sunlight for 5 turns when the Pokémon enters battle." },
  { id: "sand-stream", name: "Sand Stream", description: "Summons a Sandstorm for 5 turns when the Pokémon enters battle." },
  { id: "snow-warning", name: "Snow Warning", description: "Summons Snow for 5 turns when the Pokémon enters battle." },
  { id: "electric-surge", name: "Electric Surge", description: "Turns the ground into Electric Terrain for 5 turns upon entry." },
  { id: "grassy-surge", name: "Grassy Surge", description: "Turns the ground into Grassy Terrain for 5 turns upon entry." },
  { id: "psychic-surge", name: "Psychic Surge", description: "Turns the ground into Psychic Terrain for 5 turns upon entry." },
  { id: "misty-surge", name: "Misty Surge", description: "Turns the ground into Misty Terrain for 5 turns upon entry." },
  { id: "flash-fire", name: "Flash Fire", description: "Grants Fire immunity and boosts own Fire moves by 50% once hit by Fire." },
  { id: "water-absorb", name: "Water Absorb", description: "Restores 1/4 max HP instead of taking damage when hit by Water moves." },
  { id: "volt-absorb", name: "Volt Absorb", description: "Restores 1/4 max HP instead of taking damage when hit by Electric moves." },
  { id: "lightning-rod", name: "Lightning Rod", description: "Grants Electric immunity and raises Sp. Atk by 1 stage when hit by Electric." },
  { id: "static", name: "Static", description: "30% chance to paralyze attackers that make contact." },
  { id: "flame-body", name: "Flame Body", description: "30% chance to burn attackers that make contact." },
  { id: "poison-point", name: "Poison Point", description: "30% chance to poison attackers that make contact." },
  { id: "rough-skin", name: "Rough Skin", description: "Inflicts 1/8 max HP recoil to attackers that make contact." },
  { id: "iron-barbs", name: "Iron Barbs", description: "Inflicts 1/8 max HP recoil to attackers that make contact." },
  { id: "sturdy", name: "Sturdy", description: "Survives any lethal hit with 1 HP when starting at full HP." },
  { id: "multiscale", name: "Multiscale", description: "Halves damage taken from attacks when HP is full." },
  { id: "guts", name: "Guts", description: "Boosts Attack by 50% when afflicted with a status condition and ignores Burn drop." },
  { id: "adaptability", name: "Adaptability", description: "Increases STAB bonus from 1.5x to 2.0x." },
  { id: "technician", name: "Technician", description: "Powers up moves with 60 base power or less by 50%." },
  { id: "sheer-force", name: "Sheer Force", description: "Boosts moves with secondary effects by 30%, removing those secondary effects." },
  { id: "huge-power", name: "Huge Power", description: "Doubles the Pokémon's Attack stat in battle." },
  { id: "speed-boost", name: "Speed Boost", description: "Raises Speed by 1 stage at the end of every turn." },
  { id: "magic-guard", name: "Magic Guard", description: "Prevents all indirect damage from weather, hazards, status, and Life Orb." },
  { id: "unaware", name: "Unaware", description: "Ignores the opponent's stat stage changes when calculating damage." },
  { id: "regenerator", name: "Regenerator", description: "Restores 1/3 of max HP when switching out of battle." },
  { id: "chlorophyll", name: "Chlorophyll", description: "Doubles Speed in Harsh Sunlight." },
  { id: "swift-swim", name: "Swift Swim", description: "Doubles Speed in Rain." },
  { id: "sand-rush", name: "Sand Rush", description: "Doubles Speed in Sandstorm and grants Sandstorm damage immunity." },
  { id: "mold-breaker", name: "Mold Breaker", description: "Moves ignore the target's defensive abilities such as Levitate and Sturdy." },
];

const CURATED_ITEMS = [
  { id: "leftovers", name: "Leftovers", description: "Restores 1/16 max HP at the end of each turn.", consumable: false },
  { id: "life-orb", name: "Life Orb", description: "Boosts attack damage by 30% at the cost of 1/10 max HP recoil per attack.", consumable: false },
  { id: "choice-band", name: "Choice Band", description: "Boosts Attack by 50%, but locks the holder into its first selected move.", consumable: false },
  { id: "choice-specs", name: "Choice Specs", description: "Boosts Sp. Atk by 50%, but locks the holder into its first selected move.", consumable: false },
  { id: "choice-scarf", name: "Choice Scarf", description: "Boosts Speed by 50%, but locks the holder into its first selected move.", consumable: false },
  { id: "focus-sash", name: "Focus Sash", description: "If at full HP, survives a would-be KO attack with 1 HP (single use).", consumable: true },
  { id: "assault-vest", name: "Assault Vest", description: "Boosts Sp. Def by 50%, but prevents selecting non-damaging Status moves.", consumable: false },
  { id: "eviolite", name: "Eviolite", description: "Boosts Defense and Sp. Def by 50% if the Pokémon can still evolve.", consumable: false },
  { id: "heavy-duty-boots", name: "Heavy-Duty Boots", description: "Protects the holder from all Entry Hazards when switching in.", consumable: false },
  { id: "sitrus-berry", name: "Sitrus Berry", description: "Consumed to restore 25% max HP when HP drops to 50% or below.", consumable: true },
  { id: "lum-berry", name: "Lum Berry", description: "Consumed immediately to cure any primary status condition or confusion.", consumable: true },
  { id: "rocky-helmet", name: "Rocky Helmet", description: "Deals 1/6 max HP damage to attackers that make contact.", consumable: false },
  { id: "expert-belt", name: "Expert Belt", description: "Boosts the power of super-effective attacks by 20%.", consumable: false },
  { id: "air-balloon", name: "Air Balloon", description: "Grants Ground immunity until popped by an attacking move.", consumable: true },
];

async function fetchJson(url, retries = 4) {
  for (let i = 0; i < retries; i++) {
    try {
      const res = await fetch(url);
      if (res.ok) return await res.json();
      if (i === retries - 1) throw new Error(`HTTP ${res.status} for ${url}`);
    } catch (err) {
      if (i === retries - 1) throw err;
    }
    await new Promise((r) => setTimeout(r, 350 * (i + 1)));
  }
}

async function fileExistsNonEmpty(p) {
  try {
    const stat = await fs.stat(p);
    return stat.size > 0;
  } catch {
    return false;
  }
}

async function runPool(items, concurrency, fn) {
  const results = new Array(items.length);
  let idx = 0;
  async function worker() {
    while (idx < items.length) {
      const current = idx++;
      results[current] = await fn(items[current], current);
    }
  }
  await Promise.all(Array.from({ length: concurrency }, worker));
  return results;
}

function formatName(slug) {
  if (DISPLAY_NAME_OVERRIDES[slug]) return DISPLAY_NAME_OVERRIDES[slug];
  return slug
    .split("-")
    .map((p) => p.charAt(0).toUpperCase() + p.slice(1))
    .join(" ");
}

function buildMoveRecord(apiMove) {
  const id = apiMove.name;
  const type = apiMove.type.name.toUpperCase();
  const category = apiMove.damage_class.name.toUpperCase();
  if (category !== "STATUS" && (!apiMove.power || apiMove.power <= 0)) {
    return null;
  }
  const override = MOVE_OVERRIDES[id] ?? {};
  const power = override.power ?? (apiMove.power ?? 0);
  const accuracy = "accuracy" in override ? override.accuracy : (apiMove.accuracy ?? null);
  const pp = apiMove.pp ?? 20;
  const priority = override.priority ?? (apiMove.priority ?? 0);
  const meta = apiMove.meta ?? {};

  const critStage = meta.crit_rate ?? 0;
  const minHits = override.minHits ?? (meta.min_hits ?? 1);
  const maxHits = override.maxHits ?? (meta.max_hits ?? 1);
  const rawDrain = meta.drain ?? 0;
  const drainPercent = rawDrain > 0 ? rawDrain : 0;
  const recoilPercent = rawDrain < 0 ? Math.abs(rawDrain) : 0;
  const flinchChance = meta.flinch_chance ?? 0;

  let confusionChance = 0;
  if (meta.ailment?.name === "confusion") {
    const rawConf = meta.ailment_chance ?? 0;
    confusionChance = category === "STATUS" ? 100 : (rawConf > 0 ? rawConf : 100);
  }

  const statChance = category === "STATUS"
    ? 100
    : ((meta.stat_chance ?? 0) > 0 ? meta.stat_chance : 100);

  let statChanges = [];
  if (override.statChanges) {
    statChanges = override.statChanges;
  } else if (apiMove.stat_changes && apiMove.stat_changes.length > 0) {
    const target = apiMove.target.name === "user" ? "SELF" : "OPPONENT";
    for (const sc of apiMove.stat_changes) {
      const mappedStat = STAT_STAGE_MAP[sc.stat.name];
      if (mappedStat) {
        statChanges.push({
          target,
          stat: mappedStat,
          stages: sc.change,
          chance: statChance,
        });
      }
    }
  }

  let statusEffect = null;
  const ailment = meta.ailment?.name;
  if (ailment && AILMENT_MAP[ailment]) {
    const rawChance = meta.ailment_chance ?? 0;
    const chance = category === "STATUS" ? 100 : (rawChance > 0 ? rawChance : 100);
    statusEffect = { status: AILMENT_MAP[ailment], chance };
  }

  const enEntry = apiMove.flavor_text_entries?.find((e) => e.language.name === "en");
  const description = enEntry
    ? enEntry.flavor_text.replace(/\s+/g, " ").trim()
    : `${formatName(id)} (${type})`;

  const setsWeather = WEATHER_MOVES[id] ?? null;
  const setsTerrain = TERRAIN_MOVES[id] ?? null;
  const setsHazard = HAZARD_MOVES[id] ?? null;
  const clearsHazards = HAZARD_CLEAR_MOVES.has(id);
  const healPercent = HEAL_MOVES[id] ?? 0;
  const isProtect = id === "protect";
  const makesContact = category === "PHYSICAL" && !NON_CONTACT_PHYSICAL_MOVES.has(id);

  let targetScope = "SINGLE_OPPONENT";
  if (setsWeather || setsTerrain) {
    targetScope = "FIELD";
  } else if (setsHazard) {
    targetScope = "OPPONENT_SIDE";
  } else if (ALL_OTHERS_IDS.has(id)) {
    targetScope = "ALL_OTHERS";
  } else if (ALL_OPPONENTS_IDS.has(id)) {
    targetScope = "ALL_OPPONENTS";
  } else if (category === "STATUS") {
    const hasOpponentStat = statChanges.some((sc) => sc.target === "OPPONENT");
    const hasStatusEffect = Boolean(override.statusEffect ?? statusEffect);
    if (!hasOpponentStat && !hasStatusEffect && confusionChance <= 0 && !clearsHazards) {
      targetScope = "SELF";
    }
  }

  return {
    id,
    name: formatName(id),
    type,
    category,
    power,
    accuracy,
    pp,
    priority,
    critStage,
    minHits,
    maxHits,
    recoilPercent,
    drainPercent,
    flinchChance,
    confusionChance,
    requiresCharge: override.requiresCharge ?? false,
    semiInvulnerableState: override.semiInvulnerableState ?? null,
    requiresRecharge: override.requiresRecharge ?? false,
    crashOnMiss: override.crashOnMiss ?? false,
    makesContact,
    setsWeather,
    setsTerrain,
    setsHazard,
    clearsHazards,
    healPercent,
    isProtect,
    targetScope,
    statChanges,
    ...(override.statusEffect ?? statusEffect ? { statusEffect: override.statusEffect ?? statusEffect } : {}),
    description,
  };
}

function chooseMovesForPokemon(slug, types, baseStats, learnedMoveIds, movesById) {
  if (PINNED_MOVESETS[slug]) {
    return PINNED_MOVESETS[slug];
  }

  const preferPhysical = baseStats.atk >= baseStats.spa;
  const candidates = [...new Set(learnedMoveIds)].filter((id) => movesById.has(id));

  const scored = candidates.map((id) => {
    const m = movesById.get(id);
    let score = 0;
    if (m.category === "STATUS") {
      score = 32;
      if (m.statusEffect) score += 16;
      if (m.confusionChance > 0) score += 10;
      if (m.setsHazard || m.setsWeather || m.setsTerrain || m.healPercent > 0) score += 18;
      if (m.statChanges?.some((sc) => sc.stages > 0)) score += 16;
      if (m.isProtect) score += 12;
    } else {
      const stab = types.includes(m.type) ? 1.5 : 1.0;
      const catBonus =
        (preferPhysical && m.category === "PHYSICAL") ||
        (!preferPhysical && m.category === "SPECIAL")
          ? 1.25
          : 0.9;
      const avgHits = (m.minHits + m.maxHits) / 2;
      let effPower = m.power * avgHits;
      if (m.requiresRecharge || m.requiresCharge) effPower *= 0.65;
      score = effPower * stab * catBonus;
      if (m.priority > 0) score += 15;
    }
    return { id, move: m, score };
  });

  scored.sort((a, b) => b.score - a.score);

  const chosen = [];
  const usedTypes = new Set();

  for (const item of scored) {
    if (chosen.length >= 2) break;
    if (item.move.category !== "STATUS" && types.includes(item.move.type) && !usedTypes.has(item.move.type)) {
      chosen.push(item.id);
      usedTypes.add(item.move.type);
    }
  }

  for (const item of scored) {
    if (chosen.length >= 3) break;
    if (item.move.category !== "STATUS" && !chosen.includes(item.id) && !usedTypes.has(item.move.type)) {
      chosen.push(item.id);
      usedTypes.add(item.move.type);
    }
  }

  for (const item of scored) {
    if (chosen.length >= 4) break;
    if (item.move.category === "STATUS" && !chosen.includes(item.id)) {
      chosen.push(item.id);
    }
  }

  for (const item of scored) {
    if (chosen.length >= 4) break;
    if (!chosen.includes(item.id)) {
      chosen.push(item.id);
    }
  }

  const fallbacks = ["tackle", "quick-attack", "headbutt", "protect"];
  for (const fb of fallbacks) {
    if (chosen.length >= 4) break;
    if (!chosen.includes(fb) && movesById.has(fb)) {
      chosen.push(fb);
    }
  }

  return chosen.slice(0, 4);
}

function collectEvolvableSpeciesNames(chainNode, outSet) {
  if (!chainNode) return;
  if (chainNode.evolves_to && chainNode.evolves_to.length > 0) {
    outSet.add(chainNode.species.name);
    for (const child of chainNode.evolves_to) {
      collectEvolvableSpeciesNames(child, outSet);
    }
  }
}

async function main() {
  await fs.mkdir(DATA_DIR, { recursive: true });
  await fs.mkdir(SPRITES_DIR, { recursive: true });

  await fs.writeFile(ABILITIES_OUT, JSON.stringify(CURATED_ABILITIES, null, 2) + "\n", "utf8");
  console.log(`Saved ${CURATED_ABILITIES.length} abilities to ${ABILITIES_OUT}`);

  await fs.writeFile(ITEMS_OUT, JSON.stringify(CURATED_ITEMS, null, 2) + "\n", "utf8");
  console.log(`Saved ${CURATED_ITEMS.length} items to ${ITEMS_OUT}`);

  console.log("Fetching curated moves from PokéAPI...");
  const uniqueMoveSlugs = [...new Set(CURATED_MOVE_IDS)];
  const apiMoves = await runPool(uniqueMoveSlugs, 12, async (slug) => {
    try {
      return await fetchJson(`https://pokeapi.co/api/v2/move/${slug}`);
    } catch (err) {
      console.warn(`Skipping move ${slug}: ${err.message}`);
      return null;
    }
  });

  const moves = apiMoves.filter(Boolean).map(buildMoveRecord).filter(Boolean);
  const movesById = new Map(moves.map((m) => [m.id, m]));
  await fs.writeFile(MOVES_OUT, JSON.stringify(moves, null, 2) + "\n", "utf8");
  console.log(`Saved ${moves.length} moves to ${MOVES_OUT}`);

  console.log(`Fetching Pokémon #1-#${MAX_DEX} & species metadata from PokéAPI...`);
  const ids = Array.from({ length: MAX_DEX }, (_, i) => i + 1);
  const rawList = await runPool(ids, 18, async (dex) => {
    const [p, s] = await Promise.all([
      fetchJson(`https://pokeapi.co/api/v2/pokemon/${dex}`),
      fetchJson(`https://pokeapi.co/api/v2/pokemon-species/${dex}`),
    ]);
    return { dex, pokemon: p, species: s };
  });

  console.log("Fetching unique evolution chains for Eviolite eligibility...");
  const chainUrls = [...new Set(rawList.map((r) => r.species.evolution_chain?.url).filter(Boolean))];
  const evolvableSpecies = new Set();
  await runPool(chainUrls, 15, async (url) => {
    try {
      const chain = await fetchJson(url);
      collectEvolvableSpeciesNames(chain.chain, evolvableSpecies);
    } catch (err) {
      console.warn(`Failed evolution chain ${url}: ${err.message}`);
    }
  });

  console.log("Assembling Gen 1-9 Pokédex catalog...");
  const implementedAbilitySet = new Set(CURATED_ABILITIES.map((a) => a.id));

  const pokedex = await runPool(rawList, 20, async ({ dex, pokemon: p, species: s }) => {
    const types = p.types
      .sort((a, b) => a.slot - b.slot)
      .map((t) => t.type.name.toUpperCase());

    const baseStats = {};
    for (const st of p.stats) {
      const key = STAT_MAP[st.stat.name];
      if (key) baseStats[key] = st.base_stat;
    }

    const learnedMoveIds = p.moves.map((m) => m.move.name);
    const speciesSlug = s.name;
    const moveIds = chooseMovesForPokemon(p.name, types, baseStats, learnedMoveIds, movesById);
    const generation = GENERATION_MAP[s.generation?.name] ?? 1;
    const rawAbilities = [...new Set(
      p.abilities
        .sort((a, b) => a.slot - b.slot)
        .map((a) => a.ability.name)
    )];
    // Put implemented abilities first when available, keeping authentic species abilities
    const abilities = [
      ...rawAbilities.filter((a) => implementedAbilitySet.has(a)),
      ...rawAbilities.filter((a) => !implementedAbilitySet.has(a)),
    ];
    const hasEvolution = evolvableSpecies.has(speciesSlug);

    let sprites;
    if (dex <= 151) {
      const hasFrontGif = await fileExistsNonEmpty(path.join(SPRITES_DIR, `${dex}-front.gif`));
      const hasBackGif = await fileExistsNonEmpty(path.join(SPRITES_DIR, `${dex}-back.gif`));
      sprites = {
        frontAnimated: hasFrontGif ? `/sprites/${dex}-front.gif` : `/sprites/${dex}-front.png`,
        backAnimated: hasBackGif ? `/sprites/${dex}-back.gif` : `/sprites/${dex}-back.png`,
        frontStatic: `/sprites/${dex}-front.png`,
        backStatic: `/sprites/${dex}-back.png`,
      };
    } else {
      const showdownFront = `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/showdown/${dex}.gif`;
      const showdownBack = `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/showdown/back/${dex}.gif`;
      const frontStatic = `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/${dex}.png`;
      const backStatic = `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/back/${dex}.png`;
      sprites = {
        frontAnimated: dex <= 920 ? showdownFront : frontStatic,
        backAnimated: dex <= 920 ? showdownBack : frontStatic,
        frontStatic,
        backStatic,
      };
    }

    return {
      id: p.name,
      dexNumber: dex,
      name: formatName(p.name),
      generation,
      types,
      baseStats,
      abilities,
      hasEvolution,
      moveIds,
      sprites,
    };
  });

  pokedex.sort((a, b) => a.dexNumber - b.dexNumber);
  await fs.writeFile(POKEDEX_OUT, JSON.stringify(pokedex, null, 2) + "\n", "utf8");
  console.log(`Saved ${pokedex.length} Gen 1-9 Pokémon to ${POKEDEX_OUT}`);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
