package dev.mam.example.orchestrator.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import dev.mam.example.orchestrator.model.InstrumentPrice;

@ConfigurationProperties("trader.market")
public record MarketData(List<InstrumentPrice> startingPrices) {
}
