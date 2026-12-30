import { type Batch, comparable, sameSeeds, stats, fmt, reach } from "./data";
import { Table } from "./ui";

const goals: Record<string, string> = {
  dragon: "Defeat the Ender Dragon",
  nether: "Enter the Nether",
  end: "Enter the End",
  iron: "Acquire iron",
  survival: "Survive",
  none: "No progression goal set",
};

export function objective(b: Batch) {
  if (b.scenario.includes("/")) return "Mixed scenarios";
  const fields = Object.fromEntries(
    b.scenario.split(";").map((x) => x.trim().split("=")),
  );
  const ticks = Number(fields.ticks);
  const budget =
    ticks > 0
      ? ticks % 72000 === 0
        ? ticks / 72000 + " h"
        : ticks % 1200 === 0
          ? ticks / 1200 + " min"
          : ticks.toLocaleString("en-US") + " ticks"
      : "";
  return [goals[fields.goal] ?? "Goal unavailable", budget]
    .filter(Boolean)
    .join(" · ");
}

export function starters(b: Batch) {
  const team = /(?:^|;\s*)starters=([^;]+)/.exec(b.scenario)?.[1];
  return team && !b.scenario.includes("/")
    ? team.split(",").join(", ")
    : "Starters unavailable";
}

export function historyFor(b: Batch, all: Batch[]) {
  const eligible = (a: Batch) =>
    !a.archived &&
    a.worlds.length > 0 &&
    a.worlds.every((w) => w.complete === true && w.ticksRun > 0) &&
    new Set(a.worlds.map((w) => w.seed)).size === a.worlds.length;
  return eligible(b)
    ? all
        .filter(
          (x) =>
            x.date < b.date &&
            eligible(x) &&
            comparable(x, b) &&
            sameSeeds(x, b),
        )
        .sort((a, c) => c.date.localeCompare(a.date))
    : [];
}

const metrics = {
  deaths: "Deaths/h",
  stuck: "Stuck min",
  nether: "Nether",
  rods: "Blaze rods",
  dragon: "Dragon",
};
type Key = keyof typeof metrics;
const stages = {
  nether: "nether_entered",
  rods: "blaze_rods",
  dragon: "dragon",
};

export function change(current: number, prior: number, lowerBetter: boolean) {
  if (!Number.isFinite(current) || !Number.isFinite(prior)) return null;
  const diff = current - prior;
  if (!diff) return { text: "→ 0%", tone: "", label: "Unchanged" };
  const better = lowerBetter ? diff < 0 : diff > 0;
  const percent = (Math.abs(diff) / prior) * 100;
  const amount =
    prior === 0 ? "from 0" : (percent < 0.1 ? "<0.1" : fmt(percent)) + "%";
  return {
    text: (diff > 0 ? "↑ " : "↓ ") + amount,
    tone: better ? "good" : "bad",
    label: better ? "Improved" : "Regressed",
  };
}

export function Delta({
  batch,
  base,
  metric,
}: {
  batch: Batch;
  base?: Batch;
  metric: Key;
}) {
  if (!base) return null;
  const lower = metric === "deaths" || metric === "stuck";
  if (
    !lower &&
    [batch, base].some((b) => reach(b, stages[metric]).n !== b.worlds.length)
  )
    return null;
  const previous = stats(base)[metric];
  const result = change(stats(batch)[metric], previous, lower);
  if (!result) return null;
  const detail =
    result.label +
    " vs " +
    base.name +
    " (" +
    fmt(previous, 2) +
    (lower ? "" : "%") +
    ")";
  return (
    <span className={"batch-change " + result.tone} title={detail}>
      <span className="sr-only">{detail} </span>
      {result.text}
    </span>
  );
}

export function BatchResults({
  all,
  rows,
  choose,
  compact = false,
}: {
  all: Batch[];
  rows: Batch[];
  choose: (id: string) => void;
  compact?: boolean;
}) {
  const keys: Key[] = compact
    ? ["deaths", "stuck", "rods"]
    : ["deaths", "stuck", "nether", "rods", "dragon"];
  return (
    <>
      <Table
        heads={[
          "Batch",
          "Objective · budget",
          ...keys.map((k) => metrics[k]),
        ].join("|")}
        rows={rows.map((b) => {
          const base = historyFor(b, all)[0];
          const s = stats(b);
          return [
            <>
              <button onClick={() => choose(b.id)}>{b.name}</button>
              <small className="batch-info">
                {base ? "vs " + base.name : "No baseline"}
              </small>
            </>,
            <>
              {objective(b)}
              <small className="batch-info">
                {b.incomplete ? "Partial · " : ""}
                {b.archived ? "Archive · " : ""}
                {b.kind} · {b.worlds.length}{" "}
                {b.worlds.length === 1 ? "world" : "worlds"}
              </small>
              {!compact && <small className="batch-info">{starters(b)}</small>}
            </>,
            ...keys.map((k) => (
              <div className="batch-value">
                {fmt(s[k], k === "deaths" ? 2 : 1)}
                {k in stages && Number.isFinite(s[k]) ? "%" : ""}
                <Delta batch={b} base={base} metric={k} />
              </div>
            )),
          ];
        })}
      />
      <p>
        Arrows show relative change against the previous complete earned batch
        with the same scenario and seeds. Lower median deaths and stuck time are
        better. Higher milestone rates are better.
      </p>
    </>
  );
}
