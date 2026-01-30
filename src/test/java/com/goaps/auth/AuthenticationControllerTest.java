package com.goaps.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthenticationControllerTest {

    private AuthenticationService authenticationService;
    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        authenticationService = Mockito.mock(AuthenticationService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthenticationController(authenticationService)).build();
    }

    @Test
    void deviceToken_upsert_success() throws Exception {
        mockMvc.perform(post("/api/v1/auth/DeviceToken")
                        .content("ExpoPushToken[abc]")
                        .contentType(MediaType.TEXT_PLAIN))
                .andExpect(status().isOk());

        verify(authenticationService, times(1)).upsertDeviceToken("ExpoPushToken[abc]");
        verifyNoMoreInteractions(authenticationService);
    }

    @Test
    void deviceToken_invalid_returns_bad_request() throws Exception {
        Mockito.doThrow(new IllegalArgumentException("bad")).when(authenticationService).upsertDeviceToken("bad");

        mockMvc.perform(post("/api/v1/auth/DeviceToken")
                        .content("bad")
                        .contentType(MediaType.TEXT_PLAIN))
                .andExpect(status().isBadRequest());
    }
}
