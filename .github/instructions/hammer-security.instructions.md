---
description: 'Guidance for implementing user and service authentication in Mail & Media services'
applyTo: '**/*.java, **/application.yml, **/application.yaml'
---

# Security Architecture at Mail & Media

The entire model follows a zero-trust principle: "Never trust, always verify" — both end-users and services must be authenticated at every hop.

## Key Design Decisions

- Two token types serve different purposes:
  -  External Access Tokens are opaque, revocable, long-lived (~2h), and scope-bound — suitable for internet exposure
  -  Internal Access Tokens are signed JWTs, non-revocable, short-lived (60s), scope-less — suitable for internal propagation
- Internal Access Tokens do not carry scopes
- Service-to-service auth is mandatory: Even internal services must authenticate callers via mTLS — network location is never trusted.
- Hammer Security is the standard: All authentication patterns are implemented via the Hammer Security library.

## Client Apps (Public Clients)

Examples: Single Page Applications (SPAs), Mobile Apps

- Client apps do not implement authentication themselves — they obtain credentials from the user and present them to services.
- The user authenticates via the Login Service (Authorization Server) using the OAuth2 Authorization Code flow (with PKCE for SPAs)
- The Login Service issues an External Access Token (opaque) containing: User identity (subject), Granted scopes
- The client presents this token in the Authorization: Bearer <token> header to any Frontend Service

## Frontend Services (Public Resource Servers)

Frontend services are publically exposed and sit between client apps and backend services. They handle both user authentication and outgoing service-to-service authentication.

Dependencies which must be present in a frontend service:

- `com.unitedinternet.mam.hammer:hammer-security-token`
- `com.unitedinternet.mam.hammer:hammer-spring-webmvc-starter` or any other Hammer starter
- `org.springframework.boot:spring-boot-starter-oauth2-resource-server`

### Enable User Authentication in Frontend Service

Request OAuth Client ID and Client Secret for each introspection and token exchange from User Management and add them to the Spring configuration. All values need to be stored securely in Vault.

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        opaque:
          introspection-uri: https://<access-token-service>/rest/v2/introspect
          client-id: ${INTROSPECTION_CLIENT_ID}
          client-secret: ${INTROSPECTION_CLIENT_SECRET}
```

In the Spring Security configuration of the Frontend Service:

- Protect endpoints requiring user context by enforcing token scopes
- Enable Resource Server with opaque tokens

```java
@Bean
SecurityFilterChain securityFilterChain(HttpSecurity http)  {
    return http
            .authorizeHttpRequests(requests -> requests
                    .requestMatchers(HttpMethod.GET, "/myresource/primary/**").access(hasScope("SCOPE_demo_invoice_r")
                    .anyRequest().denyAll()
            )
            .oauth2ResourceServer(resourceServer -> resourceServer.opaqueToken(Customizer.withDefaults()))
            .build();
}
```

When the frontend calls a backend service using a Spring-managed HTTP Client, hammer-security transparently exchanges the opaque External Access Token for an Internal Access Token (IAT). It also takes care of relaying the token to downstream resource servers.

```yaml
hammer:
  security:
    token:
      exchange:
        uri: https://<security-token-service>/oauth2/token
        client-id: ${TOKENEXCHANGE_CLIENT_ID}
        client-secret: ${TOKENEXCHANGE_CLIENT_SECRET}
```

### Enable Service Authentication in Frontend Service

mTLS Service Authentication is not configured in the application itself. It is implicitly added to outgoing service calls by Istio. Istio is enabled with a switch in the deployment configuration using acdc-http-service chart.

```yaml
istio:
  enabled: true
```

The Envoy sidecar adds the `X-Forwarded-Client-Cert` header with the caller's SPIFFE ID:

```
spiffe://cluster.local/ns/<namespace>/sa/<serviceaccount-name>
```

## Backend Services (Internal Resource Servers)

Backend services are never directly exposed to the internet. They authenticate callers via service-to-service mechanisms and validate user identity via Internal Access Tokens.

Libraries which must be present in a backend service:

- `com.unitedinternet.mam.hammer:hammer-security-token`
- `com.unitedinternet.mam.hammer:hammer-security-xfcc`
- `com.unitedinternet.mam.hammer:hammer-spring-webmvc-starter` or any other Hammer starter
- `org.springframework.boot:spring-boot-starter-oauth2-resource-server`

### Enable User Authentication in Backend Service

The Backend Service needs configuration of the JWK Set URI which allows it to validate Internal Access Tokens.

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
jwk-set-uri: "https://ums-securitytokenservice-rest-gmx.poumo.be-intg.poinfra.server.lan/.well-known/jwks.json"
          jws-algorithms: ES256
```

### Enable Service Authentication in Backend Service

Like in a Frontend Service, Istio must be enabled for the application deployment.

The backend server needs to map Istio SPIFFE IDs to Spring Security roles:

```yaml
hammer:
  security:
    xfcc:
      spiffe-id-to-authorities:
        "spiffe://frontend.cluster.server.lan/ns/mynamespace/sa/frontend-service":
          - ROLE_INVOICE_READ
        "spiffe://backend.cluster.server.lan/ns/otherns/sa/other-service":
          - ROLE_INVOICE_WRITE
```

The Hammer Security feature needs to be applied to the Spring Security configuration.

```java
@Autowired
private XfccAuthenticationConfigurer xfccAuthenticationConfigurer;

@Autowired
private InternalAccessTokenAuthenticationConfigurer internalAccessTokenAuthenticationConfigurer;

@Bean
SecurityFilterChain securityFilterChain(HttpSecurity http)  {
    return xfccAuthenticationConfigurer
            .andThen(internalAccessTokenAuthenticationConfigurer)
            .apply(http)
            .build();
}
```

With this configuration, one can define HTTP Request authorization rules which checks incoming requests for expected Spring Security roles, optionally the token scope of the Internal Access Token if it has any. For complete steps, refer to <https://mam-confluence.1and1.com/spaces/Sprint/pages/243880473/Create+an+Internal+Resource+Server+with+Hammer+Security#CreateanInternalResourceServerwithHammerSecurity-_create_authorization_rulesCreateAuthorizationrules>
