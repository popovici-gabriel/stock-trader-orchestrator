package dev.mam.example.orchestrator.workers;

import static dev.mam.example.orchestrator.model.TradingSupport.money;
import static dev.mam.example.orchestrator.model.TradingSupport.percentOf;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Component;

import com.netflix.conductor.common.metadata.tasks.Task;
import com.netflix.conductor.common.metadata.tasks.TaskResult;
import com.netflix.conductor.sdk.workflow.task.WorkerTask;

import dev.mam.example.orchestrator.config.MarketData;
import dev.mam.example.orchestrator.model.InstrumentPrice;
import dev.mam.example.orchestrator.model.TradingSupport;

/**
 * Simulated market: each price moves by up to 5% per turn. Returns the account's value and allocation.
 */
@Component
public class UpdateMarketWorker {

    private final MarketData marketData;

    UpdateMarketWorker(MarketData marketData) {
        this.marketData = marketData;
    }

    @WorkerTask(value = "update_market")
    public TaskResult update(Task task) {
        Map<String, Object> input = task.getInputData();
        Map<String, BigDecimal> current = TradingSupport.toPrices(input.get("prices"));
        if (current.isEmpty()) {
            current = new LinkedHashMap<>();
            for (InstrumentPrice start : marketData.startingPrices()) {
                current.put(start.instrument(), start.price());
            }
        }
        Map<String, Integer> portfolio = TradingSupport.toPortfolio(input.get("portfolio"));
        BigDecimal balance = TradingSupport.toDecimal(input.get("balance"));
        BigDecimal startingBalance = TradingSupport.toDecimal(input.get("starting_balance"));

        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        current.forEach((ticker, price) -> prices.put(ticker, money(price.multiply(randomMove()))));

        BigDecimal totalValue = money(TradingSupport.totalValue(balance, portfolio, prices));
        BigDecimal changePercent = percentOf(totalValue.subtract(startingBalance), startingBalance);
        Map<String, BigDecimal> allocation = new LinkedHashMap<>();
        portfolio.forEach((ticker, quantity) -> allocation.put(ticker,
                percentOf(prices.get(ticker).multiply(BigDecimal.valueOf(quantity)), totalValue)));
        allocation.put("cash", percentOf(balance, totalValue));

        TaskResult result = new TaskResult(task);
        result.setStatus(TaskResult.Status.COMPLETED);
        result.addOutputData("prices", prices);
        result.addOutputData("total_value", totalValue);
        result.addOutputData("change_percent", changePercent);
        result.addOutputData("allocation", allocation);
        return result;
    }

    /**
     * A random multiplier between 0.9500 and 1.0500.
     */
    private static BigDecimal randomMove() {
        return BigDecimal.valueOf(9500 + ThreadLocalRandom.current().nextInt(1001), 4);
    }
}
