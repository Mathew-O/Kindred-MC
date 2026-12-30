import { useEffect, useRef, useState } from "react";
import * as T from "three";
import type { Actor, Frame, Point, Volume } from "./stream";

export const accents: Record<string, string> = {
  Kindred: "#41ecb2",
  Sol: "#ffc459",
  Echo: "#6abaff",
};
export const cameras = [
  "Follow",
  "First person",
  "Orbit",
  "Free",
  "Team",
  "Map",
];
type Props = {
  frame: Frame;
  palette: string[];
  actor: Actor;
  mode: string;
  quality: string;
  labels: boolean;
  trail: boolean;
  frames: Frame[];
  cut: boolean;
  target: boolean;
};
const point = (p: Point) => new T.Vector3(p.x, p.y, p.z);
const color = (name: string) => {
  for (const [re, c] of swatches) if (re.test(name)) return c;
  return "#88939c";
};
const swatches: [RegExp, string][] = [
  [/lava|magma|fire/, "#ff7830"],
  [/water|ice/, "#398ad1"],
  [/snow|quartz|birch/, "#e0ede9"],
  [/sand|end_stone/, "#e3c78e"],
  [/diamond/, "#40ddda"],
  [/gold/, "#f6c05d"],
  [/iron/, "#be9783"],
  [/coal|blackstone/, "#384252"],
  [/portal|amethyst/, "#aa52e0"],
  [/obsidian/, "#342b49"],
  [/nether|crimson/, "#99483e"],
  [/deepslate|basalt|gravel/, "#56606e"],
  [/log|stem/, "#694833"],
  [/wood|planks|chest|crafting/, "#c58950"],
  [/leaves|vine/, "#3b8048"],
  [/grass|moss|fern/, "#78aa4c"],
  [/dirt|mud|root/, "#915e3a"],
  [/clay|stone/, "#8b9096"],
];
const flower =
  /^(?:short_grass|tall_grass|fern|dandelion|poppy|wheat|torch|azure_bluet|seagrass|.*sapling)$/;
