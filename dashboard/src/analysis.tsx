import { Portrait } from "./Signal";
import { Watch } from "./view/catalog";
import { useState } from "react";
import {
  type Data,
  type Player,
  type Stats,
  labels,
  names,
  fmt,
  failures,
  priority,
  queue,
  time,
  reach,
  med,
  sum,
  stuck,
  comparable,
  signed,
  stats,
  sameSeeds,
} from "./data";
import {
  type Props,
  Table,
  Select,
  Panel,
  Chart,
  colors,
  Source,
  Bars,
  Badge,
} from "./ui";
function breakdown(s?: Stats) {
  return s
    ? Object.entries(s)
        .filter(([, n]) => n)
        .map(([k, n]) => k + " × " + n)
        .join(", ") || "None"
    : "—";
}
function eventRows(p: Player) {
  return (p.events ?? []).map((e) => [
    e.tick,
    e.kind,
    e.cause,
    e.stage,
    e.task,
    e.attempt,
    e.hunger,
    e.light,
    e.category,
    e.actions?.join(" → "),
  ]);
}
const eventHeads =
  "Tick|Event|Cause|Goal|Task|Attempt|Hunger|Light|Watchdog context|Prior action terms";
export function Players({ b, stages }: Props) {
  const [compareTeam, setCompareTeam] = useState(false);
  const [seed, setSeed] = useState(b.worlds[0].seed),
    w = b.worlds.find((x) => x.seed === seed)!;
  const [name, set] = useState(Object.keys(w.players)[0]),
    p = w.players[name];
  const measures: [string, (a: Player) => string | number | undefined][] = [
    ["Furthest milestone", (a) => labels[a.furthestIndex ?? -1]],
    ["Deaths", (a) => a.deaths],
    ["Death causes", (a) => breakdown(a.causes)],
    ["Stuck spells", (a) => a.stuckSpells],
    ["Stuck minutes", (a) => a.stuckMinutes],
    ["Completed tasks", (a) => a.metrics?.done],
    ["Blocked tasks", (a) => a.metrics?.blocked],
    ["Worst repeat", (a) => a.metrics?.worstRepeat],
    ["Recovered (%)", (a) => a.metrics?.recoveredPct],
    ["Walks in vain", (a) => a.metrics?.walksInVain],
    ["Bridge blocks", (a) => a.bridgeBlocks],
    ["Rescue plans", (a) => a.rescues],
    ["Successful rescues", (a) => a.rescuesUnstuck],
    ["Model tokens", (a) => a.tokens],
  ];
  return (
    <>
      <Panel
        title="World roster"
        action={
          <Select
            label="World"
            value={seed}
            set={setSeed}
            items={b.worlds.map((x) => [x.seed, "Seed " + x.seed])}
          />
        }
      >
        <button
          className="compare-team"
          aria-pressed={compareTeam}
          onClick={() => setCompareTeam(!compareTeam)}
        >
          {compareTeam ? "Show individual details" : "Compare team"}
        </button>
        <div className="roster">
          {names.map((n) => (
            <button
              key={n}
              aria-pressed={name === n}
              onClick={() => {
                set(n);
                setCompareTeam(false);
              }}
            >
              <Portrait name={n} />
              {n}
              <small>{labels[w.players[n]?.furthestIndex ?? -1] ?? "—"}</small>
            </button>
          ))}
        </div>
      </Panel>
      {!compareTeam && p && (
        <div className="split">
          <Panel
            title={name + " · milestone timeline"}
            action={
              <>
                <Source b={b} />
                <Watch run={b.id} seed={seed} player={name} />
              </>
            }
          >
            <Table
              heads="Game minute|Milestone"
              rows={Object.entries(p.minutesTo ?? {})
                .sort((a, b) => a[1] - b[1])
                .map(([k, v]) => [v, labels[stages.indexOf(k)]])}
            />
          </Panel>
          <Panel title="Stuck classifications">
            <Bars
              rows={Object.entries(p.stuckKinds ?? {}).filter(([, n]) => n > 0)}
            />
            <p>{breakdown(p.stuckKinds)}</p>
          </Panel>
        </div>
      )}
      {compareTeam && (
        <Panel title="Team comparison" cls="team-compare">
          <Table
            heads="Measurement|Kindred|Sol|Echo"
            rows={measures.map(([k, f]) => [
              k,
              ...names.map((n) => (w.players[n] ? f(w.players[n]) : "—")),
            ])}
          />
          <p>
            Time alive and inventory snapshots are unavailable in score
            summaries. Milestones record acquisitions. Rescue plans and bridge
            blocks are individual contributions.
          </p>
        </Panel>
      )}
      {!compareTeam && p && (
        <Panel title={name + " · recorded events"}>
          <Table heads={eventHeads} rows={eventRows(p)} />
        </Panel>
      )}
    </>
  );
}
export function Progress({ b, history, stages }: Props) {
  const [who, set] = useState("Team"),
    [idx, select] = useState(7);
  const rows = stages.map((k) => reach(b, k, who));
  const drops = rows.map((x, i) => x.rate - rows[i + 1]?.rate);
  const worst = drops.findIndex(
    (x) => x === Math.max(...drops.filter(isFinite), 0) && x > 0,
  );
  return (
    <>
      <Panel
        title="Recorded milestones"
        action={
          <Select
            label="Scope"
            value={who}
            set={set}
            items={["Team", ...names]}
          />
        }
      >
        <p>
          {worst >= 0 && (
            <b className="warn">
              Largest rate drop · {labels[worst]} → {labels[worst + 1]} (
              {fmt(drops[worst])} pp).{" "}
            </b>
          )}
          Team counts any player. Milestones can be skipped or shared. Times use
          reaching worlds only.
        </p>
        <Table
          heads="Stage|Worlds|Success rate|Median min|Δ pp|Next drop pp"
          rows={rows.map((r, i) => [
            <button aria-pressed={idx === i} onClick={() => select(i)}>
              {i} · {labels[i]}
            </button>,
            r.n ? r.hits + " / " + r.n : "—",
            <div className="rate">
              <div className="track">
                <div style={{ width: (r.rate || 0) + "%" }} />
              </div>
              {fmt(r.rate)}%
            </div>,
            fmt(r.median),
            history[1]
              ? signed(r.rate - reach(history[1], stages[i], who).rate)
              : "—",
            fmt(drops[i]),
          ])}
        />
      </Panel>
      <div className="split">
        <Panel title={labels[idx] + " · success %"}>
          <Chart
            values={history
              .slice(0, 15)
              .reverse()
              .map((x) => ({
                name: x.name,
                value: reach(x, stages[idx], who).rate,
              }))}
            bars
          />
        </Panel>
        <Panel title="Seed distribution">
          <Table
            heads="Seed|First game minute|View"
            rows={b.worlds.map((w) => {
              const t = time(w, stages[idx], who);
              return [
                w.seed,
                t === Infinity ? "No record" : fmt(t),
                t != null && isFinite(t) ? (
                  <Watch
                    run={b.id}
                    seed={w.seed}
                    player={who === "Team" ? undefined : who}
                    tick={Math.round(t * 1200)}
                  />
                ) : null,
              ];
            })}
          />
        </Panel>
      </div>
    </>
  );
}
export function Failures({ b, history }: Props) {
  const [group, set] = useState("Watchdog"),
    [search, filter] = useState(""),
    [selected, pick] = useState(0);
  const rows = failures(b)
    .filter(
      (r) =>
        r.group === group &&
        [r.seed, r.player, r.reason]
          .join(" ")
          .toLowerCase()
          .includes(search.toLowerCase()),
    )
    .sort((a, b) => b.count - a.count);
  const q = queue(rows).sort((a, b) => b.count - a.count),
    n = sum(q.map((x) => x.count)),
    r = rows[selected] ?? rows[0];
  const by = (k: "seed" | "player") =>
    Array.from(new Set(rows.map((x) => x[k])))
      .map(
        (x) =>
          [x, sum(rows.filter((a) => a[k] === x).map((a) => a.count))] as [
            string,
            number,
          ],
      )
      .sort((a, b) => b[1] - a[1]);
  return (
    <>
      <Panel
        title="Incident explorer"
        action={
          <div className="filters">
            <Select
              label="Failure category"
              value={group}
              set={(s) => {
                set(s);
                pick(0);
              }}
              items={[
                "Watchdog",
                "Death",
                "Context",
                "Navigation",
                "Reconciliation",
                "Rescue",
              ]}
            />
            <input
              type="search"
              placeholder="Seed, player or reason"
              aria-label="Search incidents"
              value={search}
              onChange={(e) => {
                filter(e.target.value);
                pick(0);
              }}
            />
          </div>
        }
      >
        <p>
          Scoring classifications describe observed symptoms. Death context
          overlaps causes. Watchdog minutes count three per spell and exclude
          additional latched time.
        </p>
        <div className="split">
          <div>
            <h3>Frequency · cumulative share</h3>
            <Bars
              rows={q.map((x, i) => [
                x.reason +
                  " · " +
                  fmt(
                    (100 * sum(q.slice(0, i + 1).map((y) => y.count))) / n,
                    0,
                  ) +
                  "%",
                x.count,
                colors[2],
              ])}
            />
            {!q.length && <p>No classified observations</p>}
          </div>
          <div>
            <h3>{group} observations · matching batches</h3>
            <Chart
              color={colors[2]}
              values={history
                .slice(0, 10)
                .reverse()
                .map((x) => {
                  const a = failures(x).filter(
                    (y) =>
                      y.group === group &&
                      [y.seed, y.player, y.reason]
                        .join(" ")
                        .toLowerCase()
                        .includes(search.toLowerCase()),
                  );
                  return {
                    name: x.name,
                    value: a.length ? sum(a.map((y) => y.count)) : NaN,
                  };
                })}
            />
          </div>
        </div>
      </Panel>
      <Panel title="Engineering queue">
        <Table
          heads="Priority|Classification|Count|Worlds|Minutes|Score"
          rows={priority(b).map((x, i) => [
            i + 1,
            x.key,
            x.count,
            x.seeds,
            fmt(x.minutes),
            fmt(x.score),
          ])}
        />
        <p>
          Score = events × severity (death 5, others 1) + attributed minutes / 3
          + distinct worlds. Heuristic ranking excludes quiet waits, productive
          mining, unknowns, overlapping contexts and navigation counters.
        </p>
      </Panel>
      {r && (
        <>
          <div className="split">
            <Panel title="Most observations by seed">
              <Bars rows={by("seed").slice(0, 6)} />
            </Panel>
            <Panel title="Affected players">
              <Bars rows={by("player")} />
            </Panel>
          </div>
          <Panel title="Incident detail" action={<Source b={b} />}>
            <h3>
              {r.player} · seed {r.seed} · {r.reason} × {r.count}
            </h3>
            <p>
              World context · {r.p.rescues ?? "—"} rescue plans,{" "}
              {r.p.rescuesUnstuck ?? "—"} successful. Events below are for this
              player. Watchdog context uses the last 60 lines at a matching
              position. Prior terms are sanitized excerpts, not proven causes or
              recovery outcomes. Raw logs withheld.
            </p>
            <Table
              heads={eventHeads + "|Replay"}
              rows={eventRows(r.p)
                .filter((x) =>
                  group === "Death"
                    ? x[2] === r.reason
                    : group === "Watchdog"
                      ? x[1] === "stuck" && (!x[8] || x[8] === r.reason)
                      : true,
                )
                .map((x) => [
                  ...x,
                  <Watch
                    run={b.id}
                    seed={r.seed}
                    player={r.player}
                    tick={Number(x[0])}
                  />,
                ])}
            />
          </Panel>
        </>
      )}
      <Panel title="Select a player and reason">
        <Table
          heads="Seed|Player|Classification|Count|Minutes"
          rows={rows.map((x, i) => [
            x.seed,
            x.player,
            <button aria-pressed={r === x} onClick={() => pick(i)}>
              {x.reason}
            </button>,
            x.count,
            fmt(x.minutes),
          ])}
        />
      </Panel>
    </>
  );
}
export function Compare({ data, b, history, all }: Props & { data: Data }) {
  const [base, set] = useState(
      history[1]?.id ?? all.find((x) => x.id !== b.id)?.id ?? b.id,
    ),
    a = all.find((x) => x.id === base)!;
  const rev = data.reports[b.id + "-" + a.id],
    report = data.reports[a.id + "-" + b.id] ?? rev;
  const pairs = b.worlds.flatMap((w) => {
    const v = a.worlds.find((x) => x.seed === w.seed);
    return v
      ? [
          {
            seed: w.seed,
            stage: w.teamFurthestIndex - v.teamFurthestIndex,
            deaths: w.teamDeathsPerHour - v.teamDeathsPerHour,
            stuck: stuck(w) - stuck(v),
            tps: (w.tps ?? NaN) - (v.tps ?? NaN),
          },
        ]
      : [];
  });
  const rows = Object.entries(report ?? {}).map(([k, x]) => ({
    metric: k,
    n: x.n,
    median: rev ? -x.median : x.median,
    low: rev ? -x.hi : x.lo,
    high: rev ? -x.lo : x.hi,
    helped: rev ? x.hurt : x.helped,
    same: x.same,
    hurt: rev ? x.helped : x.hurt,
    p: x.p,
  }));
  const compatible = comparable(a, b) && a !== b;
  const file = {
    baseline: a.name,
    candidate: b.name,
    sources: [a.source, b.source],
    scenarios: [a.scenario, b.scenario],
    compatible,
    pairs,
    rows,
  };
  return (
    <>
      <Panel
        title="Baseline → candidate"
        action={
          <Select
            label="Baseline"
            value={base}
            set={set}
            items={all
              .filter((x) => x !== b)
              .map((x) => [x.id, x.name + " · " + x.kind])}
          />
        }
      >
        <div className="equal">
          {[a, b].map((x, i) => (
            <div key={x.id}>
              <h3>
                {i ? "Candidate" : "Baseline"} · <Source b={x} />
                <Watch run={x.id} /> <Badge value={x.kind} />
              </h3>
              <p>{x.scenario}</p>
              <small>
                {x.worlds.length} worlds · {x.worlds[0].ticksRun} ticks in first
                world · {x.format}
              </small>
            </div>
          ))}
        </div>
        <p className={compatible ? "" : "warn"}>
          {!compatible
            ? "Exploratory only. Scenario, start state, budget, completion, model or runner comparability is different or unverified. "
            : !sameSeeds(a, b)
              ? "Different seed sets. Shared seeds only. "
              : "Same scenario and seeds. "}
          Hardware and code can differ. Staged trials do not qualify.{" "}
          {pairs.length} shared IDs.
        </p>
        <a
          download="kindred-comparison.json"
          href={
            "data:application/json;charset=utf-8," +
            encodeURIComponent(JSON.stringify(file, null, 2))
          }
        >
          Export comparison ↓
        </a>
      </Panel>
      <Panel title="Paired analysis · F-26c">
        <Table
          heads="Measure|N|Median Δ|95% interval|Improved|Same|Regressed|Sign p"
          rows={rows.map((x) => [
            x.metric,
            x.n,
            signed(x.median),
            x.low + " to " + x.high,
            x.helped,
            x.same,
            x.hurt,
            x.p,
          ])}
        />
        <p>
          Candidate minus baseline. compare.py uses 10,000 bootstrap draws and a
          two-sided exact sign test on changed seeds. Portal and Nether use
          furthest index thresholds. Missing time counts as run length.
          Inference is withheld for unmatched settings.
        </p>
      </Panel>
      <Panel title="Batch medians · all scored worlds">
        <Table
          heads="Measurement|Baseline|Candidate|Range check"
          rows={(["stage", "deaths", "stuck", "tps"] as const).map((k, i) => {
            const [v, w] = [a, b].map((batch) =>
              batch.worlds.map(
                (x) =>
                  [
                    x.teamFurthestIndex,
                    x.teamDeathsPerHour,
                    stuck(x),
                    x.tps ?? NaN,
                  ][i],
              ),
            );
            const apart =
              Math.max(...v) < Math.min(...w) ||
              Math.max(...w) < Math.min(...v);
            return [
              [
                "Stage index",
                "Deaths / hour",
                "Stuck minutes",
                "Ticks / second",
              ][i],
              fmt(stats(a)[k], 2),
              fmt(stats(b)[k], 2),
              compatible && sameSeeds(a, b) && [...v, ...w].every(isFinite)
                ? apart
                  ? "Disjoint"
                  : "Overlap"
                : "—",
            ];
          })}
        />
      </Panel>
      <Panel title="Per-world differences">
        <Table
          heads="Seed|Stage Δ|Deaths/h Δ|Stuck min Δ|Ticks/s Δ"
          rows={[
            ...pairs.map((x) => [
              x.seed,
              ...[x.stage, x.deaths, x.stuck, x.tps].map(signed),
            ]),
            [
              "Median",
              ...(["stage", "deaths", "stuck", "tps"] as const).map((k) =>
                signed(med(pairs.map((x) => x[k]))),
              ),
            ],
          ]}
        />
      </Panel>
    </>
  );
}
