package dev.mam.example.orchestrator.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Rounding and formatting helpers for money and percentages, which are {@link BigDecimal}.
 */
public final class TradingSupport {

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
}
