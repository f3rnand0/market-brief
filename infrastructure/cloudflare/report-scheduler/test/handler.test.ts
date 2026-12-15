import assert from "node:assert/strict";
import { generateKeyPairSync } from "node:crypto";
import { afterEach, test } from "node:test";
import handler, { type Env } from "../src/index.ts";

const { privateKey } = generateKeyPairSync("rsa", {
  modulusLength: 2048,
  privateKeyEncoding: { type: "pkcs1", format: "pem" },
  publicKeyEncoding: { type: "spki", format: "pem" },
});

const env: Env = {
  GITHUB_APP_ID: "12345",
  GITHUB_APP_INSTALLATION_ID: "67890",
  GITHUB_APP_PRIVATE_KEY: privateKey,
  GITHUB_OWNER: "f3rnand0",
  GITHUB_REPO: "market-brief",
  GITHUB_WORKFLOW_FILE: "report.yml",
  GITHUB_REF: "main",
};

const originalFetch = globalThis.fetch;
const originalLog = console.log;

afterEach(() => {
  globalThis.fetch = originalFetch;
  console.log = originalLog;
});

function scheduledEvent(scheduledTime: string): ScheduledController {
  return { scheduledTime: Date.parse(scheduledTime), cron: "", noRetry() {} } as unknown as ScheduledController;
}

test("ignores the trigger that is not 08:50 Berlin", async () => {
  const calls: string[] = [];
  globalThis.fetch = (async (url: string | URL | Request) => {
    calls.push(String(url));
    return new Response(null, { status: 500 });
  }) as typeof fetch;
  console.log = () => {};

  await handler.scheduled(scheduledEvent("2026-07-06T07:50:00Z"), env);

  assert.deepEqual(calls, []);
});

test("mints a repo-scoped token and dispatches report.yml with a blank report_date", async () => {
  const requests: { url: string; init: RequestInit }[] = [];
  globalThis.fetch = (async (url: string | URL | Request, init?: RequestInit) => {
    requests.push({ url: String(url), init: init ?? {} });
    if (String(url).endsWith("/access_tokens")) {
      return Response.json({ token: "installation-token" }, { status: 201 });
    }
    return new Response(null, { status: 204 });
  }) as typeof fetch;
  console.log = () => {};

  await handler.scheduled(scheduledEvent("2026-07-06T06:50:00Z"), env);

  assert.equal(requests[0].url, "https://api.github.com/app/installations/67890/access_tokens");
  assert.deepEqual(JSON.parse(String(requests[0].init.body)), {
    repositories: ["market-brief"],
    permissions: { actions: "write" },
  });
  assert.equal(requests[1].url, "https://api.github.com/repos/f3rnand0/market-brief/actions/workflows/report.yml/dispatches");
  assert.equal((requests[1].init.headers as Record<string, string>).Authorization, "Bearer installation-token");
  assert.deepEqual(JSON.parse(String(requests[1].init.body)), { ref: "main", inputs: { report_date: "" } });
});

test("retries a 5xx dispatch response before succeeding", async () => {
  let dispatches = 0;
  globalThis.fetch = (async (url: string | URL | Request) => {
    if (String(url).endsWith("/access_tokens")) {
      return Response.json({ token: "installation-token" }, { status: 201 });
    }
    dispatches++;
    return new Response(null, { status: dispatches === 1 ? 502 : 204 });
  }) as typeof fetch;
  console.log = () => {};

  await handler.scheduled(scheduledEvent("2026-07-06T06:50:00Z"), env);

  assert.equal(dispatches, 2);
});

test("fails without retrying on a 4xx dispatch response", async () => {
  let dispatches = 0;
  globalThis.fetch = (async (url: string | URL | Request) => {
    if (String(url).endsWith("/access_tokens")) {
      return Response.json({ token: "installation-token" }, { status: 201 });
    }
    dispatches++;
    return new Response(null, { status: 403 });
  }) as typeof fetch;
  console.log = () => {};

  await assert.rejects(
    handler.scheduled(scheduledEvent("2026-07-06T06:50:00Z"), env),
    /HTTP 403/,
  );
  assert.equal(dispatches, 1);
});
