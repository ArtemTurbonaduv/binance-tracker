package org.example.binancetracker.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.binancetracker.client.BinanceClient;
import org.example.binancetracker.client.dto.BinanceAvgPriceResponse;
import org.example.binancetracker.config.BinanceProperties;
import org.example.binancetracker.entity.CryptoPrice;
import org.example.binancetracker.exception.BinanceApiException;
import org.example.binancetracker.exception.BinanceRateLimitException;
import org.example.binancetracker.mapper.PriceMapper;
import org.example.binancetracker.repository.CryptoPriceRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Component
@RequiredArgsConstructor
public class BinancePricePoller {

    private final BinanceClient binanceClient;
    private final CryptoPriceRepository repository;
    private final PriceMapper priceMapper;
    private final BinanceProperties binanceProperties;

    private final AtomicReference<Instant> cooldownUntil = new AtomicReference<>(Instant.MIN);

    @Scheduled(fixedDelayString = "${binance.poll.interval:PT30S}")
    public void pollPrice() {
        Instant now = Instant.now();
        Instant activeCooldown = cooldownUntil.get();
        if (now.isBefore(activeCooldown)) {
            log.warn("Skipping Binance poll due to active rate-limit cooldown until {}", activeCooldown);
            return;
        }

        String defaultSymbol = binanceProperties.getDefaultSymbol();
        try {
            log.debug("Polling Binance for symbol: {}", defaultSymbol);
            BinanceAvgPriceResponse response = binanceClient.fetchAvgPrice(defaultSymbol);

            if (response != null && response.price() != null) {
                CryptoPrice priceEntity = priceMapper.toEntity(response, defaultSymbol, Instant.now());
                repository.save(priceEntity);
                log.info("Saved price {} for symbol {} at {}",
                        priceEntity.getPrice(), defaultSymbol, priceEntity.getFetchedAt());
            } else {
                log.warn("Received empty price response from Binance for symbol {}", defaultSymbol);
            }
        } catch (BinanceRateLimitException ex) {
            var retryAfter = ex.getRetryAfter() != null
                    ? ex.getRetryAfter()
                    : binanceProperties.getApi().getDefaultRetryAfter();
            Instant until = Instant.now().plus(retryAfter);
            cooldownUntil.set(until);
            log.warn("Binance rate limit hit (HTTP {}). Pausing polling until {}", ex.getStatusCode(), until);
        } catch (BinanceApiException ex) {
            log.error("Binance API error while polling {}: {}", defaultSymbol, ex.getMessage());
        } catch (Exception ex) {
            log.error("Unexpected error while polling Binance price for {}: {}", defaultSymbol, ex.getMessage(), ex);
        }
    }
}
