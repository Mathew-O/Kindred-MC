import { read } from "./io";
import { useEffect, useContext, useState, useRef } from "react";
import {
  ArrowLeft,
  PanelBottom,
  SkipBack,
  SkipForward,
  Play,
  Pause,
  RotateCcw,
  Maximize,
  Radio,
  Film,
  Eye,
  EyeOff,
} from "lucide-react";
import { date, fmt, names, type Run, type Data } from "../data";
import { Select, Table, Panel, Badge, Link } from "../ui";
import { Catalog, url, type Recording } from "./catalog";
import {
  segment,
  frameAt,
  stride,
  type Manifest,
  type Chunk,
  type Actor,
  type Incident,
} from "./stream";
import World, { accents, cameras } from "./World";
import "./view.css";

const title = (x: string) => x.replaceAll("_", " ");
const clock = (t: number) =>
  [Math.floor(t / 72000), Math.floor(t / 1200) % 60, Math.floor(t / 20) % 60]
    .map((n) => String(n).padStart(2, "0"))
    .join(":");
const when = (n: number) => date(new Date(n).toISOString());
const caption = (m: Recording) =>
  m.profile === "snapshot"
    ? "Incident snapshot"
    : m.profile === "events"
      ? "Event timeline"
      : m.live
        ? Date.now() - m.updated > 90000
          ? "Disconnected"
          : "Live source"
        : m.complete && !m.dropped && !m.gaps
          ? "Recording"
          : "Partial recording";
const label = (r: Recording) =>
  r.batch +
  " · " +
  r.seed +
  (r.incident
    ? " · " + r.players[0] + " " + r.incident + " @ " + r.first
    : " · " + r.profile);
