import { ArrowRight } from "lucide-react";
import { date, fmt, reach, signed } from "./data";
import { objective } from "./batches";
import { Link, Panel, Source, InfoTip, type Props } from "./ui";
import { ProjectUpdates, type Activity } from "./ProjectUpdates";
import "./research.css";

const milestones = [
  ["Wooden tools", "wooden_tool"],
  ["Stone tools", "stone_tools"],
  ["Iron ingot", "iron_ingot"],
  ["Iron pickaxe", "iron_pickaxe"],
  ["Portal lit", "portal_lit"],
  ["Nether entered", "nether_entered"],
  ["Blaze rods", "blaze_rods"],
  ["Dragon defeated", "dragon"],
];

export function Research({
  b,
  data,
  history,
  choose,
  live,
  probeStatus,
}: Props & Activity) {
  const prior = history[1];
  const paired = prior && data.reports[prior.id + "-" + b.id]?.stuckMinutes;
  const eligible =
    b.kind === "earned" &&
    !b.archived &&
    !b.incomplete &&
    b.worlds.length > 0 &&
    b.worlds.every(
      (w) =>
        w.complete === true && w.ticksRun > 0 && Object.keys(w.players).length,
    );
  // Fix one identity across worlds, independent of outcomes or roster order.
  const player = [
    ...new Set(b.worlds.flatMap((w) => Object.keys(w.players))),
  ].sort()[0];
  const entry = reach(b, "nether_entered", player);
  return (
    <>
      <div className="hero research-intro">
        <small>Open-ended play · Minecraft Java Edition</small>
        <h2>
          Can an autonomous player experience Minecraft the way a human would?
        </h2>
        <p>
          Kindred explores what it takes to create a player capable of
          independently setting goals, adapting to unfamiliar situations,
          developing strategies, and interacting meaningfully with others.
          From building a home to exploring distant landscapes, the research
          investigates how autonomy, creativity, and decision-making can emerge
          within an open-ended world.
        </p>
      </div>
      <ProjectUpdates
        data={data}
        live={live}
        probeStatus={probeStatus}
        choose={choose}
      />
      <div className="split research" id="research-results">
        <Panel
          title="Individual milestones"
          description="Share of evaluated worlds where one tracked player earned each survival step. Higher is better."
          action={<Source b={b} />}
        >
          <small>
            {date(b.date)} · {objective(b)}
          </small>
          <p>
            <b>Ender Dragon benchmark</b> · Can a player start with an empty
            inventory and defeat the Ender Dragon? The milestones below track
            progress toward that goal. They tell us little about how the player
            chooses goals, builds creatively, or cooperates with others.
          </p>
          {!eligible ? (
            <p>
              This chart requires a complete, unarchived evaluation where
              players earned their progress. Choose another batch to see
              results.
            </p>
          ) : !entry.n ? (
            <p>Individual milestone records are unavailable for this batch.</p>
          ) : (
            <>
              <p>
                <b>
                  Nether entry was recorded in {entry.hits} of {entry.n}{" "}
                  evaluated {entry.n === 1 ? "world" : "worlds"}.
                </b>{" "}
                {entry.n < b.worlds.length && (
                  <>
                    Worlds excluded for missing player timing records:{" "}
                    {b.worlds.length - entry.n} of {b.worlds.length}.
                  </>
                )}
              </p>
              {milestones.map(([label, key]) => {
                const { hits, n, rate } = reach(b, key, player);
                return (
                  <div className="research-row" key={key}>
                    <span>{label}</span>
                    <div className="track" aria-hidden="true">
                      <div
                        style={{ width: rate + "%", background: "var(--mint)" }}
                      />
                    </div>
                    <b>
                      {hits}/{n} · {fmt(rate)}%
                    </b>
                  </div>
                );
              })}
              <p>
                We follow one player across worlds using the first identifier in
                alphabetical order for this batch. Only that player’s recorded
                milestones count. Teammates may have helped.
              </p>
            </>
          )}
          <a href="#/dragon-progression">
            Explore progression <ArrowRight size={15} />
          </a>
        </Panel>
        <Panel
          title={
            <span className="metric-label">
              Team context · Time stuck
              <InfoTip
                label="About bootstrap interval"
                text="A 95% bootstrap interval shows the plausible range of change across resampled matched worlds. If it crosses zero, the change may be noise."
              />
            </span>
          }
          description="Paired change in minutes spent making no recorded progress on identical seeds. Negative values are better."
        >
          {eligible && paired && paired.n > 0 && prior ? (
            <>
              <small>
                Compared with <Source b={prior} />
              </small>
              <strong className="research-delta">
                {signed(paired.median)} min
              </strong>
              <p>
                Median change in team stuck time across {paired.n} matched
                worlds. Negative values mean less time stuck.
              </p>
              <p>
                95% bootstrap interval from {fmt(paired.lo, 2)} to{" "}
                {fmt(paired.hi, 2)} minutes.{" "}
                {paired.lo <= 0 &&
                  paired.hi >= 0 &&
                  "This range includes no change."}
              </p>
              <small>
                {paired.helped} improved · {paired.same} unchanged ·{" "}
                {paired.hurt} worsened
              </small>
            </>
          ) : (
            <p>
              No paired result is available for this selection. We compare
              completed runs on the same world seeds, with matching scenarios
              and time budgets.
            </p>
          )}
          <p>
            Matching worlds reduces differences in terrain. Other changes
            between builds can still affect the outcome.
          </p>
          <a href="#/compare">
            Compare evaluations <ArrowRight size={15} />
          </a>
        </Panel>
      </div>
      <Panel
        title="Kindred-50"
        description="A planned test of how population affects server speed and individual behavior."
        action={<Link path="blob/main/docs/research.md#kindred-50">Protocol</Link>}
      >
        <small>Research goal · E-74</small>
        <h3>Can 50 independent players share one server for 24 hours?</h3>
        <p>
          We’ll compare players living together with players exploring separate
          regions. The target is 20 ticks per second without sacrificing each
          player’s ability to notice danger, make decisions and recover.
        </p>
      </Panel>
      <Panel
        title="Experiment notebook"
        description="A documented trial showing both improvements and trade-offs — including experiments we chose to revert."
        cls="research-case"
        action={
          <Link path="blob/3e73303b297083c809dbab75a10a2edb64dbbcb6/docs/rust-acceleration/HANDOFF.md">
            Original report
          </Link>
        }
      >
        <small>Historical simulator experiment · Reverted</small>
        <h3>
          Would automatic swimming make survival predictions more accurate?
        </h3>
        <div className="equal">
          <p>
            When a simulated player had fewer than 150 air ticks left, the trial
            made the player swim upward. This corrected{" "}
            <b>16 predicted deaths</b> where the player had survived in
            Minecraft.
          </p>
          <p>
            It also introduced <b>4 incorrect survival predictions</b>. Players
            with open air overhead sometimes drowned in Minecraft. The team
            reverted the rule and identified escape decisions as the next
            question to investigate.
          </p>
        </div>
      </Panel>
      <div className="equal research">
        <Panel
          title="How to read the evidence"
          description="Key distinctions that separate earned in-game play from controlled tests and simulations."
        >
          <p>
            <b>Earned runs</b> test what players accomplish from an unaided
            start. Staged tests isolate specific skills. The chart above
            excludes staged starts.
          </p>
          <p>
            <b>Replay agreement</b> measures whether Rust reproduces a Java
            simulation. Both can make the same mistake. Survival predictions
            need a separate comparison with outcomes in Minecraft.
          </p>
          <a href="#/failure-analysis">
            Inspect recorded failures <ArrowRight size={15} />
          </a>
        </Panel>
        <Panel
          title="Methods and data"
          description="Downloadable source data and methodology links for reproducing these research views."
        >
          <small>Dashboard snapshot · {date(data.updated)}</small>
          <p>
            Use the batch link above for the selected source. The public dataset
            refreshes over time. Save a copy with the batch ID and scenario to
            reproduce this view.
          </p>
          <p>
            Batch {b.id} · {objective(b)}
          </p>
          <div className="research-links">
            <a
              download="kindred-evaluations.json"
              href={import.meta.env.BASE_URL + "data.json"}
            >
              Download JSON
            </a>
            <Link path="blob/main/docs/validation.md">Validation</Link>
            <Link path="blob/main/docs/player-architecture.md">
              Architecture
            </Link>
            <Link path="blob/main/tools/eval/compare.py">Comparison code</Link>
          </div>
        </Panel>
      </div>
    </>
  );
}
