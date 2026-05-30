package com.stockchecker.dto;

public record PriceBin(
        double rangeStart,
        double rangeEnd,
        int tradingDays
) {
}
