# workflow-price-history-call Specification

## Purpose
TBD - created by syncing change add-mcp-price-history-call-to-workflow. Update Purpose after archive.

## Requirements

### Requirement: Workflow calls the price history MCP tool each turn
The trading workflow SHALL call the `get_price_history` MCP tool with `CALL_MCP_TOOL` once per loop iteration, after
the agent's decision, with the ticker of that decision and the MCP server URL passed as workflow input.

#### Scenario: Tool is called with the decided ticker
- **WHEN** the agent decides to buy or sell `MSFT` in an iteration
- **THEN** a `get_price_history_ref` task runs after `decide_trade_ref` and before `execute_decision_ref` with ticker `MSFT`

#### Scenario: Agent holds
- **WHEN** the agent decides to hold, so the ticker is empty
- **THEN** the call returns an empty price list and the loop continues

#### Scenario: Result is visible in the execution
- **WHEN** the call succeeds
- **THEN** the returned price history is visible in the output of the `get_price_history_ref` task in the workflow execution

### Requirement: The call does not change the trading behavior
The MCP call MUST NOT influence the workflow: its output SHALL NOT be written to workflow variables, referenced by
other tasks or included in the workflow output, and its failure SHALL NOT fail the workflow.

#### Scenario: MCP server unreachable
- **WHEN** the MCP server cannot be reached
- **THEN** the `get_price_history_ref` task ends as failed but optional, and the trading loop continues

#### Scenario: Decisions are unaffected
- **WHEN** the call succeeds
- **THEN** the input of `decide_trade_ref` and the workflow output are the same as without the call

### Requirement: MCP server URL is configurable
The MCP server URL SHALL come from the `trader.mcp.server-url` property and be passed to the workflow as input, not
hard-coded in the workflow definition.

#### Scenario: Local server URL
- **WHEN** the application runs with the `local` profile
- **THEN** the URL points to the application's MCP endpoint as reachable from the local Conductor server
