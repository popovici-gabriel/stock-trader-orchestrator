package dev.mam.example.orchestrator.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.netflix.conductor.client.http.MetadataClient;
import com.netflix.conductor.client.http.WorkflowClient;
import com.netflix.conductor.client.spring.ClientProperties;
import com.netflix.conductor.common.metadata.workflow.StartWorkflowRequest;
import com.netflix.conductor.common.metadata.workflow.WorkflowDef;
import com.netflix.conductor.common.run.Workflow;

import dev.mam.example.orchestrator.config.AccountProperties;
import dev.mam.example.orchestrator.config.LlmProperties;
import dev.mam.example.orchestrator.config.McpProperties;
import dev.mam.example.orchestrator.model.TraderWorkflowInput;
import dev.mam.example.orchestrator.model.TradingProgress;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@AllArgsConstructor
@Service
@Slf4j
public class WorkflowService {
    private static final String WORKFLOW_NAME = "agentic_stock_trader_autonomous";

    private static final String WORKFLOW_DEF_RESOURCE = "/agentic_stock_trader_workflow.json";

    private final WorkflowClient workflowClient;

    private final MetadataClient metadataClient;

    private final ClientProperties clientProperties;

    private final ObjectMapper objectMapper;

    private final LlmProperties llmProperties;

    private final AccountProperties accountProperties;

    private final McpProperties mcpProperties;
    public void registerWorkflowDef() {
        try (InputStream in = WorkflowService.class.getResourceAsStream(WORKFLOW_DEF_RESOURCE)) {
            WorkflowDef def = objectMapper.readValue(in, WorkflowDef.class);
            metadataClient.updateWorkflowDefs(List.of(def));
            log.info("Registered workflow definition {} v{}", def.getName(), def.getVersion());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + WORKFLOW_DEF_RESOURCE, e);
        }
    }

    public String startWorkflow(String... args) {
        log.info("Starting workflow with arguments: {}", (Object) args);

        StartWorkflowRequest request = new StartWorkflowRequest();
        request.setName(WORKFLOW_NAME);
        request.setVersion(1);
        request.setInput(objectMapper.convertValue(new TraderWorkflowInput(
                args.length > 0 ? String.join(" ", args) : "Trade actively to grow the account",
                accountProperties.initialBalance(),
                llmProperties.provider(),
                llmProperties.model(),
                mcpProperties.serverUrl()), new TypeReference<>() {
        }));

        String workflowId = workflowClient.startWorkflow(request);
        log.info("Track the agent here: {}", uiHost(clientProperties.getRootUri()) + "/execution/" + workflowId);
        return workflowId;
    }

    public void awaitWorkflow(String workflowId) throws InterruptedException {
        String lastTrade = "None yet";
        Workflow workflow = workflowClient.getWorkflow(workflowId, false);
        while (workflow.getStatus() == Workflow.WorkflowStatus.RUNNING) {
            TradingProgress progress = objectMapper.convertValue(workflow.getVariables(), TradingProgress.class);
            if (progress.lastTrade() != null && !progress.lastTrade().equals(lastTrade)) {
                lastTrade = progress.lastTrade();
                log.info("{} | cash: {} | total value: {} ({}%)", lastTrade,
                        progress.balance(), progress.totalValue(), progress.changePercent());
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
