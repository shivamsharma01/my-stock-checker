package com.stockchecker.service;

import com.stockchecker.dto.*;
import com.stockchecker.model.StockBar;
import com.stockchecker.model.TradeOutcome;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class StockAnalyticsService {

    public RangeStatsResponse rangeStats(String symbol, List<StockBar> bars, LocalDate from, LocalDate to) {
        requireBars(bars, from, to);

        StockBar highest = bars.stream().max(Comparator.comparingDouble(StockBar::high)).orElseThrow();
        StockBar lowest = bars.stream().min(Comparator.comparingDouble(StockBar::low)).orElseThrow();
        StockBar first = bars.get(0);
        StockBar last = bars.get(bars.size() - 1);

        double returnPct = percentChange(first.open(), last.close());

        return new RangeStatsResponse(
                symbol,
                from,
                to,
                highest.high(),
                highest.date(),
                lowest.low(),
                lowest.date(),
                first.open(),
                last.close(),
                returnPct);
    }

    public TradeSimulationResponse simulateTrade(String symbol, List<StockBar> allBars, TradeSimulationRequest req) {
        List<StockBar> afterBuy = allBars.stream()
                .filter(b -> b.date().isAfter(req.buyDate()))
                .toList();

        if (afterBuy.isEmpty()) {
            throw new IllegalArgumentException("No trading data after buy date " + req.buyDate());
        }

        double maxFavorable = 0;
        double maxAdverse = 0;
        TradeOutcome outcome = TradeOutcome.NEITHER;
        LocalDate outcomeDate = null;
        int daysHeld = 0;

        for (StockBar bar : afterBuy) {
            double favorable = ((bar.high() - req.buyPrice()) / req.buyPrice()) * 100.0;
            double adverse = ((req.buyPrice() - bar.low()) / req.buyPrice()) * 100.0;
            maxFavorable = Math.max(maxFavorable, favorable);
            maxAdverse = Math.max(maxAdverse, adverse);

            if (bar.low() <= req.stopLossPrice()) {
                outcome = TradeOutcome.STOP_LOSS_HIT;
                outcomeDate = bar.date();
                daysHeld = (int) ChronoUnit.DAYS.between(req.buyDate(), bar.date());
                break;
            }
            if (bar.high() >= req.targetPrice()) {
                outcome = TradeOutcome.TARGET_HIT;
                outcomeDate = bar.date();
                daysHeld = (int) ChronoUnit.DAYS.between(req.buyDate(), bar.date());
                break;
            }
        }

        Double unrealizedPnl = null;
        if (outcome == TradeOutcome.NEITHER) {
            StockBar last = afterBuy.get(afterBuy.size() - 1);
            daysHeld = (int) ChronoUnit.DAYS.between(req.buyDate(), last.date());
            unrealizedPnl = percentChange(req.buyPrice(), last.close());
        }

        return new TradeSimulationResponse(
                symbol,
                req.buyDate(),
                req.buyPrice(),
                req.targetPrice(),
                req.stopLossPrice(),
                outcome,
                outcomeDate,
                daysHeld,
                round2(maxFavorable),
                round2(maxAdverse),
                unrealizedPnl == null ? null : round2(unrealizedPnl));
    }

    public PriceBinsResponse priceBins(
            String symbol,
            List<StockBar> bars,
            LocalDate from,
            LocalDate to,
            double binSize,
            Double basePriceOverride) {

        requireBars(bars, from, to);
        if (binSize <= 0) {
            throw new IllegalArgumentException("binSize must be positive");
        }

        double minClose = bars.stream().mapToDouble(StockBar::close).min().orElse(0);
        double maxClose = bars.stream().mapToDouble(StockBar::close).max().orElse(0);

        double base = basePriceOverride != null
                ? basePriceOverride
                : Math.floor(minClose / binSize) * binSize;

        int binCount = (int) Math.ceil((maxClose - base) / binSize) + 1;
        int[] counts = new int[Math.max(binCount, 1)];

        for (StockBar bar : bars) {
            if (bar.close() < base) {
                counts[0]++;
                continue;
            }
            int idx = (int) Math.floor((bar.close() - base) / binSize);
            if (idx >= counts.length) {
                idx = counts.length - 1;
            }
            counts[idx]++;
        }

        List<PriceBin> bins = new ArrayList<>();
        for (int i = 0; i < counts.length; i++) {
            double start = base + (i * binSize);
            bins.add(new PriceBin(round2(start), round2(start + binSize), counts[i]));
        }

        return new PriceBinsResponse(symbol, from, to, binSize, round2(base), bins);
    }

    public MetricsResponse metrics(String symbol, List<StockBar> bars, LocalDate from, LocalDate to) {
        requireBars(bars, from, to);

        StockBar first = bars.get(0);
        StockBar last = bars.get(bars.size() - 1);
        double periodReturn = percentChange(first.open(), last.close());

        long days = ChronoUnit.DAYS.between(from, to);
        double years = Math.max(days / 365.25, 1.0 / 365.25);
        double cagr = (Math.pow(last.close() / first.open(), 1.0 / years) - 1.0) * 100.0;

        DrawdownResult drawdown = computeMaxDrawdown(bars);
        double volatility = computeAnnualizedVolatility(bars);

        double avgVolume = bars.stream().mapToLong(StockBar::volume).average().orElse(0);
        List<VolumeSpikeDay> topVolume = bars.stream()
                .sorted(Comparator.comparingLong(StockBar::volume).reversed())
                .limit(5)
                .map(b -> new VolumeSpikeDay(b.date(), b.volume(), round2(b.close())))
                .toList();

        return new MetricsResponse(
                symbol,
                from,
                to,
                round2(periodReturn),
                round2(cagr),
                round2(drawdown.drawdownPercent()),
                drawdown.peakDate(),
                drawdown.troughDate(),
                round2(volatility),
                round2(avgVolume),
                topVolume);
    }

    private static void requireBars(List<StockBar> bars, LocalDate from, LocalDate to) {
        if (bars == null || bars.isEmpty()) {
            throw new IllegalArgumentException("No bars in selected date range");
        }
    }

    private static double percentChange(double from, double to) {
        if (from == 0) {
            return 0;
        }
        return ((to - from) / from) * 100.0;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private record DrawdownResult(
            double drawdownPercent,
            LocalDate peakDate,
            LocalDate troughDate) {
    }

    private static DrawdownResult computeMaxDrawdown(List<StockBar> bars) {
        double peak = bars.get(0).close();
        LocalDate peakDate = bars.get(0).date();
        double maxDrawdown = 0;
        LocalDate ddPeakDate = peakDate;
        LocalDate ddTroughDate = peakDate;

        for (StockBar bar : bars) {
            if (bar.close() > peak) {
                peak = bar.close();
                peakDate = bar.date();
            }
            double drawdown = peak == 0 ? 0 : ((peak - bar.close()) / peak) * 100.0;
            if (drawdown > maxDrawdown) {
                maxDrawdown = drawdown;
                ddPeakDate = peakDate;
                ddTroughDate = bar.date();
            }
        }

        return new DrawdownResult(maxDrawdown, ddPeakDate, ddTroughDate);
    }

    private static double computeAnnualizedVolatility(List<StockBar> bars) {
        if (bars.size() < 2) {
            return 0;
        }

        List<Double> logReturns = new ArrayList<>();
        for (int i = 1; i < bars.size(); i++) {
            double prev = bars.get(i - 1).close();
            double curr = bars.get(i).close();
            if (prev > 0 && curr > 0) {
                logReturns.add(Math.log(curr / prev));
            }
        }

        if (logReturns.isEmpty()) {
            return 0;
        }

        double mean = logReturns.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double variance = logReturns.stream()
                .mapToDouble(r -> Math.pow(r - mean, 2))
                .average()
                .orElse(0);
        double dailyStd = Math.sqrt(variance);
        return dailyStd * Math.sqrt(252) * 100.0;
    }
}
