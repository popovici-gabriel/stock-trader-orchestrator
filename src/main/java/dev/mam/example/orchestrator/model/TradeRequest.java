package dev.mam.example.orchestrator.model;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Input of the {@code buy_stock} and {@code sell_stock} tasks. The ticker and quantity come from the LLM, so a
 * missing ticker becomes empty and is rejected as a trade rather than failing the task.
 *
 * @param ticker stock symbol, normalized to upper case
 * @param quantity number of shares
 * @param prices current price by ticker
 * @param balance cash of the account
 * @param portfolio number of shares held by ticker
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TradeRequest(String ticker, int quantity, Map<String, BigDecimal> prices, BigDecimal balance,
        Map<String, Integer> portfolio) {

    public TradeRequest {
        ticker = ticker == null ? "" : ticker.toUpperCase();
        prices = prices == null ? Map.of() : prices;
        Objects.requireNonNull(balance, "balance");
    }

    public Account account() {
        return new Account(balance, portfolio);
    }
}
