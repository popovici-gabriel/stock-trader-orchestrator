package dev.mam.example.orchestrator.workers;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import com.netflix.conductor.common.metadata.tasks.Task;
import com.netflix.conductor.common.metadata.tasks.TaskResult;
import com.netflix.conductor.sdk.workflow.executor.task.AnnotatedWorker;

import dev.mam.example.orchestrator.config.MarketData;
import dev.mam.example.orchestrator.config.PriceHistoryProperties;
import dev.mam.example.orchestrator.service.PriceHistory;
import dev.mam.example.orchestrator.model.InstrumentPrice;
import dev.mam.example.orchestrator.model.MarketRequest;
import dev.mam.example.orchestrator.model.TradeRequest;

/**
 * Runs the workers through the Conductor SDK's own input binding, with the loosely typed values a real task carries
 * (JSON numbers as {@code Integer}/{@code Double}, as written in the workflow definition).
 */
class WorkersTest {

    @Test
    void buyStock_bindsLooseJsonInputAndWritesTypedOutput() throws Exception {
        BuyStockWorker worker = new BuyStockWorker();
        Task task = task(Map.of(
                "ticker", "aapl",
                "quantity", 2.0,
                "prices", Map.of("AAPL", 230.5, "MSFT", 400),
                "balance", 5000,
                "portfolio", Map.of("MSFT", 1)));

        TaskResult result = execute(worker, "buy", TradeRequest.class, task);

        assertThat(result.getReasonForIncompletion()).isNull();
        assertThat(result.getStatus()).isEqualTo(TaskResult.Status.COMPLETED);
        assertThat(result.getOutputData()).containsOnlyKeys("balance", "portfolio", "message");
        assertThat(result.getOutputData().get("balance")).isEqualTo(new BigDecimal("4539.00"));
        assertThat(result.getOutputData().get("portfolio")).isEqualTo(Map.of("MSFT", 1, "AAPL", 2));
        assertThat(result.getOutputData().get("message")).isEqualTo("Bought 2 AAPL at 230.5");
    }

    @Test
    void sellStock_withMissingTicker_isRejectedInsteadOfFailingTheTask() throws Exception {
        SellStockWorker worker = new SellStockWorker();
        Task task = task(Map.of("quantity", 1, "prices", Map.of("AAPL", 100), "balance", 100, "portfolio", Map.of()));

        TaskResult result = execute(worker, "sell", TradeRequest.class, task);

        assertThat(result.getStatus()).isEqualTo(TaskResult.Status.COMPLETED);
        assertThat(result.getOutputData().get("message")).isEqualTo("Could not sell 1 , holding 0");
    }

    @Test
    void updateMarket_onFirstTurn_startsFromConfiguredPricesAndUsesSnakeCaseKeys() throws Exception {
        PriceHistory priceHistory = new PriceHistory(new PriceHistoryProperties(10));
        UpdateMarketWorker worker = new UpdateMarketWorker(
                new MarketData(List.of(new InstrumentPrice("AAPL", new BigDecimal("100.00")))), priceHistory);
        Task task = task(Map.of("prices", Map.of(), "portfolio", Map.of(), "balance", 1000, "starting_balance", 1000));

        TaskResult result = execute(worker, "update", MarketRequest.class, task);

        assertThat(result.getOutputData()).containsOnlyKeys("prices", "total_value", "change_percent", "allocation");
        assertThat(result.getOutputData().get("prices")).asInstanceOf(InstanceOfAssertFactories.MAP)
                .containsOnlyKeys("AAPL");
        assertThat(result.getOutputData().get("total_value")).isEqualTo(new BigDecimal("1000.00"));
        assertThat(result.getOutputData().get("allocation")).isEqualTo(Map.of("cash", new BigDecimal("100.0")));
        assertThat(priceHistory.get("AAPL")).hasSize(1);
    }

    private static Task task(Map<String, Object> input) {
        Task task = new Task();
        task.setTaskId("task-1");
        task.setStatus(Task.Status.IN_PROGRESS);
        task.setInputData(input);
        return task;
    }

    private static TaskResult execute(Object worker, String method, Class<?> inputType, Task task) throws Exception {
        Method workerMethod = worker.getClass().getMethod(method, inputType);
        return new AnnotatedWorker("test", workerMethod, worker).execute(task);
    }
}
