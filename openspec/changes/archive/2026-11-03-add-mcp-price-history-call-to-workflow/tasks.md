## 1. Spike

- [x] 1.1 Start a local Conductor with the AI module enabled and register a one-task workflow with `CALL_MCP_TOOL` against `http://host.docker.internal:8081/mcp` (tool `get_price_history`); record the working input shape, transport and output shape
- [x] 1.2 Adjust `spring.ai.mcp.server.protocol` or the endpoint rule if the Conductor client requires it

## 2. Configuration

- [x] 2.1 Add `trader.mcp.server-url` (as `*Properties` in `config`) with the local value in `application-local.yaml` (no credentials) or `application.yaml`
- [x] 2.2 Pass the URL as the workflow input `mcp_server_url` from `WorkflowService` / `TraderWorkflowInput`

## 3. Workflow

- [x] 3.1 Add the optional `get_price_history_ref` `CALL_MCP_TOOL` task after `decide_trade_ref` (before `execute_decision_ref`) with `ticker` = `${decide_trade_ref.output.result.ticker}`, with its output not referenced anywhere else
- [x] 3.2 Make sure the registered definition is actually updated (version handling in `WorkflowService`)
- [x] 3.3 Update the tests that cover the workflow definition or `WorkflowService` input

## 4. Verification and docs

- [x] 4.1 Run `mvn test` with the JDK that compiles the project
- [x] 4.2 Run the workflow against the local Conductor and confirm the tool output appears in the execution and decisions/output are unchanged
- [x] 4.3 Update `README.md` (local Conductor setup, MCP call, `trader.mcp.server-url`)
