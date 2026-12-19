package com.dorroo.admin;

import com.dorroo.push.ExpoPushClient;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:admintest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "jwt.secret-key=dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ=",
        "admin.bootstrap-emails=luca.stieme@outlook.de"
})
@AutoConfigureMockMvc
class AdminApiTests {
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private ExpoPushClient expoPushClient;

    private static final String ADMIN = "luca.stieme@outlook.de";

    /** Das Konto aus admin.bootstrap-emails wird bei der ersten Dashboard-Anmeldung Admin. */
    private String adminToken() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstname\":\"Luca\",\"lastname\":\"\",\"email\":\"" + ADMIN
                        + "\",\"password\":\"langesPasswort1\"}"));
        return login("Luca.Stieme@outlook.de");
    }

    private String login(String email) throws Exception {
        String body = mvc.perform(post("/api/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"langesPasswort1\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private int idOf(String admin, String email) throws Exception {
        String list = mvc.perform(get("/api/v1/admin/users").param("q", email).header("Authorization", admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(list, "$.items[0].id");
    }

    @Test
    void normalUser_CannotLogIn_UntilGrantedAdminRole() throws Exception {
        String email = unique();
        register(email);
        mvc.perform(post("/api/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"langesPasswort1\"}"))
                .andExpect(status().isUnauthorized());

        String admin = "Bearer " + adminToken();
        int id = idOf(admin, email);
        mvc.perform(put("/api/v1/admin/users/" + id + "/role").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.role").value("ADMIN"));
        String second = "Bearer " + login(email);
        mvc.perform(get("/api/v1/admin/auth/me").header("Authorization", second))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));

        // Rolle entziehen: bestehende Admin-Sitzung gilt sofort nicht mehr
        mvc.perform(put("/api/v1/admin/users/" + id + "/role").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"USER\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/stats/overview").header("Authorization", second))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ownAdminRole_CannotBeRemoved() throws Exception {
        String admin = "Bearer " + adminToken();
        int id = idOf(admin, ADMIN);
        mvc.perform(put("/api/v1/admin/users/" + id + "/role").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"USER\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/v1/admin/users/" + id).header("Authorization", admin))
                .andExpect(status().isBadRequest());
    }

    private String register(String email) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstname\":\"Max\",\"lastname\":\"Muster\",\"email\":\"" + email
                                + "\",\"password\":\"langesPasswort1\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private static String unique() {
        return UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    @Test
    void login_WrongPassword_IsRejected() throws Exception {
        mvc.perform(post("/api/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"luca.stieme@outlook.de\",\"password\":\"falsch\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"jemand@example.com\",\"password\":\"langesPasswort1\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpoints_NeedAdminToken() throws Exception {
        mvc.perform(get("/api/v1/admin/stats/overview")).andExpect(status().isUnauthorized());
        String appToken = register(unique());
        mvc.perform(get("/api/v1/admin/stats/overview").header("Authorization", "Bearer " + appToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/stats/overview").header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.users").isNumber());
    }

    @Test
    void adminToken_DoesNotWorkForAppEndpoints() throws Exception {
        mvc.perform(get("/api/v1/app-config").header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void statsEndpoints_Respond() throws Exception {
        register(unique());
        String admin = "Bearer " + adminToken();
        mvc.perform(get("/api/v1/admin/stats/timeseries?days=14").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(14));
        mvc.perform(get("/api/v1/admin/stats/retention?weeks=4").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/api/v1/admin/stats/usage").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.runsByHour.length()").value(24));
        mvc.perform(get("/api/v1/admin/users/export").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Max")));
    }

    @Test
    void grantPremium_BlockAndDelete() throws Exception {
        String email = unique();
        String appToken = register(email);
        String admin = "Bearer " + adminToken();
        String list = mvc.perform(get("/api/v1/admin/users").param("q", email).header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(list, "$.items[0].id");

        mvc.perform(put("/api/v1/admin/users/" + id + "/plan").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"plan\":\"PREMIUM\",\"addDays\":30}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.premiumActive").value(true));
        mvc.perform(get("/api/v1/app-config").header("Authorization", "Bearer " + appToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.plan.premium").value(true))
                .andExpect(jsonPath("$.settings['price.monthly']").value("3.99"));

        mvc.perform(post("/api/v1/admin/users/" + id + "/block").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.blocked").value(true));
        mvc.perform(get("/api/v1/app-config").header("Authorization", "Bearer " + appToken))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/authenticate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"langesPasswort1\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(delete("/api/v1/admin/users/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/admin/users/" + id).header("Authorization", admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void promoCode_CanBeRedeemedOncePerUser() throws Exception {
        String admin = "Bearer " + adminToken();
        String code = "TEST" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        mvc.perform(post("/api/v1/admin/promo-codes").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"premiumDays\":14,\"maxRedemptions\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(code));

        String first = register(unique());
        mvc.perform(post("/api/v1/promo/redeem").header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + code.toLowerCase() + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.premium").value(true));
        mvc.perform(post("/api/v1/promo/redeem").header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + code + "\"}"))
                .andExpect(status().isBadRequest());
        String second = register(unique());
        mvc.perform(post("/api/v1/promo/redeem").header("Authorization", "Bearer " + second)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + code + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void settings_AreValidated() throws Exception {
        String admin = "Bearer " + adminToken();
        mvc.perform(put("/api/v1/admin/settings").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"price.monthly\":\"abc\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/admin/settings").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"price.monthly\":\"4.49\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/audit").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].action").exists());
    }

    @Test
    void campaign_DryRunCountsAudience() throws Exception {
        mvc.perform(post("/api/v1/admin/campaigns").header("Authorization", "Bearer " + adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hallo\",\"body\":\"Test\",\"segment\":\"ALL\",\"dryRun\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.dryRun").value(true));
    }
}
