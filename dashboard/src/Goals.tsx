import { useEffect, useState } from "react";
import {
  Brain,
  ChevronDown,
  ChevronRight,
  Clock,
  Compass,
  Cpu,
  Flame,
  Hammer,
  Map,
  Shield,
  Users,
} from "lucide-react";
import { date, repo } from "./data";
import { Badge, InfoTip, Link, Panel } from "./ui";
import "./goals.css";

type Status =
  | "verified"
  | "in_progress"
  | "blocked"
  | "planned"
  | "insufficient_evidence";

type EvidenceLevel =
  | "planned"
  | "implemented"
  | "unit_tested"
  | "simulation_verified"
  | "live_minecraft_verified"
  | "repeated_runs_verified"
  | "insufficient_evidence";

type GoalFeature = {
  id: string;
  title: string;
  done: boolean;
  line: number;
  state: string;
};

type EvidenceRef = {
  label: string;
  path: string;
  kind: string;
};

type Objective = {
  id: string;
  title: string;
  description: string;
  status: Status;
  evidenceLevel: EvidenceLevel;
  trackedCount: number;
  checkedCount: number;
  completionPct: number | null;
  latestAchievement: string | null;
  challenges: string | null;
  nextMilestone: string | null;
  dataMetric: {
    stage: string;
    hits: number;
    n: number;
    rate: number | null;
    batch: string;
    date: string;
    source: string;
    batchesWithHits: number;
    batchesEvaluated: number;
  } | null;
  externalRef: {
    label: string;
    path: string;
    statusNote: string;
  } | null;
  features: GoalFeature[];
  evidence: EvidenceRef[];
};

type Category = {
  id: string;
  code: string;
  title: string;
  icon: string;
  domain: "behavioral" | "engineering";
  summary: string;
  subordinateNote: string | null;
  status: Status;
  trackedCount: number;
  checkedCount: number;
  completionPct: number | null;
  objectivesVerified: number;
  objectivesInProgress: number;
  objectivesBlocked: number;
  objectivesPlanned: number;
  objectivesInsufficient: number;
  latestAchievement: string | null;
  remainingChallenges: string | null;
  nextMilestone: string | null;
  objectives: Objective[];
};

type Counts = {
  totalObjectives: number;
  verified: number;
  inProgress: number;
  blocked: number;
  planned: number;
  insufficientEvidence: number;
  trackedFeatures: number;
  checkedFeatures: number;
  milestoneCompletionPct: number | null;
};

export type GoalsData = {
  version: number;
  generatedAt: string;
  trackerUpdatedAt: string;
  stage: string;
  calculationNote: string;
  earnedBatch: {
    id: string;
    name: string;
    date: string;
    worlds: number;
    source: string;
  } | null;
  summary: Counts;
  behavioral: Counts;
  engineering: Counts;
  categories: Category[];
};

const iconMap: Record<string, typeof Compass> = {
  compass: Compass,
  shield: Shield,
  map: Map,
  hammer: Hammer,
  users: Users,
  brain: Brain,
  clock: Clock,
  flame: Flame,
  cpu: Cpu,
};

const statusLabel: Record<Status, string> = {
  verified: "Verified",
  in_progress: "In Progress",
  blocked: "Blocked",
  planned: "Planned",
  insufficient_evidence: "Insufficient Evidence",
};

const evidenceLabel: Record<EvidenceLevel, string> = {
  planned: "Planned",
  implemented: "Implemented",
  unit_tested: "Unit tested",
  simulation_verified: "Simulation verified",
  live_minecraft_verified: "Verified in live Minecraft",
  repeated_runs_verified: "Repeatedly demonstrated",
  insufficient_evidence: "Insufficient evidence",
};

const evidenceTip: Record<EvidenceLevel, string> = {
  planned:
    "Defined in the tracker or an unmerged branch. No merged implementation exists yet.",
  implemented:
    "Code exists on main, but automated or live proof of the full capability is incomplete.",
  unit_tested:
    "Pure logic checks pass without starting Minecraft. Does not verify in-game behavior.",
  simulation_verified:
    "Tested in headless simulation or short Minecraft test fixtures. Not yet qualified across open-ended runs.",
  live_minecraft_verified:
    "Observed in at least one completed earned evaluation inside Minecraft.",
  repeated_runs_verified:
    "Demonstrated across multiple earned Minecraft worlds or independent evaluation batches.",
  insufficient_evidence:
    "Available observations are not yet strong enough to confirm this capability.",
};

const statusColors: Record<Status, string> = {
  verified: "#51f38d",
  in_progress: "#76a9ff",
  blocked: "#f9c06c",
  planned: "#adb5af",
  insufficient_evidence: "#6e7770",
};

