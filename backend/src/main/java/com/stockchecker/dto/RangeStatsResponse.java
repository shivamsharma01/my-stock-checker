package com.stockchecker.dto;

import java.time.LocalDate;

public record RangeStatsResponse(
        String symbol,
        LocalDate fromDate,
        LocalDate toDate,
        double highestHigh,
        LocalDate highestHighDate,
        double lowestLow,
        LocalDate lowestLowDate,
        double periodOpen,
        double periodClose,
        double totalReturnPercent
) {
}
