package dev.mam.example.orchestrator.model;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Input of the {@code agentic_stock_trader_autonomous} workflow.
 *
 * @param instructions free-text instructions for the trading agent
 * @param initialBalance cash the account starts with
 * @param llmProvider name of the LLM provider integration
 * @param model name of the LLM model
 * @param mcpServerUrl URL of the price history MCP server, called by the workflow
 */
public record TraderWorkflowInput(String instructions, @JsonProperty("initial_balance") BigDecimal initialBalance,
        String llmProvider, String model, @JsonProperty("mcp_server_url") String mcpServerUrl) {
}
