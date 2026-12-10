# Evaluation

## Current Gold set

`gold-3` contains 257 claims across the 32 packaged Articles. Each claim is
marked `CORE` or `SECONDARY`; core claims count twice as much for
priority-weighted recall. The Articles were independently reviewed against the
[Gold annotation rubric](gold-annotation-rubric.md) and adjudicated against
their full text.

## Baseline status

The latest live comparison used `gold-2`, before the current labels were
updated. Its results and the review of every unmatched DeepSeek prediction are
in the [Gold-2 baseline review](gold-2-baseline-review.md). Run a new baseline
before using those results to assess `gold-3`.

Model-comparison instructions, provider details, and token rates are in the
[LangChain4j model comparison](langchain4j-model-comparison.md).

## Remaining improvements

- Expand the labeled corpus across topics, regions, outlets, and writing
  styles, then establish a separately reviewed holdout set before using added
  Articles for tuning.
- Record human verdicts for a representative claim-quality sample and compare
  them with judge outcomes to measure judge quality.
- Evaluate judge/provider combinations against human-reviewed examples before
  relying on their verdicts.
