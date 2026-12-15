package com.pokesim.persistence;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamPersistenceService teamService;

    public TeamController(TeamPersistenceService teamService) {
        this.teamService = teamService;
    }

    @GetMapping
    public List<TeamPresetDTO> listTeams() {
        return teamService.listTeams();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamPresetDTO createTeam(@Valid @RequestBody SaveTeamRequest request) {
        return teamService.saveTeam(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeam(@PathVariable String id) {
        teamService.deleteTeam(id);
    }
}
