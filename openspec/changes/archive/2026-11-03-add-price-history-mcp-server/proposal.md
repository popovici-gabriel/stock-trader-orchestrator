## Why

The application has no price history: `UpdateMarketWorker` is stateless and every turn overwrites the previous
prices. We want a Spring AI MCP server inside the application that exposes the price history of an instrument as a
read-only tool, so that MCP clients can query it.

## What Changes

- Add a Spring AI MCP server inside the application that exposes one read-only tool, `get_price_history(ticker)`,
  returning the last N prices of an instrument.
- Record every price produced by `UpdateMarketWorker` in an in-memory `PriceHistory` bean (single session, bounded
  size, lost on restart).
- Start a web server (today `main()` uses `WebApplicationType.NONE`) and permit the MCP endpoint explicitly in
  `WebSecurityConfig`.

This is a proof of concept: the server runs standalone next to the application and is not connected to the Conductor
workflow. The Conductor server in use (`developer.orkescloud.com`) cannot reach a local MCP server anyway.

Non-goals: any change to the Conductor workflow definition or to `WorkflowService`, calling the server from a
workflow, LLM-driven tool selection, tools that modify state, persistence of the history, separation of history per
workflow.

## Capabilities

### New Capabilities
- `price-history-mcp`: The MCP server and its `get_price_history` tool, backed by an in-memory price history.

### Modified Capabilities

## Impact

- Code: `UpdateMarketWorker` (records prices), `StockTraderOrchestratorApplication` (web server),
  `WebSecurityConfig` (MCP endpoint rule), new `PriceHistory` and MCP tool classes.
- Dependencies: `spring-ai-starter-mcp-server-webmvc` (Spring AI 2.x for Spring Boot 4); must exist in the internal
  Artifactory and be managed by `portalpom3`.
- Configuration: MCP endpoint and history size in `application.yaml`.
- Workflow definition: unchanged.
