package dev.mam.example.orchestrator;

import java.time.Duration;
import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

@SpringBootApplication
public class StockTraderOrchestratorApplication implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(StockTraderOrchestratorApplication.class);

    static void main(String[] args) {
        var context = new SpringApplicationBuilder(StockTraderOrchestratorApplication.class)
                .web(WebApplicationType.NONE)
                .run(args);
        System.exit(SpringApplication.exit(context));
    }

    @Override
    public void run(String... args) {
        LOG.info(" >>> Running with argument(s): {}",  Arrays.toString(args));
        try {
            Thread.sleep(Duration.ofSeconds(5).toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.error("Thread was interrupted", e);
        }
        LOG.info(" <<< Exiting application");
    }

}
