package com.stockchecker.model;

import java.time.LocalDate;

public record StockBar(
        LocalDate date,
        double open,
        double high,
        double low,
        double close,
        long volume
) {
}
