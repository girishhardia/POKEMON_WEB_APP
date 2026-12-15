package com.pokesim.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BattleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void pveBattleLifecycleWorksEndToEnd() throws Exception {
        mockMvc.perform(get("/api/catalog/starters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        String createBody = """
                {
                  "mode": "PVE",
                  "starterId": "charmander",
                  "opponentStarterId": "bulbasaur"
                }
                """;
        String createResp = mockMvc.perform(post("/api/battles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.battleId").isNotEmpty())
                .andExpect(jsonPath("$.playerToken").isNotEmpty())
                .andExpect(jsonPath("$.side").value("PLAYER_1"))
                .andExpect(jsonPath("$.battleState.status").value("IN_PROGRESS"))
                .andReturn().getResponse().getContentAsString();

        JsonNode created = objectMapper.readTree(createResp);
        String battleId = created.get("battleId").asText();
        String p1Token = created.get("playerToken").asText();

        String actionBody = """
                {
                  "playerToken": "%s",
                  "moveIndex": 1
                }
                """.formatted(p1Token);

        mockMvc.perform(post("/api/battles/" + battleId + "/action")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actionBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolved").value(true))
                .andExpect(jsonPath("$.resolution.resolutionId").isNotEmpty())
                .andExpect(jsonPath("$.resolution.turnNumber").value(1))
                .andExpect(jsonPath("$.resolution.events").isArray());
    }

    @Test
    void pvpRoomCreateJoinAndTurnResolutionWorks() throws Exception {
        String createBody = """
                {
                  "mode": "PVP",
                  "starterId": "squirtle"
                }
                """;
        String createResp = mockMvc.perform(post("/api/battles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomCode").isNotEmpty())
                .andExpect(jsonPath("$.battleState.status").value("WAITING_FOR_OPPONENT"))
                .andReturn().getResponse().getContentAsString();

        JsonNode created = objectMapper.readTree(createResp);
        String battleId = created.get("battleId").asText();
        String roomCode = created.get("roomCode").asText();
        String p1Token = created.get("playerToken").asText();

        assertThat(roomCode).hasSize(6);

        // Cannot submit action before opponent joins
        mockMvc.perform(post("/api/battles/" + battleId + "/action")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerToken\":\"" + p1Token + "\",\"moveIndex\":0}"))
                .andExpect(status().isConflict());

        // Player 2 joins
        String joinResp = mockMvc.perform(post("/api/battles/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomCode\":\"" + roomCode + "\",\"starterId\":\"charmander\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.side").value("PLAYER_2"))
                .andExpect(jsonPath("$.battleState.status").value("IN_PROGRESS"))
                .andReturn().getResponse().getContentAsString();

        String p2Token = objectMapper.readTree(joinResp).get("playerToken").asText();

        // P1 submits -> waiting for opponent
        mockMvc.perform(post("/api/battles/" + battleId + "/action")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerToken\":\"" + p1Token + "\",\"moveIndex\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolved").value(false));

        // P1 double-submitting in same turn -> 409 Conflict
        mockMvc.perform(post("/api/battles/" + battleId + "/action")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerToken\":\"" + p1Token + "\",\"moveIndex\":0}"))
                .andExpect(status().isConflict());

        // P2 submits -> turn resolves!
        mockMvc.perform(post("/api/battles/" + battleId + "/action")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerToken\":\"" + p2Token + "\",\"moveIndex\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolved").value(true))
                .andExpect(jsonPath("$.resolution.turnNumber").value(1));
    }

    @Test
    void rejectsInvalidTokenAndOutOfRangeMoveIndex() throws Exception {
        String createResp = mockMvc.perform(post("/api/battles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"PVE\",\"starterId\":\"bulbasaur\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        JsonNode created = objectMapper.readTree(createResp);
        String battleId = created.get("battleId").asText();
        String p1Token = created.get("playerToken").asText();

        mockMvc.perform(post("/api/battles/" + battleId + "/action")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerToken\":\"wrong-token\",\"moveIndex\":0}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/battles/" + battleId + "/action")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerToken\":\"" + p1Token + "\",\"moveIndex\":9}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void supportsFullGen1CatalogEndpointAndNonStarterBattles() throws Exception {
        mockMvc.perform(get("/api/catalog/pokemon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1025));

        mockMvc.perform(post("/api/battles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"PVE\",\"starterId\":\"pikachu\",\"opponentStarterId\":\"mewtwo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.battleState.player1.speciesId").value("pikachu"))
                .andExpect(jsonPath("$.battleState.player2.speciesId").value("mewtwo"));
    }

    @Test
    void doublesSixPokemonTeamBattleCreatesAndResolvesTwoSlotTurn() throws Exception {
        String createBody = """
                {
                  "mode": "PVE",
                  "format": "DOUBLES",
                  "teamIds": ["pikachu", "charizard", "blastoise", "venusaur", "gengar", "snorlax"],
                  "opponentTeamIds": ["dragonite", "gyarados", "alakazam", "machamp", "lapras", "mewtwo"]
                }
                """;
        String createResp = mockMvc.perform(post("/api/battles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.battleState.format").value("DOUBLES"))
                .andExpect(jsonPath("$.battleState.p1Team.length()").value(6))
                .andExpect(jsonPath("$.battleState.p2Team.length()").value(6))
                .andExpect(jsonPath("$.battleState.p1ActiveIndices.length()").value(2))
                .andReturn().getResponse().getContentAsString();

        JsonNode created = objectMapper.readTree(createResp);
        String battleId = created.get("battleId").asText();
        String p1Token = created.get("playerToken").asText();

        String actionBody = """
                {
                  "playerToken": "%s",
                  "actions": [
                    { "type": "MOVE", "activeSlot": 0, "moveIndex": 0, "targetSide": "PLAYER_2", "targetSlot": 0 },
                    { "type": "MOVE", "activeSlot": 1, "moveIndex": 0, "targetSide": "PLAYER_2", "targetSlot": 1 }
                  ]
                }
                """.formatted(p1Token);

        mockMvc.perform(post("/api/battles/" + battleId + "/action")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actionBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolved").value(true))
                .andExpect(jsonPath("$.resolution.turnNumber").value(1));
    }
}
