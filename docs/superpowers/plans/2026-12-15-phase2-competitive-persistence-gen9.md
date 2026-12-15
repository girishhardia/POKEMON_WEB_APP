# Phase 2 Implementation Plan: Competitive Depth, Persistence & Gen 1–9 Expansion

**Goal:** Add competitive battle mechanics (Abilities, Held Items, Weather, Terrains, Entry Hazards, EVs/IVs/Natures), durable persistence (Spring Data JPA + Flyway + H2 dev / PostgreSQL prod + optional Redis session store), full Gen 1–9 Pokédex (~1,025 Pokémon), and arena UX polish (type-effectiveness hints, Forfeit, Match History, Playwright E2E).

## Subsystems
1. **Gen 1–9 Catalog & Competitive Assets (`scripts/generate-all-gens.mjs`, `backend/src/main/resources/data/`):**
   - `pokedex.json` (Gen 1–9 `#1..#1025` with `generation`, `abilities`, `hasEvolution`, `sprites`)
   - `moves.json` (~220+ competitive moves including Weather, Terrains, Hazards, Rapid Spin/Defog, Recovery, Knock Off/U-turn/Protect basics)
   - `abilities.json` and `items.json`
2. **Competitive Engine (`com.pokesim.engine`):**
   - `Nature`, `StatSpread` (EVs/IVs), `Weather`, `Terrain`, `SideHazards`, `AbilityId` / `ItemId`
   - Switch-in triggers, hazard damage/clearing, weather/terrain modifiers & end-of-turn ticks, item & ability hooks
3. **Persistence & APIs (`com.pokesim.persistence`, `docker-compose.yml`):**
   - Flyway `V1__init_schema.sql` (`saved_teams`, `battle_history`)
   - H2 (Postgres mode) default dev profile + PostgreSQL/Redis `prod` profile
   - `/api/teams`, `/api/history`, `/api/catalog/abilities`, `/api/catalog/items`, `/api/battles/{id}/forfeit`
4. **Frontend & E2E (`frontend/`):**
   - Generation filter in `PokemonPicker.tsx`
   - Competitive slot customization (Ability, Item, Nature, EVs/IVs) + Saved Teams in `/select`
   - Field conditions HUD (Weather, Terrain, Hazards), effectiveness badges in `MoveGrid`, Forfeit button, and `/history` page
   - Playwright E2E test suite
