---
description: 'How to make HTTP calls from a Java Spring Boot service.'
applyTo: '**/*.java, **/application*.yml, **/application*.yaml, **/pom.xml'
---

# MaM Spring Boot HTTP Clients

## Client Selection

- For synchronous HTTP requests, use Spring `RestClient` through `hammer-restclient`.
- Configure every outbound destination as a named client under `hammer.restclient.spec`.
- Create clients through Hammer's `RestClientBuilderFactory`; do not instantiate an unconfigured `RestClient.Builder` directly.
- When maintaining existing `RestTemplate` code, prefer a migration path to `RestClient`.
- Existing `WebClient` usage can stay in place unless there is a specific reason to simplify it.
- Use `WebClient` for reactive or strongly parallelizable use cases only when that complexity is justified.

```xml
<dependency>
    <groupId>com.unitedinternet.mam.hammer</groupId>
    <artifactId>hammer-restclient</artifactId>
</dependency>
```

```yaml
hammer:
  restclient:
    spec:
      billing:
        base-url: "https://billing.internal"
      partner-api:
        base-url: "https://api.partner.example"
        # External service: the defaults are tuned for low-latency data-center
        # traffic, so increase the timeouts deliberately.
        connection-manager:
          connection:
            connect-timeout: 500ms
        request:
          response-timeout: 4s
```

```java
import com.unitedinternet.mam.hammer.restclient.RestClientBuilderFactory;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class BillingClient {

    private final RestClient restClient;

    public BillingClient(RestClientBuilderFactory factory) {
        this.restClient = factory.builderFor("billing").build();
    }
}
```

The `base-url` property marks a named client as configured and is mandatory.
Hammer validates the configuration at application startup.

Note that the configuration structure and property names of `hammer-restclient` differ from `hammer-webclient`; do not mix the
two schemas.

## Connector Rules

- Do not call Apache HttpClient directly from application code.
- Avoid client-side load balancing.
- Prefer Hammer-provided client integrations over hand-rolled connector tuning or custom connector beans.
- Keep Hammer's defaults for connection pools and timeouts unless the downstream service's latency, traffic, or network path
  requires an explicit override.
- Increase `request.response-timeout` and
  `connection-manager.connection.connect-timeout` deliberately for slow or external services; the defaults target low-latency
  data-center internal traffic.
- Use `connection-manager.ssl.bundle` only when JDK trust-store defaults are insufficient or client-certificate authentication is
  required.
- Configure either `auth.basic` or `auth.bearer` when authentication is needed; do not configure both.
- Enable retries only for calls that are safe to repeat. Only idempotent methods are retried, and retries are disabled by
  default.
- Keep `request.protocol-upgrade-enabled` disabled unless compatibility with the downstream proxy or server has been verified.
- Do not add new code with `RestTemplate`; it is on a formal deprecation path (deprecated in Spring Framework 7.1, removed in
  Spring Framework 8).

## Troubleshooting

- For targeted troubleshooting, set the Apache HttpComponents loggers to `DEBUG`: `org.apache.hc.client5.http`,
  `org.apache.hc.client5.http.headers`, and `org.apache.hc.client5.http.wire`.
- Do not enable header or wire logging broadly in production because it can expose credentials, sensitive headers, and payloads.

## Large Payloads

- Do not use convenience methods that buffer large downloads fully into memory.
- For large downloads, stream with `InputStream`-style handling.
- For large responses produced by your service, write directly to the servlet response or use a streaming-capable stack
  intentionally.

## Avoid These Patterns

- Do not introduce `java.net.http.HttpClient` for normal Spring Boot HTTP integration work unless there is an explicit
  repository-level exception.

See the [Hammer RestClient README](https://git.mam.dev/mam-java-common/hammer/-/blob/main/hammer-restclient/README.adoc)
for the complete configuration reference.
