# Report scheduler (Cloudflare Workers)

A Cloudflare Worker whose only job is to dispatch the **Generate Report** GitHub
Actions workflow (`.github/workflows/report.yml`) at 08:50 Europe/Berlin on
weekdays. GitHub Actions still generates the report, restores the archive, and
publishes to GitHub Pages. The Worker does not expose an HTTP route.

## How selection works

Cloudflare cron schedules are UTC. `wrangler.jsonc` configures both UTC
equivalents of 08:50 Berlin time:

| Cron (UTC)       | Berlin offset | Berlin time |
| ---------------- | ------------- | ----------- |
| `50 6 * * 1-5`   | CEST (UTC+2)  | 08:50       |
| `50 7 * * 1-5`   | CET (UTC+1)   | 08:50       |

The handler converts the event's scheduled timestamp to Europe/Berlin and
dispatches only when it reads 08:50. Each weekday therefore produces exactly one
dispatch. Weekends and Munich holidays are still skipped by the application's
`ReportCalendar`.

## Dispatch

The Worker mints a short-lived installation token for the GitHub App, scoped to
`f3rnand0/market-brief` with `actions: write`, then calls the workflow-dispatch
endpoint with `ref: main` and a blank `report_date`. A blank date makes the
workflow select yesterday in Europe/Berlin.

- HTTP `204` means GitHub accepted the dispatch.
- Network errors, `429`, and `5xx` are retried up to three attempts, honoring
  `Retry-After`.
- Other `4xx` responses fail the invocation without retrying.

Logs are structured JSON with the scheduled time, cron, and outcome. Keys and
tokens are never logged.

## One-time setup

Requires Node 26.15.0 (see `.nvmrc`). The workflow no longer has a `schedule`
trigger, so no daily run happens until this Worker is deployed and its secret is set.

1. **GitHub App.** Create a GitHub App with **Actions: write** repository
   permission and install it only on `f3rnand0/market-brief`. Generate a private
   key (PKCS#1 PEM or PKCS#8 PEM both work).
2. **Worker variables.** Set `GITHUB_APP_ID` and `GITHUB_APP_INSTALLATION_ID` in
   `wrangler.jsonc` `vars`. The installation ID is in the App installation URL.
3. **Worker secret.** From this directory:

   ```bash
   npm install
   npx wrangler secret put GITHUB_APP_PRIVATE_KEY   # paste the full PEM
   ```

4. **Deploy.**

   ```bash
   npm run deploy
   ```

## Verify

- Run `npm test` and `npm run typecheck` before deploying.
- In the Cloudflare dashboard, open the Worker's logs. A weekday at 08:50 Berlin
  logs `dispatched report workflow`; the other trigger logs
  `skipped non-dispatch trigger`.
- In GitHub, confirm a **Generate Report** run started on `main` through
  `workflow_dispatch`. Afterwards, confirm the Pages manifest at `reports/index.json`
  lists the expected report date.

## Local development

`npm run dev` starts `wrangler dev --test-scheduled`. Trigger the handler with
`curl "http://localhost:8787/cdn-cgi/handler/scheduled?cron=50+6+*+*+1-5"`. The
handler uses the current time, so a local invocation dispatches only when it runs
at 08:50 Berlin. Local runs need `GITHUB_APP_PRIVATE_KEY` in `.dev.vars`
(gitignored) and real App values in the variables, and they dispatch the real
workflow. Use this only for a deliberate test.

## Manual runs and backfills

Dispatch **Generate Report** from the Actions tab, or with the GitHub CLI:

```bash
gh workflow run report.yml --repo f3rnand0/market-brief --ref main -f report_date=2026-12-11
```

Leave `report_date` blank to generate yesterday's report. Backfill rules are in
[the architecture guide](../../../docs/ARCHITECTURE.md#3-application-layer-application).
