import * as T from "three";
import type { Actor, Frame } from "./stream";

export type BlockKind =
  | "solid"
  | "thin"
  | "liquid"
  | "emissive"
  | "foliage"
  | "glass";

export type TextureKey =
  | "stone"
  | "plank"
  | "foliage"
  | "sand"
  | "ore"
  | "liquid"
  | "emissive"
  | "brick"
  | "log"
  | "dirt";

const swatches: [RegExp, string][] = [
  [/lava/, "#ff6b1f"],
  [/magma/, "#d95724"],
  [/fire|campfire/, "#ff9c33"],
  [/torch|lantern|glowstone|sea_lantern|shroomlight/, "#ffda78"],
  [/water/, "#2f86d6"],
  [/ice|packed_ice|blue_ice/, "#8ec8f5"],
  [/snow|powder_snow|quartz/, "#e4eeed"],
  [/birch_planks|birch_log/, "#d7c9ab"],
  [/end_stone/, "#dfd89d"],
  [/sand|sandstone/, "#d9bd7d"],
  [/emerald/, "#30d680"],
  [/diamond/, "#42e2de"],
  [/lapis/, "#3566c9"],
  [/redstone/, "#d93b3b"],
  [/copper/, "#c97553"],
  [/gold/, "#f5c24c"],
  [/iron/, "#c6a492"],
  [/coal|blackstone/, "#343e4e"],
  [/nether_portal|portal|end_portal/, "#a84bf5"],
  [/amethyst|purpur|chorus/, "#9b6bc7"],
  [/obsidian|crying_obsidian/, "#2f2445"],
  [/netherrack|crimson/, "#8e3f37"],
  [/warped/, "#2c8a82"],
  [/soul_sand|soul_soil/, "#58443a"],
  [/deepslate|basalt|tuff/, "#4c5563"],
  [/cobblestone|andesite|diorite|granite/, "#7f858d"],
  [/gravel/, "#787679"],
  [/spruce|dark_oak/, "#5c3d28"],
  [/log|stem|bamboo/, "#714e34"],
  [/wood|planks|chest|crafting|barrel|door|fence|stairs|slab/, "#bf854c"],
  [/leaves|vine|moss|lily/, "#3c8346"],
  [/grass|fern/, "#6da746"],
  [/dirt|mud|farmland|root|podzol/, "#875a38"],
  [/clay|terracotta/, "#9a7669"],
  [/glass|pane/, "#b6dce8"],
  [/stone|bedrock/, "#868b92"],
];

export const blockColor = (name: string): string => {
  for (const [re, c] of swatches) if (re.test(name)) return c;
  return "#88939c";
};

export const thinBlockRe =
  /^(?:short_grass|tall_grass|fern|large_fern|dandelion|poppy|wheat|carrots|potatoes|beetroots|torch|wall_torch|soul_torch|redstone_torch|azure_bluet|oxeye_daisy|cornflower|seagrass|kelp|sugar_cane|.*sapling|.*flower|dead_bush|sweet_berry_bush)$/;

export const liquidBlockRe = /^(?:water|lava|bubble_column)$/;
export const emissiveBlockRe =
  /(?:^lava$|^fire$|^soul_fire$|^magma_block$|^glowstone$|^sea_lantern$|^shroomlight$|torch$|lantern$|portal$|^campfire$|^end_rod$|^beacon$)/;
export const foliageBlockRe = /(?:leaves$|vine$|moss_carpet$)/;
export const glassBlockRe = /(?:glass|ice$)/;

export function classifyBlock(name: string): BlockKind {
  if (liquidBlockRe.test(name)) {
    return name === "lava" ? "emissive" : "liquid";
  }
  if (emissiveBlockRe.test(name)) return "emissive";
  if (thinBlockRe.test(name)) return "thin";
  if (glassBlockRe.test(name)) return "glass";
  if (foliageBlockRe.test(name)) return "foliage";
  return "solid";
}

export function textureKeyFor(name: string): TextureKey {
  if (/planks|chest|crafting|barrel|door|fence/.test(name)) return "plank";
  if (/log|stem|bamboo/.test(name)) return "log";
  if (/leaves|vine|moss|grass|fern/.test(name)) return "foliage";
  if (/sand|gravel|end_stone|soul_/.test(name)) return "sand";
  if (/_ore$|diamond|gold|iron|emerald|lapis|redstone|coal/.test(name))
    return "ore";
  if (/brick|cobblestone|deepslate|blackstone|nether/.test(name))
    return "brick";
  if (/dirt|mud|clay|farmland|root/.test(name)) return "dirt";
  if (/water|ice/.test(name)) return "liquid";
  if (emissiveBlockRe.test(name)) return "emissive";
  return "stone";
}

