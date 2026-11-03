package dev.mam.example.orchestrator.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.netflix.conductor.client.http.MetadataClient;
import com.netflix.conductor.client.http.WorkflowClient;
import com.netflix.conductor.client.spring.ClientProperties;
import com.netflix.conductor.common.metadata.workflow.StartWorkflowRequest;

import dev.mam.example.orchestrator.config.AccountProperties;
import dev.mam.example.orchestrator.config.LlmProperties;
import dev.mam.example.orchestrator.config.McpProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class WorkflowServiceTest {

    @Test
    void startWorkflow_sendsTypedInputUnderTheWorkflowParameterNames() {
        WorkflowClient workflowClient = mock(WorkflowClient.class);
        ClientProperties clientProperties = mock(ClientProperties.class);
        when(clientProperties.getRootUri()).thenReturn("https://conductor.example/api");
        when(workflowClient.startWorkflow(any(StartWorkflowRequest.class))).thenReturn("wf-1");
        WorkflowService service = new WorkflowService(workflowClient, mock(MetadataClient.class), clientProperties,
                JsonMapper.builder().build(), new LlmProperties("Claude", "some-model"),
                new AccountProperties(new BigDecimal("5000")), new McpProperties("http://mcp.example/mcp"));

        String workflowId = service.startWorkflow("buy", "tech");

        ArgumentCaptor<StartWorkflowRequest> request = ArgumentCaptor.forClass(StartWorkflowRequest.class);
        verify(workflowClient).startWorkflow(request.capture());
        assertThat(workflowId).isEqualTo("wf-1");
        assertThat(request.getValue().getInput())
                .containsOnlyKeys("instructions", "initial_balance", "llmProvider", "model", "mcp_server_url")
                .containsEntry("instructions", "buy tech")
                .containsEntry("llmProvider", "Claude")
                .containsEntry("model", "some-model")
                .containsEntry("mcp_server_url", "http://mcp.example/mcp");
        assertThat(request.getValue().getInput().get("initial_balance")).hasToString("5000");
    }

    @Test
    void workflowDefinition_callsPriceHistoryAfterTheDecisionWithoutAffectingTheFlow() throws Exception {
        String json = new String(getClass().getResourceAsStream("/agentic_stock_trader_workflow.json").readAllBytes(),
                StandardCharsets.UTF_8);
        JsonNode loop = JsonMapper.builder().build().readTree(json).get("tasks").get(1).get("loopOver");

        List<String> refs = loop.valueStream().map(task -> task.get("taskReferenceName").asString()).toList();
        JsonNode call = loop.get(refs.indexOf("get_price_history_ref"));

        assertThat(refs).containsExactly("update_market_ref", "record_market_ref", "decide_trade_ref",
                "get_price_history_ref", "execute_decision_ref");
        assertThat(call.get("type").asString()).isEqualTo("CALL_MCP_TOOL");
        assertThat(call.get("optional").asBoolean()).isTrue();
        assertThat(call.get("inputParameters").get("method").asString()).isEqualTo("get_price_history");
        assertThat(call.get("inputParameters").get("arguments").get("ticker").asString())
                .isEqualTo("${decide_trade_ref.output.result.ticker}");
        assertThat(json.split("get_price_history_ref\\.output", -1)).hasSize(1);
    }
}
