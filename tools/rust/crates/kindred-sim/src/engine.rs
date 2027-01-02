use crate::{Block, VoxelGrid};
use serde::{Deserialize, Serialize};
use std::time::Instant;

pub const MIN_Y: i32 = -64;
pub const OUT_ROUND: f64 = 8.0;
/// Differential trace schema emitted by `SimRun` when `-Dkindred.sim.trace` is set.
pub const TRACE_FORMAT_VERSION: u32 = 3;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "SCREAMING_SNAKE_CASE")]
pub enum Verdict {
    Running,
    Gained,
    Out,
    Alive,
    Failed,
    Unavailable,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum ExecutionMode {
    /// Replays a real recorded Java action/damage trace through Rust physics & persistent world.
    TraceReplay,
    /// Standalone Rust environmental tick loop (gravity, hazards, breath, fire, hunger); NO AI planner or mob AI.
    ClosedLoopEnv,
}

/// Exact Rust mirror of `ReplayGameTests.Out` / `ReplayVerdict.Out`.
#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct OutTracker {
    pub fx: f64,
    pub fy: f64,
    pub fz: f64,
    pub since: i64,
    pub no_step: i64,
    pub max_dist: f64,
}

impl OutTracker {
    pub fn new(fx: f64, fy: f64, fz: f64) -> Self {
        Self {
            fx,
            fy,
            fz,
            since: -1,
            no_step: 0,
            max_dist: 0.0,
        }
    }

    #[inline]
    pub fn tick(&mut self, x: f64, y: f64, z: f64, tick: i64, without_step: bool) {
        let (dx, dy, dz) = (x - self.fx, y - self.fy, z - self.fz);
        let dist = (dx * dx + dy * dy + dz * dz).sqrt();
        if dist > self.max_dist {
            self.max_dist = dist;
        }
        if dist <= OUT_ROUND {
            self.since = -1;
            self.no_step = 0;
            return;
        }
        if self.since < 0 {
            self.since = tick;
        } else if without_step {
            self.no_step += 1;
        }
    }

    #[inline]
    pub fn ticks(&self, end_tick: i64) -> i64 {
        if self.since < 0 {
            0
        } else {
            end_tick - self.since
        }
    }

    #[inline]
    pub fn passes(&self, end_tick: i64, budget: i64) -> bool {
        self.since >= 0 && self.ticks(end_tick) - self.no_step >= budget / 2
    }

    pub fn verdict(
        &self,
        end_tick: i64,
        played: i64,
        gained: bool,
        gain_observable: bool,
        budget: i64,
    ) -> Verdict {
        if played <= budget && gained {
            return Verdict::Gained;
        }
        if played < budget {
            return Verdict::Running;
        }
        if self.passes(end_tick, budget) {
            return Verdict::Out;
        }
        if gain_observable {
            Verdict::Failed
        } else {
            Verdict::Unavailable
        }
    }
}

pub struct VerdictInput<'a> {
    pub kind: &'a str,
    pub deaths: i32,
    pub end_tick: i64,
    pub played: i64,
    pub budget: i64,
    pub out: &'a OutTracker,
    pub gained: bool,
    pub gain_observable: bool,
    pub completed_steps: i32,
}

pub fn evaluate_verdict(input: &VerdictInput<'_>) -> Verdict {
    // The game ends a stuck spell's replay at its first gain, before any death and in time.
    if input.kind == "spell" && input.gained {
        return Verdict::Gained;
    }
    if input.deaths > 0 {
        return Verdict::Failed;
    }
    match input.kind {
        "death" | "respawn" => Verdict::Alive,
        "spell" => input.out.verdict(
            input.end_tick,
            input.played,
            input.gained,
            input.gain_observable,
            input.budget,
        ),
        "stuck" => {
            if input.out.max_dist > OUT_ROUND || input.completed_steps > 0 {
                Verdict::Out
            } else {
                Verdict::Failed
            }
        }
        _ => Verdict::Unavailable,
    }
}

/// Compact incremental simulation action emitted by Java (or generated locally).
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
#[serde(tag = "op", rename_all = "snake_case")]
pub enum SimAction {
    /// Player feet moved to integer cell `(x, y, z)`.
    Move { x: i32, y: i32, z: i32 },
    /// Incremental world mutation (dig or place) inside the persistent Rust world.
    SetBlock { x: i32, y: i32, z: i32, block: Block },
    /// Advance environment physics by `delta_ticks` (in 5-tick substeps matching `SimRun.pass`).
    Step {
        delta_ticks: i64,
        without_step: bool,
    },
    /// External damage event (mob attack or fall damage from authoritative Java decision loop).
    Hurt { amount: f32, cause: String },
    /// Direct death/respawn sync matching `SimRun.die()`.
    Respawn { x: i32, y: i32, z: i32 },
    /// Food consumed after the simulator's 32-tick eat animation (`cooked_meat`, `bread`, or `raw_meat`).
    Eat { item: String },
    /// Equipped chest armor tier observed from Java (`SimRun.chestTier`; 3 = iron chestplate).
    Chest { tier: i32 },
    /// Marks one completed AI task step.
    StepCompleted,
    /// Its goal's first gain, before any death and within its time, as Java observed it.
    Gained,
}

