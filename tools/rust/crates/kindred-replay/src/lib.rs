pub mod select;

use flate2::read::GzDecoder;
use kindred_sim::{Block, GeometryDiagnostics, VoxelGrid};
use rayon::prelude::*;
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};
use std::collections::{BTreeMap, HashMap, HashSet};
use std::fs::{self, File};
use std::io::{self, Read};
use std::path::{Path, PathBuf};
use std::time::Instant;

pub const SCENE_FORMAT_VERSION: u32 = 4;
const MAX_SNBT_BYTES: u64 = 16 * 1024 * 1024;
const MAX_JSON_BYTES: u64 = 4 * 1024 * 1024;

#[derive(Debug, Clone, Deserialize)]
pub struct RawBaseline {
    #[serde(default)]
    pub sha: Option<String>,
    #[serde(default)]
    pub runs: Option<u64>,
    pub scenes: BTreeMap<String, String>,
}

#[derive(Debug, Clone)]
pub struct Baseline {
    pub sha: String,
    pub runs: Option<u64>,
    pub scenes: BTreeMap<String, String>,
}

/// Strictly load and validate `tools/corpus/baseline.json`.
/// Fails visibly on malformed input or invalid outcome labels.
pub fn load_baseline(path: &Path) -> Result<Baseline, String> {
    let bytes = read_bounded(path, MAX_JSON_BYTES)?;
    let raw: RawBaseline = serde_json::from_slice(&bytes)
        .map_err(|e| format!("malformed baseline {}: {e}", path.display()))?;
    for (id, label) in &raw.scenes {
        if !matches!(label.as_str(), "pass" | "fail" | "intermittent") {
            return Err(format!(
                "malformed baseline {}: invalid outcome {:?} for {:?}",
                path.display(),
                label,
                id
            ));
        }
    }
    Ok(Baseline {
        sha: raw.sha.unwrap_or_else(|| "unknown".to_string()),
        runs: raw.runs,
        scenes: raw.scenes,
    })
}

fn read_bounded(path: &Path, limit: u64) -> Result<Vec<u8>, String> {
    let file = File::open(path).map_err(|e| format!("open {}: {e}", path.display()))?;
    let mut buf = Vec::new();
    file.take(limit + 1)
        .read_to_end(&mut buf)
        .map_err(|e| format!("read {}: {e}", path.display()))?;
    if buf.len() as u64 > limit {
        return Err(format!("file exceeds {} bytes: {}", limit, path.display()));
    }
    Ok(buf)
}

fn read_gzip_bounded(path: &Path, limit: u64) -> Result<String, String> {
    let raw = read_bounded(path, MAX_SNBT_BYTES)?;
    let dec = GzDecoder::new(&raw[..]);
    let mut out = String::new();
    dec.take(limit + 1)
        .read_to_string(&mut out)
        .map_err(|e| format!("gunzip {}: {e}", path.display()))?;
    if out.len() as u64 > limit {
        return Err(format!(
            "decompressed SNBT exceeds {} bytes: {}",
            limit,
            path.display()
        ));
    }
    Ok(out)
}

/// Exact parity block mapper matching `tools/sim/corpus_scenes.py`.
/// Unknown blocks return `None`; never silently coerced to safe blocks.
pub fn map_block(state: &str) -> Option<&'static str> {
    let name = state
        .split('[')
        .next()
        .unwrap_or(state)
        .split('{')
        .next()
        .unwrap_or(state);
    let name = name.strip_prefix("minecraft:").unwrap_or(name);
    if name.ends_with("_log")
        || name.ends_with("_wood")
        || (name.ends_with("_stem") && name != "big_dripleaf_stem")
    {
        return Some("LOG");
    }
    if name.ends_with("_leaves") {
        return Some("LEAVES");
    }
    if name.ends_with("_planks") {
        return Some("PLANKS");
    }
    if name.ends_with("_fence") {
        return Some("FENCE");
    }
    if name == "snow" {
        if let Some(val) = extract_property_digits(state, "layers") {
            return if val == "1" { Some("AIR") } else { None };
        }
        return Some("AIR");
    }
    Some(match name {
        "stone"
        | "granite"
        | "diorite"
        | "andesite"
        | "deepslate"
        | "tuff"
        | "calcite"
        | "smooth_basalt"
        | "dripstone_block"
        | "amethyst_block"
        | "budding_amethyst"
        | "sculk"
        | "infested_stone"
        | "infested_deepslate"
        | "polished_granite"
        | "polished_diorite"
        | "polished_andesite"
        | "sandstone"
        | "raw_iron_block"
        | "raw_copper_block"
        | "copper_ore"
        | "deepslate_copper_ore"
        | "gold_ore"
        | "deepslate_gold_ore"
        | "lapis_ore"
        | "deepslate_lapis_ore"
        | "redstone_ore"
        | "deepslate_redstone_ore"
        | "emerald_ore"
        | "deepslate_emerald_ore" => "STONE",
        "cobblestone" | "mossy_cobblestone" | "cobbled_deepslate" => "COBBLE",
        "dirt" | "coarse_dirt" | "podzol" | "rooted_dirt" | "moss_block" | "clay" | "mud" => "DIRT",
        "grass_block" => "GRASS",
        "sand" | "red_sand" => "SAND",
        "gravel" => "GRAVEL",
        "water" | "bubble_column" | "seagrass" | "tall_seagrass" | "kelp" | "kelp_plant" => "WATER",
        "lava" => "LAVA",
        "coal_ore" | "deepslate_coal_ore" => "COAL_ORE",
        "iron_ore" | "deepslate_iron_ore" => "IRON_ORE",
        "diamond_ore" | "deepslate_diamond_ore" => "DIAMOND_ORE",
        "bedrock" => "BEDROCK",
        "obsidian" => "OBSIDIAN",
        "crafting_table" => "TABLE",
        "furnace" => "FURNACE",
        "torch" | "wall_torch" => "TORCH",
        "azalea" | "flowering_azalea" => "LEAVES",
        "magma_block" => "MAGMA",
        "bamboo" => "BAMBOO",
        "chain" => "CHAIN",
        "pointed_dripstone" => "DRIPSTONE",
        "netherrack" => "NETHERRACK",
        "basalt" => "BASALT",
        "cobweb" => "COBWEB",
        "melon" => "MELON",
        "blackstone" => "BLACKSTONE",
        "nether_quartz_ore" => "QUARTZ_ORE",
        "ice" => "ICE",
        "air" | "cave_air" | "short_grass" | "tall_grass" | "fern" | "large_fern"
        | "glow_lichen" | "vine" | "cave_vines" | "cave_vines_plant" | "moss_carpet" | "rail"
        | "brown_mushroom" | "red_mushroom" | "sugar_cane" | "dead_bush" | "sculk_vein"
        | "dandelion" | "poppy" | "cornflower" | "oxeye_daisy" | "lilac" | "azure_bluet"
        | "allium" | "blue_orchid" | "rose_bush" | "peony" | "sunflower" | "lily_of_the_valley"
        | "orange_tulip" | "red_tulip" | "white_tulip" | "pink_tulip" | "sweet_berry_bush"
        | "hanging_roots" | "spore_blossom" | "small_dripleaf" => "AIR",
        _ => return None,
    })
}

fn extract_property_digits<'a>(state: &'a str, key: &str) -> Option<&'a str> {
    let idx = state.find(key)?;
    let rest = &state[idx + key.len()..];
    let rest = rest.strip_prefix('=').or_else(|| rest.strip_prefix(':'))?;
    let end = rest
        .find(|c: char| !c.is_ascii_digit())
        .unwrap_or(rest.len());
    if end == 0 {
        None
    } else {
        Some(&rest[..end])
    }
}

