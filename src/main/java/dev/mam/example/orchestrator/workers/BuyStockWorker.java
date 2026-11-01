package dev.mam.example.orchestrator.workers;

import static dev.mam.example.orchestrator.model.TradingSupport.MAX_POSITION;
import static dev.mam.example.orchestrator.model.TradingSupport.MIN_CASH;
import static dev.mam.example.orchestrator.model.TradingSupport.money;
import static dev.mam.example.orchestrator.model.TradingSupport.toDecimal;
import static dev.mam.example.orchestrator.model.TradingSupport.toInt;
import static dev.mam.example.orchestrator.model.TradingSupport.toPortfolio;
import static dev.mam.example.orchestrator.model.TradingSupport.toPrices;
import static dev.mam.example.orchestrator.model.TradingSupport.toTicker;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.netflix.conductor.common.metadata.tasks.Task;
import com.netflix.conductor.common.metadata.tasks.TaskResult;
import com.netflix.conductor.sdk.workflow.task.WorkerTask;

import dev.mam.example.orchestrator.model.TradingSupport;

/**
 * Buys shares at the current price. Rejects any buy that would leave less than 10% of the total value
 * in cash, or put more than 40% of it in one stock; the rejection is reported back to the agent.
 */
@Component
public class BuyStockWorker {

    @WorkerTask(value = "buy_stock")
    public TaskResult buy(Task task) {
        Map<String, Object> input = task.getInputData();
        String ticker = toTicker(input.get("ticker"));
        int quantity = toInt(input.get("quantity"));
        Map<String, BigDecimal> prices = toPrices(input.get("prices"));
        BigDecimal balance = toDecimal(input.get("balance"));
        Map<String, Integer> portfolio = toPortfolio(input.get("portfolio"));

        if (!prices.containsKey(ticker) || quantity < 1) {
            return completed(task, balance, portfolio, "Could not buy " + quantity + " " + ticker);
        }
        BigDecimal price = prices.get(ticker);
        BigDecimal cost = money(price.multiply(BigDecimal.valueOf(quantity)));
        BigDecimal totalValue = TradingSupport.totalValue(balance, portfolio, prices);
        if (balance.subtract(cost).compareTo(MIN_CASH.multiply(totalValue)) < 0) {
            return completed(task, balance, portfolio, "Could not buy " + quantity + " " + ticker + " for "
                    + cost.toPlainString() + ": it would leave less than " + TradingSupport.formatPercent(MIN_CASH)
                    + " of the total value in cash");
        }
        BigDecimal position = price.multiply(BigDecimal.valueOf(portfolio.getOrDefault(ticker, 0) + quantity));
        if (position.compareTo(MAX_POSITION.multiply(totalValue)) > 0) {
            return completed(task, balance, portfolio, "Could not buy " + quantity + " " + ticker
                    + ": it would put more than " + TradingSupport.formatPercent(MAX_POSITION)
                    + " of the total value in " + ticker);
        }

        Map<String, Integer> updated = new LinkedHashMap<>(portfolio);
        updated.merge(ticker, quantity, Integer::sum);
        return completed(task, money(balance.subtract(cost)), updated,
                "Bought " + quantity + " " + ticker + " at " + price.toPlainString());
    }

    private static TaskResult completed(Task task, BigDecimal balance, Map<String, Integer> portfolio, String message) {
        TaskResult result = new TaskResult(task);
        result.setStatus(TaskResult.Status.COMPLETED);
        result.addOutputData("balance", balance);
        result.addOutputData("portfolio", portfolio);
        result.addOutputData("message", message);
        return result;
    }
}
