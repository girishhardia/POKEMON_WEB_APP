# Pokémon Battle Simulation Web App — Important Project Information (`importtantInfo.md`)

> **Project Root:** `E:\timepass\POKEMON_WEB_APP`  
> **Status:** Implemented (6-Pokémon Teams in 1v1 Singles & 2v2 Doubles + Official Gen 7–9 Mechanics)  
> **Scope:** 6-Pokémon PvE & Room-Code PvP across all **151 Gen 1 Kanto Pokémon** (`#001`–`#151`) in **1v1 Singles** and **2v2 Doubles**.

---

## 1. Project Goals & Scope

### Implemented MVP+ Scope
- **Game Modes:**
  - **PvE (Player vs. AI):** Single-player battles against `AiMoveSelector` (can pick any of the 151 Gen 1 Pokémon as opponent or Random).
  - **PvP (Player vs. Player):** Real-time 1v1 Singles and 2v2 Doubles battles using a **6-character Room Code** (create room $\rightarrow$ share code/invite link $\rightarrow$ opponent joins).
- **Team Format:** **6-Pokémon teams** per player in both **1v1 Singles** (`1` active + `5` bench) and **2v2 Doubles** (`2` active + `4` bench) with mid-turn switching, forced replacements on faint, spread moves (`0.75×`), and single-target KO redirection.
- **Roster & Data:**
  - All **151 Gen 1 Kanto Pokémon** (`#001` Bulbasaur through `#151` Mew) in `pokedex.json`.
  - **107 curated moves** in `moves.json` (synced from PokéAPI via `scripts/generate-gen1.mjs`), preserving the original 4-move sets for Bulbasaur, Charmander, and Squirtle.
  - **604 locally cached sprites** (`151 × 4`: Gen 5 animated front/back `.gif` and static fallback `.png`) in `frontend/public/sprites/`.
- **Mechanics Depth:** Official mainline Gen 7–9 core battle mechanics (exact integer/`pokeRound` damage formula, critical hit stages, STAB, 18×18 Type Chart, accuracy/evasion stages, stat stages, all 6 primary statuses, confusion, flinch, multi-hit, drain, recoil, crash damage, 2-turn charge/semi-invulnerability, recharge, Struggle, switching, and 2v2 Doubles spread/targeting).

### Future Expansion
- Entry hazards (Stealth Rock, Spikes), Abilities, Held Items, EVs/IVs/Natures, Weather, and Terrains.
- Multi-generation Pokédex expansion (Gen 2–9).
- User accounts, saved teams, matchmaking queue, and battle replay history (PostgreSQL + Redis).

---

## 2. Repository & Directory Structure

```text
E:\timepass\POKEMON_WEB_APP\
├── importtantInfo.md                # Living architecture, mechanics & formula reference
├── README.md                        # Local run & test instructions
├── scripts\
│   └── generate-gen1.mjs            # PokéAPI sync script for 151 Pokémon, 107 moves & 604 sprites
├── backend\                         # Java 17+ (tested on JDK 17, compatible with JDK 21/25) + Spring Boot 3.4.1 (Maven)
│   ├── pom.xml
│   └── src\
│       ├── main\
│       │   ├── java\com\pokesim\
│       │   │   ├── engine\          # Pure Java battle engine (NO Spring dependencies)
│       │   │   │   ├── model\       # BattleFormat, BattleState, PokemonInstance, Move, StatStages, StatusCondition, TurnAction
│       │   │   │   ├── calc\        # StatCalculator, DamageCalculator, TypeChart
│       │   │   │   ├── event\       # BattleEvent sealed interface & 17 event records
│       │   │   │   └── BattleEngine.java
│       │   │   ├── ai\              # AiMoveSelector (Singles, Doubles & forced-switch AI)
│       │   │   ├── catalog\         # PokedexRepository, MoveRepository, JsonCatalogRepository, CatalogService
│       │   │   ├── battle\          # BattleSession, BattleSessionStore, InMemoryBattleSessionStore, BattleService
│       │   │   ├── api\             # CatalogController, BattleController, GlobalExceptionHandler, CorsConfig & DTOs
│       │   │   └── ws\              # WebSocketConfig, BattleWebSocketController (STOMP)
│       │   └── resources\
│       │       ├── application.yml
│       │       └── data\
│       │           ├── pokedex.json # 151 Gen 1 species definitions
│       │           └── moves.json   # 107 move definitions with official metadata
│       └── test\java\com\pokesim\   # JUnit 5 unit & MockMvc integration tests (29 tests)
├── frontend\                        # Next.js 15 (App Router) + TypeScript + Tailwind CSS v4
│   ├── package.json
│   ├── public\sprites\              # 604 cached Gen 5 animated GIFs & static PNGs (#1-#151)
│   └── src\
│       ├── app\
│       │   ├── page.tsx             # Landing: Quick Play (random 6 team + 1v1/2v2 + AI/Person) & Play
│       │   ├── select\page.tsx      # 6-Pokémon Team Builder: 151-Pokémon picker + Format/Mode selector
│       │   └── battle\[id]\page.tsx # Live Battle Arena (side-by-side stage/log + move/switch controls)
│       ├── components\
│       │   ├── arena\               # BattleStage, PokemonSprite, HealthBar (status & stage badges)
│       │   ├── controls\            # BattleMessageBox, BattleLog (modal), MoveGrid, SwitchPanel, ForcedSwitchPanel, RoomShareCard
│       │   └── lobby\               # TeamDock, PokemonPicker, StarterCard, ModeSelector
│       ├── hooks\                   # useBattleSocket, useEventQueue (resolutionId deduplication)
│       ├── lib\                     # api.ts, stompClient.ts, typeColors.ts, eventFormatter.ts, battleLogUtils.ts
│       └── types\                   # Shared TypeScript interfaces matching backend DTOs
└── postman\collections\PokeSim API\ # Postman v3 API contract tests
```

