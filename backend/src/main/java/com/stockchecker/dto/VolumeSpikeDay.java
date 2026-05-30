package com.stockchecker.dto;

import java.time.LocalDate;

public record VolumeSpikeDay(
        LocalDate date,
        long volume,
        double close
) {
}
