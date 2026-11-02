package dev.mam.example.orchestrator.workers;

import org.springframework.stereotype.Component;

import com.netflix.conductor.sdk.workflow.task.WorkerTask;

import dev.mam.example.orchestrator.model.TradeRequest;
import dev.mam.example.orchestrator.model.TradeResult;

/**
 * Sells shares the account holds at the current price.
 */
@Component
public class SellStockWorker {

    @WorkerTask(value = "sell_stock")
    public TradeResult sell(TradeRequest request) {
        return TradeResult.of(request.account().sell(request.ticker(), request.quantity(), request.prices()));
    }
}