---

## 3. Technology Stack by Feature

| Feature Area | Technology / Tool | Role & Rationale |
| :--- | :--- | :--- |
| **Backend Runtime & Build** | **Java 17+ + Maven 3.9** | Records/sealed interfaces for battle events; configured for `java.version=17` (matches `JAVA_HOME` JDK 17 and runs on JDK 21/25). |
| **Backend Web Framework** | **Spring Boot 3.4.1 (`spring-boot-starter-web`)** | REST APIs for catalog, room creation/joining, and PvE/REST turn fallback. |
| **Real-Time PvP** | **Spring WebSocket + STOMP (`spring-boot-starter-websocket`)** | Bidirectional `/ws` + `/topic/battle/{battleId}` synchronization without polling. |
| **Battle Simulation Engine** | **Pure Java (`engine/` package)** | Zero Spring/Jackson dependencies for fast deterministic JUnit 5 testing and clean reuse. |
| **Frontend Framework** | **Next.js 15 (App Router) + TypeScript** | Routing (`/` landing, `/select` team builder, `/battle/[id]` arena), strict DTO typing, fast client rendering. |
| **UI Styling & Animations** | **Tailwind CSS v4 + Framer Motion** | Responsive side-by-side arena layout, pixel-crisp sprites, attack lunges, hit flashes, smooth HP bar drain, Pokémon-style message box. |
| **Client Battle State** | **React Hooks + Sequential Event Queue (`useEventQueue`)** | Plays backend `BattleEvent[]` sequentially (`560ms` steps) with `resolutionId` deduplication and split current-turn vs. full-history logs. |
| **Testing** | **JUnit 5 + MockMvc (Backend), Vitest (Frontend), Postman v3 (API)** | Automated math, mechanics, controller, and UI formatting verification. |

---

## 4. Persistence Strategy & Scalability Decision

### 3-Tier Hybrid Persistence behind Repository/Store Interfaces
1. **Active Battle Sessions $\rightarrow$ `BattleSessionStore` Interface**
   - **Current:** `InMemoryBattleSessionStore` (`ConcurrentHashMap<String, BattleSession>` + per-battle synchronization lock).
   - **Future Scale:** Swap in `RedisBattleSessionStore` for multi-instance horizontal scaling.
2. **Reference Catalog (Pokémon, Moves) $\rightarrow$ `PokedexRepository` / `MoveRepository` Interfaces**
   - **Current:** `JsonCatalogRepository` loading `pokedex.json` (151 Pokémon) and `moves.json` (107 moves) at startup.
   - **Future Scale:** PostgreSQL + Caffeine caching when expanding across all generations.
3. **Durable Data (Saved Teams, Players, Replays) $\rightarrow$ PostgreSQL + Spring Data JPA + Flyway**
   - Ready to layer on `prod` profile when adding user accounts and match history without modifying `com.pokesim.engine`.

---

## 5. Official Battle Mechanics & Formulas (`Gen 7–9 Standard`)

All math, RNG, and legality rules execute strictly in `backend/src/main/java/com/pokesim/engine/`.

