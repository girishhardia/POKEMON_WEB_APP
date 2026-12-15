package com.pokesim.api;

import com.pokesim.api.dto.*;
import com.pokesim.battle.BattleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/battles")
public class BattleController {

    private final BattleService battleService;

    public BattleController(BattleService battleService) {
        this.battleService = battleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BattleResponseDTO createBattle(@Valid @RequestBody CreateBattleRequest request) {
        return battleService.createBattle(request);
    }

    @PostMapping("/join")
    public BattleResponseDTO joinBattle(@Valid @RequestBody JoinBattleRequest request) {
        return battleService.joinBattle(request);
    }

    @GetMapping("/{battleId}")
    public BattleStateDTO getBattle(@PathVariable String battleId) {
        return battleService.getBattleState(battleId);
    }

    @PostMapping("/{battleId}/action")
    public SubmitActionResultDTO submitAction(
            @PathVariable String battleId,
            @Valid @RequestBody SubmitActionRequest request
    ) {
        return battleService.submitAction(battleId, request);
    }

    @PostMapping("/{battleId}/forfeit")
    public SubmitActionResultDTO forfeitBattle(
            @PathVariable String battleId,
            @Valid @RequestBody ForfeitRequest request
    ) {
        return battleService.forfeitBattle(battleId, request);
    }
}
