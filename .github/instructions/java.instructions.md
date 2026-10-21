---
description: 'Generic Java guidelines'
applyTo: '**/*.java, **/application.yml, **/application.yaml, **/pom.xml'
---

# MaM Java Guidelines

- Prefer the JDK first for common needs such as `java.time`, `UUID`, collections, and `Optional` before adding third-party helper libraries.
- Use Jackson as the default JSON library unless the repository already standardizes on another mapper.
- Avoid the usage of Lombok, Guava and Apache Commons, use JDK equivalents or Spring utilities instead.

## Web Stack Choice

- Default to Spring MVC on Tomcat for new HTTP services.
- Keep Jetty or Undertow only when the repository or platform already standardizes on them.
- Use WebFlux only when reactive composition or a BFF or API-gateway workload clearly benefits from it.
- Starting with Java 24, consider virtual threads on Spring MVC before choosing WebFlux only for concurrency.

## Module Dependencies

- In Spring Boot application modules, depend on starters rather than duplicating their transitive dependencies one by one.
- In shared libraries or sub-modules, do not use starters. Declare only the direct dependencies the library needs.
- Add extra dependencies only when the repository does not already provide the capability transitively.

## Service Architecture

- Follow hexagonal or similarly layered service boundaries.
- Keep transport code thin and move business rules into dedicated application or domain packages.
- Prefer package-based modularization inside a microservice over introducing extra modules without a clear need.
- Do not use `org.springframework.boot`, `net.oneandone.neo`, or `com.unitedinternet.mam.hammer` as the service base package.
