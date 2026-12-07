package org.example.binancetracker.controller;

import org.example.binancetracker.config.BinanceProperties;
import org.example.binancetracker.dto.TrendDirection;
import org.example.binancetracker.dto.TrendResponse;
import org.example.binancetracker.exception.BinanceApiException;
import org.example.binancetracker.exception.BinanceRateLimitException;
import org.example.binancetracker.exception.ResourceNotFoundException;
import org.example.binancetracker.service.PriceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PriceController.class)
@Import(PriceControllerValidationTest.Config.class)
class PriceControllerValidationTest {

    @EnableConfigurationProperties(BinanceProperties.class)
    static class Config {
    }

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PriceService priceService;

    @Test
    @DisplayName("GET /api/v1/prices - возвращает 400 при отрицательном page")
    void getPrices_NegativePage_Returns400() throws Exception {
        mockMvc.perform(get("/api/v1/prices")
                        .param("from", "2026-11-03T09:00:00Z")
                        .param("to", "2026-11-03T10:00:00Z")
                        .param("page", "-1")
                        .param("size", "20"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("Page index must not be less than zero")));
    }

    @Test
    @DisplayName("GET /api/v1/prices - возвращает 400 при size > 100")
    void getPrices_SizeExceedsMax_Returns400() throws Exception {
        mockMvc.perform(get("/api/v1/prices")
                        .param("from", "2026-11-03T09:00:00Z")
                        .param("to", "2026-11-03T10:00:00Z")
                        .param("page", "0")
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("GET /api/v1/prices - возвращает 400 с корректным сообщением при нечисловом page")
    void getPrices_InvalidPageType_Returns400() throws Exception {
        mockMvc.perform(get("/api/v1/prices")
                        .param("from", "2026-11-03T09:00:00Z")
                        .param("to", "2026-11-03T10:00:00Z")
                        .param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("Invalid value for parameter 'page'")));
    }

    @Test
    @DisplayName("GET /api/v1/prices/average - возвращает 400 когда from позже to")
    void getAverage_FromAfterTo_Returns400() throws Exception {
        mockMvc.perform(get("/api/v1/prices/average")
                        .param("from", "2026-11-03T11:00:00Z")
                        .param("to", "2026-11-03T10:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("GET /api/v1/prices/trend - допускает даты после 2099 года")
    void getTrend_Post2099DateAllowed() throws Exception {
        Instant from = Instant.parse("2105-01-01T00:00:00Z");
        Instant to = Instant.parse("2105-01-01T01:00:00Z");
        when(priceService.calculateTrend("BNBUSDT", from, to))
                .thenReturn(new TrendResponse("BNBUSDT", from, to, TrendDirection.FLAT));

        mockMvc.perform(get("/api/v1/prices/trend")
                        .param("from", from.toString())
                        .param("to", to.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trend").value("FLAT"));
    }

    @Test
    @DisplayName("GET /api/v1/prices/latest - нормализует регистр symbol")
    void getLatest_NormalizesSymbol() throws Exception {
        when(priceService.getLatestPrice("BTCUSDT"))
                .thenThrow(new ResourceNotFoundException("No price records found for symbol: BTCUSDT"));

        mockMvc.perform(get("/api/v1/prices/latest")
                        .param("symbol", "btcusdt"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET /api/v1/prices/latest - возвращает 429 и Retry-After при BinanceRateLimitException")
    void getLatest_RateLimit_Returns429() throws Exception {
        when(priceService.getLatestPrice("BNBUSDT"))
                .thenThrow(new BinanceRateLimitException("Rate limit exceeded", 429, Duration.ofSeconds(90)));

        mockMvc.perform(get("/api/v1/prices/latest"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, "90"))
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    @DisplayName("GET /api/v1/prices/latest - возвращает 502 при BinanceApiException")
    void getLatest_BinanceError_Returns502() throws Exception {
        when(priceService.getLatestPrice("BNBUSDT"))
                .thenThrow(new BinanceApiException("Upstream failure"));

        mockMvc.perform(get("/api/v1/prices/latest"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502));
    }

    @Test
    @DisplayName("GET /api/v1/prices/latest - возвращает 500 при непредвиденной ошибке")
    void getLatest_UnexpectedError_Returns500() throws Exception {
        when(priceService.getLatestPrice("BNBUSDT"))
                .thenThrow(new RuntimeException("Unexpected failure"));

        mockMvc.perform(get("/api/v1/prices/latest"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500));
    }
}
