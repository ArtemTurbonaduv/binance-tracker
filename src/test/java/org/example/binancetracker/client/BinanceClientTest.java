package org.example.binancetracker.client;

import org.example.binancetracker.client.dto.BinanceAvgPriceResponse;
import org.example.binancetracker.config.BinanceProperties;
import org.example.binancetracker.exception.BinanceApiException;
import org.example.binancetracker.exception.BinanceRateLimitException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BinanceClientTest {

    private MockRestServiceServer mockServer;
    private BinanceClient binanceClient;

    @BeforeEach
    void setUp() {
        BinanceProperties properties = new BinanceProperties();
        properties.getApi().setDefaultRetryAfter(Duration.ofSeconds(45));

        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.binance.com");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        binanceClient = new BinanceClient(builder.build(), properties);
    }

    @Test
    @DisplayName("fetchAvgPrice возвращает распарсенный ответ Binance")
    void fetchAvgPrice_Success() {
        mockServer.expect(requestTo("https://api.binance.com/api/v3/avgPrice?symbol=BNBUSDT"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"mins\":5,\"price\":\"705.50000000\",\"closeTime\":1699999999}",
                        MediaType.APPLICATION_JSON));

        BinanceAvgPriceResponse response = binanceClient.fetchAvgPrice("BNBUSDT");

        assertThat(response).isNotNull();
        assertThat(response.price()).isEqualByComparingTo(new BigDecimal("705.50000000"));
        mockServer.verify();
    }

    @Test
    @DisplayName("fetchAvgPrice выбрасывает BinanceRateLimitException с Retry-After при HTTP 429")
    void fetchAvgPrice_RateLimitWithRetryAfterHeader() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, "120");

        mockServer.expect(requestTo("https://api.binance.com/api/v3/avgPrice?symbol=BNBUSDT"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).headers(headers));

        assertThatThrownBy(() -> binanceClient.fetchAvgPrice("BNBUSDT"))
                .isInstanceOf(BinanceRateLimitException.class)
                .satisfies(ex -> {
                    BinanceRateLimitException rateEx = (BinanceRateLimitException) ex;
                    assertThat(rateEx.getStatusCode()).isEqualTo(429);
                    assertThat(rateEx.getRetryAfter()).isEqualTo(Duration.ofSeconds(120));
                });
    }

    @Test
    @DisplayName("fetchAvgPrice использует defaultRetryAfter при HTTP 418 без заголовка Retry-After")
    void fetchAvgPrice_IpBanUsesDefaultRetryAfter() {
        mockServer.expect(requestTo("https://api.binance.com/api/v3/avgPrice?symbol=BNBUSDT"))
                .andRespond(withStatus(HttpStatus.I_AM_A_TEAPOT));

        assertThatThrownBy(() -> binanceClient.fetchAvgPrice("BNBUSDT"))
                .isInstanceOf(BinanceRateLimitException.class)
                .satisfies(ex -> {
                    BinanceRateLimitException rateEx = (BinanceRateLimitException) ex;
                    assertThat(rateEx.getStatusCode()).isEqualTo(418);
                    assertThat(rateEx.getRetryAfter()).isEqualTo(Duration.ofSeconds(45));
                });
    }

    @Test
    @DisplayName("fetchAvgPrice выбрасывает BinanceApiException при сетевой ошибке")
    void fetchAvgPrice_NetworkError() {
        mockServer.expect(requestTo("https://api.binance.com/api/v3/avgPrice?symbol=BNBUSDT"))
                .andRespond(withException(new java.io.IOException("Connection timed out")));

        assertThatThrownBy(() -> binanceClient.fetchAvgPrice("BNBUSDT"))
                .isInstanceOf(BinanceApiException.class)
                .hasCauseInstanceOf(ResourceAccessException.class);
    }
}