### 5.1 Level & Stat Calculation (Level 50 Standard)
Using competitive baseline **`Level = 50`, `IV = 31`, `EV = 0`, `Nature = 1.0`**:
- **HP:**
  $$\text{HP} = \left\lfloor \frac{(2 \times \text{BaseHP} + \text{IV} + \lfloor \text{EV}/4 \rfloor) \times \text{Level}}{100} \right\rfloor + \text{Level} + 10$$
- **Other Stats (`Atk`, `Def`, `SpA`, `SpD`, `Spe`):**
  $$\text{Stat} = \left\lfloor \frac{(2 \times \text{BaseStat} + \text{IV} + \lfloor \text{EV}/4 \rfloor) \times \text{Level}}{100} \right\rfloor + 5$$

### 5.2 Stat Stages (`-6` to `+6`)
- **Atk, Def, SpA, SpD, Spe** (stage $s \in [-6, +6]$):
  $$\text{Multiplier}(s) = \begin{cases} \frac{2 + s}{2} & \text{if } s \ge 0 \\ \frac{2}{2 - s} & \text{if } s < 0 \end{cases}$$
- **Accuracy & Evasion** (net stage $s = \text{clamp}(\text{Acc}_{\text{atk}} - \text{Eva}_{\text{def}}, -6, +6)$):
  $$\text{AccMultiplier}(s) = \begin{cases} \frac{3 + s}{3} & \text{if } s \ge 0 \\ \frac{3}{3 - s} & \text{if } s < 0 \end{cases}$$
- **Critical Hit Stage Rule:** Critical hits ignore **negative** offensive stat stages (`Atk`/`SpA < 0` treated as `0`) and **positive** defensive stat stages (`Def`/`SpD > 0` treated as `0`).

### 5.3 Turn Order Resolution
1. **Move Priority:** Higher integer priority acts first (e.g., *Quick Attack* `+1`, standard moves `0`).
2. **Effective Speed:**
   $$\text{EffectiveSpe} = \max\left(1, \left\lfloor \text{BaseSpe} \times \text{StageMultiplier}(\text{speStage}) \times (\text{0.5 if Paralyzed else 1.0}) \right\rfloor\right)$$
3. **Speed Tie:** `50%` coin flip (`rng.nextBoolean()`).

### 5.4 Official Damage Formula (`DamageCalculator.java`)
Implements official sequential integer truncation and `pokeRound` (4096-fixed-point rounding where `.5` rounds **down**: `(base * mod4096 + 2047) / 4096`):

1. **Critical Hit Roll:**
   - Stage `0`: `1/24` | Stage `1` (*Slash*, *Razor Leaf*, *Karate Chop*, *Crabhammer*): `1/8` | Stage `2`: `1/2` | Stage `3+`: `100%`.
2. **Base Damage (Integer Division):**
   $$\text{LevelTerm} = \left\lfloor \frac{2 \times \text{Level}}{5} \right\rfloor + 2$$
   $$\text{Damage}_0 = \left\lfloor \frac{\left\lfloor \frac{\text{LevelTerm} \times \text{Power} \times A}{D} \right\rfloor}{50} \right\rfloor + 2$$
   *(Physical uses `Atk`/`Def`; Special uses `SpA`/`SpD`.)*
3. **Doubles Spread Modifier:** If a spread move hits 2+ living targets, $\text{Damage}_{\text{spread}} = \text{pokeRound}(\text{Damage}_0, 3072)$ (`0.75×`).
4. **Critical Multiplier:** If crit, $\text{Damage}_1 = \text{pokeRound}(\text{Damage}, 6144)$ (`1.5×`).
5. **Random Roll (`85`–`100`):** $\text{Damage}_2 = \left\lfloor \frac{\text{Damage}_1 \times \text{Random}(85..100)}{100} \right\rfloor$.
6. **STAB:** If `move.type` matches either attacker type (and not *Struggle*), $\text{Damage}_3 = \text{pokeRound}(\text{Damage}_2, 6144)$ (`1.5×`).
7. **Type Effectiveness (`TypeChart.java`, full 18×18 matrix):**
   - Multiplies by `4` or `2`, or integer-divides by `2` or `4` (`0.0` immediately returns `0` damage).
8. **Burn Modifier:** If attacker has `BURN` and move is `PHYSICAL`, $\text{Damage}_5 = \text{pokeRound}(\text{Damage}_4, 2048)$ (`0.5×`).
9. **Minimum Damage:** $\max(1, \text{Damage}_{\text{final}})$ whenever effectiveness $> 0$.