/// Exact parity item mapper matching `tools/sim/corpus_scenes.py`.
pub fn map_item(game_id: &str) -> Option<&'static str> {
    let name = game_id.strip_prefix("minecraft:").unwrap_or(game_id);
    if name.ends_with("_log") || name.ends_with("_wood") {
        return Some("log");
    }
    if name.ends_with("_planks") {
        return Some("planks");
    }
    if name.ends_with("_sapling") {
        return Some("sapling");
    }
    if matches!(
        name,
        "porkchop" | "beef" | "chicken" | "mutton" | "rabbit" | "cod" | "salmon"
    ) {
        return Some("raw_meat");
    }
    if name.starts_with("cooked_") {
        return Some("cooked_meat");
    }
    if matches!(
        name,
        "cobbled_deepslate"
            | "granite"
            | "diorite"
            | "andesite"
            | "tuff"
            | "mossy_cobblestone"
            | "cobblestone"
    ) {
        return Some("cobblestone");
    }
    Some(match name {
        "dirt" => "dirt",
        "coarse_dirt" => "coarse_dirt",
        "sand" => "dirt",
        "gravel" => "gravel",
        "stick" => "stick",
        "stone_sword" => "stone_sword",
        "crafting_table" => "crafting_table",
        "shield" => "shield",
        "coal" | "charcoal" => "coal",
        "wooden_pickaxe" => "wooden_pickaxe",
        "stone_pickaxe" => "stone_pickaxe",
        "iron_pickaxe" => "iron_pickaxe",
        "diamond_pickaxe" => "diamond_pickaxe",
        "wooden_sword" => "wooden_sword",
        "iron_sword" => "iron_sword",
        "wooden_axe" => "wooden_axe",
        "stone_axe" => "stone_axe",
        "iron_chestplate" => "iron_chestplate",
        "flint" => "flint",
        "iron_ingot" => "iron_ingot",
        "bucket" => "bucket",
        "water_bucket" => "water_bucket",
        "lava_bucket" => "lava_bucket",
        "furnace" => "furnace",
        "raw_iron" => "raw_iron",
        "torch" => "torch",
        "flint_and_steel" => "flint_and_steel",
        "diamond" => "diamond",
        "obsidian" => "obsidian",
        "bread" => "bread",
        _ => return None,
    })
}

fn map_mob(game_id: &str) -> Option<&'static str> {
    Some(match game_id {
        "zombie" | "husk" | "drowned" | "zombie_villager" => "zombie",
        "skeleton" | "stray" => "skeleton",
        "creeper" => "creeper",
        "spider" | "cave_spider" => "spider",
        _ => return None,
    })
}

#[derive(Debug, Clone, Deserialize)]
struct SceneJson {
    #[serde(default)]
    fixture: Option<serde_json::Value>,
    player: String,
    #[serde(default)]
    goal: Option<String>,
    origin: [i32; 3],
    at: [f64; 3],
    health: f64,
    food: i32,
    saturation: f64,
    #[serde(default = "default_air")]
    air: i32,
    #[serde(rename = "timeOfDay")]
    time_of_day: i64,
    #[serde(default = "default_ticks")]
    ticks: i64,
    #[serde(default)]
    kind: Option<String>,
    #[serde(default)]
    pass: Option<String>,
    #[serde(default)]
    inventory: Vec<InventorySlot>,
    #[serde(default)]
    corpus: Option<CorpusMeta>,
}

fn default_air() -> i32 {
    300
}
fn default_ticks() -> i64 {
    1200
}

#[derive(Debug, Clone, Deserialize)]
struct InventorySlot {
    stack: ItemStack,
}

#[derive(Debug, Clone, Deserialize)]
struct ItemStack {
    id: String,
    #[serde(default = "default_count")]
    count: i32,
}

fn default_count() -> i32 {
    1
}

#[derive(Debug, Clone, Deserialize)]
struct CorpusMeta {
    #[serde(default)]
    seed: Option<String>,
    #[serde(rename = "class", default)]
    class: Option<String>,
    #[serde(default)]
    run: Option<String>,
}

/// Preserve the exact original corpus JSON `kind` field (never collapse `spell` into `stuck`).
pub fn scene_kind_value(raw_kind: Option<&str>) -> &str {
    match raw_kind {
        Some(k) if !k.is_empty() => k,
        _ => "unknown",
    }
}

fn scene_kind(data: &SceneJson) -> &str {
    scene_kind_value(data.kind.as_deref())
}

/// Classify the recorded `pass` descriptor verbatim without rewriting the scene kind.
pub fn pass_rule_value(raw_pass: Option<&str>) -> &'static str {
    let text = raw_pass.unwrap_or("").to_ascii_lowercase();
    if text.is_empty() {
        "none"
    } else if text.contains("its goal gains") {
        "spell_out_or_gain"
    } else if text.contains("moved more than 8") {
        "spell_out_or_moved"
    } else if text.contains("alive at the end") {
        "alive_at_end"
    } else {
        "other"
    }
}

fn pass_rule(data: &SceneJson) -> &'static str {
    pass_rule_value(data.pass.as_deref())
}

/// Tag historical baseline replay-rule era explicitly so comparisons stay version-aware.
pub fn baseline_rule_version(sha: &str) -> &'static str {
    match sha {
        "9dfe82cf" | "8eed834e" => "pre_f27a21_f27a22",
        _ => "unknown",
    }
}

#[derive(Debug, Clone)]
pub struct ParsedMob {
    pub kind: &'static str,
    pub x: String,
    pub y: String,
    pub z: String,
    pub health: String,
}

#[derive(Debug, Clone)]
pub struct ParsedBlock {
    pub x: i32,
    pub y: i32,
    pub z: i32,
    pub sim_name: &'static str,
}

/// Streaming zero-regex SNBT scanner matching `{pos: [x, y, z], state: "..."}`.
pub fn parse_snbt_blocks(text: &str) -> Result<([i32; 3], Vec<ParsedBlock>), String> {
    let size = parse_size_header(text).ok_or_else(|| "missing structure size".to_string())?;
    let mut blocks = Vec::new();
    let bytes = text.as_bytes();
    let needle = b"{pos: [";
    let mut cursor = 0usize;
    while let Some(rel) = find_subslice(&bytes[cursor..], needle) {
        let start = cursor + rel + needle.len();
        let rest = &text[start..];
        let Some(end_bracket) = rest.find(']') else {
            break;
        };
        let mut coords = rest[..end_bracket].split(',');
        let (Some(xs), Some(ys), Some(zs)) = (coords.next(), coords.next(), coords.next()) else {
            cursor = start;
            continue;
        };
        let (Ok(x), Ok(y), Ok(z)) = (
            xs.trim().parse::<i32>(),
            ys.trim().parse::<i32>(),
            zs.trim().parse::<i32>(),
        ) else {
            cursor = start;
            continue;
        };
        let after = &rest[end_bracket + 1..];
        let state_needle = "state: \"";
        let Some(spos) = after.find(state_needle) else {
            cursor = start + end_bracket;
            continue;
        };
        let sstart = spos + state_needle.len();
        let Some(send) = after[sstart..].find('"') else {
            break;
        };
        let state = &after[sstart..sstart + send];
        let Some(sim_name) = map_block(state) else {
            return Err(format!("holds {state}"));
        };
        if sim_name != "AIR" {
            blocks.push(ParsedBlock { x, y, z, sim_name });
        }
        cursor = start + end_bracket + 1 + sstart + send + 1;
    }
    Ok((size, blocks))
}

fn find_subslice(haystack: &[u8], needle: &[u8]) -> Option<usize> {
    if needle.is_empty() || needle.len() > haystack.len() {
        return None;
    }
    haystack.windows(needle.len()).position(|w| w == needle)
}