const statusOrder: ("all" | Status)[] = [
  "all",
  "verified",
  "in_progress",
  "blocked",
  "planned",
  "insufficient_evidence",
];

function useGoals() {
  const [data, setData] = useState<GoalsData>();
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    fetch(import.meta.env.BASE_URL + "goals.json", {
      signal: AbortSignal.any([controller.signal, AbortSignal.timeout(12000)]),
    })
      .then((r) => {
        if (!r.ok) throw Error("http");
        return r.json();
      })
      .then((d: GoalsData) => {
        if (d.version !== 1 || !Array.isArray(d.categories)) throw Error("shape");
        if (!controller.signal.aborted) {
          setData(d);
          setFailed(false);
        }
      })
      .catch(() => {
        if (!controller.signal.aborted) setFailed(true);
      });
    return () => controller.abort();
  }, []);

  return { data, failed };
}

function pctText(checked: number, tracked: number, pct: number | null) {
  if (!tracked || pct === null) return "Insufficient data";
  return `${checked}/${tracked} · ${pct}%`;
}

export function Goals() {
  const { data, failed } = useGoals();
  const [statusFilter, setStatusFilter] = useState<"all" | Status>("all");
  const [categoryFilter, setCategoryFilter] = useState("all");
  const [openIds, setOpenIds] = useState<Record<string, boolean>>({
    "decision-making": true,
    progression: true,
  });

  if (failed) {
    return (
      <Panel
        title="Goals data unavailable"
        description="Project objectives are generated automatically from the canonical tracker during dashboard builds."
      >
        <p>
          Could not load <code>goals.json</code>. You can inspect the
          authoritative checklist directly in{" "}
          <Link path="blob/main/docs/feature-spec.md">docs/feature-spec.md</Link>
          .
        </p>
      </Panel>
    );
  }

  if (!data) {
    return (
      <Panel title="Loading project goals">
        <p>Reading generated tracker snapshot and evaluation evidence…</p>
      </Panel>
    );
  }

  const toggle = (id: string) =>
    setOpenIds((prev) => ({ ...prev, [id]: !prev[id] }));

  const filtered = data.categories
    .filter((c) => categoryFilter === "all" || c.id === categoryFilter)
    .map((c) => ({
      ...c,
      visibleObjectives:
        statusFilter === "all"
          ? c.objectives
          : c.objectives.filter((o) => o.status === statusFilter),
    }))
    .filter((c) => c.visibleObjectives.length > 0);

  return (
    <>
      <div className="goals-summary" role="region" aria-label="Goals summary">
        <div className="goals-stat">
          <small className="metric-label">
            Total tracked objectives
            <InfoTip
              label="About total tracked objectives"
              text="Individual research and engineering objectives mapped to the canonical checklist in docs/feature-spec.md."
            />
          </small>
          <strong>{data.summary.totalObjectives}</strong>
        </div>
        <div className="goals-stat">
          <small className="metric-label">
            Verified objectives
            <InfoTip
              label="About verified objectives"
              text="Objectives where every mapped tracker item is checked with supporting evidence on disk and no pending live-run gate."
            />
          </small>
          <strong className="good">{data.summary.verified}</strong>
        </div>
        <div className="goals-stat">
          <small className="metric-label">
            Objectives in progress
            <InfoTip
              label="About objectives in progress"
              text="Objectives with active work, partial completions or passing test fixtures that still need broader verification."
            />
          </small>
          <strong style={{ color: "#76a9ff" }}>
            {data.summary.inProgress}
          </strong>
        </div>
        <div className="goals-stat">
          <small className="metric-label">
            Blocked objectives
            <InfoTip
              label="About blocked objectives"
              text="Objectives held by reopened tracker items, disabled default policies or unresolved qualification requirements."
            />
          </small>
          <strong className="warn">{data.summary.blocked}</strong>
        </div>
        <div className="goals-stat date-stat">
          <small>Last updated</small>
          <strong>{date(data.trackerUpdatedAt)}</strong>
        </div>
      </div>

      <div className="goals-split-bar">
        <div className="goals-domain-card">
          <div className="goals-domain-head">
            <span className="metric-label">
              Behavioral research (01–08) · tracked checklist
              <InfoTip
                label="About behavioral checklist completion"
                text="Counts checked tracker items across categories 01–08 only. It measures milestone checklist completion, not human-like autonomy."
              />
            </span>
            <b>
              {pctText(
                data.behavioral.checkedFeatures,
                data.behavioral.trackedFeatures,
                data.behavioral.milestoneCompletionPct,
              )}
            </b>
          </div>
          <div className="track" aria-hidden="true">
            <div
              style={{
                width: (data.behavioral.milestoneCompletionPct ?? 0) + "%",
                background: "var(--mint)",
              }}
            />
          </div>
          <small>
            {data.behavioral.verified} verified · {data.behavioral.inProgress}{" "}
            in progress · {data.behavioral.blocked} blocked ·{" "}
            {data.behavioral.insufficientEvidence} insufficient evidence
          </small>
        </div>

        <div className="goals-domain-card">
          <div className="goals-domain-head">
            <span className="metric-label">
              Engineering foundations (09) · tracked checklist
              <InfoTip
                label="About engineering checklist completion"
                text="Kept separate from behavioral research so tooling or infrastructure progress is never mistaken for player capability."
              />
            </span>
            <b>
              {pctText(
                data.engineering.checkedFeatures,
                data.engineering.trackedFeatures,
                data.engineering.milestoneCompletionPct,
              )}
            </b>
          </div>
          <div className="track" aria-hidden="true">
            <div
              style={{
                width: (data.engineering.milestoneCompletionPct ?? 0) + "%",
                background: "#76a9ff",
              }}
            />
          </div>
          <small>
            {data.engineering.verified} verified ·{" "}
            {data.engineering.inProgress} in progress ·{" "}
            {data.engineering.planned} planned
          </small>
        </div>
      </div>

      <Panel
        title="Goal categories"
        description={
          <>
            Generated automatically from{" "}
            <Link path="blob/main/docs/feature-spec.md">
              docs/feature-spec.md
            </Link>
            . Percentages reflect checked tracker items divided by mapped items
            — never an arbitrary score for human-like autonomy.
          </>
        }
        action={
          <div className="goals-controls">
            <select
              aria-label="Filter by category"
              value={categoryFilter}
              onChange={(e) => setCategoryFilter(e.target.value)}
            >
              <option value="all">All categories ({data.categories.length})</option>
              {data.categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.code} · {c.title}
                </option>
              ))}
            </select>
          </div>
        }
      >
        <div
          className="goals-chips"
          role="group"
          aria-label="Filter objectives by status"
          style={{ marginBottom: 14 }}
        >
          {statusOrder.map((s) => (
            <button
              key={s}
              type="button"
              className="goals-chip"
              aria-pressed={statusFilter === s}
              onClick={() => setStatusFilter(s)}
            >
              {s === "all" ? "All statuses" : statusLabel[s]}
            </button>
          ))}
        </div>

        {!filtered.length && (
          <p>No objectives match the selected filters.</p>
        )}

        <div className="goals-list">
          {filtered.map((c) => {
            const Icon = iconMap[c.icon] ?? Compass;
            const expanded =
              !!openIds[c.id] ||
              statusFilter !== "all" ||
              categoryFilter !== "all";
            const fillColor = statusColors[c.status];
            return (
              <div
                key={c.id}
                className={"goal-card" + (c.subordinateNote ? " subordinate" : "")}
              >
                <button
                  type="button"
                  className="goal-card-toggle"
                  aria-expanded={expanded}
                  onClick={() => toggle(c.id)}
                >
                  <span className="goal-code">
                    <Icon size={17} aria-hidden="true" />
                    {c.code}
                  </span>
                  <div className="goal-card-body">
                    <div className="goal-card-title-row">
                      <h3>{c.title}</h3>
                      <Badge value={statusLabel[c.status]} />
                      {c.domain === "engineering" && (
                        <span className="goal-ev-level">Engineering</span>
                      )}
                    </div>
                    <p>{c.summary}</p>
                    <div className="goal-progress-row">
                      <div className="track" aria-hidden="true">
                        <div
                          style={{
                            width: (c.completionPct ?? 0) + "%",
                            background: fillColor,
                          }}
                        />
                      </div>
                      <b>
                        {c.trackedCount
                          ? `${c.checkedCount}/${c.trackedCount} checklist items (${c.completionPct}%)`
                          : "No checklist items on main"}
                      </b>
                    </div>
                    <small>
                      {c.objectivesVerified} verified ·{" "}
                      {c.objectivesInProgress} in progress ·{" "}
                      {c.objectivesBlocked} blocked · {c.objectivesPlanned}{" "}
                      planned · {c.objectivesInsufficient} insufficient evidence
                    </small>
                  </div>
                  <span className="goal-card-right" aria-hidden="true">
                    {expanded ? (
                      <ChevronDown size={18} />
                    ) : (
                      <ChevronRight size={18} />
                    )}
                  </span>
                </button>

                {c.subordinateNote && (
                  <p className="goal-subnote">{c.subordinateNote}</p>
                )}

                {expanded && (
                  <div className="goal-details">
                    <div className="goal-brief-grid">
                      <div>
                        <small>Latest verified achievement</small>
                        <p>{c.latestAchievement ?? "None verified yet."}</p>
                      </div>
                      <div>
                        <small>Remaining challenges</small>
                        <p>
                          {c.remainingChallenges ??
                            "Open tracker items remain pending qualification."}
                        </p>
                      </div>
                      <div>
                        <small>Next measurable milestone</small>
                        <p>
                          {c.nextMilestone ??
                            "All mapped tracker items checked; maintain verification."}
                        </p>
                      </div>
                    </div>

                    <div className="goal-objectives">
                      {c.visibleObjectives.map((o) => (
                        <details key={o.id} className="goal-obj">
                          <summary className="goal-obj-summary">
                            <span className="goal-obj-title">
                              <span className="goal-obj-id">{o.id}</span>
                              {o.title}
                            </span>
                            <span className="goal-obj-badges">
                              <Badge value={statusLabel[o.status]} />
                              <span className="goal-ev-level metric-label">
                                {evidenceLabel[o.evidenceLevel]}
                                <InfoTip
                                  label={
                                    "About evidence level " +
                                    evidenceLabel[o.evidenceLevel]
                                  }
                                  text={evidenceTip[o.evidenceLevel]}
                                />
                              </span>
                            </span>
                          </summary>
                          <div className="goal-obj-body">
                            <p>{o.description}</p>
                            {o.dataMetric && (
                              <div className="goal-data-chip">
                                Earned batch {o.dataMetric.batch} (
                                {o.dataMetric.date.slice(0, 10)}):{" "}
                                {o.dataMetric.hits}/{o.dataMetric.n} worlds
                                {o.dataMetric.rate !== null
                                  ? ` (${o.dataMetric.rate}%)`
                                  : ""}
                                <InfoTip
                                  label="About earned batch metric"
                                  text={`Measured across completed, unarchived earned worlds in ${o.dataMetric.batch}. Higher reach indicates further progression in that benchmark.`}
                                />
                              </div>
                            )}
                            {o.latestAchievement && (
                              <p>
                                <b>Latest achievement:</b> {o.latestAchievement}
                              </p>
                            )}
                            {o.challenges && (
                              <p>
                                <b>What is preventing progress:</b>{" "}
                                {o.challenges}
                              </p>
                            )}
                            {o.nextMilestone && (
                              <p>
                                <b>Next measurable milestone:</b>{" "}
                                {o.nextMilestone}
                              </p>
                            )}
                            {o.externalRef && (
                              <p>
                                <b>External branch:</b>{" "}
                                <Link path={o.externalRef.path}>
                                  {o.externalRef.label}
                                </Link>{" "}
                                — {o.externalRef.statusNote}
                              </p>
                            )}
                            {o.features.length > 0 && (
                              <ul className="goal-feature-list">
                                {o.features.map((f) => (
                                  <li key={f.id}>
                                    <span
                                      className={
                                        "goal-feature-mark" +
                                        (f.done ? " done" : "")
                                      }
                                    >
                                      {f.done ? "[x]" : "[ ]"}
                                    </span>
                                    <span>
                                      <a
                                        href={
                                          repo +
                                          "/blob/main/docs/feature-spec.md#L" +
                                          f.line
                                        }
                                        target="_blank"
                                        rel="noreferrer"
                                      >
                                        {f.id}
                                      </a>{" "}
                                      — {f.title}
                                      {f.state && (
                                        <small> · {f.state}</small>
                                      )}
                                    </span>
                                  </li>
                                ))}
                              </ul>
                            )}
                            {o.evidence.length > 0 && (
                              <div className="goal-evidence-links">
                                {o.evidence.map((ev) => (
                                  <Link key={ev.path} path={ev.path}>
                                    {ev.label}
                                  </Link>
                                ))}
                              </div>
                            )}
                          </div>
                        </details>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      </Panel>

      <Panel
        title="How progress and evidence are read"
        description="Implementation alone does not prove a gameplay capability. Every objective separates engineering completion from demonstrated in-game evidence."
      >
        <p>{data.calculationNote}</p>
        <div className="goals-legend">
          <div>
            <b>Planned</b> — Specified in the tracker or an unmerged branch.
          </div>
          <div>
            <b>Implemented</b> — Code is on main, without complete automated or
            live proof.
          </div>
          <div>
            <b>Unit tested</b> — Logic checks pass outside Minecraft.
          </div>
          <div>
            <b>Simulation verified</b> — Passed headless simulation or short
            Minecraft fixtures.
          </div>
          <div>
            <b>Verified in live Minecraft</b> — Observed in a completed earned
            evaluation run.
          </div>
          <div>
            <b>Repeatedly demonstrated</b> — Observed across multiple earned
            worlds or independent batches.
          </div>
        </div>
      </Panel>
    </>
  );
}
