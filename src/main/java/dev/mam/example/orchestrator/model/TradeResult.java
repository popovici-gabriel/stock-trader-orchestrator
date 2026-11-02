package dev.mam.example.orchestrator.model;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Output of the {@code buy_stock} and {@code sell_stock} tasks.
 *
 * @param balance cash of the account after the trade
 * @param portfolio number of shares held by ticker after the trade
 * @param message human-readable summary, reported back to the trading agent
 */
public record TradeResult(BigDecimal balance, Map<String, Integer> portfolio, String message) {

    public static TradeResult of(TradeOutcome outcome) {
        return new TradeResult(outcome.account().cash(), outcome.account().holdings(), outcome.message());
    }
}
