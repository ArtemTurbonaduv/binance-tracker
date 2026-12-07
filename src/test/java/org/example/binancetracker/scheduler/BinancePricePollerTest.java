package org.example.binancetracker.scheduler;

import org.example.binancetracker.client.BinanceClient;
import org.example.binancetracker.client.dto.BinanceAvgPriceResponse;
import org.example.binancetracker.config.BinanceProperties;
import org.example.binancetracker.entity.CryptoPrice;
import org.example.binancetracker.exception.BinanceRateLimitException;
import org.example.binancetracker.mapper.PriceMapper;
import org.example.binancetracker.repository.CryptoPriceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BinancePricePollerTest {

    @Mock
    private BinanceClient binanceClient;

    @Mock
    private CryptoPriceRepository repository;

    private BinancePricePoller poller;

    @BeforeEach
    void setUp() {
        PriceMapper priceMapper = Mappers.getMapper(PriceMapper.class);
        BinanceProperties properties = new BinanceProperties();
        properties.setDefaultSymbol("BNBUSDT");
        poller = new BinancePricePoller(binanceClient, repository, priceMapper, properties);
    }

    @Test
    @DisplayName("pollPrice сохраняет полученную цену в репозиторий")
    void pollPrice_SavesPrice() {
        when(binanceClient.fetchAvgPrice("BNBUSDT"))
                .thenReturn(new BinanceAvgPriceResponse(5, new BigDecimal("701.25"), 1700000000L));

        poller.pollPrice();

        verify(repository, times(1)).save(any(CryptoPrice.class));
    }

    @Test
    @DisplayName("pollPrice приостанавливает опрос на время cooldown при получении BinanceRateLimitException")
    void pollPrice_RespectsRateLimitCooldown() {
        when(binanceClient.fetchAvgPrice("BNBUSDT"))
                .thenThrow(new BinanceRateLimitException("Rate limit", 429, Duration.ofSeconds(60)));

        poller.pollPrice();
        poller.pollPrice();

        verify(binanceClient, times(1)).fetchAvgPrice("BNBUSDT");
        verifyNoMoreInteractions(binanceClient);
        verifyNoMoreInteractions(repository);
    }
}
