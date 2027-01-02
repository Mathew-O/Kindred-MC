export type Stats = Record<string, number>;
export type EventRow = {
  actions?: string[];
  category?: string;
  tick: number;
  kind: string;
  cause?: string;
  hunger?: number;
  light?: number;
  attempt?: number;
  stage?: string;
  task?: string;
};
type Measure =
  | "furthestIndex"
  | "deaths"
  | "stuckSpells"
  | "stuckMinutes"
  | "legLatchedMinutes"
  | "rescues"
  | "rescuesUnstuck"
  | "rescueAsks"
  | "rescueSpells"
  | "rescueSpellsOut"
  | "rescueRounds"
  | "tokens"
  | "bridgeBlocks"
  | "chunkLoads"
  | "blockedForReconciliation"
  | "blockedMinutes";
export type Player = Partial<Record<Measure, number>> & {
  events?: EventRow[];
  metrics?: Stats;
  minutesTo?: Stats;
  stuckKinds?: Stats;
  deathKinds?: Stats;
  causes?: Stats;
};
export type World = {
  seed: string;
  ticksRun: number;
  teamFurthestIndex: number;
  teamDeathsPerHour: number;
  complete: boolean | null;
  players: Record<string, Player>;
  minutes?: number;
  cores?: number;
  tps?: number;
};
export type Batch = {
  experiment?: {
    purpose?: string;
    change?: string;
    result?: string;
    verdict?: string;
    report?: string;
    card?: string;
    cardRef?: string;
    checker?: string;
    excerpt?: string;
    marks?: [string, string, string, string][];
    commits?: [string, string][];
  };
  archived?: boolean;
  deathMedian?: number;
  id: string;
  name: string;
  scenario: string;
  date: string;
  source: string;
  format: string;
  kind: string;
  incomplete: boolean;
  worlds: World[];
};
export type Job = {
  seed: string | null;
  date: string;
  minutes: number | null;
  status: string;
};
export type Run = {
  priorAttempt?: number;
  buildSha?: string;
  id: number;
  attempt: number;
  name: string;
  branch: string;
  date: string;
  path: string;
  status: string;
  sha: string;
  minutes: number | null;
  jobs: Job[];
  artifacts?: number;
  expiry?: string;
  artifact?: number;
};
export type Report = Record<
  string,
  {
    n: number;
    median: number;
    helped: number;
    same: number;
    hurt: number;
    lo: number;
    hi: number;
    p: number;
    diffs: number[];
  }
>;
export type Data = {
  workload: Stats;
  reports: Record<string, Report>;
  version: number;
  updated: string;
  batches: Batch[];
  stages: string[];
  runs: Run[];
  ci: Run[];
  prs: { title: string; id: number; date: string; sha: string }[];
  features: {
    id: string;
    title: string;
    done: boolean;
    line: number;
    state: string;
    section: string;
  }[];
  stage: string;
};
export const repo = "https://github.com/Mathew-O/Kindred-MC";
export const names = ["Kindred", "Sol", "Echo"];
/** Who played in these worlds: the usual three first, in their order, then anyone else. A game may have one player. */
export function roster(worlds: World[]) {
  const played = new Set(worlds.flatMap((w) => Object.keys(w.players)));
  return [
    ...names.filter((n) => played.has(n)),
    ...[...played].filter((n) => !names.includes(n)),
  ];
}
export const labels = [
  "Wooden tools",
  "Stone tools",
  "Iron ingot",
  "Iron pickaxe",
  "Diamond",
  "Obsidian",
  "Portal lit",
  "Nether entered",
  "Blaze rods",
  "Eyes of Ender",
  "Stronghold",
  "End entered",
  "Dragon defeated",
];
export const sum = (a: number[]) => a.reduce((n, x) => n + x, 0);
export const med = (a: number[]) => {
  if (!a.every(Number.isFinite)) return NaN;
  const b = a.slice().sort((x, y) => x - y);
  return (b[Math.floor(a.length / 2)] + b[Math.ceil(a.length / 2) - 1]) / 2;
};
export const fmt = (n?: number | null, d = 1) =>
  n != null && Number.isFinite(n) ? +n.toFixed(d) + "" : "—";
export const signed = (n: number) =>
  Number.isFinite(n) ? (n > 0 ? "+" : "") + fmt(n, 2) : "—";
export const date = (s: string) =>
  s ? new Date(s).toISOString().slice(0, 16).replace("T", " ") + " UTC" : "—";
