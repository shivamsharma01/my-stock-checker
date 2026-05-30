package com.stockchecker.dto;

import java.time.LocalDate;
import java.util.List;

public record PriceBinsResponse(
        String symbol,
        LocalDate fromDate,
        LocalDate toDate,
        double binSize,
        double basePrice,
        List<PriceBin> bins
) {
}
