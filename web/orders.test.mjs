import assert from "node:assert/strict";
import test from "node:test";
import { dateRange } from "./orders.mjs";

test("a same-day range includes the entire local day with an exclusive next-day boundary", () => {
  const range = dateRange("2026-11-04", "2026-11-04");
  assert.equal(new Date(range.from).getDate(), 4);
  assert.equal(new Date(range.from).getHours(), 0);
  assert.equal(new Date(range.to).getDate(), 5);
  assert.equal(new Date(range.to).getHours(), 0);
});
test("ranges can be open-ended and reject reversed or invalid calendar dates", () => {
  assert.equal(dateRange("", "").from, undefined);
  assert.equal(dateRange("2026-11-04", "").to, undefined);
  assert.throws(() => dateRange("2026-11-05", "2026-11-04"));
  assert.throws(() => dateRange("2026-02-30", ""));
  assert.throws(() => dateRange("not a date", ""));
});