function useStream(row: Recording | undefined, tick: number) {
  const [manifest, set] = useState<Manifest>(),
    [, show] = useState<Chunk>(),
    [error, fail] = useState(false),
    [reload, retry] = useState(0);
  const m = manifest?.id === row?.id ? manifest : undefined;
  const seq = m?.parts.findLast((p) => p[1] <= tick)?.[0];
  const cache = useRef(new Map<string, Chunk>());
  useEffect(() => {
    if (!row) return;
    const controller = new AbortController();
    const load = async () => {
      try {
        const next: Manifest = await read(
          row.source + row.id + "/manifest.json",
          AbortSignal.any([controller.signal, AbortSignal.timeout(12000)]),
        );
        if (
          next.id !== row.id ||
          next.version !== 1 ||
          !next.parts.length ||
          next.parts.length > 5001 ||
          !next.parts.every(([n]) => Number.isSafeInteger(n) && n >= 0) ||
          next.events.length > 5000
        )
          throw Error();
        if (!controller.signal.aborted) {
          set({ ...next, source: row.source });
          fail(false);
        }
      } catch {
        if (!controller.signal.aborted) fail(true);
      }
    };
    load();
    return () => controller.abort();
  }, [row?.id, row?.last, row?.source, reload]);
  useEffect(() => {
    if (seq == null || !row) return;
    const controller = new AbortController(),
      key = row.id + "-" + seq;
    const cached = cache.current.get(key);
    if (cached) show(cached);
    else
      segment(
        row,
        seq,
        AbortSignal.any([controller.signal, AbortSignal.timeout(12000)]),
      )
        .then((chunk) => {
          if (controller.signal.aborted) return;
          if (cache.current.size >= 5)
            cache.current.delete(cache.current.keys().next().value!);
          cache.current.set(key, chunk);
          show(chunk);
          fail(false);
        })
        .catch(() => {
          if (!controller.signal.aborted) fail(true);
        });
    return () => controller.abort();
  }, [row?.id, seq, reload]);
  const key = row?.id + "-" + seq;
  const chunk = cache.current.get(key);
  // Prefetch just the next independent segment. A seek cancels speculative IO.
  const next = m?.parts.find((p) => seq != null && p[0] > seq)?.[0];
  useEffect(() => {
    if (!row || !chunk || next == null) return;
    const key = row.id + "-" + next;
    if (cache.current.has(key)) return;
    const controller = new AbortController();
    segment(
      row,
      next,
      AbortSignal.any([controller.signal, AbortSignal.timeout(15000)]),
    )
      .then((data) => {
        if (!controller.signal.aborted) {
          if (cache.current.size >= 5)
            cache.current.delete(cache.current.keys().next().value!);
          cache.current.set(key, data);
        }
      })
      .catch(() => {});
    return () => controller.abort();
  }, [row?.id, next, chunk]);

  const frame = m && chunk ? frameAt(chunk, tick, m.profile) : undefined;
  const nextFrame =
    frame && chunk ? chunk.frames.find((x) => x.tick > frame.tick) : undefined;
  return {
    m,
    chunk,
    frame,
    nextFrame,
    error,
    retry: () => retry((n) => n + 1),
  };
}
function HUD({
  p,
  focus,
  select,
}: {
  p: Actor;
  focus: boolean;
  select: () => void;
}) {
  return (
    <button
      onClick={select}
      className={"actor " + (focus ? "focused" : "")}
      style={{ borderLeftColor: accents[p.name] }}
    >
      <b style={{ color: accents[p.name] }}>{p.name}</b>
      <small>{title(p.dimension)}</small>
      <div>
        ♥ {fmt(p.health)}/20 · Food {p.food} · Armor {p.armor ?? "—"}
      </div>
      <div className="hp">
        <div
          style={{
            width: Math.min(100, p.health * 5) + "%",
            background: accents[p.name],
          }}
        />
      </div>
      <small>
        {[p.x, p.y, p.z].map((x) => fmt(x, 0)).join(" / ")} ·{" "}
        {title(p.hand ?? "—")}
      </small>
    </button>
  );
}
function Theater({
  row,
  initial,
  player,
}: {
  row: Recording;
  initial: number;
  player: string;
}) {
  const { items, error: offline } = useContext(Catalog);
  const [tick, seek] = useState(initial),
    [play, run] = useState(false),
    [edge, follow] = useState(!!row.live && initial === row.last);
  const [docked, dock] = useState(false);
  const [speed, rate] = useState("1"),
    [name, focus] = useState(player),
    [mode, cam] = useState("Follow"),
    [quality, change] = useState("Automatic");
  const [target, mark] = useState(true),
    [clean, hide] = useState(false),
    [labels, tags] = useState(true),
    [trail, trace] = useState(true),
    [cut, slice] = useState(false);
  const [lead, leadTime] = useState("0"),
    [who, only] = useState("All players"),
    [kind, filter] = useState("Highlights"),
    [compare, pair] = useState("");
  const [now, setNow] = useState(Date.now);
  const box = useRef<HTMLDivElement>(null);
  const { m, chunk, frame, nextFrame, error, retry } = useStream(row, tick);
  const other = items.find((x) => x.id === compare);
  const second = useStream(other, tick);
  const snapshot = row.profile === "snapshot",
    eventsOnly = row.profile === "events";
  const p = frame?.players.find((x) => x.name === name);
  const eventList = (m?.events ?? []).filter(
    (e) =>
      (who === "All players" || e.player === who) &&
      (kind === "All events" ||
        (kind === "Highlights"
          ? !["blocked", "task_complete"].includes(e.kind)
          : e.kind === kind)),
  );
  const go = (t: number) => {
    follow(false);
    run(false);
    seek(Math.min(row.last, Math.max(row.first, Math.floor(t))));
  };
  function jump(e: Incident) {
    focus(e.player);
    go(e.tick - Number(lead) * 20);
  }
  useEffect(() => {
    const i = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(i);
  }, []);
  // Follow the newest available segment from its start rather than jumping across all its frames.
  useEffect(() => {
    if (!edge || !m) return;
    const [, first, last] = m.parts[m.parts.length - 1];
    seek(first);
    const start = performance.now();
    const id = setInterval(() => {
      const t = first + Math.floor((performance.now() - start) / 50);
      seek(Math.min(last, t));
      if (t >= last) clearInterval(id);
    }, 50);
    return () => clearInterval(id);
  }, [m?.last, edge]);
  useEffect(() => {
    if (!play || !chunk) return;
    const start = performance.now(),
      from = tick;
    const id = setInterval(() => {
      const target =
        from + Math.floor(((performance.now() - start) * Number(speed)) / 50);
      if (target >= row.last) {
        run(false);
        seek(row.last);
      } else seek(target);
    }, 32);
    return () => clearInterval(id);
  }, [play, speed, row.last, chunk]);
  useEffect(() => {
    function key(e: KeyboardEvent) {
      if (
        e.altKey ||
        e.metaKey ||
        e.ctrlKey ||
        /INPUT|TEXTAREA|SELECT/.test((e.target as HTMLElement)?.tagName)
      )
        return;
      const next: Record<string, string> = {
        f: "First person",
        t: "Follow",
        o: "Orbit",
        m: "Map",
        v: "Free",
      };
      if (next[e.key]) cam(next[e.key]);
      if (
        ["1", "2", "3"].includes(e.key) &&
        row.players.includes(names[+e.key - 1])
      )
        focus(names[+e.key - 1]);
      if (e.key === "Escape") hide(false);
    }
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, [row.players]);
  const latency = Math.max(0, (now - (frame?.time ?? row.updated)) / 1000);
  const status = error
    ? "Unavailable"
    : row.live
      ? offline || now - row.updated > 90000
        ? "Disconnected"
        : edge
          ? latency > 5
            ? "Delayed live"
            : "Live"
          : "Buffered"
      : caption(row);
  const before = eventList.findLast((x) => x.tick < tick),
    after = eventList.find((x) => x.tick > tick);
  const options = items.filter(
    (x) =>
      x.seed === row.seed &&
      x.id !== row.id &&
      !["snapshot", "events"].includes(x.profile),
  );
  function screen(state: typeof second, actor: Actor | undefined) {
    if (state.error)
      return <button onClick={state.retry}>Segment unavailable · Retry</button>;
    if (!state.chunk)
      return (
        <p>
          {state.m && tick < state.m.first
            ? "Before recording start"
            : "Loading recorded segment…"}
        </p>
      );
    if (!state.frame || !actor || (state.m && tick > state.m.last))
      return <p>No sample for {name} at this tick.</p>;
    if (!state.frame.terrain[name] || eventsOnly)
      return <p>No terrain recorded for this sample.</p>;
    return (
      <World
        actor={actor}
        frame={state.frame}
        nextFrame={state.nextFrame}
        tick={tick}
        maxStride={stride[state.m?.profile ?? ""] ?? 0}
        frames={state.chunk.frames}
        palette={state.chunk.palette}
        mode={mode}
        quality={quality}
        labels={labels && !clean}
        trail={trail && !clean}
        cut={cut}
        target={target && !clean}
      />
    );
  }
  return (
    <>
      <div ref={box} className={"theater " + (clean ? "clean" : "")}>
        <div className="tools">
          <Badge value={status} />
          <b>
            {row.batch} / {row.seed}
          </b>
          <Select
            label="Focus player"
            value={name}
            items={row.players}
            set={focus}
          />
          {!eventsOnly && (
            <>
              <Select label="Camera" value={mode} set={cam} items={cameras} />
              <Select
                label="Quality"
                set={change}
                value={quality}
                items={["Automatic", "Low", "Medium", "High"]}
              />
            </>
          )}
          {!snapshot && !clean && !eventsOnly && (
            <button
              className="dock-toggle"
              aria-label="Dock playback controls"
              title="Dock playback controls"
              aria-pressed={docked}
              onClick={() => dock(!docked)}
            >
              <PanelBottom/>
            </button>
          )}
          <button
            title="Toggle HUD"
            aria-label="Toggle HUD"
            onClick={() => hide(!clean)}
          >
            {clean ? <Eye /> : <EyeOff />}
          </button>
          <button
            title="Fullscreen"
            aria-label="Fullscreen"
            onClick={() =>
              document.fullscreenElement
                ? document.exitFullscreen()
                : box.current?.requestFullscreen()
            }
          >
            <Maximize />
          </button>
        </div>
        <div className="arena">
          <div className="lenses">
            {screen({ frame, nextFrame, chunk, m, error, retry }, p)}
            {other &&
              screen(
                second,
                second.frame?.players.find((a) => a.name === name),
              )}
            {!clean && (
              <div className="lensinfo">
                {mode} · {tick.toLocaleString()} t{" "}
                {row.live && " · " + fmt(latency) + "s feed delay"}
                {other && " · right " + other.batch}
              </div>
            )}
          </div>
          {!clean && (
            <div className="rosterView">
              {frame?.players.map((x) => (
                <HUD
                  key={x.name}
                  p={x}
                  focus={name === x.name}
                  select={() => focus(x.name)}
                />
              ))}
              <small>Scenario goal · {m?.goal ?? "—"}</small>
              {p?.intent && (
                <>
                  <small>Stage · {title(p.intent.stage)}</small>
                  <small>Task · {title(p.intent.skill)}</small>
                  <small>Stuck spells · {p.intent.stuck}</small>
                  {p.intent.target && (
                    <small>Target · {p.intent.target.join(" / ")}</small>
                  )}
                </>
              )}
              <small>
                Head · {fmt(p?.yaw)}° / {fmt(p?.pitch)}°
              </small>
              {p && (
                <small>
                  Day {Math.floor(p.day / 24000) + 1} ·{" "}
                  {p.rain ? "Rain" : "Dry"} · XP {p.xp ?? "—"}
                </small>
              )}
              <small>
                {snapshot
                  ? "Single captured scene"
                  : row.gaps + " gaps · " + row.dropped + " dropped"}
              </small>
            </div>
          )}
        </div>
        {!snapshot && !clean && (
          <div className={"transport" + (!docked && !eventsOnly ? " floating" : "")}>
            <div className="scrub">
              {eventList.slice(0, 240).map((e, i) => (
                <i
                  key={i}
                  style={{
                    left:
                      (100 * (e.tick - row.first)) /
                        Math.max(1, row.last - row.first) +
                      "%",
                    background: accents[e.player],
                  }}
                />
              ))}
              <input
                type="range"
                aria-label="Seek tick"
                min={row.first}
                max={row.last}
                value={tick}
                onChange={(e) => go(+e.target.value)}
              />
            </div>
            <div className="tools">
              <button aria-label="Restart" onClick={() => go(row.first)}>
                <RotateCcw />
              </button>
              <button
                aria-label="Previous event"
                disabled={!before}
                onClick={() => before && jump(before)}
              >
                <SkipBack />
              </button>
              <button onClick={() => go(tick - 200)}>−10s</button>
              <button
                aria-label={play ? "Pause" : "Play"}
                onClick={() => {
                  follow(false);
                  if (tick === row.last) seek(row.first);
                  run(!play);
                }}
              >
                {play ? <Pause /> : <Play />}
              </button>
              <button onClick={() => go(tick + 200)}>+10s</button>
              <button
                aria-label="Next event"
                disabled={!after}
                onClick={() => after && jump(after)}
              >
                <SkipForward />
              </button>
              <b>
                {clock(tick)} / {clock(row.last)}
              </b>
              <Select
                label="Speed"
                set={rate}
                value={speed}
                items={["0.25", "0.5", "1", "2", "4", "8", "16", "32"].map(
                  (v) => [v, v + "×"],
                )}
              />
              {row.live && (
                <button
                  onClick={() => {
                    run(false);
                    follow(true);
                  }}
                >
                  Jump to live
                </button>
              )}
            </div>
          </div>
        )}
      </div>
      <div className="tools">
        {!eventsOnly &&
          [
            ["Names", labels, tags],
            ["Trails", trail, trace],
            ["Cutaway", cut, slice],
            ["Target", target, mark],
          ].map(([key, enabled, toggle]) => (
            <button
              key={String(key)}
              aria-pressed={!!enabled}
              onClick={() => (toggle as typeof tags)(!enabled)}
            >
              {String(key)} {enabled ? "on" : "off"}
            </button>
          ))}
        {!snapshot && !eventsOnly && options.length > 0 && (
          <Select
            label="Synchronized comparison"
            value={compare}
            set={pair}
            items={["", ...options.map((x) => x.id)].map((id) => [
              id,
              id
                ? "Compare · " + label(options.find((x) => x.id === id)!)
                : "Single view",
            ])}
          />
        )}
        <a href={url(row, name, tick)}>Link to tick</a>
      </div>
      <small>
        {snapshot
          ? "Recorded incident position. Eye height approximated. No continuous playback."
          : "Sampled poses · 1× = 20 ticks/s (interpolated only across valid consecutive samples). Trails cover the current segment."}{" "}
        Observed bounds outlined in faint cyan. Mob markers show nearby entities
        (lime creepers, violet endermen/bosses, red hostiles, green passive);
        gold diamonds are drops.
      </small>
      <small>
        Drag to rotate · Scroll to zoom · 1 / 2 / 3 players · F first person · T
        follow · O orbit · M map · V free camera, click scene then WASD, Space /
        Shift · Esc releases focus.
      </small>
      <Panel
        title="Events & highlights"
        description="Notable moments such as deaths, stuck spells or completed tasks. Select Focus to jump the camera there."
        action={
          <div className="filters">
            {!snapshot && (
              <Select
                label="Before event"
                value={lead}
                set={leadTime}
                items={["0", "5", "10", "30", "60"].map((x) => [
                  x,
                  x + "s before",
                ])}
              />
            )}
            <Select
              label="Event player"
              value={who}
              set={only}
              items={["All players", ...row.players]}
            />
            <Select
              label="Event category"
              value={kind}
              set={filter}
              items={[
                "Highlights",
                "All events",
                ...new Set(m?.events.map((e) => e.kind)),
              ]}
            />
          </div>
        }
      >
        {!!m?.omittedEvents && (
          <p>
            {m.omittedEvents.toLocaleString()} events omitted from the bounded
            index. Full samples remain in the recording.
          </p>
        )}
        <Table
          heads="Tick|Player|Observation|Review"
          rows={eventList.map((e) => [
            e.tick,
            e.player,
            title(e.kind),
            <button onClick={() => jump(e)}>Focus</button>,
          ])}
        />
      </Panel>
      {p?.inventory && (
        <Panel title={name + " · inventory"}>
          <Table
            heads="Slot|Item|Count"
            rows={p.inventory.map((i) => [i.slot, title(i.type), i.count])}
          />
        </Panel>
      )}
      <small>
        {row.sha?.slice(0, 10)} · {when(row.created)} · {fmt(row.bytes / 1024)}{" "}
        KiB · {row.profile} · {row.status ?? "Session"} · {row.budget ?? "—"}{" "}
        ticks planned
      </small>
    </>
  );
}
export default function View({ live, data }: { live?: Run[]; data: Data }) {
  const { items, online, error, ready } = useContext(Catalog);
  const params = new URLSearchParams(location.hash.split("?")[1]);
  const sid = params.get("session"),
    batch = params.get("batch"),
    seed = params.get("seed");
  const selected = items.find((x) =>
    sid
      ? x.id === sid
      : batch &&
        x.batch === batch &&
        x.seed === seed &&
        x.profile !== "snapshot",
  );
  const [tab, set] = useState("Live"),
    [query, search] = useState("");
  const active = items.filter(
    (m) => !error && m.live && Date.now() - m.updated < 90000,
  );
  const hits = items.filter(
    (m) =>
      !active.includes(m) &&
      [label(m), ...m.players, m.sha, when(m.created), m.profile, m.status]
        .join(" ")
        .toLowerCase()
        .includes(query.toLowerCase()),
  );
  if (selected) {
    const start = params.get("tick")
      ? Number(params.get("tick"))
      : selected.live
        ? selected.last
        : selected.first;
    const player = params.get("player") ?? "";
    return (
      <>
        <div className="tools">
          <a href="#/view-mode">
            <ArrowLeft size={16} /> Library
          </a>
          <Select
            label="World"
            value={selected.id}
            set={(v) => (location.hash = url(items.find((x) => x.id === v)!))}
            items={items.map((x) => [x.id, label(x)])}
          />
          {/^\d{8,}$/.test(selected.run) && (
            <Link path={"actions/runs/" + selected.run}>Source run</Link>
          )}
        </div>
        <Theater
          key={location.hash}
          row={selected}
          initial={
            Number.isSafeInteger(start)
              ? Math.max(selected.first, Math.min(start, selected.last))
              : selected.first
          }
          player={
            selected.players.includes(player) ? player : selected.players[0]
          }
        />
      </>
    );
  }
  return (
    <>
      <div className="tools">
        <button aria-pressed={tab === "Live"} onClick={() => set("Live")}>
          <Radio /> Live · {active.length}
        </button>
        <button
          aria-pressed={tab === "Recordings"}
          onClick={() => set("Recordings")}
        >
          <Film /> Recordings · {items.length - active.length}
        </button>
      </div>
      {(sid || batch) && ready && (
        <p>Requested recording unavailable or expired.</p>
      )}
      {tab === "Live" && (
        <Panel
        title="Live spectator"
        description="Active evaluations streaming telemetry right now. Watching requires a configured live relay."
        action={
          <Badge
            value={
              !online
                ? "Relay not configured"
                : error
                  ? "Disconnected"
                  : "Relay online"
            }
          />
        }
      >
          {active.map((x) => (
            <div className="priority" key={x.id}>
              <a href={url(x)}>{label(x)}</a>
              <span>
                {x.last} / {x.budget} t ·{" "}
                {Math.round((Date.now() - x.updated) / 1000)}s behind
              </span>
            </div>
          ))}
          {live?.map((r) => (
            <div key={r.id}>
              <h3>
                <Link path={"actions/runs/" + r.id}>{r.name}</Link>
                {r.status} · {r.branch} · {r.sha.slice(0, 8)} dispatch ·{" "}
                {fmt((Date.now() - Date.parse(r.date)) / 60000)} min
              </h3>
              <Table
                heads="Seed|Job|Spectator"
                rows={r.jobs
                  .filter((j) => j.seed)
                  .map((j) => {
                    const rec = active.find(
                      (x) => x.run === String(r.id) && x.seed === j.seed,
                    );
                    return [
                      j.seed,
                      j.status,
                      rec ? (
                        <a href={url(rec)}>Watch</a>
                      ) : (
                        "Telemetry unavailable"
                      ),
                    ];
                  })}
              />
            </div>
          ))}
          {!active.length && (
            <p>
              {!live
                ? "Workflow status unavailable."
                : live.length
                  ? "Waiting for telemetry."
                  : "No active probes reported."}{" "}
              Browse retained recordings and incident snapshots below.
            </p>
          )}
        </Panel>
      )}
      <Panel
        title="Recording library"
        description="Completed evaluation replays and single-scene incident snapshots you can open and inspect."
        action={
          <input
            type="search"
            placeholder="Batch, seed, player or date"
            aria-label="Find recording"
            value={query}
            onChange={(e) => search(e.target.value)}
          />
        }
      >
        <Table
          heads="Batch|Seed|Evidence|Players|Tick range|Captured|View"
          rows={hits.map((m) => [
            m.batch,
            m.seed,
            caption(m) + (m.incident ? " · " + m.incident : ""),
            m.players.join(", "),
            m.profile === "snapshot" ? m.first : m.first + " – " + m.last,
            when(m.created),
            <a href={url(m)}>
              {m.profile === "snapshot" ? "Inspect" : "Open"} →
            </a>,
          ])}
        />
      </Panel>
      <Panel
        title="Historical coverage"
        description="Which past evaluation batches include replayable scenes, incident snapshots or event logs."
      >
        <Table
          heads="Batch|Scored worlds|Available evidence"
          rows={data.batches
            .filter((b) => b.name.includes(query))
            .map((b) => [
              b.name,
              b.worlds.length,
              [
                ...new Set(items.filter((x) => x.run === b.id).map(caption)),
              ].join(", ") ||
                (b.worlds.some((w) =>
                  Object.values(w.players).some((p) => p.events?.length),
                )
                  ? "Event timeline only"
                  : "No visualization"),
            ])}
        />
      </Panel>
    </>
  );
}
