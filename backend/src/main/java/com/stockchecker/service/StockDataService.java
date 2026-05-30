package com.stockchecker.service;

import com.stockchecker.dto.CapabilityResponse;
import com.stockchecker.dto.CsvUploadResponse;
import com.stockchecker.model.DataSource;
import com.stockchecker.model.StockBar;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class StockDataService {

    private final SymbolResolver symbolResolver;
    private final YahooFinanceClient yahooFinanceClient;
    private final CsvStockDataParser csvStockDataParser;

    private final Map<String, List<StockBar>> csvCache = new ConcurrentHashMap<>();
    private final Map<String, List<StockBar>> yahooCache = new ConcurrentHashMap<>();
    private final Map<String, DataSource> sourceBySymbol = new ConcurrentHashMap<>();

    public StockDataService(
            SymbolResolver symbolResolver,
            YahooFinanceClient yahooFinanceClient,
            CsvStockDataParser csvStockDataParser) {
        this.symbolResolver = symbolResolver;
        this.yahooFinanceClient = yahooFinanceClient;
        this.csvStockDataParser = csvStockDataParser;
    }

    public SymbolResolver.ResolvedSymbol resolve(String input) {
        return symbolResolver.resolve(input);
    }

    public CapabilityResponse checkCapability(String input) {
        SymbolResolver.ResolvedSymbol resolved = resolve(input);
        String key = cacheKey(resolved);

        if (csvCache.containsKey(key)) {
            List<StockBar> bars = csvCache.get(key);
            return buildCapability(resolved, DataSource.CSV, true, bars,
                    "Using uploaded CSV data for " + resolved.symbol());
        }

        List<StockBar> probe = yahooFinanceClient.fetchDailyBars(
                resolved.yahooTicker(),
                LocalDate.now().minusDays(60),
                LocalDate.now());

        if (probe.size() < 5) {
            List<StockBar> fullTry = yahooFinanceClient.fetchMaxHistory(resolved.yahooTicker());
            if (fullTry.size() < 20) {
                return buildCapability(resolved, DataSource.CSV, false, List.of(),
                        "Could not fetch historical data from Yahoo Finance. Please upload a CSV for "
                                + resolved.symbol() + ".");
            }
            yahooCache.put(key, fullTry);
            sourceBySymbol.put(key, DataSource.YAHOO);
            return buildCapability(resolved, DataSource.YAHOO, true, fullTry,
                    "Historical data available via Yahoo Finance (" + fullTry.size() + " trading days).");
        }

        List<StockBar> full = yahooFinanceClient.fetchMaxHistory(resolved.yahooTicker());
        if (full.isEmpty()) {
            return buildCapability(resolved, DataSource.CSV, false, List.of(),
                    "Could not fetch full history from Yahoo Finance. Please upload a CSV.");
        }

        long spanDays = ChronoUnit.DAYS.between(full.get(0).date(), full.get(full.size() - 1).date());
        if (spanDays < 365) {
            return buildCapability(resolved, DataSource.CSV, false, full,
                    "Only " + spanDays + " days of Yahoo data found. Upload CSV for longer history.");
        }

        yahooCache.put(key, full);
        sourceBySymbol.put(key, DataSource.YAHOO);
        return buildCapability(resolved, DataSource.YAHOO, true, full,
                "Historical data available via Yahoo Finance (~" + (spanDays / 365) + " years).");
    }

    public List<StockBar> getBars(String input, LocalDate from, LocalDate to) {
        SymbolResolver.ResolvedSymbol resolved = resolve(input);
        String key = cacheKey(resolved);
        List<StockBar> allBars = loadBars(resolved, key);

        if (allBars.isEmpty()) {
            throw new IllegalStateException("No data available for " + resolved.symbol()
                    + ". Check capability or upload CSV.");
        }

        return allBars.stream()
                .filter(b -> !b.date().isBefore(from) && !b.date().isAfter(to))
                .toList();
    }

    public List<StockBar> getAllBars(String input) {
        SymbolResolver.ResolvedSymbol resolved = resolve(input);
        return loadBars(resolved, cacheKey(resolved));
    }

    public CsvUploadResponse uploadCsv(String input, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("CSV file is required");
        }

        SymbolResolver.ResolvedSymbol resolved = resolve(input);
        String key = cacheKey(resolved);

        try (InputStream stream = file.getInputStream()) {
            CsvStockDataParser.ParseResult result = csvStockDataParser.parse(stream);
            if (!result.isUsable()) {
                return new CsvUploadResponse(resolved.symbol(), 0, result.errors());
            }
            csvCache.put(key, result.bars());
            sourceBySymbol.put(key, DataSource.CSV);
            yahooCache.remove(key);
            return new CsvUploadResponse(resolved.symbol(), result.bars().size(), result.errors());
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to read CSV: " + e.getMessage());
        }
    }

    private List<StockBar> loadBars(SymbolResolver.ResolvedSymbol resolved, String key) {
        if (csvCache.containsKey(key)) {
            return csvCache.get(key);
        }
        if (yahooCache.containsKey(key)) {
            return yahooCache.get(key);
        }

        List<StockBar> fetched = yahooFinanceClient.fetchMaxHistory(resolved.yahooTicker());
        if (!fetched.isEmpty()) {
            yahooCache.put(key, fetched);
            sourceBySymbol.put(key, DataSource.YAHOO);
        }
        return fetched;
    }

    private static CapabilityResponse buildCapability(
            SymbolResolver.ResolvedSymbol resolved,
            DataSource source,
            boolean autoFetch,
            List<StockBar> bars,
            String message) {
        LocalDate from = bars.stream().map(StockBar::date).min(Comparator.naturalOrder()).orElse(null);
        LocalDate to = bars.stream().map(StockBar::date).max(Comparator.naturalOrder()).orElse(null);
        return new CapabilityResponse(
                resolved.symbol(),
                resolved.yahooTicker(),
                resolved.exchange(),
                source,
                autoFetch,
                from,
                to,
                bars.size(),
                message);
    }

    private static String cacheKey(SymbolResolver.ResolvedSymbol resolved) {
        return resolved.symbol().toUpperCase();
    }
}
