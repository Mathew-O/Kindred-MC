import { test, expect } from "@playwright/test";

const world = {
  seed: "1",
  ticksRun: 72000,
  complete: true,
  players: { Sol: { minutesTo: { nether_entered: 4 } } },
};
const batch = {
  id: "2",
  name: "Current",
  kind: "earned",
  date: "2026-12-12",
  scenario: "goal=dragon;ticks=72000;starters=Sol",
  source: "actions",
  incomplete: false,
  worlds: [world, { ...world, seed: "2", players: { Sol: {} } }],
};
const snapshot = {
  version: 1,
  updated: batch.date,
  batches: [
    batch,
    { ...batch, id: "1", name: "Previous", date: "2026-12-11" },
    { ...batch, id: "3", name: "Partial", incomplete: true },
    { ...batch, id: "4", name: "Missing", worlds: [batch.worlds[1]] },
  ],
  reports: {
    "1-2": {
      stuckMinutes: {
        n: 2,
        median: -3,
        lo: -7,
        hi: 1,
        helped: 1,
        hurt: 1,
        same: 0,
      },
    },
  },
  runs: [],
  stages: [],
};

for (const width of [1440, 375]) {
  test("Research evidence at " + width, async ({ page }) => {
    await page.setViewportSize({ width, height: 950 });
    await page.route("https://api.github.com/**", (route) => route.abort());
    await page.route("**/index.json", (route) => route.fulfill({ json: [] }));
    await page.route("**/data.json", (route) =>
      route.fulfill({ json: snapshot }),
    );
    await page.goto("./#/research");
    await expect(
      page.getByRole("heading", { name: "Research", exact: true }),
    ).toBeVisible();
    await expect(
      page.locator(".research-row").filter({ hasText: "Nether entered" }),
    ).toContainText("1/1 · 100%");
    await expect(page.locator(".research-delta")).toHaveText("-3 min");
    await expect(page.getByText(/range includes no change/)).toBeVisible();
    expect(
      await page.evaluate(() => document.documentElement.scrollWidth),
    ).toBeLessThanOrEqual(width);
    if (process.env.SHOTS)
      await page.screenshot({
        path: process.env.SHOTS + "/research-" + width + ".png",
        fullPage: true,
      });
    for (const name of ["Partial", "Missing"]) {
      await page.getByRole("button", { name: /Evaluation batch/ }).click();
      await page.locator(".choices button").filter({ hasText: name }).click();
      await expect(
        page.getByText(
          name === "Partial"
            ? /This chart requires/
            : /records are unavailable/,
        ),
      ).toBeVisible();
      await expect(page.locator(".research-row,.research-delta")).toHaveCount(
        0,
      );
    }
  });
}
