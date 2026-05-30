package com.stockchecker.dto;

public record SymbolSuggestion(
        String symbol,
        String companyName,
        String exchange,
        String yahooTicker
) {
}
