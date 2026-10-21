---
description: 'Guidance for testing Java Spring Boot applications'
applyTo: '**/src/test/**/*.java'
---

# MaM Java Spring Boot Testing

## Default Test Stack

- Use `spring-boot-starter-test` with JUnit and AssertJ.
- Do not introduce alternative test frameworks unless the repository already standardizes on them.
- Prefer JUnit for new tests. If a legacy module already uses Spock, keep existing coverage working but do not add new Spock tests without a repository-level reason.
- Prefer focused Spring test slices such as `@WebMvcTest` and `@DataJpaTest` over full `@SpringBootTest` when only one layer is under test.
- Use Testcontainers for integration tests that need real infrastructure.

```java
@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void createOrder_withValidPayload_returnsCreated() throws Exception {
        // arrange
        String body = """
                {"sku":"book","quantity":1}
                """;

        // act / assert
        mvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }
}
```

## Test Structure and Assertions

- Keep test methods in Arrange, Act, Assert order.
- Name JUnit test methods as `UnitOfWork_StateUnderTest_ExpectedBehavior` or use `@DisplayName` when the test name is over 64 characters long.
- Do not prefix new JUnit methods with `test`, but do not rename existing ones.
- Assert JSON structurally with JSONassert, JsonPath, or framework-aware JSON matchers instead of raw string equality.
- Use AssertJ for object and value assertions because the fluent style keeps tests readable.
- Use `EqualsVerifier` for non-trivial `equals` and `hashCode` implementations instead of hand-rolling contract checks.
- When testing RFC 9457 or Neo Problem responses, assert the stable problem
  type and status fields in addition to the HTTP status.
- When asserting `Problem` objects directly, prefer the AssertJ assertions from
  `neo-problem-test` when that module is available.

## Mocking

- Use Mockito as the default mocking library.
- Use `MockRestServiceServer` for Spring-managed outbound HTTP clients when a real server is unnecessary.
- Use WireMock only when you need an actual HTTP server double.
- Do not add a new mock-server dependency if `MockRestServiceServer` already covers the case.
- Avoid PowerMock.

## Calling the Application Under Test

- In the default mock environment, prefer `MockMvc`, `RestTestClient`, or `WebTestClient`.
- For a full server running on a port, prefer `RestTestClient` or `WebClient`.
- Do not use `TestRestTemplate` in new tests.
