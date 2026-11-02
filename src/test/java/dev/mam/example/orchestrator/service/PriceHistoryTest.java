package dev.mam.example.orchestrator.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;

import dev.mam.example.orchestrator.config.PriceHistoryProperties;

class PriceHistoryTest {

    private final PriceHistory history = new PriceHistory(new PriceHistoryProperties(3));

    @Test
    void get_returnsRecordedPricesOldestFirst() {
        record("AAPL", "1", "2");
        history.record(Map.of("MSFT", new BigDecimal("9")));

        assertThat(history.get("AAPL")).containsExactly(new BigDecimal("1"), new BigDecimal("2"));
        assertThat(history.get("MSFT")).containsExactly(new BigDecimal("9"));
    }

    @Test
    void record_dropsOldestPricesBeyondMaxSize() {
        record("AAPL", "1", "2", "3", "4");

        assertThat(history.get("AAPL")).containsExactly(new BigDecimal("2"), new BigDecimal("3"), new BigDecimal("4"));
    }

    @Test
    void get_isCaseInsensitive() {
        record("AAPL", "1");

        assertThat(history.get(" aapl ")).containsExactly(new BigDecimal("1"));
    }

    @Test
    void get_forUnknownOrMissingTicker_isEmpty() {
        assertThat(history.get("NOPE")).isEmpty();
        assertThat(history.get(null)).isEmpty();
    }

    private void record(String ticker, String... prices) {
        for (String price : prices) {
            history.record(Map.of(ticker, new BigDecimal(price)));
        }
    }
}
