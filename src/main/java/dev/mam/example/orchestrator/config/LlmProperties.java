package dev.mam.example.orchestrator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("trader.llm")
public record LlmProperties(String provider, String model) {
}
