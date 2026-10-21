---
description: 'Code style guidelines for Java'
applyTo: '**/*.java'
---

# MaM Java Code Style

Use this code style for new Java edits. Please do not apply these guidelines retroactively to existing code if not explicitly requested.

## Formatting Baseline

- Always use 4 spaces for indentation, never tabs or 2 spaces.
- Keep lines at or below 130 characters.
- Do not introduce tabs or ad-hoc manual wrapping that fights the configured IDE formatter.
- Always keep a single blank newline at the end of each file.

## Core Style

- Prefer the use of the FluentInterface programming style.
- Do not hide complex control flow inside nested ternary expressions or long fluent chains.
- Use ternary expressions only when they are shorter and clearer than a small `if` block.

```java
String statusLabel = active ? "active" : "inactive";

OrderResponse response = OrderResponse.builder()
        .orderId(order.id())
        .status(statusLabel)
        .build();
```

## Nullability

- Do not abuse `Optional` to wrap null values, only use it for return types where `null` is not a valid value.
- Use JSpecify for nullability in shared Java code.
- Add `@NullMarked` in `package-info.java` for packages you own when you establish or refactor their API boundaries.
- Use `@Nullable` only where `null` is a legitimate value.
- Do not mix JSpecify annotations with Jakarta, JetBrains, or JSR-305 nullability annotations in the same code path.

```java
@NullMarked
package com.example.orders;

import org.jspecify.annotations.NullMarked;
```

## JavaDoc

- Document public API unless the behavior is trivial and obvious to a Java developer.
- Do not add JavaDoc to simple getters, setters, constructors, or `equals` and `hashCode`.
- Document every `@ConfigurationProperties` field or record component because Spring Boot turns that text into configuration metadata.
- Use `@since` for newly introduced public API and `@deprecated` with a replacement path when deprecating API.
- Prefer `@see`, `{@link ...}`, and `{@code ...}` for cross-references. Do not use `@author`.

```java
/**
 * Resolves the billing account for a tenant.
 *
 * @since 2.7
 * @see BillingAccountClient
 */
public interface BillingAccountResolver {

    /**
     * Returns the external account id or {@code null} when none exists.
     */
    @Nullable
    String findAccountId(String tenantId);
}
```

## Logging

- Use the SLF4J API only.
- Use parameterized log messages instead of string concatenation.
- Do not log an exception and then rethrow it from the same layer.
- Match levels to impact: `error` for non-recoverable failures, `warn` for recoverable problems, `info` for lifecycle or configuration, and `debug` or `trace` for diagnostics only.
- Never log secrets or sensitive request data such as authorization headers, session IDs, raw request bodies, or tokens.

```java
try {
    client.send(command);
} catch (RemoteAccessException exception) {
    log.warn("Billing call failed for tenant {}", tenantId, exception);
    return BillingResult.retryableFailure(tenantId);
}
```
