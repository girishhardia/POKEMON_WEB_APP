package com.pokesim.battle;

import com.pokesim.ai.AiMoveSelector;
import com.pokesim.api.dto.*;
import com.pokesim.catalog.CatalogService;
import com.pokesim.engine.BattleEngine;
import com.pokesim.engine.event.BattleEvent;
import com.pokesim.engine.model.*;
import com.pokesim.persistence.BattleHistoryService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.*;

@Service
public class BattleService {

    private static final String ROOM_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final BattleSessionStore sessionStore;
    private final CatalogService catalogService;
    private final AiMoveSelector aiMoveSelector;
    private final BattleDtoMapper mapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final BattleHistoryService historyService;
    private final BattleEngine battleEngine = new BattleEngine();
    private final SecureRandom random = new SecureRandom();

    public BattleService(
            BattleSessionStore sessionStore,
            CatalogService catalogService,
            AiMoveSelector aiMoveSelector,
            BattleDtoMapper mapper,
            SimpMessagingTemplate messagingTemplate,
            BattleHistoryService historyService
    ) {
        this.sessionStore = sessionStore;
        this.catalogService = catalogService;
        this.aiMoveSelector = aiMoveSelector;
        this.mapper = mapper;
        this.messagingTemplate = messagingTemplate;
        this.historyService = historyService;
    }

    public BattleResponseDTO createBattle(CreateBattleRequest request) {
        BattleFormat format = request.format() == null ? BattleFormat.SINGLES : request.format();
        List<PokemonConfigDTO> p1Configs = resolveTeamConfigs(request.starterId(), request.teamIds(), request.teamConfigs());
        validateTeamSize(format, p1Configs);
        List<PokemonInstance> p1Team = p1Configs.stream()
                .map(catalogService::createLevel50Instance)
                .toList();

        String battleId = UUID.randomUUID().toString().substring(0, 8);
        String p1Token = UUID.randomUUID().toString();

        BattleSession session;
        List<BattleEventDTO> initialEventDTOs = List.of();
        if (request.mode() == BattleMode.PVE) {
            List<PokemonConfigDTO> p2Configs = resolveOpponentConfigs(
                    p1Configs,
                    request.opponentStarterId(),
                    request.opponentTeamIds(),
                    request.opponentTeamConfigs(),
                    format
            );
            List<PokemonInstance> p2Team = p2Configs.stream()
                    .map(catalogService::createLevel50Instance)
                    .toList();
            BattleState state = new BattleState(battleId, format, p1Team, p2Team);
            state.setStatus(BattleStatus.IN_PROGRESS);
            session = new BattleSession(battleId, null, BattleMode.PVE, p1Token, state);
            List<BattleEvent> startEvents = battleEngine.triggerBattleStartAbilities(state);
            initialEventDTOs = startEvents.stream().map(mapper::toEventDTO).toList();
            session.addRecordedEvents(initialEventDTOs);
        } else {
            String roomCode = generateUniqueRoomCode();
            BattleState state = new BattleState(battleId, format, p1Team, List.of());
            state.setStatus(BattleStatus.WAITING_FOR_OPPONENT);
            session = new BattleSession(battleId, roomCode, BattleMode.PVP, p1Token, state);
        }

        sessionStore.save(session);
        BattleStateDTO stateDTO = mapper.toBattleStateDTO(session);
        return new BattleResponseDTO(
                session.getBattleId(),
                session.getRoomCode(),
                session.getMode(),
                PlayerSide.PLAYER_1,
                p1Token,
                stateDTO,
                initialEventDTOs
        );
    }

