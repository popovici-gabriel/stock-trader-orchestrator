package dev.mam.example.orchestrator.resource;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import dev.mam.example.orchestrator.service.PriceHistory;

@Component
public class PriceHistoryMcpTools {

    private final PriceHistory priceHistory;

    PriceHistoryMcpTools(PriceHistory priceHistory) {
        this.priceHistory = priceHistory;
    }

    @McpTool(name = "get_price_history", description = "Recorded prices of a stock instrument, oldest first. "
            + "Returns an empty list for an unknown ticker.", annotations = @McpTool.McpAnnotations(readOnlyHint = true))
    public List<BigDecimal> getPriceHistory(
            @McpToolParam(description = "Instrument ticker, e.g. AAPL (case-insensitive)", required = true) String ticker) {
        return priceHistory.get(ticker);
    }
}
