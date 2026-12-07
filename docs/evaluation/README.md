# Evaluation

The 32 packaged Articles were independently reviewed with `kimi-k3` against
the [Gold annotation rubric](gold-annotation-rubric.md), then adjudicated
against their full text. The resulting `gold-2` set contains 254 claims, each
marked `CORE` or `SECONDARY`. Core claims count twice as much as secondary
claims for priority-weighted recall. The extractor baseline has not yet been
run against this version. Support, relevance, and completeness metrics are
model-judged estimates.

Model-comparison commands, provider details, and token rates are documented in
the [LangChain4j model comparison](langchain4j-model-comparison.md).

Remaining improvements:

- Expand the labeled corpus across topics, regions, outlets, and writing
  styles, then establish a separately reviewed holdout set before using added
  Articles for tuning.
- Record human verdicts for a representative claim-quality sample and compare
  them with judge outcomes to measure judge quality.
- Evaluate judge/provider combinations against human-reviewed examples before
  relying on their verdicts.
