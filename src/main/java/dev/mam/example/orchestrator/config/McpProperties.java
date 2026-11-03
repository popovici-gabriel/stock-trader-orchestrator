package dev.mam.example.orchestrator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param serverUrl URL of this application's MCP endpoint as reachable from the Conductor server
 */
@ConfigurationProperties("trader.mcp")
public record McpProperties(String serverUrl) {
}
