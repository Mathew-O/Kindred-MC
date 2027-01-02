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

/// Ticks from a native replay's start in which nothing hurts its player, as `SimCorpus.JOIN_SHIELD`.
pub const JOIN_SHIELD: i64 = 59;

/// The shield's switch, for Java and Rust alike: `replay`, the default, as the native replay has it; `none`, as the recorded player had it.
pub const JOIN_SHIELD_SWITCH: &str = "KINDRED_SIM_JOIN_SHIELD";

pub fn join_shield(choice: Option<&str>) -> Result<i64, String> {
    match choice.map(str::trim).filter(|c| !c.is_empty()).unwrap_or("replay") {
        "replay" => Ok(JOIN_SHIELD),
        "none" => Ok(0),
        other => Err(format!("{JOIN_SHIELD_SWITCH} is replay or none, not {other}")),
    }
}
pub const SCENE_FORMAT_VERSION: u32 = 16;
/// The layers of stone the native replay stands an Overworld scene on, bedrock under them (`corpus_scenes.GROUND_LAYERS`).
pub const GROUND_LAYERS: i32 = 4;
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
    if name.ends_with("_stairs") {
        return Some("STAIR");
    }
    if name.ends_with("_trapdoor") {
        return Some("TRAPDOOR");
    }
    if name.ends_with("_bed") {
        return Some("BED");
    }
    if name.ends_with("_slab") {
        return Some("SLAB");
    }
    if name.ends_with("_door") {
        return Some("DOOR");
    }
    if name.ends_with("_button") {
        return Some("AIR");
    }
    if name.ends_with("candle") {
        return Some("CANDLE");
    }
    if name.starts_with("potted_") {
        return Some("POT");
    }
    if name.ends_with("_bulb") {
        return Some("STONE");
    }
    if name.ends_with("_grate") {
        return Some("ICE");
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
        | "deepslate_emerald_ore"
        | "nether_gold_ore"
        | "nether_bricks"
        | "crimson_nylium"
        | "warped_nylium"
        | "ancient_debris"
        | "nether_wart_block"
        | "warped_wart_block"
        | "tuff_bricks"
        | "bone_block"
        | "chiseled_tuff"
        | "polished_tuff"
        | "waxed_copper_block"
        | "waxed_cut_copper"
        | "waxed_oxidized_copper"
        | "waxed_chiseled_copper"
        | "waxed_oxidized_cut_copper"
        | "red_glazed_terracotta"
        | "dispenser" => "STONE",
        "cobblestone" | "mossy_cobblestone" | "cobbled_deepslate" => "COBBLE",
        "dirt" | "coarse_dirt" | "podzol" | "rooted_dirt" | "moss_block" | "clay" | "mud" | "soul_soil" => {
            "DIRT"
        }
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
        "cactus" => "CACTUS",
        "spawner" => "SPAWNER",
        "chest" => "CHEST",
        "fire" => "FIRE",
        "soul_fire" => "SOUL_FIRE",
        "soul_sand" => "SOUL_SAND",
        "cocoa" => "COCOA",
        "big_dripleaf" | "big_dripleaf_stem" => "DRIPLEAF",
        "amethyst_cluster" | "large_amethyst_bud" | "medium_amethyst_bud" | "small_amethyst_bud" => {
            "AMETHYST"
        }
        "sculk_sensor" | "calibrated_sculk_sensor" | "sculk_shrieker" => "SCULK",
        "ladder" => "LADDER",
        "flower_pot" | "decorated_pot" => "POT",
        "trial_spawner" => "SPAWNER",
        "barrel" => "TABLE",
        "vault" | "chiseled_tuff_bricks" => "STONE",
        "bamboo" => "BAMBOO",
        "chain" => "CHAIN",
        "pointed_dripstone" => "DRIPSTONE",
        "netherrack" => "NETHERRACK",
        "basalt" => "BASALT",
        "cobweb" => "COBWEB",
        "melon" => "MELON",
        "blackstone" => "BLACKSTONE",
        "nether_quartz_ore" => "QUARTZ_ORE",
        "ice" | "glowstone" | "shroomlight" => "ICE",
        "air" | "cave_air" | "short_grass" | "tall_grass" | "fern" | "large_fern"
        | "glow_lichen" | "vine" | "cave_vines" | "cave_vines_plant" | "moss_carpet" | "rail"
        | "brown_mushroom" | "red_mushroom" | "sugar_cane" | "dead_bush" | "sculk_vein"
        | "dandelion" | "poppy" | "cornflower" | "oxeye_daisy" | "lilac" | "azure_bluet"
        | "allium" | "blue_orchid" | "rose_bush" | "peony" | "sunflower" | "lily_of_the_valley"
        | "orange_tulip" | "red_tulip" | "white_tulip" | "pink_tulip" | "sweet_berry_bush"
        | "hanging_roots" | "spore_blossom" | "small_dripleaf"
        | "crimson_roots" | "warped_roots" | "crimson_fungus" | "warped_fungus"
        | "nether_sprouts" | "weeping_vines" | "weeping_vines_plant"
        | "twisting_vines" | "twisting_vines_plant" | "nether_wart" | "nether_portal" => "AIR",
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
        "zombie" | "husk" | "zombie_villager" => "zombie",
        "drowned" => "drowned",
        "skeleton" | "stray" => "skeleton",
        "creeper" => "creeper",
        "spider" | "cave_spider" => "spider",
        "hoglin" => "hoglin",
        _ => return None,
    })
}

