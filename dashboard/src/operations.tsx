import { Watch } from "./view/catalog";
import { useState } from "react";
import { BatchResults, Experiment, objective, starters } from "./batches";
import {
  type Data,
  type Job,
  type Run,
  labels,
  fmt,
  stats,
  sum,
  total,
  med,
  date,
  online,
  signed,
} from "./data";
import {
  type Props,
  Panel,
  Chart,
  Table,
  Badge,
  Link,
  Source,
  Metrics,
  Select,
  Bars,
  InfoTip,
  colors,
} from "./ui";
type Extra = Props & { data: Data; live?: Run[] };
const jobs = (r: Run) =>
  [
    r.jobs.filter((x) => x.status === "in_progress").length,
    r.jobs.filter((x) => ["queued", "waiting", "pending"].includes(x.status))
      .length,
    r.jobs.filter((x) => x.status === "success").length,
    r.jobs.filter((x) => x.status === "failure").length,
  ].join(" / ");
const elapsed = (r: Job | Run) =>
  r.minutes ??
  (r.date && !["queued", "waiting", "pending"].includes(r.status)
    ? (Date.now() - Date.parse(r.date)) / 60000
    : NaN);
const link = (r: Run) => (
  <Link path={"actions/runs/" + r.id}>{r.name ?? r.path}</Link>
);
export function Monitor({ runs, b, all, choose, live }: Extra) {
  const [search, set] = useState("");
  const r = runs.find((r) => String(r.id) === b.id);
  const ids = new Set(live?.map((r) => r.id));
  const query = search.trim().toLowerCase();
  const matches = all.filter((x) =>
    [
      x.name,
      objective(x),
      x.kind,
      starters(x),
      ...Object.values(x.experiment ?? {}),
    ]
      .join(" ")
      .toLowerCase()
      .includes(query),
  );
  const matchingIds = new Set(matches.map((x) => x.id));
  return (
    <>
      <Panel
        title="Actions monitor"
        description="Live status of automated Minecraft evaluation workflows currently running on GitHub runners."
        action={
          <Link path="actions/workflows/e40-probe.yml">GitHub Actions</Link>
        }
      >
        <p>
          {!live
            ? "Live status unavailable."
            : !live.length
              ? "No active probes in the latest API response."
              : "Active workflows · first two job lists, up to 100 jobs each."}{" "}
          Live gameplay requires a registered spectator session. ETA unavailable
          before scenario verification.
        </p>
        {live?.map((x) => (
          <div key={x.id}>
            <h3>
              {link(x)} · {x.status} · {x.branch} / {x.sha.slice(0, 8)} ·{" "}
              {date(x.date)} · {fmt(elapsed(x))} min
            </h3>
            <small>
              Running / queued / successful / failed · {jobs(x)} ·{" "}
              {x.jobs.filter((j) => j.seed).length} observed seed jobs
            </small>
            <Table
              heads="Seed or support|Runner|Minutes|View"
              rows={x.jobs.map((j) => [
                j.seed ?? "Support",
                j.status,
                fmt(elapsed(j)),
                j.seed ? <Watch run={String(x.id)} seed={j.seed} /> : null,
              ])}
            />
          </div>
        ))}
      </Panel>
      <Experiment b={b} />
      <Panel
        title={"Snapshot · " + b.name}
        description="A summary of results from this specific evaluation batch, showing how each starting world performed."
        action={<Source b={b} />}
      >
        {r?.priorAttempt && (
          <p className="warn">
            Showing scored evidence from attempt {r.priorAttempt}. The latest
            attempt has no replacement score.
          </p>
        )}
        <p>
          <b>Scenario</b> · {objective(b)} · {b.kind} · {starters(b)}
        </p>
        <details>
          <summary className="cursor-pointer">Scenario settings</summary>
          <p>{b.scenario}</p>
        </details>
        <small>
          {b.archived ? "Archived evidence · " : ""}
          {b.format} · {b.kind} · {date(b.date)}{" "}
          {r
            ? "· evaluated " +
              (r.buildSha?.slice(0, 8) ?? "unknown") +
              " · dispatch " +
              r.sha.slice(0, 8) +
              ""
            : "· evidence commit date"}
        </small>
        <Table
          heads="Seed|View|Status|Wall min|Ticks|Ticks/s|Best stage|Deaths|Spells|Team"
          rows={b.worlds.map((w) => [
            w.seed,
            <Watch run={b.id} seed={w.seed} />,
            r?.jobs.find((j) => j.seed === w.seed)?.status ??
              (w.complete
                ? "complete"
                : w.complete === false
                  ? "partial"
                  : "unknown"),
            fmt(w.minutes),
            w.ticksRun,
            fmt(w.tps),
            labels[w.teamFurthestIndex],
            fmt(total(w, "deaths")),
            fmt(total(w, "stuckSpells")),
            Object.entries(w.players)
              .map(([n, p]) => n + " " + (p.furthestIndex ?? "—"))
              .join(" · "),
          ])}
        />
        <small>
          Team values are individual stage indices. Wall time and speed use
          hosts.md.
        </small>
      </Panel>
      <Panel
        title="Batch results"
        description="Searchable history of scored evaluations. Lower deaths and stuck time are better; higher milestone rates are better."
        action={
          <input
            aria-label="Search history"
            placeholder="Batch or objective"
            value={search}
            onChange={(e) => set(e.target.value)}
          />
        }
      >
        <BatchResults all={all} rows={matches} choose={choose} />
      </Panel>
      <Panel
        title="Probe workflows"
        description="Automated test runs that examine how Kindred responds to different situations across starting worlds."
      >
        <p>
          Job counts show running / queued / successful / failed. Status is the
          collection snapshot. Times in minutes.
        </p>
        <Table
          heads="Run|Status|Branch · dispatch|Evaluated|Started|Min|Jobs|Seeds|Evidence"
          rows={runs
            .filter(
              (x) =>
                !ids.has(x.id) &&
                (x.name.toLowerCase().includes(query) ||
                  matchingIds.has(String(x.id))),
            )
            .map((x) => {
              const a = all.find((y) => y.id === String(x.id));
              return [
                link(x),
                <Badge value={x.status} />,
                x.branch + " · " + x.sha.slice(0, 7),
                x.buildSha?.slice(0, 8),
                date(x.date),
                fmt(x.minutes),
                jobs(x),
                x.jobs.filter((j) => j.seed).length,
                a ? (
                  <button onClick={() => choose(a.id)}>{a.kind}</button>
                ) : (
                  "Unavailable"
                ),
              ];
            })}
        />
      </Panel>
      <Panel
        title="Repository evidence"
        description="Historical evaluation summaries stored directly in the GitHub repository."
      >
        <Table
          heads="Batch|Format|Type|Worlds|Source"
          rows={matches
            .filter((x) => !online(x))
            .map((x) => [
              <button onClick={() => choose(x.id)}>{x.name}</button>,
              x.format,
              x.archived ? "archive" : x.kind,
              x.worlds.length,
              <Source b={x} />,
            ])}
        />
      </Panel>
    </>
  );
}
function peak(jobs: Job[]) {
  const edges = jobs
    .flatMap((j) =>
      j.date && j.minutes
        ? [
            [Date.parse(j.date), 1],
            [Date.parse(j.date) + j.minutes * 60000, -1],
          ]
        : [],
    )
    .sort((x, y) => x[0] - y[0] || x[1] - y[1]);
  let n = 0,
    p = 0;
  for (const [, delta] of edges) {
    n += delta;
    p = Math.max(n, p);
  }
  return p;
}
export function Compute({ b, runs, live, data }: Extra) {
  const [inputs, set] = useState([10, 40, 1, 90, 288000]),
    [seeds, target, size, tps, ticks] = inputs;
  const js = runs.flatMap((r) => r.jobs),
    active = live?.some((x) => !x.jobs.length)
      ? undefined
      : live?.flatMap((r) => r.jobs);
  const r = runs.find((r) => String(r.id) === b.id),
    minutes = sum(r?.jobs.map((j) => j.minutes ?? 0) ?? []),
    s = stats(b);
  const cpu = sum(
    b.worlds.map((w) => ((w.cores ?? NaN) * (w.minutes ?? NaN)) / 60),
  );
  const ended = runs.filter((x) => x.minutes != null),
    ci = data.ci.filter((x) => x.minutes != null);
  return (
    <>
      <Panel
        title={
          <span className="metric-label">
            Repository compute · E-40 only
            <InfoTip
              label="About E-40 evaluations"
              text="E-40 runs automated multi-seed survival evaluations in headless Minecraft on GitHub Actions runners."
            />
          </span>
        }
        description="Compute time and failure rates spent running automated Minecraft evaluation workflows."
      >
        <Metrics
          rows={[
            [
              "Active runners observed",
              active?.filter((j) => j.status === "in_progress").length,
            ],
            [
              "Queued jobs observed",
              active?.filter((j) => j.status === "queued").length,
            ],
            ["Peak overlapping jobs", peak(js)],
            ["Runner-hours", fmt(sum(js.map((j) => j.minutes ?? 0)) / 60)],
            [
              "Failed probes",
              fmt(
                (100 * ended.filter((x) => x.status === "failure").length) /
                  ended.length,
              ) + "%",
              "Share of finished evaluation workflows that failed. Lower is better.",
            ],
            ["Median workflow min", fmt(med(ended.map((x) => x.minutes!)))],
          ]}
        />
        <p>
          Repository probe jobs only. Overlap from job timestamps, including
          support jobs. Live counts cover up to two workflow job lists.
          Account-wide capacity is unknown.
        </p>
      </Panel>
      <Panel
        title={b.name + " · measured throughput"}
        description="How quickly this batch simulated Minecraft time relative to real-world runner time."
      >
        <Metrics
          rows={[
            ["Runner-minutes", fmt(minutes || NaN)],
            [
              "Seed job min",
              fmt(
                r
                  ? sum(r.jobs.filter((x) => x.seed).map((x) => x.minutes ?? 0))
                  : NaN,
              ),
            ],
            [
              "Estimated sim vCPU-h",
              fmt(cpu),
              "Virtual CPU hours estimated from reported cores times simulation minutes.",
            ],
            [
              "World h / runner h",
              fmt((s.hours * 60) / minutes, 2),
              "Simulated game hours earned per hour of runner time. Higher means faster testing.",
            ],
            ["Worlds / runner h", fmt((b.worlds.length * 60) / minutes, 2)],
            [
              "Median ticks/s",
              fmt(s.tps),
              "Ticks per second (20 is normal Minecraft speed). Higher values simulate games faster.",
            ],
            ["Artifacts observed", r?.artifacts],
            ["Last expiry", r?.expiry?.slice(0, 10)],
          ]}
        />
        <p>
          vCPU estimate uses simulation minutes × reported cores. E-40 seed
          retention is 30 days, summaries 90 days.
        </p>
      </Panel>
      <Panel
        title="Capacity calculator"
        description="Rough estimate of how long a batch of seeds would take under different runner counts and simulation speeds."
      >
        <div className="inputs">
          {[
            "Seeds",
            "Runner target",
            "Seeds per job",
            "Ticks / s",
            "Ticks per seed",
          ].map((k, i) => (
            <label key={k}>
              {k}
              <input
                type="number"
                min="1"
                max="10000000"
                value={inputs[i] || ""}
                onChange={(e) =>
                  set(
                    inputs.map((v, j) =>
                      i === j
                        ? Math.min(
                            10000000,
                            Math.max(0, Math.floor(+e.target.value)),
                          )
                        : v,
                    ),
                  )
                }
              />
            </label>
          ))}
        </div>
        <p>
          {inputs.every(Boolean)
            ? fmt(
                ((Math.floor((seeds - 1) / (target * size)) * size +
                  Math.min(size, ((seeds - 1) % (target * size)) + 1)) *
                  ticks) /
                  tps /
                  60,
              ) +
              " wall minutes · " +
              fmt((seeds * ticks) / tps / 3600) +
              " runner-hours"
            : "Enter positive integers"}
          . Ideal parallel scheduling with sequential seeds per job. Target is
          an assumption. Excludes queues, setup and scoring. No allocation
          changes.
        </p>
      </Panel>
      <div className="equal">
        <Panel
          title="Probe wall time · minutes"
          description="Real-world duration of recent evaluation runs. Shorter bars mean faster feedback."
        >
          <Chart
            bars
            values={ended
              .slice(0, 10)
              .reverse()
              .map((x) => ({ name: x.name, value: x.minutes! }))}
          />
        </Panel>
        <Panel
          title="CI wall time · minutes"
          description="Real-world duration of recent automated build and test checks. Shorter bars are better."
        >
          <Chart
            bars
            color={colors[1]}
            values={ci
              .slice(0, 12)
              .reverse()
              .map((x) => ({ name: x.sha.slice(0, 6), value: x.minutes! }))}
          />
        </Panel>
      </div>
      <Panel
        title="Workload · workflow starts"
        description="Count of recent triggers across the three main automation workflows (not compute cost)."
      >
        <Bars
          rows={["build.yml", "corpus-gate.yml", "e40-probe.yml"].map((k) => [
            k,
            data.workload[k],
          ])}
        />
        <p>
          Latest 100 repository workflow starts, filtered to build, corpus gate
          and E-40. Counts measure starts, not compute cost.
        </p>
      </Panel>
    </>
  );
}
export function Roadmap({ data, all }: Extra) {
  const [query, search] = useState(""),
    [state, set] = useState("All");
  const filters: Record<string, RegExp> = {
    Active: /in progress|working|claimed|active/i,
    Reopened: /reopen/i,
    "Live validation": /live|playthrough|qualif/i,
    "Unit tests": /unit|pure test/i,
    "Native fixtures": /gametest|fixture/i,
    Implemented: /implement/i,
  };
  const features = data.features.filter(
    (f) =>
      (f.id + " " + f.title + " " + f.state)
        .toLowerCase()
        .includes(query.toLowerCase()) &&
      (state === "All" ||
        (state === "Completed"
          ? f.done
          : state === "Open"
            ? !f.done
            : filters[state].test(f.state + " " + f.title))),
  );
  const [prs, train] = [
    data.prs,
    data.prs.filter((p) => /train/i.test(p.title)),
  ];
  const [tab, change] = useState("Merge trains");
  return (
    <>
      <Panel
        title="Qualification"
        description="Current development stage and links to the rules separating unit tests, fixtures and real earned runs."
        action={<Link path="blob/main/docs/validation.md">Validation</Link>}
      >
        <p>
          {data.stage}. Unit tests, native fixtures, earned live runs and full
          qualification require separate evidence. Corpus gates check broad
          harm. A child checkbox never closes a parent.
        </p>
        <div className="filters">
          <Link path="blob/main/minecraft_player_spec.md">Player contract</Link>
          <Link path="blob/main/docs/feature-spec.md#active-work">
            Active work
          </Link>
          <Link path="blob/main/release-manifest.json">Release gates</Link>
        </div>
      </Panel>
      <Panel
        title={"Canonical tracker · " + features.length}
        description="Searchable view of the single authoritative checklist in docs/feature-spec.md."
        action={
          <div className="filters">
            <input
              aria-label="Find feature"
              value={query}
              placeholder="Feature ID or text"
              onChange={(e) => search(e.target.value)}
            />
            <Select
              label="Tracker filter"
              value={state}
              set={set}
              items={["All", "Open", "Completed", ...Object.keys(filters)]}
            />
          </div>
        }
      >
        <p>
          Open and completed reflect exact checkboxes. Other filters find
          mentions in tracker text and work states. Follow the ID for validation
          scope.
        </p>
        <Table
          heads="Feature|Checklist|Work state|Tracker excerpt"
          rows={features.map((f) => [
            <Link path={"blob/main/docs/feature-spec.md#L" + f.line}>
              {f.id}
            </Link>,
            <Badge value={f.done ? "Complete" : "Open"} />,
            f.state || "—",
            <span className="wrap">{f.title}</span>,
          ])}
        />
      </Panel>
      <Panel
        title="Recent merges"
        description="Pull requests recently merged into the main branch."
        action={
          <Select
            label="Pull request view"
            value={tab}
            set={change}
            items={["Merge trains", "All merges"]}
          />
        }
      >
        <Table
          heads="PR|Merged|Commit|Change"
          rows={(tab === "Merge trains" ? train : prs).map((p) => [
            <Link path={"pull/" + p.id}>#{p.id}</Link>,
            date(p.date),
            p.sha?.slice(0, 8),
            <span className="wrap">{p.title}</span>,
          ])}
        />
      </Panel>
      <Panel
        title="Build and corpus history"
        description="Pass/fail status and duration of recent automated build and failure-corpus checks."
      >
        <Table
          heads="Workflow|Status|Commit|Started|Wall min"
          rows={data.ci.map((r) => [
            link(r),
            <Badge value={r.status} />,
            r.sha.slice(0, 8),
            date(r.date),
            fmt(r.minutes),
          ])}
        />
      </Panel>
      <Panel
        title="Regression history · paired medians"
        description="Historical changes between matched batches. A regression means a previously working result worsened after an update."
      >
        <p>
          Negative deaths and stuck changes favor the candidate. Links identify
          dispatches. A coincident merge does not establish cause.
        </p>
        <Table
          heads="Candidate|Baseline|Δ deaths/h|Δ stuck min|Build PR"
          rows={all.flatMap((b) => {
            const a = all.find((x) => data.reports[x.id + "-" + b.id]);
            if (!a) return [];
            const r = data.reports[a.id + "-" + b.id],
              pr = prs.find(
                (p) =>
                  p.sha ===
                  data.runs.find((j) => String(j.id) === b.id)?.buildSha,
              );
            return [
              [
                <Source b={b} />,
                a.name,
                signed(r.teamDeathsPerHour?.median),
                signed(r.stuckMinutes?.median),
                pr ? <Link path={"pull/" + pr.id}>#{pr.id}</Link> : null,
              ],
            ];
          })}
        />
      </Panel>
    </>
  );
}
