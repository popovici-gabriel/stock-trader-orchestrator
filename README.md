# stock-trader-orchestrator
<hr>
Agentic Stock Trader Simulated with Netflix Conductor OSS
<hr>
A Java (Spring Boot) port of the Conductor example `python/agentic_trader_app` from `conductor-oss/awesome-conductor-apps`. An LLM manages a **simulated** stock account (no real trades): once per turn it decides to buy, sell or hold, and Conductor workers carry the decision out.


## What is this?

This project was created using the [Mail & Media Initializr](https://initializr.mam.dev/). It is a command-line Spring Boot application (no web server of its own): it registers the workflow, starts one execution, hosts the Conductor workers and prints the agent's progress until the workflow ends.

Start your application by running it from your IDE of choice or use the command `mvn spring-boot:run` (see [Running it](#running-it)).

Require more information about the generated project? [Check out the Mail & Media Initializr documentation on Confluence](https://mam-confluence.1and1.com/x/aY05AQ).

Or learn more about [Spring Boot and Neo & Hammer](https://mam-confluence.1and1.com/x/Fzn3Bw).

## Netflix Conductor 

Orkes Orchestration engine that runs in the cloud. It is used to orchestrate workflows that span across multiple services and systems. The Orkes Conductor OSS project is an open-source version of the Conductor engine that can be run on-premises or in the cloud.

## SAGA Pattern 

The SAGA pattern is a design pattern for managing distributed transactions in microservices architectures. It ensures data consistency across multiple services by breaking a transaction into a series of smaller, independent steps, each with a corresponding compensating action in case of failure.


### Context overview

```
                    ┌────────────────────────── Orkes / Conductor server ──────────────────────────┐
                    │  workflow: agentic_stock_trader_autonomous                                    │
                    │  - orchestrates the loop, stores state in workflow variables                  │
                    │  - runs the LLM_CHAT_COMPLETE task itself (needs an LLM integration)          │
                    └───────────────▲───────────────────────────────────────▲───────────────────────┘
        register / start / poll     │                                       │  poll tasks / return results
                    ┌───────────────┴───────────────┐       ┌───────────────┴───────────────┐
                    │ StockTraderOrchestratorApp.   │       │ Workers (same JVM)            │
                    │ + WorkflowService             │       │ update_market, buy_stock,     │
                    │ MetadataClient, WorkflowClient│       │ sell_stock (@WorkerTask)      │
                    │ prints progress               │       │                               │
                    └───────────────────────────────┘       └───────────────────────────────┘
```

Three kinds of work make up the app:

| Who | What |
|-----|------|
| **Conductor server** | Runs the workflow definition: loop control, branching, variable storage, the LLM call. |
| **Workers** (Java) | Stateless adapters: bind the task input to a typed record, call the trading domain model, return a typed record. |
| **`StockTraderOrchestratorApplication` + `WorkflowService`** | Registers the definition, starts one workflow execution, and polls it to print progress. The workers are started by the Conductor Spring starter. |

Key design choice: **the workers hold no state.** Prices, cash and holdings live in *workflow variables*. Each worker receives the current values as input and returns the updated ones, and a `SET_VARIABLE` task writes them back. Every decision and trade is therefore visible in the Conductor UI.

### Workflow definition

Source: `src/main/resources/agentic_stock_trader_workflow.json` (adapted from the Python app). `WorkflowService` upserts it on every start.

**Input** (built from the `TraderWorkflowInput` record; defaults come from `application.yaml`)

| Parameter | Default | Meaning |
|-----------|---------|---------|
| `instructions` | `Trade actively to grow the account` | Free-text guidance for the agent. Pass it as the program arguments. |
| `initial_balance` | `5000` (`trader.account.initial-balance`) | Starting cash. |
| `llmProvider` | `Claude` (`trader.llm.provider`) | Name of the LLM integration on the server. |
| `model` | `claude-haiku-5-5` (`trader.llm.model`) | Model to use. |

**Tasks**

```mermaid
flowchart TD
    A[init_account<br/>SET_VARIABLE] --> L{{trading_loop<br/>DO_WHILE}}
    subgraph L1 [each iteration]
        direction TB
        U[update_market<br/>SIMPLE worker] --> R[record_market<br/>SET_VARIABLE]
        R --> D[decide_trade<br/>LLM_CHAT_COMPLETE]
        D --> S{execute_decision<br/>SWITCH on action}
        S -- buy --> B[buy_stock<br/>worker] --> RB[record_buy<br/>SET_VARIABLE]
        S -- sell --> SE[sell_stock<br/>worker] --> RS[record_sell<br/>SET_VARIABLE]
        S -- hold --> RH[record_hold<br/>SET_VARIABLE]
        S -- anything else --> RU[record_unknown<br/>SET_VARIABLE]
    end
    L --> U
    RB & RS & RH & RU --> C{iteration < 20<br/>and abs change% < 20?}
    C -- yes --> U
    C -- no --> E([workflow output])
```

View from Orkes web Console:
![Autonomous agentic stock trader workflow](docs/agentic_stock_trader_autonomous.png)

### Step by step

1. **`init_account`** (`SET_VARIABLE`): initialises the variables `balance = initial_balance`, `portfolio = {}`, `prices = {}`, `last_trade = "None yet"`.
2. **`trading_loop`** (`DO_WHILE`): repeats the body below while
   `iteration < 20 && Math.abs(change_percent || 0) < 20` (GraalJS expression). The limits are enforced by the workflow, **not** left to the LLM.
    1. **`update_market`** (worker): moves every price by up to ±5% and computes the account's total value, percentage change and allocation. On the first turn `prices` is empty, so the worker seeds it with the configured starting prices (`trader.market.starting-prices`: AAPL 230, AMZN 190, GOOGL 170, MSFT 420, NVDA 120, TSLA 250).
    2. **`record_market`** (`SET_VARIABLE`): stores `prices`, `total_value`, `change_percent`, `allocation`.
    3. **`decide_trade`** (`LLM_CHAT_COMPLETE`, executed by the server, `reasoningEffort: low`, `jsonOutput: true`):
        - *System message*: the agent's role and rules. Trade whole shares, only sell what you hold, never overspend, keep at least 10% in cash and at most 40% in one stock, trading ends at ±20% or after 20 turns. It must reply only with JSON: `{"action": "buy|sell|hold", "ticker": "...", "quantity": N, "reason": "..."}`.
        - *User message*: `instructions`, starting balance, cash, holdings, allocation %, market prices, total value with % change, and **the result of the last decision** (`last_trade`).
        - Per the original README, Conductor also passes the agent's earlier decisions to the LLM as conversation history inside the loop, so it remembers what it did.
    4. **`execute_decision`** (`SWITCH` on `decide_trade_ref.output.result.action`):
        - `buy` → `buy_stock` worker, then `record_buy` writes `balance`, `portfolio` and `last_trade`.
        - `sell` → `sell_stock` worker, then `record_sell` writes the same.
        - `hold` → `record_hold` only sets `last_trade`.
        - default → `record_unknown` sets `last_trade` to "No trade made: unknown action …", so a malformed LLM answer cannot break the loop.
3. **Output** (`outputParameters`): `iterations`, `starting_balance`, `total_value`, `change_percent`, `cash`, `portfolio`, `prices`, `last_trade`.

### Workflow variables (the agent's memory)

| Variable | Written by | Content |
|----------|-----------|---------|
| `balance` | `init_account`, `record_buy`, `record_sell` | Cash |
| `portfolio` | `init_account`, `record_buy`, `record_sell` | Shares by ticker, e.g. `{"NVDA": 10}` |
| `prices` | `init_account`, `record_market` | Current simulated prices |
| `total_value`, `change_percent`, `allocation` | `record_market` | Account value, % change since start, % split cash/stocks |
| `last_trade` | `init_account`, `record_*` | Human-readable result of the last turn, fed back to the LLM and printed by `WorkflowService` |

### Typed task input and output (domain model)

The workers do not touch Conductor's `Task`/`TaskResult` or string-keyed maps. The SDK binds the task input to the single parameter of the `@WorkerTask` method and serialises the returned record into the task output, so the JSON field names are the contract with the workflow definition. The classes live in `dev.mam.example.orchestrator.model`.

| Type | Role |
|------|------|
| `Account` | Domain model: cash plus holdings. `buy`, `sell`, `totalValue` and `allocation`, and the trading rules. Immutable; a trade returns a new account. |
| `TradeOutcome` | Result of a buy or sell: the account after the trade (unchanged if rejected) and a message. |
| `TradeRequest` / `TradeResult` | Input and output of `buy_stock` and `sell_stock`. |
| `MarketRequest` / `MarketSnapshot` | Input and output of `update_market` (`starting_balance`, `total_value`, `change_percent` via `@JsonProperty`). |
| `TraderWorkflowInput` | Workflow input sent when the execution is started. |
| `TradingProgress` | The workflow variables read while polling (`last_trade`, `balance`, `total_value`, `change_percent`). |
| `TradingSupport` | Rounding and formatting helpers (`money`, `percentOf`, `formatPercent`). |

If you rename a record component, keep the JSON name unchanged (or update the workflow definition): the workflow wires values by name, for example `${buy_stock_ref.output.balance}`.

### Workers

All live in `src/main/java/dev/mam/example/orchestrator/workers/` and are one-line adapters over `Account`. Money, prices and percentages are `BigDecimal` (2 decimals for money, 1 for percentages); share counts are `int`. The `@WorkerTask` names must match the `SIMPLE` task names in the JSON.

| Worker | Input | Output | Behaviour |
|--------|-------|--------|-----------|
| `UpdateMarketWorker` (`update_market`) | `MarketRequest`: `prices`, `portfolio`, `balance`, `starting_balance` | `MarketSnapshot`: `prices`, `total_value`, `change_percent`, `allocation` | Random ±5% price move; `total_value = cash + Σ shares × price`; `change_percent` vs. starting balance; allocation per holding plus `cash`. |
| `BuyStockWorker` (`buy_stock`) | `TradeRequest`: `ticker`, `quantity`, `prices`, `balance`, `portfolio` | `TradeResult`: `balance`, `portfolio`, `message` | Executes the buy unless a rule rejects it (below). |
| `SellStockWorker` (`sell_stock`) | same as buy | `TradeResult`: `balance`, `portfolio`, `message` | Sells at the current price; refuses unknown tickers, quantity < 1, or more than held. Removes the ticker when its quantity reaches zero. |

**Trading rules** (enforced in `Account.buy`, as fractions of total account value):

- At least **10%** (`Account.MIN_CASH`) must remain in cash after a buy.
- No more than **40%** (`Account.MAX_POSITION`) of the account may sit in a single stock.

A rejected or invalid trade is **not a task failure**. The worker returns `COMPLETED` with the unchanged balance and portfolio and an explanatory `message` (for example `Could not buy 30 NVDA: it would put more than 40% of the total value in NVDA`). That message ends up in `last_trade` and the agent reads it on its next turn and adapts. The same pattern is used for sells. This also covers a missing ticker or a non-positive quantity coming from the LLM: the ticker is upper-cased (a missing one becomes empty) and the trade is rejected. A missing `balance` or `starting_balance`, on the other hand, is a wiring error and fails the task.

### What the application does

1. `registerWorkflowDef` reads `agentic_stock_trader_workflow.json` into a `WorkflowDef` and upserts it (`MetadataClient.updateWorkflowDefs`), so every run overwrites the registered definition.
2. `startWorkflow` starts `agentic_stock_trader_autonomous` with the `TraderWorkflowInput` and prints the `Track the agent here:` UI link.
3. The workers are registered and polled by the Conductor Spring starter (one polling thread each, 100 ms interval); they are running before the workflow starts.
4. `awaitWorkflow` polls the workflow every 2 seconds. Whenever `last_trade` changes, it prints it with cash, total value and % change. When the workflow leaves `RUNNING`, it prints the final status and output.
5. A shutdown hook (Ctrl+C) terminates the workflow so it is not left waiting for stopped workers.

### Example run (`output.txt`)

Run against the Orkes developer server with the default instructions (Claude, `claude-haiku-5-5`). Condensed, with the story the log tells:

| Turn | Decision | Cash after | Total value (% change) | Notes |
|------|----------|-----------:|-----------------------:|-------|
| 1 | Buy 8 NVDA @ 121.34 | 4029.28 | 4968.0 (-0.6%) | Opens with no price history; the market had already moved once. |
| 2 | Buy 4 MSFT @ 402.73 | 2418.36 | 4953.08 (-0.9%) | Diversifies. |
| 3 | Buy 5 AAPL @ 215.97 | 1338.51 | 4953.08 (-0.9%) | |
| 4 | Buy 4 GOOGL @ 165.83 | 675.19 | 5026.94 (0.5%) | Cash now ~13.6%. |
| 5 | Buy 1 GOOGL @ 159.30 | 515.89 | 4934.61 (-1.3%) | Last affordable buy. |
| 6–20 | Hold (every turn) | 515.89 | 4981.35 → 4761.86 (-0.4% → -4.8%) | Spare cash above the 10% floor is only about $9–47, less than the cheapest share, so the agent holds. |

How to read it:

- **Rules shape the behaviour.** From turn 6 the agent reasons about the 10% cash floor itself ("Cash is 10.5% of total value, so any purchase would breach the 10% minimum"). `Account.buy` would reject such a buy anyway, so these are the rules from the system prompt working as designed. The agent invested $4484.11 (89.7%) in five buys and never sold.
- **How it ended.** `iterations: 20` and `change_percent: -4.8`. The ±20% threshold was never reached (the worst point was -6.3% on turns 17–18), so the loop stopped on the **20-turn cap**. Final status `COMPLETED`.
- **Final account.** Cash 515.89 + 8 NVDA @ 103.20 + 4 MSFT @ 432.03 + 5 AAPL @ 182.39 + 5 GOOGL @ 156.06 = **4761.86** (-4.8% from 5000). The loss came entirely from price drift of the simulated market, since the agent stopped trading after turn 5:

  | Position | Cost | Final value | Profit/loss |
  |----------|-----:|------------:|------------:|
  | NVDA (8) | 970.72 | 825.60 | -145.12 (-14.9%) |
  | MSFT (4) | 1610.92 | 1728.12 | +117.20 (+7.3%) |
  | AAPL (5) | 1079.85 | 911.95 | -167.90 (-15.5%) |
  | GOOGL (5) | 822.62 | 780.30 | -42.32 (-5.1%) |

- **Log lines vs. turns.** `WorkflowService` polls every 2 seconds and only prints when `last_trade` changes. It reads variables non-atomically, so the total value shown can be one turn behind (turns 2 and 3 show the same 4953.08). Turn 20 has no live line because the workflow finished before the next poll. It appears as `last_trade` in the final output instead.
- **Number formatting.** Conductor stores the values as JSON numbers, so trailing zeros can be dropped in the log (`4968.0`, `515.89`). The amounts themselves are exact `BigDecimal` values rounded to two decimals.

### Running it

Requires Java 25 and Maven.

```bash
export CONDUCTOR_AUTH_KEY=<key>          # Orkes credentials
export CONDUCTOR_AUTH_SECRET=<secret>
./run.sh "Only trade NVDA and TSLA"      # program arguments are the agent's instructions (optional)
# or: mvn spring-boot:run -Ddocker.skip=true
```

The server is set by `conductor.client.root-uri` in `application.yaml` (default `https://developer.orkescloud.com/api`) and the credentials are read from `CONDUCTOR_AUTH_KEY` / `CONDUCTOR_AUTH_SECRET`. The `local` profile is part of the default profile group, so an `application-local.yaml` can override these values on your workstation; never commit credentials in it.

The server needs an LLM integration with the name in `trader.llm.provider` (default `Claude`), because `decide_trade` runs server-side. `trader.llm.model` selects the model.

Run the tests with `mvn test`. The MCP endpoint test (`PriceHistoryMcpEndpointIT`) runs with `mvn verify`.

### Price history MCP server (proof of concept)

While the application runs, it also serves an [MCP](https://modelcontextprotocol.io) server (Spring AI, Streamable HTTP) at `http://localhost:8080/mcp`. It exposes one read-only tool, `get_price_history(ticker)`, which returns the recorded prices of an instrument, oldest first (case-insensitive ticker, empty list for an unknown one). `UpdateMarketWorker` records every price it produces in an in-memory `PriceHistory`; `trader.history.max-size` (default 50) bounds it per instrument. The history is shared by all workflow runs and is lost on restart.

This is a proof of concept: the trading workflow calls the tool through a `CALL_MCP_TOOL` task (`get_price_history_ref`, after `decide_trade_ref`) with the ticker the agent chose in that turn (empty on hold, which returns `[]`). The task is `optional` and its output is not used by any other task or by the workflow output; look at it in the Conductor UI under the execution of the task. The server URL is `trader.mcp.server-url` (default `http://localhost:8081/mcp`). It works against a local Conductor server (profile `local`, `root-uri: http://localhost:8080/api`) that can reach the application; Orkes Cloud cannot reach a local server, so there the optional task just fails and trading continues. The MCP server runs in `STATELESS` mode because Conductor's MCP client does not perform the MCP session handshake. You can also try the tool with any MCP client (for example MCP Inspector, transport "Streamable HTTP", URL above) while a workflow is running. The endpoint is unauthenticated and explicitly permitted in `WebSecurityConfig` (CSRF is ignored for it only).

### Changing the behaviour

| To change… | Edit |
|------------|------|
| Number of turns, ±% stop thresholds | `loopCondition` of `trading_loop` in the workflow JSON |
| Agent prompt or response format | `decide_trade` messages in the workflow JSON (if you change the JSON reply shape, update the `${decide_trade_ref.output.result.*}` references too) |
| Starting cash | `trader.account.initial-balance` in `application.yaml` |
| LLM provider and model | `trader.llm.provider`, `trader.llm.model` in `application.yaml` |
| Cash floor / position cap | `MIN_CASH`, `MAX_POSITION` in `Account` (and the numbers quoted in the system prompt) |
| Tickers and starting prices | `trader.market.starting-prices` in `application.yaml` |
| Market volatility | `randomMove()` in `UpdateMarketWorker` |

