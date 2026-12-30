import { read } from "./io";
import { createContext, useContext, useState, useEffect } from "react";
import { Play } from "lucide-react";
export type Recording = {
  id: string;
  run: string;
  batch: string;
  attempt?: number;
  sha?: string;
  seed: string;
  profile: string;
  goal?: string;
  created: number;
  updated: number;
  first: number;
  last: number;
  budget?: number;
  players: string[];
  complete: boolean;
  dropped: number;
  omittedEvents?: number;
  gaps: number;
  bytes: number;
  source: string;
  live?: boolean;
  status?: string;
  incident?: string;
};
export const base = import.meta.env.BASE_URL + "view/";
const relay = import.meta.env.VITE_VIEW_URL?.replace(/\/+$/, "");
type State = {
  items: Recording[];
  online: boolean;
  error: boolean;
  ready: boolean;
};
export const Catalog = createContext<State>({
  items: [],
  online: false,
  error: false,
  ready: false,
});
export function useCatalog() {
  const [state, set] = useState<State>({
    items: [],
    online: !!relay,
    error: false,
    ready: false,
  });
  useEffect(() => {
    const controller = new AbortController();
    let timer: number,
      delay = 5000,
      staticItems: Recording[] = [],
      remote: Recording[] = [];
    async function load(source: string) {
      const rows = await read(
        source + "index.json",
        AbortSignal.any([controller.signal, AbortSignal.timeout(12000)]),
      );
      if (!Array.isArray(rows) || rows.length > 5000) throw Error();
      return rows
        .filter(
          (m: Recording) =>
            /^[\w-]{1,128}$/.test(m.id) &&
            typeof m.batch === "string" &&
            Array.isArray(m.players) &&
            Number.isSafeInteger(m.last),
        )
        .map((m: Recording) => ({
          ...m,
          source,
          live: source !== base && m.live,
        }));
    }
    async function refresh() {
      if (controller.signal.aborted) return;
      if (!document.hidden) {
        let error = false;
        try {
          if (relay) remote = await load(relay + "/");
          delay = 5000;
        } catch {
          error = true;
          delay = Math.min(delay * 2, 60000);
        }
        if (controller.signal.aborted) return;
        const ids = new Set(remote.map((x) => x.id));
        set({
          items: [...remote, ...staticItems.filter((m) => !ids.has(m.id))].sort(
            (a, b) => b.created - a.created,
          ),
          online: !!relay,
          error,
          ready: true,
        });
      }
      if (relay || document.hidden) timer = window.setTimeout(refresh, delay);
    }
    load(base)
      .then((items) => (staticItems = items))
      .catch(() => {})
      .finally(refresh);
    return () => {
      controller.abort();
      clearTimeout(timer);
    };
  }, []);
  return state;
}
export const url = (m: Recording, player?: string, tick?: number) =>
  "#/view-mode?" +
  new URLSearchParams({
    session: m.id,
    batch: m.batch,
    seed: m.seed,
    ...(player ? { player } : {}),
    ...(tick != null ? { tick: String(tick) } : {}),
  });
export function Watch({
  run,
  seed,
  player,
  tick,
}: {
  run?: string;
  seed?: string;
  player?: string;
  tick?: number;
}) {
  const { items, error } = useContext(Catalog);
  const m = items.find(
    (x) =>
      (run ? x.run === run : x.live) &&
      (!seed || seed === x.seed) &&
      (!player || x.players.includes(player)) &&
      x.profile !== "snapshot" &&
      x.profile !== "events" &&
      (!x.live || (!error && Date.now() - x.updated < 90000)) &&
      (tick == null || (tick >= x.first && tick <= x.last)),
  );
  if (!m) return null;
  return (
    <a className="watch" href={url(m, player, tick)}>
      <Play size={12} />
      {m.live ? "Watch live" : "Replay"}
    </a>
  );
}
