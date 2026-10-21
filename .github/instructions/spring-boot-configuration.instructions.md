---
description: 'How to write Java Spring Boot configuration classes, application.yml files, @ConfigurationProperties types, or Maven setup for a MaM/Neo/Hammer service.'
applyTo: '**/*.java, **/application.yml, **/application.yaml'
---

# MaM Spring Boot Configuration

## External Configuration

- Use `application.yml` or `application.yaml`, not `.properties` files.
- Prefer one multi-document YAML file with `spring.config.activate.on-profile` blocks instead of many `application-<profile>.yml` files.
- Using config imports is a valid alternative for large or complex configs, especially in multimodule repositories, but do not introduce that pattern without a clear need.
- Quote profile expressions when needed and use `&`, `|`, and `!` explicitly. Avoid `,` because its behavior is ambiguous.
- Treat list values as replace-on-override and map values as merge-on-override when designing profile-specific config.

## Type-Safe Properties

- Prefer `@ConfigurationProperties` over `@Value` for custom application settings.
- Name properties types with the `Properties` suffix.
- Do not use prefixes starting with `spring`, `server`, `management`, `logging`, `neo`, or `hammer`.
- Use JSR-303 validation, production-ready defaults, `Duration` with `@DurationUnit`, and `DataSize` for byte-sized values.
- Add `spring-boot-configuration-processor` so IDE metadata is generated.
- Document `@ConfigurationProperties` record components or fields because Spring Boot exposes that text as configuration metadata.

```java
/**
 * Mail delivery settings.
 *
 * @param sender address used as sender for outgoing mail
 * @param timeout timeout for downstream SMTP calls
 */
@ConfigurationProperties("mailing")
public record MailingProperties(
        @NotBlank String sender,
        @DurationUnit(ChronoUnit.SECONDS) Duration timeout
) {
}

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MailingProperties.class)
class MailingConfiguration {
}
```

## Package and Bean Structure

- Keep `@SpringBootApplication` in the root app package only.
- Put `@Configuration` and `@ConfigurationProperties` classes in a `config` package.
- Avoid `@Component` for lifecycle management. Explicitly register beans in dedicated configuration classes. Specialized stereotypes like `@Controller`, `@Service`, `@Repository`, `@Configuration` are still encouraged.
- Prefer constructor injection. Do not use field injection for application code.
- Do not inject full properties objects into domain logic when only a few values are needed.
- Always declare configuration classes as `@Configuration(proxyBeanMethods = false)`.

## Auto-Configuration

- For reusable Neo or Hammer integrations, use Spring Boot auto-configuration instead of component scanning.
- Name auto-configuration classes with the `AutoConfiguration` suffix.
- Every auto-configuration class should have at least one condition and at least one bean or import.