#[derive(Debug, Clone, Deserialize)]
struct SceneJson {
    #[serde(default)]
    dimension: Option<String>,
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
    #[serde(default = "default_difficulty")]
    difficulty: String,
    #[serde(default)]
    raining: bool,
    #[serde(default)]
    thundering: bool,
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
fn default_difficulty() -> String {
    "easy".into()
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
    /// Ticks it is still alight; -1 for a husk, which daylight never burns.
    pub burn: i32,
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
        if kind == "hoglin" && nbt.contains("IsBaby: 1b") {
            continue;
        }
        let health = extract_health(nbt).unwrap_or("20").to_string();
        let burn = if last_id == Some("husk") {
            -1
        } else {
            extract_fire(nbt).unwrap_or(0).max(0)
        };
        found.push(ParsedMob {
            kind,
            x: coords[0].to_string(),
            y: coords[1].to_string(),
            z: coords[2].to_string(),
            health,
            burn,
        });
    }
    found
}

fn extract_fire(nbt: &str) -> Option<i32> {
    for (i, _) in nbt.match_indices("Fire: ") {
        if i > 0 && nbt.as_bytes()[i - 1].is_ascii_alphanumeric() {
            continue;
        }
        let rest = &nbt[i + 6..];
        if let Some(end) = rest.find('s') {
            if let Ok(ticks) = rest[..end].parse() {
                return Some(ticks);
            }
        }
    }
    None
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
    let rain = match (data.raining, data.thundering) {
        (true, true) => 2,
        (true, false) => 1,
        _ => 0,
    };
    let _ = writeln!(out, "rain {rain}");
    let _ = writeln!(out, "ticks {}", data.ticks);
    let _ = writeln!(out, "difficulty {}", data.difficulty);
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
        let _ = writeln!(out, "mob {} {} {} {} {} {}", m.kind, m.x, m.y, m.z, m.health, m.burn);
    }
    for b in blocks {
        let _ = writeln!(out, "block {} {} {} {}", b.x, b.y, b.z, b.sim_name);
    }
    // The ground the native replay puts under an Overworld scene (F-27a10), and the test world's own below it.
    if data.dimension.as_deref().unwrap_or("minecraft:overworld") == "minecraft:overworld" {
        for down in 1..=GROUND_LAYERS + 1 {
            let under = if down > GROUND_LAYERS { "BEDROCK" } else { "STONE" };
            for x in 0..header.size[0] {
                for z in 0..header.size[2] {
                    let _ = writeln!(out, "block {x} {} {z} {under}", -down);
                }
            }
        }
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
            let cache_sidecar = match (&opts.cache, &digest) {
                (Some(cache), Some(d)) => Some(cache.join(format!("{d}.escene"))),
                _ => None,
            };
            let dest_sidecar = dest.with_extension("escene");
            let copied = cache_sidecar
                .as_ref()
                .filter(|p| p.exists())
                .and_then(|p| fs::copy(p, &dest_sidecar).ok())
                .is_some();
            if !copied {
                if let Ok(parsed) = parse_engine_scene_text(&scene_text) {
                    write_engine_scene_sidecar(&dest, &parsed);
                    if let Some(cache_scene) = opts.cache.as_ref().zip(digest.as_ref()).map(|(c, d)| c.join(format!("{d}.scene"))) {
                        write_engine_scene_sidecar(&cache_scene, &parsed);
                    }
                }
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

const SCENE_CORNER: i32 = 48;
const FULL_WORLD_SX: usize = 128;
const FULL_WORLD_SY: usize = 192;
const FULL_WORLD_SZ: usize = 128;

/// Parsed engine scene: reusable across repeated loads of the same `.scene` file.
#[derive(Debug, Clone)]
pub struct ParsedEngineScene {
    pub id: String,
    pub kind: String,
    pub outcome: String,
    pub origin_y: i32,
    pub at: [f64; 3],
    pub health: f32,
    pub food: i32,
    pub saturation: f32,
    pub air: i32,
    pub chest_tier: i32,
    pub start_tick: i64,
    /// The health hunger leaves the player at the scene's difficulty.
    pub hunger_floor: f32,
    pub budget: i64,
    /// Scene-local block coordinates as stored in the `.scene` file.
    pub blocks: Vec<(i32, i32, i32, Block)>,
    pub items: Vec<(String, i32)>,
    pub mobs: Vec<(String, f64, f64, f64, f32)>,
}

impl ParsedEngineScene {
    pub fn world_blocks(&self) -> impl Iterator<Item = (i32, i32, i32, Block)> + '_ {
        self.blocks.iter().map(|&(x, y, z, b)| {
            (
                SCENE_CORNER + x,
                self.origin_y + y,
                SCENE_CORNER + z,
                b,
            )
        })
    }

    pub fn start_cell(&self) -> (i32, i32, i32, f64, f64, f64) {
        let sx = SCENE_CORNER as f64 + self.at[0];
        let sy = self.origin_y as f64 + self.at[1];
        let sz = SCENE_CORNER as f64 + self.at[2];
        (
            sx.floor() as i32,
            sy.floor() as i32,
            sz.floor() as i32,
            sx,
            sy,
            sz,
        )
    }

    pub fn config_for(&self, origin_x: i32, origin_y: i32, origin_z: i32) -> kindred_sim::engine::SimConfig {
        let (start_x, start_y, start_z, track_x, track_y, track_z) = self.start_cell();
        kindred_sim::engine::SimConfig {
            id: self.id.clone(),
            kind: self.kind.clone(),
            origin_x,
            origin_y,
            origin_z,
            start_x,
            start_y,
            start_z,
            track_x,
            track_y,
            track_z,
            health: self.health,
            food: self.food,
            saturation: self.saturation,
            air: self.air,
            chest_tier: self.chest_tier,
            start_tick: self.start_tick,
            hunger_floor: self.hunger_floor,
            budget: self.budget,
            join_shield: join_shield(std::env::var(JOIN_SHIELD_SWITCH).ok().as_deref())
                .unwrap_or_else(|e| panic!("{e}")),
            items: self.items.clone(),
        }
    }
}

fn parse_triple_i32(v: &str) -> Option<(i32, i32, i32)> {
    let mut it = v.split_whitespace();
    Some((it.next()?.parse().ok()?, it.next()?.parse().ok()?, it.next()?.parse().ok()?))
}

fn parse_triple_f64(v: &str) -> Option<(f64, f64, f64)> {
    let mut it = v.split_whitespace();
    Some((it.next()?.parse().ok()?, it.next()?.parse().ok()?, it.next()?.parse().ok()?))
}

const ENGINE_SCENE_MAGIC: &[u8; 8] = b"KESCENE1";
pub const ENGINE_SCENE_CACHE_VERSION: u32 = 6;

fn write_str(buf: &mut Vec<u8>, s: &str) {
    let bytes = s.as_bytes();
    buf.extend_from_slice(&(bytes.len() as u16).to_le_bytes());
    buf.extend_from_slice(bytes);
}

fn read_str(bytes: &[u8], i: &mut usize) -> Result<String, String> {
    if *i + 2 > bytes.len() {
        return Err("truncated engine scene string length".into());
    }
    let n = u16::from_le_bytes(bytes[*i..*i + 2].try_into().unwrap()) as usize;
    *i += 2;
    if *i + n > bytes.len() {
        return Err("truncated engine scene string".into());
    }
    let s = std::str::from_utf8(&bytes[*i..*i + n]).map_err(|e| e.to_string())?;
    *i += n;
    Ok(s.to_string())
}

fn read_copy<const N: usize>(bytes: &[u8], i: &mut usize) -> Result<[u8; N], String> {
    if *i + N > bytes.len() {
        return Err("truncated engine scene payload".into());
    }
    let mut out = [0u8; N];
    out.copy_from_slice(&bytes[*i..*i + N]);
    *i += N;
    Ok(out)
}

pub fn encode_engine_scene(scene: &ParsedEngineScene) -> Vec<u8> {
    let mut buf = Vec::with_capacity(128 + scene.blocks.len() * 13);
    buf.extend_from_slice(ENGINE_SCENE_MAGIC);
    buf.extend_from_slice(&ENGINE_SCENE_CACHE_VERSION.to_le_bytes());
    write_str(&mut buf, &scene.id);
    write_str(&mut buf, &scene.kind);
    write_str(&mut buf, &scene.outcome);
    buf.extend_from_slice(&scene.origin_y.to_le_bytes());
    for v in scene.at {
        buf.extend_from_slice(&v.to_le_bytes());
    }
    buf.extend_from_slice(&scene.health.to_le_bytes());
    buf.extend_from_slice(&scene.food.to_le_bytes());
    buf.extend_from_slice(&scene.saturation.to_le_bytes());
    buf.extend_from_slice(&scene.air.to_le_bytes());
    buf.extend_from_slice(&scene.chest_tier.to_le_bytes());
    buf.extend_from_slice(&scene.start_tick.to_le_bytes());
    buf.extend_from_slice(&scene.hunger_floor.to_le_bytes());
    buf.extend_from_slice(&scene.budget.to_le_bytes());
    buf.extend_from_slice(&(scene.blocks.len() as u32).to_le_bytes());
    for &(x, y, z, b) in &scene.blocks {
        buf.extend_from_slice(&x.to_le_bytes());
        buf.extend_from_slice(&y.to_le_bytes());
        buf.extend_from_slice(&z.to_le_bytes());
        buf.push(b as u8);
    }
    buf.extend_from_slice(&(scene.items.len() as u32).to_le_bytes());
    for (name, count) in &scene.items {
        write_str(&mut buf, name);
        buf.extend_from_slice(&count.to_le_bytes());
    }
    buf.extend_from_slice(&(scene.mobs.len() as u32).to_le_bytes());
    for (kind, x, y, z, health) in &scene.mobs {
        write_str(&mut buf, kind);
        buf.extend_from_slice(&x.to_le_bytes());
        buf.extend_from_slice(&y.to_le_bytes());
        buf.extend_from_slice(&z.to_le_bytes());
        buf.extend_from_slice(&health.to_le_bytes());
    }
    buf
}

pub fn decode_engine_scene(bytes: &[u8]) -> Result<ParsedEngineScene, String> {
    if bytes.len() < 12 || &bytes[..8] != ENGINE_SCENE_MAGIC {
        return Err("bad engine scene magic".into());
    }
    let mut i = 8;
    let version = u32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
    if version != ENGINE_SCENE_CACHE_VERSION {
        return Err(format!(
            "unsupported engine scene cache version {version} (expected {ENGINE_SCENE_CACHE_VERSION})"
        ));
    }
    let id = read_str(bytes, &mut i)?;
    let kind = read_str(bytes, &mut i)?;
    let outcome = read_str(bytes, &mut i)?;
    let origin_y = i32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
    let at = [
        f64::from_le_bytes(read_copy::<8>(bytes, &mut i)?),
        f64::from_le_bytes(read_copy::<8>(bytes, &mut i)?),
        f64::from_le_bytes(read_copy::<8>(bytes, &mut i)?),
    ];
    let health = f32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
    let food = i32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
    let saturation = f32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
    let air = i32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
    let chest_tier = i32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
    let start_tick = i64::from_le_bytes(read_copy::<8>(bytes, &mut i)?);
    let hunger_floor = f32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
    let budget = i64::from_le_bytes(read_copy::<8>(bytes, &mut i)?);
    let n = u32::from_le_bytes(read_copy::<4>(bytes, &mut i)?) as usize;
    let mut blocks = Vec::with_capacity(n);
    for _ in 0..n {
        let x = i32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
        let y = i32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
        let z = i32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
        let b = Block::from_u8(read_copy::<1>(bytes, &mut i)?[0])
            .ok_or_else(|| "unknown block id in engine scene cache".to_string())?;
        blocks.push((x, y, z, b));
    }
    let item_n = u32::from_le_bytes(read_copy::<4>(bytes, &mut i)?) as usize;
    let mut items = Vec::with_capacity(item_n);
    for _ in 0..item_n {
        let name = read_str(bytes, &mut i)?;
        let count = i32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
        items.push((name, count));
    }
    let mob_n = u32::from_le_bytes(read_copy::<4>(bytes, &mut i)?) as usize;
    let mut mobs = Vec::with_capacity(mob_n);
    for _ in 0..mob_n {
        let kind = read_str(bytes, &mut i)?;
        let x = f64::from_le_bytes(read_copy::<8>(bytes, &mut i)?);
        let y = f64::from_le_bytes(read_copy::<8>(bytes, &mut i)?);
        let z = f64::from_le_bytes(read_copy::<8>(bytes, &mut i)?);
        let health = f32::from_le_bytes(read_copy::<4>(bytes, &mut i)?);
        mobs.push((kind, x, y, z, health));
    }
    Ok(ParsedEngineScene {
        id,
        kind,
        outcome,
        origin_y,
        at,
        health,
        food,
        saturation,
        air,
        chest_tier,
        start_tick,
        hunger_floor,
        budget,
        blocks,
        items,
        mobs,
    })
}

fn engine_scene_sidecar(scene_path: &Path) -> PathBuf {
    scene_path.with_extension("escene")
}

fn write_engine_scene_sidecar(scene_path: &Path, scene: &ParsedEngineScene) {
    let dest = engine_scene_sidecar(scene_path);
    let tmp = dest.with_extension(format!("escene-tmp-{}", std::process::id()));
    if fs::write(&tmp, encode_engine_scene(scene)).is_ok() {
        let _ = fs::rename(&tmp, &dest);
    }
}

/// Parse an exported `.scene` file without allocating a voxel grid.
/// Prefers a versioned `.escene` sidecar when present and valid.
pub fn parse_engine_scene(scene_path: &Path) -> Result<ParsedEngineScene, String> {
    let sidecar = engine_scene_sidecar(scene_path);
    if sidecar.exists() {
        if let Ok(bytes) = fs::read(&sidecar) {
            if let Ok(parsed) = decode_engine_scene(&bytes) {
                return Ok(parsed);
            }
        }
    }
    let text = fs::read_to_string(scene_path)
        .map_err(|e| format!("read {}: {e}", scene_path.display()))?;
    let parsed = parse_engine_scene_text(&text)?;
    write_engine_scene_sidecar(scene_path, &parsed);
    Ok(parsed)
}

pub fn parse_engine_scene_text(text: &str) -> Result<ParsedEngineScene, String> {
    let mut id = "scene".to_string();
    let mut kind = "unknown".to_string();
    let mut outcome = "unknown".to_string();
    let mut origin_y = 0i32;
    let mut at = None;
    let mut health = 20.0f32;
    let mut food = 20i32;
    let mut saturation = 5.0f32;
    let mut air = 300i32;
    let mut chest_tier = 0i32;
    let mut start_tick = 0i64;
    let mut hunger_floor = 10.0f32;
    let mut budget = 1200i64;
    let mut blocks = Vec::new();
    let mut items = Vec::new();
    let mut mobs = Vec::new();
    for line in text.lines() {
        let Some((k, v)) = line.split_once(' ') else {
            continue;
        };
        match k {
            "id" => id = v.to_string(),
            "kind" => kind = v.to_string(),
            "outcome" => outcome = v.to_string(),
            "origin" => {
                if let Some((_, y, _)) = parse_triple_i32(v) {
                    origin_y = y;
                }
            }
            "at" => {
                let Some((x, y, z)) = parse_triple_f64(v) else {
                    return Err("bad at field".into());
                };
                at = Some([x, y, z]);
            }
            "health" => health = v.parse().unwrap_or(20.0),
            "food" => food = v.parse().unwrap_or(20),
            "saturation" => saturation = v.parse().unwrap_or(5.0),
            "air" => air = v.parse().unwrap_or(300),
            "time" => start_tick = v.parse().unwrap_or(0),
            "difficulty" => {
                hunger_floor = match v {
                    "easy" => 10.0,
                    "hard" => 0.0,
                    _ => 1.0,
                }
            }
            "ticks" => budget = v.parse().unwrap_or(1200),
            "item" => {
                let mut it = v.split_whitespace();
                if let (Some(name), Some(count)) = (it.next(), it.next()) {
                    if let Ok(count) = count.parse::<i32>() {
                        items.push((name.to_string(), count));
                    }
                }
                if v.starts_with("iron_chestplate ") {
                    chest_tier = 3;
                }
            }
            "mob" => {
                let mut it = v.split_whitespace();
                if let (Some(kind), Some(x), Some(y), Some(z), Some(health)) =
                    (it.next(), it.next(), it.next(), it.next(), it.next())
                {
                    if let (Ok(x), Ok(y), Ok(z), Ok(health)) =
                        (x.parse::<f64>(), y.parse::<f64>(), z.parse::<f64>(), health.parse::<f32>())
                    {
                        mobs.push((kind.to_string(), x, y, z, health));
                    }
                }
            }
            "block" => {
                let mut it = v.split_whitespace();
                if let (Some(x), Some(y), Some(z), Some(name)) =
                    (it.next(), it.next(), it.next(), it.next())
                {
                    if let (Ok(x), Ok(y), Ok(z), Some(b)) = (
                        x.parse::<i32>(),
                        y.parse::<i32>(),
                        z.parse::<i32>(),
                        Block::from_sim_name(name),
                    ) {
                        blocks.push((x, y, z, b));
                    }
                }
            }
            _ => {}
        }
    }
    let at = at.ok_or("missing at")?;
    Ok(ParsedEngineScene {
        id,
        kind,
        outcome,
        origin_y,
        at,
        health,
        food,
        saturation,
        air,
        chest_tier,
        start_tick,
        hunger_floor,
        budget,
        blocks,
        items,
        mobs,
    })
}

/// Reusable world buffer. Full-world mode keeps one 128×192×128 grid and clears dirty cells.
pub struct WorldScratch {
    full_world: bool,
    grid: kindred_sim::VoxelGrid,
}

impl WorldScratch {
    pub fn new(full_world: bool) -> Result<Self, String> {
        let grid = if full_world {
            kindred_sim::VoxelGrid::new(FULL_WORLD_SX, FULL_WORLD_SY, FULL_WORLD_SZ)?
        } else {
            kindred_sim::VoxelGrid::new(1, 1, 1)?
        };
        Ok(Self { full_world, grid })
    }

    pub fn take_grid(&mut self) -> kindred_sim::VoxelGrid {
        std::mem::replace(
            &mut self.grid,
            kindred_sim::VoxelGrid::new(1, 1, 1).expect("1x1x1"),
        )
    }

    pub fn put_grid(&mut self, grid: kindred_sim::VoxelGrid) {
        self.grid = grid;
    }

    pub fn load(
        &mut self,
        scene: &ParsedEngineScene,
    ) -> Result<kindred_sim::engine::SimConfig, String> {
        if self.full_world {
            self.grid.clear_dirty();
            for gz in 0..FULL_WORLD_SZ as i32 {
                for gx in 0..FULL_WORLD_SX as i32 {
                    self.grid.set(gx, 0, gz, Block::Bedrock);
                }
            }
            for (bx, by, bz, b) in scene.world_blocks() {
                self.grid.set(
                    bx,
                    by - kindred_sim::engine::MIN_Y,
                    bz,
                    b,
                );
            }
            Ok(scene.config_for(0, kindred_sim::engine::MIN_Y, 0))
        } else {
            let (start_x, start_y, start_z, _, _, _) = scene.start_cell();
            let mut min_x = start_x;
            let mut max_x = start_x;
            let mut min_y = start_y - 2;
            let mut max_y = start_y + 2;
            let mut min_z = start_z;
            let mut max_z = start_z;
            for (bx, by, bz, _) in scene.world_blocks() {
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
            if self.grid.sx == gx && self.grid.sy == gy && self.grid.sz == gz {
                self.grid.clear_dirty();
            } else {
                self.grid = kindred_sim::VoxelGrid::new(gx, gy, gz)?;
            }
            for (bx, by, bz, b) in scene.world_blocks() {
                self.grid.set(bx - min_x, by - min_y, bz - min_z, b);
            }
            Ok(scene.config_for(min_x, min_y, min_z))
        }
    }
}

/// Load an exported `.scene` file directly into a persistent `VoxelGrid` and `SimConfig`.
/// When `full_world` is true (used for differential trace replay), allocates the exact 128x192x128
/// `SimWorld` bounds (`origin = (0, -64, 0)`) so mutations anywhere in the world stay valid.
pub fn load_scene_for_engine(
    scene_path: &Path,
    full_world: bool,
) -> Result<(kindred_sim::VoxelGrid, kindred_sim::engine::SimConfig, String), String> {
    let parsed = parse_engine_scene(scene_path)?;
    let mut scratch = WorldScratch::new(full_world)?;
    let cfg = scratch.load(&parsed)?;
    Ok((scratch.take_grid(), cfg, parsed.outcome))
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
    fn the_join_shield_is_the_replays_unless_switched_off() {
        assert_eq!(join_shield(None), Ok(JOIN_SHIELD));
        assert_eq!(join_shield(Some("")), Ok(JOIN_SHIELD));
        assert_eq!(join_shield(Some("replay")), Ok(JOIN_SHIELD));
        assert_eq!(join_shield(Some("none")), Ok(0));
        assert!(join_shield(Some("off")).is_err());
    }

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
        assert_eq!(map_block("minecraft:big_dripleaf_stem"), Some("DRIPLEAF"));
        assert_eq!(map_block("minecraft:cobweb"), Some("COBWEB"));
        assert_eq!(map_block("minecraft:melon"), Some("MELON"));
        assert_eq!(map_block("minecraft:blackstone"), Some("BLACKSTONE"));
        assert_eq!(
            map_block("minecraft:nether_quartz_ore"),
            Some("QUARTZ_ORE")
        );
        assert_eq!(map_block("minecraft:ice"), Some("ICE"));
        assert_eq!(map_block("minecraft:spawner"), Some("SPAWNER"));
        assert_eq!(map_block("minecraft:cactus[age=0]"), Some("CACTUS"));
        assert_eq!(map_block("minecraft:nether_gold_ore"), Some("STONE"));
        assert_eq!(map_block("minecraft:nether_bricks"), Some("STONE"));
        assert_eq!(map_block("minecraft:crimson_nylium"), Some("STONE"));
        assert_eq!(map_block("minecraft:glowstone"), Some("ICE"));
        assert_eq!(map_block("minecraft:ancient_debris"), Some("STONE"));
        assert_eq!(map_block("minecraft:crimson_roots"), Some("AIR"));
        assert_eq!(map_block("minecraft:warped_roots"), Some("AIR"));
        assert_eq!(map_block("minecraft:nether_sprouts"), Some("AIR"));
        assert_eq!(map_block("minecraft:crimson_fungus"), Some("AIR"));
        assert_eq!(map_block("minecraft:cactus"), Some("CACTUS"));
        assert_eq!(map_block("minecraft:big_dripleaf"), Some("DRIPLEAF"));
        assert_eq!(map_block("minecraft:nether_wart_block"), Some("STONE"));
        assert_eq!(map_block("minecraft:warped_wart_block"), Some("STONE"));
        assert_eq!(map_block("minecraft:tuff_bricks"), Some("STONE"));
        assert_eq!(map_block("minecraft:soul_soil"), Some("DIRT"));
        assert_eq!(map_block("minecraft:shroomlight"), Some("ICE"));
        assert_eq!(map_block("minecraft:weeping_vines"), Some("AIR"));
        assert_eq!(map_block("minecraft:nether_portal[axis=x]"), Some("AIR"));
        assert_eq!(map_block("minecraft:soul_sand"), Some("SOUL_SAND"));
        assert_eq!(map_block("minecraft:chest[facing=north]"), Some("CHEST"));
        assert_eq!(map_block("minecraft:white_bed[facing=north]"), Some("BED"));
        assert_eq!(map_block("minecraft:fire"), Some("FIRE"));
        assert_eq!(map_block("minecraft:soul_fire"), Some("SOUL_FIRE"));
        assert_eq!(map_block("minecraft:oak_stairs[facing=east]"), Some("STAIR"));
        assert_eq!(map_block("minecraft:oak_trapdoor[open=true]"), Some("TRAPDOOR"));
        assert_eq!(map_block("minecraft:oak_door"), Some("DOOR"));
        assert_eq!(map_block("minecraft:ladder[facing=east]"), Some("LADDER"));
        assert_eq!(map_block("minecraft:trial_spawner"), Some("SPAWNER"));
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
        assert_eq!(mobs[0].burn, 0);
        let alight = snbt.replace("Health: 14.5f", "Fire: 43s, Health: 14.5f");
        assert_eq!(parse_mobs(&alight)[0].burn, 43);
        let husk = snbt.replace("minecraft:zombie", "minecraft:husk");
        assert_eq!(parse_mobs(&husk)[0].burn, -1);
        let hoglin = snbt.replace("minecraft:zombie", "minecraft:hoglin");
        assert_eq!(parse_mobs(&hoglin)[0].kind, "hoglin");
        assert!(parse_mobs(&hoglin.replace("Health: 14.5f", "IsBaby: 1b, Health: 14.5f")).is_empty());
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
        assert_eq!(manifest.loaded, 417);
        assert_eq!(manifest.skipped, 81);
        assert_eq!(manifest.loaded + manifest.skipped, 498);
        assert_eq!(manifest.baseline_sha, "9dfe82cf");
        assert_eq!(manifest.outcomes.get("pass"), Some(&230));
        assert_eq!(manifest.outcomes.get("fail"), Some(&54));
        assert_eq!(manifest.outcomes.get("intermittent"), Some(&107));
        assert_eq!(manifest.outcomes.get("unknown"), Some(&26));
        assert_eq!(manifest.kinds.get("death"), Some(&294));
        assert_eq!(manifest.kinds.get("respawn"), Some(&3));
        assert_eq!(manifest.kinds.get("spell"), Some(&120));
        assert_eq!(manifest.kinds.get("stuck"), None);
        assert_eq!(manifest.dropped_items_total, 1436);
    }

    fn write_temp_scene(dir: &Path, name: &str, body: &str) -> PathBuf {
        let p = dir.join(name);
        fs::write(&p, body).unwrap();
        p
    }

    #[test]
    fn reused_full_world_does_not_leak_blocks_or_player_state() {
        let dir = std::env::temp_dir().join(format!("kindred-scratch-{}", std::process::id()));
        let _ = fs::create_dir_all(&dir);
        let a = write_temp_scene(
            &dir,
            "a.scene",
            "id a\nkind death\noutcome fail\norigin 0 0 0\nat 1.0 5.0 1.0\nhealth 20\nfood 20\nsaturation 5\nair 300\ntime 0\nticks 40\nitem iron_chestplate 1\nblock 1 4 1 STONE\nblock 1 5 1 LAVA\n",
        );
        let b = write_temp_scene(
            &dir,
            "b.scene",
            "id b\nkind spell\noutcome pass\norigin 0 0 0\nat 2.0 6.0 2.0\nhealth 11\nfood 7\nsaturation 1\nair 80\ntime 10\nticks 80\nblock 2 5 2 DIRT\n",
        );
        let pa = parse_engine_scene(&a).unwrap();
        let pb = parse_engine_scene(&b).unwrap();
        let mut scratch = WorldScratch::new(true).unwrap();
        let cfg_a = scratch.load(&pa).unwrap();
        assert_eq!(cfg_a.chest_tier, 3);
        assert_eq!(cfg_a.items, vec![("iron_chestplate".into(), 1)]);
        let mut grid = scratch.take_grid();
        assert_eq!(grid.get(49, 69, 49), Block::Lava);
        grid.set(49, 70, 49, Block::Stone);
        scratch.put_grid(grid);

        let cfg_b = scratch.load(&pb).unwrap();
        let grid_b = scratch.take_grid();
        assert_eq!(cfg_b.id, "b");
        assert_eq!(cfg_b.health, 11.0);
        assert_eq!(cfg_b.food, 7);
        assert_eq!(cfg_b.air, 80);
        assert_eq!(cfg_b.chest_tier, 0);
        assert_eq!(grid_b.get(49, 69, 49), Block::Air);
        assert_eq!(grid_b.get(49, 70, 49), Block::Air);
        assert_eq!(grid_b.get(50, 69, 50), Block::Dirt);
        assert_eq!(grid_b.get(0, 0, 0), Block::Bedrock);

        let mut eng = kindred_sim::engine::RustWorldEngine::new(grid_b, &cfg_b);
        eng.health = 1.0;
        eng.deaths = 4;
        eng.chest_tier = 3;
        eng.burning = 20;
        eng.reset(&cfg_a);
        assert_eq!(eng.health, 20.0);
        assert_eq!(eng.deaths, 0);
        assert_eq!(eng.chest_tier, 3);
        assert_eq!(eng.burning, 0);
        assert_eq!(eng.food, 20);
        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn compact_scratch_handles_different_bounds_and_failed_reload() {
        let dir = std::env::temp_dir().join(format!("kindred-scratch-bounds-{}", std::process::id()));
        let _ = fs::create_dir_all(&dir);
        let small = write_temp_scene(
            &dir,
            "small.scene",
            "id small\nkind death\noutcome fail\norigin 0 0 0\nat 0.0 2.0 0.0\nhealth 20\nfood 20\nsaturation 5\nair 300\ntime 0\nticks 20\nblock 0 1 0 STONE\n",
        );
        let wide = write_temp_scene(
            &dir,
            "wide.scene",
            "id wide\nkind death\noutcome fail\norigin 0 0 0\nat 0.0 2.0 0.0\nhealth 20\nfood 20\nsaturation 5\nair 300\ntime 0\nticks 20\nblock 0 1 0 STONE\nblock 8 1 8 STONE\n",
        );
        let mut scratch = WorldScratch::new(false).unwrap();
        let ps = parse_engine_scene(&small).unwrap();
        let cfg_s = scratch.load(&ps).unwrap();
        let g1 = scratch.take_grid();
        let small_cells = g1.len();
        scratch.put_grid(g1);
        let pw = parse_engine_scene(&wide).unwrap();
        let cfg_w = scratch.load(&pw).unwrap();
        let g2 = scratch.take_grid();
        assert!(g2.len() > small_cells);
        let wx = 8 + SCENE_CORNER - cfg_w.origin_x;
        let wy = 1 - cfg_w.origin_y;
        let wz = 8 + SCENE_CORNER - cfg_w.origin_z;
        assert_eq!(g2.get(wx, wy, wz), Block::Stone);
        scratch.put_grid(g2);
        let bad = parse_engine_scene_text("id broken\n");
        assert!(bad.is_err());
        let cfg_s2 = scratch.load(&ps).unwrap();
        assert_eq!(cfg_s2.id, cfg_s.id);
        let g3 = scratch.take_grid();
        assert_eq!(g3.len(), small_cells);
        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn engine_scene_binary_roundtrip_matches_text() {
        let text = "id demo\nkind death\noutcome fail\norigin -1 -25 3\nat 1.5 8.0 2.5\nhealth 17\nfood 9\nsaturation 2.5\nair 120\ntime 40\nticks 200\nitem iron_chestplate 1\nblock 1 4 1 STONE\nblock 2 4 2 LAVA\n";
        let parsed = parse_engine_scene_text(text).unwrap();
        let decoded = decode_engine_scene(&encode_engine_scene(&parsed)).unwrap();
        assert_eq!(decoded.id, parsed.id);
        assert_eq!(decoded.kind, parsed.kind);
        assert_eq!(decoded.origin_y, -25);
        assert_eq!(decoded.chest_tier, 3);
        assert_eq!(decoded.blocks, parsed.blocks);
        assert_eq!(decoded.items, parsed.items);
        assert_eq!(decoded.health, 17.0);
        assert_eq!(decoded.air, 120);
        assert_eq!(parsed.items, vec![("iron_chestplate".into(), 1)]);
        let bad = decode_engine_scene(b"not-a-cache");
        assert!(bad.is_err());
    }

    #[test]
    fn closed_loop_results_are_independent_of_scene_order() {
        let dir = std::env::temp_dir().join(format!("kindred-order-{}", std::process::id()));
        let _ = fs::create_dir_all(&dir);
        let a = write_temp_scene(
            &dir,
            "a.scene",
            "id order-a\nkind death\noutcome fail\norigin 0 0 0\nat 1.0 5.0 1.0\nhealth 20\nfood 20\nsaturation 5\nair 300\ntime 0\nticks 40\nblock 1 4 1 MAGMA\n",
        );
        let b = write_temp_scene(
            &dir,
            "b.scene",
            "id order-b\nkind spell\noutcome pass\norigin 0 0 0\nat 2.0 6.0 2.0\nhealth 20\nfood 20\nsaturation 5\nair 300\ntime 0\nticks 40\nblock 2 5 2 STONE\n",
        );
        let run = |path: &Path| {
            let parsed = parse_engine_scene(path).unwrap();
            let mut scratch = WorldScratch::new(false).unwrap();
            let cfg = scratch.load(&parsed).unwrap();
            kindred_sim::engine::run_closed_loop_env(scratch.take_grid(), &cfg, 0)
        };
        let a1 = run(&a);
        let b1 = run(&b);
        let b2 = run(&b);
        let a2 = run(&a);
        assert_eq!(a1.health, a2.health);
        assert_eq!(a1.deaths, a2.deaths);
        assert_eq!(b1.health, b2.health);
        assert_eq!((a1.x, a1.y, a1.z), (a2.x, a2.y, a2.z));
        let _ = fs::remove_dir_all(&dir);
    }
}
