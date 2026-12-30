import React, { useState, useEffect } from "react";
import { createRoot } from "react-dom/client";
import {
  LayoutDashboard,
  Eye,
  Activity,
  Users,
  Flame,
  TriangleAlert,
  GitCompareArrows,
  Cpu,
  Milestone,
  ChevronRight,
  Clock3,
  Skull,
  Globe,
  ArrowRight,
  Radio,
  Menu,
  ChartNoAxesCombined,
  GitBranch,
  Database,
  ExternalLink,
} from "lucide-react";
import "@fontsource-variable/inter";
import "@fontsource/ibm-plex-mono/latin-500.css";
import titleArt from "../../assets/kindred-title.png";
import "./style.css";
import {
  type Data,
  labels,
  fmt,
  date,
  stats,
  sum,
  total,
  priority,
  comparable,
  sameSeeds,
  signed,
  reach,
  repo,
} from "./data";
import {
  type Props,
  Panel,
  Chart,
  Select,
  Table,
  Badge,
  Link,
  Source,
  Metrics,
  colors,
  Landscape,
} from "./ui";
import { Players, Progress, Failures, Compare } from "./analysis";
import { Monitor, Compute, Roadmap } from "./operations";
import { useLive } from "./live";
import { Catalog, useCatalog, Watch } from "./view/catalog";
const Spectator = React.lazy(() => import("./view/View"));
const nav = [
  ["Overview", LayoutDashboard],
  ["Evaluations", Activity],
  ["Players", Users],
  ["View Mode", Eye],
  ["Dragon progression", Flame],
  ["Failure analysis", TriangleAlert],
  ["Compare", GitCompareArrows],
  ["Infrastructure", Cpu],
  ["Engineering", Milestone],
] as const;
const slug = (i: number) => "#/" + nav[i][0].toLowerCase().replace(" ", "-");
const page = () =>
  Math.max(
    0,
    nav.findIndex((_, i) => slug(i) === location.hash.split("?")[0]),
  );