// Deterministic pseudo-random helper for original procedural 16x16 voxel textures.
function hash2d(x: number, y: number, seed: number): number {
  let n = Math.imul(x, 374761393) + Math.imul(y, 668265263) + seed * 1442695041;
  n = (n ^ (n >>> 13)) * 1274126177;
  return ((n ^ (n >>> 16)) >>> 0) / 4294967295;
}

function makeTexture(kind: TextureKey): T.DataTexture {
  const size = 16;
  const data = new Uint8Array(size * size * 4);
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      const r = hash2d(x, y, kind.length * 17 + 3);
      const edge = x === 0 || y === 0 || x === size - 1 || y === size - 1;
      let v = 228;
      if (kind === "stone") {
        v = 205 + Math.floor(r * 42) - (edge ? 14 : 0);
      } else if (kind === "brick") {
        const mortar = y % 8 === 0 || (x + (Math.floor(y / 8) % 2) * 8) % 8 === 0;
        v = mortar ? 175 : 212 + Math.floor(r * 36);
      } else if (kind === "plank") {
        const seam = y % 4 === 0;
        v = seam ? 178 : 218 + Math.floor(r * 28) + (x % 3 === 0 ? -8 : 4);
      } else if (kind === "log") {
        const stripe = x % 3 === 0 ? -24 : 0;
        v = 220 + stripe + Math.floor(r * 26) - (edge ? 8 : 0);
      } else if (kind === "foliage") {
        const dapple = (x + y) % 3 === 0 ? -18 : 10;
        v = 212 + dapple + Math.floor(r * 34) - (edge ? 10 : 0);
      } else if (kind === "sand") {
        const wave = Math.sin((x + y * 0.4) * 0.7) * 10;
        v = 224 + Math.floor(wave + r * 22);
      } else if (kind === "ore") {
        const fleck = r > 0.84 ? 255 : 200 + Math.floor(r * 30);
        v = fleck - (edge ? 14 : 0);
      } else if (kind === "dirt") {
        v = 202 + Math.floor(r * 48) - (edge ? 12 : 0);
      } else if (kind === "liquid") {
        const ripple = Math.sin((x * 0.8 + y * 0.5) * 0.9) * 16;
        v = 218 + Math.floor(ripple + r * 18);
      } else if (kind === "emissive") {
        v = 232 + Math.floor(r * 23);
      }
      const c = Math.max(120, Math.min(255, Math.round(v)));
      const idx = (y * size + x) * 4;
      data[idx] = c;
      data[idx + 1] = c;
      data[idx + 2] = c;
      data[idx + 3] = 255;
    }
  }
  const tex = new T.DataTexture(data, size, size);
  tex.magFilter = T.NearestFilter;
  tex.minFilter = T.LinearMipmapLinearFilter;
  tex.generateMipmaps = true;
  tex.colorSpace = T.SRGBColorSpace;
  tex.needsUpdate = true;
  return tex;
}

export type MaterialPack = {
  box: T.BoxGeometry;
  thin: T.BoxGeometry;
  solid: Record<TextureKey, T.MeshLambertMaterial>;
  liquid: T.MeshLambertMaterial;
  glass: T.MeshLambertMaterial;
  emissive: T.MeshBasicMaterial;
  textures: T.DataTexture[];
  dispose: () => void;
};

export function createMaterialPack(): MaterialPack {
  const box = new T.BoxGeometry(1, 1, 1);
  const thin = new T.BoxGeometry(0.24, 0.62, 0.24);
  const keys: TextureKey[] = [
    "stone",
    "plank",
    "foliage",
    "sand",
    "ore",
    "liquid",
    "emissive",
    "brick",
    "log",
    "dirt",
  ];
  const textures: T.DataTexture[] = [];
  const solid = {} as Record<TextureKey, T.MeshLambertMaterial>;
  for (const key of keys) {
    const tex = makeTexture(key);
    textures.push(tex);
    solid[key] = new T.MeshLambertMaterial({ map: tex });
  }
  const liquid = new T.MeshLambertMaterial({
    map: solid.liquid.map,
    transparent: true,
    opacity: 0.66,
    depthWrite: false,
  });
  const glass = new T.MeshLambertMaterial({
    color: 0xffffff,
    transparent: true,
    opacity: 0.45,
    depthWrite: false,
  });
  const emissive = new T.MeshBasicMaterial({ map: solid.emissive.map });
  return {
    box,
    thin,
    solid,
    liquid,
    glass,
    emissive,
    textures,
    dispose() {
      box.dispose();
      thin.dispose();
      for (const mat of Object.values(solid)) mat.dispose();
      liquid.dispose();
      glass.dispose();
      emissive.dispose();
      for (const tex of textures) tex.dispose();
    },
  };
}