fn parse_size_header(text: &str) -> Option<[i32; 3]> {
    let idx = text.find("size: [")?;
    let rest = &text[idx + 7..];
    let end = rest.find(']')?;
    let mut parts = rest[..end].split(',');
    let x = parts.next()?.trim().parse::<i32>().ok()?;
    let y = parts.next()?.trim().parse::<i32>().ok()?;
    let z = parts.next()?.trim().parse::<i32>().ok()?;
    Some([x, y, z])
}

/// Parse hostile mobs from the SNBT `entities: [...]` block.
pub fn parse_mobs(text: &str) -> Vec<ParsedMob> {
    let mut found = Vec::new();
    let Some(start) = text.find("entities: [") else {
        return found;
    };
    for line in text[start..].lines().skip(1) {
        if line.starts_with(']') {
            break;
        }
        if !line.starts_with("{blockPos: [") {
            continue;
        }
        let Some(pidx) = line.find("pos: [") else {
            continue;
        };
        let prest = &line[pidx + 6..];
        let Some(pend) = prest.find(']') else {
            continue;
        };
        let coords: Vec<&str> = prest[..pend]
            .split(',')
            .map(|s| s.trim().trim_end_matches('d'))
            .collect();
        if coords.len() != 3 {
            continue;
        }
        let Some(nidx) = line.find("nbt: ") else {
            continue;
        };
        let nbt = &line[nidx + 5..];
        // Own entity id is the last `id: "minecraft:..."` in its compound.
        let mut last_id = None;
        let mut s = nbt;
        while let Some(i) = s.find("id: \"minecraft:") {
            let after = &s[i + 15..];
            if let Some(q) = after.find('"') {
                last_id = Some(&after[..q]);
                s = &after[q + 1..];
            } else {
                break;
            }
        }
        let Some(kind) = last_id.and_then(map_mob) else {
            continue;
        };
        let health = extract_health(nbt).unwrap_or("20").to_string();
        found.push(ParsedMob {
            kind,
            x: coords[0].to_string(),
            y: coords[1].to_string(),
            z: coords[2].to_string(),
            health,
        });
    }
    found
}