function build(
  volume: Volume,
  palette: string[],
  top: number,
  range: number,
  covered: Volume[],
) {
  const { size: n, cells, x, y, z } = volume;
  // Original pixel grain, generated locally. No client texture assets.
  const pixels = new Uint8Array(16 * 16 * 4);
  for (let i = 0; i < 256; i++) {
    const c =
      218 + Math.floor(37 * (0.5 + 0.5 * Math.sin(i * 3.851 + i * i * 0.63)));
    pixels.set([c, c, c, 255], 4 * i);
  }
  const grain = new T.DataTexture(pixels, 16, 16);
  grain.needsUpdate = true;
  const cubes = new T.InstancedMesh(
    new T.BoxGeometry(),
    new T.MeshLambertMaterial({ map: grain }),
    cells.length,
  );
  const matrix = new T.Matrix4();
  let count = 0;
  for (let i = 0; i < cells.length; i++) {
    const id = cells[i],
      a = i % n,
      b = Math.floor(i / n) % n,
      h = Math.floor(i / n / n);
    if (
      id < 2 ||
      !palette[id] ||
      y + h > top ||
      Math.abs(a - n / 2) > range ||
      Math.abs(b - n / 2) > range
    )
      continue;
    if (
      a &&
      b &&
      h &&
      a < n - 1 &&
      b < n - 1 &&
      h < n - 1 &&
      y + h + 1 <= top &&
      [1, -1, n, -n, n * n, -n * n].every((k) => cells[i + k] > 1)
    )
      continue;
    // Each player observes a local box. Do not render intersecting faces twice.
    if (
      covered.some((v) => {
        const dx = x + a - v.x,
          dy = y + h - v.y,
          dz = z + b - v.z,
          m = v.size;
        return (
          dx >= 0 &&
          dx < m &&
          dy >= 0 &&
          dy < m &&
          dz >= 0 &&
          dz < m &&
          Math.abs(dx - m / 2) <= range &&
          Math.abs(dz - m / 2) <= range &&
          v.cells[dx + m * (dz + m * dy)] !== 0
        );
      })
    )
      continue;
    const type = palette[id],
      thin = flower.test(type);
    matrix.makeScale(thin ? 0.17 : 1, thin ? 0.54 : 1, thin ? 0.17 : 1);
    matrix.setPosition(x + a + 0.5, y + h + (thin ? 0.27 : 0.5), z + b + 0.5);
    cubes.setMatrixAt(count, matrix);
    const shade =
      0.87 +
      (0.15 *
        ((Math.imul(a + x, 317) + Math.imul(b + z, 103) + Math.imul(h + y, 7)) &
          15)) /
        15;
    cubes.setColorAt(count++, new T.Color(color(type)).multiplyScalar(shade));
  }
  cubes.count = count;
  return cubes;
}
function dispose(root: T.Object3D) {
  root.traverse((obj) => {
    if (
      obj instanceof T.Mesh ||
      obj instanceof T.Line ||
      obj instanceof T.LineSegments
    ) {
      obj.geometry.dispose();
      obj.material.map?.dispose();
      obj.material.dispose();
      if (obj instanceof T.InstancedMesh) obj.dispose();
    }
  });
  root.removeFromParent();
}
function model(name: string) {
  const root = new T.Group();
  function part(
    w: number,
    h: number,
    d: number,
    x: number,
    y: number,
    z: number,
    col: string,
  ) {
    const mesh = new T.Mesh(
      new T.BoxGeometry(w, h, d),
      new T.MeshLambertMaterial({ color: col }),
    );
    mesh.position.set(x, y, z);
    root.add(mesh);
  }
  const c = accents[name];
  part(0.49, 0.48, 0.49, 0, 1.57, 0, "#243444");
  part(0.5, 0.1, 0.51, 0, 1.68, 0, c);
  part(0.46, 0.63, 0.31, 0, 1, 0, c);
  for (const sign of [-1, 1]) {
    part(0.09, 0.075, 0.04, sign * 0.105, 1.55, 0.25, "#e2fffe");
    part(0.19, 0.67, 0.25, sign * 0.345, 0.98, 0, "#283748");
    part(0.205, 0.17, 0.26, sign * 0.345, 0.72, 0, c);
    part(0.21, 0.68, 0.24, sign * 0.125, 0.34, 0, "#263342");
  }
  return root;
}
function start(el: HTMLDivElement, props: () => Props) {
  const renderer = new T.WebGLRenderer({ antialias: true, alpha: false });
  el.append(renderer.domElement);
  const scene = new T.Scene(),
    cam = new T.PerspectiveCamera(68, 1, 0.045, 130),
    map = new T.OrthographicCamera(-10, 10, 10, -10, 0.02, 120);
  const sun = new T.DirectionalLight(0xfff4d3, 2);
  sun.position.set(-10, 24, 9);
  scene.add(sun, new T.HemisphereLight(0xe0f3ff, 0xe2c0b8, 1.75));
  const people = new Map<string, { model: T.Group; label: HTMLSpanElement }>();
  for (const name in accents) {
    const m = model(name),
      label = document.createElement("span");
    label.className = "nametag";
    label.textContent = name;
    label.style.color = accents[name];
    el.append(label);
    people.set(name, { model: m, label });
    scene.add(m);
  }
  let dirty = true,
    yaw = 0.6,
    pitch = 0.4,
    distance = 5,
    size = 9,
    drag = false,
    lastX = 0,
    lastY = 0,
    lastFrame: Frame | undefined,
    setting = "",
    lastMode = "",
    lastVolume: Volume | undefined,
    lastT = 0,
    raf = 0;
  const keys = new Set<string>();
  const events = new AbortController(),
    o = { signal: events.signal };
  const canvas = renderer.domElement;
  canvas.addEventListener(
    "pointerdown",
    (e) => {
      drag = true;
      lastX = e.clientX;
      lastY = e.clientY;
      canvas.setPointerCapture(e.pointerId);
      canvas.focus();
    },
    o,
  );
  canvas.tabIndex = 0;
  canvas.setAttribute(
    "aria-label",
    "3D spectator. Drag to orbit, scroll to zoom.",
  );
  canvas.addEventListener(
    "pointermove",
    (e) => {
      if (drag) {
        dirty = true;
        yaw -= (e.clientX - lastX) * 0.009;
        pitch = T.MathUtils.clamp(
          pitch + (e.clientY - lastY) * 0.007,
          -1.47,
          1.47,
        );
        lastX = e.clientX;
        lastY = e.clientY;
      }
    },
    o,
  );
  for (const event of ["pointerup", "pointercancel", "lostpointercapture"])
    canvas.addEventListener(event, () => (drag = false), o);
  canvas.addEventListener(
    "wheel",
    (e) => {
      e.preventDefault();
      dirty = true;
      const k = Math.exp(Math.sign(e.deltaY) * 0.14);
      distance = T.MathUtils.clamp(distance * k, 1, 28);
      size = T.MathUtils.clamp(size * k, 3, 38);
    },
    { ...o, passive: false },
  );
  canvas.addEventListener(
    "keydown",
    (e) => {
      if (e.key === "Escape") canvas.blur();
      else if (
        [
          "KeyW",
          "KeyS",
          "KeyD",
          "KeyA",
          "Space",
          "ShiftLeft",
          "ShiftRight",
        ].includes(e.code)
      ) {
        e.preventDefault();
        keys.add(e.code);
      }
    },
    o,
  );
  canvas.addEventListener("keyup", (e) => keys.delete(e.code), o);
  canvas.addEventListener("blur", () => keys.clear(), o);
  const resize = new ResizeObserver(() => {
    dirty = true;
    cam.aspect = el.clientWidth / Math.max(1, el.clientHeight);
    cam.updateProjectionMatrix();
    renderer.setSize(el.clientWidth, el.clientHeight);
  });
  resize.observe(el);
  let terrain: T.Object3D | undefined,
    markers = new T.Group();
  scene.add(markers);
  function draw(now: number) {
    raf = requestAnimationFrame(draw);
    if (document.hidden || !el.clientWidth) return;
    const {
      frame,
      palette,
      actor,
      mode,
      quality,
      labels,
      trail,
      frames,
      cut,
      target,
    } = props();
    const dt = Math.min(0.12, (now - lastT) / 1000);
    const view = mode === "Map" ? map : cam;
    const focus = point(actor).add(new T.Vector3(0, 1.35, 0));
    const volume = frame.terrain[actor.name];
    const top = cut || mode === "Map" ? Math.floor(actor.y) + 1 : Infinity;
    const tag = [
      actor.name,
      actor.dimension,
      mode,
      quality,
      labels,
      trail,
      top,
      target,
    ].join(":");
    if (!dirty && setting === tag && lastFrame === frame && !keys.size) return;
    dirty = false;
    if (
      setting !== tag ||
      lastVolume !== volume ||
      frame.terrain !== lastFrame?.terrain
    ) {
      if (terrain) dispose(terrain);
      terrain = new T.Group();
      const included = volume ? [volume] : [];
      for (const v of Object.values(frame.terrain)) {
        if (
          v !== volume &&
          v.dimension === actor.dimension &&
          quality !== "Low"
        )
          included.push(v);
      }
      const covered: Volume[] = [];
      for (const v of included) {
        if (v.dimension !== actor.dimension) continue;
        terrain.add(
          build(
            v,
            palette,
            top,
            quality === "Low" ? 6 : quality === "Medium" ? 10 : 24,
            covered,
          ),
        );
        covered.push(v);
      }
      scene.add(terrain);
      lastVolume = volume;
      renderer.setPixelRatio(
        Math.min(
          devicePixelRatio,
          quality === "High" ? 2 : quality === "Low" ? 0.75 : 1.3,
        ),
      );
      const sky =
        actor.dimension === "the_nether"
          ? "#492531"
          : actor.dimension === "the_end"
            ? "#28243d"
            : actor.day % 24000 > 13000
              ? "#192640"
              : actor.rain
                ? "#7c949e"
                : "#98cce0";
      scene.background = new T.Color(sky);
      scene.fog = new T.Fog(sky, 15, 48);
    }
    if (setting !== tag || lastFrame !== frame) {
      dispose(markers);
      markers = new T.Group();
      scene.add(markers);
      for (const p of frame.players) {
        const person = people.get(p.name)!;
        person.model.position.copy(point(p));
        person.model.rotation.y = -T.MathUtils.degToRad(p.yaw);
        if (trail) {
          const pts = frames
            .filter((f) => f.tick <= frame.tick && f.dropped === frame.dropped)
            .map((f) =>
              f.players.find(
                (a) => a.name === p.name && a.dimension === actor.dimension,
              ),
            )
            .filter((x): x is Actor => !!x)
            .map((x) => point(x).add(new T.Vector3(0, 0.12, 0)));
          if (pts.length > 1)
            markers.add(
              new T.Line(
                new T.BufferGeometry().setFromPoints(pts),
                new T.LineBasicMaterial({ color: accents[p.name] }),
              ),
            );
        }
      }
      if (target && actor.intent?.target) {
        const marker = new T.LineSegments(
          new T.EdgesGeometry(new T.BoxGeometry(1.02, 1.02, 1.02)),
          new T.LineBasicMaterial({ color: 0xffcc50, depthTest: false }),
        );
        const [x, y, z] = actor.intent.target;
        marker.position.set(x + 0.5, y + 0.5, z + 0.5);
        marker.renderOrder = 3;
        markers.add(marker);
      }
      for (const e of actor.nearby ?? []) {
        const item = e.type === "item",
          h = item ? 0.24 : 1;
        const marker = new T.Mesh(
          new T.OctahedronGeometry(h * 0.43),
          new T.MeshLambertMaterial({ color: item ? 0xffd371 : 0xff8184 }),
        );
        marker.position.copy(point(e));
        marker.position.y += h * 0.5;
        markers.add(marker);
      }
    }
    if (lastMode !== mode) {
      yaw = 0;
      pitch = 0.49;
      lastMode = mode;
      cam.position.copy(focus);
      keys.clear();
    }
    lastFrame = frame;
    setting = tag;
    const heading = -T.MathUtils.degToRad(actor.yaw);
    if (mode === "Map") {
      map.top = size;
      map.bottom = -size;
      map.left = -size * cam.aspect;
      map.right = -map.left;
      map.updateProjectionMatrix();
      map.position.copy(focus);
      map.position.y += 45;
      map.up.set(0, 0, -1);
      map.lookAt(focus);
    } else if (mode === "First person") {
      cam.position.copy(focus);
      cam.position.y = actor.eye ?? actor.y + 1.62;
      cam.rotation.set(
        -T.MathUtils.degToRad(actor.pitch),
        Math.PI + heading,
        0,
        "YXZ",
      );
    } else if (mode === "Free") {
      cam.rotation.set(-pitch, yaw, 0, "YXZ");
      const speed = dt * distance * 1.6;
      cam.translateZ((+keys.has("KeyS") - +keys.has("KeyW")) * speed);
      cam.translateX((+keys.has("KeyD") - +keys.has("KeyA")) * speed);
      cam.position.y +=
        (+keys.has("Space") -
          +(keys.has("ShiftLeft") || keys.has("ShiftRight"))) *
        speed;
    } else {
      let reach = distance;
      if (mode === "Team") {
        const box = new T.Box3().setFromPoints(
          frame.players
            .filter((p) => p.dimension === actor.dimension)
            .map(point),
        );
        box.getCenter(focus);
        focus.y += 1;
        reach = Math.min(
          38,
          Math.max(distance, box.getSize(new T.Vector3()).length() * 1.2 + 3),
        );
      }
      const angle = yaw + (mode === "Follow" ? heading : 0);
      const direction = new T.Vector3(
        -Math.sin(angle) * Math.cos(pitch),
        Math.sin(pitch),
        -Math.cos(angle) * Math.cos(pitch),
      );
      if (mode === "Follow" && volume) {
        for (let r = 0.45; r < reach; r += 0.15) {
          const q = focus.clone().addScaledVector(direction, r),
            n = volume.size;
          const x = Math.floor(q.x) - volume.x,
            y = Math.floor(q.y) - volume.y,
            z = Math.floor(q.z) - volume.z;
          if (
            [x, y, z].every((a) => a >= 0 && a < n) &&
            volume.cells[x + n * (z + n * y)] > 1 &&
            !flower.test(palette[volume.cells[x + n * (z + n * y)]])
          ) {
            reach = Math.max(0.38, r - 0.2);
            break;
          }
        }
      }
      const destination = focus.clone().addScaledVector(direction, reach);
      if (
        !lastFrame ||
        lastFrame.tick > frame.tick ||
        frame.tick - lastFrame.tick > 20
      )
        cam.position.copy(destination);
      else cam.position.lerp(destination, 1 - Math.exp(-18 * dt));
      dirty = cam.position.distanceToSquared(destination) > 0.00001;
      cam.lookAt(focus);
    }
    view.updateMatrixWorld();
    for (const [name, { model, label }] of people) {
      const p = frame.players.find((p) => p.name === name);
      model.visible =
        p?.dimension === actor.dimension &&
        !(mode === "First person" && name === actor.name);
      const pos = model.position
        .clone()
        .add(new T.Vector3(0, 2.16, 0))
        .project(view);
      const outside =
        Math.abs(pos.z) > 1 || Math.abs(pos.x) > 1 || Math.abs(pos.y) > 1;
      label.hidden =
        !labels ||
        !model.visible ||
        !p ||
        !Number.isFinite(pos.x + pos.y) ||
        (outside && mode !== "Team");
      if (!label.hidden && p) {
        label.textContent = outside
          ? name + " · " + Math.round(point(p).distanceTo(focus)) + " m"
          : name;
        pos.clampScalar(-0.8, 0.8);
      }
      if (!label.hidden) {
        label.style.left = (pos.x + 1) * 50 + "%";
        label.style.top = (1 - pos.y) * 50 + "%";
      }
    }
    renderer.render(scene, view);
    lastT = now;
  }
  raf = requestAnimationFrame(draw);
  return () => {
    cancelAnimationFrame(raf);
    events.abort();
    resize.disconnect();
    dispose(scene);
    renderer.dispose();
    renderer.forceContextLoss();
    el.replaceChildren();
  };
}
export default function World(props: Props) {
  const el = useRef<HTMLDivElement>(null),
    latest = useRef(props);
  latest.current = props;
  const [failed, fail] = useState(false);
  useEffect(() => {
    try {
      return start(el.current!, () => latest.current);
    } catch {
      fail(true);
    }
  }, []);
  return (
    <div ref={el} className="viewport">
      {failed && (
        <p>
          WebGL unavailable. Player positions, inventory and event timeline
          remain available below.
        </p>
      )}
    </div>
  );
}
