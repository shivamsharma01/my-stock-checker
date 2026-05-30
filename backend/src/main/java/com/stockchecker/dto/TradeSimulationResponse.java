package com.stockchecker.dto;

import com.stockchecker.model.TradeOutcome;

import java.time.LocalDate;

public record TradeSimulationResponse(
        String symbol,
        LocalDate buyDate,
        double buyPrice,
        double targetPrice,
        double stopLossPrice,
        TradeOutcome outcome,
        LocalDate outcomeDate,
        int daysHeld,
        double maxFavorableExcursion,
        double maxAdverseExcursion,
        Double unrealizedPnlPercent
) {
}
