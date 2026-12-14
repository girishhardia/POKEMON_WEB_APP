import fs from "node:fs/promises";
import path from "node:path";

const ROOT = process.cwd();
const POKEDEX_OUT = path.join(ROOT, "backend", "src", "main", "resources", "data", "pokedex.json");
const MOVES_OUT = path.join(ROOT, "backend", "src", "main", "resources", "data", "moves.json");
const SPRITES_DIR = path.join(ROOT, "frontend", "public", "sprites");

const CURATED_MOVE_IDS = [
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
  "disarming-voice", "dazzling-gleam", "moonblast"
];

const PINNED_MOVESETS = {
  bulbasaur: ["tackle", "vine-whip", "growl", "poison-powder"],
  charmander: ["scratch", "ember", "growl", "smokescreen"],
  squirtle: ["tackle", "water-gun", "tail-whip", "withdraw"],
};

const DISPLAY_NAME_OVERRIDES = {
  "nidoran-f": "Nidoran♀",
  "nidoran-m": "Nidoran♂",
  "farfetchd": "Farfetch'd",
  "mr-mime": "Mr. Mime",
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

const MOVE_OVERRIDES = {
  "poison-powder": { statusEffect: { status: "POISON", chance: 100 } },
  ember: { statusEffect: { status: "BURN", chance: 10 } },
  withdraw: { accuracy: null },
  swift: { accuracy: null },
  "aerial-ace": { accuracy: null },
  bonemerang: { minHits: 2, maxHits: 2 },
  "hyper-beam": { requiresRecharge: true },
  "solar-beam": { requiresCharge: true, semiInvulnerableState: null },
  fly: { requiresCharge: true, semiInvulnerableState: "FLYING" },
  dig: { requiresCharge: true, semiInvulnerableState: "DIGGING" },
  "high-jump-kick": { crashOnMiss: true },
  toxic: { statusEffect: { status: "BADLY_POISONED", chance: 100 } },
};

async function fetchJson(url, retries = 3) {
  for (let i = 0; i < retries; i++) {
    const res = await fetch(url);
    if (res.ok) return await res.json();
    if (i === retries - 1) throw new Error(`HTTP ${res.status} for ${url}`);
    await new Promise((r) => setTimeout(r, 400 * (i + 1)));
  }
}

async function downloadFile(url, destPath) {
  try {
    const stat = await fs.stat(destPath);
    if (stat.size > 0) return true;
  } catch {
    // file does not exist yet
  }
  const res = await fetch(url);
  if (!res.ok) return false;
  const buf = Buffer.from(await res.arrayBuffer());
  if (buf.length === 0) return false;
  await fs.writeFile(destPath, buf);
  return true;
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
  const power = apiMove.power ?? 0;
  const accuracy = apiMove.accuracy ?? null;
  const pp = apiMove.pp ?? 20;
  const priority = apiMove.priority ?? 0;
  const meta = apiMove.meta ?? {};

  const critStage = meta.crit_rate ?? 0;
  const minHits = meta.min_hits ?? 1;
  const maxHits = meta.max_hits ?? 1;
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

  const statChanges = [];
  if (apiMove.stat_changes && apiMove.stat_changes.length > 0) {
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

  const override = MOVE_OVERRIDES[id] ?? {};
  return {
    id,
    name: formatName(id),
    type,
    category,
    power,
    accuracy: "accuracy" in override ? override.accuracy : accuracy,
    pp,
    priority,
    critStage,
    minHits: override.minHits ?? minHits,
    maxHits: override.maxHits ?? maxHits,
    recoilPercent,
    drainPercent,
    flinchChance,
    confusionChance,
    requiresCharge: override.requiresCharge ?? false,
    semiInvulnerableState: override.semiInvulnerableState ?? null,
    requiresRecharge: override.requiresRecharge ?? false,
    crashOnMiss: override.crashOnMiss ?? false,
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
  const candidates = learnedMoveIds.filter((id) => movesById.has(id));

  const scored = candidates.map((id) => {
    const m = movesById.get(id);
    let score = 0;
    if (m.category === "STATUS") {
      score = 35;
      if (m.statusEffect) score += 15;
      if (m.confusionChance > 0) score += 12;
      if (m.statChanges?.some((sc) => sc.stages > 0)) score += 14;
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

  const fallbacks = ["tackle", "quick-attack", "headbutt", "harden"];
  for (const fb of fallbacks) {
    if (chosen.length >= 4) break;
    if (!chosen.includes(fb) && movesById.has(fb)) {
      chosen.push(fb);
    }
  }

  return chosen.slice(0, 4);
}

async function main() {
  await fs.mkdir(SPRITES_DIR, { recursive: true });

  console.log("Fetching curated moves from PokéAPI...");
  const uniqueMoveSlugs = [...new Set(CURATED_MOVE_IDS)];
  const apiMoves = await runPool(uniqueMoveSlugs, 10, async (slug) => {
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

  console.log("Fetching Gen 1 Pokémon (#1-#151) from PokéAPI...");
  const ids = Array.from({ length: 151 }, (_, i) => i + 1);
  const pokedex = await runPool(ids, 12, async (dex) => {
    const p = await fetchJson(`https://pokeapi.co/api/v2/pokemon/${dex}`);
    const types = p.types
      .sort((a, b) => a.slot - b.slot)
      .map((t) => t.type.name.toUpperCase());

    const baseStats = {};
    for (const s of p.stats) {
      const key = STAT_MAP[s.stat.name];
      if (key) baseStats[key] = s.base_stat;
    }

    const learnedMoveIds = p.moves.map((m) => m.move.name);
    const moveIds = chooseMovesForPokemon(p.name, types, baseStats, learnedMoveIds, movesById);

    const frontGifUrl = `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/versions/generation-v/black-white/animated/${dex}.gif`;
    const backGifUrl = `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/versions/generation-v/black-white/animated/back/${dex}.gif`;
    const frontPngUrl = `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/${dex}.png`;
    const backPngUrl = `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/back/${dex}.png`;

    const [hasFrontGif, hasBackGif] = await Promise.all([
      downloadFile(frontGifUrl, path.join(SPRITES_DIR, `${dex}-front.gif`)),
      downloadFile(backGifUrl, path.join(SPRITES_DIR, `${dex}-back.gif`)),
      downloadFile(frontPngUrl, path.join(SPRITES_DIR, `${dex}-front.png`)),
      downloadFile(backPngUrl, path.join(SPRITES_DIR, `${dex}-back.png`)),
    ]);

    return {
      id: p.name,
      dexNumber: dex,
      name: formatName(p.name),
      types,
      baseStats,
      moveIds,
      sprites: {
        frontAnimated: hasFrontGif ? `/sprites/${dex}-front.gif` : `/sprites/${dex}-front.png`,
        backAnimated: hasBackGif ? `/sprites/${dex}-back.gif` : `/sprites/${dex}-back.png`,
        frontStatic: `/sprites/${dex}-front.png`,
        backStatic: `/sprites/${dex}-back.png`,
      },
    };
  });

  pokedex.sort((a, b) => a.dexNumber - b.dexNumber);
  await fs.writeFile(POKEDEX_OUT, JSON.stringify(pokedex, null, 2) + "\n", "utf8");
  console.log(`Saved ${pokedex.length} Gen 1 Pokémon to ${POKEDEX_OUT}`);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
