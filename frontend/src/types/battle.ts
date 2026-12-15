export type PokemonType =
  | "NORMAL"
  | "FIRE"
  | "WATER"
  | "ELECTRIC"
  | "GRASS"
  | "ICE"
  | "FIGHTING"
  | "POISON"
  | "GROUND"
  | "FLYING"
  | "PSYCHIC"
  | "BUG"
  | "ROCK"
  | "GHOST"
  | "DRAGON"
  | "DARK"
  | "STEEL"
  | "FAIRY";

export type MoveCategory = "PHYSICAL" | "SPECIAL" | "STATUS";
export type MoveTargetScope =
  | "SINGLE_OPPONENT"
  | "ALL_OPPONENTS"
  | "ALL_OTHERS"
  | "SELF"
  | "OPPONENT_SIDE"
  | "FIELD";
export type StatusCondition =
  | "NONE"
  | "BURN"
  | "POISON"
  | "BADLY_POISONED"
  | "PARALYSIS"
  | "SLEEP"
  | "FREEZE";
export type StatType = "HP" | "ATK" | "DEF" | "SPA" | "SPD" | "SPE" | "ACCURACY" | "EVASION";
export type PlayerSide = "PLAYER_1" | "PLAYER_2";
export type BattleMode = "PVE" | "PVP";
export type BattleFormat = "SINGLES" | "DOUBLES";
export type BattleStatus =
  | "WAITING_FOR_OPPONENT"
  | "IN_PROGRESS"
  | "AWAITING_FORCED_SWITCH"
  | "FINISHED";

export type Weather = "NONE" | "SUN" | "RAIN" | "SANDSTORM" | "SNOW";
export type Terrain = "NONE" | "ELECTRIC" | "GRASSY" | "PSYCHIC" | "MISTY";
export type HazardType = "STEALTH_ROCK" | "SPIKES" | "TOXIC_SPIKES" | "STICKY_WEB";

export interface SideHazardsDTO {
  stealthRock: boolean;
  spikesLayers: number;
  toxicSpikesLayers: number;
  stickyWeb: boolean;
}

export interface StatBlock {
  hp: number;
  atk: number;
  def: number;
  spa: number;
  spd: number;
  spe: number;
}

export interface SpriteSet {
  frontAnimated: string;
  backAnimated: string;
  frontStatic: string;
  backStatic: string;
}

export interface CatalogMove {
  id: string;
  name: string;
  type: PokemonType;
  category: MoveCategory;
  power: number;
  accuracy: number | null;
  maxPp: number;
  priority: number;
  targetScope?: MoveTargetScope;
  description: string;
}

export interface StarterCatalogItem {
  id: string;
  dexNumber: number;
  name: string;
  generation?: number;
  types: PokemonType[];
  baseStats: StatBlock;
  level50Stats: StatBlock;
  abilities?: string[];
  hasEvolution?: boolean;
  sprites: SpriteSet;
  moves: CatalogMove[];
}

export interface AbilityCatalogItem {
  id: string;
  name: string;
  description: string;
}

export interface ItemCatalogItem {
  id: string;
  name: string;
  description: string;
  consumable: boolean;
}

export interface PokemonConfigDTO {
  speciesId: string;
  abilityId?: string | null;
  itemId?: string | null;
  nature?: string | null;
  ivs?: StatBlock | null;
  evs?: StatBlock | null;
}

export interface TeamPresetDTO {
  id: string;
  name: string;
  format: BattleFormat;
  slots: PokemonConfigDTO[];
  createdAt: string;
  updatedAt: string;
}

export interface TeamMemberSummaryDTO {
  speciesId: string;
  name: string;
  remainingHp: number;
  maxHp: number;
  fainted: boolean;
  abilityId?: string | null;
  itemId?: string | null;
  nature?: string | null;
}

export interface BattleHistorySummaryDTO {
  battleId: string;
  mode: BattleMode;
  format: BattleFormat;
  winnerSide: PlayerSide | null;
  reason: string | null;
  turnsPlayed: number;
  p1Team: TeamMemberSummaryDTO[];
  p2Team: TeamMemberSummaryDTO[];
  completedAt: string;
}

export interface BattleHistoryDetailDTO extends BattleHistorySummaryDTO {
  events: BattleEventDTO[];
}

