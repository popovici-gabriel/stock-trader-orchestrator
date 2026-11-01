package dev.mam.example.orchestrator.workers;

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

/**
 * Sells shares the account holds at the current price.
 */
@Component
public class SellStockWorker {

    @WorkerTask(value = "sell_stock")
    public TaskResult sell(Task task) {
        Map<String, Object> input = task.getInputData();
        String ticker = toTicker(input.get("ticker"));
        int quantity = toInt(input.get("quantity"));
        Map<String, BigDecimal> prices = toPrices(input.get("prices"));
        BigDecimal balance = toDecimal(input.get("balance"));
        Map<String, Integer> portfolio = toPortfolio(input.get("portfolio"));

        int held = portfolio.getOrDefault(ticker, 0);
        if (!prices.containsKey(ticker) || quantity < 1 || quantity > held) {
            return completed(task, balance, portfolio, "Could not sell " + quantity + " " + ticker + ", holding " + held);
        }
        BigDecimal price = prices.get(ticker);
        Map<String, Integer> updated = new LinkedHashMap<>(portfolio);
        if (held == quantity) {
            updated.remove(ticker);
        } else {
            updated.put(ticker, held - quantity);
        }
        BigDecimal proceeds = money(price.multiply(BigDecimal.valueOf(quantity)));
        return completed(task, money(balance.add(proceeds)), updated,
                "Sold " + quantity + " " + ticker + " at " + price.toPlainString());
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
