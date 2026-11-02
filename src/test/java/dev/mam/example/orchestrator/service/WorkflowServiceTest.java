package dev.mam.example.orchestrator.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.netflix.conductor.client.http.MetadataClient;
import com.netflix.conductor.client.http.WorkflowClient;
import com.netflix.conductor.client.spring.ClientProperties;
import com.netflix.conductor.common.metadata.workflow.StartWorkflowRequest;

import dev.mam.example.orchestrator.config.AccountProperties;
import dev.mam.example.orchestrator.config.LlmProperties;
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
                new AccountProperties(new BigDecimal("5000")));

        String workflowId = service.startWorkflow("buy", "tech");

        ArgumentCaptor<StartWorkflowRequest> request = ArgumentCaptor.forClass(StartWorkflowRequest.class);
        verify(workflowClient).startWorkflow(request.capture());
        assertThat(workflowId).isEqualTo("wf-1");
        assertThat(request.getValue().getInput())
                .containsOnlyKeys("instructions", "initial_balance", "llmProvider", "model")
                .containsEntry("instructions", "buy tech")
                .containsEntry("llmProvider", "Claude")
                .containsEntry("model", "some-model");
        assertThat(request.getValue().getInput().get("initial_balance")).hasToString("5000");
    }
}