/// Per-step Java state checkpoint (`st ...`) used to locate the first divergent tick.
#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct TraceState {
    pub tick: i64,
    pub health: f32,
    pub food: i32,
    pub saturation: f32,
    pub exhaustion: f32,
    pub air: i32,
    pub burning: i32,
    pub x: i32,
    pub y: i32,
    pub z: i32,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ParsedTrace {
    pub version: u32,
    pub actions: Vec<SimAction>,
    pub states: Vec<TraceState>,
    pub summary: Option<TraceSummary>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Divergence {
    pub tick: i64,
    pub op: String,
    pub field: String,
    pub expected: String,
    pub actual: String,
    pub context: String,
}

/// Parse compact line-oriented `.trace` emitted by Java when `-Dkindred.sim.trace=<dir>` is set.
pub fn parse_trace(text: &str) -> Result<Vec<SimAction>, String> {
    Ok(parse_trace_file(text)?.actions)
}

pub fn parse_trace_file(text: &str) -> Result<ParsedTrace, String> {
    let mut version = 1u32;
    let mut saw_header = false;
    let mut actions = Vec::new();
    let mut states = Vec::new();
    for (lineno, raw) in text.lines().enumerate() {
        let line = raw.trim();
        if line.is_empty() {
            continue;
        }
        if let Some(rest) = line.strip_prefix("# kindred-trace ") {
            version = rest
                .trim()
                .parse()
                .map_err(|_| format!("trace line {}: bad version: {line}", lineno + 1))?;
            if version == 0 || version > TRACE_FORMAT_VERSION {
                return Err(format!(
                    "trace line {}: unsupported trace version {version} (engine supports 1..={TRACE_FORMAT_VERSION})",
                    lineno + 1
                ));
            }
            saw_header = true;
            continue;
        }
        if line.starts_with('#') {
            continue;
        }
        let tokens: Vec<&str> = line.split_whitespace().collect();
        let tag = tokens.first().copied().unwrap_or("");
        let err = |m: &str| format!("trace line {}: {m}: {line}", lineno + 1);
        let tok = |i: usize| tokens.get(i).copied().ok_or_else(|| err("missing field"));
        let pi = |i: usize| tok(i)?.parse::<i32>().map_err(|_| err("bad int"));
        let pl = |i: usize| tok(i)?.parse::<i64>().map_err(|_| err("bad long"));
        let pf = |i: usize| tok(i)?.parse::<f32>().map_err(|_| err("bad float"));
        match tag {
            "move" => actions.push(SimAction::Move {
                x: pi(1)?,
                y: pi(2)?,
                z: pi(3)?,
            }),
            "set" => {
                let name = tok(4)?;
                let block = Block::from_sim_name(name)
                    .ok_or_else(|| err(&format!("unknown block {name}")))?;
                actions.push(SimAction::SetBlock {
                    x: pi(1)?,
                    y: pi(2)?,
                    z: pi(3)?,
                    block,
                });
            }
            "step" => {
                actions.push(SimAction::Step {
                    delta_ticks: pl(1)?,
                    without_step: matches!(tokens.get(2).copied(), Some("1" | "true")),
                });
            }
            "hurt" => {
                let amount = pf(1)?;
                let cause = tokens.get(2..).unwrap_or(&[]).join(" ");
                actions.push(SimAction::Hurt { amount, cause });
            }
            "respawn" => actions.push(SimAction::Respawn {
                x: pi(1)?,
                y: pi(2)?,
                z: pi(3)?,
            }),
            "eat" => {
                let item = tok(1)?.to_string();
                if !matches!(item.as_str(), "cooked_meat" | "bread" | "raw_meat") {
                    return Err(err(&format!("unsupported food item {item}")));
                }
                actions.push(SimAction::Eat { item });
            }
            "chest" => actions.push(SimAction::Chest { tier: pi(1)? }),
            "st" => {
                states.push(TraceState {
                    tick: pl(1)?,
                    health: pf(2)?,
                    food: pi(3)?,
                    saturation: pf(4)?,
                    exhaustion: pf(5)?,
                    air: pi(6)?,
                    burning: pi(7)?,
                    x: pi(8)?,
                    y: pi(9)?,
                    z: pi(10)?,
                });
            }
            "done" => actions.push(SimAction::StepCompleted),
            "gain" => actions.push(SimAction::Gained),
            // Summary line written by Java for differential verification is parsed separately.
            "end" => {}
            _ => return Err(err("unknown op")),
        }
    }
    if saw_header && version >= 2 && states.is_empty() {
        return Err("trace version 2 requires st checkpoints".into());
    }
    Ok(ParsedTrace {
        version,
        actions,
        states,
        summary: parse_trace_summary(text),
    })
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct TraceSummary {
    pub deaths: i32,
    pub health: f32,
    pub food: i32,
    pub saturation: Option<f32>,
    pub exhaustion: Option<f32>,
    pub air: i32,
    pub burning: i32,
    pub end_tick: i64,
    pub played: i64,
    pub max_dist: f64,
    pub out_ticks: i64,
    pub out_no_step: i64,
    pub verdict: String,
    pub x: Option<i32>,
    pub y: Option<i32>,
    pub z: Option<i32>,
}

pub fn parse_trace_summary(text: &str) -> Option<TraceSummary> {
    for line in text.lines().rev() {
        if let Some(rest) = line.strip_prefix("end ") {
            let p: Vec<&str> = rest.split_whitespace().collect();
            // v2: deaths health food sat exh air burning endTick played maxDist outTicks outNoStep verdict x y z
            if p.len() >= 16 {
                return Some(TraceSummary {
                    deaths: p[0].parse().ok()?,
                    health: p[1].parse().ok()?,
                    food: p[2].parse().ok()?,
                    saturation: p[3].parse().ok(),
                    exhaustion: p[4].parse().ok(),
                    air: p[5].parse().ok()?,
                    burning: p[6].parse().ok()?,
                    end_tick: p[7].parse().ok()?,
                    played: p[8].parse().ok()?,
                    max_dist: p[9].parse().ok()?,
                    out_ticks: p[10].parse().ok()?,
                    out_no_step: p[11].parse().ok()?,
                    verdict: p[12].to_string(),
                    x: p[13].parse().ok(),
                    y: p[14].parse().ok(),
                    z: p[15].parse().ok(),
                });
            }
            // v1: deaths health food air burning endTick played maxDist outTicks outNoStep verdict
            if p.len() >= 11 {
                return Some(TraceSummary {
                    deaths: p[0].parse().ok()?,
                    health: p[1].parse().ok()?,
                    food: p[2].parse().ok()?,
                    saturation: None,
                    exhaustion: None,
                    air: p[3].parse().ok()?,
                    burning: p[4].parse().ok()?,
                    end_tick: p[5].parse().ok()?,
                    played: p[6].parse().ok()?,
                    max_dist: p[7].parse().ok()?,
                    out_ticks: p[8].parse().ok()?,
                    out_no_step: p[9].parse().ok()?,
                    verdict: p[10].to_string(),
                    x: None,
                    y: None,
                    z: None,
                });
            }
        }
    }
    None
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct SimConfig {
    pub id: String,
    pub kind: String,
    pub origin_x: i32,
    pub origin_y: i32,
    pub origin_z: i32,
    pub start_x: i32,
    pub start_y: i32,
    pub start_z: i32,
    pub track_x: f64,
    pub track_y: f64,
    pub track_z: f64,
    pub health: f32,
    pub food: i32,
    pub saturation: f32,
    pub air: i32,
    pub chest_tier: i32,
    pub start_tick: i64,
    pub budget: i64,
    /// Ticks from the start in which nothing hurts the player: a native replay's just joined, `SimCorpus.JOIN_SHIELD`.
    #[serde(default)]
    pub join_shield: i64,
    /// The health hunger leaves the player: ten on Easy, one on Normal, none on Hard (`HungerManager.update`).
    #[serde(default)]
    pub hunger_floor: f32,
    /// Parsed scene inventory. Closed-loop may consume edible items; trace replay ignores this list.
    #[serde(default)]
    pub items: Vec<(String, i32)>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct RustSimResult {
    pub id: String,
    pub mode: ExecutionMode,
    pub kind: String,
    pub verdict: Verdict,
    pub deaths: i32,
    pub health: f32,
    pub food: i32,
    pub saturation: f32,
    pub exhaustion: f32,
    pub air: i32,
    pub burning: i32,
    pub x: i32,
    pub y: i32,
    pub z: i32,
    pub end_tick: i64,
    pub played_ticks: i64,
    pub max_distance: f64,
    pub out_ticks: i64,
    pub out_no_step: i64,
    pub completed_steps: i32,
    pub actions_executed: usize,
    pub world_mutations: usize,
    pub blocked_moves: usize,
    pub fall_events: usize,
    pub last_hurt_by: String,
    pub init_us: u128,
    pub exec_us: u128,
    pub total_us: u128,
    pub grid_bytes: usize,
}

/// Persistent Rust-owned simulation world & state machine.
/// Keeps world state resident across all ticks and incremental block updates (zero per-tick recopy).
pub struct RustWorldEngine {
    pub grid: VoxelGrid,
    pub ox: i32,
    pub oy: i32,
    pub oz: i32,
    pub x: i32,
    pub y: i32,
    pub z: i32,
    pub health: f32,
    pub food: i32,
    pub saturation: f32,
    pub exhaustion: f32,
    pub air: i32,
    pub burning: i32,
    pub chest_tier: i32,
    pub tick: i64,
    pub start_tick: i64,
    pub budget: i64,
    pub join_shield: i64,
    pub hunger_floor: f32,
    pub deaths: i32,
    pub completed_steps: i32,
    pub gained: bool,
    pub last_hurt_by: String,
    pub last_hurt_tick: i64,
    pub last_hurt_amount: f32,
    pub out: OutTracker,
    pub world_mutations: usize,
    pub blocked_moves: usize,
    pub fall_events: usize,
    pub items: Vec<(String, i32)>,
}

impl RustWorldEngine {
    pub fn new(grid: VoxelGrid, cfg: &SimConfig) -> Self {
        let mut eng = Self {
            grid,
            ox: 0,
            oy: 0,
            oz: 0,
            x: 0,
            y: 0,
            z: 0,
            health: 20.0,
            food: 20,
            saturation: 5.0,
            exhaustion: 0.0,
            air: 300,
            burning: 0,
            chest_tier: 0,
            tick: 0,
            start_tick: 0,
            budget: 0,
            join_shield: 0,
            hunger_floor: 0.0,
            deaths: 0,
            completed_steps: 0,
            gained: false,
            last_hurt_by: String::new(),
            last_hurt_tick: -100,
            last_hurt_amount: 0.0,
            out: OutTracker::new(0.0, 0.0, 0.0),
            world_mutations: 0,
            blocked_moves: 0,
            fall_events: 0,
            items: Vec::new(),
        };
        eng.reset(cfg);
        eng
    }

    /// Reset player/runtime state for a new scene while keeping the world buffer.
    pub fn reset(&mut self, cfg: &SimConfig) {
        self.ox = cfg.origin_x;
        self.oy = cfg.origin_y;
        self.oz = cfg.origin_z;
        self.x = cfg.start_x;
        self.y = cfg.start_y;
        self.z = cfg.start_z;
        self.health = cfg.health;
        self.food = cfg.food;
        self.saturation = cfg.saturation;
        self.exhaustion = 0.0;
        self.air = cfg.air;
        self.burning = 0;
        self.chest_tier = cfg.chest_tier;
        self.tick = cfg.start_tick;
        self.start_tick = cfg.start_tick;
        self.budget = cfg.budget;
        self.join_shield = cfg.join_shield;
        self.hunger_floor = cfg.hunger_floor;
        self.deaths = 0;
        self.completed_steps = 0;
        self.gained = false;
        self.last_hurt_by.clear();
        self.last_hurt_tick = -100;
        self.last_hurt_amount = 0.0;
        self.out = OutTracker::new(cfg.track_x, cfg.track_y, cfg.track_z);
        self.world_mutations = 0;
        self.blocked_moves = 0;
        self.fall_events = 0;
        self.items = cfg.items.clone();
    }

    pub fn replace_grid(&mut self, grid: VoxelGrid) {
        self.grid = grid;
    }

    pub fn take_grid(&mut self) -> VoxelGrid {
        std::mem::replace(&mut self.grid, VoxelGrid::new(1, 1, 1).expect("1x1x1 grid"))
    }

    #[inline]
    pub fn block_at(&self, wx: i32, wy: i32, wz: i32) -> Block {
        if wy < MIN_Y {
            return Block::Bedrock;
        }
        self.grid.get(wx - self.ox, wy - self.oy, wz - self.oz)
    }

    #[inline]
    pub fn set_block(&mut self, wx: i32, wy: i32, wz: i32, block: Block) {
        if self.grid.set(wx - self.ox, wy - self.oy, wz - self.oz, block) {
            self.world_mutations += 1;
        }
    }

    /// Execute one incremental action inside the persistent Rust world.
    pub fn apply(&mut self, action: &SimAction) {
        match action {
            SimAction::Move { x, y, z } => {
                let feet = self.block_at(*x, *y, *z);
                let head = self.block_at(*x, *y + 1, *z);
                if feet.is_full_cube() || head.is_full_cube() {
                    self.blocked_moves += 1;
                }
                self.x = *x;
                self.y = *y;
                self.z = *z;
            }
            SimAction::SetBlock { x, y, z, block } => {
                self.set_block(*x, *y, *z, *block);
            }
            SimAction::Step {
                delta_ticks,
                without_step,
            } => {
                self.step_env(*delta_ticks, *without_step);
            }
            SimAction::Hurt { amount, cause } => {
                self.hurt(*amount, cause);
            }
            SimAction::Respawn { x, y, z } => {
                // Match `SimRun.die()` and vanilla Minecraft 1.21.1 respawn: health, food,
                // saturation, exhaustion, air, and burning all reset; tick += 40.
                self.deaths += 1;
                self.x = *x;
                self.y = *y;
                self.z = *z;
                self.health = 20.0;
                self.food = 20;
                self.saturation = 5.0;
                self.exhaustion = 0.0;
                self.air = 300;
                self.burning = 0;
                self.last_hurt_tick = -100;
                self.last_hurt_amount = 0.0;
                // `SimRun.die()` clears inventory then refreshTools(), so armor reduction ends.
                self.chest_tier = 0;
                self.tick += 40;
            }
            SimAction::Eat { item } => {
                self.eat(item);
            }
            SimAction::Chest { tier } => {
                self.chest_tier = *tier;
            }
            SimAction::StepCompleted => {
                self.completed_steps += 1;
            }
            SimAction::Gained => {
                self.gained = true;
            }
        }
    }

    /// Exact 5-tick substep environment loop matching `SimRun.pass()` + `SimRun.surroundings()`.
    pub fn step_env(&mut self, ticks: i64, without_step: bool) {
        let mut passed = 0i64;
        while passed < ticks && self.health > 0.0 {
            self.tick += 5;
            passed += 5;
            self.exhaustion += 0.012;
            if self.exhaustion >= 4.0 {
                self.exhaustion -= 4.0;
                if self.saturation > 0.0 {
                    self.saturation = (self.saturation - 1.0).max(0.0);
                } else {
                    self.food = (self.food - 1).max(0);
                }
            }
            if (self.tick / 5) % 16 == 0 {
                if self.food >= 18 && self.health < 20.0 {
                    self.health = (self.health + 1.0).min(20.0);
                }
                if self.food == 0 && self.health > self.hunger_floor {
                    self.hurt(1.0, "starved to death");
                }
            }
            self.surroundings();
            for i in (0..=4).rev() {
                self.out.tick(
                    self.x as f64,
                    self.y as f64,
                    self.z as f64,
                    self.tick - i,
                    without_step,
                );
            }
        }
    }

    /// Standalone gravity + hazard check for `ClosedLoopEnv` (never used during `TraceReplay`).
    pub fn apply_gravity_step(&mut self) {
        let below = self.block_at(self.x, self.y - 1, self.z);
        let feet = self.block_at(self.x, self.y, self.z);
        if !below.is_full_cube() && !feet.is_fluid() && !below.is_fluid() {
            let mut drop = 0i32;
            let mut ny = self.y;
            while ny > MIN_Y + 1 && !self.block_at(self.x, ny - 1, self.z).is_full_cube() {
                ny -= 1;
                drop += 1;
                if self.block_at(self.x, ny, self.z).is_fluid() {
                    break;
                }
                if drop >= 64 {
                    break;
                }
            }
            if drop > 0 {
                self.y = ny;
                self.fall_events += 1;
                let landing = self.block_at(self.x, ny, self.z);
                if !landing.is_fluid() && drop > 3 {
                    let dmg = (drop - 3) as f32;
                    self.hurt(dmg, "fell from a high place");
                    if self.health <= 0.0 {
                        self.deaths += 1;
                    }
                }
            }
        }
    }

    fn surroundings(&mut self) {
        let feet = self.block_at(self.x, self.y, self.z);
        let head = self.block_at(self.x, self.y + 1, self.z);
        if head == Block::Water {
            self.air -= 5;
            if self.air <= -20 {
                self.air += 20;
                self.hurt(2.0, "drowned");
            }
        } else {
            self.air = (self.air + 20).min(300);
        }
        if feet == Block::Lava || head == Block::Lava {
            if (self.tick / 5) % 2 == 0 {
                self.hurt(4.0, "tried to swim in lava");
            }
            self.burning = 300;
        } else if feet == Block::Water || head == Block::Water {
            self.burning = 0;
        }
        if self.block_at(self.x, self.y - 1, self.z) == Block::Magma && (self.tick / 5) % 4 == 0 {
            self.hurt(1.0, "discovered the floor was lava");
        }
        if (self.tick / 5) % 2 == 0 && self.touching_cactus() {
            self.hurt(1.0, "was pricked to death");
        }
        let in_fire = feet == Block::Fire || head == Block::Fire;
        let in_soul_fire = feet == Block::SoulFire || head == Block::SoulFire;
        if in_fire || in_soul_fire {
            self.burning = self.burning.max(160);
            if (self.tick / 5) % 2 == 0 {
                self.hurt(if in_soul_fire { 2.0 } else { 1.0 }, "burned to death");
            }
        }
        if self.burning > 0 {
            self.burning -= 5;
            if (self.tick / 5) % 4 == 0
                && feet != Block::Lava
                && head != Block::Lava
                && !in_fire
                && !in_soul_fire
            {
                self.hurt(1.0, "burned to death");
            }
        }
    }

    fn touching_cactus(&self) -> bool {
        let cactus = |x, y, z| self.block_at(x, y, z) == Block::Cactus;
        cactus(self.x, self.y, self.z)
            || cactus(self.x, self.y + 1, self.z)
            || cactus(self.x + 1, self.y, self.z)
            || cactus(self.x - 1, self.y, self.z)
            || cactus(self.x, self.y, self.z + 1)
            || cactus(self.x, self.y, self.z - 1)
            || cactus(self.x + 1, self.y + 1, self.z)
            || cactus(self.x - 1, self.y + 1, self.z)
            || cactus(self.x, self.y + 1, self.z + 1)
            || cactus(self.x, self.y + 1, self.z - 1)
    }

    fn eat(&mut self, item: &str) {
        let (food_gain, sat_gain) = match item {
            "cooked_meat" => (8, 12.8),
            "bread" => (5, 6.0),
            _ => (3, 1.8),
        };
        self.food = (self.food + food_gain).min(20);
        self.saturation = (self.saturation + sat_gain).min(self.food as f32);
    }

    pub fn item_count(&self, name: &str) -> i32 {
        self.items
            .iter()
            .find(|(item, _)| item == name)
            .map(|(_, count)| *count)
            .unwrap_or(0)
    }

    fn take_item(&mut self, name: &str) -> bool {
        if let Some((_, count)) = self.items.iter_mut().find(|(item, _)| item == name) {
            if *count > 0 {
                *count -= 1;
                return true;
            }
        }
        false
    }

    /// Same eat choice as `SimRun`: cooked meat, then bread, then raw meat, only when `SurvivalPolicy.worthEating` with nutrition 5.
    fn closed_loop_food(&self) -> Option<&'static str> {
        let edible = self.item_count("bread") + self.item_count("cooked_meat") + self.item_count("raw_meat");
        if edible <= 0 || !worth_eating(self.food, 5, self.health < 20.0) {
            return None;
        }
        if self.item_count("cooked_meat") > 0 {
            Some("cooked_meat")
        } else if self.item_count("bread") > 0 {
            Some("bread")
        } else {
            Some("raw_meat")
        }
    }

    /// Closed-loop eat: 32-tick use animation, then consume one parsed item. Trace replay does not call this.
    pub fn try_closed_loop_eat(&mut self, remaining: i64) -> i64 {
        let Some(item) = self.closed_loop_food() else {
            return 0;
        };
        if remaining < 32 {
            return 0;
        }
        self.step_env(32, false);
        if self.health > 0.0 && self.take_item(item) {
            self.eat(item);
        }
        32
    }

    fn hurt(&mut self, amount: f32, cause: &str) {
        if amount <= 0.0 || self.tick - self.start_tick < self.join_shield {
            return;
        }
        let effective = if self.tick - self.last_hurt_tick < 10 {
            if amount <= self.last_hurt_amount {
                return;
            }
            let diff = amount - self.last_hurt_amount;
            self.last_hurt_amount = amount;
            diff
        } else {
            self.last_hurt_tick = self.tick;
            self.last_hurt_amount = amount;
            amount
        };
        let reduction = if self.chest_tier >= 3 { 0.24 } else { 0.0 };
        self.health -= effective * (1.0 - reduction);
        self.exhaustion += 0.1;
        self.last_hurt_by = cause.to_string();
    }

    pub fn snapshot(&self) -> TraceState {
        TraceState {
            tick: self.tick,
            health: self.health,
            food: self.food,
            saturation: self.saturation,
            exhaustion: self.exhaustion,
            air: self.air,
            burning: self.burning,
            x: self.x,
            y: self.y,
            z: self.z,
        }
    }

    pub fn first_state_divergence(&self, expected: &TraceState, op: &str) -> Option<Divergence> {
        let actual = self.snapshot();
        let check = |field: &str, exp: String, act: String, same: bool| {
            if same {
                None
            } else {
                Some(Divergence {
                    tick: expected.tick,
                    op: op.to_string(),
                    field: field.to_string(),
                    expected: exp,
                    actual: act,
                    context: format!(
                        "rust tick={} pos={},{},{} java pos={},{},{}",
                        actual.tick, actual.x, actual.y, actual.z, expected.x, expected.y, expected.z
                    ),
                })
            }
        };
        check("tick", expected.tick.to_string(), actual.tick.to_string(), actual.tick == expected.tick)
            .or_else(|| {
                check(
                    "health",
                    format!("{:.4}", expected.health),
                    format!("{:.4}", actual.health),
                    (actual.health - expected.health).abs() < 1e-3,
                )
            })
            .or_else(|| check("food", expected.food.to_string(), actual.food.to_string(), actual.food == expected.food))
            .or_else(|| {
                check(
                    "saturation",
                    format!("{:.4}", expected.saturation),
                    format!("{:.4}", actual.saturation),
                    (actual.saturation - expected.saturation).abs() < 1e-3,
                )
            })
            .or_else(|| {
                check(
                    "exhaustion",
                    format!("{:.4}", expected.exhaustion),
                    format!("{:.4}", actual.exhaustion),
                    (actual.exhaustion - expected.exhaustion).abs() < 1e-3,
                )
            })
            .or_else(|| check("air", expected.air.to_string(), actual.air.to_string(), actual.air == expected.air))
            .or_else(|| {
                check(
                    "burning",
                    expected.burning.to_string(),
                    actual.burning.to_string(),
                    actual.burning == expected.burning,
                )
            })
            .or_else(|| check("x", expected.x.to_string(), actual.x.to_string(), actual.x == expected.x))
            .or_else(|| check("y", expected.y.to_string(), actual.y.to_string(), actual.y == expected.y))
            .or_else(|| check("z", expected.z.to_string(), actual.z.to_string(), actual.z == expected.z))
    }

    pub fn grid_bytes(&self) -> usize {
        self.grid.sx * self.grid.sy * self.grid.sz
    }

    pub fn finish(
        &self,
        cfg: &SimConfig,
        mode: ExecutionMode,
        actions_executed: usize,
        init_us: u128,
        exec_us: u128,
    ) -> RustSimResult {
        let played = self.tick - self.start_tick;
        let verdict = evaluate_verdict(&VerdictInput {
            kind: &cfg.kind,
            deaths: self.deaths,
            end_tick: self.tick,
            played,
            budget: cfg.budget,
            out: &self.out,
            gained: self.gained,
            // Java says it in its trace; played by Rust alone nothing does.
            gain_observable: matches!(mode, ExecutionMode::TraceReplay),
            completed_steps: self.completed_steps,
        });
        RustSimResult {
            id: cfg.id.clone(),
            mode,
            kind: cfg.kind.clone(),
            verdict,
            deaths: self.deaths,
            health: self.health,
            food: self.food,
            saturation: self.saturation,
            exhaustion: self.exhaustion,
            air: self.air,
            burning: self.burning,
            x: self.x,
            y: self.y,
            z: self.z,
            end_tick: self.tick,
            played_ticks: played,
            max_distance: self.out.max_dist,
            out_ticks: self.out.ticks(self.tick),
            out_no_step: self.out.no_step,
            completed_steps: self.completed_steps,
            actions_executed,
            world_mutations: self.world_mutations,
            blocked_moves: self.blocked_moves,
            fall_events: self.fall_events,
            last_hurt_by: self.last_hurt_by.clone(),
            init_us,
            exec_us,
            total_us: init_us + exec_us,
            grid_bytes: self.grid_bytes(),
        }
    }
}

/// Matches `SurvivalPolicy.worthEating`: nutrition is always 5 in `SimRun`'s eat check.
pub fn worth_eating(food_level: i32, nutrition: i32, hurt: bool) -> bool {
    if food_level >= 20 {
        return false;
    }
    if hurt || food_level <= 6 {
        return true;
    }
    food_level + nutrition <= 21
}

/// Replay a recorded Java action trace on a persistent Rust world.
pub fn run_trace_replay(
    grid: VoxelGrid,
    cfg: &SimConfig,
    actions: &[SimAction],
    init_us: u128,
) -> RustSimResult {
    run_trace_replay_checked(grid, cfg, actions, &[], init_us).0
}

/// Replay a trace and, when Java `st` checkpoints are present, return the first divergent operation.
pub fn run_trace_replay_checked(
    grid: VoxelGrid,
    cfg: &SimConfig,
    actions: &[SimAction],
    states: &[TraceState],
    init_us: u128,
) -> (RustSimResult, Option<Divergence>) {
    let mut eng = RustWorldEngine::new(grid, cfg);
    run_trace_replay_on(&mut eng, cfg, actions, states, init_us)
}

pub fn run_trace_replay_on(
    eng: &mut RustWorldEngine,
    cfg: &SimConfig,
    actions: &[SimAction],
    states: &[TraceState],
    init_us: u128,
) -> (RustSimResult, Option<Divergence>) {
    let t0 = Instant::now();
    let mut state_idx = 0usize;
    let mut first = None;
    if let Some(expected) = states.first() {
        first = eng.first_state_divergence(expected, "start");
        state_idx = 1;
    }
    for a in actions {
        eng.apply(a);
        if first.is_none() {
            let needs_checkpoint = matches!(
                a,
                SimAction::Step { .. } | SimAction::Eat { .. } | SimAction::Respawn { .. }
            );
            if needs_checkpoint {
                if let Some(expected) = states.get(state_idx) {
                    let op = match a {
                        SimAction::Step { delta_ticks, without_step } => {
                            format!("step {delta_ticks} {}", if *without_step { 1 } else { 0 })
                        }
                        SimAction::Eat { item } => format!("eat {item}"),
                        SimAction::Respawn { x, y, z } => format!("respawn {x} {y} {z}"),
                        _ => "op".into(),
                    };
                    first = eng.first_state_divergence(expected, &op);
                    state_idx += 1;
                }
            }
        } else if matches!(
            a,
            SimAction::Step { .. } | SimAction::Eat { .. } | SimAction::Respawn { .. }
        ) {
            state_idx += 1;
        }
    }
    if first.is_none() {
        if let Some(expected) = states.last() {
            first = eng.first_state_divergence(expected, "final");
        }
    }
    let exec_us = t0.elapsed().as_micros();
    let result = eng.finish(cfg, ExecutionMode::TraceReplay, actions.len(), init_us, exec_us);
    (result, first)
}

/// Standalone Rust environmental execution (gravity, drowning, lava, magma, hunger, OutTracker).
/// Does NOT claim to simulate Java AI decisions or hostile mob combat.
pub fn run_closed_loop_env(grid: VoxelGrid, cfg: &SimConfig, init_us: u128) -> RustSimResult {
    let mut eng = RustWorldEngine::new(grid, cfg);
    run_closed_loop_on(&mut eng, cfg, init_us)
}

pub fn run_closed_loop_on(eng: &mut RustWorldEngine, cfg: &SimConfig, init_us: u128) -> RustSimResult {
    let t0 = Instant::now();
    let mut steps = 0usize;
    let mut remaining = cfg.budget.max(0);
    while remaining > 0 && eng.health > 0.0 {
        eng.apply_gravity_step();
        if eng.health <= 0.0 {
            eng.deaths = 1;
            break;
        }
        let eaten = eng.try_closed_loop_eat(remaining);
        if eaten > 0 {
            if eng.health <= 0.0 {
                eng.deaths = 1;
                break;
            }
            remaining -= eaten;
            steps += 1;
            continue;
        }
        let step = remaining.min(20);
        eng.step_env(step, false);
        if eng.health <= 0.0 {
            eng.deaths = 1;
            break;
        }
        remaining -= step;
        steps += 1;
    }
    let exec_us = t0.elapsed().as_micros();
    eng.finish(cfg, ExecutionMode::ClosedLoopEnv, steps, init_us, exec_us)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn base_cfg(kind: &str, budget: i64) -> SimConfig {
        SimConfig {
            id: "unit".into(),
            kind: kind.into(),
            origin_x: 0,
            origin_y: 0,
            origin_z: 0,
            start_x: 4,
            start_y: 4,
            start_z: 4,
            track_x: 4.5,
            track_y: 4.0,
            track_z: 4.5,
            health: 20.0,
            food: 20,
            saturation: 5.0,
            air: 300,
            chest_tier: 0,
            start_tick: 0,
            budget,
            join_shield: 0,
            hunger_floor: 0.0,
            items: Vec::new(),
        }
    }

    #[test]
    fn drowning_lava_and_magma_match_simrun() {
        let mut g = VoxelGrid::new(9, 9, 9).unwrap();
        g.set(4, 3, 4, Block::Magma);
        let cfg = base_cfg("death", 400);
        let r = run_closed_loop_env(g, &cfg, 0);
        // 400 ticks / 20 = 20 magma hits = 20 hp -> dead (regen from full food keeps player alive longer)
        assert!(r.health < 20.0 || r.deaths > 0);
        assert_eq!(r.mode, ExecutionMode::ClosedLoopEnv);

        let mut wg = VoxelGrid::new(9, 9, 9).unwrap();
        wg.set(4, 3, 4, Block::Stone);
        wg.set(4, 4, 4, Block::Water);
        wg.set(4, 5, 4, Block::Water);
        let wr = run_closed_loop_env(wg, &base_cfg("death", 1000), 0);
        assert_eq!(wr.deaths, 1);
        assert_eq!(wr.last_hurt_by, "drowned");

        let mut cg = VoxelGrid::new(9, 9, 9).unwrap();
        cg.set(4, 3, 4, Block::Stone);
        cg.set(5, 4, 4, Block::Cactus);
        let cr = run_closed_loop_env(cg, &base_cfg("death", 40), 0);
        assert!(cr.health < 20.0);
        assert_eq!(cr.last_hurt_by, "was pricked to death");

        let mut fg = VoxelGrid::new(9, 9, 9).unwrap();
        fg.set(4, 3, 4, Block::Stone);
        fg.set(4, 4, 4, Block::Fire);
        let fr = run_closed_loop_env(fg, &base_cfg("death", 40), 0);
        assert!(fr.health < 20.0);
        assert_eq!(fr.last_hurt_by, "burned to death");
    }

    #[test]
    fn closed_loop_eats_parsed_bread_when_hungry() {
        let mut g = VoxelGrid::new(9, 9, 9).unwrap();
        g.set(4, 3, 4, Block::Stone);
        let mut hungry = base_cfg("death", 40);
        hungry.food = 6;
        hungry.health = 12.0;
        hungry.items = vec![("bread".into(), 1)];
        let fed = run_closed_loop_env(g.clone(), &hungry, 0);
        assert_eq!(fed.deaths, 0);
        assert_eq!(fed.food, 11);

        let mut empty = hungry.clone();
        empty.items.clear();
        let starved = run_closed_loop_env(g, &empty, 0);
        assert!(starved.food <= 6);
        assert!(starved.food < fed.food);
    }

    #[test]
    fn fall_damage_and_incremental_block_mutation() {
        let mut g = VoxelGrid::new(9, 16, 9).unwrap();
        g.set(4, 1, 4, Block::Stone);
        let mut cfg = base_cfg("death", 20);
        cfg.start_y = 10; // drops 8 blocks -> 5 fall damage
        let r = run_closed_loop_env(g, &cfg, 0);
        assert_eq!(r.fall_events, 1);
        assert_eq!(r.last_hurt_by, "fell from a high place");
        assert!(r.health < 16.0);

        let g2 = VoxelGrid::new(9, 9, 9).unwrap();
        let actions = vec![
            SimAction::SetBlock {
                x: 4,
                y: 3,
                z: 4,
                block: Block::Stone,
            },
            SimAction::Move { x: 14, y: 4, z: 4 },
            SimAction::Step {
                delta_ticks: 2000,
                without_step: false,
            },
        ];
        let tr = run_trace_replay(g2, &base_cfg("spell", 3600), &actions, 0);
        assert_eq!(tr.world_mutations, 1);
        assert_eq!(tr.mode, ExecutionMode::TraceReplay);
        assert!(tr.max_distance >= 9.0);
        assert!(tr.out_ticks >= 1800);
        // played = 2000 < 3600 -> Running
        assert_eq!(tr.verdict, Verdict::Running);
    }

    #[test]
    fn trace_parser_and_verdict_boundaries() {
        let txt = "set 1 2 3 STONE\nmove 10 4 4\nstep 100 1\nhurt 3.5 zombie\ndone\nend 0 16.5 20 300 0 100 100 5.5 0 0 UNAVAILABLE\n";
        let acts = parse_trace(txt).unwrap();
        assert_eq!(acts.len(), 5);
        let sum = parse_trace_summary(txt).unwrap();
        assert_eq!(sum.food, 20);
        assert_eq!(sum.verdict, "UNAVAILABLE");
        assert_eq!(sum.saturation, None);
    }

    #[test]
    fn trace_v2_eat_and_respawn_match_java_die_semantics() {
        let txt = "\
# kindred-trace 2
st 0 20.000000 10 1.000000 0.000000 300 0 4 4 4
step 5 0
st 5 20.000000 10 1.000000 0.012000 300 0 4 4 4
eat bread
st 5 20.000000 15 7.000000 0.012000 300 0 4 4 4
respawn 4 4 4
st 45 20.000000 20 5.000000 0.000000 300 0 4 4 4
end 1 20.000000 20 5.000000 0.000000 300 0 45 45 0.000000 0 0 FAILED 4 4 4
";
        let parsed = parse_trace_file(txt).unwrap();
        assert_eq!(parsed.version, 2);
        assert_eq!(parsed.states.len(), 4);
        let sum = parsed.summary.unwrap();
        assert_eq!(sum.saturation, Some(5.0));
        assert_eq!(sum.exhaustion, Some(0.0));
        assert_eq!(sum.x, Some(4));

        let mut g = VoxelGrid::new(9, 9, 9).unwrap();
        g.set(4, 3, 4, Block::Stone);
        let mut cfg = base_cfg("death", 40);
        cfg.food = 10;
        cfg.saturation = 1.0;
        cfg.start_tick = 0;
        let (r, div) = run_trace_replay_checked(g, &cfg, &parsed.actions, &parsed.states, 0);
        assert!(div.is_none(), "{div:?}");
        assert_eq!(r.food, 20);
        assert_eq!(r.exhaustion, 0.0);
        assert_eq!(r.air, 300);
        assert_eq!(r.burning, 0);
        assert_eq!(r.deaths, 1);
    }

    #[test]
    fn rejects_unsupported_trace_version() {
        let err = parse_trace_file("# kindred-trace 99\n").unwrap_err();
        assert!(err.contains("unsupported trace version"));
    }

    #[test]
    fn chest_armor_reduces_hurt_and_respawn_clears_it() {
        let txt = "\
# kindred-trace 2
chest 3
st 0 20.000000 20 5.000000 0.000000 300 0 4 4 4
hurt 2.000000 zombie
chest 0
respawn 4 4 4
st 40 20.000000 20 5.000000 0.000000 300 0 4 4 4
hurt 2.000000 zombie
st 40 18.000000 20 5.000000 0.100000 300 0 4 4 4
end 1 18.000000 20 5.000000 0.100000 300 0 40 40 0.000000 0 0 FAILED 4 4 4
";
        let parsed = parse_trace_file(txt).unwrap();
        let mut g = VoxelGrid::new(9, 9, 9).unwrap();
        g.set(4, 3, 4, Block::Stone);
        let mut cfg = base_cfg("death", 40);
        cfg.chest_tier = 0;
        let (r, div) = run_trace_replay_checked(g, &cfg, &parsed.actions, &parsed.states, 0);
        assert!(div.is_none(), "{div:?}");
        assert!((r.health - 18.0).abs() < 1e-5);
        assert_eq!(r.deaths, 1);
    }

    #[test]
    fn hurt_iframes_block_equal_and_apply_excess_within_10_ticks() {
        let mut g = VoxelGrid::new(9, 9, 9).unwrap();
        g.set(4, 3, 4, Block::Stone);
        let cfg = base_cfg("death", 40);
        let actions = vec![
            SimAction::Hurt { amount: 2.5, cause: "was slain by Zombie".into() },
            // Same tick, equal damage -> ignored (0 extra damage).
            SimAction::Hurt { amount: 2.5, cause: "was slain by Zombie".into() },
            // Same tick, larger damage -> only excess (4.0 - 2.5 = 1.5) applied.
            SimAction::Hurt { amount: 4.0, cause: "was shot by Skeleton".into() },
            SimAction::Step { delta_ticks: 10, without_step: false },
            // At +10 ticks, immunity window ended -> full 2.5 applied.
            SimAction::Hurt { amount: 2.5, cause: "was slain by Zombie".into() },
        ];
        let mut eng = RustWorldEngine::new(g, &cfg);
        for a in &actions {
            eng.apply(a);
        }
        // Total damage: 2.5 + 1.5 + 2.5 = 6.5 -> health 13.5.
        assert!((eng.health - 13.5).abs() < 1e-4, "health={}", eng.health);
    }

    #[test]
    fn final_move_after_last_mutation_is_traced() {
        let txt = "\
# kindred-trace 2
st 0 20.000000 20 5.000000 0.000000 300 0 4 6 4
set 4 5 4 AIR
set 4 6 4 DIRT
move 4 4 4
st 0 20.000000 20 5.000000 0.000000 300 0 4 4 4
end 0 20.000000 20 5.000000 0.000000 300 0 0 0 0.000000 0 0 RUNNING 4 4 4
";
        let parsed = parse_trace_file(txt).unwrap();
        let mut g = VoxelGrid::new(9, 9, 9).unwrap();
        g.set(4, 5, 4, Block::Stone);
        g.set(4, 6, 4, Block::Air);
        let mut cfg = base_cfg("spell", 40);
        cfg.start_y = 6;
        cfg.track_y = 6.0;
        let (r, div) = run_trace_replay_checked(g, &cfg, &parsed.actions, &parsed.states, 0);
        assert!(div.is_none(), "{div:?}");
        assert_eq!((r.x, r.y, r.z), (4, 4, 4));
    }

    #[test]
    fn a_stuck_spell_is_judged_by_its_gain_and_never_left_open_in_a_replay() {
        let out = OutTracker::new(0.0, 0.0, 0.0);
        let judge = |kind: &str, deaths: i32, gained: bool, gain_observable: bool| {
            evaluate_verdict(&VerdictInput {
                kind,
                deaths,
                end_tick: 3605,
                played: 3605,
                budget: 3600,
                out: &out,
                gained,
                gain_observable,
                completed_steps: 5,
            })
        };
        assert_eq!(judge("spell", 0, false, true), Verdict::Failed);
        assert_eq!(judge("spell", 0, true, true), Verdict::Gained);
        assert_eq!(judge("spell", 1, true, true), Verdict::Gained);
        assert_eq!(judge("spell", 1, false, true), Verdict::Failed);
        assert_eq!(judge("spell", 0, false, false), Verdict::Unavailable);
        assert_eq!(judge("death", 1, true, true), Verdict::Failed);
        assert_eq!(parse_trace("gain\n").unwrap(), vec![SimAction::Gained]);
    }

    #[test]
    fn a_player_just_joined_is_hurt_by_nothing_till_its_shield_is_over() {
        let mut g = VoxelGrid::new(9, 9, 9).unwrap();
        g.set(4, 3, 4, Block::Stone);
        let mut cfg = base_cfg("death", 100);
        cfg.join_shield = 59;
        let hit = || SimAction::Hurt { amount: 2.5, cause: "was slain by Zombie".into() };
        let step = |t| SimAction::Step { delta_ticks: t, without_step: false };
        let mut eng = RustWorldEngine::new(g, &cfg);
        let full = eng.health;
        for action in [hit(), step(55), hit()] {
            eng.apply(&action);
        }
        assert_eq!(eng.health, full);
        for action in [step(5), hit()] {
            eng.apply(&action);
        }
        assert_eq!(eng.health, full - 2.5);
    }
}
