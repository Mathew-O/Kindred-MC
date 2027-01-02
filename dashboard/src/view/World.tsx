import { useEffect, useRef, useState } from "react";
import * as T from "three";
import type { Actor, Frame, Point, Volume } from "./stream";
import {
  blockColor,
  classifyBlock,
  classifyEntity,
  createMaterialPack,
  interpolateActor,
  textureKeyFor,
  thinBlockRe,
  type MaterialPack,
  type TextureKey,
} from "./materials";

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
  nextFrame?: Frame;
  tick: number;
  maxStride: number;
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

type Bucket = {
  material: T.Material;
  geometry: T.BufferGeometry;
  matrices: number[];
  colors: number[];
};

function isOpaqueForCulling(name: string): boolean {
  const kind = classifyBlock(name);
  return kind === "solid";
}

function buildTerrain(
  volumes: Volume[],
  focusVolume: Volume | undefined,
  palette: string[],
  top: number,
  range: number,
  pack: MaterialPack,
): T.Group {
  const group = new T.Group();
  const buckets = new Map<string, Bucket>();
  const getBucket = (key: string, geometry: T.BufferGeometry, material: T.Material) => {
    let b = buckets.get(key);
    if (!b) {
      b = { material, geometry, matrices: [], colors: [] };
      buckets.set(key, b);
    }
    return b;
  };
  const matrix = new T.Matrix4();
  const tmpColor = new T.Color();
  const covered: Volume[] = [];

  for (const volume of volumes) {
    const { size: n, cells, x, y, z } = volume;
    for (let i = 0; i < cells.length; i++) {
      const id = cells[i];
      if (id < 2 || !palette[id]) continue;
      const a = i % n;
      const b = Math.floor(i / n) % n;
      const h = Math.floor(i / n / n);
      if (
        y + h > top ||
        Math.abs(a - n / 2) > range ||
        Math.abs(b - n / 2) > range
      ) {
        continue;
      }
      const type = palette[id];
      const kind = classifyBlock(type);
      // Skip interior solid blocks completely surrounded by opaque neighbors.
      if (
        kind === "solid" &&
        a > 0 &&
        b > 0 &&
        h > 0 &&
        a < n - 1 &&
        b < n - 1 &&
        h < n - 1 &&
        y + h + 1 <= top &&
        [1, -1, n, -n, n * n, -n * n].every((k) => {
          const nid = cells[i + k];
          return nid > 1 && palette[nid] && isOpaqueForCulling(palette[nid]);
        })
      ) {
        continue;
      }
      // Avoid rendering overlapping voxels observed by multiple players twice.
      if (
        covered.some((v) => {
          const dx = x + a - v.x;
          const dy = y + h - v.y;
          const dz = z + b - v.z;
          const m = v.size;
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
      ) {
        continue;
      }
      const shade =
        kind === "emissive"
          ? 1
          : 0.86 +
            (0.16 *
              ((Math.imul(a + x, 317) +
                Math.imul(b + z, 103) +
                Math.imul(h + y, 7)) &
                15)) /
              15;
      tmpColor.set(blockColor(type)).multiplyScalar(shade);

      if (kind === "thin") {
        matrix.makeTranslation(x + a + 0.5, y + h + 0.31, z + b + 0.5);
        const tk: TextureKey = textureKeyFor(type);
        const bucket = getBucket("thin:" + tk, pack.thin, pack.solid[tk]);
        bucket.matrices.push(...matrix.elements);
        bucket.colors.push(tmpColor.r, tmpColor.g, tmpColor.b);
      } else if (kind === "liquid") {
        matrix.makeScale(1, 0.88, 1);
        matrix.setPosition(x + a + 0.5, y + h + 0.44, z + b + 0.5);
        const bucket = getBucket("liquid", pack.box, pack.liquid);
        bucket.matrices.push(...matrix.elements);
        bucket.colors.push(tmpColor.r, tmpColor.g, tmpColor.b);
      } else if (kind === "glass") {
        matrix.makeTranslation(x + a + 0.5, y + h + 0.5, z + b + 0.5);
        const bucket = getBucket("glass", pack.box, pack.glass);
        bucket.matrices.push(...matrix.elements);
        bucket.colors.push(tmpColor.r, tmpColor.g, tmpColor.b);
      } else if (kind === "emissive") {
        matrix.makeTranslation(x + a + 0.5, y + h + 0.5, z + b + 0.5);
        const bucket = getBucket("emissive", pack.box, pack.emissive);
        bucket.matrices.push(...matrix.elements);
        bucket.colors.push(tmpColor.r, tmpColor.g, tmpColor.b);
      } else {
        matrix.makeTranslation(x + a + 0.5, y + h + 0.5, z + b + 0.5);
        const tk: TextureKey = textureKeyFor(type);
        const bucket = getBucket("solid:" + tk, pack.box, pack.solid[tk]);
        bucket.matrices.push(...matrix.elements);
        bucket.colors.push(tmpColor.r, tmpColor.g, tmpColor.b);
      }
    }
    covered.push(volume);
  }

  for (const [key, bucket] of buckets) {
    const count = bucket.matrices.length / 16;
    if (!count) continue;
    const mesh = new T.InstancedMesh(bucket.geometry, bucket.material, count);
    mesh.userData.sharedPack = true;
    const mat4 = new T.Matrix4();
    const col = new T.Color();
    for (let i = 0; i < count; i++) {
      mat4.fromArray(bucket.matrices, i * 16);
      mesh.setMatrixAt(i, mat4);
      col.setRGB(
        bucket.colors[i * 3],
        bucket.colors[i * 3 + 1],
        bucket.colors[i * 3 + 2],
      );
      mesh.setColorAt(i, col);
    }
    mesh.instanceMatrix.needsUpdate = true;
    if (mesh.instanceColor) mesh.instanceColor.needsUpdate = true;
    if (key === "liquid" || key === "glass") mesh.renderOrder = 2;
    group.add(mesh);
  }

  // Subtle wireframe box marking observed terrain boundary vs unknown space.
  if (focusVolume) {
    const size = Math.min(focusVolume.size, range * 2);
    const boxGeom = new T.BoxGeometry(focusVolume.size, focusVolume.size, focusVolume.size);
    const edges = new T.EdgesGeometry(boxGeom);
    boxGeom.dispose();
    const wire = new T.LineSegments(
      edges,
      new T.LineBasicMaterial({
        color: 0x7fb4cc,
        transparent: true,
        opacity: 0.22,
      }),
    );
    wire.position.set(
      focusVolume.x + focusVolume.size / 2,
      focusVolume.y + focusVolume.size / 2,
      focusVolume.z + focusVolume.size / 2,
    );
    if (size > 0) group.add(wire);
  }

  return group;
}

function disposeDynamic(root: T.Object3D) {
  root.traverse((obj) => {
    if (obj instanceof T.InstancedMesh) {
      if (!obj.userData.sharedPack) {
        obj.geometry.dispose();
        if (Array.isArray(obj.material)) obj.material.forEach((m) => m.dispose());
        else obj.material.dispose();
      }
      obj.dispose();
    } else if (
      obj instanceof T.Mesh ||
      obj instanceof T.Line ||
      obj instanceof T.LineSegments
    ) {
      if (!obj.userData.sharedPack) {
        obj.geometry.dispose();
        if (Array.isArray(obj.material)) {
          obj.material.forEach((m) => {
            if ("map" in m && m.map) m.map.dispose();
            m.dispose();
          });
        } else {
          if ("map" in obj.material && obj.material.map) obj.material.map.dispose();
          obj.material.dispose();
        }
      }
    }
  });
  root.removeFromParent();
}

type ActorRig = {
  root: T.Group;
  head: T.Group;
  held: T.Mesh;
  armorBand: T.Mesh;
  shadow: T.Mesh;
  label: HTMLSpanElement;
};

function createActorRig(name: string): ActorRig {
  const root = new T.Group();
  const c = accents[name];
  const part = (
    parent: T.Object3D,
    w: number,
    h: number,
    d: number,
    x: number,
    y: number,
    z: number,
    col: string,
  ) => {
    const mesh = new T.Mesh(
      new T.BoxGeometry(w, h, d),
      new T.MeshLambertMaterial({ color: col }),
    );
    mesh.position.set(x, y, z);
    parent.add(mesh);
    return mesh;
  };

  // Articulated head group pivoted at the neck so pitch matches recorded look angle.
  const head = new T.Group();
  head.position.set(0, 1.38, 0);
  part(head, 0.48, 0.48, 0.48, 0, 0.24, 0, "#243444");
  part(head, 0.5, 0.11, 0.5, 0, 0.36, 0, c);
  part(head, 0.09, 0.075, 0.04, -0.105, 0.22, 0.245, "#e2fffe");
  part(head, 0.09, 0.075, 0.04, 0.105, 0.22, 0.245, "#e2fffe");
  root.add(head);

  // Torso & subtle armor collar shown when equipped.
  part(root, 0.46, 0.66, 0.3, 0, 1.04, 0, c);
  const armorBand = part(root, 0.52, 0.22, 0.35, 0, 1.24, 0, "#c8d7e6");
  armorBand.visible = false;

  // Arms & legs
  for (const sign of [-1, 1]) {
    part(root, 0.18, 0.66, 0.22, sign * 0.34, 1.02, 0, "#283748");
    part(root, 0.195, 0.16, 0.235, sign * 0.34, 0.74, 0, c);
    part(root, 0.2, 0.68, 0.22, sign * 0.12, 0.34, 0, "#263342");
  }

  // Held-item marker on the right hand.
  const held = new T.Mesh(
    new T.BoxGeometry(0.18, 0.18, 0.26),
    new T.MeshLambertMaterial({ color: "#e8ecf2" }),
  );
  held.position.set(-0.36, 0.78, 0.22);
  held.visible = false;
  root.add(held);

  // Ground contact shadow disc.
  const shadow = new T.Mesh(
    new T.CircleGeometry(0.42, 16),
    new T.MeshBasicMaterial({
      color: 0x050910,
      transparent: true,
      opacity: 0.36,
      depthWrite: false,
    }),
  );
  shadow.rotation.x = -Math.PI / 2;
  shadow.position.set(0, 0.02, 0);
  root.add(shadow);

  const label = document.createElement("span");
  label.className = "nametag";
  label.textContent = name;
  label.style.color = c;

  return { root, head, held, armorBand, shadow, label };
}

function isUnderground(actor: Actor, volume: Volume | undefined, palette: string[]): boolean {
  if (!volume || volume.dimension !== actor.dimension) return false;
  const n = volume.size;
  const ax = Math.floor(actor.x) - volume.x;
  const az = Math.floor(actor.z) - volume.z;
  const startY = Math.floor(actor.eye ?? actor.y + 1.62) + 1 - volume.y;
  let hits = 0;
  for (let dx = -1; dx <= 1; dx++) {
    for (let dz = -1; dz <= 1; dz++) {
      const x = ax + dx;
      const z = az + dz;
      if (x < 0 || x >= n || z < 0 || z >= n) continue;
      for (let dy = 0; dy < 4; dy++) {
        const y = startY + dy;
        if (y < 0 || y >= n) continue;
        const id = volume.cells[x + n * (z + n * y)];
        if (id > 1 && palette[id] && isOpaqueForCulling(palette[id])) {
          hits++;
          break;
        }
      }
    }
  }
  return hits >= 2;
}

function applyAtmosphere(
  scene: T.Scene,
  sun: T.DirectionalLight,
  fill: T.DirectionalLight,
  hemi: T.HemisphereLight,
  actor: Actor,
) {
  const tod = ((actor.day % 24000) + 24000) % 24000;
  if (actor.dimension === "the_nether") {
    const sky = "#441f2a";
    scene.background = new T.Color(sky);
    scene.fog = new T.Fog(sky, 11, 38);
    sun.color.setHex(0xffb38a);
    sun.intensity = 1.5;
    sun.position.set(-8, 18, 8);
    fill.color.setHex(0xff6b33);
    fill.intensity = 0.7;
    hemi.color.setHex(0xd68572);
    hemi.groundColor.setHex(0x6b281c);
    hemi.intensity = 1.6;
  } else if (actor.dimension === "the_end") {
    const sky = "#201b36";
    scene.background = new T.Color(sky);
    scene.fog = new T.Fog(sky, 14, 48);
    sun.color.setHex(0xe8dcff);
    sun.intensity = 1.7;
    sun.position.set(10, 22, -8);
    fill.color.setHex(0x9b7be6);
    fill.intensity = 0.55;
    hemi.color.setHex(0xcbc2f0);
    hemi.groundColor.setHex(0x3a325c);
    hemi.intensity = 1.35;
  } else if (tod > 13200 && tod < 22800) {
    // Nighttime
    const sky = "#152138";
    scene.background = new T.Color(sky);
    scene.fog = new T.Fog(sky, 12, 42);
    sun.color.setHex(0xa8c8ff);
    sun.intensity = 1.0;
    sun.position.set(8, 20, -10);
    fill.color.setHex(0x5274a8);
    fill.intensity = 0.45;
    hemi.color.setHex(0x6e8bbd);
    hemi.groundColor.setHex(0x283344);
    hemi.intensity = 1.15;
  } else if (actor.rain) {
    const sky = "#768d98";
    scene.background = new T.Color(sky);
    scene.fog = new T.Fog(sky, 11, 38);
    sun.color.setHex(0xd8e4eb);
    sun.intensity = 1.25;
    sun.position.set(-10, 24, 9);
    fill.color.setHex(0x9ab0bd);
    fill.intensity = 0.4;
    hemi.color.setHex(0xc2d5e0);
    hemi.groundColor.setHex(0x5f6869);
    hemi.intensity = 1.65;
  } else if ((tod >= 11800 && tod <= 13200) || (tod >= 22800 || tod <= 600)) {
    // Sunset / dawn
    const sky = "#b88e88";
    scene.background = new T.Color(sky);
    scene.fog = new T.Fog(sky, 16, 52);
    sun.color.setHex(0xffbe8a);
    sun.intensity = 1.8;
    sun.position.set(-18, 12, 10);
    fill.color.setHex(0x9bb2d4);
    fill.intensity = 0.45;
    hemi.color.setHex(0xf2d1c4);
    hemi.groundColor.setHex(0x69504a);
    hemi.intensity = 1.5;
  } else {
    // Clear day
    const sky = "#94cbe2";
    scene.background = new T.Color(sky);
    scene.fog = new T.Fog(sky, 18, 56);
    sun.color.setHex(0xfff5da);
    sun.intensity = 2.05;
    sun.position.set(-10, 24, 9);
    fill.color.setHex(0x99c2e8);
    fill.intensity = 0.45;
    hemi.color.setHex(0xe4f5ff);
    hemi.groundColor.setHex(0x968572);
    hemi.intensity = 1.6;
  }
}

function start(
  el: HTMLDivElement,
  props: () => Props,
  onUnderground: (v: boolean) => void,
) {
  const renderer = new T.WebGLRenderer({ antialias: true, alpha: false });
  renderer.toneMapping = T.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.02;
  el.append(renderer.domElement);

  const pack = createMaterialPack();
  const scene = new T.Scene();
  const cam = new T.PerspectiveCamera(70, 1, 0.045, 140);
  const map = new T.OrthographicCamera(-10, 10, 10, -10, 0.02, 120);

  const sun = new T.DirectionalLight(0xfff5da, 2.05);
  sun.position.set(-10, 24, 9);
  const fill = new T.DirectionalLight(0x99c2e8, 0.45);
  fill.position.set(12, 8, -12);
  const hemi = new T.HemisphereLight(0xe4f5ff, 0x968572, 1.6);
  scene.add(sun, fill, hemi);

  const people = new Map<string, ActorRig>();
  for (const name in accents) {
    const rig = createActorRig(name);
    el.append(rig.label);
    people.set(name, rig);
    scene.add(rig.root);
  }

  let dirty = true;
  let yaw = 0.6;
  let pitch = 0.4;
  let distance = 5.4;
  let size = 10;
  let drag = false;
  let lastX = 0;
  let lastY = 0;
  let lastFrame: Frame | undefined;
  let lastTick = -1;
  let setting = "";
  let lastMode = "";
  let lastVolume: Volume | undefined;
  let lastT = 0;
  let raf = 0;
  let prevUnderground = false;
  const keys = new Set<string>();
  const events = new AbortController();
  const o = { signal: events.signal };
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
      distance = T.MathUtils.clamp(distance * k, 1.2, 30);
      size = T.MathUtils.clamp(size * k, 3, 40);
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

  let terrain: T.Object3D | undefined;
  let markers = new T.Group();
  let itemMeshes: T.Mesh[] = [];
  scene.add(markers);

  function draw(now: number) {
    raf = requestAnimationFrame(draw);
    if (document.hidden || !el.clientWidth) return;
    const {
      frame,
      nextFrame,
      tick,
      maxStride,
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
    lastT = now;
    const view = mode === "Map" ? map : cam;
    const volume = frame.terrain[actor.name];
    const smoothActor = interpolateActor(actor, frame, nextFrame, tick, maxStride);
    const focus = point(smoothActor).add(new T.Vector3(0, 1.38, 0));
    const top = cut || mode === "Map" ? Math.floor(actor.y) + 2 : Infinity;
    const tag = [
      actor.name,
      actor.dimension,
      mode,
      quality,
      labels,
      trail,
      top,
      target,
      Math.floor(actor.day / 600),
      actor.rain,
    ].join(":");

    const animatingItems = itemMeshes.length > 0;
    if (
      !dirty &&
      setting === tag &&
      lastFrame === frame &&
      lastTick === tick &&
      !keys.size &&
      !animatingItems
    ) {
      return;
    }
    dirty = false;

    if (
      setting !== tag ||
      lastVolume !== volume ||
      frame.terrain !== lastFrame?.terrain
    ) {
      if (terrain) disposeDynamic(terrain);
      const included = volume ? [volume] : [];
      for (const v of Object.values(frame.terrain)) {
        if (v !== volume && v.dimension === actor.dimension && quality !== "Low") {
          included.push(v);
        }
      }
      const range = quality === "Low" ? 6 : quality === "Medium" ? 10 : 24;
      terrain = buildTerrain(
        included.filter((v) => v.dimension === actor.dimension),
        volume,
        palette,
        top,
        range,
        pack,
      );
      scene.add(terrain);
      lastVolume = volume;
      renderer.setPixelRatio(
        Math.min(
          devicePixelRatio,
          quality === "High" ? 2 : quality === "Low" ? 0.75 : 1.35,
        ),
      );
      applyAtmosphere(scene, sun, fill, hemi, actor);
      if (mode === "Map") scene.fog = null;
      const ug = isUnderground(actor, volume, palette);
      if (ug !== prevUnderground) {
        prevUnderground = ug;
        onUnderground(ug);
      }
    }

    if (setting !== tag || lastFrame !== frame) {
      disposeDynamic(markers);
      markers = new T.Group();
      itemMeshes = [];
      scene.add(markers);

      if (trail) {
        for (const p of frame.players) {
          const pts = frames
            .filter((f) => f.tick <= frame.tick && f.dropped === frame.dropped)
            .map((f) =>
              f.players.find(
                (a) => a.name === p.name && a.dimension === actor.dimension,
              ),
            )
            .filter((x): x is Actor => !!x)
            .map((x) => point(x).add(new T.Vector3(0, 0.14, 0)));
          if (pts.length > 1) {
            markers.add(
              new T.Line(
                new T.BufferGeometry().setFromPoints(pts),
                new T.LineBasicMaterial({
                  color: accents[p.name],
                  transparent: true,
                  opacity: p.name === actor.name ? 0.92 : 0.45,
                }),
              ),
            );
          }
        }
      }

      if (target && actor.intent?.target) {
        const marker = new T.LineSegments(
          new T.EdgesGeometry(new T.BoxGeometry(1.04, 1.04, 1.04)),
          new T.LineBasicMaterial({ color: 0xffd04d, depthTest: false }),
        );
        const [x, y, z] = actor.intent.target;
        marker.position.set(x + 0.5, y + 0.5, z + 0.5);
        marker.renderOrder = 3;
        markers.add(marker);
      }

      for (const e of actor.nearby ?? []) {
        const style = classifyEntity(e.type);
        const geom =
          style.kind === "item"
            ? new T.OctahedronGeometry(0.18)
            : style.kind === "boss"
              ? new T.OctahedronGeometry(1.1)
              : new T.BoxGeometry(style.width, style.height, style.depth);
        const mat = new T.MeshLambertMaterial({
          color: style.color,
          emissive: style.kind === "item" || style.kind === "boss" ? style.color : 0x000000,
          emissiveIntensity: style.kind === "boss" ? 0.35 : style.kind === "item" ? 0.28 : 0,
        });
        const marker = new T.Mesh(geom, mat);
        marker.position.copy(point(e));
        marker.position.y += style.height * 0.5 + (style.kind === "item" ? 0.15 : 0);
        marker.userData.baseY = marker.position.y;
        marker.userData.phase = (e.x * 1.7 + e.z * 2.3) % (Math.PI * 2);
        markers.add(marker);
        if (style.kind === "item") itemMeshes.push(marker);
      }
    }

    // Update smoothly interpolated actor rigs on every tick change.
    for (const p of frame.players) {
      const rig = people.get(p.name);
      if (!rig) continue;
      const sp = interpolateActor(p, frame, nextFrame, tick, maxStride);
      rig.root.position.copy(point(sp));
      rig.root.rotation.y = -T.MathUtils.degToRad(sp.yaw);
      rig.head.rotation.x = T.MathUtils.degToRad(T.MathUtils.clamp(sp.pitch, -85, 85));
      rig.armorBand.visible = (p.armor ?? 0) > 0;
      const hasHand = !!p.hand && p.hand !== "air";
      rig.held.visible = hasHand;
      if (hasHand && p.hand) {
        (rig.held.material as T.MeshLambertMaterial).color.set(blockColor(p.hand));
      }
    }

    // Gentle hover/spin on dropped item pickups.
    for (const mesh of itemMeshes) {
      mesh.rotation.y = now * 0.002 + mesh.userData.phase;
      mesh.position.y = mesh.userData.baseY + Math.sin(now * 0.004 + mesh.userData.phase) * 0.06;
    }

    if (lastMode !== mode) {
      yaw = 0;
      pitch = 0.42;
      lastMode = mode;
      if (mode === "Free") {
        cam.position.copy(focus).add(new T.Vector3(0, 3.0, 6.4));
      } else {
        cam.position.copy(focus);
      }
      keys.clear();
    }
    lastFrame = frame;
    lastTick = tick;
    setting = tag;

    const heading = -T.MathUtils.degToRad(smoothActor.yaw);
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
      cam.position.set(
        smoothActor.x,
        smoothActor.eye ?? smoothActor.y + 1.62,
        smoothActor.z,
      );
      cam.rotation.set(
        -T.MathUtils.degToRad(smoothActor.pitch),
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
            .map((p) => point(interpolateActor(p, frame, nextFrame, tick, maxStride))),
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
      // Prevent camera from clipping inside solid terrain in both Follow and Orbit modes.
      if ((mode === "Follow" || mode === "Orbit") && volume) {
        for (let r = 0.45; r < reach; r += 0.15) {
          const q = focus.clone().addScaledVector(direction, r);
          const n = volume.size;
          const x = Math.floor(q.x) - volume.x;
          const y = Math.floor(q.y) - volume.y;
          const z = Math.floor(q.z) - volume.z;
          if (
            x >= 0 &&
            x < n &&
            y >= 0 &&
            y < n &&
            z >= 0 &&
            z < n
          ) {
            const id = volume.cells[x + n * (z + n * y)];
            const bname = id > 1 ? palette[id] : undefined;
            if (bname && !thinBlockRe.test(bname) && classifyBlock(bname) === "solid") {
              reach = Math.max(0.42, r - 0.22);
              break;
            }
          }
        }
      }
      const destination = focus.clone().addScaledVector(direction, reach);
      if (
        !lastFrame ||
        lastFrame.tick > frame.tick ||
        frame.tick - lastFrame.tick > 20
      ) {
        cam.position.copy(destination);
      } else {
        cam.position.lerp(destination, 1 - Math.exp(-16 * dt));
      }
      if (cam.position.distanceToSquared(destination) > 0.00001) dirty = true;
      cam.lookAt(focus);
    }

    view.updateMatrixWorld();
    for (const [name, rig] of people) {
      const p = frame.players.find((pl) => pl.name === name);
      rig.root.visible =
        p?.dimension === actor.dimension &&
        !(mode === "First person" && name === actor.name);
      const pos = rig.root.position
        .clone()
        .add(new T.Vector3(0, 2.2, 0))
        .project(view);
      const outside =
        Math.abs(pos.z) > 1 || Math.abs(pos.x) > 1 || Math.abs(pos.y) > 1;
      rig.label.hidden =
        !labels ||
        !rig.root.visible ||
        !p ||
        !Number.isFinite(pos.x + pos.y) ||
        (outside && mode !== "Team");
      if (!rig.label.hidden && p) {
        rig.label.textContent = outside
          ? name + " · " + Math.round(point(p).distanceTo(focus)) + " m"
          : name;
        pos.clampScalar(-0.8, 0.8);
        rig.label.style.left = (pos.x + 1) * 50 + "%";
        rig.label.style.top = (1 - pos.y) * 50 + "%";
      }
    }

    renderer.render(scene, view);
  }

  raf = requestAnimationFrame(draw);
  return () => {
    cancelAnimationFrame(raf);
    events.abort();
    resize.disconnect();
    disposeDynamic(scene);
    pack.dispose();
    renderer.dispose();
    renderer.forceContextLoss();
    el.replaceChildren();
  };
}

export default function World(props: Props) {
  const el = useRef<HTMLDivElement>(null);
  const latest = useRef(props);
  latest.current = props;
  const [failed, fail] = useState(false);
  const [underground, setUnderground] = useState(false);
  useEffect(() => {
    try {
      return start(
        el.current!,
        () => latest.current,
        (ug) => setUnderground(ug),
      );
    } catch {
      fail(true);
    }
  }, []);
  return (
    <div className="viewport">
      <div ref={el} className="canvasHost" />
      {props.mode === "First person" && !failed && (
        <div className="crosshair" aria-hidden="true" />
      )}
      {props.mode === "Map" && !failed && (
        <div className="compass" aria-hidden="true">
          <span>N</span>
        </div>
      )}
      {underground &&
        !props.cut &&
        props.mode !== "Map" &&
        props.mode !== "First person" &&
        !failed && (
          <div className="undergroundHint" aria-live="polite">
            Underground · enable Cutaway for a clear view
          </div>
        )}
      {failed && (
        <p>
          WebGL unavailable. Player positions, inventory and event timeline
          remain available below.
        </p>
      )}
    </div>
  );
}
