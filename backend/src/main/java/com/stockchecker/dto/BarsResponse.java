package com.stockchecker.dto;

import com.stockchecker.model.StockBar;

import java.util.List;

public record BarsResponse(
        String symbol,
        String yahooTicker,
        List<StockBar> bars
) {
}
