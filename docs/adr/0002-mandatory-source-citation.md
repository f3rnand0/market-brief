# Every NewsItem carries a source citation

## Decision

Every `NewsItem` must carry a `source` containing an Article ID and one or more
quote spans intended to support its assertion. An item without a citation is
an extraction failure.

## Consequences

`NewsItem` construction checks that the citation and quote spans are non-empty;
it does not verify the quotes against Article text. The extractor drops
candidates that fail construction. [`RunEval`](../ARCHITECTURE.md#6-evaluation-pipeline)
checks quote presence and uses a judge to estimate semantic support. It does
not compare citations against Gold citations.
