package com.goaps.push;

import com.goaps.device.DeviceTokenService;
import com.goaps.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class PushServiceTest {

    private DeviceTokenService deviceTokenService;
    private UserRepository userRepository;
    private RecordingExchangeFunction exchangeFunction;
    private PushService pushService;

    @BeforeEach
    void setup() {
        deviceTokenService = mock(DeviceTokenService.class);
        userRepository = mock(UserRepository.class);
        exchangeFunction = new RecordingExchangeFunction();
        WebClient client = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .baseUrl("https://exp.host")
                .build();

        pushService = new PushService(client, deviceTokenService, userRepository);
    }

    @Test
    void sendToTokens_chunks_by_100_and_filters_invalid() {
        List<String> tokens = new ArrayList<>();
        for (int i = 0; i < 101; i++) {
            tokens.add("ExpoPushToken[" + i + "]");
        }
        tokens.add("invalidToken");

        pushService.sendToTokens(tokens, "Title", "Body", Map.of("k", "v"));

        assertThat(exchangeFunction.requestCount.get()).isEqualTo(2); // 101 valid tokens => 2 chunks
        ArgumentCaptor<List<String>> disableCaptor = ArgumentCaptor.forClass(List.class);
        verify(deviceTokenService).disableTokens(disableCaptor.capture());
        assertThat(disableCaptor.getValue()).containsExactly("invalidToken");
        verifyNoMoreInteractions(deviceTokenService);
    }

    private static class RecordingExchangeFunction implements ExchangeFunction {
        private final AtomicInteger requestCount = new AtomicInteger(0);

        @Override
        public Mono<ClientResponse> exchange(ClientRequest request) {
            requestCount.incrementAndGet();
            String body = "{\"data\":[]}";
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .build());
        }
    }
}
