import { test, expect } from "@playwright/test";
import { gzipSync } from "node:zlib";
import { parseChunk, frameAt, type Chunk } from "../src/view/stream";
// Isolated synthetic fixture served by interception, never shipped.
const row = {
  id: "12-1-101",
  run: "12",
  batch: "test-view",
  seed: "101",
  players: ["Kindred"],
  version: 1,
  first: 0,
  last: 15,
  profile: "standard",
  created: 1700000000000,
  bytes: 100,
  dropped: 1,
  gaps: 1,
  complete: false,
  events: [{ tick: 5, player: "Kindred", kind: "blocked" }],
  parts: [[0, 0, 15]],
};
const player = {
  name: "Kindred",
  dimension: "overworld",
  x: 0.5,
  y: 1,
  z: 0.5,
  yaw: 0,
  pitch: 0,
  food: 18,
  health: 20,
  day: 0,
  rain: false,
};
const f = {
  players: [player],
  tick: 0,
  time: 0,
  dropped: 0,
  events: [],
  terrain: {
    Kindred: {
      size: 2,
      x: 0,
      y: 0,
      z: 0,
      dimension: "overworld",
      cells: [2, 2, 2, 2, 1, 1, 1, 1],
    },
  },
};
const part = {
  sequence: 0,
  version: 1,
  palette: ["unknown", "air", "grass_block"],
  frames: [
    f,
    {
      ...f,
      tick: 5,
      players: [{ ...player, x: 1.5, yaw: 50 }],
      terrain: { Kindred: [3, 1] },
    },
    { ...f, tick: 15, dropped: 1 },
  ],
};
test("delta seek, gap, keyframe isolation and bounds", () => {
  const c = parseChunk(structuredClone(part) as Chunk, 0);
  expect(frameAt(c, 5, "standard")?.terrain.Kindred.cells[3]).toBe(1);
  expect(frameAt(c, 0, "standard")?.terrain.Kindred.cells[3]).toBe(2);
  expect(frameAt(c, 11, "standard")).toBeUndefined();
  expect(frameAt(c, 15, "standard")?.terrain.Kindred.cells[3]).toBe(2);
  expect(() => parseChunk({ ...c, sequence: 2 }, 0)).toThrow();
});
test("recorded camera switching, seek, fullscreen, deep links and retry", async ({
  page,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.route("**/view/index.json", (r) => r.fulfill({ json: [row] }));
  await page.route("**/manifest.json", (r) => r.fulfill({ json: row }));
  let first = true;
  await page.route("**/*.json.gz", (r) => {
    const body = first ? Buffer.from("bad") : gzipSync(JSON.stringify(part));
    first = false;
    return r.fulfill({ body, contentType: "application/octet-stream" });
  });
  await page.goto("./#/view-mode?batch=test-view&seed=101&tick=5");
  await page.getByText(/Segment unavailable/).click();
  await expect(page.locator(".lensinfo")).toContainText("5 t");
  await expect(page.locator(".viewport canvas")).toBeVisible();
  await page.keyboard.press("f");
  await expect(page.getByLabel("Camera")).toHaveValue("First person");
  await page.getByLabel("Camera").selectOption("Map");
  await page.getByRole("button", { name: "Fullscreen" }).click();
  await expect
    .poll(() => page.evaluate(() => !!document.fullscreenElement))
    .toBeTruthy();
  await page.evaluate(() => document.exitFullscreen());
  await page.getByRole("button", { name: "Restart" }).click();
  await page.getByLabel("Speed").selectOption("4");
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect(page.locator(".lensinfo")).toContainText("15 t");
  await expect(
    page.getByRole("button", { name: "Previous event" }),
  ).toBeDisabled();
  await page.getByLabel("Event category").selectOption("All events");
  await page.getByRole("button", { name: "Previous event" }).click();
  await expect(page.locator(".lensinfo")).toContainText("5 t");
  await page.setViewportSize({ width: 390, height: 850 });
  expect(
    await page.evaluate(() => document.body.scrollWidth),
  ).toBeLessThanOrEqual(390);
  expect(errors).toEqual([]);
});
