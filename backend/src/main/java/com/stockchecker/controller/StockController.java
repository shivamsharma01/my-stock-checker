package com.stockchecker.controller;

import com.stockchecker.dto.*;
import com.stockchecker.service.StockAnalyticsService;
import com.stockchecker.service.StockDataService;
import com.stockchecker.service.SymbolResolver;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class StockController {

    private final StockDataService stockDataService;
    private final StockAnalyticsService stockAnalyticsService;
    private final SymbolResolver symbolResolver;

    public StockController(
            StockDataService stockDataService,
            StockAnalyticsService stockAnalyticsService,
            SymbolResolver symbolResolver) {
        this.stockDataService = stockDataService;
        this.stockAnalyticsService = stockAnalyticsService;
        this.symbolResolver = symbolResolver;
    }

    @GetMapping("/health")
    public MapHealth health() {
        return new MapHealth("ok");
    }

    @GetMapping("/stocks/resolve")
    public List<SymbolSuggestion> resolve(@RequestParam("q") String query) {
        return symbolResolver.search(query);
    }

    @GetMapping("/stocks/{symbol}/capability")
    public CapabilityResponse capability(@PathVariable String symbol) {
        return stockDataService.checkCapability(symbol);
    }

    @GetMapping("/stocks/{symbol}/bars")
    public BarsResponse bars(
            @PathVariable String symbol,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        SymbolResolver.ResolvedSymbol resolved = stockDataService.resolve(symbol);
        var bars = stockDataService.getBars(symbol, from, to);
        return new BarsResponse(resolved.symbol(), resolved.yahooTicker(), bars);
    }

    @PostMapping(value = "/stocks/{symbol}/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvUploadResponse uploadCsv(
            @PathVariable String symbol,
            @RequestParam("file") MultipartFile file) {
        return stockDataService.uploadCsv(symbol, file);
    }

    @GetMapping("/stocks/{symbol}/range-stats")
    public RangeStatsResponse rangeStats(
            @PathVariable String symbol,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        SymbolResolver.ResolvedSymbol resolved = stockDataService.resolve(symbol);
        var bars = stockDataService.getBars(symbol, from, to);
        return stockAnalyticsService.rangeStats(resolved.symbol(), bars, from, to);
    }

    @PostMapping("/stocks/trade-simulation")
    public TradeSimulationResponse tradeSimulation(@Valid @RequestBody TradeSimulationRequest request) {
        SymbolResolver.ResolvedSymbol resolved = stockDataService.resolve(request.symbol());
        var allBars = stockDataService.getAllBars(request.symbol());
        return stockAnalyticsService.simulateTrade(resolved.symbol(), allBars, request);
    }

    @GetMapping("/stocks/{symbol}/price-bins")
    public PriceBinsResponse priceBins(
            @PathVariable String symbol,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam double binSize,
            @RequestParam(required = false) Double basePrice) {
        SymbolResolver.ResolvedSymbol resolved = stockDataService.resolve(symbol);
        var bars = stockDataService.getBars(symbol, from, to);
        return stockAnalyticsService.priceBins(resolved.symbol(), bars, from, to, binSize, basePrice);
    }

    @GetMapping("/stocks/{symbol}/metrics")
    public MetricsResponse metrics(
            @PathVariable String symbol,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        SymbolResolver.ResolvedSymbol resolved = stockDataService.resolve(symbol);
        var bars = stockDataService.getBars(symbol, from, to);
        return stockAnalyticsService.metrics(resolved.symbol(), bars, from, to);
    }

    @GetMapping("/benchmark/{ticker}/bars")
    public BarsResponse benchmarkBars(
            @PathVariable String ticker,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        var bars = stockDataService.getBars(ticker, from, to);
        return new BarsResponse(ticker, ticker, bars);
    }

    public record MapHealth(String status) {
    }
}
