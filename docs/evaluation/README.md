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

**Question:** Did the model capture the Article's important information
faithfully, and avoid adding low-value or misleading claims?

**Gold-2 finding:** For the 95 unmatched DeepSeek predictions reviewed, the
audit found no unsupported or contradicted claims and only two low-relevance
background claims. It judged 88 as already represented by Gold claims, two as
useful expansions, and three as valid additions. This supports fidelity and
restraint in the reviewed subset; overall completeness remains unproven.
Candidate recall (0.382) and priority-weighted recall (0.393) are alignment
proxies, and 93.2% of the judge's claims were indeterminate. See the [baseline
review](gold-2-baseline-review.md) for the full findings and limits.

Model-comparison instructions, provider details, and token rates are in the
[LangChain4j model comparison](langchain4j-model-comparison.md).

## Remaining improvements

- Expand the labeled corpus across topics, regions, outlets, and writing
  styles, then establish a separately reviewed holdout set before using added
  Articles for tuning.
- Manually adjudicate unmatched predictions and Gold claims before treating
  candidate alignment recall as missed coverage; report human-reviewed coverage
  separately from alignment proxies.
- Record human verdicts for a representative claim-quality sample, compare
  them with judge outcomes, and evaluate judge/provider combinations against
  those examples before relying on automated verdicts.
