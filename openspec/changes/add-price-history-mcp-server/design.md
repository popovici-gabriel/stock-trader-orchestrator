## Context

`UpdateMarketWorker` is stateless and returns new prices each turn, so no price history exists anywhere. The
application is a CLI started with `WebApplicationType.NONE`; Spring Security denies all application paths except a
few explicit ones. Conductor workers poll the server, so today the application only makes outbound connections.

## Goals / Non-Goals

**Goals:**
- Expose price history through a Spring AI MCP server running inside the application, with one read-only tool.
- Keep the change small and testable without Conductor.

**Non-Goals:**
- Any change to the Conductor workflow definition, `WorkflowService` or the LLM prompt.
- Integrating the server with the current workflow. It is a standalone proof of concept; Orkes Cloud
  (`conductor.client.root-uri` is `https://developer.orkescloud.com/api`) cannot reach a local MCP server.
- Persistence, per-workflow separation of history, tools that change state.

## Decisions

1. **In-memory `PriceHistory` bean, single session.** `UpdateMarketWorker` writes to it; the MCP tool reads from it.
   Alternatives: a database (excessive for a simulation); history in `workflow.variables` (touches the workflow,
   out of scope).
2. **Spring AI MCP server starter (webmvc) with a `@McpTool` method.** Alternative: hand-written MCP over HTTP;
   rejected because protocol and JSON schemas come from the starter.
3. **Web server enabled, MCP path permitted explicitly.** `main()` changes to a servlet application type; the MCP
   endpoint gets one explicit rule in the application filter chain, keeping default-deny.
4. **Verified with a local MCP client (e.g. MCP Inspector, IDE) and in tests, never with Conductor.** A test calls the tool through the MCP endpoint (or
   the tool bean directly plus a slice test for the endpoint rule).

## Risks / Trade-offs

- [Spring AI 2.x starter missing from the internal Artifactory or not managed by `portalpom3`] → check first; override
  the version through the `IDENTIFIER.version` property if needed.
- [Global history mixes data if two workflows run at once] → accepted for the simulation; documented.
- [History is lost on restart] → accepted.
- [Turning on the web server changes the runtime of a CLI] → the application must still exit when the workflow ends
  (`SpringApplication.exit` already runs).
- [Unauthenticated MCP endpoint] → keep it read-only and bound to a configurable port; check the security guidelines in
  `.github/instructions` for whether authentication is required.

## Open Questions

- Which MCP transport and endpoint path to use (Streamable HTTP or SSE), and whether to run it on the management or
  the application port.
- Whether the MCP endpoint needs authentication even locally.
