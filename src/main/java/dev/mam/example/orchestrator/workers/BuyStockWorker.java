package dev.mam.example.orchestrator.workers;

import org.springframework.stereotype.Component;

import com.netflix.conductor.sdk.workflow.task.WorkerTask;

import dev.mam.example.orchestrator.model.TradeRequest;
import dev.mam.example.orchestrator.model.TradeResult;

/**
 * Buys shares at the current price. Rejects any buy that would leave less than 10% of the total value
 * in cash, or put more than 40% of it in one stock; the rejection is reported back to the agent.
 */
@Component
public class BuyStockWorker {

    @WorkerTask(value = "buy_stock")
    public TradeResult buy(TradeRequest request) {
        return TradeResult.of(request.account().buy(request.ticker(), request.quantity(), request.prices()));
    }
}
