package com.dorroo.auth;

import com.dorroo.device.DeviceTokenRepository;
import com.dorroo.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:authtest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "jwt.secret-key=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ="
})
@AutoConfigureMockMvc
class AuthenticationApiTests {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private DeviceTokenRepository deviceTokenRepository;

    @BeforeEach
    void clean() {
        deviceTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String register(String email, String password) {
        return "{\"firstname\":\"Max\",\"lastname\":\"Muster\",\"email\":\"" + email
                + "\",\"password\":\"" + password + "\"}";
    }

    @Test
    void register_WithoutLastname_ReturnsOk() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstname\":\"Max\",\"email\":\"ohne@example.com\",\"password\":\"langesPasswort1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void register_WithShortPassword_Returns400() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(register("max@example.com", "kurz")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_WithInvalidEmail_Returns400() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(register("keine-mail", "langesPasswort1")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_DuplicateEmailIgnoringCase_Returns409() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(register("max@example.com", "langesPasswort1")))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(register("MAX@example.com", "langesPasswort1")))
                .andExpect(status().isConflict());
    }

    @Test
    void authenticate_LocksAfterRepeatedFailures() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(register("lock@example.com", "richtigesPasswort")))
                .andExpect(status().isOk());
        String wrong = "{\"email\":\"lock@example.com\",\"password\":\"falschesPasswort\"}";
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES; i++) {
            mvc.perform(post("/api/v1/auth/authenticate").contentType(MediaType.APPLICATION_JSON).content(wrong))
                    .andExpect(status().isUnauthorized());
        }
        String right = "{\"email\":\"lock@example.com\",\"password\":\"richtigesPasswort\"}";
        mvc.perform(post("/api/v1/auth/authenticate").contentType(MediaType.APPLICATION_JSON).content(right))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }

    @Test
    void authenticate_WithCorrectPassword_ReturnsToken() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(register("ok@example.com", "richtigesPasswort")))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/authenticate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"OK@example.com\",\"password\":\"richtigesPasswort\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

    @Test
    void logout_InvalidatesExistingToken() throws Exception {
        String body = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(register("logout@example.com", "richtigesPasswort")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(body, "$.token");

        mvc.perform(get("/api/v1/Routine/all").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/Routine/all").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logout_WithoutToken_IsRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_ReturnsWorkingTokenAndNeedsLogin() throws Exception {
        String body = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(register("refresh@example.com", "richtigesPasswort")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(body, "$.token");

        String refreshed = mvc.perform(post("/api/v1/auth/refresh").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String newToken = com.jayway.jsonpath.JsonPath.read(refreshed, "$.token");
        mvc.perform(get("/api/v1/Routine/all").header("Authorization", "Bearer " + newToken))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized());
    }
}
