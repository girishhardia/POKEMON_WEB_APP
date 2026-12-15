package com.pokesim.engine.model;

import java.util.ArrayList;
import java.util.List;

public class BattleState {
    private final String battleId;
    private final BattleFormat format;
    private final List<PokemonInstance> player1Team;
    private List<PokemonInstance> player2Team;
    private final Integer[] p1ActiveIndices;
    private Integer[] p2ActiveIndices;
    private BattleStatus status;
    private int turnNumber;
    private PlayerSide winner;
    private Weather weather = Weather.NONE;
    private int weatherTurns;
    private Terrain terrain = Terrain.NONE;
    private int terrainTurns;
    private final SideHazards p1Hazards = new SideHazards();
    private final SideHazards p2Hazards = new SideHazards();

    public BattleState(String battleId, PokemonInstance player1Pokemon, PokemonInstance player2Pokemon) {
        this(
                battleId,
                BattleFormat.SINGLES,
                List.of(player1Pokemon),
                player2Pokemon == null ? List.of() : List.of(player2Pokemon)
        );
    }

    public BattleState(
            String battleId,
            BattleFormat format,
            List<PokemonInstance> player1Team,
            List<PokemonInstance> player2Team
    ) {
        if (player1Team == null || player1Team.isEmpty()) {
            throw new IllegalArgumentException("Player 1 must have at least 1 Pokémon");
        }
        this.battleId = battleId;
        this.format = format == null ? BattleFormat.SINGLES : format;
        this.player1Team = new ArrayList<>(player1Team);
        this.player2Team = player2Team == null ? new ArrayList<>() : new ArrayList<>(player2Team);
        this.p1ActiveIndices = initializeActiveIndices(this.format, this.player1Team);
        this.p2ActiveIndices = this.player2Team.isEmpty()
                ? new Integer[this.format.activeSlots()]
                : initializeActiveIndices(this.format, this.player2Team);
        this.status = BattleStatus.WAITING_FOR_OPPONENT;
        this.turnNumber = 0;
    }

    private static Integer[] initializeActiveIndices(BattleFormat format, List<PokemonInstance> team) {
        int slots = format.activeSlots();
        Integer[] indices = new Integer[slots];
        for (int s = 0; s < slots; s++) {
            indices[s] = s < team.size() ? s : null;
        }
        return indices;
    }

    public String getBattleId() {
        return battleId;
    }

    public BattleFormat getFormat() {
        return format;
    }

    public List<PokemonInstance> getTeam(PlayerSide side) {
        return side == PlayerSide.PLAYER_1 ? List.copyOf(player1Team) : List.copyOf(player2Team);
    }

    public void setPlayer2Team(List<PokemonInstance> team) {
        if (team == null || team.isEmpty()) {
            throw new IllegalArgumentException("Player 2 must have at least 1 Pokémon");
        }
        this.player2Team = new ArrayList<>(team);
        this.p2ActiveIndices = initializeActiveIndices(this.format, this.player2Team);
    }

    public Integer[] getActiveIndices(PlayerSide side) {
        return side == PlayerSide.PLAYER_1 ? p1ActiveIndices : p2ActiveIndices;
    }

    public PokemonInstance getActivePokemon(PlayerSide side, int activeSlot) {
        Integer[] indices = getActiveIndices(side);
        if (activeSlot < 0 || activeSlot >= indices.length) {
            return null;
        }
        Integer idx = indices[activeSlot];
        if (idx == null) {
            return null;
        }
        List<PokemonInstance> team = side == PlayerSide.PLAYER_1 ? player1Team : player2Team;
        return idx >= 0 && idx < team.size() ? team.get(idx) : null;
    }

    public Integer getActiveTeamIndex(PlayerSide side, int activeSlot) {
        Integer[] indices = getActiveIndices(side);
        if (activeSlot < 0 || activeSlot >= indices.length) {
            return null;
        }
        return indices[activeSlot];
    }

    public void setActiveTeamIndex(PlayerSide side, int activeSlot, Integer teamIndex) {
        Integer[] indices = getActiveIndices(side);
        if (activeSlot < 0 || activeSlot >= indices.length) {
            throw new IllegalArgumentException("Invalid active slot: " + activeSlot);
        }
        indices[activeSlot] = teamIndex;
    }