### 5.5 Status Conditions & Immunities
Only one primary status condition can be active at a time (`NONE` required to inflict a new one):
- **`BURN`:** Deals $\max(1, \lfloor \text{MaxHP} / 16 \rfloor)$ end-of-turn damage; halves physical move damage (`0.5×`). **Fire-types are immune.**
- **`POISON`:** Deals $\max(1, \lfloor \text{MaxHP} / 8 \rfloor)$ end-of-turn damage. **Poison and Steel-types are immune.**
- **`BADLY_POISONED` (*Toxic*):** Deals $\max(1, \lfloor \text{MaxHP} \times N / 16 \rfloor)$ end-of-turn damage, incrementing counter $N$ (`1..15`) each turn. **Poison and Steel-types are immune.**
- **`PARALYSIS`:** Halves effective Speed (`0.5×`) and has a `25%` chance per turn to prevent acting. **Electric-types are immune.**
- **`SLEEP`:** Lasts `1–3` turns; decrements before acting. Wakes up (`STATUS_CURED`) when counter reaches `0` and executes the move normally.
- **`FREEZE`:** Prevents acting; `20%` chance to thaw before acting each turn, and immediately thaws if hit by a `FIRE`-type damaging move. **Ice-types are immune.**

### 5.6 Volatile & Special Move Mechanics
- **Confusion (`confusionTurns` `2–5`):** Checked before acting; `33%` chance to hit self with a `40`-power typeless physical calculation (uses own `Atk`/`Def` stages and Burn modifier).
- **Flinch (`flinchChance`):** Moves like *Rock Slide*, *Bite*, *Headbutt* (`30%`), and *Hyper Fang* (`10%`) flinch a slower target that hasn't moved yet (`ActionPrevented`).
- **Multi-Hit Moves:**
  - `2–5` hits (*Pin Missile*, *Twineedle*): official `35%` (2 hits), `35%` (3 hits), `15%` (4 hits), `15%` (5 hits) distribution.
  - Fixed `2` hits (*Bonemerang*). Each hit rolls crits/random independently and stops immediately if the defender faints.
- **Drain & Recoil & Crash:**
  - *Mega Drain*, *Leech Life*: heal `50%` of damage dealt (`HpHealed`).
  - *Take Down*, *Submission* (`25%`), *Double-Edge* (`33%`): deal recoil (`RecoilDamage`).
  - *High Jump Kick*: deals `50%` MaxHP crash damage if it misses or hits a Ghost-type.
- **Two-Turn Charge, Semi-Invulnerability & Recharge:**
  - *Solar Beam*, *Fly* (`FLYING` state), *Dig* (`DIGGING` state): charge on Turn 1 (deducts PP) and unleash on Turn 2. While `FLYING`, only *Thunder* and *Gust* (`2×` power) hit; while `DIGGING`, only *Earthquake* (`2×` power) hits.
  - *Hyper Beam*: forces a recharge turn on hit (`mustRecharge = true`).
- **Struggle:** If all 4 moves have `0` PP, the Pokémon automatically uses *Struggle* (`50` power typeless physical, `25%` MaxHP recoil).
- **Secondary Stat Chances:** Attacking moves with secondary stat drops (e.g., *Shadow Ball* `20%` SpD `-1`, *Crunch* `20%` Def `-1`, *Psychic* `10%` SpD `-1`) roll their exact PokéAPI percentage chance.

