package com.dorroo.push;

import com.dorroo.device.DeviceTokenRepository;
import com.dorroo.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pushtest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "jwt.secret-key=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ="
})
@AutoConfigureMockMvc
class PushApiTests {
    private static final String GOOD = "ExpoPushToken[good]";
    private static final String GONE = "ExpoPushToken[gone]";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private DeviceTokenRepository deviceTokenRepository;
    @MockitoBean
    private ExpoPushClient expoPushClient;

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

    private void addToken(String jwt, String token) throws Exception {
        mvc.perform(post("/api/v1/auth/DeviceToken").header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.TEXT_PLAIN).content(token))
                .andExpect(status().isNoContent());
    }

    @Test
    void test_SendsToOwnDevices_AndRemovesUnregisteredTokens() throws Exception {
        String jwt = registerAndGetJwt("a@example.com");
        String other = registerAndGetJwt("b@example.com");
        addToken(jwt, GOOD);
        addToken(jwt, GONE);
        addToken(other, "ExpoPushToken[other]");
        when(expoPushClient.send(anyList(), anyString(), anyString(), anyMap())).thenReturn(List.of(
                new ExpoPushClient.Ticket(GOOD, true, null, null),
                new ExpoPushClient.Ticket(GONE, false, "DeviceNotRegistered", "weg")));

        mvc.perform(post("/api/v1/push/test").header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.devices").value(2))
                .andExpect(jsonPath("$.sent").value(1))
                .andExpect(jsonPath("$.errors[0]").value("DeviceNotRegistered"));

        verify(expoPushClient).send(argThat(t -> t.size() == 2 && t.containsAll(List.of(GOOD, GONE))),
                anyString(), anyString(), anyMap());
        assertEquals(2, deviceTokenRepository.count());
        assertEquals(true, deviceTokenRepository.findByToken(GONE).isEmpty());
    }

    @Test
    void test_WithoutDevices_SendsNothing() throws Exception {
        String jwt = registerAndGetJwt("a@example.com");
        mvc.perform(post("/api/v1/push/test").header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.devices").value(0));
        verifyNoInteractions(expoPushClient);
    }

    @Test
    void test_RequiresLogin() throws Exception {
        mvc.perform(post("/api/v1/push/test")).andExpect(status().isUnauthorized());
    }
}
