# Pokémon Battle Simulation Web App — Important Project Information (`importtantInfo.md`)

> **Project Root:** `E:\timepass\POKEMON_WEB_APP`  
> **Status:** Implemented Phase 2 (Gen 1–9 Pokédex + Competitive Mechanics + Flyway/JPA Persistence)  
> **Scope:** 6-Pokémon PvE & Room-Code PvP across all **1,025 Gen 1–9 Pokémon** (`#001`–`#1025`) in **1v1 Singles** and **2v2 Doubles**, complete with Abilities, Held Items, EVs/IVs/Natures, Weather, Terrains, Entry Hazards, Saved Teams, and Match History.

---

## 1. Project Goals & Scope

### Implemented Scope (Phase 1 + Phase 2)
- **Game Modes:**
  - **PvE (Player vs. AI):** Single-player battles against `AiMoveSelector` (can pick any Pokémon as opponent or Random).
  - **PvP (Player vs. Player):** Real-time 1v1 Singles and 2v2 Doubles battles using a **6-character Room Code** (create room $\rightarrow$ share code/invite link $\rightarrow$ opponent joins).
- **Team Format:** **6-Pokémon teams** per player in both **1v1 Singles** (`1` active + `5` bench) and **2v2 Doubles** (`2` active + `4` bench) with mid-turn switching, forced replacements on faint, spread moves (`0.75×`), and single-target KO redirection.
- **Roster & Data (`scripts/generate-all-gens.mjs`):**
  - All **1,025 Gen 1–9 Pokémon** (`#001` Bulbasaur through `#1025` Pecharunt) in `pokedex.json` with generation tags (`1..9`), native ability lists, and `hasEvolution` eligibility flags.
  - **223 curated moves** in `moves.json` (preserving original 4-move sets for Bulbasaur, Charmander, and Squirtle).
  - **37 competitive abilities** (`abilities.json`), **14 competitive held items** (`items.json`), and **25 Natures** (`Nature.java`).
  - **604 locally cached Gen 1 sprites** (`#001`–`#151`, `.gitignore`d) in `frontend/public/sprites/`, plus PokéAPI Showdown GIF / PNG URLs for Gen 2–9 (`#152`–`#1025`).
- **Mechanics Depth:** Official mainline Gen 7–9 damage formula (`pokeRound`), critical hit stages, STAB, 18×18 Type Chart, EVs (`0–252` per stat, max `510` total), IVs (`0–31`), 25 Natures (`+10%`/`-10%`), Weather (`SUN`, `RAIN`, `SANDSTORM`, `SNOW`), Terrains (`ELECTRIC`, `GRASSY`, `PSYCHIC`, `MISTY`), Entry Hazards (`Stealth Rock`, `Spikes`, `Toxic Spikes`, `Sticky Web`, cleared by `Rapid Spin`/`Defog`), *Protect*, 37 Abilities, and 14 Held Items.
- **Persistence & Match History:** Spring Data JPA + Flyway (`V1__init_schema.sql`) with H2 PostgreSQL-compatibility mode for zero-config local dev, plus `docker-compose.yml` (`postgres:16-alpine`, `redis:7-alpine`) and `prod` profile (`application-prod.yml`, `RedisBattleSessionStore`).

---

## 2. Repository & Directory Structure

