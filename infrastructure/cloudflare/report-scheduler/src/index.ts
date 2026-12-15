import { createAppJwt } from "./github-app.ts";
import { isBerlinDispatchTime } from "./schedule.ts";

export interface Env {
  GITHUB_APP_ID: string;
  GITHUB_APP_INSTALLATION_ID: string;
  GITHUB_APP_PRIVATE_KEY: string;
  GITHUB_OWNER: string;
  GITHUB_REPO: string;
  GITHUB_WORKFLOW_FILE: string;
  GITHUB_REF: string;
}

const GITHUB_API_URL = "https://api.github.com";
const MAX_ATTEMPTS = 3;
const BASE_RETRY_DELAY_MS = 1_000;
const MAX_RETRY_DELAY_MS = 30_000;

export default {
  async scheduled(event: ScheduledController, env: Env): Promise<void> {
    const scheduledAt = new Date(event.scheduledTime).toISOString();
    if (!isBerlinDispatchTime(event.scheduledTime)) {
      log("info", "skipped non-dispatch trigger", { scheduledAt, cron: event.cron });
      return;
    }
    try {
      const token = await createInstallationToken(env);
      await dispatchReportWorkflow(env, token);
      log("info", "dispatched report workflow", { scheduledAt, cron: event.cron, ref: env.GITHUB_REF });
    } catch (error) {
      log("error", "failed to dispatch report workflow", { scheduledAt, cron: event.cron, error: errorMessage(error) });
      throw error;
    }
  },
} satisfies ExportedHandler<Env>;

async function createInstallationToken(env: Env): Promise<string> {
  const jwt = await createAppJwt(env.GITHUB_APP_ID, env.GITHUB_APP_PRIVATE_KEY, Math.floor(Date.now() / 1000));
  const response = await fetchWithRetry(
    `${GITHUB_API_URL}/app/installations/${env.GITHUB_APP_INSTALLATION_ID}/access_tokens`,
    {
      method: "POST",
      headers: { ...githubHeaders(), Authorization: `Bearer ${jwt}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        repositories: [env.GITHUB_REPO],
        permissions: { actions: "write" },
      }),
    },
  );
  if (response.status !== 201) {
    throw new Error(`GitHub installation token request failed with HTTP ${response.status}`);
  }
  const body = (await response.json()) as { token?: unknown };
  if (typeof body.token !== "string") {
    throw new Error("GitHub installation token response did not include a token");
  }
  return body.token;
}

async function dispatchReportWorkflow(env: Env, token: string): Promise<void> {
  const response = await fetchWithRetry(
    `${GITHUB_API_URL}/repos/${env.GITHUB_OWNER}/${env.GITHUB_REPO}/actions/workflows/${env.GITHUB_WORKFLOW_FILE}/dispatches`,
    {
      method: "POST",
      headers: { ...githubHeaders(), Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ ref: env.GITHUB_REF, inputs: { report_date: "" } }),
    },
  );
  if (response.status !== 204) {
    throw new Error(`GitHub workflow dispatch failed with HTTP ${response.status}`);
  }
}

async function fetchWithRetry(url: string, init: RequestInit): Promise<Response> {
  for (let attempt = 1; ; attempt++) {
    let response: Response;
    try {
      response = await fetch(url, init);
    } catch (error) {
      if (attempt >= MAX_ATTEMPTS) {
        throw error;
      }
      log("warn", "GitHub request failed; retrying", { attempt, error: errorMessage(error) });
      await sleep(retryDelayMs(attempt));
      continue;
    }
    if (!isRetryableStatus(response.status) || attempt >= MAX_ATTEMPTS) {
      return response;
    }
    log("warn", "GitHub request returned a retryable status", { attempt, status: response.status });
    await sleep(retryAfterMs(response) ?? retryDelayMs(attempt));
  }
}

function isRetryableStatus(status: number): boolean {
  return status === 429 || status >= 500;
}

function retryAfterMs(response: Response): number | undefined {
  const seconds = Number(response.headers.get("Retry-After"));
  if (!Number.isFinite(seconds) || seconds < 0) {
    return undefined;
  }
  return Math.min(seconds * 1_000, MAX_RETRY_DELAY_MS);
}

function retryDelayMs(attempt: number): number {
  return Math.min(BASE_RETRY_DELAY_MS * 2 ** (attempt - 1), MAX_RETRY_DELAY_MS);
}

function githubHeaders(): Record<string, string> {
  return {
    Accept: "application/vnd.github+json",
    "X-GitHub-Api-Version": "2022-11-28",
    "User-Agent": "market-brief-report-scheduler",
  };
}

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function errorMessage(error: unknown): string {
  return error instanceof Error ? error.message : String(error);
}

function log(level: "info" | "warn" | "error", message: string, fields: Record<string, unknown>): void {
  console.log(JSON.stringify({ level, message, ...fields }));
}
