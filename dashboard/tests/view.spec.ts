import { test, expect } from "@playwright/test";
import { gzipSync } from "node:zlib";
import { mkdirSync } from "node:fs";
import { join } from "node:path";
import { parseChunk, frameAt, type Chunk, type Frame, type Actor } from "../src/view/stream";
import { classifyBlock, classifyEntity, interpolateActor, lerpAngleDeg } from "../src/view/materials";

// Isolated synthetic fixture served by interception, never shipped.
const row = {
  id: "12-1-101",
  run: "12",
  batch: "test-view",
  seed: "101",
  players: ["Kindred", "Sol", "Echo"],
  version: 1,
  first: 0,
  last: 205,
  budget: 400,
  profile: "standard",
  created: 1700000000000,
  updated: Date.now(),
  bytes: 1024,
  dropped: 0,
  gaps: 0,
  complete: true,
  events: [
    { tick: 5, player: "Kindred", kind: "blocked" },
    { tick: 200, player: "Sol", kind: "wooden_tool" },
  ],
  parts: [
    [0, 0, 15],
    [1, 200, 205],
  ],
};

function makeRichVolume(cx: number, cy: number, cz: number, dim = "overworld") {
  const size = 12;
  const cells = new Array(size * size * size).fill(1); // air
  for (let x = 0; x < size; x++) {
    for (let z = 0; z < size; z++) {
      // Ground layer with grass, dirt, stone, water pond and sand shore
      cells[x + size * (z + size * 0)] = 4; // stone
      cells[x + size * (z + size * 1)] = 3; // dirt
      const pond = x >= 8 && z >= 7;
      cells[x + size * (z + size * 2)] = pond ? 6 : x === 7 && z >= 6 ? 7 : 2; // water / sand / grass
      if (x === 2 && z === 2) {
        cells[x + size * (z + size * 3)] = 8; // log
        cells[x + size * (z + size * 4)] = 8;
        cells[x + size * (z + size * 5)] = 9; // leaves
      }
      if (x === 4 && z === 8) cells[x + size * (z + size * 3)] = 10; // lava pocket
      if (x === 3 && z === 6) cells[x + size * (z + size * 3)] = 11; // crafting_table
    }
  }
  return { dimension: dim, x: cx, y: cy, z: cz, size, cells };
}

const palette = [
  "unknown",
  "air",
  "grass_block",
  "dirt",
  "stone",
  "oak_planks",
  "water",
  "sand",
  "oak_log",
  "oak_leaves",
  "lava",
  "crafting_table",
];

const kindred: Actor = {
  name: "Kindred",
  dimension: "overworld",
  x: 5.5,
  y: 3,
  z: 5.5,
  eye: 4.62,
  yaw: 15,
  pitch: 8,
  food: 18,
  health: 19,
  armor: 4,
  xp: 2,
  day: 4000,
  rain: false,
  hand: "wooden_pickaxe",
  inventory: [{ slot: 0, type: "wooden_pickaxe", count: 1 }],
  nearby: [
    { type: "zombie", x: 9.2, y: 3, z: 3.8 },
    { type: "item", x: 6.4, y: 3, z: 6.9 },
  ],
  intent: { stage: "stone_tools", skill: "native_mine", stuck: 0, target: [4, 2, 5] },
};

const sol: Actor = {
  ...kindred,
  name: "Sol",
  x: 3.5,
  z: 4.2,
  yaw: -60,
  armor: 0,
  hand: "oak_log",
  nearby: [],
};

const echo: Actor = {
  ...kindred,
  name: "Echo",
  x: 6.8,
  z: 3.3,
  yaw: 140,
  hand: "stone_sword",
  nearby: [],
};

const f0: Frame = {
  players: [kindred, sol, echo],
  tick: 0,
  time: Date.now() - 2000,
  dropped: 0,
  events: [],
  terrain: { Kindred: makeRichVolume(0, 0, 0) },
};

const part0 = {
  sequence: 0,
  version: 1,
  palette,
  frames: [
    f0,
    {
      ...f0,
      tick: 5,
      players: [{ ...kindred, x: 5.8, yaw: 50 }, sol, echo],
      terrain: { Kindred: [5 * 12 * 12 + 5 * 12 + 5, 5] }, // small delta
    },
    { ...f0, tick: 15, players: [{ ...kindred, x: 6.2, yaw: 65 }, sol, echo], dropped: 0 },
  ],
};

const part1 = {
  sequence: 1,
  version: 1,
  palette,
  frames: [
    {
      ...f0,
      tick: 200,
      time: Date.now() - 500,
      events: [{ tick: 200, player: "Sol", kind: "wooden_tool" }],
      players: [{ ...kindred, x: 6.5, yaw: 75 }, { ...sol, x: 4.0 }, echo],
      terrain: { Kindred: makeRichVolume(0, 0, 0) },
    },
    {
      ...f0,
      tick: 205,
      time: Date.now(),
      players: [{ ...kindred, x: 6.9, yaw: 80 }, { ...sol, x: 4.5 }, echo],
      terrain: { Kindred: makeRichVolume(0, 0, 0) },
    },
  ],
};

