# Gold-2 baseline review

## Run

Run on 2026-12-09 with the documented harness:

```bash
./gradlew liveTest --tests '*LangChain4jGoldSetModelComparisonTest'
```

The harness evaluated all 32 packaged Articles with the production extractor
`deepseek-v4.1-flash` and comparison extractor `glm-5.3-flash`, using the fixed
`minimax-m3` claim-quality judge. It used Gold version `gold-2` with 254 claims
and generated the comparison report committed at
[`docs/evals/gold-2-model-comparison.md`](../evals/gold-2-model-comparison.md). The current labels are
`gold-3`; this report is not a baseline for that version.

| Extractor | Predictions | Candidate alignment precision | Candidate alignment recall | Priority-weighted recall | Supported relevant precision | Indeterminate judgments | Estimated cost |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `deepseek-v4.1-flash` | 192 | 0.505 | 0.382 | 0.393 | 0.068 | 93.2% | $0.2059 |
| `glm-5.3-flash` | 107 | 0.514 | 0.217 | 0.240 | 0.075 | 92.5% | $0.0789 |

Candidate alignments are review candidates, not confirmed claims. Most quality
judgments were indeterminate, so the support and relevance metrics are
uncertain. This review covers the production DeepSeek extractor's unmatched
predictions; it does not manually adjudicate the GLM predictions.

## DeepSeek unmatched predictions

The report listed 95 predictions without a candidate Gold alignment. Each was
checked against its full Article and the rubric. These dispositions account for
all 95:

| Disposition | Count | Articles / details |
| --- | ---: | --- |
| Already represented by a Gold claim | 88 | article-002, 004, 007, 009, 010, 011, 012, 015, 016, 017, 019, 020, 021, 022, 023, 025, 026, 027, 028, 029, 030, 031, 032 |
| Existing Gold assertions expanded | 2 | article-021: record the £15 Co-op Live maximum and name the operating-cost drivers |
| Low-relevance background | 2 | article-020: M&S's 2019 Rotherham branch closure; article-021: low or free cloakroom examples |
| Added to Gold | 3 | article-019: DP World Tour's attributed $7 billion spending and competitive claim; article-029: memory costs hurting handset demand, and Qualcomm's flat 2027 market forecast |

The three added claims are supported and investor-relevant under the rubric.
The memory-cost claim is `CORE`; the other two are `SECONDARY`. No other
unmatched prediction was judged unsupported or contradicted. The literal
quote-presence score was 1.0, which confirms quote presence but does not prove
semantic support.
