package com.stockchecker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockchecker.model.StockBar;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class YahooFinanceClient {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${stockchecker.yahoo.base-url}")
    private String baseUrl;

    public List<StockBar> fetchDailyBars(String yahooTicker, LocalDate from, LocalDate to) {
        long period1 = from.atStartOfDay(IST).toEpochSecond();
        long period2 = to.plusDays(1).atStartOfDay(IST).toEpochSecond() - 1;

        String encodedTicker = URLEncoder.encode(yahooTicker, StandardCharsets.UTF_8);
        String url = baseUrl + "/" + encodedTicker
                + "?period1=" + period1
                + "&period2=" + period2
                + "&interval=1d"
                + "&includeAdjustedClose=true";

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0 (compatible; my-stock-checker/1.0)")
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return List.of();
            }
            return parseChartResponse(response.body());
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<StockBar> fetchMaxHistory(String yahooTicker) {
        LocalDate to = LocalDate.now(IST);
        LocalDate from = to.minusYears(20);
        return fetchDailyBars(yahooTicker, from, to);
    }

    List<StockBar> parseChartResponse(String json) throws Exception {
        JsonNode root = objectMapper.readTree(json);
        JsonNode result = root.path("chart").path("result");
        if (!result.isArray() || result.isEmpty()) {
            return List.of();
        }

        JsonNode first = result.get(0);
        JsonNode timestamps = first.path("timestamp");
        JsonNode quote = first.path("indicators").path("quote").get(0);

        JsonNode opens = quote.path("open");
        JsonNode highs = quote.path("high");
        JsonNode lows = quote.path("low");
        JsonNode closes = quote.path("close");
        JsonNode volumes = quote.path("volume");

        List<StockBar> bars = new ArrayList<>();
        for (int i = 0; i < timestamps.size(); i++) {
            Double open = nodeDouble(opens, i);
            Double high = nodeDouble(highs, i);
            Double low = nodeDouble(lows, i);
            Double close = nodeDouble(closes, i);
            Long volume = nodeLong(volumes, i);
            if (open == null || high == null || low == null || close == null || volume == null) {
                continue;
            }
            long epoch = timestamps.get(i).asLong();
            LocalDate date = Instant.ofEpochSecond(epoch).atZone(IST).toLocalDate();
            bars.add(new StockBar(date, open, high, low, close, volume));
        }

        bars.sort(Comparator.comparing(StockBar::date));
        return bars;
    }

    private static Double nodeDouble(JsonNode array, int index) {
        if (array == null || index >= array.size() || array.get(index).isNull()) {
            return null;
        }
        return array.get(index).asDouble();
    }

    private static Long nodeLong(JsonNode array, int index) {
        if (array == null || index >= array.size() || array.get(index).isNull()) {
            return null;
        }
        return array.get(index).asLong();
    }
}
