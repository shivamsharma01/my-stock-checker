package com.stockchecker.service;

import com.stockchecker.dto.SymbolSuggestion;
import jakarta.annotation.PostConstruct;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class SymbolResolver {

    private final List<SymbolSuggestion> nseSymbols = new ArrayList<>();

    @PostConstruct
    void loadSymbols() {
        try (Reader reader = new InputStreamReader(
                new ClassPathResource("data/nse-equity-symbols.csv").getInputStream(),
                StandardCharsets.UTF_8)) {
            for (CSVRecord record : CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setIgnoreHeaderCase(true)
                    .setTrim(true)
                    .build()
                    .parse(reader)) {
                String symbol = record.get("SYMBOL").trim().toUpperCase(Locale.ROOT);
                String name = record.get("NAME OF COMPANY").trim();
                nseSymbols.add(new SymbolSuggestion(symbol, name, "NSE", symbol + ".NS"));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load NSE symbol list", e);
        }
    }

    public List<SymbolSuggestion> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String q = query.trim().toUpperCase(Locale.ROOT);
        return nseSymbols.stream()
                .filter(s -> s.symbol().contains(q) || s.companyName().toUpperCase(Locale.ROOT).contains(q))
                .limit(15)
                .toList();
    }

    public ResolvedSymbol resolve(String input) {
        String trimmed = input == null ? "" : input.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Symbol is required");
        }

        String upper = trimmed.toUpperCase(Locale.ROOT);
        if (upper.startsWith("^")) {
            return new ResolvedSymbol(upper, "INDEX", upper);
        }
        if (upper.endsWith(".NS")) {
            String base = upper.substring(0, upper.length() - 3);
            return new ResolvedSymbol(base, "NSE", upper);
        }
        if (upper.endsWith(".BO")) {
            String base = upper.substring(0, upper.length() - 3);
            return new ResolvedSymbol(base, "BSE", upper);
        }
        if (upper.startsWith("NSE:")) {
            String base = upper.substring(4);
            return new ResolvedSymbol(base, "NSE", base + ".NS");
        }
        if (upper.startsWith("BSE:")) {
            String base = upper.substring(4);
            return new ResolvedSymbol(base, "BSE", base + ".BO");
        }

        Optional<SymbolSuggestion> exact = nseSymbols.stream()
                .filter(s -> s.symbol().equals(upper))
                .findFirst();
        if (exact.isPresent()) {
            SymbolSuggestion s = exact.get();
            return new ResolvedSymbol(s.symbol(), s.exchange(), s.yahooTicker());
        }

        return new ResolvedSymbol(upper, "NSE", upper + ".NS");
    }

    public record ResolvedSymbol(String symbol, String exchange, String yahooTicker) {
    }
}