fn extract_health(nbt: &str) -> Option<&str> {
    let mut s = nbt;
    while let Some(i) = s.find("Health: ") {
        let before_ok = i == 0 || !s.as_bytes()[i - 1].is_ascii_alphanumeric();
        let after = &s[i + 8..];
        if before_ok {
            let end = after.find('f')?;
            let val = &after[..end];
            if !val.is_empty() && val.bytes().all(|b| b.is_ascii_digit() || b == b'.') {
                return Some(val);
            }
        }
        s = after;
    }
    None
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct UnsupportedBlockCount {
    pub block: String,
    pub count: usize,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CorpusManifest {
    pub schema_version: u32,
    pub engine: String,
    pub baseline_sha: String,
    pub baseline_rule_version: String,
    pub baseline_runs: Option<u64>,
    pub total_inputs: usize,
    pub loaded: usize,
    pub skipped: usize,
    pub cache_hits: usize,
    pub cache_misses: usize,
    pub skip_reasons: BTreeMap<String, usize>,
    pub outcomes: BTreeMap<String, usize>,
    pub kinds: BTreeMap<String, usize>,
    pub dropped_items_total: usize,
    pub top_unsupported_blocks: Vec<UnsupportedBlockCount>,
    pub elapsed_ms: u128,
}

enum SceneOutcome {
    Loaded {
        outcome: String,
        kind: String,
        dropped: usize,
        cache_hit: bool,
    },
    Skipped {
        id: String,
        reason_key: &'static str,
        detail: String,
        unsupported_block: Option<String>,
    },
    Error {
        id: String,
        message: String,
    },
}

struct SceneHeader<'a> {
    id: &'a str,
    outcome: &'a str,
    kind: &'a str,
    pass_rule: &'a str,
    baseline_sha: &'a str,
    baseline_rule_version: &'a str,
    size: [i32; 3],
}

fn cache_key(
    baseline_sha: &str,
    baseline_digest: &[u8; 32],
    json_bytes: &[u8],
    snbt_gz_bytes: &[u8],
) -> String {
    let mut h = Sha256::new();
    h.update(b"kindred-scene-v");
    h.update(SCENE_FORMAT_VERSION.to_le_bytes());
    h.update(baseline_sha.as_bytes());
    h.update(baseline_digest);
    h.update(json_bytes);
    h.update(snbt_gz_bytes);
    let digest = h.finalize();
    let mut hex = String::with_capacity(64);
    for b in digest {
        use std::fmt::Write;
        let _ = write!(&mut hex, "{b:02x}");
    }
    hex
}

fn format_scene(
    header: &SceneHeader<'_>,
    data: &SceneJson,
    mobs: &[ParsedMob],
    blocks: &[ParsedBlock],
) -> (String, usize) {
    let mut out = String::with_capacity(512 + blocks.len() * 22);
    use std::fmt::Write;
    let _ = writeln!(out, "id {}", header.id);
    let _ = writeln!(out, "name {}", data.player);
    let _ = writeln!(out, "outcome {}", header.outcome);
    let _ = writeln!(out, "kind {}", header.kind);
    let _ = writeln!(out, "pass_rule {}", header.pass_rule);
    let _ = writeln!(out, "baseline_sha {}", header.baseline_sha);
    let _ = writeln!(
        out,
        "baseline_rule_version {}",
        header.baseline_rule_version
    );
    let _ = writeln!(out, "goal {}", data.goal.as_deref().unwrap_or("NONE"));
    let _ = writeln!(
        out,
        "size {} {} {}",
        header.size[0], header.size[1], header.size[2]
    );
    let _ = writeln!(
        out,
        "origin {} {} {}",
        data.origin[0], data.origin[1], data.origin[2]
    );
    let _ = writeln!(out, "at {} {} {}", data.at[0], data.at[1], data.at[2]);
    let _ = writeln!(out, "health {}", data.health);
    let _ = writeln!(out, "food {}", data.food);
    let _ = writeln!(out, "saturation {}", data.saturation);
    let _ = writeln!(out, "air {}", data.air);
    let _ = writeln!(out, "time {}", data.time_of_day);
    let _ = writeln!(out, "ticks {}", data.ticks);
    let mut dropped = 0usize;
    for slot in &data.inventory {
        if let Some(name) = map_item(&slot.stack.id) {
            let _ = writeln!(out, "item {name} {}", slot.stack.count);
        } else {
            dropped += 1;
        }
    }
    let _ = writeln!(out, "dropped {dropped}");
    for m in mobs {
        let _ = writeln!(out, "mob {} {} {} {} {}", m.kind, m.x, m.y, m.z, m.health);
    }
    for b in blocks {
        let _ = writeln!(out, "block {} {} {} {}", b.x, b.y, b.z, b.sim_name);
    }
    (out, dropped)
}

#[derive(Debug, Clone)]
pub struct ImportOptions {
    pub root: PathBuf,
    pub out: Option<PathBuf>,
    pub cache: Option<PathBuf>,
    pub baseline: Option<PathBuf>,
    pub scenes: Vec<String>,
    pub seed: Option<String>,
    pub jobs: Option<usize>,
}

pub fn run_import(opts: &ImportOptions) -> Result<CorpusManifest, String> {
    let t0 = Instant::now();
    let corpus = opts.root.join("companion-server-adapter/src/corpus");
    let meta_dir = corpus.join("resources/data/kindred_corpus/gametest/corpus");
    let struct_dir = corpus.join("structures");
    let baseline_path = opts
        .baseline
        .clone()
        .unwrap_or_else(|| opts.root.join("tools/corpus/baseline.json"));
    let baseline_bytes = read_bounded(&baseline_path, MAX_JSON_BYTES)?;
    let baseline_digest: [u8; 32] = Sha256::digest(&baseline_bytes).into();
    let baseline = load_baseline(&baseline_path)?;

    if let Some(out) = &opts.out {
        fs::create_dir_all(out).map_err(|e| format!("create {}: {e}", out.display()))?;
    }
    if let Some(cache) = &opts.cache {
        fs::create_dir_all(cache).map_err(|e| format!("create {}: {e}", cache.display()))?;
    }

    let mut entries: Vec<PathBuf> = fs::read_dir(&meta_dir)
        .map_err(|e| format!("read_dir {}: {e}", meta_dir.display()))?
        .filter_map(|e| e.ok().map(|x| x.path()))
        .filter(|p| p.extension().and_then(|e| e.to_str()) == Some("json"))
        .collect();
    entries.sort();

    let wanted: Option<HashSet<&str>> = if opts.scenes.is_empty() {
        None
    } else {
        Some(opts.scenes.iter().map(|s| s.as_str()).collect())
    };

    let process = |entry: &PathBuf| -> Option<SceneOutcome> {
        let id = entry.file_stem()?.to_str()?.to_string();
        if let Some(set) = &wanted {
            if !set.contains(id.as_str()) {
                return None;
            }
        }
        let json_bytes = match read_bounded(entry, MAX_JSON_BYTES) {
            Ok(b) => b,
            Err(e) => return Some(SceneOutcome::Error { id, message: e }),
        };
        let raw_val: serde_json::Value = match serde_json::from_slice(&json_bytes) {
            Ok(v) => v,
            Err(e) => {
                return Some(SceneOutcome::Error {
                    id,
                    message: format!("invalid JSON: {e}"),
                })
            }
        };
        if raw_val.get("fixture").is_some() {
            return Some(SceneOutcome::Skipped {
                id,
                reason_key: "staged_fixture",
                detail: "a staged fixture, not a replay".to_string(),
                unsupported_block: None,
            });
        }
        let data: SceneJson = match serde_json::from_value(raw_val) {
            Ok(d) => d,
            Err(e) => {
                return Some(SceneOutcome::Error {
                    id,
                    message: format!("invalid JSON: {e}"),
                })
            }
        };
        if let Some(seed) = &opts.seed {
            let scene_seed = data.corpus.as_ref().and_then(|c| c.seed.as_deref());
            if scene_seed != Some(seed.as_str()) {
                return None;
            }
        }
        let struct_path = struct_dir.join(format!("{id}.snbt.gz"));
        if !struct_path.exists() {
            return Some(SceneOutcome::Skipped {
                id,
                reason_key: "no_ground",
                detail: "no ground captured".to_string(),
                unsupported_block: None,
            });
        }
        let snbt_gz = match read_bounded(&struct_path, MAX_SNBT_BYTES) {
            Ok(b) => b,
            Err(e) => return Some(SceneOutcome::Error { id, message: e }),
        };

        let outcome = baseline
            .scenes
            .get(&id)
            .cloned()
            .unwrap_or_else(|| "unknown".to_string());
        let kind = scene_kind(&data).to_string();

        // Check content-addressed cache if configured.
        let mut cache_hit = false;
        let digest = opts
            .cache
            .as_ref()
            .map(|_| cache_key(&baseline.sha, &baseline_digest, &json_bytes, &snbt_gz));
        let cached_content: Option<String> = if let (Some(cache), Some(d)) = (&opts.cache, &digest)
        {
            let p = cache.join(format!("{d}.scene"));
            if p.exists() {
                fs::read_to_string(&p).ok().inspect(|_| {
                    cache_hit = true;
                })
            } else {
                None
            }
        } else {
            None
        };

        let (scene_text, dropped) = if let Some(text) = cached_content {
            let dropped = text
                .lines()
                .find_map(|l| l.strip_prefix("dropped "))
                .and_then(|v| v.parse::<usize>().ok())
                .unwrap_or(0);
            (text, dropped)
        } else {
            let snbt_text = match read_gzip_bounded(&struct_path, MAX_SNBT_BYTES) {
                Ok(t) => t,
                Err(e) => return Some(SceneOutcome::Error { id, message: e }),
            };
            let (size, blocks) = match parse_snbt_blocks(&snbt_text) {
                Ok(res) => res,
                Err(reason) => {
                    let ub = reason.strip_prefix("holds ").map(|s| {
                        s.split('[')
                            .next()
                            .unwrap_or(s)
                            .split('{')
                            .next()
                            .unwrap_or(s)
                            .to_string()
                    });
                    return Some(SceneOutcome::Skipped {
                        id,
                        reason_key: "unsupported_block",
                        detail: reason,
                        unsupported_block: ub,
                    });
                }
            };
            let mobs = parse_mobs(&snbt_text);
            let prule = pass_rule(&data);
            let brule = baseline_rule_version(&baseline.sha);
            let header = SceneHeader {
                id: &id,
                outcome: &outcome,
                kind: &kind,
                pass_rule: prule,
                baseline_sha: &baseline.sha,
                baseline_rule_version: brule,
                size,
            };
            let (text, dropped) = format_scene(&header, &data, &mobs, &blocks);
            if let (Some(cache), Some(d)) = (&opts.cache, &digest) {
                let target = cache.join(format!("{d}.scene"));
                let tmp = cache.join(format!("{d}.tmp-{}", std::process::id()));
                if fs::write(&tmp, &text).is_ok() {
                    let _ = fs::rename(&tmp, &target);
                }
            }
            (text, dropped)
        };

        if let Some(out) = &opts.out {
            let dest = out.join(format!("{id}.scene"));
            if let Err(e) = fs::write(&dest, &scene_text) {
                return Some(SceneOutcome::Error {
                    id,
                    message: format!("write {}: {e}", dest.display()),
                });
            }
        }
        Some(SceneOutcome::Loaded {
            outcome,
            kind,
            dropped,
            cache_hit,
        })
    };

    let results: Vec<SceneOutcome> = if let Some(n) = opts.jobs {
        let pool = rayon::ThreadPoolBuilder::new()
            .num_threads(n.max(1))
            .build()
            .map_err(|e| format!("build thread pool: {e}"))?;
        pool.install(|| entries.par_iter().filter_map(process).collect())
    } else {
        entries.par_iter().filter_map(process).collect()
    };

    let mut loaded = 0usize;
    let mut cache_hits = 0usize;
    let mut cache_misses = 0usize;
    let mut dropped_items_total = 0usize;
    let mut skip_reasons = BTreeMap::new();
    let mut outcomes = BTreeMap::new();
    let mut kinds = BTreeMap::new();
    let mut skipped_lines = Vec::new();
    let mut unsupported: HashMap<String, usize> = HashMap::new();
    let mut errors = Vec::new();

    for res in results {
        match res {
            SceneOutcome::Loaded {
                outcome,
                kind,
                dropped,
                cache_hit,
                ..
            } => {
                loaded += 1;
                if cache_hit {
                    cache_hits += 1;
                } else {
                    cache_misses += 1;
                }
                dropped_items_total += dropped;
                *outcomes.entry(outcome).or_insert(0) += 1;
                *kinds.entry(kind).or_insert(0) += 1;
            }
            SceneOutcome::Skipped {
                id,
                reason_key,
                detail,
                unsupported_block,
            } => {
                *skip_reasons.entry(reason_key.to_string()).or_insert(0) += 1;
                if let Some(b) = unsupported_block {
                    *unsupported.entry(b).or_insert(0) += 1;
                }
                skipped_lines.push(format!("{id}: {detail}\n"));
            }
            SceneOutcome::Error { id, message } => {
                errors.push(format!("{id}: {message}"));
            }
        }
    }
    if !errors.is_empty() {
        return Err(format!(
            "{} scene error(s), first: {}",
            errors.len(),
            errors[0]
        ));
    }

    skipped_lines.sort();
    let mut top_unsupported: Vec<UnsupportedBlockCount> = unsupported
        .into_iter()
        .map(|(block, count)| UnsupportedBlockCount { block, count })
        .collect();
    top_unsupported.sort_by(|a, b| b.count.cmp(&a.count).then_with(|| a.block.cmp(&b.block)));
    top_unsupported.truncate(25);

    let skipped = skipped_lines.len();
    let baseline_rule = baseline_rule_version(&baseline.sha).to_string();
    let manifest = CorpusManifest {
        schema_version: 2,
        engine: "rust-kindred-replay".to_string(),
        baseline_sha: baseline.sha,
        baseline_rule_version: baseline_rule,
        baseline_runs: baseline.runs,
        total_inputs: loaded + skipped,
        loaded,
        skipped,
        cache_hits,
        cache_misses,
        skip_reasons,
        outcomes,
        kinds,
        dropped_items_total,
        top_unsupported_blocks: top_unsupported,
        elapsed_ms: t0.elapsed().as_millis(),
    };

    if let Some(out) = &opts.out {
        fs::write(out.join("skipped.txt"), skipped_lines.concat())
            .map_err(|e| format!("write skipped.txt: {e}"))?;
        let json = serde_json::to_string_pretty(&manifest)
            .map_err(|e| format!("serialize manifest: {e}"))?;
        fs::write(out.join("manifest.json"), format!("{json}\n"))
            .map_err(|e| format!("write manifest.json: {e}"))?;
    }
    Ok(manifest)
}

#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct SceneInspection {
    pub id: String,
    pub player: String,
    pub goal: String,
    pub outcome: String,
    pub kind: String,
    pub pass_rule: String,
    pub baseline_sha: String,
    pub baseline_rule_version: String,
    pub seed: Option<String>,
    pub run: Option<String>,
    pub class: Option<String>,
    pub ticks: i64,
    pub health: f64,
    pub food: i32,
    pub dropped_items: usize,
    pub mob_count: usize,
    pub loadable: bool,
    pub skip_reason: Option<String>,
    pub geometry: Option<GeometryDiagnostics>,
    pub reproduce_command: String,
}

