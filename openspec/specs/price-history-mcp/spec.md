# price-history-mcp Specification

## Purpose
TBD - created by syncing change add-price-history-mcp-server. Update Purpose after archive.

## Requirements

### Requirement: Price history is recorded per instrument
The system SHALL record every price produced by the `update_market` task in an in-memory price history, keeping at
most a configured number of the most recent prices per instrument, oldest first.

#### Scenario: Prices are recorded after each market update
- **WHEN** `update_market` completes with prices for AAPL and MSFT
- **THEN** the history for AAPL and MSFT each contains the new price as the most recent entry

#### Scenario: History is bounded
- **WHEN** more prices than the configured maximum are recorded for an instrument
- **THEN** only the most recent prices up to the maximum are kept and the oldest are dropped

### Requirement: MCP server exposes a read-only price history tool
The application SHALL run an MCP server that exposes a tool named `get_price_history` accepting an instrument
ticker and returning the recorded prices of that instrument, oldest first. The tool MUST NOT modify any state.

#### Scenario: Known ticker with history
- **WHEN** a client calls `get_price_history` with ticker `AAPL` after three market updates
- **THEN** the response contains three prices for AAPL in chronological order

#### Scenario: Ticker is case-insensitive
- **WHEN** a client calls `get_price_history` with ticker `aapl`
- **THEN** the response contains the history of AAPL

#### Scenario: Unknown ticker
- **WHEN** a client calls `get_price_history` with a ticker that has no history
- **THEN** the response contains an empty price list and no error is raised

### Requirement: MCP endpoint is explicitly secured
The MCP endpoint SHALL be reachable only through an explicit rule in the application security configuration, and
all other application paths MUST remain denied by default.

#### Scenario: MCP endpoint is permitted
- **WHEN** an MCP client calls the configured MCP endpoint
- **THEN** the request is accepted by the application filter chain

#### Scenario: Other paths stay denied
- **WHEN** a request targets an application path other than the permitted ones
- **THEN** the request is denied
