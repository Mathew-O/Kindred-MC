import { useEffect, useState } from "react";
import type { Run, Job } from "./data";
const key = "kindred-live-v1";
type Snapshot = { time: number; runs: Run[] };
export function useLive() {
  const [snap, set] = useState<Snapshot | undefined>(() => {
    try {
      return JSON.parse(localStorage.getItem(key) || "null");
    } catch {
      return null;
    }
  });
  const [error, fail] = useState(false);
  useEffect(() => {
    let stop = false,
      timer: number,
      delay = 120000,
      busy = false,
      next = (snap?.time ?? 0) + delay;
    async function get(path: string) {
      const res = await fetch(
        "https://api.github.com/repos/Mathew-O/Kindred-MC/actions/" + path,
        { signal: AbortSignal.timeout(12000) },
      );
      if (
        res.status === 403 ||
        res.status === 429 ||
        Number(res.headers.get("x-ratelimit-remaining") ?? 60) < 5
      )
        next = Math.max(
          Date.now() + 600000,
          Number(res.headers.get("x-ratelimit-reset")) * 1000,
        );
      if (!res.ok) throw Error();
      return res.json();
    }
    async function poll() {
      if (stop || document.hidden || busy) return;
      clearTimeout(timer);
      if (Date.now() >= next) {
        busy = true;
        try {
          const raw = await get("workflows/e40-probe.yml/runs?per_page=30");
          const runs: Run[] = [];
          for (const r of raw.workflow_runs) {
            if (r.status === "completed") continue;
            const jobs: Job[] = [];
            if (runs.length < 2 && Date.now() >= next) {
              const js = await get("runs/" + r.id + "/jobs?per_page=100");
              for (const j of js.jobs)
                jobs.push({
                  seed: /^probe \((-?\d+)\)/.exec(j.name)?.[1] ?? null,
                  status: j.conclusion || j.status,
                  date: j.started_at,
                  minutes:
                    j.completed_at && j.started_at
                      ? (Date.parse(j.completed_at) -
                          Date.parse(j.started_at)) /
                        60000
                      : null,
                });
            }
            runs.push({
              id: r.id,
              name: r.name.replace(/^E-40 probe /, "").split(":")[0],
              branch: r.head_branch,
              date: r.run_started_at || r.created_at,
              status: r.status,
              sha: r.head_sha,
              jobs,
              minutes: null,
              attempt: r.run_attempt,
              path: r.path,
            });
          }
          const result = { time: Date.now(), runs };
          if (!stop) {
            set(result);
            fail(false);
            try {
              localStorage.setItem(key, JSON.stringify(result));
            } catch {}
          }
          delay = 120000 * (1 + Math.min(2, runs.length));
        } catch {
          fail(true);
          delay = Math.min(delay * 2, 3600000);
        }
        busy = false;
        next = Math.max(next, Date.now() + delay);
      }
      if (!stop)
        timer = window.setTimeout(poll, Math.max(1000, next - Date.now()));
    }
    document.addEventListener("visibilitychange", poll);
    poll();
    return () => {
      stop = true;
      clearTimeout(timer);
      document.removeEventListener("visibilitychange", poll);
    };
  }, []);
  return { snap, error };
}
