package dev.mam.example.orchestrator.resource;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;

import dev.mam.example.orchestrator.config.PriceHistoryProperties;
import dev.mam.example.orchestrator.service.PriceHistory;

class PriceHistoryMcpToolsTest {

    private final PriceHistory history = new PriceHistory(new PriceHistoryProperties(5));
    private final PriceHistoryMcpTools tools = new PriceHistoryMcpTools(history);

    @Test
    void getPriceHistory_returnsRecordedPricesForKnownAndLowerCaseTicker() {
        history.record(Map.of("AAPL", new BigDecimal("1.00")));
        history.record(Map.of("AAPL", new BigDecimal("2.00")));

        assertThat(tools.getPriceHistory("AAPL")).containsExactly(new BigDecimal("1.00"), new BigDecimal("2.00"));
        assertThat(tools.getPriceHistory("aapl")).hasSize(2);
    }

    @Test
    void getPriceHistory_forUnknownTicker_isEmpty() {
        assertThat(tools.getPriceHistory("NOPE")).isEmpty();
    }
}
