import { test, expect } from "@playwright/test";
import { all, serve, solo, team } from "./fixture";
const titles = [
  "Overview",
  "Evaluations",
  "Players",
  "View Mode",
  "Dragon progression",
  "Failure analysis",
  "Compare",
  "Infrastructure",
  "Engineering",
  "Research",
  "Goals",
];
for (const width of [1440, 390]) {
  test("Production Pages navigation at " + width, async ({ page }) => {
    const errors: string[] = [];
    page.on("pageerror", (e) => errors.push(e.message));
    await page.setViewportSize({ width, height: 980 });
    await page.route("https://api.github.com/**", (r) => r.abort());
    await page.goto("./");
    for (const [i, name] of titles.entries()) {
      if (width === 390) await page.getByLabel("Navigation").click();
      await page
        .getByRole("navigation")
        .getByText(name, { exact: true })
        .click();
      const heading = name === "Goals" ? "Project Goals" : name;
      await expect(
        page.getByRole("heading", { name: heading, exact: true, level: 1 }),
      ).toBeVisible();
      expect(
        await page.evaluate(() => document.documentElement.scrollWidth),
      ).toBeLessThanOrEqual(width);
      await page.evaluate(() => document.fonts.ready);
      if (process.env.SHOTS) {
        await page.waitForTimeout(300);
        await page.screenshot({
          path: process.env.SHOTS + "/" + width + "-" + i + ".png",
          fullPage: true,
        });
      }
    }
    expect(errors).toEqual([]);
  });
}
test("components and comparison export", async ({ page }) => {
  await serve(page, team);
  await page.route("https://api.github.com/**", (r) =>
    r.fulfill({ json: { workflow_runs: [] } }),
  );
  await page.goto("./");
  await expect(page.getByText("No active probes")).toBeVisible();
  await page.getByLabel("Trend metric").selectOption("deaths");
  await page.goto("./#/players");
  await page.getByRole("button", { name: /Sol/ }).click();
  await expect(page.getByText("Sol · milestone timeline")).toBeVisible();
  await page.goto("./#/failure-analysis");
  await page.getByLabel("Search incidents").fill("NoMatchingIncident");
  await expect(page.getByText("No classified observations")).toBeVisible();
  await page.goto("./#/compare");
  const download = page.waitForEvent("download");
  await page.getByText("Export comparison ↓").click();
  expect((await download).suggestedFilename()).toBe("kindred-comparison.json");
  await page.goto("./#/infrastructure");
  await page.getByLabel("Seeds", { exact: true }).fill("0");
  await expect(page.getByText(/Enter positive integers/)).toBeVisible();
});
test("a game of one player shows that player and no one else", async ({
  page,
}) => {
  await serve(page, solo);
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.goto("./");
  await expect(page.getByText(/Comparable baseline unavailable/)).toBeVisible();
  await expect(page.locator(".death-row")).toHaveCount(1);
  await expect(page.locator(".death-row")).toContainText("Kindred");
  await page.goto("./#/players");
  await expect(page.locator(".roster button")).toHaveCount(1);
  await expect(page.getByText("Kindred · milestone timeline")).toBeVisible();
  await expect(page.getByRole("button", { name: "Compare team" })).toHaveCount(
    0,
  );
  await page.goto("./#/dragon-progression");
  await expect(page.getByLabel("Scope").locator("option")).toHaveText([
    "Team",
    "Kindred",
  ]);
});
test("the page opens on the newest batch of ten worlds, not on a newer small one", async ({
  page,
}) => {
  await serve(page, all);
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.goto("./");
  await expect(page.locator(".hero").first()).toContainText("e40c22");
});
test("another world keeps a player on the page", async ({ page }) => {
  const mixed = structuredClone(team);
  const worlds = mixed.batches[0].worlds;
  delete worlds[1].players.Sol;
  await serve(page, mixed);
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.goto("./#/players");
  await page.getByRole("button", { name: /Sol/ }).click();
  await page.getByLabel("World", { exact: true }).selectOption(worlds[1].seed);
  await expect(page.getByText("Kindred · milestone timeline")).toBeVisible();
});
test("live jobs and completed evidence remain separate", async ({ page }) => {
  await page.route("https://api.github.com/**", (route) =>
    route.fulfill({
      json: route.request().url().includes("/jobs?")
        ? { jobs: [{ name: "probe (9876543)", status: "queued" }] }
        : {
            workflow_runs: [
              {
                id: 10,
                name: "E-40 probe unit: 9876543",
                head_branch: "main",
                head_sha: "aaaaaaa",
                created_at: "2026-01-01T00:00:00Z",
                status: "in_progress",
              },
            ],
          },
    }),
  );
  await page.goto("./#/evaluations");
  await expect(page.getByText("1 active run", { exact: true })).toBeVisible();
  await expect(
    page.getByRole("row").filter({ hasText: "9876543" }),
  ).toContainText("queued");
  await expect(page.getByText(/Snapshot ·/)).toBeVisible();
});
test("rate limit leaves the stored snapshot readable", async ({ page }) => {
  let n = 0;
  await page.route("https://api.github.com/**", (r) => {
    n++;
    return r.fulfill({ status: 429 });
  });
  await page.goto("./");
  await expect(page.getByText("Status unavailable")).toBeVisible();
  await expect(page.getByText("Batch summary", { exact: false })).toBeVisible();
  expect(n).toBe(1);
});