```text
E:\timepass\POKEMON_WEB_APP\
├── docker-compose.yml               # PostgreSQL 16 + Redis 7 services for production/local Docker runs
├── importtantInfo.md                # Living architecture, mechanics & formula reference
├── README.md                        # Local run, Docker & test instructions
├── scripts\
│   ├── generate-gen1.mjs            # Original Gen 1 sprite downloader & sync script (#001-#151)
│   └── generate-all-gens.mjs        # Gen 1-9 PokéAPI sync (1,025 Pokémon, 223 moves, 37 abilities, 14 items)
├── backend\                         # Java 17 + Spring Boot 3.4.1 (Maven)
│   ├── pom.xml                      # Web, WebSocket, Validation, JPA, Flyway, PostgreSQL, H2, Redis
│   └── src\
│       ├── main\
│       │   ├── java\com\pokesim\
│       │   │   ├── engine\          # Pure Java battle engine (NO Spring dependencies)
│       │   │   │   ├── model\       # BattleState, PokemonInstance, Move, Nature, Weather, Terrain, HazardType, SideHazards, StatBlock, ...
│       │   │   │   ├── calc\        # StatCalculator, DamageCalculator, TypeChart
│       │   │   │   ├── event\       # BattleEvent sealed interface & 22 event records
│       │   │   │   └── BattleEngine.java
│       │   │   ├── ai\              # AiMoveSelector (Singles, Doubles, Choice-lock/Assault-Vest aware)
│       │   │   ├── catalog\         # JsonCatalogRepository, CatalogService
│       │   │   ├── battle\          # BattleSession, InMemoryBattleSessionStore, RedisBattleSessionStore, BattleService
│       │   │   ├── persistence\     # SavedTeamEntity, BattleHistoryEntity, TeamController, BattleHistoryController
│       │   │   ├── api\             # CatalogController, BattleController, GlobalExceptionHandler, CorsConfig & DTOs
│       │   │   └── ws\              # WebSocketConfig, BattleWebSocketController (STOMP)
│       │   └── resources\
│       │       ├── application.yml      # H2 (PostgreSQL mode) + Flyway dev default
│       │       ├── application-prod.yml # PostgreSQL + Redis session store prod profile
│       │       ├── db\migration\V1__init_schema.sql
│       │       └── data\            # pokedex.json, moves.json, abilities.json, items.json
│       └── test\java\com\pokesim\   # 40 JUnit 5 & MockMvc integration tests
├── frontend\                        # Next.js 15 (App Router) + TypeScript + Tailwind CSS v4
│   ├── package.json
│   ├── playwright.config.ts         # Playwright E2E configuration
│   ├── e2e\battle-flow.spec.ts      # Live full-stack browser E2E suite (2 flows)
│   ├── public\sprites\              # 604 cached Gen 5 animated GIFs & static PNGs (#1-#151, gitignored)
│   └── src\
│       ├── app\
│       │   ├── page.tsx             # Landing: Quick Play (1v1/2v2 + AI/Person), Play, Match History link
│       │   ├── select\page.tsx      # 6-Pokémon Gen 1-9 Team Builder, Competitive Editor & Saved Presets
│       │   ├── battle\[id]\page.tsx # Live Battle Arena (Field/Hazard HUD, Move Hints, Forfeit & Rematch)
│       │   └── history\page.tsx     # Persisted Match History & turn-by-turn logs
│       ├── components\
│       │   ├── arena\               # BattleStage (Weather/Terrain/Hazard HUD), PokemonSprite, HealthBar
│       │   ├── controls\            # BattleMessageBox, BattleLog (modal), MoveGrid (effectiveness hints), SwitchPanel, ForcedSwitchPanel
│       │   └── lobby\               # TeamDock, PokemonPicker (Gen 1-9 + Type filter), CompetitiveSlotEditor, ModeSelector
│       ├── hooks\                   # useBattleSocket, useEventQueue (resolutionId deduplication)
│       ├── lib\                     # api.ts, stompClient.ts, typeColors.ts (18x18 effectiveness + NATURES), eventFormatter.ts
│       └── types\                   # Shared TypeScript interfaces matching backend DTOs
└── postman\collections\PokeSim API\ # Postman v3 API contract tests
```

---

## 3. Technology Stack & Persistence Strategy

### 3-Tier Hybrid Persistence behind Repository/Store Interfaces
1. **Active Battle Sessions $\rightarrow$ `BattleSessionStore` Interface**
   - **`app.session-store=memory` (default dev):** `InMemoryBattleSessionStore` (`ConcurrentHashMap<String, BattleSession>`).
   - **`app.session-store=redis` (`prod` profile):** `RedisBattleSessionStore` backed by `StringRedisTemplate` (`pokesim:room:{code}` TTL keys + local session lock cache).
2. **Reference Catalog (Pokémon, Moves, Abilities, Items) $\rightarrow$ `JsonCatalogRepository` + `CatalogService`**
   - Loads `pokedex.json` (1,025 Pokémon), `moves.json` (223 moves), `abilities.json` (37 competitive abilities), and `items.json` (14 competitive held items) cleanly at startup.