export interface MoveSlotDTO {
  id: string;
  name: string;
  type: PokemonType;
  category: MoveCategory;
  power: number;
  accuracy: number | null;
  currentPp: number;
  maxPp: number;
  priority: number;
  targetScope: MoveTargetScope;
  description: string;
}

export interface PokemonStateDTO {
  teamIndex: number;
  speciesId: string;
  name: string;
  level: number;
  types: PokemonType[];
  currentHp: number;
  maxHp: number;
  fainted: boolean;
  status: StatusCondition;
  confused?: boolean;
  mustRecharge?: boolean;
  chargingMoveIndex?: number | null;
  abilityId?: string | null;
  itemId?: string | null;
  itemConsumed?: boolean;
  nature?: string | null;
  stages: Partial<Record<StatType, number>>;
  sprites: SpriteSet;
  moves: MoveSlotDTO[];
}

export interface BattleStateDTO {
  battleId: string;
  roomCode: string | null;
  mode: BattleMode;
  format: BattleFormat;
  status: BattleStatus;
  turnNumber: number;
  winner: PlayerSide | null;
  p1Ready: boolean;
  p2Ready: boolean;
  p1NeedsSwitch: boolean;
  p2NeedsSwitch: boolean;
  weather?: Weather;
  weatherTurns?: number;
  terrain?: Terrain;
  terrainTurns?: number;
  p1Hazards?: SideHazardsDTO;
  p2Hazards?: SideHazardsDTO;
  p1ActiveIndices: (number | null)[];
  p2ActiveIndices: (number | null)[];
  p1Team: PokemonStateDTO[];
  p2Team: PokemonStateDTO[];
  player1: PokemonStateDTO | null;
  player2: PokemonStateDTO | null;
}

export interface BattleResponseDTO {
  battleId: string;
  roomCode: string | null;
  mode: BattleMode;
  side: PlayerSide;
  playerToken: string;
  battleState: BattleStateDTO;
  initialEvents?: BattleEventDTO[];
}

export interface ActionInputDTO {
  type: "MOVE" | "SWITCH";
  activeSlot: number;
  moveIndex?: number;
  targetSide?: PlayerSide;
  targetSlot?: number;
  teamIndex?: number;
}

export interface ForcedSwitchInputDTO {
  activeSlot: number;
  teamIndex: number;
}

export type BattleEventType =
  | "TURN_STARTED"
  | "POKEMON_SWITCHED_OUT"
  | "POKEMON_SWITCHED_IN"
  | "MOVE_USED"
  | "MOVE_MISSED"
  | "ACTION_PREVENTED"
  | "DAMAGE_DEALT"
  | "HP_HEALED"
  | "RECOIL_DAMAGE"
  | "STAT_CHANGED"
  | "STATUS_APPLIED"
  | "STATUS_CURED"
  | "VOLATILE_APPLIED"
  | "VOLATILE_CURED"
  | "STATUS_DAMAGE"
  | "POKEMON_FAINTED"
  | "BATTLE_ENDED"
  | "WEATHER_CHANGED"
  | "TERRAIN_CHANGED"
  | "HAZARD_CHANGED"
  | "ABILITY_TRIGGERED"
  | "ITEM_TRIGGERED";

export interface BattleEventDTO {
  type: BattleEventType;
  turnNumber?: number;
  actorSide?: PlayerSide;
  actorSlot?: number;
  targetSide?: PlayerSide;
  targetSlot?: number;
  teamIndex?: number;
  pokemonName?: string;
  moveName?: string;
  moveType?: PokemonType;
  damage?: number;
  amount?: number;
  remainingHp?: number;
  maxHp?: number;
  effectiveness?: number;
  critical?: boolean;
  stat?: StatType;
  stagesDelta?: number;
  newStage?: number;
  status?: StatusCondition;
  volatileStatus?: string;
  winnerSide?: PlayerSide;
  reason?: string;
  weather?: Weather;
  terrain?: Terrain;
  hazard?: HazardType;
  layers?: number;
  added?: boolean;
  abilityName?: string;
  itemName?: string;
  detail?: string;
}

export interface TurnResolutionDTO {
  resolutionId?: string;
  battleId: string;
  turnNumber: number;
  events: BattleEventDTO[];
  battleState: BattleStateDTO;
}

export interface SubmitActionResultDTO {
  resolved: boolean;
  waitingForOpponent: boolean;
  battleState: BattleStateDTO;
  resolution: TurnResolutionDTO | null;
}
