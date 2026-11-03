## 1. Setup

- [x] 1.1 Verify that `spring-ai-starter-mcp-server-webmvc` (Spring AI 2.x) resolves from the internal Artifactory and is compatible with Spring Boot 4 and `portalpom3`

## 2. Price history

- [x] 2.1 Add `PriceHistory` bean (bounded, thread-safe, per ticker, case-insensitive) with its max size as a `*Properties` value in `application.yaml`
- [x] 2.2 Record prices from `UpdateMarketWorker` after each update
- [x] 2.3 Unit tests for `PriceHistory` (ordering, bound, unknown ticker, case-insensitivity) and the worker recording

## 3. MCP server

- [x] 3.1 Add the Spring AI MCP server dependency without a version if managed, and configure the MCP endpoint in `application.yaml`
- [x] 3.2 Add the `get_price_history(ticker)` `@McpTool` method that only reads `PriceHistory`
- [x] 3.3 Switch `main()` from `WebApplicationType.NONE` to a servlet application and keep the application exiting when the workflow ends
- [x] 3.4 Permit the MCP endpoint explicitly in `WebSecurityConfig`, keeping default-deny, and update the MVC security slice test
- [x] 3.5 Test the tool through the MCP endpoint (known ticker, lower-case ticker, unknown ticker)

## 4. Verification and docs

- [x] 4.1 Run `mvn test` with the JDK that compiles the project and fix failures
- [x] 4.2 Start the application and call `get_price_history` with an MCP client to confirm it works
- [x] 4.3 Update `README.md` (MCP server, tool, price history)
