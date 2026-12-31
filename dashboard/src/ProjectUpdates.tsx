import { useEffect, useState } from "react";
import { Radio, GitCommitHorizontal, ArrowRight } from "lucide-react";
import { date, type Data, type Run } from "./data";
import { Link, Panel } from "./ui";
import { objective } from "./batches";

type Change = { title: string; path: string; date: string };
type Commit = {
  sha: string;
  commit: { message: string; committer: { date: string } };
};
type Feed = { changes: Change[]; checked: string };
let latest: Feed | undefined;
let nextCheck = 0;
const interval = 5 * 60_000;

function useChanges() {
  const [feed, setFeed] = useState(latest);
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    let timer: number;
    let request: AbortController | undefined;
    let stopped = false;
    async function refresh() {
      if (stopped || document.hidden || request) return;
      clearTimeout(timer);
      if (Date.now() >= nextCheck) {
        request = new AbortController();
        try {
          const response = await fetch(
            "https://api.github.com/repos/Mathew-O/Kindred-MC/commits?sha=main&per_page=5",
            {
              signal: AbortSignal.any([
                request.signal,
                AbortSignal.timeout(12000),
              ]),
            },
          );
          if (!response.ok) throw Error();
          const commits: Commit[] = await response.json();
          const changes = commits.map(({ sha, commit }) => ({
            title: commit.message.split("\n")[0].slice(0, 180),
            path: "commit/" + sha,
            date: date(commit.committer.date),
          }));
          if (stopped) return;
          latest = { changes, checked: date(new Date().toISOString()) };
          setFeed(latest);
          setFailed(false);
          nextCheck = Date.now() + interval;
        } catch {
          if (stopped) return;
          setFailed(true);
          nextCheck = Date.now() + 2 * interval;
        } finally {
          request = undefined;
        }
      }
      if (!stopped)
        timer = window.setTimeout(
          refresh,
          Math.max(1000, nextCheck - Date.now()),
        );
    }
    document.addEventListener("visibilitychange", refresh);
    refresh();
    return () => {
      stopped = true;
      clearTimeout(timer);
      request?.abort();
      document.removeEventListener("visibilitychange", refresh);
    };
  }, []);
  return { feed, failed };
}

export type Activity = { data: Data; live?: Run[]; probeStatus: string };
export function ProjectUpdates({
  data,
  live,
  probeStatus,
  choose,
}: Activity & { choose: (id: string) => void }) {
  const { feed, failed } = useChanges();
  const changes =
    feed?.changes ??
    (data.prs ?? [])
      .slice(0, 5)
      .map((p) => ({
        title: p.title,
        path: "pull/" + p.id,
        date: date(p.date),
      }));
  const batch = data.batches
    .filter(
      (b) =>
        b.kind === "earned" &&
        !b.archived &&
        !b.incomplete &&
        b.worlds.length &&
        b.worlds.every((w) => w.complete === true),
    )
    .sort((a, b) => b.date.localeCompare(a.date))[0];
  return (
    <div className="split research research-activity">
      <Panel
        title="Latest changes"
        description="Recent merged updates on the main branch showing active research and engineering work."
        action={<Link path="commits/main/">Full history</Link>}
      >
        <small role="status">
          {failed && "GitHub unavailable · "}
          {feed
            ? "Main branch · Checked " + feed.checked
            : "Merged changes · Snapshot " + date(data.updated)}
        </small>
        <ol>
          {changes.map((change) => (
            <li key={change.path}>
              <GitCommitHorizontal size={17} aria-hidden="true" />
              <div>
                <Link path={change.path}>{change.title}</Link>
                <small>{change.date}</small>
              </div>
            </li>
          ))}
        </ol>
        {!changes.length && <p>No changes available.</p>}
      </Panel>
      <Panel
        title="Evaluation activity"
        description="Live automated test runs currently in progress alongside the latest completed evaluation."
        action={
          <a href="#/evaluations">
            All runs <ArrowRight size={14} />
          </a>
        }
      >
        <small role="status">
          <Radio size={15} className={live?.length ? "good" : ""} />
          {probeStatus}
        </small>
        {live && !live.length && (
          <p>No active evaluations in the latest check.</p>
        )}
        {live?.slice(0, 3).map((r) => {
          const finished = r.jobs.filter(
            (j) =>
              ![
                "queued",
                "in_progress",
                "waiting",
                "pending",
                "requested",
              ].includes(j.status),
          ).length;
          return (
            <div className="research-run" key={r.id}>
              <Link path={"actions/runs/" + r.id}>
                Run #{r.id} · {r.status.replaceAll("_", " ")}
              </Link>
              <small>{date(r.date)}</small>
              {r.jobs.length > 0 && r.jobs.length < 100 && (
                <>
                  <progress
                    aria-label={"Finished jobs for run " + r.id}
                    value={finished}
                    max={r.jobs.length}
                  />
                  <small>
                    {finished} of {r.jobs.length} jobs finished
                  </small>
                </>
              )}
            </div>
          );
        })}
        {batch && (
          <div className="research-run">
            <small>Latest published earned evaluation</small>
            <h3>{objective(batch)}</h3>
            <p>
              {batch.worlds.length}{" "}
              {batch.worlds.length === 1 ? "world" : "worlds"} ·{" "}
              {date(batch.date)}
            </p>
            <button
              onClick={() => {
                choose(batch.id);
                requestAnimationFrame(() =>
                  document.getElementById("research-results")?.scrollIntoView(),
                );
              }}
            >
              View results <ArrowRight size={15} />
            </button>
          </div>
        )}
      </Panel>
    </div>
  );
}