3. **Durable Data (Saved Teams & Match History) $\rightarrow$ Spring Data JPA + Flyway**
   - `V1__init_schema.sql` creates `saved_teams` and `battle_history`.
   - Zero-config local dev uses H2 (`MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE`), validating Flyway migrations automatically; `prod` connects to PostgreSQL 16 (`docker-compose.yml`).

---

## 4. Official Battle Mechanics & Formulas (`Gen 7–9 Standard`)

All math, RNG, and legality rules execute strictly in `backend/src/main/java/com/pokesim/engine/`.

### 4.1 Level, EVs, IVs & Natures (`StatCalculator.java`)
Supports Level 50 standard with customizable `IV` (`0..31`), `EV` (`0..252` per stat, validated `total <= 510`), and 25 Natures (`+10%` boosted stat, `-10%` hindered stat, floored):
- **HP:** $\left\lfloor \frac{(2 \times \text{BaseHP} + \text{IV} + \lfloor \text{EV}/4 \rfloor) \times 50}{100} \right\rfloor + 60$ (`1` for BaseHP `1`)
- **Other Stats:** $\left\lfloor \left(\left\lfloor \frac{(2 \times \text{BaseStat} + \text{IV} + \lfloor \text{EV}/4 \rfloor) \times 50}{100} \right\rfloor + 5\right) \times \text{NatureMult} \right\rfloor$

### 4.2 Turn Order, Speed & Damage Modifiers
- **Effective Speed:** Applies `StageMultiplier(speStage)`, Paralysis (`0.5×`), *Choice Scarf* (`1.5×`), and Weather Speed abilities (*Chlorophyll* in `SUN`, *Swift Swim* in `RAIN`, *Sand Rush* in `SANDSTORM`: `2.0×`). *Grassy Glide* gains `+1` priority in `GRASSY` Terrain when grounded.
- **Official Damage Formula (`DamageCalculator.java`, `pokeRound`):**
  - Power modifiers: *Technician* (`<= 60` BP `1.5×`), *Sheer Force* (`1.3×`, suppresses secondary effects & Life Orb recoil), Pinch abilities (*Blaze*/*Overgrow*/*Torrent* `1.5×` at `<= 1/3` HP), *Flash Fire* boost (`1.5×`), *Solar Beam* in Rain/Sand/Snow (`0.5×`), Terrain ground boosts (*Electric*/*Grassy*/*Psychic* `1.3×`; *Grassy* halves *Earthquake*/*Bulldoze*; *Misty* halves Dragon moves).
  - Attack/Defense modifiers: *Huge Power* (`2×` Atk), *Guts* (`1.5×` Atk when statused, ignores Burn drop), *Choice Band* (`1.5×` Atk), *Choice Specs* (`1.5×` SpA), *Assault Vest* (`1.5×` SpD, blocks Status moves), *Eviolite* (`1.5×` Def/SpD when `hasEvolution`), *Sandstorm* Rock SpD (`1.5×`), *Snow* Ice Def (`1.5×`), *Unaware* (ignores foe stages).
  - Final multipliers: Doubles spread (`0.75×`), Weather Fire/Water (`1.5×` / `0.5×`), Crit (`1.5×`), `85..100` roll, STAB (`1.5×`, or `2.0×` with *Adaptability*), Type Effectiveness, Burn (`0.5×`), *Life Orb* (`1.3×`, `1/10` recoil unless *Magic Guard* or *Sheer Force*), *Expert Belt* (`1.2×` super-effective), *Multiscale* (`0.5×` at full HP unless *Mold Breaker*).

### 4.3 Field Control, Abilities & Held Items (`BattleEngine.java`)
- **Weather (`5` turns):** `SUN` (instant *Solar Beam*, Fire `1.5×`, Water `0.5×`), `RAIN` (Water `1.5×`, Fire `0.5×`), `SANDSTORM` (`1/16` EoT chip unless Rock/Ground/Steel/*Magic Guard*/*Sand Rush*; Rock SpD `1.5×`), `SNOW` (Ice Def `1.5×`). Summoned by moves or *Drizzle*/*Drought*/*Sand Stream*/*Snow Warning*.
- **Terrains (`5` turns):** `ELECTRIC` (`1.3×` Electric, blocks Sleep), `GRASSY` (`1.3×` Grass, `1/16` EoT heal, halves Earthquake, Grassy Glide `+1` prio), `PSYCHIC` (`1.3×` Psychic, blocks opposing positive-priority moves against grounded targets), `MISTY` (blocks grounded status/confusion, halves Dragon damage). Summoned by moves or *Surge* abilities.
- **Entry Hazards:** *Stealth Rock* (Rock effectiveness-scaled HP), *Spikes* (`1–3` layers: `1/8`, `1/6`, `1/4`), *Toxic Spikes* (`1` = Poison, `2` = Badly Poisoned; grounded Poison-type absorbs), *Sticky Web* (`-1` Spe). Bypassed by *Heavy-Duty Boots*; cleared by *Rapid Spin* (`+1` Spe) and *Defog*.
- **Contact, Absorption & Survivability:** *Protect* (scaling successive-use rate), *Intimidate* (`-1` Atk on entry), *Regenerator* (`1/3` HP on switch-out), *Speed Boost* (`+1` Spe EoT), *Levitate*, *Flash Fire*, *Water Absorb*, *Volt Absorb*, *Lightning Rod*, *Static*/*Flame Body*/*Poison Point*, *Rough Skin*/*Iron Barbs*, *Rocky Helmet* (`1/6` contact recoil), *Sturdy* & *Focus Sash* (1 HP endurance from full HP), *Air Balloon* (Ground immune until popped), *Sitrus Berry*, *Lum Berry*, *Leftovers* (`1/16` EoT heal), and *Mold Breaker* (bypasses target defensive abilities).

