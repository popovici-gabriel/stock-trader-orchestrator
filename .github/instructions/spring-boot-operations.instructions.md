---
description: 'Operational behavior for a Java Spring Boot service, especially graceful shutdown, JVM warmup, scheduling, caching, resilience patterns, and load-testing expectations.'
applyTo: '**/*.java, **/application.yml, **/application.yaml, **/pom.xml'
---

# MaM Spring Boot Operations

## Graceful Shutdown

- Neo services use graceful shutdown by default. Keep that behavior unless a repository documents a different runtime contract.
- Ensure the Kubernetes readiness probe interval is shorter than the configured graceful shutdown delay.
- Express shutdown timing as ISO-8601 durations.

## JVM Warmup

- Consider `neo-warmup` for services that suffer from slow first requests or expensive lazy initialization.
- Warmup calls should happen before readiness turns true.
- Keep warmup traffic controlled and serial to avoid loading downstream systems during startup.

## Scheduling

- Use Spring's scheduling support such as `@Scheduled` when a task should run independently on each node.
- Make schedules configurable for operations when the run cadence may need tuning.
- Use application-external scheduling (like Kubernetes CronJobs) when a task should run exactly once.
- Do not introduce Quartz or another clustered scheduler without an explicit architecture-level reason.

## Caching

- Avoid application-level caches by default and justify them with measured need.
- For local caches, prefer Spring Cache with Caffeine. Keep other caching implementations only where the repository already standardizes on it.
- For shared caches, prefer Redis when a system-level cache is truly necessary.
- Expose cache hit and miss metrics and check whether the cache is effective.

## Resilience Patterns

- Prefer the simplest effective bulkhead strategy first.
- Use `resilience4j` `@Bulkhead` annotations when connection-pool limits are not enough.
- Measure rejected calls as metrics. Do not turn every rejection into an alert.

```java
@Bulkhead(name = "billing")
public Invoice fetchInvoice(String invoiceId) {
    return billingClient.fetch(invoiceId);
}
```

## Load Testing

- Do not run heavy load tests as a standard CI step in shared QA environments.
- Use a dedicated environment or a local setup that can actually saturate the service under test so the client side is not the bottleneck.

## Avoid These Choices

- Do not introduce Hystrix or Sentinel.
- Do not rely on HTTP/2 multiplexing without an explicit resilience strategy.
- Do not add invasive decorator-heavy circuit breaker frameworks when annotation-based or pool-based controls are sufficient.
