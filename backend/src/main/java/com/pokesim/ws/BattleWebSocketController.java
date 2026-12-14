package com.pokesim.ws;

import com.pokesim.api.dto.ApiErrorDTO;
import com.pokesim.api.dto.SubmitActionRequest;
import com.pokesim.battle.BattleService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class BattleWebSocketController {

    private final BattleService battleService;
    private final SimpMessagingTemplate messagingTemplate;

    public BattleWebSocketController(BattleService battleService, SimpMessagingTemplate messagingTemplate) {
        this.battleService = battleService;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/battle/{battleId}/action")
    public void submitAction(
            @DestinationVariable String battleId,
            SubmitActionRequest request
    ) {
        battleService.submitAction(battleId, request);
    }

    @MessageExceptionHandler
    public void handleWsException(Throwable ex, @DestinationVariable String battleId) {
        messagingTemplate.convertAndSend(
                "/topic/battle/" + battleId + "/errors",
                new ApiErrorDTO("WS_ERROR", ex.getMessage())
        );
    }
}
