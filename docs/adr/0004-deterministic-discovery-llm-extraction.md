# Discover Articles deterministically; use the LLM for extraction

## Decision

Discover live Articles from configured RSS feeds and GDELT. Use the packaged
corpus for evaluation. The LLM extracts `NewsItem`s from Articles; it does not
browse the open web to find them.

## Rationale

Deterministic discovery makes inputs reproducible and auditable, and avoids
spending tokens on pages that will be discarded. The instrument set and regions
are fixed, so relevant outlets can be enumerated. LLM usage stays within
extraction.
