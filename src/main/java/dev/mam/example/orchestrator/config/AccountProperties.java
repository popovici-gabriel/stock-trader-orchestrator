package dev.mam.example.orchestrator.config;

import java.math.BigDecimal;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("trader.account")
public record AccountProperties(BigDecimal initialBalance) {
}
