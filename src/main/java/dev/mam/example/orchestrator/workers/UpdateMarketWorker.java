package dev.mam.example.orchestrator.workers;

import static dev.mam.example.orchestrator.model.TradingSupport.money;
import static dev.mam.example.orchestrator.model.TradingSupport.percentOf;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Component;

import com.netflix.conductor.sdk.workflow.task.WorkerTask;

import dev.mam.example.orchestrator.config.MarketData;
import dev.mam.example.orchestrator.model.Account;
import dev.mam.example.orchestrator.model.InstrumentPrice;
import dev.mam.example.orchestrator.model.MarketRequest;
import dev.mam.example.orchestrator.model.MarketSnapshot;
import dev.mam.example.orchestrator.service.PriceHistory;

/**
 * Simulated market: each price moves by up to 5% per turn. Returns the account's value and allocation.
 */
@Component
public class UpdateMarketWorker {

    private final MarketData marketData;
    private final PriceHistory priceHistory;

    UpdateMarketWorker(MarketData marketData, PriceHistory priceHistory) {
        this.marketData = marketData;
        this.priceHistory = priceHistory;
    }

    @WorkerTask(value = "update_market")
    public MarketSnapshot update(MarketRequest request) {
        Map<String, BigDecimal> current = request.prices();
        if (current.isEmpty()) {
            current = new LinkedHashMap<>();
            for (InstrumentPrice start : marketData.startingPrices()) {
                current.put(start.instrument(), start.price());
            }
        }

        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        current.forEach((ticker, price) -> prices.put(ticker, money(price.multiply(randomMove()))));

        priceHistory.record(prices);

        Account account = request.account();
        BigDecimal totalValue = money(account.totalValue(prices));
        BigDecimal changePercent = percentOf(totalValue.subtract(request.startingBalance()), request.startingBalance());
        return new MarketSnapshot(prices, totalValue, changePercent, account.allocation(prices));
    }

    /**
     * A random multiplier between 0.9500 and 1.0500.
     */
    private static BigDecimal randomMove() {
        return BigDecimal.valueOf(9500 + ThreadLocalRandom.current().nextInt(1001), 4);
    }
}
