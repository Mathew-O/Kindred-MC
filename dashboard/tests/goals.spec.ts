import { test, expect } from "@playwright/test";

test("Overview landing intro, CTAs, and Quick Access navigate to real routes", async ({
  page,
}) => {
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.goto("./");

  const intro = page.locator(".landing-intro");
  await expect(intro.getByRole("heading", { name: "Kindred" })).toBeVisible();
  await expect(intro).toContainText(
    "An open-source research project exploring whether an autonomous player can experience Minecraft the way a human would.",
  );

  // Quick access cards present and functional
  const quick = page.locator(".quick-grid a.quick-card");
  await expect(quick).toHaveCount(8);
  await quick.filter({ hasText: "Failure analysis" }).click();
  await expect(
    page.getByRole("heading", { name: "Failure analysis", level: 1 }),
  ).toBeVisible();

  await page.goto("./");
  await page.getByRole("link", { name: /Discover the research/ }).click();
  await expect(
    page.getByRole("heading", { name: "Research", level: 1 }),
  ).toBeVisible();

  await page.goto("./");
  await page.getByRole("link", { name: /View project goals/ }).click();
  await expect(
    page.getByRole("heading", { name: "Project Goals", level: 1 }),
  ).toBeVisible();
});

test("Goals tab sits immediately after Research, separates domains, and filters objectives", async ({
  page,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.goto("./#/goals");

  await expect(
    page.getByRole("heading", { name: "Project Goals", level: 1 }),
  ).toBeVisible();
  const navLinks = (await page.locator("nav a").allInnerTexts()).map((s) =>
    s.trim(),
  );
  const researchIdx = navLinks.indexOf("Research");
  expect(researchIdx).toBeGreaterThanOrEqual(0);
  expect(navLinks[researchIdx + 1]).toBe("Goals");
  await expect(
    page.getByText(
      "Follow Kindred's progress toward independent, adaptable and open-ended play.",
    ),
  ).toBeVisible();

  // Summary strip & domain separation
  const summary = page.locator(".goals-summary");
  await expect(summary).toContainText("Total tracked objectives");
  await expect(summary).toContainText("Verified objectives");
  await expect(summary).toContainText("Objectives in progress");
  await expect(summary).toContainText("Blocked objectives");
  await expect(summary).toContainText("Last updated");
  await expect(page.locator(".goals-split-bar")).toContainText(
    "Behavioral research (01–08)",
  );
  await expect(page.locator(".goals-split-bar")).toContainText(
    "Engineering foundations (09)",
  );

  // Category 08 explicitly subordinate
  await expect(page.locator(".goal-subnote")).toContainText(
    "not open-ended autonomy",
  );

  // Expand Engineering foundations (09) and inspect PR #1272 honesty note
  await page
    .locator(".goal-card-toggle")
    .filter({ hasText: "Technical Foundations" })
    .click();
  await page.locator(".goal-obj-summary").filter({ hasText: "TEC-01" }).click();
  await expect(
    page
      .locator(".goal-obj-body")
      .filter({ hasText: "External branch:" })
      .getByText(/not yet merged into main/i)
      .first(),
  ).toBeVisible();

  // Status filtering
  await page.getByRole("button", { name: "Blocked", exact: true }).click();
  const blockedBadges = page.locator(".goal-obj .badge");
  await expect(blockedBadges.first()).toContainText("Blocked");
  const allBlocked = await blockedBadges.allInnerTexts();
  expect(allBlocked.every((t) => t === "Blocked")).toBeTruthy();

  await page.getByRole("button", { name: "All statuses", exact: true }).click();
  await page
    .getByLabel("Filter by category")
    .selectOption("survival");
  await expect(page.locator(".goal-card")).toHaveCount(1);
  await expect(page.locator(".goal-card")).toContainText(
    "Survival & Self-Sufficiency",
  );

  expect(errors).toEqual([]);
});

test("Goals tab handles missing goals.json gracefully", async ({ page }) => {
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.route("**/goals.json", (r) => r.fulfill({ status: 404 }));
  await page.goto("./#/goals");
  await expect(
    page.getByRole("heading", { name: "Goals data unavailable" }),
  ).toBeVisible();
  await expect(
    page.getByRole("link", { name: /docs\/feature-spec\.md/ }),
  ).toBeVisible();
});

for (const width of [1440, 390]) {
  test("InfoTip tooltips work via focus/Escape/tap and Goals fits viewport at " + width, async ({
    page,
  }) => {
    await page.setViewportSize({ width, height: 900 });
    await page.route("https://api.github.com/**", (r) => r.abort());
    await page.goto("./#/goals");

    await expect(
      page.getByRole("heading", { name: "Project Goals", level: 1 }),
    ).toBeVisible();
    await expect(page.locator(".goal-card").first()).toBeVisible();

    const tipBtn = page.getByRole("button", {
      name: "About total tracked objectives",
    });
    await tipBtn.focus();
    const tooltip = page.getByRole("tooltip");
    await expect(tooltip).toBeVisible();
    const box = await tooltip.boundingBox();
    expect(box).not.toBeNull();
    expect(box!.x).toBeGreaterThanOrEqual(0);
    expect(box!.x + box!.width).toBeLessThanOrEqual(width);

    await page.keyboard.press("Escape");
    await expect(tooltip).toBeHidden();

    if (width === 390) {
      await tipBtn.click();
      await expect(tooltip).toBeVisible();
      await page.mouse.click(5, 5);
      await expect(tooltip).toBeHidden();
    }

    expect(
      await page.evaluate(() => document.documentElement.scrollWidth),
    ).toBeLessThanOrEqual(width);

    if (process.env.GOALS_SHOTS) {
      await page.evaluate(() => document.fonts.ready);
      await page.waitForTimeout(250);
      await page.screenshot({
        path: process.env.GOALS_SHOTS + "/goals-" + width + ".png",
        fullPage: true,
      });
      await page.goto("./");
      await page.evaluate(() => document.fonts.ready);
      await page.waitForTimeout(250);
      await page.screenshot({
        path: process.env.GOALS_SHOTS + "/overview-" + width + ".png",
        fullPage: true,
      });
    }
  });
}
