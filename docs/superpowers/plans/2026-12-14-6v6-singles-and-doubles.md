# 6-Pokémon Teams & 2v2 Doubles Implementation Plan

**Goal:** Expand PokéSim Arena to support 6-Pokémon teams in both `SINGLES` (1v1 active) and `DOUBLES` (2v2 active with target selection, spread damage, switching, and forced switch on faint).

## Architecture
- `BattleFormat` (`SINGLES`, `DOUBLES`), `MoveTargetScope` (`SINGLE_OPPONENT`, `ALL_OPPONENTS`, `ALL_OTHERS`, `SELF`), `TurnAction` (`UseMove`, `SwitchPokemon`), `ForcedSwitchChoice`.
- `BattleState` manages a 1–6 Pokémon `team` and `activeIndices` (`[1]` for Singles, `[2]` for Doubles) per side, plus `AWAITING_FORCED_SWITCH` lifecycle state.
- `BattleEngine` resolves switches first (by speed), then all moves sorted by priority & speed (with Doubles spread `0.75×` modifier via `pokeRound(dmg, 3072)` and single-target KO redirection), end-of-turn status ticks, and forced switch detection.
- `AiMoveSelector`, `BattleService`, DTOs, and Next.js UI (`/`, `/select`, `/battle/[id]`) support 6-Pokémon team selection, Quick Play random 6, Doubles targeting, mid-turn switching, and forced switches.
