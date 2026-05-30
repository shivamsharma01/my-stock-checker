package com.stockchecker.service;

import com.stockchecker.model.StockBar;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class CsvStockDataParser {

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy")
    );

    public ParseResult parse(InputStream inputStream) {
        List<StockBar> bars = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
             CSVParser parser = CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreHeaderCase(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {

            int rowNum = 1;
            for (CSVRecord record : parser) {
                rowNum++;
                try {
                    LocalDate date = parseDate(record.get("Date"));
                    double open = parseDouble(record.get("Open"), "Open");
                    double high = parseDouble(record.get("High"), "High");
                    double low = parseDouble(record.get("Low"), "Low");
                    double close = parseDouble(record.get("Close"), "Close");
                    long volume = parseLong(record.get("Volume"), "Volume");

                    if (high < low) {
                        errors.add("Row " + rowNum + ": High < Low");
                        continue;
                    }
                    bars.add(new StockBar(date, open, high, low, close, volume));
                } catch (Exception e) {
                    errors.add("Row " + rowNum + ": " + e.getMessage());
                }
            }
        } catch (Exception e) {
            errors.add("Failed to parse CSV: " + e.getMessage());
        }

        bars.sort(Comparator.comparing(StockBar::date));
        return new ParseResult(bars, errors);
    }

    private static LocalDate parseDate(String value) {
        String trimmed = value.trim();
        for (DateTimeFormatter formatter : DATE_FORMATS) {
            try {
                return LocalDate.parse(trimmed, formatter);
            } catch (DateTimeParseException ignored) {
                // try next format
            }
        }
        throw new IllegalArgumentException("Invalid date: " + value);
    }

    private static double parseDouble(String value, String field) {
        try {
            return Double.parseDouble(value.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + field + ": " + value);
        }
    }

    private static long parseLong(String value, String field) {
        try {
            return (long) Double.parseDouble(value.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + field + ": " + value);
        }
    }

    public record ParseResult(List<StockBar> bars, List<String> errors) {
        public boolean isUsable() {
            return !bars.isEmpty();
        }
    }
}