### 5.7 Switching, 6-Pokémon Teams & 2v2 Doubles Rules
- **Turn Phase Order:** All `SwitchPokemon` actions resolve first (sorted by outgoing Pokémon's effective speed), followed by all `UseMove` actions across all active slots sorted by `(priority DESC, effectiveSpeed DESC, random tiebreak)`.
- **Switching Out:** Clears stat stages (`ATK..EVA`), resets Confusion/Flinch/Recharge/Charging/Semi-invulnerability volatiles, and resets `BADLY_POISONED` Toxic counter to `1`.
- **Forced Switch on Faint (`AWAITING_FORCED_SWITCH`):** If an active Pokémon faints while healthy benched Pokémon remain, the battle pauses in `AWAITING_FORCED_SWITCH` until the affected side(s) choose replacement(s) (`applyForcedSwitches`). In PvE, AI replacements are selected automatically.
- **2v2 Doubles Targeting & Spread Damage:**
  - `SINGLE_OPPONENT`: Player targets a specific opposing slot; if that target faints earlier in the turn, the attack redirects automatically to the remaining living opponent.
  - `ALL_OPPONENTS` (*Rock Slide*, *Blizzard*, *Razor Leaf*, *Dazzling Gleam*, *Growl*, *Tail Whip*, etc.) and `ALL_OTHERS` (*Earthquake*): Hit multiple active Pokémon simultaneously, applying the official **`0.75×` spread modifier** (`pokeRound(damage, 3072)`) whenever 2 or more living targets are hit.

---

## 6. API & Real-Time Event Contract

### REST Endpoints (`/api/...`)
- `GET /api/catalog/starters` — Returns the 3 Gen 1 starters (`bulbasaur`, `charmander`, `squirtle`).
- `GET /api/catalog/pokemon` — Returns all **151 Gen 1 Pokémon** with Level 50 stats, types, sprite URLs, and 4 moves each.
- `POST /api/battles` — Create a battle (`mode: "PVE" | "PVP"`, `format: "SINGLES" | "DOUBLES"`, `teamIds` or `starterId`, optional `opponentTeamIds` / `opponentStarterId`). Returns `battleId`, `roomCode` (for PvP), `playerToken`, `side`, and `battleState`.
- `POST /api/battles/join` — Join a PvP room via `{ roomCode, teamIds | starterId }`.
- `GET /api/battles/{battleId}` — Fetch current `BattleStateDTO` (reconnection/refresh support).
- `POST /api/battles/{battleId}/action` — Submit turn actions `{ playerToken, actions?, forcedSwitches?, moveIndex? }` (PvE or REST fallback).

### WebSocket (STOMP) Channels
- **Endpoint:** `/ws` (native WebSocket + SockJS fallback)
- **Client $\rightarrow$ Server:** `/app/battle/{battleId}/action` (`{ playerToken, actions?, forcedSwitches?, moveIndex? }`)
- **Server $\rightarrow$ Clients:** `/topic/battle/{battleId}` (broadcasts `TurnResolutionDTO`: `resolutionId`, `battleId`, `turnNumber`, `events[]`, `battleState`) and `/topic/battle/{battleId}/errors`

### `BattleEvent` Types (For Frontend Animation Queue)
- `TURN_STARTED` `{ turnNumber }`
- `POKEMON_SWITCHED_OUT` `{ actorSide, actorSlot, pokemonName }`
- `POKEMON_SWITCHED_IN` `{ actorSide, actorSlot, teamIndex, pokemonName }`
- `MOVE_USED` `{ actorSide, actorSlot, pokemonName, moveName, moveType }`
- `MOVE_MISSED` `{ actorSide, actorSlot, pokemonName }`
- `ACTION_PREVENTED` `{ actorSide, actorSlot, pokemonName, status, reason }`
- `DAMAGE_DEALT` `{ targetSide, targetSlot, damage, remainingHp, maxHp, effectiveness, critical }`
- `HP_HEALED` `{ targetSide, targetSlot, pokemonName, amount, remainingHp, maxHp, reason }`
- `RECOIL_DAMAGE` `{ targetSide, targetSlot, pokemonName, damage, remainingHp, maxHp, reason }`
- `STAT_CHANGED` `{ targetSide, targetSlot, stat, stagesDelta, newStage }`
- `STATUS_APPLIED` `{ targetSide, targetSlot, status }`
- `STATUS_CURED` `{ targetSide, targetSlot, pokemonName, status }`
- `VOLATILE_APPLIED` `{ targetSide, targetSlot, pokemonName, volatileStatus }`
- `VOLATILE_CURED` `{ targetSide, targetSlot, pokemonName, volatileStatus }`
- `STATUS_DAMAGE` `{ targetSide, targetSlot, status, damage, remainingHp, maxHp }`
- `POKEMON_FAINTED` `{ targetSide, targetSlot, pokemonName }`
- `BATTLE_ENDED` `{ winnerSide, reason }`

### Arena Layout & Battle Log UX
- **Side-by-Side Arena (`battle/[id]/page.tsx`):** On desktop, `BattleStage` + `BattleMessageBox` sit on the left (`lg:col-span-7`) with the **Fight / Switch Pokémon** command panel (`MoveGrid` / `SwitchPanel` / `ForcedSwitchPanel`) on the right (`lg:col-span-5`).
- **Current-Turn Message Box (`BattleMessageBox.tsx`):** Classic Pokémon-style framed dialogue box beneath the battle stage displaying only the current turn's happenings step-by-step, followed by `▶ What will <Pokémon> do?`.
- **Full Logs Modal (`BattleLog.tsx`):** Accessible via the **Full Logs** button in the message box header to inspect complete turn-by-turn history from Turn 1.
