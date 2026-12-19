package com.dorroo.push;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ExpoPushClientTests {
    private static final String URL = "https://exp.host/--/api/v2/push/send";

    @Test
    void send_MapsTicketsPerToken() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ExpoPushClient client = new ExpoPushClient(builder, URL, "secret");

        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer secret"))
                .andExpect(jsonPath("$[0].to").value("ExpoPushToken[a]"))
                .andExpect(jsonPath("$[0].title").value("Titel"))
                .andExpect(jsonPath("$[0].data.kind").value("test"))
                .andRespond(withSuccess("""
                        {"data":[{"status":"ok","id":"1"},
                        {"status":"error","message":"weg","details":{"error":"DeviceNotRegistered"}}]}
                        """, MediaType.APPLICATION_JSON));

        List<ExpoPushClient.Ticket> tickets = client.send(
                List.of("ExpoPushToken[a]", "ExpoPushToken[b]"), "Titel", "Text", Map.of("kind", "test"));

        server.verify();
        assertTrue(tickets.get(0).ok());
        assertFalse(tickets.get(1).ok());
        assertTrue(tickets.get(1).deviceNotRegistered());
    }

    @Test
    void send_SplitsIntoBatchesOf100() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ExpoPushClient client = new ExpoPushClient(builder, URL, "");
        server.expect(times(2), requestTo(URL))
                .andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

        List<String> tokens = IntStream.range(0, 150).mapToObj(i -> "ExpoPushToken[" + i + "]").toList();
        assertEquals(150, client.send(tokens, "t", "b", null).size());
        server.verify();
    }

    @Test
    void send_ServerError_ReturnsFailedTickets() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ExpoPushClient client = new ExpoPushClient(builder, URL, null);
        server.expect(requestTo(URL)).andRespond(withServerError());

        List<ExpoPushClient.Ticket> tickets = client.send(List.of("ExpoPushToken[a]"), "t", "b", null);
        assertFalse(tickets.get(0).ok());
        assertEquals("RequestFailed", tickets.get(0).error());
    }
}
