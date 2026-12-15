package com.pokesim.battle;

import com.pokesim.api.dto.BattleEventDTO;
import com.pokesim.engine.model.BattleState;
import com.pokesim.engine.model.ForcedSwitchChoice;
import com.pokesim.engine.model.PlayerSide;
import com.pokesim.engine.model.TurnAction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BattleSession {
    private final String battleId;
    private final String roomCode;
    private final BattleMode mode;
    private final String player1Token;
    private String player2Token;
    private final BattleState state;
    private final List<BattleEventDTO> recordedEvents = new ArrayList<>();
    private List<TurnAction> pendingP1Actions;
    private List<TurnAction> pendingP2Actions;
    private List<ForcedSwitchChoice> pendingP1ForcedSwitches;
    private List<ForcedSwitchChoice> pendingP2ForcedSwitches;
    private final Object lock = new Object();

    public BattleSession(
            String battleId,
            String roomCode,
            BattleMode mode,
            String player1Token,
            BattleState state
    ) {
        this.battleId = battleId;
        this.roomCode = roomCode;
        this.mode = mode;
        this.player1Token = player1Token;
        this.state = state;
    }

    public String getBattleId() {
        return battleId;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public BattleMode getMode() {
        return mode;
    }

    public String getPlayer1Token() {
        return player1Token;
    }

    public String getPlayer2Token() {
        return player2Token;
    }

    public void setPlayer2Token(String player2Token) {
        this.player2Token = player2Token;
    }

    public BattleState getState() {
        return state;
    }

    public Object getLock() {
        return lock;
    }

    public Optional<PlayerSide> resolveSide(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        if (token.equals(player1Token)) {
            return Optional.of(PlayerSide.PLAYER_1);
        }
        if (player2Token != null && token.equals(player2Token)) {
            return Optional.of(PlayerSide.PLAYER_2);
        }
        return Optional.empty();
    }

    public List<TurnAction> getPendingActions(PlayerSide side) {
        return side == PlayerSide.PLAYER_1 ? pendingP1Actions : pendingP2Actions;
    }

    public void setPendingActions(PlayerSide side, List<TurnAction> actions) {
        if (side == PlayerSide.PLAYER_1) {
            this.pendingP1Actions = actions;
        } else {
            this.pendingP2Actions = actions;
        }
    }

    public boolean bothActionsReady() {
        return pendingP1Actions != null && pendingP2Actions != null;
    }

    public void clearPendingActions() {
        this.pendingP1Actions = null;
        this.pendingP2Actions = null;
    }

    public List<ForcedSwitchChoice> getPendingForcedSwitches(PlayerSide side) {
        return side == PlayerSide.PLAYER_1 ? pendingP1ForcedSwitches : pendingP2ForcedSwitches;
    }

    public void setPendingForcedSwitches(PlayerSide side, List<ForcedSwitchChoice> choices) {
        if (side == PlayerSide.PLAYER_1) {
            this.pendingP1ForcedSwitches = choices;
        } else {
            this.pendingP2ForcedSwitches = choices;
        }
    }

    public void clearPendingForcedSwitches() {
        this.pendingP1ForcedSwitches = null;
        this.pendingP2ForcedSwitches = null;
    }

    public void addRecordedEvents(List<BattleEventDTO> events) {
        if (events != null && !events.isEmpty()) {
            this.recordedEvents.addAll(events);
        }
    }

    public List<BattleEventDTO> getRecordedEvents() {
        return List.copyOf(recordedEvents);
    }
}
