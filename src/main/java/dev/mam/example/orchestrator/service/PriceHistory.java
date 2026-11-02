package dev.mam.example.orchestrator.service;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import dev.mam.example.orchestrator.config.PriceHistoryProperties;

/**
 * In-memory, bounded price history per instrument, oldest price first. Shared by all workflow runs of this process.
 */
@Component
public class PriceHistory {

    private final int maxSize;

    private final Map<String, Deque<BigDecimal>> pricesByTicker = new ConcurrentHashMap<>();

    public PriceHistory(PriceHistoryProperties properties) {
        this.maxSize = properties.maxSize();
    }

    public void record(Map<String, BigDecimal> prices) {
        prices.forEach((ticker, price) -> {
            Deque<BigDecimal> history = pricesByTicker.computeIfAbsent(normalize(ticker), key -> new ArrayDeque<>());
            history.addLast(price);
            while (history.size() > maxSize) {
                history.removeFirst();
            }
        });
    }

    public List<BigDecimal> get(String ticker) {
        return List.copyOf(pricesByTicker.getOrDefault(normalize(ticker), new ArrayDeque<>()));
    }

    private static String normalize(String ticker) {
        return ticker == null ? "" : ticker.strip().toUpperCase(Locale.ROOT);
    }
}
