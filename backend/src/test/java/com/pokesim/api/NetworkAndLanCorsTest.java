package com.pokesim.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NetworkAndLanCorsTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsLanNetworkMetadata() throws Exception {
        mockMvc.perform(get("/api/network/lan-info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.backendPort").value(8080))
                .andExpect(jsonPath("$.frontendPort").value(3000))
                .andExpect(jsonPath("$.lanIps").isArray());
    }

    @Test
    void allowsPrivateLanOriginsAndRejectsUntrustedPublicOrigins() throws Exception {
        mockMvc.perform(options("/api/catalog/starters")
                        .header("Origin", "http://192.168.1.42:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://192.168.1.42:3000"));

        mockMvc.perform(options("/api/catalog/starters")
                        .header("Origin", "http://10.0.0.15:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://10.0.0.15:3000"));

        mockMvc.perform(options("/api/catalog/starters")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
