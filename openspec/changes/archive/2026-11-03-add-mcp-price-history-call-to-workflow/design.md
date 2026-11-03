## Context

The workflow `agentic_stock_trader_autonomous` loops over `update_market_ref`, `record_market_ref`, `decide_trade_ref`
and `execute_decision_ref`. A Spring AI MCP server (`/mcp`, tool `get_price_history`) already runs in the application
and is filled by `UpdateMarketWorker`. `CALL_MCP_TOOL` runs on the Conductor server, not in the application, so the
server must reach the application over the network. The local profile sets `server.port: 8081`.

## Goals / Non-Goals

**Goals:**
- Show the Conductor to Spring AI MCP integration in the existing workflow, against a local Conductor server.
- Keep trading behavior and the workflow output identical.

**Non-Goals:**
- LLM tool calling, prompt changes, using the result in decisions.
- Orkes Cloud support.

## Decisions

1. **One `CALL_MCP_TOOL` task after `decide_trade_ref`, before `execute_decision_ref`.** The "current ticker" only
   exists once the agent has decided, so the ticker is `${decide_trade_ref.output.result.ticker}`. The history is
   written in `update_market`, so it already contains the current turn. On `hold` the ticker is empty and the tool
   returns an empty list without error; no extra branching. Alternatives: skipping on hold (needs an extra `SWITCH`),
   one call per market instrument (needs a dynamic fork); both rejected as too much for a proof of concept.
2. **`optional: true`.** A failing MCP call must not stop trading. Alternative: required task (rejected, would alter
   behavior when the server is down).
3. **Output stays in the task.** No `SET_VARIABLE`, no reference from other tasks, no `outputParameters` entry.
   The user only wants to list it in the workflow execution.
4. **URL as workflow input from `trader.mcp.server-url`.** Local value `http://host.docker.internal:8081/mcp` when
   Conductor runs in Docker on Docker Desktop. Alternative: hard-coded in JSON (rejected, environment specific).
5. **Spike result.** Local Conductor 3.34.0-SNAPSHOT supports `CALL_MCP_TOOL` with inputs `mcpServer`, `method`,
   `arguments`; its output is `{"content":[{"type":"text","text":"[..]","parsed":[..]}],"isError":false}`. Its client
   does not do the MCP `initialize` handshake, so the server must run with `spring.ai.mcp.server.protocol: STATELESS`
   (the stateful Streamable HTTP mode answers "Session ID missing"). Conductor runs on the host, so `localhost` works.

## Risks / Trade-offs

- [`CALL_MCP_TOOL` missing in the local Conductor image or AI module disabled] → spike first; document the needed
  setting (`conductor.integrations.ai.enabled=true`).
- [Conductor MCP client supports SSE only, server uses Streamable HTTP] → switch `spring.ai.mcp.server.protocol`.
- [Task input names (`mcpServer`, `method`, `arguments`) differ] → confirm in the spike and Conductor docs.
- [Workflow definition is registered with an unchanged version 1] → check whether `WorkflowService` overwrites the
  definition, otherwise bump the version.
- [Network from Docker to host] → `host.docker.internal` works on Docker Desktop; Linux needs `--add-host`.
- [Unauthenticated MCP endpoint] → acceptable locally and read-only.

## Open Questions

- Does the `optional` failure still show the output in the UI as intended?
- Is the decision output at `decide_trade_ref.output.result.ticker` (same path the SWITCH and workers use)? Confirm
  in the spike.
