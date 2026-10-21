# Copilot instructions

## Build and test

- Use Java 25, as declared by `pom.xml`.
- Build the application with `mvn package`.
- Run the complete test suite with `mvn test`.
- Run one test class with `mvn -Dtest=ExampleControllerTest test` or `mvn -Dtest=ApplicationTests test`.
- Run one test method with `mvn -Dtest=ExampleControllerTest#testIndexGet test`.
- Start the application locally with `mvn spring-boot:run`.
- There is no repository-specific lint or formatting command configured. The Maven parent (`portalpom3`) supplies shared build behavior and dependency/plugin management.

The project uses GitLab Auto DevOps through `.gitlab-ci.yml`; do not add assumptions about a separate GitHub Actions workflow.

## Architecture

- `StockTraderOrchestratorApplication` is the Spring Boot entry point. Its package, `dev.mam.example.temporal.playground`, is the component-scan root.
- HTTP resources live under `resource`. `ExampleController` exposes `GET /` and returns the configured `spring.application.name`.
- `WebSecurityConfig` defines two ordered filter chains:
  - The management chain (`@Order(0)`) applies to `/-system/**`, permits the approved info, health, Prometheus, and Mail & Media endpoints, and denies other actuator endpoints.
  - The application chain (`@Order(1)`) permits the error dispatcher, `/.well-known/security.txt`, and `/`, then denies all other application paths. CSRF remains enabled by default.
- Runtime configuration is in `src/main/resources/application.yaml`. The application name is `temporal-playground`, and the default profile group activates `stage-workstation` and `brand-any`. The management server uses an ephemeral port.
- The Maven project combines Spring Boot Actuator, Security, and MVC with the internal Hammer web MVC and REST client starters. Dependency and plugin versions are inherited from the `portalpom3` parent.
- Tests use JUnit 5 and Spring Boot test support. `StockTraderOrchestratorApplicationTests` verifies context startup; `ExampleControllerTest` uses `@WebMvcTest` and explicitly imports `WebSecurityConfig` so the endpoint is tested with the application security rules.

## Repository conventions

- Keep application code below `dev.mam.example.temporal.playground`; place HTTP controllers in `resource` and cross-cutting Spring configuration in `config`.
- When adding or changing endpoints, update the corresponding MVC slice test and account for the default-deny rules in `WebSecurityConfig`. Public application routes must be explicitly permitted rather than relying on broad authorization.
- Preserve the management endpoint boundary at `/-system/**`. Use Spring Boot `EndpointRequest` for actuator endpoint matching and `MaMEndpoints.unauthenticated()` for the platform-provided unauthenticated endpoints.
- Preserve the filter-chain ordering: the management chain must be evaluated before the general application chain.
- Keep configuration in YAML under the existing application/test resource locations and use Spring properties rather than hard-coding environment-specific values.
- Follow the existing test style: JUnit 5 tests, Spring Boot test annotations, `MockMvc` for MVC behavior, and grouped assertions with `andExpectAll` where multiple response properties are checked.
