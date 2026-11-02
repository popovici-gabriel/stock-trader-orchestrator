package dev.mam.example.orchestrator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("trader.history")
public record PriceHistoryProperties(int maxSize) {
}
