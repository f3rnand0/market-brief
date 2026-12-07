# Snapshot numbers come from market-data APIs

## Decision

Use market-data APIs for snapshot levels and moves. The LLM may extract a
cited explanation for a move, but it does not supply the snapshot number.

Yahoo Finance is primary; CNBC fills fixed-income gaps. Query both sources
concurrently and prefer Yahoo when both return the same instrument.

## Rationale

Provider-reported values stay distinct from numbers extracted from article
prose, and the report can still include a source-backed explanation for a move.
