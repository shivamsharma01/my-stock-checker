package com.stockchecker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record TradeSimulationRequest(
        @NotBlank String symbol,
        @NotNull LocalDate buyDate,
        @Positive double buyPrice,
        @Positive double targetPrice,
        @Positive double stopLossPrice
) {
}
