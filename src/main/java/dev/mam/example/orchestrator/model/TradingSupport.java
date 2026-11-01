package dev.mam.example.orchestrator.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared constants and helpers for the trading workers. The workers are stateless: market prices,
 * the account balance and the portfolio live in the workflow variables and are passed in and out
 * of every task. All money and percentages are {@link BigDecimal}; share quantities are whole numbers.
 */
public final class TradingSupport {

    public static final Map<String, BigDecimal> STARTING_PRICES = Map.of(
            "AAPL", new BigDecimal("230.00"), "AMZN", new BigDecimal("190.00"),
            "GOOGL", new BigDecimal("170.00"), "MSFT", new BigDecimal("420.00"),
            "NVDA", new BigDecimal("120.00"), "TSLA", new BigDecimal("250.00"));

    // Trading rules, as fractions of the account's total value
    public static final BigDecimal MIN_CASH = new BigDecimal("0.10");
    public static final BigDecimal MAX_POSITION = new BigDecimal("0.40");

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private TradingSupport() {
    }

    public static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /** {@code part / whole} as a percentage with one decimal; zero when {@code whole} is zero. */
    public static BigDecimal percentOf(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return part.multiply(HUNDRED).divide(whole, 1, RoundingMode.HALF_UP);
    }

    public static String formatPercent(BigDecimal fraction) {
        return fraction.multiply(HUNDRED).stripTrailingZeros().toPlainString() + "%";
    }

    // JSON numbers arrive as Integer/Long/Double; go through the string form to avoid binary-double noise
    public static BigDecimal toDecimal(Object value) {
        if (value instanceof BigDecimal d) {
            return d;
        }
        if (value instanceof Number || value instanceof String) {
            try {
                return new BigDecimal(value.toString().trim());
            } catch (NumberFormatException e) {
                return BigDecimal.ZERO;
            }
        }
        return BigDecimal.ZERO;
    }

    public static int toInt(Object value) {
        return toDecimal(value).intValue();
    }

    public static String toTicker(Object value) {
        return value == null ? "" : value.toString().toUpperCase();
    }

    public static Map<String, BigDecimal> toPrices(Object value) {
        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            map.forEach((k, v) -> prices.put(k.toString(), toDecimal(v)));
        }
        return prices;
    }

    public static Map<String, Integer> toPortfolio(Object value) {
        Map<String, Integer> portfolio = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            map.forEach((k, v) -> portfolio.put(k.toString(), toInt(v)));
        }
        return portfolio;
    }

    public static BigDecimal totalValue(BigDecimal balance, Map<String, Integer> portfolio, Map<String, BigDecimal> prices) {
        BigDecimal total = balance;
        for (Map.Entry<String, Integer> holding : portfolio.entrySet()) {
            total = total.add(prices.get(holding.getKey()).multiply(BigDecimal.valueOf(holding.getValue())));
        }
        return total;
    }
}
