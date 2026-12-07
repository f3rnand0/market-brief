# Extract Articles concurrently with a fixed limit

## Decision

`GenerateDailyReport` extracts Articles concurrently, with at most four LLM
requests in flight (`extractionParallelism`). Give each Article its own
request. `awaitAll` restores input order before section assembly, so request
completion timing does not change report ordering.

## Consequences

The composition root can tune the permit count per provider. LangChain4j uses
its asynchronous chat API and retries transient failures, so each permit holds
a pending request without blocking a thread. Empty or malformed output
contributes no items for that Article. Provider and transport failures fail the
run; no report is saved.
