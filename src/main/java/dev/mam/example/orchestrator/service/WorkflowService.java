package dev.mam.example.orchestrator.service;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.netflix.conductor.client.http.WorkflowClient;
import com.netflix.conductor.client.spring.ClientProperties;
import com.netflix.conductor.common.metadata.workflow.StartWorkflowRequest;
import com.netflix.conductor.common.run.Workflow;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@AllArgsConstructor
@Service
@Slf4j
public class WorkflowService {
    private static final String WORKFLOW_NAME = "agentic_stock_trader_autonomous";

    private final WorkflowClient workflowClient;

    private final ClientProperties clientProperties;

    private final ObjectMapper objectMapper;

    public String startWorkflow(String... args) {
        log.info("Starting workflow with arguments: {}", (Object) args);

        StartWorkflowRequest request = new StartWorkflowRequest();
        request.setName(WORKFLOW_NAME);
        request.setVersion(1);
        request.setInput(Map.of(
                "instructions", args.length > 0 ? String.join(" ", args) : "Trade actively to grow the account",
                "model", System.getenv().getOrDefault("DEFAULT_MODEL", "claude-haiku-5-5")));

        String workflowId = workflowClient.startWorkflow(request);
        log.info("Track the agent here: {}", uiHost(clientProperties.getRootUri()) + "/execution/" + workflowId);
        return workflowId;
    }

    public void awaitWorkflow(String workflowId) throws InterruptedException {
        String lastTrade = "None yet";
        Workflow workflow = workflowClient.getWorkflow(workflowId, false);
        while (workflow.getStatus() == Workflow.WorkflowStatus.RUNNING) {
            Map<String, Object> v = workflow.getVariables();
            Object trade = v.get("last_trade");
            if (trade != null && !trade.equals(lastTrade)) {
                lastTrade = trade.toString();
                log.info("{} | cash: {} | total value: {} ({}%)", lastTrade,
                        v.get("balance"), v.get("total_value"), v.get("change_percent"));
            }
            Thread.sleep(Duration.ofSeconds(2));
            workflow = workflowClient.getWorkflow(workflowId, false);
        }
        log.info("Agent {}: {}", workflow.getStatus(),
                objectMapper
                        .writerWithDefaultPrettyPrinter()
                        .writeValueAsString(workflow.getOutput()));
    }

    public void shutdownWorkflow(String workflowId) {
        Objects.requireNonNull(workflowId, "workflowId must not be null");
        if (workflowClient.getWorkflow(workflowId, false).getStatus() != Workflow.WorkflowStatus.RUNNING) {
            return;
        }
        log.info("Stopping the agent...");
        workflowClient.terminateWorkflow(workflowId, "Stopped with Ctrl+C");
    }

    private static String uiHost(String serverUrl) {
        return serverUrl.replaceAll("/+$", "").replaceAll("/api$", "");
    }

}
