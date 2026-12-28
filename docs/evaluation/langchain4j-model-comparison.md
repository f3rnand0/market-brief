# Gold-set model comparison with LangChain4j

This document describes the opt-in live comparison test, its cost assumptions,
and how to interpret its results.

## Run the comparison

The test compares OpenAI-compatible models on the packaged Gold set using the
production `RunEval` pipeline. Each extractor sees the same labeled Articles
and scoring logic. All runs share one claim-support judge, which must stay
fixed within a comparison.

The test writes a summary and each model's complete Eval report to
`build/reports/langchain4j-gold-set.md`. Build output is not committed. The
committed record of comparison results is the Markdown history in
[`docs/eval-history.md`](../eval-history.md). The test does not persist Eval
reports to the normal report store. Raw model responses and credentials are excluded.

Run it with the OpenCode Go credential injected from 1Password:

```bash
op run --env-file=config/secrets.env -- ./gradlew liveTest --tests '*LangChain4jGoldSetModelComparisonTest'
```

The test currently uses `deepseek-v4.1-flash` and `glm-5.3-flash` as extractors
and `minimax-m3` as the fixed judge. The model names and report path are test
constants. The judge is separate from the extraction candidates. The test
requires `OPENCODE_API_KEY` and calls the OpenCode Go Chat Completions route.
Models that require the Responses API are outside this comparison.

## Cost assumptions

These are USD per million tokens from the OpenCode Go model catalog
(`GET /models`), checked 2026-11-11:

| Model | Input | Output |
| --- | ---: | ---: |
| `deepseek-v4.1-flash` | $0.15 | $0.60 |
| `glm-5.3-flash` | $0.15 | $0.50 |
| `minimax-m3` | $0.30 | $1.20 |

The application config uses the DeepSeek rates for the production extractor and
the MiniMax rates for the production judge. The comparison test supplies rates
for each extractor and the judge. Estimates use standard input/output rates;
they exclude cached-input discounts and DeepSeek's time-based price multiplier.

## Interpretation and limits

`RunEval` evaluates one configured extractor and saves a versioned Eval report.
This test invokes `RunEval` once per extraction model, shares the judge, and
writes a side-by-side comparison without saving reports to the normal Eval
store. It uses the same scoring path as normal evaluation.

The independent Gold annotation review is a separate opt-in test using
`kimi-k3`; it checks every full Article against the
[Gold annotation rubric](gold-annotation-rubric.md) before extraction
comparisons and writes its findings to
`build/reports/gold-2-independent-review.md`. Run it alone with:

```bash
./gradlew test -PgoldReviewOnly --tests 'com.marketbrief.adapters.llm.GoldSetIndependentReviewTest'
```

The OpenCode Go catalog did not include the requested `gpt-6.2-sol`, so the
independent review used the available `kimi-k3` model. Its findings were
adjudicated against the full Articles before the labels were advanced to
`gold-2`. The review report is written to
`build/reports/gold-2-independent-review.md` and is not committed; the labels it
informed are the committed record.

Results compare only the selected models on this fixed corpus. Gold-set item
matching compares outputs with reviewed labels, while support, relevance, and
completeness results depend on the fixed judge; use the deterministic review
samples when interpreting those scores. Model calls are live and may incur
provider costs.
