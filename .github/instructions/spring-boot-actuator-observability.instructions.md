---
description: 'Required Spring Boot actuator and application observability'
applyTo: '**/*.java, **/application.yml, **/application.yaml'
---

# MaM Spring Boot Actuator and Observability

These instructions capture Neo/Hammer operational defaults. They are not generic Spring Boot defaults.

## Management Endpoints

- Keep Actuator endpoints on port `8081`.
- Do not override `management.server.port` in Hammer-based services unless the application does not use Hammer.
- Keep the Actuator base path at `/-system`.
- Do not use `management.server.port=8080`, and do not change `management.endpoints.web.base-path` or `management.server.base-path` without an explicit platform requirement.

## Endpoint Security and Probes

- Permit unauthenticated access only to `info`, `health`, and `prometheus`.
- Deny or explicitly authenticate all other Actuator endpoints.
- Use `:8081/-system/health/liveness` for liveness.
- Use `:8080/-system/readiness` for readiness when Hammer provides `neo-probes`.
- Do not use `/-system/health` as either liveness or readiness.
- Do not switch readiness to Spring Boot's built-in `:8081/-system/health/readiness` in Hammer services.

## Metrics

- Use Micrometer for custom metrics.
- Scrape metrics from `/-system/prometheus`, not from `/metrics`.
- Avoid high-cardinality labels such as customer IDs or free-form strings.
- Never put secrets or PII into metric labels.

```java
Counter.builder("outbound.requests")
        .tag("client", "billing")
        .register(meterRegistry)
        .increment();
```

## Logging and Tracing

- Log to stdout in JSON format.
- Use the SLF4J API with Spring Boot's default Logback backend unless the repository already documents a different logging backend.
- Use Spring Boot logging groups for multi-class log tuning.
- Prefer the OpenTelemetry JVM agent as the default tracing approach in MaM runtime environments.
- Use Micrometer Tracing only when code-level span customization is needed.

## Request Correlation

- Preserve the platform-provided request-correlation identifier in structured
  logs and configured outbound calls when one is available.
- Do not use request identifiers, raw URLs, customer identifiers, or other
  unbounded values as metric labels.
- Never log authorization headers, session identifiers, tokens, or other
  sensitive request data while troubleshooting correlation.