export const online = (b: Batch) => /^\d+$/.test(b.id);
export function comparable(a: Batch, b: Batch) {
  return (
    a.kind === "earned" &&
    a.kind === b.kind &&
    online(a) &&
    online(b) &&
    !a.incomplete &&
    !b.incomplete &&
    a.scenario === b.scenario &&
    !/[?/]/.test(a.scenario) &&
    a.worlds.every((w) => w.ticksRun === b.worlds[0].ticksRun) &&
    b.worlds.every((w) => w.ticksRun === b.worlds[0].ticksRun)
  );
}
export const sameSeeds = (a: Batch, b: Batch) =>
  a.worlds.length === b.worlds.length &&
  a.worlds.every((w) => b.worlds.some((v) => w.seed === v.seed));
export const total = (w: World, k: Measure) =>
  sum(Object.values(w.players).map((p) => p[k] ?? NaN));
export const stuck = (w: World) => +total(w, "stuckMinutes").toFixed(1);
export function time(w: World, k: string, player = "Team") {
  const ps = player === "Team" ? Object.values(w.players) : [w.players[player]];
  if (!ps.every((p) => p?.minutesTo)) return undefined;
  return Math.min(...ps.map((p) => p.minutesTo![k] ?? Infinity));
}
export function reach(b: Batch, k: string, p = "Team") {
  const times = b.worlds
    .map((w) => time(w, k, p))
    .filter((x) => x !== undefined);
  const hits = times.filter(Number.isFinite);
  return {
    hits: hits.length,
    n: times.length,
    rate: (100 * hits.length) / times.length,
    median: med(hits),
  };
}
export function stats(b: Batch) {
  const w = b.worlds;
  return {
    name: b.name,
    deaths: b.deathMedian ?? med(w.map((x) => x.teamDeathsPerHour)),
    stuck: med(w.map(stuck)),
    nether: reach(b, "nether_entered").rate,
    rods: reach(b, "blaze_rods").rate,
    dragon: reach(b, "dragon").rate,
    stage: med(w.map((x) => x.teamFurthestIndex)),
    hours: sum(w.map((x) => x.ticksRun / 72000)),
    players: sum(
      w.map((x) => (x.ticksRun * Object.keys(x.players).length) / 72000),
    ),
    tps: med(w.map((x) => x.tps ?? NaN)),
  };
}
export function failures(b: Batch) {
  return b.worlds.flatMap((w) =>
    Object.entries(w.players).flatMap(([player, p]) => {
      const groups: Record<string, Stats | undefined> = {
        Watchdog: p.stuckKinds,
        Death: p.causes,
        Context: p.deathKinds,
        Reconciliation: { blocks: p.blockedForReconciliation ?? 0 },
        Navigation: { "Walks in vain": p.metrics?.walksInVain ?? 0 },
        Rescue: {
          "Spells without exit":
            (p.rescueSpells ?? 0) - (p.rescueSpellsOut ?? 0),
        },
      };
      return Object.entries(groups).flatMap(([group, obj]) =>
        Object.entries(obj ?? {})
          .filter(([, n]) => n > 0)
          .map(([reason, count]) => ({
            seed: w.seed,
            player,
            group,
            reason,
            count,
            minutes:
              group === "Watchdog"
                ? 3 * count
                : group === "Reconciliation"
                  ? p.blockedMinutes
                  : undefined,
            p,
          })),
      );
    }),
  );
}
export function queue(rows: ReturnType<typeof failures>) {
  const categories = new Map<string, typeof rows>();
  for (const r of rows) {
    const k = r.group + " · " + r.reason;
    if (!categories.has(k)) categories.set(k, []);
    categories.get(k)!.push(r);
  }
  return [...categories]
    .map(([key, a]) => {
      const { group, reason } = a[0],
        count = sum(a.map((x) => x.count)),
        minutes = sum(a.map((x) => x.minutes ?? NaN)),
        seeds = new Set(a.map((x) => x.seed)).size;
      return {
        key,
        group,
        reason,
        count,
        minutes,
        seeds,
        score: count * (group === "Death" ? 5 : 1) + (minutes || 0) / 3 + seeds,
      };
    })
    .sort((a, b) => b.score - a.score);
}
export const priority = (b: Batch) =>
  queue(
    failures(b).filter(
      (r) =>
        ["Watchdog", "Death", "Reconciliation", "Rescue"].includes(r.group) &&
        ![
          "waiting for daylight or a teammate",
          "mining for a find",
          "unmatched",
          "other",
        ].includes(r.reason),
    ),
  );

// The batch a visitor meets first: the newest complete earned one of ten worlds or more, as on the scoreboard.
// A count of one thing in one game is published too, and was met first as if it were a result.
export function opening(batches: Batch[]) {
  const earned = batches.filter((b) => !b.incomplete && b.kind === "earned");
  return earned.find((b) => b.worlds.length >= 10) ?? earned[0];
}
