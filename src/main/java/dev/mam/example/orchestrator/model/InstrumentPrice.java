package dev.mam.example.orchestrator.model;

import java.math.BigDecimal;

public record InstrumentPrice(String instrument, BigDecimal price) {
}
