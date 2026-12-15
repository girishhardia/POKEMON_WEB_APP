# PokéSim Arena — Gen 1–9 Competitive Pokémon Battle Simulator

An authoritative **Java 17 / Spring Boot 3** Pokémon battle engine paired with a **Next.js 15 App Router + TypeScript + Tailwind CSS** web arena supporting **6-Pokémon teams** in both **1v1 Singles** and **2v2 Doubles** across all **1,025 Gen 1–9 Pokémon** (`#001`–`#1025`), featuring **Abilities, Held Items, EVs/IVs/Natures, Weather, Terrains, Entry Hazards, Saved Squad Presets, and Match History**.

---

## Disclaimer & Attribution (Educational Use Only)

This project was built strictly for **educational and personal portfolio purposes** and is not affiliated with, endorsed by, or associated with **Nintendo**, **Game Freak**, **Creatures Inc.**, or **The Pokémon Company**.  
Pokémon, Pokémon character names, and move names are trademarks of their respective owners. Metadata and sprite URLs are sourced via [PokéAPI](https://pokeapi.co/).

---

## What Is Not Pushed to GitHub

To respect intellectual property and keep the repository lightweight, the following directories are excluded via `.gitignore` and **are not pushed** to GitHub:

1. **`frontend/public/sprites/` (604 sprite files)** — Official Gen 5 animated `.gif` and static `.png` sprites (`#001`–`#151`) are not redistributed in this repository. Use the sync script below to fetch them locally after cloning (Gen 2–9 `#152`–`#1025` resolve directly from PokéAPI CDN URLs).
2. **Build, Playwright & dependency directories** — `backend/target/`, `frontend/node_modules/`, `frontend/.next/`, `frontend/out/`, `frontend/test-results/`, `frontend/playwright-report/`, and `.env*` files.

---

## Project Layout

- `backend/` — Pure Java battle engine (`com.pokesim.engine`), 1,025-Pokémon JSON catalog (`Gen 1–9`), Flyway + JPA persistence (`saved_teams`, `battle_history`), optional Redis session store, AI controller, REST API, and STOMP WebSocket endpoints.
- `frontend/` — Next.js 15 App Router landing page (`/`), competitive Gen 1–9 Team Builder (`/select`), side-by-side battle arena with Field/Hazard HUD & effectiveness hints (`/battle/[id]`), and Match History (`/history`).
- `scripts/generate-all-gens.mjs` — Fetches Gen 1–9 Pokédex data (`#1`–`#1025`), `223` moves, `37` competitive abilities, and `14` held items from PokéAPI (`scripts/generate-gen1.mjs` also downloads the 604 local Gen 1 sprites).
- `docker-compose.yml` — PostgreSQL 16 + Redis 7 services for running with the Spring `prod` profile.
- `postman/` — Postman v3 API contract collection.
- `importtantInfo.md` — Living architecture, official Gen 7–9 damage/speed/field formulas, and API contract.

---

## Running Locally

### 1. Download Local Gen 1 Sprites (`frontend/public/sprites/`) *(Optional)*
From the repository root:
```powershell
node scripts/generate-gen1.mjs
```
*(Downloads the 604 Gen 1 sprites into `frontend/public/sprites/`. To regenerate `pokedex.json`, `moves.json`, `abilities.json`, and `items.json` for all Gen 1–9 Pokémon, run `node scripts/generate-all-gens.mjs`.)*

### 2. Start Backend (`http://localhost:8080`)
Uses zero-config H2 (PostgreSQL compatibility mode) + Flyway automatically in `dev` mode:
```powershell
cd backend
mvn spring-boot:run
```
Or start PostgreSQL 16 + Redis 7 via Docker and run with `--spring.profiles.active=prod`:
```powershell
docker compose up -d
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=prod"
```
Run backend tests (**40 JUnit 5 + MockMvc integration tests**):
```powershell
cd backend
mvn test
```

### 3. Start Frontend (`http://localhost:3000`)
```powershell
cd frontend
npm install
npm run dev
```
Run frontend tests, TypeScript check & production build (**7 Vitest unit tests**):
```powershell
cd frontend
npm test
npx tsc --noEmit
npm run build
```

### 4. Play Over LAN Wi-Fi (Phone / Second Laptop)
Start both servers bound to `0.0.0.0` (`scripts/start-lan.ps1` prints your shareable `http://<YOUR_LAN_IP>:3000` URL automatically):
```powershell
powershell -ExecutionPolicy Bypass -File scripts/start-lan.ps1
```
Or manually:
- **Backend:** `cd backend; mvn spring-boot:run` *(binds to `0.0.0.0:8080`, accepts private LAN CORS & WebSocket origins, exposes `GET /api/network/lan-info`)*
- **Frontend:** `cd frontend; npm run dev:lan` *(runs `next dev -H 0.0.0.0 -p 3000`; client requests automatically target `window.location.hostname:8080`)*
- If Windows Firewall blocks incoming LAN connections on first run, allow TCP ports `3000` and `8080` on your Private Wi-Fi profile:
```powershell
New-NetFirewallRule -DisplayName "PokeSim LAN" -Direction Inbound -Protocol TCP -LocalPort 3000,8080 -Action Allow -Profile Private
```

### 5. Run Playwright End-to-End Tests
With backend (`127.0.0.1:8080`) and frontend (`127.0.0.1:3000`) running:
```powershell
cd frontend
npx playwright test
```