pub fn inspect_scene(root: &Path, id: &str) -> Result<SceneInspection, String> {
    let corpus = root.join("companion-server-adapter/src/corpus");
    let meta_path = corpus
        .join("resources/data/kindred_corpus/gametest/corpus")
        .join(format!("{id}.json"));
    let data: SceneJson = serde_json::from_slice(&read_bounded(&meta_path, MAX_JSON_BYTES)?)
        .map_err(|e| format!("parse {}: {e}", meta_path.display()))?;
    let baseline = load_baseline(&root.join("tools/corpus/baseline.json"))?;
    let outcome = baseline
        .scenes
        .get(id)
        .cloned()
        .unwrap_or_else(|| "unknown".to_string());
    let kind = scene_kind(&data).to_string();
    let prule = pass_rule(&data).to_string();
    let brule = baseline_rule_version(&baseline.sha).to_string();
    let dropped_items = data
        .inventory
        .iter()
        .filter(|s| map_item(&s.stack.id).is_none())
        .count();

    let struct_path = corpus.join("structures").join(format!("{id}.snbt.gz"));
    let (loadable, skip_reason, mob_count, geometry) = if data.fixture.is_some() {
        (false, Some("staged fixture".to_string()), 0, None)
    } else if !struct_path.exists() {
        (false, Some("no ground captured".to_string()), 0, None)
    } else {
        let snbt = read_gzip_bounded(&struct_path, MAX_SNBT_BYTES)?;
        let mob_count = parse_mobs(&snbt).len();
        match parse_snbt_blocks(&snbt) {
            Ok((size, blocks)) => {
                let mut grid =
                    VoxelGrid::new(size[0] as usize, size[1] as usize, size[2] as usize)?;
                for b in &blocks {
                    if let Some(blk) = Block::from_sim_name(b.sim_name) {
                        grid.set(b.x, b.y, b.z, blk);
                    }
                }
                let diag = grid.analyze_player(data.at);
                (true, None, mob_count, Some(diag))
            }
            Err(reason) => (false, Some(reason), mob_count, None),
        }
    };

    Ok(SceneInspection {
        id: id.to_string(),
        player: data.player,
        goal: data.goal.unwrap_or_else(|| "NONE".to_string()),
        outcome,
        kind,
        pass_rule: prule,
        baseline_sha: baseline.sha,
        baseline_rule_version: brule,
        seed: data.corpus.as_ref().and_then(|c| c.seed.clone()),
        run: data.corpus.as_ref().and_then(|c| c.run.clone()),
        class: data.corpus.as_ref().and_then(|c| c.class.clone()),
        ticks: data.ticks,
        health: data.health,
        food: data.food,
        dropped_items,
        mob_count,
        loadable,
        skip_reason,
        geometry,
        reproduce_command: format!("tools/rust/target/release/kindred replay --scene {id}"),
    })
}

/// Build a `VoxelGrid` from a single corpus scene for benchmarking M-06k sight sweeps.
pub fn load_scene_grid(root: &Path, id: &str) -> Result<(VoxelGrid, [f64; 3]), String> {
    let corpus = root.join("companion-server-adapter/src/corpus");
    let meta_path = corpus
        .join("resources/data/kindred_corpus/gametest/corpus")
        .join(format!("{id}.json"));
    let data: SceneJson = serde_json::from_slice(&read_bounded(&meta_path, MAX_JSON_BYTES)?)
        .map_err(|e| format!("parse {}: {e}", meta_path.display()))?;
    let snbt = read_gzip_bounded(
        &corpus.join("structures").join(format!("{id}.snbt.gz")),
        MAX_SNBT_BYTES,
    )?;
    let (size, blocks) = parse_snbt_blocks(&snbt)?;
    let mut grid = VoxelGrid::new(size[0] as usize, size[1] as usize, size[2] as usize)?;
    for b in &blocks {
        if let Some(blk) = Block::from_sim_name(b.sim_name) {
            grid.set(b.x, b.y, b.z, blk);
        }
    }
    Ok((grid, data.at))
}

