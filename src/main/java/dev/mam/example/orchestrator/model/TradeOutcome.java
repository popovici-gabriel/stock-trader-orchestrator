package dev.mam.example.orchestrator.model;

/**
 * The result of a buy or sell attempt. A rejected trade carries the unchanged account and the reason as message.
 *
 * @param account the account after the trade
 * @param message human-readable summary, reported back to the trading agent
 */
public record TradeOutcome(Account account, String message) {
}
