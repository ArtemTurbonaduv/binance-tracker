package org.example.binancetracker.exception;

import lombok.Getter;

import java.time.Duration;

@Getter
public class BinanceRateLimitException extends BinanceApiException {

    private final int statusCode;
    private final Duration retryAfter;

    public BinanceRateLimitException(String message, int statusCode, Duration retryAfter) {
        super(message);
        this.statusCode = statusCode;
        this.retryAfter = retryAfter;
    }
}
