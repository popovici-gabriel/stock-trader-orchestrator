package dev.mam.example.orchestrator;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import dev.mam.example.orchestrator.service.WorkflowService;

@SpringBootApplication
@ConfigurationPropertiesScan
public class StockTraderOrchestratorApplication implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(StockTraderOrchestratorApplication.class);

    private final WorkflowService workflowService;

    StockTraderOrchestratorApplication(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Override
    public void run(String... args) throws InterruptedException {
        LOG.info(" >>> Running with argument(s): {}", Arrays.toString(args));
        workflowService.registerWorkflowDef();
        String workflowId = workflowService.startWorkflow(args);
        Runtime.getRuntime().addShutdownHook(Thread.ofPlatform().unstarted(() -> {
            try {
                workflowService.shutdownWorkflow(workflowId);
            } catch (RuntimeException e) {
                LOG.warn("Workflow {} could not be stopped: {}", workflowId, e.getMessage());
            }
        }));
        workflowService.awaitWorkflow(workflowId);
        LOG.info(" <<< Exiting application");
    }

    static void main(String[] args) {
        var context = new SpringApplicationBuilder(StockTraderOrchestratorApplication.class)
                .web(WebApplicationType.SERVLET)
                .run(args);
        System.exit(SpringApplication.exit(context));
    }

}
