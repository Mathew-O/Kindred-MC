import { readFileSync } from "node:fs";
import type { Page } from "@playwright/test";
import type { Batch } from "../src/data";

// Three measured batches as they were collected, events cut short: two comparable team batches and a later one of one player.
// Tests of what a page shows stand on these, as the newest collection changes with every probe.
const kept = JSON.parse(
  readFileSync(new URL("./batches.json", import.meta.url), "utf8"),
);
export const team = {
  ...kept,
  batches: kept.batches.filter((b: Batch) => b.name.startsWith("e40c")),
};
export const solo = {
  ...kept,
  batches: kept.batches.filter((b: Batch) => !b.name.startsWith("e40c")),
};
export const all = kept;

export const serve = (page: Page, json: unknown) =>
  page.route("**/data.json*", (r) =>
    r.fulfill({ json: structuredClone(json) }),
  );
