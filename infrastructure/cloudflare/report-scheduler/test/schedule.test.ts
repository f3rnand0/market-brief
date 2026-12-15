import assert from "node:assert/strict";
import { test } from "node:test";
import { isBerlinDispatchTime } from "../src/schedule.ts";

test("selects 08:50 Berlin under CEST and CET", () => {
  assert.equal(isBerlinDispatchTime(Date.parse("2026-07-06T06:50:00Z")), true);
  assert.equal(isBerlinDispatchTime(Date.parse("2026-01-12T07:50:00Z")), true);
});

test("ignores the other UTC trigger for each offset", () => {
  assert.equal(isBerlinDispatchTime(Date.parse("2026-07-06T07:50:00Z")), false);
  assert.equal(isBerlinDispatchTime(Date.parse("2026-01-12T06:50:00Z")), false);
});

test("ignores neighbouring minutes", () => {
  assert.equal(isBerlinDispatchTime(Date.parse("2026-07-06T06:49:00Z")), false);
  assert.equal(isBerlinDispatchTime(Date.parse("2026-07-06T06:51:00Z")), false);
});
