package dev.mam.example.orchestrator.model;

import static dev.mam.example.orchestrator.model.TradingSupport.formatPercent;
import static dev.mam.example.orchestrator.model.TradingSupport.money;
import static dev.mam.example.orchestrator.model.TradingSupport.percentOf;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A trading account: cash plus whole-share holdings by ticker. Immutable; trades return a new account.
 * Trading rules, as fractions of the account's total value: at least {@link #MIN_CASH} must stay in cash
 * and at most {@link #MAX_POSITION} may be held in one stock.
 *
 * @param cash money not invested in any stock
 * @param holdings number of shares held by ticker
 */
public record Account(BigDecimal cash, Map<String, Integer> holdings) {

    public static final BigDecimal MIN_CASH = new BigDecimal("0.10");

    public static final BigDecimal MAX_POSITION = new BigDecimal("0.40");

    public Account {
        Objects.requireNonNull(cash, "cash");
        holdings = holdings == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(holdings));
    }

    /**
     * Cash plus all holdings valued at the given prices.
     */
    public BigDecimal totalValue(Map<String, BigDecimal> prices) {
        BigDecimal total = cash;
        for (Map.Entry<String, Integer> holding : holdings.entrySet()) {
            total = total.add(prices.get(holding.getKey()).multiply(BigDecimal.valueOf(holding.getValue())));
        }
        return total;
    }

    /**
     * Share of the total value, in percent, held in each stock and in {@code cash}.
     */
    public Map<String, BigDecimal> allocation(Map<String, BigDecimal> prices) {
        BigDecimal totalValue = money(totalValue(prices));
        Map<String, BigDecimal> allocation = new LinkedHashMap<>();
        holdings.forEach((ticker, quantity) -> allocation.put(ticker,
                percentOf(prices.get(ticker).multiply(BigDecimal.valueOf(quantity)), totalValue)));
        allocation.put("cash", percentOf(cash, totalValue));
        return allocation;
    }

    /**
     * Buys shares at the current price. A buy that breaks a trading rule is rejected, leaving the account unchanged.
     */
    public TradeOutcome buy(String ticker, int quantity, Map<String, BigDecimal> prices) {
        if (!prices.containsKey(ticker) || quantity < 1) {
            return rejected("Could not buy " + quantity + " " + ticker);
        }
        BigDecimal price = prices.get(ticker);
        BigDecimal cost = money(price.multiply(BigDecimal.valueOf(quantity)));
        BigDecimal totalValue = totalValue(prices);
        if (cash.subtract(cost).compareTo(MIN_CASH.multiply(totalValue)) < 0) {
            return rejected("Could not buy " + quantity + " " + ticker + " for " + cost.toPlainString()
                    + ": it would leave less than " + formatPercent(MIN_CASH) + " of the total value in cash");
        }
        BigDecimal position = price.multiply(BigDecimal.valueOf(holdings.getOrDefault(ticker, 0) + quantity));
        if (position.compareTo(MAX_POSITION.multiply(totalValue)) > 0) {
            return rejected("Could not buy " + quantity + " " + ticker + ": it would put more than "
                    + formatPercent(MAX_POSITION) + " of the total value in " + ticker);
        }

        Map<String, Integer> updated = new LinkedHashMap<>(holdings);
        updated.merge(ticker, quantity, Integer::sum);
        return new TradeOutcome(new Account(money(cash.subtract(cost)), updated),
                "Bought " + quantity + " " + ticker + " at " + price.toPlainString());
    }

    /**
     * Sells shares held at the current price. Selling more than is held is rejected, leaving the account unchanged.
     */
    public TradeOutcome sell(String ticker, int quantity, Map<String, BigDecimal> prices) {
        int held = holdings.getOrDefault(ticker, 0);
        if (!prices.containsKey(ticker) || quantity < 1 || quantity > held) {
            return rejected("Could not sell " + quantity + " " + ticker + ", holding " + held);
        }
        BigDecimal price = prices.get(ticker);
        Map<String, Integer> updated = new LinkedHashMap<>(holdings);
        if (held == quantity) {
            updated.remove(ticker);
        } else {
            updated.put(ticker, held - quantity);
        }
        BigDecimal proceeds = money(price.multiply(BigDecimal.valueOf(quantity)));
        return new TradeOutcome(new Account(money(cash.add(proceeds)), updated),
                "Sold " + quantity + " " + ticker + " at " + price.toPlainString());
    }

    private TradeOutcome rejected(String message) {
        return new TradeOutcome(this, message);
    }
}
