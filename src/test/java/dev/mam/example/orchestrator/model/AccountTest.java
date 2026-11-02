package dev.mam.example.orchestrator.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;

class AccountTest {

    private static final Map<String, BigDecimal> PRICES = Map.of("AAPL", new BigDecimal("100.00"));

    @Test
    void buy_withinRules_updatesCashAndHoldings() {
        Account account = new Account(new BigDecimal("1000.00"), Map.of());

        TradeOutcome outcome = account.buy("AAPL", 3, PRICES);

        assertThat(outcome.account().cash()).isEqualTo(new BigDecimal("700.00"));
        assertThat(outcome.account().holdings()).containsExactly(Map.entry("AAPL", 3));
        assertThat(outcome.message()).isEqualTo("Bought 3 AAPL at 100.00");
    }

    @Test
    void buy_leavingTooLittleCash_isRejectedAndAccountUnchanged() {
        Account account = new Account(new BigDecimal("1000.00"), Map.of());

        TradeOutcome outcome = account.buy("AAPL", 10, PRICES);

        assertThat(outcome.account()).isSameAs(account);
        assertThat(outcome.message()).contains("less than 10% of the total value in cash");
    }

    @Test
    void buy_exceedingMaxPosition_isRejected() {
        Account account = new Account(new BigDecimal("1000.00"), Map.of("AAPL", 4));

        TradeOutcome outcome = account.buy("AAPL", 2, PRICES);

        assertThat(outcome.account()).isSameAs(account);
        assertThat(outcome.message()).contains("more than 40% of the total value in AAPL");
    }

    @Test
    void buy_unknownTickerOrNonPositiveQuantity_isRejected() {
        Account account = new Account(new BigDecimal("1000.00"), Map.of());

        assertThat(account.buy("XYZ", 1, PRICES).message()).isEqualTo("Could not buy 1 XYZ");
        assertThat(account.buy("AAPL", 0, PRICES).message()).isEqualTo("Could not buy 0 AAPL");
    }

    @Test
    void sell_partOfHolding_reducesHoldingAndAddsProceeds() {
        Account account = new Account(new BigDecimal("500.00"), Map.of("AAPL", 5));

        TradeOutcome outcome = account.sell("AAPL", 2, PRICES);

        assertThat(outcome.account().cash()).isEqualTo(new BigDecimal("700.00"));
        assertThat(outcome.account().holdings()).containsExactly(Map.entry("AAPL", 3));
        assertThat(outcome.message()).isEqualTo("Sold 2 AAPL at 100.00");
    }

    @Test
    void sell_wholeHolding_removesTicker() {
        Account account = new Account(new BigDecimal("500.00"), Map.of("AAPL", 5));

        TradeOutcome outcome = account.sell("AAPL", 5, PRICES);

        assertThat(outcome.account().holdings()).isEmpty();
    }

    @Test
    void sell_moreThanHeld_isRejected() {
        Account account = new Account(new BigDecimal("500.00"), Map.of("AAPL", 1));

        TradeOutcome outcome = account.sell("AAPL", 2, PRICES);

        assertThat(outcome.account()).isSameAs(account);
        assertThat(outcome.message()).isEqualTo("Could not sell 2 AAPL, holding 1");
    }

    @Test
    void allocation_splitsTotalValueBetweenHoldingsAndCash() {
        Account account = new Account(new BigDecimal("600.00"), Map.of("AAPL", 4));

        assertThat(account.totalValue(PRICES)).isEqualByComparingTo("1000.00");
        assertThat(account.allocation(PRICES)).containsOnly(
                Map.entry("AAPL", new BigDecimal("40.0")), Map.entry("cash", new BigDecimal("60.0")));
    }
}
