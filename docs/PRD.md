# PRD — Daily Global Market Summary

This document defines product goals and output requirements. The
[architecture guide](ARCHITECTURE.md) records implemented behavior and current
limitations; consult it before describing the system as it runs today.

## 1. Problem & purpose

Investors need a concise daily account of global investment markets for the
previous day. The service gathers news and market data from free sources,
extracts cited news items, and assembles a structured report.

## 2. Goals

- Produce a daily report with a summary, market snapshot, regional news, and
  company and sector news.
- **Discover** articles deterministically from RSS feeds and GDELT; the
  evaluation pipeline uses a fixed, packaged corpus.
- **Fetch publisher-page text** for each live news candidate before extraction.
  A headline or RSS teaser alone is not an eligible `Article`; skip candidates
  when publisher text cannot be retrieved or extracted.
- **Extract** each article into typed `NewsItem`s via an LLM that returns JSON,
  parsed into typed items.
- Measure extraction quality against a fixed labeled corpus; use the results to
  improve accuracy, citation support, and completeness.
- Use free sources for news and market data. LLM API usage may incur
  pay-as-you-go costs.

## 3. Non-goals (v1)

- No paid news or market-data subscriptions. Pay-as-you-go LLM API usage is in
  scope; fixed-fee LLM subscriptions are out of scope.
- No real-time intraday updates — the report is a daily batch.
- No multi-user auth — internal tool.
- No database — JSON snapshots to disk.

## 4. Audience

Internal team; English; concise. Factual integrity matters more than editorial
polish.

## 5. Output / deliverable

- A structured **report** as JSON (the source of truth, and what evals score).
- A rendered **HTML page** (kotlinx.html) presenting the four sections.
- HTML citations link directly to the publisher Article page. The page shows
  when the report was generated and how many distinct cited Articles it covers.
- Email delivery is out of scope for v1.

### 5.1 The report sections

1. **Transition banner** — the top news of the day, shown at the top of the
   page. It cycles one item at a time, each for five seconds, and it is the
   only place that repeats items from the other sections. Up to three items are
   shown. Items are chosen from the other-news section: an item is eligible when
   one of its `%` metrics has an absolute value of at least 1.0, and the largest
   move comes first. When no item is eligible, the first three other-news items
   are shown in their order, whether or not they carry a metric.
   Each item shows its headline of at most eight words, then its assertion; when an
   item has no headline, its assertion is the title. The
   banner has no separate day title or summary paragraph.
2. **Markets** — the index board, then the cross-asset monitor. The index board
   lists S&P 500, Nasdaq Composite (US), Shanghai Composite, Hang Seng (China),
   STOXX Europe 600, DAX 40 (Europe), Nikkei 225 (Japan) and FTSE 100 (UK), in
   that order. The summary sentence (S&P 500 and Nasdaq Composite levels and
   moves) sits below the index board. Missing index data is reported as
   unavailable, never as "no moves". Values and percentages always show two
   decimals. Each daily move shows a direction emoji (📈 for up, 📉 for down,
   ➖ for zero) and a signed percentage such as `+0.18%`. Fixed income shows
   its yield value and percentage move like the other asset classes, with the
   direction following the yield's own move. Figures come from the market-data
   API, never from the LLM.
3. **Other important news** — global macro and market news, at most four items.
4. **Regional desks** — the most relevant market news per region: US, China,
   Europe, Latam, Asia, with at most four items per region and at most two per
   outlet.
5. **Company watch** (company and sector news) — the most relevant news about the biggest
   companies and sectors, up to four items balanced across US / China / Global
   (not US-only). A company appears at most once in this section.

Each `NewsItem` appears in at most one of sections 3 to 5, and company and sector
items are never duplicated into the regional sections. The transition banner
may repeat any of them. Duplicate news items with the same type, normalized subjects, and normalized
assertion are removed across the report before section selection.

