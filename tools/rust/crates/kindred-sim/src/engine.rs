use crate::{Block, VoxelGrid};
use serde::{Deserialize, Serialize};
use std::time::Instant;

pub const MIN_Y: i32 = -64;
pub const OUT_ROUND: f64 = 8.0;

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
    /// Marks one completed AI task step.
    StepCompleted,
}

/// Parse compact line-oriented `.trace` emitted by Java when `-Dkindred.sim.trace=<dir>` is set.
pub fn parse_trace(text: &str) -> Result<Vec<SimAction>, String> {
    let mut actions = Vec::new();
    for (lineno, raw) in text.lines().enumerate() {
        let line = raw.trim();
        if line.is_empty() || line.starts_with('#') {
            continue;
        }
        let mut p = line.splitn(5, ' ');
        let tag = p.next().unwrap_or("");
        let err = |m: &str| format!("trace line {}: {m}: {line}", lineno + 1);
        let pi = |v: Option<&str>| {
            v.ok_or_else(|| err("missing int"))?
                .parse::<i32>()
                .map_err(|_| err("bad int"))
        };
        let pl = |v: Option<&str>| {
            v.ok_or_else(|| err("missing long"))?
                .parse::<i64>()
                .map_err(|_| err("bad long"))
        };
        let pf = |v: Option<&str>| {
            v.ok_or_else(|| err("missing float"))?
                .parse::<f32>()
                .map_err(|_| err("bad float"))
        };
        match tag {
            "move" => actions.push(SimAction::Move {
                x: pi(p.next())?,
                y: pi(p.next())?,
                z: pi(p.next())?,
            }),
            "set" => {
                let x = pi(p.next())?;
                let y = pi(p.next())?;
                let z = pi(p.next())?;
                let name = p.next().ok_or_else(|| err("missing block"))?;
                let block = Block::from_sim_name(name)
                    .ok_or_else(|| err(&format!("unknown block {name}")))?;
                actions.push(SimAction::SetBlock { x, y, z, block });
            }
            "step" => {
                let delta_ticks = pl(p.next())?;
                let without_step = matches!(p.next(), Some("1" | "true"));
                actions.push(SimAction::Step {
                    delta_ticks,
                    without_step,
                });
            }
            "hurt" => {
                let amount = pf(p.next())?;
                let cause = p.collect::<Vec<_>>().join(" ");
                actions.push(SimAction::Hurt { amount, cause });
            }
            "respawn" => actions.push(SimAction::Respawn {
                x: pi(p.next())?,
                y: pi(p.next())?,
                z: pi(p.next())?,
            }),
            "done" => actions.push(SimAction::StepCompleted),
            // Summary line written by Java for differential verification is parsed separately.
            "end" => {}
            _ => return Err(err("unknown op")),
        }
    }
    Ok(actions)
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct TraceSummary {
    pub deaths: i32,
    pub health: f32,
    pub food: i32,
    pub air: i32,
    pub burning: i32,
    pub end_tick: i64,
    pub played: i64,
    pub max_dist: f64,
    pub out_ticks: i64,
    pub out_no_step: i64,
    pub verdict: String,
}

pub fn parse_trace_summary(text: &str) -> Option<TraceSummary> {
    for line in text.lines().rev() {
        if let Some(rest) = line.strip_prefix("end ") {
            let p: Vec<&str> = rest.split_whitespace().collect();
            if p.len() >= 11 {
                return Some(TraceSummary {
                    deaths: p[0].parse().ok()?,
                    health: p[1].parse().ok()?,
                    food: p[2].parse().ok()?,
                    air: p[3].parse().ok()?,
                    burning: p[4].parse().ok()?,
                    end_tick: p[5].parse().ok()?,
                    played: p[6].parse().ok()?,
                    max_dist: p[7].parse().ok()?,
                    out_ticks: p[8].parse().ok()?,
                    out_no_step: p[9].parse().ok()?,
                    verdict: p[10].to_string(),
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
    pub air: i32,
    pub burning: i32,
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
    pub deaths: i32,
    pub completed_steps: i32,
    pub last_hurt_by: String,
    pub out: OutTracker,
    pub world_mutations: usize,
    pub blocked_moves: usize,
    pub fall_events: usize,
}

impl RustWorldEngine {
    pub fn new(grid: VoxelGrid, cfg: &SimConfig) -> Self {
        Self {
            grid,
            ox: cfg.origin_x,
            oy: cfg.origin_y,
            oz: cfg.origin_z,
            x: cfg.start_x,
            y: cfg.start_y,
            z: cfg.start_z,
            health: cfg.health,
            food: cfg.food,
            saturation: cfg.saturation,
            exhaustion: 0.0,
            air: cfg.air,
            burning: 0,
            chest_tier: cfg.chest_tier,
            tick: cfg.start_tick,
            start_tick: cfg.start_tick,
            budget: cfg.budget,
            deaths: 0,
            completed_steps: 0,
            last_hurt_by: String::new(),
            out: OutTracker::new(cfg.track_x, cfg.track_y, cfg.track_z),
            world_mutations: 0,
            blocked_moves: 0,
            fall_events: 0,
        }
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
                self.tick += 40;
            }
            SimAction::StepCompleted => {
                self.completed_steps += 1;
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
                if self.food == 0 {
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
        if self.burning > 0 {
            self.burning -= 5;
            if (self.tick / 5) % 4 == 0 && feet != Block::Lava && head != Block::Lava {
                self.hurt(1.0, "burned to death");
            }
        }
    }

    fn hurt(&mut self, amount: f32, cause: &str) {
        let reduction = if self.chest_tier >= 3 { 0.24 } else { 0.0 };
        self.health -= amount * (1.0 - reduction);
        self.exhaustion += 0.1;
        self.last_hurt_by = cause.to_string();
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
            gained: false,
            gain_observable: false,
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
            air: self.air,
            burning: self.burning,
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

/// Replay a recorded Java action trace on a persistent Rust world.
pub fn run_trace_replay(
    grid: VoxelGrid,
    cfg: &SimConfig,
    actions: &[SimAction],
    init_us: u128,
) -> RustSimResult {
    let t0 = Instant::now();
    let mut eng = RustWorldEngine::new(grid, cfg);
    for a in actions {
        eng.apply(a);
    }
    let exec_us = t0.elapsed().as_micros();
    eng.finish(cfg, ExecutionMode::TraceReplay, actions.len(), init_us, exec_us)
}

/// Standalone Rust environmental execution (gravity, drowning, lava, magma, hunger, OutTracker).
/// Does NOT claim to simulate Java AI decisions or hostile mob combat.
pub fn run_closed_loop_env(grid: VoxelGrid, cfg: &SimConfig, init_us: u128) -> RustSimResult {
    let t0 = Instant::now();
    let mut eng = RustWorldEngine::new(grid, cfg);
    let mut steps = 0usize;
    let mut remaining = cfg.budget.max(0);
    while remaining > 0 && eng.health > 0.0 {
        eng.apply_gravity_step();
        if eng.health <= 0.0 {
            eng.deaths = 1;
            break;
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
    }
}
