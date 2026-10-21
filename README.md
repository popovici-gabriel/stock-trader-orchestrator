# stock-trader-orchestrator
<hr>
Agentic Stock Trader Simulated with Netflix Conductor OSS
<hr>
A Java port of the Conductor example `python/agentic_trader_app` from `conductor-oss/awesome-conductor-apps`. An LLM manages a **simulated** stock account (no real trades): once per turn it decides to buy, sell or hold, and Conductor workers carry the decision out.


## What is this?

This project was created using the [Mail & Media Initializr](https://initializr.mam.dev/). Feel free to replace the contents of this file with a description of your project.

Start your application by running it from your IDE of choice or use the command `mvn spring-boot:run`.

Require more information about the generated project? [Check out the Mail & Media Initializr documentation on Confluence](https://mam-confluence.1and1.com/x/aY05AQ).

Or learn more about [Spring Boot and Neo & Hammer](https://mam-confluence.1and1.com/x/Fzn3Bw).

## Netflix Conductor 

Orkes Orchestration engine that runs in the cloud. It is used to orchestrate workflows that span across multiple services and systems. The Orkes Conductor OSS project is an open-source version of the Conductor engine that can be run on-premises or in the cloud.

## SAGA Pattern 

The SAGA pattern is a design pattern for managing distributed transactions in microservices architectures. It ensures data consistency across multiple services by breaking a transaction into a series of smaller, independent steps, each with a corresponding compensating action in case of failure.


### Context overview

```
                    ┌────────────────────────── Orkes / Conductor server ──────────────────────────┐
                    │  workflow: agentic_stock_trader_autonomous (v1)                               │
                    │  - orchestrates the loop, stores state in workflow variables                  │
                    │  - runs the LLM_CHAT_COMPLETE task itself (needs an OpenAI integration)       │
                    └───────────────▲───────────────────────────────────────▲───────────────────────┘
        register / start / poll     │                                       │  poll tasks / return results
                    ┌───────────────┴───────────────┐       ┌───────────────┴───────────────┐
                    │ Main (this JVM)               │       │ Workers (same JVM)            │
                    │ MetadataClient, WorkflowClient│       │ update_market, buy_stock,     │
                    │ prints progress               │       │ sell_stock (TaskRunnerConfig.)│
                    └───────────────────────────────┘       └───────────────────────────────┘
```

Three kinds of work make up the app:

| Who | What |
|-----|------|
| **Conductor server** | Runs the workflow definition: loop control, branching, variable storage, the LLM call. |
| **Workers** (Java) | Stateless functions: simulate the market, execute buys and sells, enforce trading rules. |
| **`Main`** | Registers the definition, starts the workers, starts one workflow execution, and polls it to print progress. |

Key design choice: **the workers hold no state.** Prices, cash and holdings live in *workflow variables*. Each worker receives the current values as input and returns the updated ones, and a `SET_VARIABLE` task writes them back. Every decision and trade is therefore visible in the Conductor UI.

### Workflow definition

Source: `src/main/resources/agentic_stock_trader_workflow.json` (taken unchanged from the Python app).

**Input**

| Parameter | Default | Meaning |
|-----------|---------|---------|
| `instructions` | `Trade actively to grow the account` (set by `Main`) | Free-text guidance for the agent. Pass it as the program arguments. |
| `initial_balance` | `5000` (`inputTemplate`) | Starting cash. |
| `llmProvider` | `openai` (`inputTemplate`) | Name of the LLM integration on the server. |
| `model` | `gpt-5-nano` (`inputTemplate`, overridden by `OPENAI_DEFAULT_MODEL`) | Model to use. |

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
    1. **`update_market`** (worker): moves every price by up to ±5% and computes the account's total value, percentage change and allocation. On the first turn `prices` is empty, so the worker seeds it with the starting prices (AAPL 230, AMZN 190, GOOGL 170, MSFT 420, NVDA 120, TSLA 250).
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
| `last_trade` | `init_account`, `record_*` | Human-readable result of the last turn, fed back to the LLM and printed by `Main` |

### Workers

All live in `src/main/java/greeting/`. Money, prices and percentages are `BigDecimal` (2 decimals for money, 1 for percentages); share counts are `int`. Task def names must match the `SIMPLE` task names in the JSON.

| Worker | Input | Output | Behaviour |
|--------|-------|--------|-----------|
| `UpdateMarketWorker` (`update_market`) | `prices`, `portfolio`, `balance`, `starting_balance` | `prices`, `total_value`, `change_percent`, `allocation` | Random ±5% price move; `total_value = cash + Σ shares × price`; `change_percent` vs. starting balance; allocation per holding plus `cash`. |
| `BuyStockWorker` (`buy_stock`) | `ticker`, `quantity`, `prices`, `balance`, `portfolio` | `balance`, `portfolio`, `message` | Executes the buy unless a rule rejects it (below). |
| `SellStockWorker` (`sell_stock`) | same as buy | `balance`, `portfolio`, `message` | Sells at the current price; refuses unknown tickers, quantity < 1, or more than held. Removes the ticker when its quantity reaches zero. |

**Trading rules** (enforced in `BuyStockWorker`, as fractions of total account value):

- At least **10%** must remain in cash after a buy.
- No more than **40%** of the account may sit in a single stock.

A rejected or invalid trade is **not a task failure**. The worker returns `COMPLETED` with the unchanged balance and portfolio and an explanatory `message` (for example `Could not buy 30 NVDA: it would put more than 40% of the total value in NVDA`). That message ends up in `last_trade` and the agent reads it on its next turn and adapts. The same pattern is used for sells.

### What `Main` does

1. Reads `CONDUCTOR_SERVER_URL` (default `https://developer.orkescloud.com/api`) and builds the client. Orkes auth (`CONDUCTOR_AUTH_KEY` / `CONDUCTOR_AUTH_SECRET`) is added only when both are set.
2. Parses the workflow JSON into a `WorkflowDef` and upserts it (`MetadataClient.updateWorkflowDefs`), so every run overwrites the registered definition.
3. Starts a `TaskRunnerConfigurer` with the three workers (one polling thread each).
4. Starts `agentic_stock_trader_autonomous` v1 with `{instructions, model}` and prints the `Track the agent here:` UI link.
5. Polls the workflow every 2 seconds. Whenever `last_trade` changes, prints it with cash, total value and % change. When the workflow leaves `RUNNING`, prints the final status and output.
6. A shutdown hook (Ctrl+C) terminates the workflow so it is not left waiting for stopped workers, then the workers are shut down.

### Example run (`ouput.txt`)

Run against the Orkes developer server with the default instructions. Condensed, with the story the log tells:

| Turn | Decision | Cash after | Total value (% change) | Notes |
|------|----------|-----------:|-----------------------:|-------|
| 1 | Hold | 5000 | 5000.0 (0.0%) | First turn: no price history yet, so the agent waits. |
| 2 | Buy 10 NVDA @ 120.43 | 3795.7 | 5000.0 (0.0%) | Opens a position of ~24% of the account. |
| 3 | Buy 4 AAPL @ 232.03 | 2867.58 | 5025.2 (0.5%) | Diversifies. |
| 4 | Buy 5 GOOGL @ 168.04 | 2027.38 | 5094.14 (1.9%) | |
| 5 | Buy 5 AMZN @ 177.19 | 1141.43 | 5094.14 (1.9%) | Cash now ~22%. |
| 6 | Hold | 1141.43 | 5033.97 (0.7%) | Waits for a clearer trend. |
| 7 | Buy 1 MSFT @ 483.42 | 658.01 | 5100.23 (2.0%) | Fifth holding; cash drops to ~12.9%. |
| 8–20 | Hold (every turn) | 658.01 | 5100 → 5559 (2.0% → 11.2%) | Another share would push cash below 10%; the cheapest share is more than the spare cash, so the agent holds. |

How to read it:

- **Rules shape the behaviour.** From turn 8 the agent reasons about the 10% cash floor itself ("buying one MSFT … would drop cash to about 3.2%, below the 10% minimum"). The `BuyStockWorker` would reject such a buy anyway, so these are the rules from the system prompt working as designed.
- **How it ended.** `iterations: 20` and `change_percent: 11.2`. The ±20% threshold was never reached, so the loop stopped on the **20-turn cap**. Final status `COMPLETED`.
- **Final account.** Cash 658.01 + 10 NVDA @ 141.89 + 5 GOOGL @ 200.03 + 4 AAPL @ 274.33 + 5 AMZN @ 175.31 + 1 MSFT @ 508.53 = **5559.46** (+11.2% from 5000). The profit came entirely from price drift of the simulated market, since the agent stopped trading after turn 7.
- **Log lines vs. turns.** `Main` polls every 2 seconds and only prints when `last_trade` changes. It reads variables non-atomically, so the total value shown can be one turn behind (turns 4 and 5 show the same 5094.14). Turn 20 has no live line because the workflow finished before the next poll. It appears as `last_trade` in the final output instead.
- **Number formatting.** This log was produced before money values were switched to `BigDecimal`, hence `3795.7` and `5000.0`. Current builds print two decimals (`3795.70`).

### Running it

```bash
export CONDUCTOR_AUTH_KEY=<key>          # Orkes only
export CONDUCTOR_AUTH_SECRET=<secret>    # Orkes only
export CONDUCTOR_SERVER_URL=http://localhost:8080/api   # optional, e.g. for a local server
./gradlew run --args="Only trade NVDA and TSLA"           # args optional
```

The server needs an LLM integration named `openai` (the workflow's `llmProvider`), because `decide_trade` runs server-side. `OPENAI_DEFAULT_MODEL` selects the model.

### Changing the behaviour

| To change… | Edit |
|------------|------|
| Number of turns, ±% stop thresholds | `loopCondition` of `trading_loop` in the workflow JSON |
| Agent prompt or response format | `decide_trade` messages in the workflow JSON (if you change the JSON reply shape, update the `${decide_trade_ref.output.result.*}` references too) |
| Starting cash | `initial_balance` in `inputTemplate` |
| Cash floor / position cap | `MIN_CASH`, `MAX_POSITION` in `TradingSupport` (and the numbers quoted in the system prompt) |
| Tickers and starting prices | `STARTING_PRICES` in `TradingSupport` |
| Market volatility | `randomMove()` in `UpdateMarketWorker` |

