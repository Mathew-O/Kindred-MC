import { test, expect } from "@playwright/test";
import { change, historyFor, objective } from "../src/batches";
import type { Batch } from "../src/data";

test("metric arrows show raw direction and interpret lower-is-better", () => {
  expect(change(6, 8, true)).toMatchObject({ text: "↓ 25%", tone: "good" });
  expect(change(20, 10, false)).toMatchObject({ text: "↑ 100%", tone: "good" });
  expect(change(20, 10, true)?.tone).toBe("bad");
  expect(change(0, 10, false)?.tone).toBe("bad");
  expect(change(0, 0, false)?.text).toBe("→ 0%");
  expect(change(1, 0, false)?.text).toBe("↑ from 0");
  expect(change(NaN, 3, true)).toBeNull();
});
test("match the most recent earlier completed cohort only", () => {
  const batch = {
    id: "12",
    date: "2026-10-20",
    kind: "earned",
    scenario: "goal=dragon; ticks=288000",
    worlds: [{ complete: true, ticksRun: 288000, seed: "101" }],
  } as Batch;
  const old = { ...batch, id: "11", date: "2026-10-19" };
  expect(objective(batch)).toBe("Defeat the Ender Dragon · 4 h");
  expect(objective({ ...batch, scenario: "?" })).toBe("Goal unavailable");
  expect(
    historyFor(batch, [
      batch,
      { ...old, date: "2026-10-18" },
      old,
      { ...old, kind: "staged" },
      { ...old, incomplete: true },
      { ...old, scenario: "goal=nether" },
      { ...old, worlds: [] },
      { ...old, worlds: [{ ...old.worlds[0], seed: "202" }] },
    ]).map((b) => b.date),
  ).toEqual([old.date, "2026-10-18"]);
});
test("batch objectives and changes stay visible and searchable", async ({
  page,
}) => {
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.goto("./");
  await expect(page.locator(".hero")).toContainText("Objective");
  await expect(page.locator(".batch-change").first()).toBeVisible();
  if (process.env.BATCH_SHOTS)
    await page.screenshot({
      path: "/workspace/shared/Batch-overview.png",
      fullPage: true,
    });
  await page.goto("./#/evaluations");
  await page.getByLabel("Search history").fill("Defeat the Ender Dragon");
  const table = page.locator("section").filter({ hasText: "Batch results" });
  await expect(table.locator("tbody tr").first()).toContainText(
    "Defeat the Ender Dragon",
  );
  await expect(table.locator(".batch-change").first()).toBeVisible();
  if (process.env.BATCH_SHOTS)
    await table.screenshot({ path: "/workspace/shared/Batch-results.png" });
  await page.getByLabel("Search history").fill("e40c22");
  await expect(table.locator("tbody tr").first()).toContainText("vs e40c21");
});
