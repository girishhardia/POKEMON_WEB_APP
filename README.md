# PokéSim Arena — 1v1 Singles & 2v2 Doubles Battle Simulator

An authoritative **Java 17+ / Spring Boot 3** Pokémon battle engine paired with a **Next.js App Router + TypeScript + Tailwind CSS** web arena supporting **6-Pokémon teams** in both **1v1 Singles** and **2v2 Doubles** across all **151 Gen 1 Kanto Pokémon** (`#001`–`#151`), for **PvE** (vs. AI) and real-time **Room-Code PvP**.

---

## Disclaimer & Attribution (Educational Use Only)

This project was built strictly for **educational and personal portfolio purposes** and is not affiliated with, endorsed by, or associated with **Nintendo**, **Game Freak**, **Creatures Inc.**, or **The Pokémon Company**.  
Pokémon, Pokémon character names, and move names are trademarks of their respective owners. Metadata and sprite URLs are sourced via [PokéAPI](https://pokeapi.co/).

---

## What Is Not Pushed to GitHub

To respect intellectual property and keep the repository lightweight, the following directories are excluded via `.gitignore` and **are not pushed** to GitHub:

1. **`frontend/public/sprites/` (604 sprite files)** — Official Gen 5 animated `.gif` and static `.png` sprites (`#001`–`#151`) are not redistributed in this repository. Use the sync script below to fetch them locally after cloning.
2. **Build & dependency directories** — `backend/target/`, `frontend/node_modules/`, `frontend/.next/`, `frontend/out/`, and `.env*` files.

---

## Project Layout

- `backend/` — Pure Java battle engine (`com.pokesim.engine`), 151-Pokémon JSON catalog, AI controller, REST API, and STOMP WebSocket endpoints.
- `frontend/` — Next.js 15 App Router landing page (`/`), 6-Pokémon team builder (`/select`), and side-by-side battle arena (`/battle/[id]`).
- `scripts/generate-gen1.mjs` — Fetches Gen 1 data from PokéAPI and caches the 604 sprites locally into `frontend/public/sprites/`.
- `postman/` — Postman v3 API contract collection.
- `importtantInfo.md` — Detailed architecture, official Gen 7–9 damage formulas, status/mechanics rules, and API contract.

---

## Running Locally

### 1. Download Local Sprites (`frontend/public/sprites/`)
From the repository root:
```powershell
node scripts/generate-gen1.mjs
```
*(Downloads 604 Gen 5 animated & static sprites for `#001`–`#151` into `frontend/public/sprites/` and keeps `pokedex.json` / `moves.json` in sync.)*

### 2. Start Backend (`http://localhost:8080`)
```powershell
cd backend
mvn spring-boot:run
```
Run backend tests (29 JUnit 5 + MockMvc tests):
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
Run frontend tests & typecheck:
```powershell
cd frontend
npm test
npx tsc --noEmit
```