    public BattleResponseDTO joinBattle(JoinBattleRequest request) {
        BattleSession session = sessionStore.findByRoomCode(request.roomCode())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + request.roomCode()));

        synchronized (session.getLock()) {
            if (session.getMode() != BattleMode.PVP) {
                throw new ConflictActionException("Battle is not a PvP room");
            }
            if (session.getState().getStatus() != BattleStatus.WAITING_FOR_OPPONENT) {
                throw new ConflictActionException("Room is already full or finished");
            }

            List<PokemonConfigDTO> p2Configs = resolveTeamConfigs(request.starterId(), request.teamIds(), request.teamConfigs());
            validateTeamSize(session.getState().getFormat(), p2Configs);
            List<PokemonInstance> p2Team = p2Configs.stream()
                    .map(catalogService::createLevel50Instance)
                    .toList();

            String p2Token = UUID.randomUUID().toString();
            session.setPlayer2Token(p2Token);
            session.getState().setPlayer2Team(p2Team);
            session.getState().setStatus(BattleStatus.IN_PROGRESS);

            List<BattleEvent> startEvents = battleEngine.triggerBattleStartAbilities(session.getState());
            List<BattleEventDTO> initialEventDTOs = startEvents.stream().map(mapper::toEventDTO).toList();
            session.addRecordedEvents(initialEventDTOs);

            BattleStateDTO stateDTO = mapper.toBattleStateDTO(session);
            broadcastTopic(session.getBattleId(), new TurnResolutionDTO(
                    session.getBattleId(),
                    session.getState().getTurnNumber(),
                    initialEventDTOs,
                    stateDTO
            ));

            return new BattleResponseDTO(
                    session.getBattleId(),
                    session.getRoomCode(),
                    session.getMode(),
                    PlayerSide.PLAYER_2,
                    p2Token,
                    stateDTO,
                    initialEventDTOs
            );
        }
    }

    public BattleStateDTO getBattleState(String battleId) {
        BattleSession session = sessionStore.findById(battleId)
                .orElseThrow(() -> new ResourceNotFoundException("Battle not found: " + battleId));
        synchronized (session.getLock()) {
            return mapper.toBattleStateDTO(session);
        }
    }

    public SubmitActionResultDTO forfeitBattle(String battleId, ForfeitRequest request) {
        BattleSession session = sessionStore.findById(battleId)
                .orElseThrow(() -> new ResourceNotFoundException("Battle not found: " + battleId));

        synchronized (session.getLock()) {
            PlayerSide side = session.resolveSide(request.playerToken())
                    .orElseThrow(() -> new ForbiddenActionException("Invalid player token for this battle"));
            BattleState state = session.getState();
            if (state.getStatus() == BattleStatus.FINISHED) {
                throw new ConflictActionException("Battle is already finished");
            }
            PlayerSide winner = side.opposite();
            String reason = (side == PlayerSide.PLAYER_1 ? "Player 1" : "Player 2") + " forfeited!";
            state.setStatus(BattleStatus.FINISHED);
            state.setWinner(winner);
            List<BattleEvent> events = List.of(new BattleEvent.BattleEnded(winner, reason));
            TurnResolutionDTO resolution = toResolutionDTO(session, events);
            broadcastTopic(battleId, resolution);
            return new SubmitActionResultDTO(true, false, resolution.battleState(), resolution);
        }
    }

    public SubmitActionResultDTO submitAction(String battleId, SubmitActionRequest request) {
        BattleSession session = sessionStore.findById(battleId)
                .orElseThrow(() -> new ResourceNotFoundException("Battle not found: " + battleId));

        synchronized (session.getLock()) {
            PlayerSide side = session.resolveSide(request.playerToken())
                    .orElseThrow(() -> new ForbiddenActionException("Invalid player token for this battle"));

            BattleState state = session.getState();
            if (state.getStatus() == BattleStatus.AWAITING_FORCED_SWITCH) {
                return handleForcedSwitchSubmission(session, side, request);
            }
            if (state.getStatus() != BattleStatus.IN_PROGRESS) {
                throw new ConflictActionException("Battle is not active (status: " + state.getStatus() + ")");
            }

            List<TurnAction> sideActions = parseTurnActions(state, side, request);

            if (session.getMode() == BattleMode.PVE) {
                List<TurnAction> aiActions = aiMoveSelector.selectActions(state, PlayerSide.PLAYER_2);
                List<BattleEvent> events = new ArrayList<>(battleEngine.resolveTurn(state, sideActions, aiActions));
                if (state.getStatus() == BattleStatus.AWAITING_FORCED_SWITCH
                        && !state.needsForcedSwitch(PlayerSide.PLAYER_1)
                        && state.needsForcedSwitch(PlayerSide.PLAYER_2)) {
                    List<ForcedSwitchChoice> aiForced = aiMoveSelector.selectForcedSwitches(state, PlayerSide.PLAYER_2);
                    events.addAll(battleEngine.applyForcedSwitches(state, List.of(), aiForced));
                }
                TurnResolutionDTO resolution = toResolutionDTO(session, events);
                broadcastTopic(battleId, resolution);
                return new SubmitActionResultDTO(true, false, resolution.battleState(), resolution);
            }

            if (session.getPendingActions(side) != null) {
                throw new ConflictActionException("Actions already locked in for this turn");
            }
            session.setPendingActions(side, sideActions);

            if (!session.bothActionsReady()) {
                BattleStateDTO stateDTO = mapper.toBattleStateDTO(session);
                broadcastTopic(battleId, new TurnResolutionDTO(battleId, state.getTurnNumber(), List.of(), stateDTO));
                return new SubmitActionResultDTO(false, true, stateDTO, null);
            }

            List<TurnAction> p1Actions = session.getPendingActions(PlayerSide.PLAYER_1);
            List<TurnAction> p2Actions = session.getPendingActions(PlayerSide.PLAYER_2);
            session.clearPendingActions();

            List<BattleEvent> events = battleEngine.resolveTurn(state, p1Actions, p2Actions);
            TurnResolutionDTO resolution = toResolutionDTO(session, events);
            broadcastTopic(battleId, resolution);
            return new SubmitActionResultDTO(true, false, resolution.battleState(), resolution);
        }
    }

    public SubmitActionResultDTO submitAction(String battleId, String playerToken, int moveIndex) {
        return submitAction(battleId, new SubmitActionRequest(playerToken, moveIndex, null, null));
    }

    private SubmitActionResultDTO handleForcedSwitchSubmission(
            BattleSession session,
            PlayerSide side,
            SubmitActionRequest request
    ) {
        BattleState state = session.getState();
        if (!state.needsForcedSwitch(side)) {
            throw new ConflictActionException("Your side does not need a forced switch");
        }
        List<ForcedSwitchChoice> choices = parseForcedSwitches(state, side, request);

        if (session.getMode() == BattleMode.PVE) {
            List<ForcedSwitchChoice> aiForced = state.needsForcedSwitch(PlayerSide.PLAYER_2)
                    ? aiMoveSelector.selectForcedSwitches(state, PlayerSide.PLAYER_2)
                    : List.of();
            List<BattleEvent> events = battleEngine.applyForcedSwitches(state, choices, aiForced);
            TurnResolutionDTO resolution = toResolutionDTO(session, events);
            broadcastTopic(session.getBattleId(), resolution);
            return new SubmitActionResultDTO(true, false, resolution.battleState(), resolution);
        }

        if (session.getPendingForcedSwitches(side) != null) {
            throw new ConflictActionException("Replacement already locked in");
        }
        session.setPendingForcedSwitches(side, choices);

        boolean p1Done = !state.needsForcedSwitch(PlayerSide.PLAYER_1) || session.getPendingForcedSwitches(PlayerSide.PLAYER_1) != null;
        boolean p2Done = !state.needsForcedSwitch(PlayerSide.PLAYER_2) || session.getPendingForcedSwitches(PlayerSide.PLAYER_2) != null;
        if (!p1Done || !p2Done) {
            BattleStateDTO stateDTO = mapper.toBattleStateDTO(session);
            broadcastTopic(session.getBattleId(), new TurnResolutionDTO(session.getBattleId(), state.getTurnNumber(), List.of(), stateDTO));
            return new SubmitActionResultDTO(false, true, stateDTO, null);
        }

        List<ForcedSwitchChoice> p1Choices = Optional.ofNullable(session.getPendingForcedSwitches(PlayerSide.PLAYER_1)).orElse(List.of());
        List<ForcedSwitchChoice> p2Choices = Optional.ofNullable(session.getPendingForcedSwitches(PlayerSide.PLAYER_2)).orElse(List.of());
        session.clearPendingForcedSwitches();

        List<BattleEvent> events = battleEngine.applyForcedSwitches(state, p1Choices, p2Choices);
        TurnResolutionDTO resolution = toResolutionDTO(session, events);
        broadcastTopic(session.getBattleId(), resolution);
        return new SubmitActionResultDTO(true, false, resolution.battleState(), resolution);
    }

    private List<ForcedSwitchChoice> parseForcedSwitches(
            BattleState state,
            PlayerSide side,
            SubmitActionRequest request
    ) {
        if (request.forcedSwitches() == null || request.forcedSwitches().isEmpty()) {
            throw new IllegalArgumentException("forcedSwitches is required");
        }
        List<Integer> neededSlots = state.getEmptyOrFaintedSlots(side);
        int expectedCount = Math.min(neededSlots.size(), state.getAvailableBenchIndices(side).size());
        if (request.forcedSwitches().size() != expectedCount) {
            throw new IllegalArgumentException("Expected " + expectedCount + " forced switch choice(s)");
        }
        return request.forcedSwitches().stream()
                .map(fs -> new ForcedSwitchChoice(fs.activeSlot(), fs.teamIndex()))
                .toList();
    }

    private List<TurnAction> parseTurnActions(BattleState state, PlayerSide side, SubmitActionRequest request) {
        if (request.actions() != null && !request.actions().isEmpty()) {
            List<TurnAction> parsed = new ArrayList<>();
            for (ActionInputDTO input : request.actions()) {
                int activeSlot = input.activeSlot() == null ? 0 : input.activeSlot();
                String type = input.type() == null ? "MOVE" : input.type().toUpperCase();
                if ("SWITCH".equals(type)) {
                    if (input.teamIndex() == null) {
                        throw new IllegalArgumentException("teamIndex is required for SWITCH action");
                    }
                    parsed.add(new TurnAction.SwitchPokemon(activeSlot, input.teamIndex()));
                } else {
                    if (input.moveIndex() == null) {
                        throw new IllegalArgumentException("moveIndex is required for MOVE action");
                    }
                    PokemonInstance mon = state.getActivePokemon(side, activeSlot);
                    if (mon == null || mon.isFainted()) {
                        throw new IllegalArgumentException("Active slot has no usable Pokémon: " + activeSlot);
                    }
                    validateMoveIndex(mon, input.moveIndex());
                    parsed.add(new TurnAction.UseMove(
                            activeSlot,
                            input.moveIndex(),
                            input.targetSide() == null ? side.opposite() : input.targetSide(),
                            input.targetSlot() == null ? 0 : input.targetSlot()
                    ));
                }
            }
            return parsed;
        }

        if (request.moveIndex() == null) {
            throw new IllegalArgumentException("moveIndex or actions is required");
        }
        PokemonInstance mon = state.getActivePokemon(side, 0);
        if (mon == null || mon.isFainted()) {
            throw new IllegalStateException("Lead Pokémon cannot act");
        }
        validateMoveIndex(mon, request.moveIndex());
        return List.of(new TurnAction.UseMove(0, request.moveIndex(), side.opposite(), 0));
    }

    private void validateMoveIndex(PokemonInstance pokemon, int moveIndex) {
        if (pokemon.isMustRecharge() || pokemon.getChargingMoveIndex() != null) {
            return;
        }
        boolean assaultVest = pokemon.hasActiveItem("assault-vest");
        String lockedMoveId = pokemon.getChoiceLockedMoveId();
        boolean anyLegalMove = pokemon.getMoves().stream().anyMatch(ms -> {
            if (!ms.hasPp()) return false;
            if (assaultVest && ms.getMove().category() == MoveCategory.STATUS) return false;
            if (lockedMoveId != null && !lockedMoveId.equals(ms.getMove().id())) return false;
            return true;
        });
        if (!anyLegalMove) {
            return;
        }
        if (moveIndex < 0 || moveIndex >= pokemon.getMoves().size()) {
            throw new IllegalArgumentException("Move index out of range: " + moveIndex);
        }
        MoveSlot slot = pokemon.getMoves().get(moveIndex);
        if (!slot.hasPp()) {
            throw new IllegalArgumentException("Selected move has 0 PP remaining");
        }
        if (assaultVest && slot.getMove().category() == MoveCategory.STATUS) {
            throw new IllegalArgumentException("Assault Vest prevents selecting Status moves");
        }
        if (lockedMoveId != null && !lockedMoveId.equals(slot.getMove().id())) {
            throw new IllegalArgumentException(pokemon.getName() + " is locked into " + lockedMoveId);
        }
    }

    private List<PokemonConfigDTO> resolveTeamConfigs(
            String starterId,
            List<String> teamIds,
            List<PokemonConfigDTO> teamConfigs
    ) {
        if (teamConfigs != null && !teamConfigs.isEmpty()) {
            return teamConfigs;
        }
        if (teamIds != null && !teamIds.isEmpty()) {
            return teamIds.stream()
                    .map(id -> new PokemonConfigDTO(id, null, null, null, null, null))
                    .toList();
        }
        if (starterId != null && !starterId.isBlank()) {
            return List.of(new PokemonConfigDTO(starterId, null, null, null, null, null));
        }
        throw new IllegalArgumentException("starterId, teamIds, or teamConfigs is required");
    }

    private void validateTeamSize(BattleFormat format, List<?> team) {
        if (team.isEmpty() || team.size() > 6) {
            throw new IllegalArgumentException("Team must have between 1 and 6 Pokémon");
        }
        if (format == BattleFormat.DOUBLES && team.size() < 2) {
            throw new IllegalArgumentException("Doubles battles require at least 2 Pokémon");
        }
    }

    private List<PokemonConfigDTO> resolveOpponentConfigs(
            List<PokemonConfigDTO> playerConfigs,
            String opponentStarterId,
            List<String> opponentTeamIds,
            List<PokemonConfigDTO> opponentTeamConfigs,
            BattleFormat format
    ) {
        if (opponentTeamConfigs != null && !opponentTeamConfigs.isEmpty()) {
            validateTeamSize(format, opponentTeamConfigs);
            return opponentTeamConfigs;
        }
        if (opponentTeamIds != null && !opponentTeamIds.isEmpty()) {
            validateTeamSize(format, opponentTeamIds);
            return opponentTeamIds.stream()
                    .map(id -> new PokemonConfigDTO(id, null, null, null, null, null))
                    .toList();
        }
        if (opponentStarterId != null && !opponentStarterId.isBlank()) {
            catalogService.getSpeciesOrThrow(opponentStarterId);
            if (playerConfigs.size() == 1) {
                return List.of(new PokemonConfigDTO(opponentStarterId, null, null, null, null, null));
            }
            List<PokemonConfigDTO> result = new ArrayList<>();
            result.add(new PokemonConfigDTO(opponentStarterId, null, null, null, null, null));
            for (String id : pickRandomUniqueIds(playerConfigs.size() - 1, Set.of(opponentStarterId))) {
                result.add(new PokemonConfigDTO(id, null, null, null, null, null));
            }
            return result;
        }
        return pickRandomUniqueIds(playerConfigs.size(), Set.of()).stream()
                .map(id -> new PokemonConfigDTO(id, null, null, null, null, null))
                .toList();
    }

    private List<String> pickRandomUniqueIds(int count, Set<String> exclude) {
        List<String> pool = new ArrayList<>(catalogService.getAllPokemon().stream()
                .map(CatalogService.StarterCatalogDTO::id)
                .filter(id -> !exclude.contains(id))
                .toList());
        Collections.shuffle(pool, random);
        return pool.subList(0, Math.min(count, pool.size()));
    }

    private TurnResolutionDTO toResolutionDTO(BattleSession session, List<BattleEvent> events) {
        List<BattleEventDTO> eventDTOs = events.stream().map(mapper::toEventDTO).toList();
        session.addRecordedEvents(eventDTOs);
        if (session.getState().getStatus() == BattleStatus.FINISHED) {
            String endReason = events.stream()
                    .filter(e -> e instanceof BattleEvent.BattleEnded)
                    .map(e -> ((BattleEvent.BattleEnded) e).reason())
                    .findFirst()
                    .orElse("Battle completed");
            historyService.recordCompletedBattle(session, endReason);
        }
        return new TurnResolutionDTO(
                session.getBattleId(),
                session.getState().getTurnNumber(),
                eventDTOs,
                mapper.toBattleStateDTO(session)
        );
    }

    private void broadcastTopic(String battleId, TurnResolutionDTO payload) {
        messagingTemplate.convertAndSend("/topic/battle/" + battleId, payload);
    }

    private String generateUniqueRoomCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                sb.append(ROOM_CODE_CHARS.charAt(random.nextInt(ROOM_CODE_CHARS.length())));
            }
            String candidate = sb.toString();
            if (sessionStore.findByRoomCode(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not allocate unique room code");
    }
}
