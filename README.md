# market-brief

A Kotlin service that generates a daily summary of the most important global
investment-market news — index moves, an asset-class snapshot, and regional and
company/sector news — from free web sources and market data.

## Requirements

- JDK 25 (Temurin recommended) — the Gradle wrapper handles the rest.

See [`docs/PRD.md`](docs/PRD.md) for the product spec,
[`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the design, and
[`docs/GLOSSARY.md`](docs/GLOSSARY.md) for domain vocabulary.

## Run the server

Set the API key variable named by `llm.apiKeyEnv` in
[`config/application.yml`](config/application.yml) before starting the server;
see [Configuration](#configuration).

```bash
./gradlew run
# then: curl http://localhost:8080/health
```

`PORT` overrides the default port 8080:

```bash
PORT=9000 ./gradlew run
```

The server reads configured RSS feeds and GDELT, fetches market data, and uses
the configured LLM provider. The packaged corpus is used for evaluation, not
live report generation. Generate and retrieve a report:

```bash
curl -X POST http://localhost:8080/report/generate
# The response contains the report date. Substitute it in either URL:
curl http://localhost:8080/report/2026-10-28
curl http://localhost:8080/report/2026-10-28.html
# Open http://localhost:8080/ for the latest saved HTML report
```

The endpoint uses today's report date and covers the previous calendar day.
The server scheduler runs at 09:00 Europe/Berlin on eligible report days. The
home page renders the latest saved report. JSON reports are saved under
`storage.reportsDir` (default `data/reports`) as `<date>.json`; the dated HTML
endpoint renders a saved report in its response. To save the HTML locally:

```bash
curl http://localhost:8080/report/2026-10-28.html \
  --output 2026-10-28.html
```

Run the one-shot generator locally with `./gradlew run --args=generate-report`.
By default, it uses the Europe/Berlin calendar, covers the previous calendar
day, skips ineligible run days, retains reports within 30 calendar days of the
newest archived report, and writes a static site to `site/`. Set
`REPORT_DATE=YYYY-MM-DD` to generate a specific report date locally.

GitHub Actions restores the JSON archive from the current GitHub Pages site,
adds a missing report, and deploys the complete site. Report files are not
committed to a Git branch. To backfill a missing report, manually run **Generate
Report** and enter its date as `YYYY-MM-DD`; the date must be within the archive
window when an archive already exists. Configure the repository's Pages source
as **GitHub Actions** and add the `OPENCODE_API_KEY` Actions secret before
scheduled runs. The [architecture guide](docs/ARCHITECTURE.md#3-application-layer-application)
describes the scheduler, archive, and recovery behavior.

A Cloudflare Worker in
[`infrastructure/cloudflare/report-scheduler/`](infrastructure/cloudflare/report-scheduler/README.md)
dispatches **Generate Report** at 08:50 Europe/Berlin. It needs a GitHub App and
a Worker secret; its README covers setup, verification, and manual runs.

See [section 2.4](docs/ARCHITECTURE.md#24-section-assembly-rules) for report
selection and [section 4](docs/ARCHITECTURE.md#4-adapters-layer-adapters) for
source-failure behavior.

## Configuration

Runtime settings for the LLM live in
[`config/application.yml`](config/application.yml). Set
`MARKET_BRIEF_CONFIG` to load a different file. Report extraction and citation
evaluation use the same configured model. The server validates its LLM
configuration at startup.

The API key is a secret and never lives in the repository. It is injected from
1Password at runtime:

```bash
cp config/secrets.env.example config/secrets.env   # then edit the op:// reference
op run --env-file=config/secrets.env -- ./gradlew run
```

`config/secrets.env` holds only 1Password references (`op://vault/item/field`)
and is gitignored. Other secret injectors can set the environment variable
named by `llm.apiKeyEnv`.

Eval results: each `RunEval` writes its full JSON and Markdown report to
`storage.evalsDir` (`data/evals`, gitignored), overwrites the committed
`docs/evals/latest.json` and `docs/evals/latest.md`, and appends a summary to
[`docs/eval-history.md`](docs/eval-history.md).

## Test

```bash
./gradlew test
```

Live tests (tagged `live`) call external services: the configured LLM provider
and live news feeds. They are excluded from `test` and `build`. Run them explicitly with credentials:

```bash
op run --env-file=config/secrets.env -- ./gradlew liveTest
```

## Checks

Run the local quality checks with:

```bash
./gradlew check
```

The tracked Git hook runs ktlint before each push. Enable it once per clone:

```bash
git config core.hooksPath .githooks
```

The hook runs `./gradlew ktlintCheck`.
