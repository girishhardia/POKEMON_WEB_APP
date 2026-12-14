# Pokémon Battle Simulation MVP Implementation Plan

> **For agentic workers:** Follow TDD (write failing test first, verify failure, implement minimal code, verify pass) for all engine, service, and API behavior.

**Goal:** Build a playable 1v1 Pokémon battle simulator MVP (PvE vs. AI and Room-Code PvP) for the Gen 1 starters (Bulbasaur, Charmander, Squirtle) with a pure Java 17+ / Spring Boot 3 backend and a Next.js App Router + TypeScript + Tailwind CSS frontend.

**Architecture:** A pure Java `com.pokesim.engine` package owns deterministic battle math, stat stages, type effectiveness, RNG injection (`RandomGenerator`), and `BattleEvent` emission without Spring dependencies. Spring Boot 3 exposes REST + STOMP WebSocket APIs backed by a `BattleSessionStore` (`ConcurrentHashMap` with per-battle locks) and JSON `CatalogService`, while Next.js plays returned `BattleEvent[]` sequentially in an animated battle arena.

**Tech Stack:** Java 17 (`jdk-17` on `JAVA_HOME`, compatible with JDK 21/25), Maven 3.9, Spring Boot 3.4.1 (Web, WebSocket/STOMP, Validation, JUnit 5), Next.js 15+ (App Router), TypeScript, Tailwind CSS, Framer Motion, Vitest, `@stomp/stompjs`.

**Spec:** [importtantInfo.md](../../importtantInfo.md)

## Global Constraints
- Authoritative server rule: all RNG, damage math, legality checks, and state transitions live strictly in `backend/src/main/java/com/pokesim/engine`.
- Pure engine: `com.pokesim.engine` has zero Spring dependencies.
- MVP roster: Bulbasaur (`#001`), Charmander (`#004`), Squirtle (`#007`) at Level 50 (`IV = 31`, `EV = 0`, neutral nature `1.0`).
- Interfaces for scalability: `BattleSessionStore`, `PokedexRepository`, `MoveRepository`.

## Review Focus
1. **Illegal / out-of-turn action submission:** Submitting a move when battle is `WAITING_FOR_OPPONENT` or `FINISHED`, with wrong `playerToken`, or with `moveIndex` out of range / `0` PP must return an error without mutating state.
2. **Double-submit in the same PvP turn:** If Player 1 submits twice before Player 2 submits, the second submission must not overwrite or resolve early; once both submit, turn resolves atomically under per-battle lock.
3. **Fainted Pokémon mid-turn:** If the faster Pokémon faints the slower Pokémon, the slower Pokémon must NOT execute its move; `POKEMON_FAINTED` and `BATTLE_ENDED` emit immediately and end-of-turn status ticks do not run on fainted Pokémon.
4. **Status immunity & overwrite rules:** Fire-types cannot be `BURN`ed; Poison-types cannot be `POISON`ed; an already-statused Pokémon cannot receive a second primary status.
5. **Critical hit stat stage rule & minimum damage:** Critical hits ignore attacker negative offensive stages and defender positive defensive stages; damaging hits always deal at least `1` HP unless type effectiveness is `0.0`.

---

### Task 1: Backend Maven Scaffold & Catalog Data
**Files:**
- Create: `.gitignore`, `backend/pom.xml`, `backend/src/main/resources/application.yml`
- Create: `backend/src/main/resources/data/pokedex.json`, `backend/src/main/resources/data/moves.json`
- Test: `backend/src/test/java/com/pokesim/SmokeTest.java`

### Task 2: Pure Java Battle Engine (`com.pokesim.engine`) via TDD
**Files:**
- `model/`: `PokemonType`, `MoveCategory`, `StatusCondition`, `StatType`, `StatBlock`, `Move`, `PokemonSpecies`, `PokemonInstance`, `TurnAction`, `PlayerSide`, `BattleState`, `BattleStatus`
- `calc/`: `TypeChart`, `StatCalculator`, `DamageCalculator` (with injectable `RandomGenerator`)
- `event/`: `BattleEvent` (sealed interface + typed records matching spec)
- `BattleEngine.java`
- Tests: `StatCalculatorTest`, `TypeChartTest`, `DamageCalculatorTest`, `BattleEngineTest`

### Task 3: Catalog, AI, Session Store, REST & STOMP WebSocket API
**Files:**
- `catalog/`: `PokedexRepository`, `MoveRepository`, `JsonCatalogLoader`, `CatalogService`
- `ai/`: `AiMoveSelector`
- `battle/`: `BattleSession`, `BattleSessionStore`, `InMemoryBattleSessionStore`, `TurnCoordinator`, `BattleService`
- `api/`: DTOs + `CatalogController`, `BattleController`, `GlobalExceptionHandler`
- `ws/`: `WebSocketConfig`, `BattleWebSocketController`
- Tests: `CatalogServiceTest`, `AiMoveSelectorTest`, `BattleControllerTest`, `BattleFlowIntegrationTest`

### Task 4: Next.js Frontend, Local Sprite Cache & Battle Arena
**Files:**
- `frontend/`: Next.js App Router + TypeScript + Tailwind CSS + Framer Motion + `@stomp/stompjs`
- `frontend/public/sprites/`: cached Gen 5 animated & static sprites for Bulbasaur, Charmander, Squirtle (front + back)
- `src/types/battle.ts`, `src/lib/api.ts`, `src/lib/stompClient.ts`, `src/lib/typeColors.ts`
- `src/hooks/useEventQueue.ts`, `src/hooks/useBattleSocket.ts`
- `src/components/lobby/`, `src/components/arena/`, `src/components/controls/`
- `src/app/page.tsx`, `src/app/battle/[id]/page.tsx`
- Tests: Vitest unit tests for event queue & UI helpers

### Task 5: End-to-End Verification & Postman Collection
**Files:**
- `postman/`: Postman collection + tests for catalog, PvE battle, PvP room create/join/turn, invalid actions
- Run full backend (`mvn test`), frontend (`npm test`, `npm run build`), Postman/API verification, and browser verification with Chrome DevTools / Playwright.
