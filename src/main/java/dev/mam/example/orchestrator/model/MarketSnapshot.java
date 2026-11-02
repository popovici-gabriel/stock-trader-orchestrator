package dev.mam.example.orchestrator.model;

import java.math.BigDecimal;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Output of the {@code update_market} task.
 *
 * @param prices new price by ticker
 * @param totalValue cash plus holdings at the new prices
 * @param changePercent change of the total value against the starting balance, in percent
 * @param allocation share of the total value in percent by ticker and {@code cash}
 */
public record MarketSnapshot(Map<String, BigDecimal> prices, @JsonProperty("total_value") BigDecimal totalValue,
        @JsonProperty("change_percent") BigDecimal changePercent, Map<String, BigDecimal> allocation) {
}
