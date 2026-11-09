# Simulated Stock Trader Workflow

```mermaid
flowchart TD
    A[Initialize account] --> B[Update market]
    B --> C[Decide: buy, sell, or hold]
    C --> D{Action?}
    D -- Buy --> E[Buy stock]
    D -- Sell --> F[Sell stock]
    D -- Hold --> G[Hold]
    E --> H[Record result]
    F --> H
    G --> H
    H --> I{Under X iterations<br/>and absolute market change under 20%?}
    I -- Yes --> B
    I -- No --> J[Return workflow output]
```
