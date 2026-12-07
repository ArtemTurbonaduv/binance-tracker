package org.example.binancetracker.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.binancetracker.client.dto.BinanceAvgPriceResponse;
import org.example.binancetracker.config.BinanceProperties;
import org.example.binancetracker.exception.BinanceApiException;
import org.example.binancetracker.exception.BinanceRateLimitException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class BinanceClient {

    private static final int HTTP_TOO_MANY_REQUESTS = 429;
    private static final int HTTP_IP_BANNED = 418;

    private final RestClient binanceRestClient;
    private final BinanceProperties binanceProperties;

    public BinanceAvgPriceResponse fetchAvgPrice(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            throw new IllegalArgumentException("Symbol must not be null or blank");
        }
        try {
            return binanceRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v3/avgPrice")
                            .queryParam("symbol", symbol)
                            .build())
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        int code = response.getStatusCode().value();
                        if (code == HTTP_TOO_MANY_REQUESTS || code == HTTP_IP_BANNED) {
                            Duration retryAfter = parseRetryAfter(response.getHeaders());
                            log.warn("Binance API rate limit/ban response (HTTP {}), retry after {}s",
                                    code, retryAfter.toSeconds());
                            throw new BinanceRateLimitException(
                                    "Binance API rate limit exceeded: HTTP " + code, code, retryAfter);
                        }
                        if (response.getStatusCode().is5xxServerError()) {
                            log.error("Binance API server error: HTTP {}", code);
                            throw new BinanceApiException("Binance API server error: " + code);
                        }
                        log.error("Binance API client error: HTTP {}", code);
                        throw new BinanceApiException("Binance API error response: " + code);
                    })
                    .body(BinanceAvgPriceResponse.class);
        } catch (ResourceAccessException e) {
            log.error("Network or timeout error while communicating with Binance API: {}", e.getMessage());
            throw new BinanceApiException("Network error while communicating with Binance API", e);
        } catch (RestClientException e) {
            log.error("Failed to process Binance API response: {}", e.getMessage());
            throw new BinanceApiException("Failed to process Binance API response", e);
        }
    }

    private Duration parseRetryAfter(HttpHeaders headers) {
        String headerValue = headers.getFirst(HttpHeaders.RETRY_AFTER);
        if (headerValue != null && !headerValue.isBlank()) {
            try {
                long seconds = Long.parseLong(headerValue.trim());
                if (seconds > 0) {
                    return Duration.ofSeconds(seconds);
                }
            } catch (NumberFormatException ex) {
                log.debug("Unable to parse Retry-After header '{}', using default backoff", headerValue);
            }
        }
        return binanceProperties.getApi().getDefaultRetryAfter();
    }
}
