package org.example.binancetracker.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "binance")
public class BinanceProperties {

    @NotBlank
    private String defaultSymbol = "BNBUSDT";

    @Valid
    @NotNull
    private Api api = new Api();

    @Valid
    @NotNull
    private Poll poll = new Poll();

    @Getter
    @Setter
    public static class Api {
        @NotBlank
        private String baseUrl = "https://api.binance.com";

        @Min(100)
        private int connectTimeoutMs = 3000;

        @Min(100)
        private int readTimeoutMs = 5000;

        @NotNull
        private Duration defaultRetryAfter = Duration.ofSeconds(60);
    }

    @Getter
    @Setter
    public static class Poll {
        @NotNull
        private Duration interval = Duration.ofSeconds(30);
    }
}