/// Load an exported `.scene` file directly into a persistent `VoxelGrid` and `SimConfig`.
/// When `full_world` is true (used for differential trace replay), allocates the exact 128x192x128
/// `SimWorld` bounds (`origin = (0, -64, 0)`) so mutations anywhere in the world stay valid.
pub fn load_scene_for_engine(
    scene_path: &Path,
    full_world: bool,
) -> Result<(kindred_sim::VoxelGrid, kindred_sim::engine::SimConfig, String), String> {
    const CORNER: i32 = 48;
    let text = fs::read_to_string(scene_path)
        .map_err(|e| format!("read {}: {e}", scene_path.display()))?;
    let mut fields = HashMap::<&str, &str>::new();
    let mut blocks = Vec::<(i32, i32, i32, Block)>::new();
    let mut oy = 0i32;
    let mut chest_tier = 0i32;
    for line in text.lines() {
        let Some((k, v)) = line.split_once(' ') else {
            continue;
        };
        match k {
            "origin" => {
                let parts: Vec<&str> = v.split_whitespace().collect();
                if parts.len() >= 2 {
                    oy = parts[1].parse().unwrap_or(0);
                }
            }
            "block" => {
                let parts: Vec<&str> = v.split_whitespace().collect();
                if parts.len() == 4 {
                    if let (Ok(x), Ok(y), Ok(z), Some(b)) = (
                        parts[0].parse::<i32>(),
                        parts[1].parse::<i32>(),
                        parts[2].parse::<i32>(),
                        Block::from_sim_name(parts[3]),
                    ) {
                        blocks.push((CORNER + x, oy + y, CORNER + z, b));
                    }
                }
            }
            "item" => {
                if v.starts_with("iron_chestplate ") {
                    chest_tier = 3;
                }
            }
            _ => {
                fields.insert(k, v);
            }
        }
    }
    let at_parts: Vec<f64> = fields
        .get("at")
        .ok_or("missing at")?
        .split_whitespace()
        .filter_map(|s| s.parse::<f64>().ok())
        .collect();
    if at_parts.len() != 3 {
        return Err("bad at field".into());
    }
    let sx = CORNER as f64 + at_parts[0];
    let sy = oy as f64 + at_parts[1];
    let sz = CORNER as f64 + at_parts[2];
    let (start_x, start_y, start_z) = (sx.floor() as i32, sy.floor() as i32, sz.floor() as i32);

    let (origin_x, origin_y, origin_z, mut grid) = if full_world {
        let mut g = kindred_sim::VoxelGrid::new(128, 192, 128)?;
        for gz in 0..128 {
            for gx in 0..128 {
                g.set(gx, 0, gz, Block::Bedrock);
            }
        }
        (0, kindred_sim::engine::MIN_Y, 0, g)
    } else {
        let mut min_x = start_x;
        let mut max_x = start_x;
        let mut min_y = start_y - 2;
        let mut max_y = start_y + 2;
        let mut min_z = start_z;
        let mut max_z = start_z;
        for &(bx, by, bz, _) in &blocks {
            min_x = min_x.min(bx);
            max_x = max_x.max(bx);
            min_y = min_y.min(by);
            max_y = max_y.max(by);
            min_z = min_z.min(bz);
            max_z = max_z.max(bz);
        }
        let gx = (max_x - min_x + 1).max(1) as usize;
        let gy = (max_y - min_y + 1).max(1) as usize;
        let gz = (max_z - min_z + 1).max(1) as usize;
        (min_x, min_y, min_z, kindred_sim::VoxelGrid::new(gx, gy, gz)?)
    };
    for (bx, by, bz, b) in blocks {
        grid.set(bx - origin_x, by - origin_y, bz - origin_z, b);
    }

    let id = fields.get("id").copied().unwrap_or("scene").to_string();
    let outcome = fields.get("outcome").copied().unwrap_or("unknown").to_string();
    let cfg = kindred_sim::engine::SimConfig {
        id,
        kind: fields.get("kind").copied().unwrap_or("unknown").to_string(),
        origin_x,
        origin_y,
        origin_z,
        start_x,
        start_y,
        start_z,
        track_x: sx,
        track_y: sy,
        track_z: sz,
        health: fields.get("health").and_then(|v| v.parse().ok()).unwrap_or(20.0),
        food: fields.get("food").and_then(|v| v.parse().ok()).unwrap_or(20),
        saturation: fields
            .get("saturation")
            .and_then(|v| v.parse().ok())
            .unwrap_or(5.0),
        air: fields.get("air").and_then(|v| v.parse().ok()).unwrap_or(300),
        chest_tier,
        start_tick: fields.get("time").and_then(|v| v.parse().ok()).unwrap_or(0),
        budget: fields.get("ticks").and_then(|v| v.parse().ok()).unwrap_or(1200),
    };
    Ok((grid, cfg, outcome))
}

#[derive(Debug, Clone, Deserialize, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct VerdictMetrics {
    pub comparable: usize,
    pub unavailable: usize,
    pub agree: usize,
    pub agreement_rate: Option<f64>,
    pub false_pass: usize,
    pub false_fail: usize,
    #[serde(default)]
    pub false_passes: Vec<String>,
}

#[derive(Debug, Clone, Deserialize, Serialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct SceneRecord {
    pub game: String,
    pub kind: String,
    pub verdict: String,
    pub survival_pass: bool,
    pub deaths: i32,
    #[serde(default)]
    pub baseline_rule_version: Option<String>,
}

impl SceneRecord {
    fn is_comparable_game(&self) -> bool {
        self.game == "pass" || self.game == "fail"
    }

    fn is_decided_verdict(&self) -> bool {
        self.verdict != "UNAVAILABLE" && self.verdict != "RUNNING"
    }

    fn agrees(&self) -> bool {
        let v_pass = matches!(self.verdict.as_str(), "ALIVE" | "OUT" | "GAINED");
        (self.game == "pass") == v_pass
    }
}

#[derive(Debug, Clone, Deserialize, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct SimReport {
    pub schema_version: u32,
    #[serde(default)]
    pub baseline_rule_version: Option<String>,
    pub loaded: usize,
    pub played: usize,
    pub errored: usize,
    pub sim_pass: usize,
    pub sim_fail: usize,
    pub comparable: usize,
    pub intermittent: usize,
    pub unknown: usize,
    pub agree: usize,
    pub agreement_rate: Option<f64>,
    pub false_pass: usize,
    pub false_fail: usize,
    pub dropped_items: usize,
    #[serde(default)]
    pub false_passes: Vec<String>,
    #[serde(default)]
    pub verdict_metrics: Option<VerdictMetrics>,
    #[serde(default)]
    pub scenes: BTreeMap<String, SceneRecord>,
}

#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct PairedSceneDiff {
    pub incompatible_baseline: bool,
    pub matched_cohort_size: usize,
    pub matched_cohort_agree_base: usize,
    pub matched_cohort_agree_cand: usize,
    pub matched_cohort_rate_delta: Option<f64>,
    pub fixed_failures: Vec<String>,
    pub introduced_failures: Vec<String>,
    pub unchanged: usize,
    pub newly_supported: Vec<String>,
    pub lost_coverage: Vec<String>,
    pub newly_unavailable: Vec<String>,
    pub changed_baseline_labels: Vec<String>,
    pub changed_semantics: Vec<String>,
}

#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct ReportDiff {
    pub played_delta: isize,
    pub comparable_delta: isize,
    pub agree_delta: isize,
    pub agreement_rate_delta: Option<f64>,
    pub false_pass_delta: isize,
    pub false_fail_delta: isize,
    pub new_false_passes_set_diff: Vec<String>,
    pub fixed_false_passes_set_diff: Vec<String>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub verdict_agree_delta: Option<isize>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub verdict_unavailable_delta: Option<isize>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub verdict_false_pass_delta: Option<isize>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub verdict_false_fail_delta: Option<isize>,
    #[serde(skip_serializing_if = "Option::is_none")]
    pub paired: Option<PairedSceneDiff>,
}

