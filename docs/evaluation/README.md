# Evaluation

## Current Gold set

`gold-3` is the current Gold set: 257 claims across 32 packaged Articles. Each
claim is `CORE` or `SECONDARY`; core claims count twice in priority-weighted
recall. The Articles were reviewed against the
[Gold annotation rubric](gold-annotation-rubric.md) and adjudicated against
their full text. `gold-3` adds three claims to `gold-2` (articles 019, 021, and
029).

## Current baseline

The latest run is `gold-3`, with `deepseek-v4.1-flash` as extractor and
`minimax-m3` as judge. Its full report is in
[`docs/evals/latest.md`](../evals/latest.md), and its summary is the top entry
in [`docs/eval-history.md`](../eval-history.md).

Read the results with these limits:

- **Use candidate alignment and field-level scores.** Exact precision and recall
  are 0 in every run, because exact matching requires every field to agree.
  Candidate alignment is a review proxy, not a count of confirmed claims.
- **The judge mostly abstains.** Most judgments are `INDETERMINATE`, so the
  support, completeness, and relevance rates describe few verdicts. Zero
  unsupported, incomplete, or low-relevance rates mean no verdict was reached,
  not that the claims were checked.
- **Quote presence is a literal check.** It confirms the quoted text appears in
  the Article, not that the quote supports the claim.
- **Gold versions are not directly comparable.** Results on `gold-2` do not
  measure change against `gold-3` without a rerun on the current labels.

## Earlier baseline: gold-2

The `gold-2` comparison is historical. It is committed as
[`docs/evals/gold-2-model-comparison.md`](../evals/gold-2-model-comparison.md).
The [Gold-2 baseline review](gold-2-baseline-review.md) audits every unmatched
DeepSeek prediction. It found no unsupported or contradicted claims, two
low-relevance background claims, and 95 unmatched predictions: 88 already
represented in Gold, two expansions of existing claims, and three added claims.
That supports fidelity in the reviewed subset. It does not show overall
completeness.

Model-comparison instructions, provider details, and token rates are in the
[LangChain4j model comparison](langchain4j-model-comparison.md).

## Remaining improvements

- Find out why the judge returns `INDETERMINATE` for most claims, then test a
  prompt or provider change against a reviewed sample before relying on the
  verdicts.
- Record human verdicts for a representative claim-quality sample. Compare them
  with judge outcomes before relying on automated verdicts.
- Manually adjudicate unmatched predictions and Gold claims before treating
  candidate alignment recall as missed coverage. Report human-reviewed coverage
  separately from alignment proxies.
- Expand the labeled corpus across topics, regions, outlets, and writing styles.
  Then establish a separately reviewed holdout set before using added Articles
  for tuning.
