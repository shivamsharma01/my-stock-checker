package com.stockchecker.dto;

import com.stockchecker.model.DataSource;

import java.time.LocalDate;

public record CapabilityResponse(
        String symbol,
        String yahooTicker,
        String exchange,
        DataSource dataSource,
        boolean autoFetchAvailable,
        LocalDate availableFrom,
        LocalDate availableTo,
        int barCount,
        String message
) {
}
