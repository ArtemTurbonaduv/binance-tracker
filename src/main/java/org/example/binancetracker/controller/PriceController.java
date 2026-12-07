package org.example.binancetracker.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.example.binancetracker.config.BinanceProperties;
import org.example.binancetracker.dto.AveragePriceResponse;
import org.example.binancetracker.dto.PageResponse;
import org.example.binancetracker.dto.PriceDto;
import org.example.binancetracker.dto.TrendResponse;
import org.example.binancetracker.service.PriceService;
import org.example.binancetracker.validation.ValidDateRange;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@Validated
@RestController
@RequestMapping("/api/v1/prices")
@RequiredArgsConstructor
public class PriceController {

    private final PriceService priceService;
    private final BinanceProperties binanceProperties;

    @GetMapping("/latest")
    public ResponseEntity<PriceDto> getLatestPrice(
            @RequestParam(required = false)
            @Size(max = 20, message = "Symbol length must not exceed 20 characters")
            @Pattern(regexp = "^[A-Za-z0-9]*$", message = "Symbol must contain only alphanumeric characters")
            String symbol
    ) {
        return ResponseEntity.ok(priceService.getLatestPrice(resolveSymbol(symbol)));
    }

    @GetMapping("/average")
    @ValidDateRange
    public ResponseEntity<AveragePriceResponse> getAveragePrice(
            @RequestParam(required = false)
            @Size(max = 20, message = "Symbol length must not exceed 20 characters")
            @Pattern(regexp = "^[A-Za-z0-9]*$", message = "Symbol must contain only alphanumeric characters")
            String symbol,
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        return ResponseEntity.ok(priceService.getAveragePrice(resolveSymbol(symbol), from, to));
    }

    @GetMapping
    @ValidDateRange
    public ResponseEntity<PageResponse<PriceDto>> getPrices(
            @RequestParam(required = false)
            @Size(max = 20, message = "Symbol length must not exceed 20 characters")
            @Pattern(regexp = "^[A-Za-z0-9]*$", message = "Symbol must contain only alphanumeric characters")
            String symbol,
            @RequestParam Instant from,
            @RequestParam Instant to,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Page index must not be less than zero")
            int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "Page size must be between 1 and 100")
            @Max(value = 100, message = "Page size must be between 1 and 100")
            int size
    ) {
        return ResponseEntity.ok(priceService.getPrices(resolveSymbol(symbol), from, to, PageRequest.of(page, size)));
    }

    @GetMapping("/trend")
    @ValidDateRange
    public ResponseEntity<TrendResponse> getTrend(
            @RequestParam(required = false)
            @Size(max = 20, message = "Symbol length must not exceed 20 characters")
            @Pattern(regexp = "^[A-Za-z0-9]*$", message = "Symbol must contain only alphanumeric characters")
            String symbol,
            @RequestParam Instant from,
            @RequestParam Instant to
    ) {
        return ResponseEntity.ok(priceService.calculateTrend(resolveSymbol(symbol), from, to));
    }

    private String resolveSymbol(String symbol) {
        return (symbol != null && !symbol.isBlank())
                ? symbol.trim().toUpperCase()
                : binanceProperties.getDefaultSymbol();
    }
}
