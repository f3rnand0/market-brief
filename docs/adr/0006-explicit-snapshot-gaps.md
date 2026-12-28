# Preserve missing snapshot values as explicit gaps

## Decision

`Snapshot` carries the requested `Instrument`s that could not be resolved. The
report renders a missing summary index as `"<index>: data unavailable."` and
uses "No major index moves." only when neither summary index is quoted or listed as
missing.
Persist and render the `missing` set. Evaluation does not score snapshot gaps;
market-data adapters use separate fixture tests.

## Rationale and consequences

A provider outage, rate limit, or schema change can leave an index unknown while
the rest of the report is still useful. Rendering the gap as "No major index
moves." would assert an unobserved market state (PRD §§1–2, ADR-0001).

Adapters that omit instruments must record them in `missing`;
`CompositeMarketDataFetcher` does so. `Snapshot` rejects an instrument that is
both missing and quoted. The `missing` default (`emptySet()`) is for callers
that know the snapshot is complete; `Snapshot` cannot infer producer coverage.