test("delta seek, gap, keyframe isolation and bounds", () => {
  const c = parseChunk(structuredClone(part0) as Chunk, 0);
  expect(frameAt(c, 5, "standard")?.terrain.Kindred.cells[5 * 12 * 12 + 5 * 12 + 5]).toBe(5);
  expect(frameAt(c, 0, "standard")?.terrain.Kindred.cells[5 * 12 * 12 + 5 * 12 + 5]).toBe(1);
  expect(frameAt(c, 11, "standard")).toBeUndefined();
  expect(frameAt(c, 15, "standard")?.terrain.Kindred.cells[5 * 12 * 12 + 5 * 12 + 5]).toBe(1);
  expect(() => parseChunk({ ...c, sequence: 2 }, 0)).toThrow();
});

test("materials, entities, and discontinuity-safe actor interpolation", () => {
  expect(classifyBlock("water")).toBe("liquid");
  expect(classifyBlock("lava")).toBe("emissive");
  expect(classifyBlock("torch")).toBe("emissive");
  expect(classifyBlock("grass_block")).toBe("solid");
  expect(classifyBlock("short_grass")).toBe("thin");
  expect(classifyEntity("item").kind).toBe("item");
  expect(classifyEntity("creeper").kind).toBe("hostile");
  expect(classifyEntity("ender_dragon").kind).toBe("boss");
  expect(classifyEntity("cow").kind).toBe("passive");

  // Shortest-angle yaw wrap across 350 -> 10
  expect(lerpAngleDeg(350, 10, 0.5)).toBeCloseTo(360);

  const a: Frame = { ...f0, tick: 0, dropped: 0, players: [{ ...kindred, x: 0, yaw: 350 }] };
  const b: Frame = { ...f0, tick: 5, dropped: 0, players: [{ ...kindred, x: 10, yaw: 10 }] };
  const mid = interpolateActor(a.players[0], a, b, 2.5, 5);
  expect(mid.x).toBeCloseTo(5);
  expect(mid.yaw).toBeCloseTo(360);

  // Refuse across gap (> stride)
  expect(interpolateActor(a.players[0], a, { ...b, tick: 20 }, 2, 5).x).toBe(0);
  // Refuse across drop count change
  expect(interpolateActor(a.players[0], a, { ...b, dropped: 1 }, 2, 5).x).toBe(0);
  // Refuse across dimension change
  expect(
    interpolateActor(a.players[0], a, { ...b, players: [{ ...b.players[0], dimension: "the_nether" }] }, 2, 5).x,
  ).toBe(0);
  // Refuse across death event
  expect(
    interpolateActor(a.players[0], a, { ...b, events: [{ kind: "death", player: "Kindred", tick: 5 }] }, 2, 5).x,
  ).toBe(0);
  // Refuse across teleport (> 16 blocks)
  expect(
    interpolateActor(a.players[0], a, { ...b, players: [{ ...b.players[0], x: 50 }] }, 2, 5).x,
  ).toBe(0);
});

