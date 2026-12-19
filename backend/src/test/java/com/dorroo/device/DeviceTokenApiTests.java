package com.dorroo.device;

import com.dorroo.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:devicetest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "jwt.secret-key=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ="
})
@AutoConfigureMockMvc
class DeviceTokenApiTests {
    private static final String TOKEN = "ExpoPushToken[abcDEF123_-xyz]";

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

    private String registerAndGetJwt(String email) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstname\":\"Max\",\"lastname\":\"Muster\",\"email\":\"" + email
                                + "\",\"password\":\"langesPasswort1\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private Integer userId(String email) {
        return userRepository.findByEmail(email).orElseThrow().getId();
    }

    @Test
    void register_StoresTokenForCurrentUser() throws Exception {
        String jwt = registerAndGetJwt("a@example.com");

        mvc.perform(post("/api/v1/auth/DeviceToken").header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.TEXT_PLAIN).content(TOKEN))
                .andExpect(status().isNoContent());

        List<DeviceToken> tokens = deviceTokenRepository.findAllByUser_Id(userId("a@example.com"));
        assertEquals(1, tokens.size());
        assertEquals(TOKEN, tokens.get(0).getToken());
    }

    @Test
    void register_SameTokenTwice_DoesNotDuplicate() throws Exception {
        String jwt = registerAndGetJwt("a@example.com");
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/v1/auth/DeviceToken").header("Authorization", "Bearer " + jwt)
                            .contentType(MediaType.TEXT_PLAIN).content(TOKEN))
                    .andExpect(status().isNoContent());
        }
        assertEquals(1, deviceTokenRepository.count());
    }

    @Test
    void register_AcceptsJsonQuotedToken() throws Exception {
        String jwt = registerAndGetJwt("a@example.com");
        mvc.perform(post("/api/v1/auth/DeviceToken").header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON).content("\"" + TOKEN + "\""))
                .andExpect(status().isNoContent());
        assertTrue(deviceTokenRepository.findByToken(TOKEN).isPresent());
    }

    @Test
    void register_WithoutJwt_IsRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/DeviceToken").contentType(MediaType.TEXT_PLAIN).content(TOKEN))
                .andExpect(status().isUnauthorized());
        assertEquals(0, deviceTokenRepository.count());
    }

    @Test
    void register_InvalidToken_Returns400() throws Exception {
        String jwt = registerAndGetJwt("a@example.com");
        mvc.perform(post("/api/v1/auth/DeviceToken").header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.TEXT_PLAIN).content("<script>alert(1)</script>"))
                .andExpect(status().isBadRequest());
        assertEquals(0, deviceTokenRepository.count());
    }

    @Test
    void register_TokenOfOtherUser_IsMovedToCurrentUser() throws Exception {
        String jwtA = registerAndGetJwt("a@example.com");
        String jwtB = registerAndGetJwt("b@example.com");
        mvc.perform(post("/api/v1/auth/DeviceToken").header("Authorization", "Bearer " + jwtA)
                        .contentType(MediaType.TEXT_PLAIN).content(TOKEN))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/DeviceToken").header("Authorization", "Bearer " + jwtB)
                        .contentType(MediaType.TEXT_PLAIN).content(TOKEN))
                .andExpect(status().isNoContent());

        assertTrue(deviceTokenRepository.findAllByUser_Id(userId("a@example.com")).isEmpty());
        assertEquals(1, deviceTokenRepository.findAllByUser_Id(userId("b@example.com")).size());
    }

    @Test
    void logout_RemovesDeviceTokens() throws Exception {
        String jwt = registerAndGetJwt("a@example.com");
        mvc.perform(post("/api/v1/auth/DeviceToken").header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.TEXT_PLAIN).content(TOKEN))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + jwt))
                .andExpect(status().isNoContent());
        assertEquals(0, deviceTokenRepository.count());
    }
}
