import { read } from "./io";
import { type Recording } from "./catalog";
export type Point = { x: number; y: number; z: number };
export type Actor = Point & {
  name: string;
  dimension: string;
  eye?: number;
  yaw: number;
  pitch: number;
  health: number;
  armor?: number;
  xp?: number;
  food: number;
  day: number;
  rain: boolean;
  inventory?: { type: string; slot: number; count: number }[];
  nearby?: (Point & { type: string })[];
  intent?: { skill: string; stage: string; stuck: number; target?: number[] };
  hand?: string;
};
export type Incident = { kind: string; player: string; tick: number };
export type Volume = Point & {
  dimension: string;
  size: number;
  cells: number[];
};
export type Frame = {
  tick: number;
  players: Actor[];
  terrain: Record<string, Volume>;
  events: Incident[];
  dropped: number;
  time: number;
};
export type Manifest = Recording & {
  parts: [number, number, number][];
  events: Incident[];
  version: number;
};
export type Chunk = {
  sequence: number;
  version: number;
  palette: string[];
  frames: Frame[];
};
export const stride: Record<string, number> = {
  light: 10,
  standard: 5,
  diagnostic: 2,
  events: 20,
  snapshot: 0,
};
export function parseChunk(s: Chunk, seq: number) {
  if (
    s.version !== 1 ||
    s.sequence !== seq ||
    !s.frames.length ||
    s.frames.length > 101 ||
    s.palette.length > 2048
  )
    throw Error("Invalid segment");
  let volumes: Record<string, Volume> = {},
    last = -1;
  for (const f of s.frames) {
    if (
      !Number.isSafeInteger(f.tick) ||
      f.tick <= last ||
      f.players.length > 3 ||
      !f.players.every(
        (p) =>
          ["Kindred", "Sol", "Echo"].includes(p.name) &&
          [p.x, p.y, p.z, p.yaw, p.pitch].every(
            (v) => Number.isFinite(v) && Math.abs(v) < 1e9,
          ) &&
          (p.nearby?.length ?? 0) <= 32,
      )
    )
      throw Error("Invalid frame");
    last = f.tick;
    if (Object.keys(f.terrain).length) {
      volumes = { ...volumes };
      for (const [name, v] of Object.entries(f.terrain)) {
        if (!f.players.some((p) => p.name === name))
          throw Error("Unknown player");
        if (Array.isArray(v)) {
          const prev = volumes[name];
          if (!prev || v.length % 2 || v.length > 2 * prev.cells.length)
            throw Error("Invalid delta");
          const cells = prev.cells.slice();
          for (let i = 0; i < v.length; i += 2) {
            if (!Number.isInteger(v[i]) || v[i] < 0 || v[i] >= cells.length)
              throw Error("Invalid cell");
            cells[v[i]] = v[i + 1];
          }
          volumes[name] = { ...prev, cells };
        } else {
          if (
            !Number.isInteger(v.size) ||
            v.size < 1 ||
            v.size > 33 ||
            v.cells.length !== v.size ** 3
          )
            throw Error("Invalid volume");
          volumes[name] = v;
        }
      }
    }
    f.terrain = volumes;
  }
  return s;
}
export async function segment(m: Recording, seq: number, signal: AbortSignal) {
  const data = await read(
    m.source + m.id + "/" + seq + ".json.gz",
    signal,
    true,
  );
  return parseChunk(data, seq);
}
export function frameAt(c: Chunk, tick: number, profile: string) {
  const frame = c.frames.findLast((x) => x.tick <= tick);
  return frame && tick - frame.tick <= stride[profile] ? frame : undefined;
}
