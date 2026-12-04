package br.com.thales.easyracha;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EasyrachaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerAndGetToken(String name, String email, String role) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "password": "password123",
                  "role": "%s"
                }
                """.formatted(name, email, role);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    @DisplayName("Endpoint de healthcheck deve responder UP publicamente")
    void healthShouldBePublic() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("Deve exigir autenticação ao listar partidas sem JWT")
    void matchesShouldRequireAuth() throws Exception {
        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Fluxo completo: ADMIN cria racha, PLAYER faz check-in, rateio atualiza e pagamento é marcado")
    void fullEndToEndFlow() throws Exception {
        String adminToken = registerAndGetToken("Organizador", "admin@easyracha.com", "ADMIN");
        String playerToken = registerAndGetToken("Jogador Teste", "player@easyracha.com", "PLAYER");

        // PLAYER não pode criar partida (403 Forbidden)
        String matchPayload = """
                {
                  "location": "Arena Campina",
                  "sport": "Futebol Society",
                  "dateTime": "2026-12-10T20:00:00",
                  "courtCost": 280.00,
                  "maxPlayers": 14,
                  "pixKey": "pix@arenacampina.com"
                }
                """;

        mockMvc.perform(post("/api/matches")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchPayload))
                .andExpect(status().isForbidden());

        // ADMIN cria partida (201 Created)
        MvcResult createResult = mockMvc.perform(post("/api/matches")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.location").value("Arena Campina"))
                .andReturn();

        long matchId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // PLAYER consulta /api/auth/me para obter seu playerId
        MvcResult meResult = mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isOk())
                .andReturn();

        long playerId = objectMapper.readTree(meResult.getResponse().getContentAsString()).get("playerId").asLong();

        // PLAYER faz check-in em seu próprio nome
        MvcResult checkInResult = mockMvc.perform(post("/api/attendances/" + playerId + "/" + matchId)
                        .param("phone", "(83) 99999-0000")
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmed").value(true))
                .andReturn();

        long attendanceId = objectMapper.readTree(checkInResult.getResponse().getContentAsString()).get("id").asLong();

        // Consulta rateio (1 CASUAL confirmado => R$ 280,00 por pessoa, R$ 0,00 arrecadado)
        mockMvc.perform(get("/api/matches/" + matchId + "/rateio")
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.costPerPerson").value(280.00))
                .andExpect(jsonPath("$.collected").value(0.00))
                .andExpect(jsonPath("$.confirmedCount").value(1));

        // ADMIN marca pagamento como confirmado
        mockMvc.perform(patch("/api/attendances/" + attendanceId + "/payment")
                        .param("paid", "true")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paid").value(true));

        // Rateio passa a refletir R$ 280,00 arrecadado
        mockMvc.perform(get("/api/matches/" + matchId + "/rateio")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collected").value(280.00))
                .andExpect(jsonPath("$.remainingAmount").value(0.00));
    }
}
