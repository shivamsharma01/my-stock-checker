package com.stockchecker.service;

import com.stockchecker.dto.TradeSimulationRequest;
import com.stockchecker.model.StockBar;
import com.stockchecker.model.TradeOutcome;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StockAnalyticsServiceTest {

    private StockAnalyticsService analyticsService;
    private List<StockBar> sampleBars;

    @BeforeEach
    void setUp() {
        analyticsService = new StockAnalyticsService();
        sampleBars = List.of(
                new StockBar(LocalDate.of(2024, 1, 1), 100, 105, 99, 102, 1000),
                new StockBar(LocalDate.of(2024, 1, 2), 102, 110, 101, 108, 1200),
                new StockBar(LocalDate.of(2024, 1, 3), 108, 115, 107, 112, 900),
                new StockBar(LocalDate.of(2024, 1, 4), 112, 118, 95, 100, 1500),
                new StockBar(LocalDate.of(2024, 1, 5), 100, 130, 98, 125, 2000)
        );
    }

    @Test
    void rangeStats_findsHighAndLow() {
        var result = analyticsService.rangeStats(
                "TEST",
                sampleBars,
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 1, 5));

        assertEquals(130, result.highestHigh());
        assertEquals(LocalDate.of(2024, 1, 5), result.highestHighDate());
        assertEquals(95, result.lowestLow());
        assertEquals(LocalDate.of(2024, 1, 4), result.lowestLowDate());
        assertEquals(25.0, result.totalReturnPercent(), 0.01);
    }

    @Test
    void tradeSimulation_targetHit() {
        var req = new TradeSimulationRequest(
                "TEST",
                LocalDate.of(2024, 1, 1),
                100,
                120,
                90);

        var result = analyticsService.simulateTrade("TEST", sampleBars, req);

        assertEquals(TradeOutcome.TARGET_HIT, result.outcome());
        assertEquals(LocalDate.of(2024, 1, 5), result.outcomeDate());
    }

    @Test
    void tradeSimulation_stopLossHitBeforeTarget() {
        var req = new TradeSimulationRequest(
                "TEST",
                LocalDate.of(2024, 1, 1),
                100,
                200,
                96);

        var result = analyticsService.simulateTrade("TEST", sampleBars, req);

        assertEquals(TradeOutcome.STOP_LOSS_HIT, result.outcome());
        assertEquals(LocalDate.of(2024, 1, 4), result.outcomeDate());
    }

    @Test
    void tradeSimulation_sameDayStopBeforeTarget() {
        List<StockBar> bars = List.of(
                new StockBar(LocalDate.of(2024, 1, 1), 100, 100, 100, 100, 1000),
                new StockBar(LocalDate.of(2024, 1, 2), 100, 150, 80, 120, 1000)
        );

        var req = new TradeSimulationRequest(
                "TEST",
                LocalDate.of(2024, 1, 1),
                100,
                140,
                85);

        var result = analyticsService.simulateTrade("TEST", bars, req);

        assertEquals(TradeOutcome.STOP_LOSS_HIT, result.outcome());
        assertEquals(LocalDate.of(2024, 1, 2), result.outcomeDate());
    }

    @Test
    void priceBins_countsClosesInBuckets() {
        var result = analyticsService.priceBins(
                "TEST",
                sampleBars,
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 1, 5),
                10,
                90.0);

        assertFalse(result.bins().isEmpty());
        int totalDays = result.bins().stream().mapToInt(b -> b.tradingDays()).sum();
        assertEquals(sampleBars.size(), totalDays);
    }

    @Test
    void metrics_computesDrawdownAndReturn() {
        var result = analyticsService.metrics(
                "TEST",
                sampleBars,
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 1, 5));

        assertTrue(result.periodReturnPercent() > 0);
        assertTrue(result.maxDrawdownPercent() > 0);
        assertNotNull(result.drawdownPeakDate());
        assertNotNull(result.drawdownTroughDate());
        assertEquals(5, result.topVolumeDays().size());
    }
}
