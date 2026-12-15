package com.pokesim.persistence;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/history")
public class BattleHistoryController {

    private final BattleHistoryService historyService;

    public BattleHistoryController(BattleHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public List<BattleHistoryService.BattleHistorySummaryDTO> listRecent() {
        return historyService.listRecent();
    }

    @GetMapping("/{battleId}")
    public BattleHistoryService.BattleHistoryDetailDTO getByBattleId(@PathVariable String battleId) {
        return historyService.getByBattleId(battleId);
    }
}