pub fn compare_reports(base_path: &Path, cand_path: &Path) -> Result<ReportDiff, String> {
    let base: SimReport = serde_json::from_slice(&read_bounded(base_path, MAX_JSON_BYTES)?)
        .map_err(|e| format!("parse {}: {e}", base_path.display()))?;
    let cand: SimReport = serde_json::from_slice(&read_bounded(cand_path, MAX_JSON_BYTES)?)
        .map_err(|e| format!("parse {}: {e}", cand_path.display()))?;
    let bset: HashSet<&str> = base.false_passes.iter().map(|s| s.as_str()).collect();
    let cset: HashSet<&str> = cand.false_passes.iter().map(|s| s.as_str()).collect();
    let mut new_fp: Vec<String> = cset.difference(&bset).map(|s| s.to_string()).collect();
    let mut fixed_fp: Vec<String> = bset.difference(&cset).map(|s| s.to_string()).collect();
    new_fp.sort();
    fixed_fp.sort();
    let rate_delta = match (base.agreement_rate, cand.agreement_rate) {
        (Some(a), Some(b)) => Some(b - a),
        _ => None,
    };
    let (v_agree, v_unavail, v_fp, v_ff) = match (&base.verdict_metrics, &cand.verdict_metrics) {
        (Some(bv), Some(cv)) => (
            Some(cv.agree as isize - bv.agree as isize),
            Some(cv.unavailable as isize - bv.unavailable as isize),
            Some(cv.false_pass as isize - bv.false_pass as isize),
            Some(cv.false_fail as isize - bv.false_fail as isize),
        ),
        _ => (None, None, None, None),
    };

    let paired = if !base.scenes.is_empty() && !cand.scenes.is_empty() {
        let mut all_ids: Vec<&String> = base
            .scenes
            .keys()
            .chain(cand.scenes.keys())
            .collect::<std::collections::BTreeSet<_>>()
            .into_iter()
            .collect();
        all_ids.sort();
        let mut fixed_failures = Vec::new();
        let mut introduced_failures = Vec::new();
        let mut unchanged = 0usize;
        let mut newly_supported = Vec::new();
        let mut lost_coverage = Vec::new();
        let mut newly_unavailable = Vec::new();
        let mut changed_baseline_labels = Vec::new();
        let mut changed_semantics = Vec::new();
        let mut cohort_size = 0usize;
        let mut cohort_base_agree = 0usize;
        let mut cohort_cand_agree = 0usize;

        for id in all_ids {
            match (base.scenes.get(id), cand.scenes.get(id)) {
                (None, Some(_)) => newly_supported.push(id.clone()),
                (Some(_), None) => lost_coverage.push(id.clone()),
                (Some(b), Some(c)) => {
                    if b.game != c.game {
                        changed_baseline_labels.push(id.clone());
                        continue;
                    }
                    if b.kind != c.kind || b.baseline_rule_version != c.baseline_rule_version {
                        changed_semantics.push(id.clone());
                        continue;
                    }
                    if !b.is_comparable_game() {
                        unchanged += 1;
                        continue;
                    }
                    if b.is_decided_verdict() && !c.is_decided_verdict() {
                        newly_unavailable.push(id.clone());
                        continue;
                    }
                    if b.is_decided_verdict() && c.is_decided_verdict() {
                        cohort_size += 1;
                        let ba = b.agrees();
                        let ca = c.agrees();
                        if ba {
                            cohort_base_agree += 1;
                        }
                        if ca {
                            cohort_cand_agree += 1;
                        }
                        match (ba, ca) {
                            (false, true) => fixed_failures.push(id.clone()),
                            (true, false) => introduced_failures.push(id.clone()),
                            _ => unchanged += 1,
                        }
                    } else {
                        unchanged += 1;
                    }
                }
                (None, None) => {}
            }
        }
        let cohort_delta = if cohort_size > 0 {
            Some((cohort_cand_agree as f64 - cohort_base_agree as f64) / cohort_size as f64)
        } else {
            None
        };
        Some(PairedSceneDiff {
            incompatible_baseline: base.baseline_rule_version != cand.baseline_rule_version,
            matched_cohort_size: cohort_size,
            matched_cohort_agree_base: cohort_base_agree,
            matched_cohort_agree_cand: cohort_cand_agree,
            matched_cohort_rate_delta: cohort_delta,
            fixed_failures,
            introduced_failures,
            unchanged,
            newly_supported,
            lost_coverage,
            newly_unavailable,
            changed_baseline_labels,
            changed_semantics,
        })
    } else {
        None
    };

    Ok(ReportDiff {
        played_delta: cand.played as isize - base.played as isize,
        comparable_delta: cand.comparable as isize - base.comparable as isize,
        agree_delta: cand.agree as isize - base.agree as isize,
        agreement_rate_delta: rate_delta,
        false_pass_delta: cand.false_pass as isize - base.false_pass as isize,
        false_fail_delta: cand.false_fail as isize - base.false_fail as isize,
        new_false_passes_set_diff: new_fp,
        fixed_false_passes_set_diff: fixed_fp,
        verdict_agree_delta: v_agree,
        verdict_unavailable_delta: v_unavail,
        verdict_false_pass_delta: v_fp,
        verdict_false_fail_delta: v_ff,
        paired,
    })
}

pub fn load_report(path: &Path) -> Result<SimReport, String> {
    serde_json::from_slice(&read_bounded(path, MAX_JSON_BYTES)?)
        .map_err(|e| format!("parse {}: {e}", path.display()))
}