test("recorded camera switching, segment boundary, seek, fullscreen, deep links, retry and screenshots", async ({
  page,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.route("**/view/index.json", (r) => r.fulfill({ json: [row] }));
  await page.route("**/manifest.json", (r) => r.fulfill({ json: row }));
  let first = true;
  await page.route("**/0.json.gz", (r) => {
    const body = first ? Buffer.from("bad") : gzipSync(JSON.stringify(part0));
    first = false;
    return r.fulfill({ body, contentType: "application/octet-stream" });
  });
  await page.route("**/1.json.gz", (r) =>
    r.fulfill({ body: gzipSync(JSON.stringify(part1)), contentType: "application/octet-stream" }),
  );
  await page.goto("./#/view-mode?batch=test-view&seed=101&tick=5");
  await page.getByText(/Segment unavailable/).click();
  await expect(page.locator(".lensinfo")).toContainText("5 t");
  await expect(page.locator(".viewport canvas")).toBeVisible();

  const dock = page.getByRole("button", {name:"Dock playback controls"});
  await expect(dock).toBeVisible();
  await dock.click();
  await expect(page.locator(".transport")).not.toHaveClass(/floating/);
  await dock.click();
  await expect(page.locator(".transport")).toHaveClass(/floating/);
  const shots = process.env.SHOTS;
  if (shots) mkdirSync(shots, { recursive: true });
  for (const mode of ["Follow", "First person", "Orbit", "Free", "Team", "Map"]) {
    await page.getByLabel("Camera").selectOption(mode);
    await expect(page.locator(".lensinfo")).toContainText(mode);
    if (mode === "First person") {
      await expect(page.locator(".crosshair")).toBeVisible();
    }
    if (mode === "Map") {
      await expect(page.locator(".compass")).toBeVisible();
    }
    if (shots) {
      await page.waitForTimeout(180);
      await page.locator(".theater").screenshot({
        path: join(shots, `camera-${mode.toLowerCase().replace(" ", "-")}.png`),
      });
    }
  }

  await page.keyboard.press("f");
  await expect(page.getByLabel("Camera")).toHaveValue("First person");
  await page.getByRole("button", { name: "Fullscreen" }).click();
  await expect
    .poll(() => page.evaluate(() => !!document.fullscreenElement))
    .toBeTruthy();
  await page.evaluate(() => document.exitFullscreen());

  // Cross segment boundary via event jump
  await page.getByRole("button", { name: "Next event" }).click();
  await expect(page.locator(".lensinfo")).toContainText("200 t");
  await page.getByRole("button", { name: "Restart" }).click();
  await page.getByLabel("Speed").selectOption("32");
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect(page.locator(".lensinfo")).toContainText("205 t", { timeout: 8000 });

  await page.getByLabel("Event category").selectOption("All events");
  await page.getByRole("button", { name: "Previous event" }).click();
  await expect(page.locator(".lensinfo")).toContainText("200 t");

  await page.setViewportSize({ width: 390, height: 850 });
  await page.getByLabel("Focus player").selectOption("Kindred");
  await page.getByLabel("Camera").selectOption("Follow");
  expect(
    await page.evaluate(() => document.body.scrollWidth),
  ).toBeLessThanOrEqual(390);
  if (shots) {
    await page.waitForTimeout(180);
    await page.locator(".theater").screenshot({ path: join(shots, "camera-mobile.png") });
  }
  expect(errors).toEqual([]);
});

test("static library never claims live status and displays honest captions", async ({
  page,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  const claimedLiveRow = {
    ...row,
    id: "55-1-202",
    run: "55",
    batch: "static-cannot-be-live",
    seed: "202",
    last: 205,
    live: true,
    complete: false,
    updated: Date.now(),
  };
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.route("**/view/index.json", (r) => r.fulfill({ json: [claimedLiveRow] }));
  await page.route("**/manifest.json", (r) => r.fulfill({ json: claimedLiveRow }));
  await page.route("**/*.json.gz", (r) =>
    r.fulfill({ body: gzipSync(JSON.stringify(part1)), contentType: "application/octet-stream" }),
  );
  await page.goto("./#/view-mode");
  const description = page.getByText(/play on a real Minecraft server.*simplified 3D view/);
  await expect(description).toBeVisible();
  // Static Pages source must never show a forged live session or live badge.
  await expect(page.getByText("Relay not configured")).toBeVisible();
  await expect(page.getByText("Live · 0")).toBeVisible();
  await expect(page.getByText("Partial recording")).toBeVisible();
  await page.goto("./#/view-mode?session=55-1-202&batch=static-cannot-be-live&seed=202&tick=205");
  await expect(page.locator(".lensinfo")).toContainText("205 t");
  await expect(description).toBeVisible();
  await expect(page.getByRole("button", { name: "Jump to live" })).toHaveCount(0);
  expect(errors).toEqual([]);
});

test("live relay discovery, rewind, jump to live, and stale disconnect state", async ({
  page,
}) => {
  test.skip(!process.env.TEST_RELAY_URL, "Requires VITE_VIEW_URL test build");
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  const relayUrl = process.env.TEST_RELAY_URL!;
  const liveRow = {
    ...row,
    id: "77-1-303",
    run: "77",
    batch: "live-probe",
    seed: "303",
    last: 205,
    live: true,
    complete: false,
    updated: Date.now(),
  };
  await page.route("https://api.github.com/**", (r) => r.abort());
  await page.route("**/view/index.json", (r) => r.fulfill({ json: [] }));
  await page.route(`${relayUrl}/index.json`, (r) => r.fulfill({ json: [liveRow] }));
  await page.route(`${relayUrl}/77-1-303/manifest.json`, (r) =>
    r.fulfill({ json: liveRow }),
  );
  await page.route(`${relayUrl}/77-1-303/*.json.gz`, (r) =>
    r.fulfill({
      body: gzipSync(JSON.stringify(part1)),
      contentType: "application/octet-stream",
    }),
  );
  await page.goto("./#/view-mode");
  await expect(page.getByText("Relay online")).toBeVisible();
  await expect(page.getByText("Live · 1")).toBeVisible();
  await page.goto("./#/view-mode?session=77-1-303&batch=live-probe&seed=303&tick=205");
  await expect(page.locator(".lensinfo")).toContainText("205 t");
  await page.getByRole("button", { name: "Restart" }).click();
  await expect(page.locator(".lensinfo")).toContainText("0 t");
  await page.getByRole("button", { name: "Jump to live" }).click();
  await expect(page.locator(".lensinfo")).toContainText("200 t");

  // Stale timestamp (>90s) switches library to disconnected/not-active
  const staleRow = { ...liveRow, updated: Date.now() - 120_000 };
  await page.route(`${relayUrl}/index.json`, (r) => r.fulfill({ json: [staleRow] }));
  await page.goto("./#/view-mode");
  await expect(page.getByText("Disconnected")).toBeVisible();
  await expect(page.getByText("Live · 0")).toBeVisible();
  expect(errors).toEqual([]);
});
