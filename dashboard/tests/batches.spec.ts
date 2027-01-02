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
test("experiment findings are searchable and separate from the scenario", async ({
  page,
}) => {
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.route("**/data.json*", async (r) => {
    const response = await r.fetch();
    const data = await response.json();
    const b = data.batches.find(
      (x: Batch) => !x.incomplete && x.kind === "earned",
    );
    b.experiment = {
      purpose: "Reduce repeat digs",
      change: "Changed tunnel sealing",
      verdict: "Target missed",
      result: "One refill",
      marks: [["F-1", "None", "1", "Review"]],
    };
    await r.fulfill({ response, json: data });
  });
  await page.goto("./");
  await expect(page.locator(".hero")).toContainText("Reduce repeat digs");
  await expect(page.locator(".study")).toContainText("One refill");
  await page.goto("./#/evaluations");
  await page.locator(".study summary").first().click();
  await expect(page.locator(".study table")).toContainText("Review");
  await page.getByLabel("Search history").fill("Changed tunnel sealing");
  const rows = page
    .locator("section")
    .filter({ hasText: "Batch results" })
    .locator("tbody tr");
  await expect(rows).toHaveCount(1);
  await expect(rows).toContainText("Target missed");
});

for (const width of [1440, 390, 320]) {
  test(
    "Signal B batch selection and team views at " + width,
    async ({ page }) => {
      await page.setViewportSize({ width, height: 980 });
      await page.route("https://api.github.com/**", (r) => r.abort());
      await page.goto("./");
      const brand = page.locator(width <= 980 ? ".mobile-brand" : ".brand img");
      await expect(brand).toBeVisible();
      await expect
        .poll(() =>
          brand.evaluate((node: HTMLImageElement) => node.naturalWidth),
        )
        .toBeGreaterThan(0);
      const trigger = page.getByRole("button", { name: /Evaluation batch/ });
      await trigger.click();
      const search = page.getByRole("searchbox");
      await expect(search).toBeFocused();
      await search.fill("e40c22");
      await search.press("Enter");
      await expect(page.getByRole("dialog")).toBeHidden();
      await expect(trigger).toContainText("e40c22");
      await expect(
        page.getByRole("heading", { name: "Deaths by seed" }),
      ).toBeVisible();
      await page.evaluate(() => document.fonts.ready);
      expect(
        await page.evaluate(() => document.fonts.check('38px "Micro 5"')),
      ).toBeTruthy();
      if (process.env.SIGNAL_SHOTS)
        await page.screenshot({
          path: process.env.SIGNAL_SHOTS + "/" + width + "-overview.png",
        });
      await trigger.click();
      await page.keyboard.press("Escape");
      await expect(trigger).toBeFocused();
      await page.goto("./#/players");
      await page.getByLabel("World", { exact: true }).selectOption("303");
      await page.getByRole("button", { name: "Compare team" }).click();
      await expect(
        page.getByRole("heading", { name: "Team comparison" }),
      ).toBeVisible();
      const table = page.locator(".team-compare .scroll");
      expect(
        await table.evaluate((node) => node.scrollWidth <= node.clientWidth),
      ).toBeTruthy();
      if (process.env.SIGNAL_SHOTS)
        await page.screenshot({
          path: process.env.SIGNAL_SHOTS + "/" + width + "-team.png",
        });
      await page.getByRole("button", { name: /Sol/ }).click();
      await expect(page.getByText("Sol · milestone timeline")).toBeVisible();
      expect(
        await page.evaluate(() => document.documentElement.scrollWidth),
      ).toBeLessThanOrEqual(width);
    },
  );
}