    public List<Integer> getLivingActiveSlots(PlayerSide side) {
        Integer[] indices = getActiveIndices(side);
        List<Integer> living = new ArrayList<>();
        for (int s = 0; s < indices.length; s++) {
            PokemonInstance mon = getActivePokemon(side, s);
            if (mon != null && !mon.isFainted()) {
                living.add(s);
            }
        }
        return living;
    }

    public List<Integer> getAvailableBenchIndices(PlayerSide side) {
        List<PokemonInstance> team = side == PlayerSide.PLAYER_1 ? player1Team : player2Team;
        Integer[] active = getActiveIndices(side);
        List<Integer> bench = new ArrayList<>();
        for (int i = 0; i < team.size(); i++) {
            if (team.get(i).isFainted()) {
                continue;
            }
            boolean isActive = false;
            for (Integer idx : active) {
                if (idx != null && idx == i) {
                    isActive = true;
                    break;
                }
            }
            if (!isActive) {
                bench.add(i);
            }
        }
        return bench;
    }

    public boolean hasHealthyPokemon(PlayerSide side) {
        List<PokemonInstance> team = side == PlayerSide.PLAYER_1 ? player1Team : player2Team;
        return team.stream().anyMatch(mon -> !mon.isFainted());
    }

    public boolean needsForcedSwitch(PlayerSide side) {
        List<Integer> bench = getAvailableBenchIndices(side);
        if (bench.isEmpty()) {
            return false;
        }
        Integer[] active = getActiveIndices(side);
        for (int s = 0; s < active.length; s++) {
            PokemonInstance mon = getActivePokemon(side, s);
            if (mon == null || mon.isFainted()) {
                return true;
            }
        }
        return false;
    }

    public List<Integer> getEmptyOrFaintedSlots(PlayerSide side) {
        Integer[] active = getActiveIndices(side);
        List<Integer> empty = new ArrayList<>();
        for (int s = 0; s < active.length; s++) {
            PokemonInstance mon = getActivePokemon(side, s);
            if (mon == null || mon.isFainted()) {
                empty.add(s);
            }
        }
        return empty;
    }

    public PokemonInstance getPlayer1Pokemon() {
        return getActivePokemon(PlayerSide.PLAYER_1, 0);
    }

    public PokemonInstance getPlayer2Pokemon() {
        return getActivePokemon(PlayerSide.PLAYER_2, 0);
    }

    public void setPlayer2Pokemon(PokemonInstance player2Pokemon) {
        setPlayer2Team(List.of(player2Pokemon));
    }

    public PokemonInstance getPokemon(PlayerSide side) {
        return getActivePokemon(side, 0);
    }

    public BattleStatus getStatus() {
        return status;
    }

    public void setStatus(BattleStatus status) {
        this.status = status;
    }

    public int getTurnNumber() {
        return turnNumber;
    }

    public int incrementTurnNumber() {
        return ++this.turnNumber;
    }

    public PlayerSide getWinner() {
        return winner;
    }

    public void setWinner(PlayerSide winner) {
        this.winner = winner;
    }

    public Weather getWeather() {
        return weather;
    }

    public int getWeatherTurns() {
        return weatherTurns;
    }

    public void setWeather(Weather weather, int turns) {
        this.weather = weather == null ? Weather.NONE : weather;
        this.weatherTurns = this.weather == Weather.NONE ? 0 : Math.max(0, turns);
    }

    public boolean decrementWeather() {
        if (weather == Weather.NONE) {
            return false;
        }
        if (weatherTurns > 0) {
            weatherTurns--;
            if (weatherTurns == 0) {
                weather = Weather.NONE;
                return true;
            }
        }
        return false;
    }

    public Terrain getTerrain() {
        return terrain;
    }

    public int getTerrainTurns() {
        return terrainTurns;
    }

    public void setTerrain(Terrain terrain, int turns) {
        this.terrain = terrain == null ? Terrain.NONE : terrain;
        this.terrainTurns = this.terrain == Terrain.NONE ? 0 : Math.max(0, turns);
    }

    public boolean decrementTerrain() {
        if (terrain == Terrain.NONE) {
            return false;
        }
        if (terrainTurns > 0) {
            terrainTurns--;
            if (terrainTurns == 0) {
                terrain = Terrain.NONE;
                return true;
            }
        }
        return false;
    }

    public SideHazards getHazards(PlayerSide side) {
        return side == PlayerSide.PLAYER_1 ? p1Hazards : p2Hazards;
    }
}
