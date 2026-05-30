package com.stockchecker.dto;

import java.time.LocalDate;
import java.util.List;

public record MetricsResponse(
        String symbol,
        LocalDate fromDate,
        LocalDate toDate,
        double periodReturnPercent,
        double cagrPercent,
        double maxDrawdownPercent,
        LocalDate drawdownPeakDate,
        LocalDate drawdownTroughDate,
        double volatilityPercent,
        double averageVolume,
        List<VolumeSpikeDay> topVolumeDays
) {
}