News items carry no type, region or other tags in the rendered page, and no
emoji except the market direction indicators.

## 6. Information integrity

Use [`GLOSSARY.md`](GLOSSARY.md) for canonical domain terms. Every extracted
`NewsItem` needs article quotes supporting its assertion. Snapshot values come
from market-data APIs; LLM extraction does not supply market numbers.

## 7. Instrument set (snapshot)

- **Equities**: S&P 500, Nasdaq Composite, STOXX Europe 600, FTSE 100, DAX 40,
  Nikkei 225, Shanghai Composite, Hang Seng
- **Fixed Income**: US 10Y, Germany 10Y, France 10Y, UK 10Y, Japan 10Y, China 10Y
- **FX & Volatility**: EUR/USD, USD/CNY, VIX
- **Commodities**: Gold, Silver, Copper, Brent, WTI
- **Crypto**: Bitcoin, Ethereum

## 8. Data sources (free only)

- Use free market-data APIs and deterministic RSS/GDELT discovery. Current
  source wiring is documented in [`ARCHITECTURE.md`](ARCHITECTURE.md).

## 9. Tech stack

Kotlin + Ktor + LangChain4j. A single **OpenAI-compatible** chat-model
abstraction (`baseUrl` + `model` + `apiKey` from env) so DeepSeek, Kimi,
Ollama, OpenRouter, etc. are swappable. Extraction uses LangChain4j
JSON-object output parsed into typed `NewsItem`s. HTML rendering via `kotlinx.html`.

## 10. Schedule and persistence

- Generate one report per eligible weekday, using the **previous calendar
  day** as its news window. Production runs on a short-lived GitHub Actions
  runner, dispatched at about **09:00 Europe/Berlin** (CET/CEST aware).
- The same generator can also run inside the long-lived server on its own
  09:00 schedule. Those runs write JSON and HTML to local storage only; they are
  not published to GitHub Pages.
- Publish report JSON and HTML to GitHub Pages and retain reports in a
  30-calendar-day window anchored at the newest archived report date. Evaluation
  results remain JSON files; no database is required.
- A later scheduled run generates its own report date; it does not fill earlier
  gaps automatically. Recover a missed date through a manual backfill while it
  remains in the retained archive window.

## 11. Evaluation & improvement loop

- **Gold set**: manually labeled expected `NewsItem`s for packaged Articles,
  with each included claim marked `CORE` or `SECONDARY`. Inclusion and priority
  follow the [Gold annotation rubric](evaluation/gold-annotation-rubric.md).
  Snapshot values are market-data adapter outputs, not LLM
  extraction results; verify them with recorded market-data fixtures instead of
  including them in the extraction eval.
- Metrics:
  - **accuracy** — field-level precision/recall vs gold.
  - **priority-weighted recall** — candidate coverage weighted 2:1 for core
    versus secondary Gold claims.
  - **supported relevant precision** — share of predicted claims judged both
    supported by their citations and relevant to an investor-focused report.
  - **unsupported claims** — share of assertions that add facts, overstate the
    Article, or conflict with it (LLM-as-judge + manual sample).
  - **incomplete claims** — share judged to omit material qualifiers, numbers,
    time frames, attribution, direction, or uncertainty.
  - **low-relevance output** — share of supported claims judged to add little
    value to the intended report.
  - **missing values** — recall of expected-but-omitted items.
  - **cost** — estimated LLM spend per report and per `NewsItem`, based on
    reported token counts and configured token rates. Report cost as unavailable
    when usage or rates are missing; do not substitute zero.
- Output: a **versioned eval report** (JSON + Markdown).
- Loop: measure → root-cause → change → re-measure.

The evaluation inputs, metrics, and limitations are documented in
[`ARCHITECTURE.md`](ARCHITECTURE.md).

## 12. Out of scope

Email delivery, multi-user, database persistence, paid news or market-data
services, intraday updates, and AI-agent web browsing (open-ended discovery).
