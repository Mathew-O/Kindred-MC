import { type Batch, comparable, sameSeeds, stats, fmt, reach } from "./data";
import { Table, Panel, Link } from "./ui";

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
        heads={["Batch", "Experiment", ...keys.map((k) => metrics[k])].join(
          "|",
        )}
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
              <span className="wrap study-title">{purpose(b)}</span>
              <Verdict b={b} />
              {!compact && <small className="batch-info">{objective(b)}</small>}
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

export function purpose(b: Batch) {
  return b.experiment?.purpose || "Engineering objective undocumented";
}

function Verdict({ b }: { b: Batch }) {
  const label = b.experiment?.verdict;
  if (!label) return null;
  return (
    <span
      className={
        "badge " +
        (label.endsWith("missed")
          ? "bad"
          : label.endsWith("passed")
            ? "good"
            : "warn")
      }
    >
      {label}
    </span>
  );
}

export function Experiment({
  b,
  overview = false,
}: {
  b: Batch;
  overview?: boolean;
}) {
  const e = b.experiment;
  const root = "blob/main/docs/evidence/";
  return (
    <Panel
      cls="study"
      title={"Experiment · " + b.name}
      description="Summary of the hypothesis tested, changes made and measured verdict for this evaluation batch."
      action={<Verdict b={b} />}
    >
      {!overview && (
        <p>
          <b>Objective</b> · {purpose(b)}
        </p>
      )}
      {e?.change && (
        <p>
          <b>What changed</b> · {e.change}
        </p>
      )}
      {e?.excerpt && (
        <p>
          <b>Evidence</b> · {e.excerpt}
        </p>
      )}
      <p>
        <b>Outcome</b> ·{" "}
        {e?.result ||
          (e?.marks?.length
            ? "See the individual feature results below."
            : "No documented verdict for this batch.")}
      </p>
      {e?.marks?.length ? (
        <details>
          <summary>Feature results ({e.marks.length})</summary>
          <Table
            heads="Feature|Target|Observed|Decision"
            rows={e.marks.map(([id, ...cells]) => [
              id,
              ...cells.map((c) => <span className="wrap">{c || "—"}</span>),
            ])}
          />
        </details>
      ) : null}
      {e?.commits?.length ? (
        <details>
          <summary>Runtime commits ({e.commits.length})</summary>
          <p>
            Up to 40 feature commits since the previous matching run or in the
            evaluated merge. Each may affect multiple outcomes.
          </p>
          {e.commits.map(([sha, title]) => (
            <div key={sha}>
              <Link path={"commit/" + sha}>
                {sha.slice(0, 8)} · {title}
              </Link>
            </div>
          ))}
        </details>
      ) : null}
      <div className="flex flex-wrap gap-4">
        {e?.card && (
          <Link
            path={"blob/" + (e.cardRef ?? "main") + "/docs/evidence/" + e.card}
          >
            Test plan
          </Link>
        )}
        {e?.report && <Link path={root + e.report}>Evidence</Link>}
        {e?.checker && <Link path={root + e.checker}>Scoring script</Link>}
      </div>
    </Panel>
  );
}
