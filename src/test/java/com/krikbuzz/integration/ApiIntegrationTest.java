package com.krikbuzz.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import com.krikbuzz.domain.BallInput;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.domain.WicketType;
import com.krikbuzz.service.ScoringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ScoringService scoring;
    @Autowired UserRepository users;

    @BeforeEach
    void freshMatch() { scoring.reset("demo"); }

    private ResultActions postJson(String url, String body, String token) throws Exception {
        var request = post(url).contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) request.header("Authorization", "Bearer " + token);
        return mvc.perform(request);
    }

    private JsonNode read(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private String fan() throws Exception {
        String name = "fan" + UUID.randomUUID().toString().substring(0, 8);
        return read(postJson("/api/auth/signup", "{\"name\":\"" + name + "\",\"email\":\"" + name
                + "@test.local\",\"password\":\"password123\"}", null)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.user.role").value("FAN")))
                .get("token").asText();
    }

    private String admin() throws Exception {
        return read(postJson("/api/auth/login",
                "{\"email\":\"admin@test.local\",\"password\":\"test-admin-password\"}", null)
                .andExpect(status().isOk())).get("token").asText();
    }

    @Test
    void healthAndMatchListArePublic() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ok"));
        mvc.perform(get("/api/matches")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value("demo"));
    }

    @Test
    void wrongPasswordAndDuplicateSignupAreRejected() throws Exception {
        String body = "{\"name\":\"Demo User\",\"email\":\"dupe@test.local\",\"password\":\"password123\"}";
        postJson("/api/auth/signup", body, null).andExpect(status().isCreated());
        postJson("/api/auth/signup", body, null).andExpect(status().isConflict());
        postJson("/api/auth/login", "{\"email\":\"dupe@test.local\",\"password\":\"nope\"}", null)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAdminMaySimulate() throws Exception {
        String body = "{\"action\":\"STEP\"}";
        postJson("/api/matches/demo/simulate", body, null).andExpect(status().isUnauthorized());
        postJson("/api/matches/demo/simulate", body, "forged.token.value").andExpect(status().isUnauthorized());
        postJson("/api/matches/demo/simulate", body, fan()).andExpect(status().isForbidden());
        postJson("/api/matches/demo/simulate", body, admin()).andExpect(status().isOk());
    }

    @Test
    void ballsSinceReturnsOnlyNewerDeliveriesWithIncreasingSequence() throws Exception {
        long first = scoring.bowl("demo", h -> BallInput.runs(1)).orElseThrow().getSeq();
        scoring.bowl("demo", h -> BallInput.runs(4));
        scoring.bowl("demo", h -> BallInput.runs(6));
        mvc.perform(get("/api/matches/demo/balls?since=" + first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(2))
                .andExpect(jsonPath("$.balls[0].seq").value(first + 1))
                .andExpect(jsonPath("$.balls[1].seq").value(first + 2));
        mvc.perform(get("/api/matches/demo")).andExpect(jsonPath("$.innings[0].runs").value(11));
    }

    @Test
    void predictionIsLockedDeduplicatedAndScored() throws Exception {
        String token = fan();
        String url = "/api/matches/demo/predictions";
        String overOne = "{\"innings\":1,\"over\":1,\"bucket\":\"6-10\"}";
        postJson(url, overOne, token).andExpect(status().isCreated());
        postJson(url, overOne, token).andExpect(status().isConflict());
        for (int i = 0; i < 6; i++) scoring.bowl("demo", h -> BallInput.runs(1));
        postJson(url, overOne, fan()).andExpect(status().isConflict());
        mvc.perform(get("/api/matches/demo/leaderboard"))
                .andExpect(jsonPath("$[0].points").value(10))
                .andExpect(jsonPath("$[0].exactHits").value(1));
    }

    @Test
    void chatRejectsAbuseWith422AndLimitsToFivePerTenSeconds() throws Exception {
        String token = fan();
        String url = "/api/matches/demo/chat";
        postJson(url, "{\"message\":\"you idiot\"}", token).andExpect(status().isUnprocessableEntity());
        for (int i = 0; i < 4; i++) postJson(url, "{\"message\":\"Great shot\"}", token).andExpect(status().isCreated());
        postJson(url, "{\"message\":\"One more\"}", token).andExpect(status().isTooManyRequests());
    }

    @Test
    void askAnswersFromDatabaseRecords() throws Exception {
        scoring.bowl("demo", h -> BallInput.runs(4));
        JsonNode answer = read(postJson("/api/matches/demo/ask", "{\"question\":\"Who is the top scorer?\"}", fan())
                .andExpect(status().isOk()));
        assertEquals("DATABASE", answer.get("source").asText());
      assertTrue(answer.get("answer").asText().contains("Aarav Rane with 4 runs from 1 balls"));
    }

    @Test
    void askRefusesSpeculation() throws Exception {
        scoring.bowl("demo", h -> BallInput.runs(4));
        JsonNode answer = read(postJson("/api/matches/demo/ask", "{\"question\":\"Who will win?\"}", fan())
                .andExpect(status().isOk()));
        assertEquals(0, answer.get("facts").size());
    }

    @Test
    void finishedInningsGetsExactlyThreeHighlights() throws Exception {
        for (int i = 0; i < 10; i++) scoring.bowl("demo", h -> BallInput.out(WicketType.LBW));
        for (int i = 0; i < 50; i++) {
            JsonNode list = read(mvc.perform(get("/api/matches/demo/summary")));
            if (!list.isEmpty()) {
                assertEquals(3, list.get(0).get("highlights").size());
                return;
            }
            Thread.sleep(100);
        }
        fail("No summary within 5 seconds");
    }

    @Test
    void signupValidatesEmailAndPasswordAndStoresABcryptHash() throws Exception {
        postJson("/api/auth/signup", "{\"name\":\"Demo User\",\"email\":\"not-an-email\",\"password\":\"password123\"}",
                null).andExpect(status().isBadRequest());
        postJson("/api/auth/signup", "{\"name\":\"Demo User\",\"email\":\"short@test.local\",\"password\":\"short\"}",
                null).andExpect(status().isBadRequest());
        postJson("/api/auth/signup", "{\"name\":\"Demo User\",\"email\":\"hash@test.local\",\"password\":\"StrongPassword123!\"}",
                null).andExpect(status().isCreated()).andExpect(jsonPath("$.user.name").value("Demo User"));
        assertTrue(users.findByEmail("hash@test.local").orElseThrow().getPasswordHash().startsWith("$2"));
    }

    @Test
    void predictionContractRejectsBadValuesAndAllowsLaterOvers() throws Exception {
        String token = fan();
        String url = "/api/matches/demo/predictions";
        postJson(url, "{\"innings\":3,\"over\":1,\"bucket\":\"6-10\"}", token).andExpect(status().isBadRequest());
        postJson(url, "{\"innings\":1,\"over\":21,\"bucket\":\"6-10\"}", token).andExpect(status().isBadRequest());
        postJson(url, "{\"innings\":1,\"over\":3,\"bucket\":\"7\"}", token).andExpect(status().isBadRequest());
        postJson(url, "{\"innings\":1,\"over\":3,\"bucket\":\"6-10\"}", token).andExpect(status().isCreated());
    }

    @Test
    void onlyAdminCanHideChatAndHiddenMessagesDisappear() throws Exception {
        String token = fan();
        long id = read(postJson("/api/matches/demo/chat", "{\"message\":\"Remove me\"}", token)).get("id").asLong();
        String url = "/api/matches/demo/chat/" + id;
        mvc.perform(delete(url)).andExpect(status().isUnauthorized());
        mvc.perform(delete(url).header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(delete(url).header("Authorization", "Bearer " + admin())).andExpect(status().isNoContent());
        for (JsonNode message : read(mvc.perform(get("/api/matches/demo/chat")))) {
            assertNotEquals(id, message.get("id").asLong());
        }
    }

    @Test
    void everyDeliveryGetsCommentaryInTheBackground() throws Exception {
        scoring.bowl("demo", h -> BallInput.runs(6));
        for (int i = 0; i < 50; i++) {
            JsonNode ball = read(mvc.perform(get("/api/matches/demo/balls?since=0"))).get("balls").get(0);
            if (!ball.get("commentary").isNull()) {
                assertTrue(ball.get("commentary").asText().contains("SIX"));
                return;
            }
            Thread.sleep(100);
        }
        fail("Commentary was not written within 5 seconds");
    }
}
