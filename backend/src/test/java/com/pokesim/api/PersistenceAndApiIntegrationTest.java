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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PersistenceAndApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void catalogSupportsGenFilterAbilitiesAndItems() throws Exception {
        mockMvc.perform(get("/api/catalog/pokemon").param("gen", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(120))
                .andExpect(jsonPath("$[0].generation").value(9));

        mockMvc.perform(get("/api/catalog/abilities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(30)));

        mockMvc.perform(get("/api/catalog/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(12)));
    }

    @Test
    void savedTeamsCrudAndValidationWork() throws Exception {
        String validBody = """
                {
                  "name": "Rain Hyper Offense",
                  "format": "SINGLES",
                  "slots": [
                    {
                      "speciesId": "pelipper",
                      "abilityId": "drizzle",
                      "itemId": "leftovers",
                      "nature": "BOLD",
                      "evs": { "hp": 252, "atk": 0, "def": 252, "spa": 0, "spd": 4, "spe": 0 },
                      "ivs": { "hp": 31, "atk": 31, "def": 31, "spa": 31, "spd": 31, "spe": 31 }
                    },
                    {
                      "speciesId": "garchomp",
                      "abilityId": "rough-skin",
                      "itemId": "rocky-helmet",
                      "nature": "JOLLY",
                      "evs": { "hp": 4, "atk": 252, "def": 0, "spa": 0, "spd": 0, "spe": 252 }
                    }
                  ]
                }
                """;

        String created = mockMvc.perform(post("/api/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Rain Hyper Offense"))
                .andExpect(jsonPath("$.slots.length()").value(2))
                .andReturn().getResponse().getContentAsString();

        String id = objectMapper.readTree(created).get("id").asText();

        mockMvc.perform(get("/api/teams"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='" + id + "')]").isNotEmpty());

        String invalidEvBody = """
                {
                  "name": "Illegal EVs",
                  "format": "SINGLES",
                  "slots": [
                    {
                      "speciesId": "garchomp",
                      "evs": { "hp": 252, "atk": 252, "def": 100, "spa": 0, "spd": 0, "spe": 0 }
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidEvBody))
                .andExpect(status().isBadRequest());

        String invalidAbilityBody = """
                {
                  "name": "Illegal Ability",
                  "format": "SINGLES",
                  "slots": [
                    {
                      "speciesId": "charizard",
                      "abilityId": "drizzle"
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidAbilityBody))
                .andExpect(status().isBadRequest());

        String invalidBattleBody = """
                {
                  "mode": "PVE",
                  "format": "SINGLES",
                  "teamConfigs": [
                    {
                      "speciesId": "bulbasaur",
                      "abilityId": "intimidate"
                    }
                  ],
                  "opponentTeamIds": ["charmander"]
                }
                """;

        mockMvc.perform(post("/api/battles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBattleBody))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/teams/" + id))
                .andExpect(status().isNoContent());
    }

    @Test
    void competitiveBattleForfeitPersistsMatchHistory() throws Exception {
        String createBody = """
                {
                  "mode": "PVE",
                  "format": "SINGLES",
                  "teamConfigs": [
                    {
                      "speciesId": "tyranitar",
                      "abilityId": "sand-stream",
                      "itemId": "leftovers",
                      "nature": "ADAMANT",
                      "evs": { "hp": 252, "atk": 252, "def": 0, "spa": 0, "spd": 4, "spe": 0 }
                    }
                  ],
                  "opponentTeamIds": ["gengar"]
                }
                """;

        String createResp = mockMvc.perform(post("/api/battles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.battleState.weather").value("SANDSTORM"))
                .andExpect(jsonPath("$.battleState.player1.abilityId").value("sand-stream"))
                .andExpect(jsonPath("$.battleState.player1.itemId").value("leftovers"))
                .andExpect(jsonPath("$.battleState.player1.nature").value("ADAMANT"))
                .andReturn().getResponse().getContentAsString();

        JsonNode created = objectMapper.readTree(createResp);
        String battleId = created.get("battleId").asText();
        String playerToken = created.get("playerToken").asText();

        mockMvc.perform(post("/api/battles/" + battleId + "/forfeit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerToken\":\"" + playerToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolution.battleState.status").value("FINISHED"))
                .andExpect(jsonPath("$.resolution.battleState.winner").value("PLAYER_2"));

        String listResp = mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(listResp).contains(battleId);

        mockMvc.perform(get("/api/history/" + battleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.battleId").value(battleId))
                .andExpect(jsonPath("$.winnerSide").value("PLAYER_2"));
    }
}
