package com.stockchecker.dto;

import java.util.List;

public record CsvUploadResponse(
        String symbol,
        int barCount,
        List<String> errors
) {
}
