package dev.mam.example.orchestrator.resource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnWebApplication
public class ExampleController {

    @Value("${spring.application.name}")
    private String applicationName;

    @GetMapping("/")
    public String indexGet() {
        return applicationName;
    }
}
