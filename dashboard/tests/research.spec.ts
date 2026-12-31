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

test("Follow one player across worlds and refresh the project feed", async ({
  page,
}) => {
  await page.clock.install();
  await page.route("**/index.json", (r) => r.fulfill({ json: [] }));
  await page.route("**/data.json", (r) =>
    r.fulfill({
      json: {
        ...snapshot,
        batches: [
          {
            ...batch,
            worlds: [
              {
                ...world,
                players: { Sol: world.players.Sol, Echo: { minutesTo: {} } },
              },
              {
                ...world,
                seed: "2",
                players: { Echo: world.players.Sol, Sol: world.players.Sol },
              },
            ],
          },
        ],
      },
    }),
  );
  let checks = 0;
  await page.route("https://api.github.com/**", (r) => {
    const url = r.request().url();
    const json = url.includes("/commits?")
      ? [
          {
            sha: "abcd",
            commit: {
              message:
                ++checks === 1
                  ? "Improve shelter navigation"
                  : "Add recovery checks",
              committer: { date: batch.date },
            },
          },
        ]
      : url.includes("/jobs?")
        ? {
            jobs: [
              { name: "probe (1)", status: "completed", conclusion: "success" },
              { name: "probe (2)", status: "in_progress" },
            ],
          }
        : {
            workflow_runs: [
              {
                id: 123,
                status: "in_progress",
                name: "E-40 probe",
                created_at: batch.date,
              },
            ],
          };
    return r.fulfill({ json });
  });
  await page.goto("./#/research");
  await expect(page.getByText("Improve shelter navigation")).toBeVisible();
  await expect(page.getByText("1 of 2 jobs finished")).toBeVisible();
  await expect(
    page.locator(".research-row").filter({ hasText: "Nether entered" }),
  ).toContainText("1/2 · 50%");
  await expect(page.locator("article")).not.toContainText(/\b(Sol|Echo)\b/);
  if (process.env.SHOTS)
    await page.screenshot({
      path: process.env.SHOTS + "/updates.png",
      fullPage: true,
    });
  await page.clock.fastForward(301000);
  await expect(page.getByText("Add recovery checks")).toBeVisible();
  await page.getByRole("button", { name: "View results" }).click();
  await expect(page.getByText("Individual milestones")).toBeInViewport();
});