pub fn io_err(e: io::Error) -> String {
    e.to_string()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn block_and_item_mapping_parity() {
        assert_eq!(
            map_block("minecraft:deepslate_iron_ore{x:1}"),
            Some("IRON_ORE")
        );
        assert_eq!(map_block("minecraft:oak_log[axis=y]"), Some("LOG"));
        assert_eq!(map_block("minecraft:snow[layers=1]"), Some("AIR"));
        assert_eq!(map_block("minecraft:snow[layers=3]"), None);
        assert_eq!(map_block("minecraft:magma_block"), Some("MAGMA"));
        assert_eq!(map_block("minecraft:bamboo[age=1]"), Some("BAMBOO"));
        assert_eq!(map_block("minecraft:chain[axis=y]"), Some("CHAIN"));
        assert_eq!(
            map_block("minecraft:pointed_dripstone[thickness=tip]"),
            Some("DRIPSTONE")
        );
        assert_eq!(map_block("minecraft:netherrack"), Some("NETHERRACK"));
        assert_eq!(map_block("minecraft:oak_fence[east=true]"), Some("FENCE"));
        assert_eq!(map_block("minecraft:oak_fence_gate"), None);
        assert_eq!(map_block("minecraft:basalt[axis=y]"), Some("BASALT"));
        assert_eq!(map_block("minecraft:big_dripleaf_stem"), None);
        assert_eq!(map_block("minecraft:cobweb"), Some("COBWEB"));
        assert_eq!(map_block("minecraft:melon"), Some("MELON"));
        assert_eq!(map_block("minecraft:blackstone"), Some("BLACKSTONE"));
        assert_eq!(
            map_block("minecraft:nether_quartz_ore"),
            Some("QUARTZ_ORE")
        );
        assert_eq!(map_block("minecraft:ice"), Some("ICE"));
        assert_eq!(map_block("minecraft:spawner"), None);
        assert_eq!(map_item("minecraft:cooked_porkchop"), Some("cooked_meat"));
        assert_eq!(map_item("minecraft:sand"), Some("dirt"));
        assert_eq!(map_item("minecraft:charcoal"), Some("coal"));
        assert_eq!(map_item("minecraft:lapis_lazuli"), None);
    }

    #[test]
    fn preserves_exact_kind_and_baseline_rule_version() {
        assert_eq!(scene_kind_value(Some("spell")), "spell");
        assert_eq!(scene_kind_value(Some("death")), "death");
        assert_eq!(scene_kind_value(Some("respawn")), "respawn");
        assert_eq!(scene_kind_value(None), "unknown");
        assert_eq!(
            pass_rule_value(Some("out within 3600 ticks: its goal gains something")),
            "spell_out_or_gain"
        );
        assert_eq!(
            pass_rule_value(Some("out within 3600 ticks: moved more than 8 blocks")),
            "spell_out_or_moved"
        );
        assert_eq!(
            pass_rule_value(Some("alive at the end of 1200 ticks")),
            "alive_at_end"
        );
        assert_eq!(baseline_rule_version("9dfe82cf"), "pre_f27a21_f27a22");
        assert_eq!(baseline_rule_version("deadbeef"), "unknown");
    }

    #[test]
    fn snbt_block_and_mob_parsing() {
        let snbt = r#"{
size: [3, 4, 5],
data: [
{pos: [0, 0, 0], state: "minecraft:stone"},
{pos: [1, 1, 2], state: "minecraft:air"},
{pos: [-1, 2, 0], state: "minecraft:lava{level:6}"},
],
entities: [
{blockPos: [1, 1, 1], pos: [1.5d, 2.0d, 3.25d], nbt: {HandItems: [{id: "minecraft:iron_sword"}], Health: 14.5f, id: "minecraft:zombie"}}
]
}"#;
        let (size, blocks) = parse_snbt_blocks(snbt).unwrap();
        assert_eq!(size, [3, 4, 5]);
        assert_eq!(blocks.len(), 2);
        assert_eq!(blocks[1].x, -1);
        assert_eq!(blocks[1].sim_name, "LAVA");
        let mobs = parse_mobs(snbt);
        assert_eq!(mobs.len(), 1);
        assert_eq!(mobs[0].kind, "zombie");
        assert_eq!(mobs[0].health, "14.5");
        assert_eq!(mobs[0].x, "1.5");
    }

    #[test]
    fn report_diff_paired_scene_categories_and_incompatible_baseline() {
        let dir = std::env::temp_dir().join(format!("kindred_diff_test_{}", std::process::id()));
        let _ = fs::create_dir_all(&dir);
        let b = dir.join("base.json");
        let c = dir.join("cand.json");
        let rec = |game: &str, kind: &str, verdict: &str, sp: bool, era: &str| SceneRecord {
            game: game.into(),
            kind: kind.into(),
            verdict: verdict.into(),
            survival_pass: sp,
            deaths: if sp { 0 } else { 1 },
            baseline_rule_version: Some(era.into()),
        };
        let mut bs = BTreeMap::new();
        bs.insert(
            "fixed".into(),
            rec("fail", "death", "ALIVE", true, "pre_f27a21_f27a22"),
        );
        bs.insert(
            "regressed".into(),
            rec("pass", "death", "ALIVE", true, "pre_f27a21_f27a22"),
        );
        bs.insert(
            "dropped".into(),
            rec("fail", "death", "ALIVE", true, "pre_f27a21_f27a22"),
        );
        bs.insert(
            "became_unavail".into(),
            rec("fail", "spell", "OUT", true, "pre_f27a21_f27a22"),
        );
        bs.insert(
            "relabelled".into(),
            rec("pass", "death", "ALIVE", true, "pre_f27a21_f27a22"),
        );
        bs.insert(
            "intermittent".into(),
            rec("intermittent", "death", "ALIVE", true, "pre_f27a21_f27a22"),
        );

        let mut cs = BTreeMap::new();
        cs.insert(
            "fixed".into(),
            rec("fail", "death", "FAILED", false, "pre_f27a21_f27a22"),
        );
        cs.insert(
            "regressed".into(),
            rec("pass", "death", "FAILED", false, "pre_f27a21_f27a22"),
        );
        cs.insert(
            "added".into(),
            rec("pass", "death", "ALIVE", true, "pre_f27a21_f27a22"),
        );
        cs.insert(
            "became_unavail".into(),
            rec("fail", "spell", "UNAVAILABLE", true, "pre_f27a21_f27a22"),
        );
        cs.insert(
            "relabelled".into(),
            rec("fail", "death", "ALIVE", true, "pre_f27a21_f27a22"),
        );
        cs.insert(
            "intermittent".into(),
            rec("intermittent", "death", "FAILED", false, "pre_f27a21_f27a22"),
        );

        let base = SimReport {
            schema_version: 3,
            baseline_rule_version: Some("pre_f27a21_f27a22".into()),
            loaded: 6,
            played: 6,
            errored: 0,
            sim_pass: 5,
            sim_fail: 1,
            comparable: 5,
            intermittent: 1,
            unknown: 0,
            agree: 2,
            agreement_rate: Some(0.4),
            false_pass: 3,
            false_fail: 0,
            dropped_items: 0,
            false_passes: vec!["fixed".into(), "dropped".into(), "became_unavail".into()],
            verdict_metrics: Some(VerdictMetrics {
                comparable: 5,
                unavailable: 0,
                agree: 2,
                agreement_rate: Some(0.4),
                false_pass: 3,
                false_fail: 0,
                false_passes: vec!["fixed".into(), "dropped".into(), "became_unavail".into()],
            }),
            scenes: bs,
        };
        let cand = SimReport {
            baseline_rule_version: Some("f27a22".into()),
            loaded: 6,
            played: 6,
            agree: 3,
            agreement_rate: Some(0.6),
            false_pass: 1,
            false_fail: 1,
            false_passes: vec!["relabelled".into()],
            verdict_metrics: Some(VerdictMetrics {
                comparable: 4,
                unavailable: 1,
                agree: 2,
                agreement_rate: Some(0.5),
                false_pass: 1,
                false_fail: 1,
                false_passes: vec!["relabelled".into()],
            }),
            scenes: cs,
            ..base.clone()
        };
        fs::write(&b, serde_json::to_vec(&base).unwrap()).unwrap();
        fs::write(&c, serde_json::to_vec(&cand).unwrap()).unwrap();
        let diff = compare_reports(&b, &c).unwrap();
        let p = diff.paired.expect("paired diff present");
        assert!(p.incompatible_baseline);
        assert_eq!(p.fixed_failures, vec!["fixed".to_string()]);
        assert_eq!(p.introduced_failures, vec!["regressed".to_string()]);
        assert_eq!(p.lost_coverage, vec!["dropped".to_string()]);
        assert_eq!(p.newly_supported, vec!["added".to_string()]);
        assert_eq!(p.newly_unavailable, vec!["became_unavail".to_string()]);
        assert_eq!(p.changed_baseline_labels, vec!["relabelled".to_string()]);
        // Only "fixed" and "regressed" form the strictly matched comparable cohort.
        assert_eq!(p.matched_cohort_size, 2);
        assert_eq!(p.matched_cohort_agree_base, 1);
        assert_eq!(p.matched_cohort_agree_cand, 1);
        assert_eq!(p.matched_cohort_rate_delta, Some(0.0));
        // Cache key changes when baseline bytes change even with identical sha string.
        let k1 = cache_key("9dfe82cf", &Sha256::digest(b"a").into(), b"j", b"s");
        let k2 = cache_key("9dfe82cf", &Sha256::digest(b"b").into(), b"j", b"s");
        assert_ne!(k1, k2);
        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn real_repo_corpus_parity_matches_python_baseline() {
        let root = Path::new(env!("CARGO_MANIFEST_DIR")).join("../../../..");
        assert!(root.join("tools/corpus/baseline.json").exists());
        let manifest = run_import(&ImportOptions {
            root,
            out: None,
            cache: None,
            baseline: None,
            scenes: vec![],
            seed: None,
            jobs: Some(2),
        })
        .unwrap();
        assert_eq!(manifest.schema_version, 2);
        assert_eq!(manifest.baseline_rule_version, "pre_f27a21_f27a22");
        assert_eq!(manifest.loaded, 358);
        assert_eq!(manifest.skipped, 140);
        assert_eq!(manifest.baseline_sha, "9dfe82cf");
        assert_eq!(manifest.outcomes.get("pass"), Some(&214));
        assert_eq!(manifest.outcomes.get("fail"), Some(&48));
        assert_eq!(manifest.outcomes.get("intermittent"), Some(&94));
        assert_eq!(manifest.outcomes.get("unknown"), Some(&2));
        assert_eq!(manifest.kinds.get("death"), Some(&243));
        assert_eq!(manifest.kinds.get("respawn"), Some(&3));
        assert_eq!(manifest.kinds.get("spell"), Some(&112));
        assert_eq!(manifest.kinds.get("stuck"), None);
        assert_eq!(manifest.dropped_items_total, 1097);
    }
}
