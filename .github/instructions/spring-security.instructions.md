---
description: 'How to configure Spring Security in a Java Spring Boot service, writing SecurityFilterChain beans, securing actuator endpoints, or testing secured MVC endpoints in a service.'
applyTo: '**/*.java, **/application.yml, **/application.yaml, **/pom.xml'
---

# MaM Spring Boot Security

These instructions assume an Java Spring Boot service. Spring Security must be used for these.

## Baseline Rules

- Add `spring-boot-starter-security` to every HTTP-serving Spring Boot component.
- Prefer company-supported Hammer security starters or standard Spring Security resource-server support over bespoke authentication filters.
- Do not use `@EnableWebSecurity` in Spring Boot applications.
- Configure every access rule explicitly.
- Use the Lambda DSL for `HttpSecurity`. Do not use deprecated `.and()` chaining.

```java
@Configuration(proxyBeanMethods = false)
class WebSecurityConfiguration {

    @Bean
    SecurityFilterChain applicationSecurity(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().authenticated()
                )
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
```

## Filter Chain Design

- Use separate `SecurityFilterChain` beans for productive traffic and management endpoints.
- End users should not authenticate to Actuator endpoints, and admin users should not authenticate to productive endpoints.
- For stateless REST APIs, disable CSRF and set `SessionCreationPolicy.STATELESS`.
- Permit `DispatcherType.ERROR` so Spring Security does not mask failures as empty `403` responses.
- Do not use `WebSecurityCustomizer` to ignore static assets. Permit them in `authorizeHttpRequests` instead.
- If the service publishes `/.well-known/security.txt`, permit only that exact
  path in the productive filter chain. Do not broadly permit
  `/.well-known/**`.
- Keep Spring Security's protective response headers enabled. Relax or disable
  them only for a documented repository or platform requirement.

## Actuator Access

- Allow unauthenticated access only to non-sensitive endpoints such as `health`, `info`, and `prometheus`.
- Deny or explicitly authenticate all other Actuator endpoints.
- Do not treat a separate management port as a replacement for authentication and authorization rules.

## Test Guidance

- For `MockMvc` tests, use `@WithMockUser` and include `.with(csrf())` for modifying requests.
- Keep security configuration enabled during testing.
- Remember that Spring test slices do not include security automatically unless you import it.

```java
@Test
@WithMockUser
void createsOrder() throws Exception {
    mvc.perform(post("/orders").with(csrf()))
            .andExpect(status().isCreated());
}
```
