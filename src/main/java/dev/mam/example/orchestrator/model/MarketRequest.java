package dev.mam.example.orchestrator.model;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Input of the {@code update_market} task.
 *
 * @param prices current price by ticker; empty on the first turn
 * @param portfolio number of shares held by ticker
 * @param balance cash of the account
 * @param startingBalance balance the account started with
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MarketRequest(Map<String, BigDecimal> prices, Map<String, Integer> portfolio, BigDecimal balance,
        @JsonProperty("starting_balance") BigDecimal startingBalance) {

    public MarketRequest {
        prices = prices == null ? Map.of() : prices;
        Objects.requireNonNull(balance, "balance");
        Objects.requireNonNull(startingBalance, "starting_balance");
    }

    public Account account() {
        return new Account(balance, portfolio);
    }
}
