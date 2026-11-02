package dev.mam.example.orchestrator.resource;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;

import dev.mam.example.orchestrator.service.PriceHistory;
import dev.mam.example.orchestrator.service.WorkflowService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "conductor.client.key-id=test", "conductor.client.secret=test", "conductor.client.root-uri=http://localhost:1/api"
})
class PriceHistoryMcpEndpointIT {

    private static final String SESSION_HEADER = "Mcp-Session-Id";

    @LocalServerPort
    private int port;

    @Autowired
    private PriceHistory priceHistory;

    @MockitoBean
    private WorkflowService workflowService;

    @Test
    void getPriceHistory_isCallableThroughTheMcpEndpoint() {
        priceHistory.record(Map.of("AAPL", new BigDecimal("10.00")));
        priceHistory.record(Map.of("AAPL", new BigDecimal("11.00")));
        RestClient client = RestClient.create("http://localhost:" + port);

        ResponseEntity<String> initialize = post(client, null, """
                {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18",
                "capabilities":{},"clientInfo":{"name":"test","version":"1"}}}""");
        String session = initialize.getHeaders().getFirst(SESSION_HEADER);
        ResponseEntity<String> tools = post(client, session, """
                {"jsonrpc":"2.0","id":2,"method":"tools/list"}""");
        ResponseEntity<String> call = post(client, session, """
                {"jsonrpc":"2.0","id":3,"method":"tools/call",
                "params":{"name":"get_price_history","arguments":{"ticker":"aapl"}}}""");

        assertThat(initialize.getBody()).contains("stock-trader-price-history");
        assertThat(tools.getBody()).contains("get_price_history");
        assertThat(call.getBody()).contains("10.00").contains("11.00");
    }

    private static ResponseEntity<String> post(RestClient client, String session, String body) {
        return client.post().uri("/mcp")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .headers(headers -> {
                    if (session != null) {
                        headers.set(SESSION_HEADER, session);
                    }
                })
                .body(body)
                .retrieve()
                .toEntity(String.class);
    }
}
