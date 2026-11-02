package dev.mam.example.orchestrator.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.mam.example.orchestrator.resource.ExampleController;
import dev.mam.example.orchestrator.service.WorkflowService;

@WebMvcTest(ExampleController.class)
@Import(WebSecurityConfig.class)
class WebSecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WorkflowService workflowService;

    @Test
    void mcpEndpoint_isNotBlockedBySecurityAndNeedsNoCsrfToken() throws Exception {
        // No MCP handler in this slice, so a request that passes security ends up as 404, not 401/403.
        mockMvc.perform(post("/mcp").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void otherPaths_stayDenied() throws Exception {
        mockMvc.perform(get("/other")).andExpect(status().is4xxClientError());
        mockMvc.perform(post("/other").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }
}
