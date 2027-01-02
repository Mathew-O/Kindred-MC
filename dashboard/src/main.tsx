import {
  BatchResults,
  Delta,
  historyFor,
  Experiment,
  purpose,
} from "./batches";
import React, { useState, useEffect } from "react";
import { createRoot } from "react-dom/client";
import {
  LayoutDashboard,
  BookOpen,
  Target,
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
  ArrowUpRight,
  Radio,
  Menu,
  ChartNoAxesCombined,
  GitBranch,
  Database,
  ExternalLink,
} from "lucide-react";
import "@fontsource-variable/inter";
import "@fontsource/ibm-plex-mono/latin-500.css";
import titleArt from "../../assets/signal-b/Kindred-MC.png";
import "./style.css";
import { BatchPicker, Deaths } from "./Signal";
import {
  type Data,
  labels,
  opening,
  fmt,
  date,
  stats,
  sum,
  total,
  priority,
  signed,
  reach,
  repo,
} from "./data";
import {
  type Props,
  Panel,
  Chart,
  Select,
  Badge,
  Link,
  Source,
  Metrics,
  InfoTip,
  colors,
} from "./ui";
import { Players, Progress, Failures, Compare } from "./analysis";
import { Monitor, Compute, Roadmap } from "./operations";
import { Research } from "./Research";
import { Goals } from "./Goals";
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
  ["Research", BookOpen],
  ["Goals", Target],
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
  const quickLinks = [
    {
      href: "#/research",
      title: "Research",
      desc: "Understand the central question and experiment evidence.",
      Icon: BookOpen,
    },
    {
      href: "#/goals",
      title: "Goals",
      desc: "Track verified progress toward open-ended autonomy.",
      Icon: Target,
    },
    {
      href: "#/evaluations",
      title: "Evaluations",
      desc: "Browse live runs, completed batches and world scores.",
      Icon: Activity,
    },
    {
      href: "#/view-mode",
      title: "View Mode",
      desc: "Spectate live runs and replay recorded 3D scenes.",
      Icon: Eye,
    },
    {
      href: "#/failure-analysis",
      title: "Failure analysis",
      desc: "Investigate recurring struggles and death causes.",
      Icon: TriangleAlert,
    },
    {
      href: "#/compare",
      title: "Compare",
      desc: "Measure whether recent changes improved outcomes.",
      Icon: GitCompareArrows,
    },
    {
      href: "#/dragon-progression",
      title: "Dragon progression",
      desc: "Follow earned survival milestones across worlds.",
      Icon: Flame,
    },
    {
      href: "#/players",
      title: "Players",
      desc: "Inspect individual timelines, events and rescues.",
      Icon: Users,
    },
  ];
  const cardTips: Record<string, string> = {
    worlds:
      "Number of starting Minecraft worlds (seeds) evaluated in the selected batch.",
    deaths:
      "Median team deaths per simulated game hour. Lower values mean better survival.",
    stuck:
      "Median minutes the team spent making no recorded progress. Lower values mean smoother play.",
    rods:
      "Share of evaluated worlds where players earned blaze rods in the Nether. Higher is better.",
  };
  const trendNotes: Record<keyof typeof titles, string> = {
    stuck: "Minutes spent making no recorded progress. Lower is better.",
    deaths: "Deaths per simulated game hour. Lower is better.",
    rods: "Percentage of worlds acquiring blaze rods. Higher is better.",
    nether: "Percentage of worlds entering the Nether. Higher is better.",
    stage: "Median survival milestone reached (0–12). Higher is better.",
    tps: "Simulation ticks processed per second (20 is real-time). Higher is faster.",
  };
  const frontier = stages.findLastIndex((k) => reach(b, k).hits > 0);
  return (
    <>
      <div className="landing-intro">
        <div className="landing-copy">
          <h2>Kindred</h2>
          <p>
            An open-source research project exploring whether an autonomous
            player can experience Minecraft the way a human would.
          </p>
        </div>
        <div className="landing-actions">
          <a className="cta-primary" href="#/research">
            Discover the research <ArrowUpRight size={15} aria-hidden="true" />
          </a>
          <a className="cta-secondary" href="#/goals">
            View project goals <ArrowRight size={15} aria-hidden="true" />
          </a>
        </div>
      </div>

      <Panel
        title="Quick access"
        description="Jump straight to research findings, tracked objectives, replays and evaluation diagnostics."
      >
        <div className="quick-grid">
          {quickLinks.map(({ href, title, desc, Icon }) => (
            <a className="quick-card" href={href} key={href}>
              <div className="quick-card-head">
                <Icon size={16} aria-hidden="true" />
                <span>{title}</span>
                <ArrowRight
                  size={14}
                  className="quick-arrow"
                  aria-hidden="true"
                />
              </div>
              <p>{desc}</p>
            </a>
          ))}
        </div>
      </Panel>

      <section className="hero">
        <div>
          <small>
            <ChartNoAxesCombined size={16} /> Batch summary <span> / </span>{" "}
            {b.name}
            <InfoTip
              label="About batch summary"
              text="A snapshot of one evaluation batch showing how Kindred performed across its generated worlds. The page opens on the newest complete batch of ten worlds or more; smaller and newer ones are under Evaluations."
            />
          </small>
          <p>
            <b>Objective</b> · {purpose(b)}
          </p>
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
        {cards.map(([title, v, Icon, k]) => {
          const d = k !== "worlds" && prev ? s[k] - prev[k] : NaN;
          return (
            <section key={k}>
              <small className="metric-label">
                <Icon size={15} />
                {title}
                <InfoTip label={"About " + title} text={cardTips[k]} />
              </small>
              <div className="flex items-center justify-between">
                <strong>{v}</strong>
                {k !== "worlds" && series.length > 1 && (
                  <Chart small values={trend(k)} color={colors[0]} />
                )}
              </div>
              <small>
                {k === "worlds" ? (
                  fmt(s.hours) + " simulated hours"
                ) : isFinite(d) ? (
                  <>
                    <Delta batch={b} base={history[1]} metric={k} /> vs{" "}
                    {prev?.name}
                  </>
                ) : (
                  "No baseline"
                )}
              </small>
            </section>
          );
        })}
      </div>
      <Deaths b={b} base={history[1]} />
      <Experiment b={b} overview />
      <div className="split">
        <Panel
          title="Evaluation trends"
          description="Track how performance moves across comparable evaluation batches over time."
          action={
            <Select
              label="Trend metric"
              value={key}
              set={(k) => set(k as typeof key)}
              items={Object.entries(titles)}
            />
          }
        >
          <p className="chart-note">
            <i /> {titles[key]} · {series.length} batches with matching seeds.{" "}
            {trendNotes[key]}
          </p>
          {series.length > 1 ? (
            <Chart values={trend(key)} />
          ) : (
            <p>More comparable batches needed.</p>
          )}
        </Panel>
        <Panel
          title="Dragon progression"
          description="Share of evaluated worlds reaching key survival milestones from early tools to the Ender Dragon."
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
                      {r.n ? r.hits + " / " + r.n : "—"} <em>{fmt(r.rate)}%</em>{" "}
                      {(i === 7 || i === 8 || i === 12) && (
                        <Delta
                          batch={b}
                          base={history[1]}
                          metric={
                            i === 7 ? "nether" : i === 8 ? "rods" : "dragon"
                          }
                        />
                      )}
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
          description="Latest recorded test batches across survival runs and experiments."
          action={
            <a href={slug(1)}>
              View all <ArrowRight size={14} />
            </a>
          }
        >
          <BatchResults
            all={all}
            rows={all.slice(0, 5)}
            choose={choose}
            compact
          />
        </Panel>
        <Panel
          title="Engineering priorities"
          description="Most frequent obstacles observed in the selected batch that hold back progress."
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
      <Panel
        title="Evaluation context"
        description="Metadata identifying which code version, merge and test snapshot produced the results above."
        action={<Source b={b} />}
      >
        <Metrics
          rows={[
            ["Latest complete earned", latest?.name],
            [
              "Selected deaths",
              fmt(sum(b.worlds.map((w) => total(w, "deaths")))),
              "Total player deaths summed across all worlds in the selected batch. Lower is better.",
            ],
            [
              "Evaluated merge",
              pr ? (
                <Link path={"pull/" + pr.id}>
                  #{pr.id} · {pr.title}
                </Link>
              ) : null,
            ],
            [
              "Evaluated commit",
              run?.buildSha?.slice(0, 8),
              "Short Git commit ID of the exact mod JAR that ran inside Minecraft.",
            ],
            ["Active probe jobs", active],
            [
              "Regressed metrics / 5",
              changes.length && changes.every(isFinite)
                ? changes.filter((x) => x > 0).length
                : "—",
              "How many of five headline metrics worsened versus the previous matched batch. Lower is better.",
            ],
            [
              "Last green CI",
              data.ci
                .find(
                  (x) => x.status === "success" && x.path.endsWith("build.yml"),
                )
                ?.sha.slice(0, 8),
              "Most recent commit that passed the full automated build and test workflow.",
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
      <Panel
        title="All complete earned evaluations"
        description="Cumulative scale of unassisted survival evaluations indexed in this dashboard."
      >
        <Metrics
          rows={[
            ["Completed batches", totals.length],
            ["Worlds evaluated", sum(totals.map((x) => x.worlds.length))],
            [
              "World-hours",
              fmt(sum(agg.map((x) => x.hours))),
              "Total in-game simulation hours across completed earned worlds (20 ticks per second).",
            ],
            [
              "Player-hours",
              fmt(sum(agg.map((x) => x.players))),
              "Simulated hours multiplied by the number of starting players in each world.",
            ],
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
  const [id, set] = useState(opening(data.batches)?.id);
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
    history = [b, ...historyFor(b, all)];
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
    probeStatus: error
      ? "Unavailable"
      : snap
        ? "Checked " + date(new Date(snap.time).toISOString())
        : "Checking…",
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
    Research,
    Goals,
  ][index];
  const pageSubtitles: Record<string, string> = {
    Evaluations:
      "Monitor active test workflows and inspect scored results from every evaluation batch.",
    Players:
      "Follow individual players inside a single world — milestones, stuck spells and recorded events.",
    "Dragon progression":
      "Track how far Kindred progresses through Minecraft's survival journey, from wooden tools to the Ender Dragon.",
    "Failure analysis":
      "Discover where players struggle and which problems occur most frequently across worlds.",
    Compare:
      "Compare two evaluation batches side by side to see whether recent changes improved outcomes.",
    Infrastructure:
      "Measure compute usage, simulation speed and runner capacity for automated Minecraft evaluations.",
    Engineering:
      "Inspect the authoritative feature checklist, recent merges and automated test history.",
    Research:
      "Explore the central research question, live project activity and evidence behind our experiments.",
    Goals:
      "Follow Kindred's progress toward independent, adaptable and open-ended play.",
  };
  const headingTitle = View === Goals ? "Project Goals" : nav[index][0];
  return (
    <>
      <aside className={open ? "open" : ""}>
        <a className="brand" href={slug(0)}>
          <img src={titleArt} alt="Kindred MC" />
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
          <img className="mobile-brand" src={titleArt} alt="Kindred MC" />
          <span>Kindred-MC</span>
          <ChevronRight size={14} />
          <span className="current-page">{nav[index][0]}</span>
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
                  ? snap.runs.length === 1
                    ? "1 active run"
                    : snap.runs.length + " active runs"
                  : "No active probes"}
          </a>
        </div>
        <article>
          <div className="heading">
            <h1>{headingTitle}</h1>
            {View !== Roadmap && View !== Spectator && View !== Goals && (
              <div className="filters">
                <Badge value={b.incomplete ? "Partial · " + b.kind : b.kind} />
                <BatchPicker b={b} all={all} choose={choose} />
              </div>
            )}
            {View === Spectator && (
              <p className="page-subtitle">
                Kindred, Sol and Echo play on a real Minecraft server. This
                simplified 3D view uses snapshots of their positions, head
                angles and nearby blocks.
              </p>
            )}
            {pageSubtitles[nav[index][0]] && (
              <p className="page-subtitle">{pageSubtitles[nav[index][0]]}</p>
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
