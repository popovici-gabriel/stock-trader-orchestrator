---
description: 'How Java Spring Boot services represent, produce, and consume RFC 9457 Problem Details using Neo Problem.'
applyTo: '**/*.java, **/pom.xml'
---

# MaM Spring Boot Problem Details

## API Error Contracts

- Represent HTTP API errors as RFC 9457 Problem Details instead of creating a custom error response format.
- Use stable, documented problem type URIs. A problem type and its HTTP status form one contract; do not reuse the same type with different status codes.
- Treat the problem type as the decisive machine-readable attribute. Clients must treat the title, detail, instance, and extension attributes as optional diagnostic information.
- Do not include secrets, PII, internal hostnames, stack traces, or other sensitive implementation details in a problem response.

## Neo Problem

- Prefer Neo Problem over introducing another Problem Details model.
- For Spring MVC integration, use `neo-problem-springmvc`; do not depend only on the framework-independent `neo-problem` module and then reimplement its web integration.
- Use `ProblemType` implementations for application-specific problem types. Define related types centrally, typically as an enum.
- Keep transport concerns close to the web layer. Map domain or application exceptions to problems in an `@ControllerAdvice` or another web adapter instead of throwing `ProblemException` from domain logic.
- Use the provided Neo Problem advice or auto-configuration where available rather than duplicating generic exception handling.

## Downstream Problems

- Consume a downstream Problem Details response only to classify the integration failure. Translate it into the service's own exception or problem type at the integration boundary.
- Never expose a received problem, raw provider response, or client exception directly as the service's own HTTP response. This leaks internal contracts and can disclose sensitive information.
- Do not copy downstream title, detail, instance, extension attributes, or exception messages into a public problem response unless each value is explicitly known to be safe and part of the service's contract.

See the [Neo Problem README](https://git.mam.dev/mam-java-common/neo/-/blob/main/neo-problem/README.adoc)
and the [Neo Problem Spring MVC README](https://git.mam.dev/mam-java-common/neo/-/blob/main/neo-problem-springmvc/README.adoc)
for the complete API and framework integration reference.