---

## 5. API & Real-Time Event Contract

### REST Endpoints (`/api/...`)
- `GET /api/catalog/starters` — Returns the 3 Gen 1 starters (`bulbasaur`, `charmander`, `squirtle`).
- `GET /api/catalog/pokemon?gen={1..9}` — Returns all **1,025 Gen 1–9 Pokémon** (or filtered by generation).
- `GET /api/catalog/abilities` & `GET /api/catalog/items` — Returns curated competitive abilities (`37`) and held items (`14`).
- `POST /api/battles` — Create a battle (`mode`, `format`, `teamConfigs` or `teamIds`/`starterId`, optional opponent overrides). Returns `battleId`, `roomCode`, `playerToken`, `side`, `battleState`, and `initialEvents` (entry abilities).
- `POST /api/battles/join` — Join a PvP room via `{ roomCode, teamConfigs | teamIds | starterId }`.
- `GET /api/battles/{battleId}` — Fetch current `BattleStateDTO`.
- `POST /api/battles/{battleId}/action` — Submit turn actions `{ playerToken, actions?, forcedSwitches?, moveIndex? }`.
- `POST /api/battles/{battleId}/forfeit` — Forfeit an active battle `{ playerToken }` and persist result to Match History.
- `GET /api/teams`, `POST /api/teams`, `DELETE /api/teams/{id}` — CRUD for saved 6-Pokémon competitive presets (validates EVs `<= 252` / `<= 510` and IVs `<= 31`).
- `GET /api/history`, `GET /api/history/{battleId}` — Completed battle summaries and full turn-by-turn replay logs.

### `BattleEvent` Types (22 total)
Includes all 17 MVP events plus:
- `WEATHER_CHANGED` `{ weather, amount (turns), reason (sourceName) }`
- `TERRAIN_CHANGED` `{ terrain, amount (turns), reason (sourceName) }`
- `HAZARD_CHANGED` `{ targetSide, hazard, layers, added, reason (sourceName) }`
- `ABILITY_TRIGGERED` `{ actorSide, actorSlot, pokemonName, abilityName, detail }`
- `ITEM_TRIGGERED` `{ actorSide, actorSlot, pokemonName, itemName, detail }`

---

## 6. Verified Test Suites
- **Backend (`mvn -f backend/pom.xml test`):** **40** JUnit 5 & MockMvc integration tests (0 failures, 0 errors).
- **Frontend Unit & Build (`npm test`, `tsc --noEmit`, `next build`):** **7** Vitest tests, 0 TypeScript errors, all 5 Next.js routes compiled cleanly.
- **Full-Stack E2E (`npx playwright test` in headless Chrome):** **2** E2E tests covering Landing Quick Play, Turn Resolution, Full Logs modal, Forfeit $\rightarrow$ Match History (`/history`), and Gen 9 Team Builder presets $\rightarrow$ 2v2 Doubles arena launch.
