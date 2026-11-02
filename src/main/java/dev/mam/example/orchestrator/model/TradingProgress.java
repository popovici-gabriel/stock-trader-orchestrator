package dev.mam.example.orchestrator.model;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The workflow variables reported while the agent trades. Every field is {@code null} until the workflow has set it.
 *
 * @param lastTrade summary of the latest decision
 * @param balance cash of the account
 * @param totalValue cash plus holdings at the current prices
 * @param changePercent change of the total value against the starting balance, in percent
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TradingProgress(@JsonProperty("last_trade") String lastTrade, BigDecimal balance,
        @JsonProperty("total_value") BigDecimal totalValue,
        @JsonProperty("change_percent") BigDecimal changePercent) {
}
