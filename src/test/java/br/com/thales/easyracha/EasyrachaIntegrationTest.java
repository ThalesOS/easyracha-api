package br.com.thales.easyracha;

import br.com.thales.easyracha.security.JwtAuthFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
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

    private Cookie registerAndGetAuthCookie(String name, String email, String role) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "password": "password123",
                  "role": "%s"
                }
                """.formatted(name, email, role);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .header("X-Forwarded-Proto", "https")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString(JwtAuthFilter.AUTH_COOKIE_NAME + "="),
                        containsString("HttpOnly"),
                        containsString("Secure"),
                        containsString("SameSite=Strict")
                )))
                .andReturn();

        Cookie cookie = result.getResponse().getCookie(JwtAuthFilter.AUTH_COOKIE_NAME);
        assertNotNull(cookie);
        return cookie;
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
    @DisplayName("Fluxo seguro: cookie HttpOnly, check-in sem PII na URL, anti-IDOR, mascaramento de telefone em GET /matches e logout")
    void fullSecureEndToEndFlow() throws Exception {
        Cookie adminCookie = registerAndGetAuthCookie("Organizador", "admin@easyracha.com", "ADMIN");
        Cookie playerCookie = registerAndGetAuthCookie("Jogador Um", "player1@easyracha.com", "PLAYER");
        Cookie otherPlayerCookie = registerAndGetAuthCookie("Jogador Dois", "player2@easyracha.com", "PLAYER");

        // PLAYER não pode listar diretório completo de jogadores (403 Forbidden)
        mockMvc.perform(get("/api/players").cookie(playerCookie))
                .andExpect(status().isForbidden());

        // PLAYER não pode criar partida (403 Forbidden)
        String matchPayload = """
                {
                  "location": "Arena Campina",
                  "sport": "Futebol Society",
                  "dateTime": "2026-12-20T20:00:00",
                  "courtCost": 280.00,
                  "maxPlayers": 14,
                  "pixKey": "pix@arenacampina.com"
                }
                """;

        mockMvc.perform(post("/api/matches")
                        .cookie(playerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchPayload))
                .andExpect(status().isForbidden());

        // ADMIN cria partida (201 Created)
        MvcResult createResult = mockMvc.perform(post("/api/matches")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(matchPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.location").value("Arena Campina"))
                .andReturn();

        long matchId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // PLAYER não pode tentar fazer check-in informando playerId de outro usuário (anti-IDOR)
        String idorCheckIn = """
                {
                  "matchId": %d,
                  "playerId": 99999,
                  "phone": "(83) 99999-0000"
                }
                """.formatted(matchId);

        mockMvc.perform(post("/api/attendances")
                        .cookie(playerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(idorCheckIn))
                .andExpect(status().isForbidden());

        // PLAYER faz check-in enviando apenas matchId e phone no corpo JSON (playerId derivado do JWT)
        String checkInBody = """
                {
                  "matchId": %d,
                  "phone": "(83) 99999-1234"
                }
                """.formatted(matchId);

        MvcResult checkInResult = mockMvc.perform(post("/api/attendances")
                        .cookie(playerCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checkInBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmed").value(true))
                .andReturn();

        long attendanceId = objectMapper.readTree(checkInResult.getResponse().getContentAsString()).get("id").asLong();

        // Outro PLAYER consultando GET /api/matches/{id} deve receber o telefone mascarado (OWASP API3)
        mockMvc.perform(get("/api/matches/" + matchId)
                        .cookie(otherPlayerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendances[0].player.phone").value("(**) *****-1234"));

        // ADMIN consultando GET /api/matches/{id} vê o telefone completo
        mockMvc.perform(get("/api/matches/" + matchId)
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendances[0].player.phone").value("(83) 99999-1234"));

        // ADMIN marca pagamento como confirmado
        mockMvc.perform(patch("/api/attendances/" + attendanceId + "/payment")
                        .param("paid", "true")
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paid").value(true));

        // Rateio passa a refletir R$ 280,00 arrecadado
        mockMvc.perform(get("/api/matches/" + matchId + "/rateio")
                        .cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collected").value(280.00))
                .andExpect(jsonPath("$.remainingAmount").value(0.00));

        // Logout limpa cookie HttpOnly
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString(JwtAuthFilter.AUTH_COOKIE_NAME + "="),
                        containsString("Max-Age=0"),
                        containsString("HttpOnly")
                )));
    }
}