export type EntityStyle = {
  color: number;
  width: number;
  height: number;
  depth: number;
  kind: "item" | "boss" | "hostile" | "passive" | "vehicle";
};

const hostileRe =
  /(?:zombie|skeleton|creeper|spider|enderman|blaze|ghast|piglin|hoglin|zoglin|wither_skeleton|witch|pillager|vindicator|evoker|ravager|slime|magma_cube|phantom|drowned|husk|stray|silverfish|endermite|guardian|shulker|breeze|bogged|warden)/;
const bossRe = /(?:ender_dragon|wither$)/;
const vehicleRe = /(?:boat|raft|minecart)/;

export function classifyEntity(type: string): EntityStyle {
  if (type === "item")
    return { color: 0xffd36b, width: 0.28, height: 0.28, depth: 0.28, kind: "item" };
  if (bossRe.test(type))
    return { color: 0xc05cff, width: 2.2, height: 1.5, depth: 2.8, kind: "boss" };
  if (vehicleRe.test(type))
    return { color: 0xb98b56, width: 1.1, height: 0.35, depth: 1.5, kind: "vehicle" };
  if (hostileRe.test(type)) {
    if (type.includes("creeper"))
      return { color: 0x57d65b, width: 0.56, height: 1.62, depth: 0.56, kind: "hostile" };
    if (type.includes("enderman"))
      return { color: 0x7c4dff, width: 0.5, height: 2.75, depth: 0.5, kind: "hostile" };
    if (type.includes("skeleton") || type.includes("stray") || type.includes("bogged"))
      return { color: 0xdce4ea, width: 0.55, height: 1.8, depth: 0.45, kind: "hostile" };
    if (type.includes("blaze") || type.includes("magma"))
      return { color: 0xff943d, width: 0.65, height: 1.4, depth: 0.65, kind: "hostile" };
    if (type.includes("spider"))
      return { color: 0x993e52, width: 1.15, height: 0.62, depth: 1.15, kind: "hostile" };
    return { color: 0xff6b72, width: 0.6, height: 1.75, depth: 0.55, kind: "hostile" };
  }
  return { color: 0xbbe0a4, width: 0.68, height: 0.85, depth: 0.95, kind: "passive" };
}

export function lerpAngleDeg(a: number, b: number, t: number): number {
  const diff = ((((b - a) % 360) + 540) % 360) - 180;
  return a + diff * t;
}

/**
 * Only interpolate between strictly valid consecutive samples with matching
 * dimension, drop counter, no discontinuity events, and bounded motion (< 16 blocks).
 */
export function interpolateActor(
  actor: Actor,
  frame: Frame,
  nextFrame: Frame | undefined,
  tick: number,
  maxStride: number,
): Actor {
  if (
    !nextFrame ||
    maxStride <= 0 ||
    tick <= frame.tick ||
    tick >= nextFrame.tick ||
    nextFrame.tick - frame.tick > maxStride ||
    nextFrame.dropped !== frame.dropped
  ) {
    return actor;
  }
  const next = nextFrame.players.find((p) => p.name === actor.name);
  if (!next || next.dimension !== actor.dimension) return actor;
  const discontinuous = nextFrame.events.some(
    (e) =>
      e.player === actor.name &&
      (e.kind === "death" || e.kind === "respawn" || e.kind === "dimension"),
  );
  if (discontinuous) return actor;
  const dx = next.x - actor.x,
    dy = next.y - actor.y,
    dz = next.z - actor.z;
  if (dx * dx + dy * dy + dz * dz > 256) return actor;
  const t = (tick - frame.tick) / (nextFrame.tick - frame.tick);
  return {
    ...actor,
    x: actor.x + dx * t,
    y: actor.y + dy * t,
    z: actor.z + dz * t,
    eye:
      actor.eye != null && next.eye != null
        ? actor.eye + (next.eye - actor.eye) * t
        : actor.eye,
    yaw: lerpAngleDeg(actor.yaw, next.yaw, t),
    pitch: actor.pitch + (next.pitch - actor.pitch) * t,
  };
}
