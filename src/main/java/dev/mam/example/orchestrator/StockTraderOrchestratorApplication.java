package dev.mam.example.orchestrator;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

@SpringBootApplication
public class StockTraderOrchestratorApplication implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(StockTraderOrchestratorApplication.class);

    static void main(String[] args) {
        new SpringApplicationBuilder(StockTraderOrchestratorApplication.class)
                .web(WebApplicationType.NONE)
                .run(args);
    }

    @Override
    public void run(String... args) {
        LOG.info("Running with {} argument(s): {}", args.length, Arrays.toString(args));
    }

}
