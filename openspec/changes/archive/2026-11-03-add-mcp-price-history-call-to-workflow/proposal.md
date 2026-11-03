## Why

The `get_price_history` MCP server (Spring AI) exists but nothing calls it. As a proof of concept, the trading
workflow should call the tool through Conductor's `CALL_MCP_TOOL` task, run against a local Conductor server, so the
Spring AI integration can be shown end to end.

## What Changes

- Add one `CALL_MCP_TOOL` task (`get_price_history_ref`) to the trading loop in `agentic_stock_trader_workflow.json`,
  right after `decide_trade_ref`, calling `get_price_history` on the MCP server of this application with the ticker
  the agent chose in that turn (`${decide_trade_ref.output.result.ticker}`; empty on hold, which yields an empty list).
- The task is `optional`, so a failing or unreachable MCP server never stops the trading loop.
- Its output is only visible in the workflow execution (task output in the Conductor UI/API). It is not stored in
  workflow variables, not passed to `decide_trade_ref` and not part of the workflow output.
- The MCP server URL comes from configuration (`trader.mcp.server-url`) and is passed to the workflow as an input
  parameter; it is not hard-coded in the workflow JSON.

Non-goals: changing the LLM prompt or any trading decision, letting the LLM call the tool, supporting Orkes Cloud
(it cannot reach a local MCP server). The change targets a local Conductor server (profile `local`).

## Capabilities

### New Capabilities
- `workflow-price-history-call`: the trading workflow calls the `get_price_history` MCP tool each turn and exposes the
  result in the execution only.

### Modified Capabilities
<!-- none -->

## Impact

- `src/main/resources/agentic_stock_trader_workflow.json` (new task, new input parameter).
- `WorkflowService` / `TraderWorkflowInput` and `application.yaml` (`trader.mcp.server-url`).
- README (how to run against a local Conductor).
- Requires a local Conductor server with the AI/MCP module enabled and able to reach the application's MCP endpoint.
