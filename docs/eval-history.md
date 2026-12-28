# Evaluation history

## 2026-12-22 — Eval report

### Inputs and models

| Input | Value |
| --- | --- |
| Gold set | `gold-3` |
| Articles | 32 (`article-001` through `article-032`) |
| Extraction model | `deepseek-v4.1-flash` |
| Claim-quality judge | `minimax-m3` |
| Duration | About 23 minutes |
| Estimated cost | 0.18112425 USD |
| Full report files | `storage.evalsDir/a44e18d0-73eb-46ed-824c-f24ba137ebf1.json` and `storage.evalsDir/a44e18d0-73eb-46ed-824c-f24ba137ebf1.md` (default: `data/evals`) |

### Results

| Extraction model | Predicted items | Expected items | Exact precision / recall | Normalized exact precision / recall | Field precision / recall | Candidate alignment precision / recall | Missing values / count | Quote presence | Priority recall / core / secondary | Supported relevant precision | Unsupported / incomplete / low-relevance rates | Supported / indeterminate / unsupported claims | Estimated cost (USD) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `deepseek-v4.1-flash` | 177 | 257 | 0.000 / 0.000 | 0.000 / 0.000 | 0.309 / 0.213 | 0.525 / 0.362 | 1.000 / 257 | 1.000 | 0.375 / 0.436 / 0.342 | 0.085 | 0.000 / 0.000 / 0.000 | 0.085 / 0.915 / 0.000 | 0.18112425 |

No exact Gold items matched. Normalized-exact scoring also found no matches. Candidate claim alignment had precision/recall of 0.525 / 0.362. Field-level precision/recall was 0.309 / 0.213. Priority-weighted recall was 0.375, with core/secondary recall of 0.436 / 0.342. Citation quotes were present for 100.0% of predictions. The judge marked 8.5% supported, 91.5% indeterminate, and 0.0% unsupported. Supported relevant precision was 0.085. Unsupported or contradicted, incomplete, and low-relevance rates were 0.000, 0.000, and 0.000. The report recorded 257 missing expected items.

Usage: 164607 input tokens, 168243 output tokens across 209 model calls.


## 2026-11-20 — Eval report

### Inputs and models

| Input | Value |
| --- | --- |
| Gold set | `gold-1` |
| Articles | 32 (`article-001` through `article-032`) |
| Extraction model | `deepseek-v4.1-flash` |
| Claim-support judge | `minimax-m3` |
| Duration | About 39 minutes |
| Estimated cost | 0.14624565 USD |
| Full report files | `storage.evalsDir/8c077a67-2494-42f4-843e-8ecd8c4874e8.json` and `storage.evalsDir/8c077a67-2494-42f4-843e-8ecd8c4874e8.md` (default: `data/evals`) |

### Results

| Extraction model | Predicted items | Expected items | Exact precision / recall | Normalized exact precision / recall | Field precision / recall | Candidate alignment precision / recall | Missing values / count | Quote presence | Supported / indeterminate / unsupported claims | Estimated cost (USD) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `deepseek-v4.1-flash` | 208 | 32 | 0.000 / 0.000 | 0.000 / 0.000 | 0.068 / 0.442 | 0.101 / 0.656 | 1.000 / 32 | 1.000 | 0.745 / 0.255 / 0.000 | 0.14624565 |

No exact Gold items matched. Normalized-exact scoring also found no matches.
Candidate claim alignment had precision/recall of 0.101 / 0.656. Field-level
precision/recall was 0.068 / 0.442. Citation quotes were present for 100.0% of
predictions. The judge marked 74.5% supported, 25.5% indeterminate, and 0.0%
unsupported. The report recorded 32 missing expected items.

Usage: 155121 input tokens, 168842 output tokens across 240 model calls.

## 2026-11-20 — Gold-set model comparison

### Inputs and models

| Input | Value |
| --- | --- |
| Gold set | `gold-1` |
| Articles | 32 (`article-001` through `article-032`) |
| Extraction models | `deepseek-v4.1-flash`, `glm-5.3-flash` |
| Claim-support judge | `minimax-m3` |
| Duration | About 45 minutes |
| Estimated combined cost | $0.2023471 USD |
| Full report | `build/reports/langchain4j-gold-set.md` |

### Results

| Extraction model | Predicted items | Exact precision / recall | Field precision / recall | Quote presence | Supported / indeterminate claims | Estimated cost (USD) |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `deepseek-v4.1-flash` | 202 | 0.000 / 0.000 | 0.069 / 0.433 | 1.000 | 0.698 / 0.302 | 0.14999625 |
| `glm-5.3-flash` | 131 | 0.000 / 0.000 | 0.101 / 0.415 | 1.000 | 0.489 / 0.511 | 0.05235085 |

Neither model exactly matched a Gold item. Field-level scores show partial
agreement; quote presence was 100% for both. This comparison predates candidate
claim-alignment scoring.