function Overview({
  b,
  history,
  all,
  choose,
  stages,
  data,
  active,
}: { data: Data; active?: number } & Props) {
  const [key, set] = useState(
    "stuck" as "stuck" | "deaths" | "rods" | "nether" | "stage" | "tps",
  );
  const titles = {
    stuck: "Median stuck minutes",
    deaths: "Deaths / game hour",
    rods: "Blaze rods (%)",
    nether: "Nether entry (%)",
    stage: "Median stage",
    tps: "Ticks / second",
  };
  const series = history.slice(0, 12).map(stats).reverse(),
    s = stats(b),
    prev = series.at(-2),
    q = priority(b),
    latest = all.find((x) => x.kind === "earned" && !x.incomplete);
  const totals = all.filter(
      (x) => !x.archived && !x.incomplete && x.kind === "earned",
    ),
    agg = totals.map(stats);
  const changes = prev
    ? [
        s.stuck - prev.stuck,
        s.deaths - prev.deaths,
        prev.rods - s.rods,
        prev.nether - s.nether,
        prev.dragon - s.dragon,
      ]
    : [];
  const tip = changes.length
    ? [
        "Stuck time",
        "Deaths / hour",
        "Blaze rate",
        "Nether rate",
        "Dragon rate",
      ]
        .map((k, i) =>
          changes[i] !== 0 && isFinite(changes[i])
            ? k + " " + (changes[i] > 0 ? "worsened" : "improved")
            : null,
        )
        .filter(Boolean)
        .join(" · ")
    : "";
  const trend = (k: keyof typeof titles) =>
    series.map((x) => ({ name: x.name, value: x[k] }));
  const run = data.runs.find((r) => String(r.id) === b.id);
  const pr = data.prs.find((p) => p.sha === run?.buildSha);
  const paired =
    history[1] && data.reports[history[1].id + "-" + b.id]?.stuckMinutes;
  const cards = [
    ["Worlds", b.worlds.length, Globe, "worlds"],
    ["Median deaths / h", fmt(s.deaths, 2), Skull, "deaths"],
    ["Median stuck min", fmt(s.stuck), Clock3, "stuck"],
    ["Blaze rod rate", fmt(s.rods) + "%", Flame, "rods"],
  ] as const;
  const frontier = stages.findLastIndex((k) => reach(b, k).hits > 0);
  return (
    <>
      <section className="hero">
        <Landscape />
        <div>
          <small>
            <ChartNoAxesCombined size={16} /> Batch summary <span> / </span>{" "}
            {b.name}
          </small>
          <h2>
            {frontier >= 0
              ? reach(b, stages[frontier]).hits +
                " of " +
                reach(b, stages[frontier]).n +
                " worlds reached " +
                labels[frontier].toLowerCase() +
                "."
              : "No recorded milestone times."}
          </h2>
          <p>
            {prev
              ? (tip || "No change in tracked medians or rates") +
                " vs " +
                prev.name +
                ". "
              : "Comparable baseline unavailable. "}
            {q[0] && (
              <>
                Investigate <b>{q[0].reason}</b> ({q[0].count} observations
                across {q[0].seeds} worlds).
              </>
            )}
          </p>
        </div>
      </section>
      <div className="cards">
        {cards.map(([title, v, Icon, k], i) => {
          const d = k !== "worlds" && prev ? s[k] - prev[k] : NaN;
          return (
            <section key={k}>
              <small>
                <Icon size={16} color={colors[i]} />
                {title}
              </small>
              <div className="flex items-center justify-between">
                <strong>{v}</strong>
                {k !== "worlds" && series.length > 1 && (
                  <Chart small values={trend(k)} color={colors[i]} />
                )}
              </div>
              <small>
                {k === "worlds" ? (
                  fmt(s.hours) + " simulated hours"
                ) : isFinite(d) ? (
                  <>
                    <b
                      className={
                        d === 0
                          ? ""
                          : (k === "rods" ? d > 0 : d < 0)
                            ? "good"
                            : "bad"
                      }
                    >
                      {signed(d)}
                      {k === "rods" ? " pp" : ""}
                    </b>{" "}
                    vs {prev?.name}
                  </>
                ) : (
                  "No baseline"
                )}
              </small>
            </section>
          );
        })}
      </div>
      <div className="split">
        <Panel
          title="Evaluation trends"
          action={
            <Select
              label="Trend metric"
              value={key}
              set={(k) => set(k as typeof key)}
              items={Object.entries(titles)}
            />
          }
        >
          <small>
            <i />
            {titles[key]} · {series.length} batches with matching seeds
          </small>
          {series.length > 1 ? (
            <Chart values={trend(key)} />
          ) : (
            <p>More comparable batches needed.</p>
          )}
        </Panel>
        <Panel
          title="Dragon progression"
          action={
            <a href={slug(4)}>
              Details <ArrowRight size={14} />
            </a>
          }
        >
          <div className="progress">
            {[3, 6, 7, 8, 12].map((i, j) => {
              const r = reach(b, stages[i]);
              return (
                <div key={i}>
                  <div className="flex justify-between">
                    <span>{labels[i]}</span>
                    <b>
                      {r.n ? r.hits + " / " + r.n : "—"} <em>{fmt(r.rate)}%</em>
                    </b>
                  </div>
                  <div className="track">
                    <div
                      style={{
                        width: (r.rate || 0) + "%",
                        background: j === 3 ? colors[2] : colors[0],
                      }}
                    />
                  </div>
                </div>
              );
            })}
          </div>
        </Panel>
      </div>
      <div className="split">
        <Panel
          title="Recent evaluations"
          action={
            <a href={slug(1)}>
              View all <ArrowRight size={14} />
            </a>
          }
        >
          <Table
            heads="Batch|Type|Worlds|Deaths/h|Stuck min"
            rows={all
              .slice(0, 5)
              .map((x) => [
                <button onClick={() => choose(x.id)}>{x.name}</button>,
                <Badge value={x.incomplete ? "partial" : x.kind} />,
                x.worlds.length,
                fmt(stats(x).deaths, 2),
                fmt(stats(x).stuck),
              ])}
          />
        </Panel>
        <Panel
          title="Engineering priorities"
          action={
            <a href={slug(5)}>
              Analyze <ArrowRight size={14} />
            </a>
          }
        >
          {q.slice(0, 5).map((r, i) => (
            <div className="priority" key={r.key}>
              <b>0{i + 1}</b>
              {r.reason}
              <span>{r.count} ×</span>
            </div>
          ))}
          {!q.length && <p>No classified incidents</p>}
        </Panel>
      </div>
      <Panel title="Evaluation context" action={<Source b={b} />}>
        <Metrics
          rows={[
            ["Latest complete earned", latest?.name],
            [
              "Selected deaths",
              fmt(sum(b.worlds.map((w) => total(w, "deaths")))),
            ],
            [
              "Evaluated merge",
              pr ? <Link path={"pull/" + pr.id}>#{pr.id}</Link> : null,
            ],
            ["Evaluated commit", run?.buildSha?.slice(0, 8)],
            ["Active probe jobs", active],
            [
              "Regressed metrics / 5",
              changes.length && changes.every(isFinite)
                ? changes.filter((x) => x > 0).length
                : "—",
            ],
            [
              "Last green CI",
              data.ci
                .find(
                  (x) => x.status === "success" && x.path.endsWith("build.yml"),
                )
                ?.sha.slice(0, 8),
            ],
            ["Updated", date(data.updated)],
          ]}
        />
        {paired && (
          <p>
            Paired stuck time vs {prev?.name} · {signed(paired.median)} min (95%
            interval {paired.lo} to {paired.hi}). {paired.helped} improved,{" "}
            {paired.hurt} regressed and {paired.same} unchanged.{" "}
            {paired.lo <= 0 && paired.hi >= 0
              ? "The interval includes zero."
              : ""}
          </p>
        )}
        <p>
          Regression counts cover adverse changes in the two team medians and
          three milestone rates. These are observations, with no causal or
          significance claim.
        </p>
      </Panel>
      <Panel title="All complete earned evaluations">
        <Metrics
          rows={[
            ["Completed batches", totals.length],
            ["Worlds evaluated", sum(totals.map((x) => x.worlds.length))],
            ["World-hours", fmt(sum(agg.map((x) => x.hours)))],
            ["Player-hours", fmt(sum(agg.map((x) => x.players)))],
          ]}
        />
        <p>
          Scored worlds across scenarios, including experiments. Archived
          branches and legacy Markdown with unknown completion is excluded.
          Player-hours count starters × simulated hours.
        </p>
      </Panel>
    </>
  );
}
function App({ data }: { data: Data }) {
  const catalog = useCatalog(),
    [route, path] = useState(location.hash);
  const [index, setPage] = useState(page),
    [open, toggle] = useState(false);
  const { snap, error } = useLive();
  const [id, set] = useState(
    data.batches.find((b) => !b.incomplete && b.kind === "earned")?.id,
  );
  const b = data.batches.find((x) => x.id === id) ?? data.batches[0];
  useEffect(() => {
    const change = () => {
      path(location.hash);
      setPage(page());
      toggle(false);
      window.scrollTo(0, 0);
    };
    window.addEventListener("hashchange", change);
    return () => window.removeEventListener("hashchange", change);
  }, []);
  const all = data.batches,
    history = [
      b,
      ...all.filter(
        (x) => x.date < b.date && comparable(x, b) && sameSeeds(x, b),
      ),
    ];
  const choose = (v: string) => {
    set(v);
    window.scrollTo(0, 0);
  };
  const active =
    snap &&
    !error &&
    snap.runs.length <= 2 &&
    snap.runs.every((r) => r.jobs.length > 0 && r.jobs.length < 100)
      ? sum(
          snap.runs.map(
            (r) => r.jobs.filter((j) => j.status === "in_progress").length,
          ),
        )
      : undefined;
  const props = {
    b,
    all,
    history,
    stages: data.stages,
    choose,
    runs: data.runs,
    data,
    active,
    live: error ? undefined : snap?.runs,
  };
  const View = [
    Overview,
    Monitor,
    Players,
    Spectator,
    Progress,
    Failures,
    Compare,
    Compute,
    Roadmap,
  ][index];
  return (
    <>
      <aside className={open ? "open" : ""}>
        <a className="brand" href={slug(0)}>
          {/* Frame the cube and wordmark separately from the README banner. */}
          <svg
            width="34"
            height="38"
            viewBox="104 191 290 324"
            aria-hidden="true"
          >
            <image href={titleArt} width="2172" height="724" />
          </svg>
          <div>
            <svg
              width="133"
              height="25.5"
              viewBox="438 242 1665 234"
              role="img"
              aria-label="Kindred MC"
            >
              <image href={titleArt} width="2172" height="724" />
            </svg>
            <small>Evaluation Intelligence</small>
          </div>
        </a>
        <nav>
          {nav.map(([n, I], i) => (
            <React.Fragment key={n}>
              {[0, 2, 7].includes(i) && (
                <label>
                  {i === 0 ? "Workspace" : i === 2 ? "Analysis" : "Project"}
                </label>
              )}
              <a
                aria-current={i === index ? "page" : undefined}
                href={slug(i)}
                onClick={() => toggle(false)}
              >
                <I size={18} />
                {n}
              </a>
            </React.Fragment>
          ))}
        </nav>
        <footer>
          <a href={repo}>
            <GitBranch size={16} />
            Kindred-MC
            <ExternalLink size={14} />
          </a>
          <small>
            <Database size={14} />
            {all.length} batches indexed
          </small>
          <small>{date(data.updated)}</small>
        </footer>
      </aside>
      <main onClick={() => open && toggle(false)}>
        <div className="top">
          <button
            aria-label="Navigation"
            className="menu"
            aria-expanded={open}
            onClick={() => toggle(!open)}
          >
            <Menu size={20} />
          </button>
          <span>Kindred-MC</span>
          <ChevronRight size={14} />
          {nav[index][0]}
          <a
            className="status"
            href={slug(1)}
            title={
              snap
                ? "Last API check " + date(new Date(snap.time).toISOString())
                : "Public GitHub API"
            }
          >
            <Radio size={15} />
            {error
              ? "Status unavailable"
              : !snap
                ? "Checking Actions"
                : snap.runs.length
                  ? snap.runs.length + " active runs"
                  : "No active probes"}
          </a>
        </div>
        <article>
          <div className="heading">
            <h1>{nav[index][0]}</h1>
            {View === Spectator && (
              <p className="w-full m-0!">
                Kindred, Sol and Echo play on a real Minecraft server. This
                simplified 3D view uses snapshots of their positions, head angles
                and nearby blocks.
              </p>
            )}
            {index < 8 && index !== 3 && (
              <div className="filters">
                <Badge value={b.incomplete ? "Partial · " + b.kind : b.kind} />
                <Select
                  label="Evaluation batch"
                  value={b.id}
                  set={choose}
                  items={all.map((x) => [
                    x.id,
                    x.name + " · " + x.date.slice(5, 10),
                  ])}
                />
              </div>
            )}
          </div>
          <div className="stack" key={b.id + index}>
            <Catalog.Provider value={catalog}>
              <React.Suspense fallback={<p>Loading spectator…</p>}>
                {index === 0 && <Watch />}
                <View key={route} {...props} />
              </React.Suspense>
            </Catalog.Provider>
          </div>
          <small className="end">
            Scored snapshots · Time in UTC · — indicates unavailable evidence
          </small>
        </article>
      </main>
    </>
  );
}
const root = createRoot(document.getElementById("root")!);
fetch(import.meta.env.BASE_URL + "data.json")
  .then((r) => r.json())
  .then((d) => {
    if (d.version !== 1 || !d.batches.length) throw Error();
    root.render(<App data={d} />);
  })
  .catch(() =>
    root.render(
      <p>
        Evaluation data unavailable.{" "}
        <a href={repo + "/actions"}>Check collection runs</a>
      </p>,
    ),
  );
