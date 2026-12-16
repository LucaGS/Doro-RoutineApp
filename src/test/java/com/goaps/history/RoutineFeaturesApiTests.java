package com.goaps.history;

import com.goaps.activity.ActivityRepository;
import com.goaps.reward.RewardRedemptionRepository;
import com.goaps.reward.RewardRepository;
import com.goaps.routine.RoutineRepository;
import com.goaps.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Durchläuft Zeitplan, Verlauf und Belohnungen einmal über die echte API
 * (H2 statt Postgres), inklusive Abschottung zwischen zwei Benutzern.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:featuretest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "jwt.secret-key=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ="
})
@AutoConfigureMockMvc
class RoutineFeaturesApiTests {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoutineRepository routineRepository;
    @Autowired private ActivityRepository activityRepository;
    @Autowired private RoutineRunRepository runRepository;
    @Autowired private RewardRepository rewardRepository;
    @Autowired private RewardRedemptionRepository redemptionRepository;

    @BeforeEach
    void clean() {
        redemptionRepository.deleteAll();
        rewardRepository.deleteAll();
        runRepository.deleteAll();
        activityRepository.deleteAll();
        routineRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String token(String email) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstname\":\"A\",\"lastname\":\"B\",\"email\":\"" + email
                                + "\",\"password\":\"langesPasswort1\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    @Test
    void scheduleHistoryAndRewards_FullFlow() throws Exception {
        String auth = token("flow@example.com");

        String routine = mvc.perform(post("/api/v1/Routine").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Morgen\",\"color\":\"#0F766E\",\"icon\":\"☀️\","
                                + "\"scheduleDays\":31,\"scheduleTime\":\"07:30\",\"reminderEnabled\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.color").value("#0F766E"))
                .andExpect(jsonPath("$.scheduleDays").value(31))
                .andReturn().getResponse().getContentAsString();
        int routineId = JsonPath.read(routine, "$.id");

        mvc.perform(get("/api/v1/Routine/all").header("Authorization", auth))
                .andExpect(jsonPath("$[0].scheduleTime").value("07:30"))
                .andExpect(jsonPath("$[0].reminderEnabled").value(true));

        Instant end = Instant.now();
        mvc.perform(post("/api/v1/RoutineRun").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"routineId\":" + routineId + ",\"startedAt\":\"" + end.minusSeconds(900)
                                + "\",\"finishedAt\":\"" + end + "\",\"plannedSeconds\":900,\"actualSeconds\":840,"
                                + "\"stepsTotal\":5,\"stepsDone\":5,\"stepsSkipped\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routineName").value("Morgen"));

        mvc.perform(get("/api/v1/RoutineRun/all").header("Authorization", auth))
                .andExpect(jsonPath("$", hasSize(1)));

        String reward = mvc.perform(post("/api/v1/Reward").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Eis\",\"icon\":\"🍦\",\"cost\":4}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        int rewardId = JsonPath.read(reward, "$.id");

        mvc.perform(post("/api/v1/Reward/" + rewardId + "/redeem").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.earned").value(5))
                .andExpect(jsonPath("$.balance").value(1))
                .andExpect(jsonPath("$.recentRedemptions", hasSize(1)));

        // Nur noch 1 Stern übrig: zweites Einlösen muss scheitern.
        mvc.perform(post("/api/v1/Reward/" + rewardId + "/redeem").header("Authorization", auth))
                .andExpect(status().isConflict());

        // Ein anderer Benutzer sieht nichts davon und kann nichts einlösen.
        String other = token("other@example.com");
        mvc.perform(get("/api/v1/RoutineRun/all").header("Authorization", other))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(post("/api/v1/Reward/" + rewardId + "/redeem").header("Authorization", other))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/RoutineRun").header("Authorization", other)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"routineId\":" + routineId + ",\"startedAt\":\"" + end.minusSeconds(60)
                                + "\",\"finishedAt\":\"" + end + "\",\"stepsTotal\":1,\"stepsDone\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidScheduleAndColor_Return400() throws Exception {
        String auth = token("invalid@example.com");
        mvc.perform(post("/api/v1/Routine").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"scheduleTime\":\"25:00\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/Routine").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"color\":\"red\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/Routine").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"scheduleDays\":200}"))
                .andExpect(status().isBadRequest());
    }
}
