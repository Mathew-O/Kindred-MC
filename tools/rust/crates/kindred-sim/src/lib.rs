pub mod capability;
pub mod engine;
pub mod fidelity;

use serde::{Deserialize, Serialize};

/// Simulator block vocabulary matching `companion-sim`'s `SimWorld.Block` (F-35f).
/// Unknown blocks are never silently coerced to `Air` or safe solids in this crate.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash, Serialize, Deserialize)]
#[repr(u8)]
pub enum Block {
    Air = 0,
    Stone,
    Cobble,
    Dirt,
    Grass,
    Sand,
    Gravel,
    Log,
    Leaves,
    Planks,
    Water,
    Lava,
    CoalOre,
    IronOre,
    DiamondOre,
    Bedrock,
    Obsidian,
    Table,
    Furnace,
    Torch,
    Magma,
    Bamboo,
    Chain,
    Dripstone,
    Netherrack,
    Fence,
    Basalt,
    Cobweb,
    Melon,
    Blackstone,
    QuartzOre,
    Ice,
    Cactus,
    Spawner,
    Chest,
    Fire,
    SoulFire,
    SoulSand,
    Bed,
    Cocoa,
    Amethyst,
    Dripleaf,
    Sculk,
    Stair,
    Trapdoor,
    Slab,
    Door,
    Ladder,
    Candle,
    Pot,
}

impl Block {
    pub fn as_sim_name(self) -> &'static str {
        match self {
            Block::Air => "AIR",
            Block::Stone => "STONE",
            Block::Cobble => "COBBLE",
            Block::Dirt => "DIRT",
            Block::Grass => "GRASS",
            Block::Sand => "SAND",
            Block::Gravel => "GRAVEL",
            Block::Log => "LOG",
            Block::Leaves => "LEAVES",
            Block::Planks => "PLANKS",
            Block::Water => "WATER",
            Block::Lava => "LAVA",
            Block::CoalOre => "COAL_ORE",
            Block::IronOre => "IRON_ORE",
            Block::DiamondOre => "DIAMOND_ORE",
            Block::Bedrock => "BEDROCK",
            Block::Obsidian => "OBSIDIAN",
            Block::Table => "TABLE",
            Block::Furnace => "FURNACE",
            Block::Torch => "TORCH",
            Block::Magma => "MAGMA",
            Block::Bamboo => "BAMBOO",
            Block::Chain => "CHAIN",
            Block::Dripstone => "DRIPSTONE",
            Block::Netherrack => "NETHERRACK",
            Block::Fence => "FENCE",
            Block::Basalt => "BASALT",
            Block::Cobweb => "COBWEB",
            Block::Melon => "MELON",
            Block::Blackstone => "BLACKSTONE",
            Block::QuartzOre => "QUARTZ_ORE",
            Block::Ice => "ICE",
            Block::Cactus => "CACTUS",
            Block::Spawner => "SPAWNER",
            Block::Chest => "CHEST",
            Block::Fire => "FIRE",
            Block::SoulFire => "SOUL_FIRE",
            Block::SoulSand => "SOUL_SAND",
            Block::Bed => "BED",
            Block::Cocoa => "COCOA",
            Block::Amethyst => "AMETHYST",
            Block::Dripleaf => "DRIPLEAF",
            Block::Sculk => "SCULK",
            Block::Stair => "STAIR",
            Block::Trapdoor => "TRAPDOOR",
            Block::Slab => "SLAB",
            Block::Door => "DOOR",
            Block::Ladder => "LADDER",
            Block::Candle => "CANDLE",
            Block::Pot => "POT",
        }
    }

    pub fn from_sim_name(name: &str) -> Option<Self> {
        Some(match name {
            "AIR" => Block::Air,
            "STONE" => Block::Stone,
            "COBBLE" => Block::Cobble,
            "DIRT" => Block::Dirt,
            "GRASS" => Block::Grass,
            "SAND" => Block::Sand,
            "GRAVEL" => Block::Gravel,
            "LOG" => Block::Log,
            "LEAVES" => Block::Leaves,
            "PLANKS" => Block::Planks,
            "WATER" => Block::Water,
            "LAVA" => Block::Lava,
            "COAL_ORE" => Block::CoalOre,
            "IRON_ORE" => Block::IronOre,
            "DIAMOND_ORE" => Block::DiamondOre,
            "BEDROCK" => Block::Bedrock,
            "OBSIDIAN" => Block::Obsidian,
            "TABLE" => Block::Table,
            "FURNACE" => Block::Furnace,
            "TORCH" => Block::Torch,
            "MAGMA" => Block::Magma,
            "BAMBOO" => Block::Bamboo,
            "CHAIN" => Block::Chain,
            "DRIPSTONE" => Block::Dripstone,
            "NETHERRACK" => Block::Netherrack,
            "FENCE" => Block::Fence,
            "BASALT" => Block::Basalt,
            "COBWEB" => Block::Cobweb,
            "MELON" => Block::Melon,
            "BLACKSTONE" => Block::Blackstone,
            "QUARTZ_ORE" => Block::QuartzOre,
            "ICE" => Block::Ice,
            "CACTUS" => Block::Cactus,
            "SPAWNER" => Block::Spawner,
            "CHEST" => Block::Chest,
            "FIRE" => Block::Fire,
            "SOUL_FIRE" => Block::SoulFire,
            "SOUL_SAND" => Block::SoulSand,
            "BED" => Block::Bed,
            "COCOA" => Block::Cocoa,
            "AMETHYST" => Block::Amethyst,
            "DRIPLEAF" => Block::Dripleaf,
            "SCULK" => Block::Sculk,
            "STAIR" => Block::Stair,
            "TRAPDOOR" => Block::Trapdoor,
            "SLAB" => Block::Slab,
            "DOOR" => Block::Door,
            "LADDER" => Block::Ladder,
            "CANDLE" => Block::Candle,
            "POT" => Block::Pot,
            _ => return None,
        })
    }

    pub fn from_u8(v: u8) -> Option<Self> {
        Some(match v {
            0 => Block::Air,
            1 => Block::Stone,
            2 => Block::Cobble,
            3 => Block::Dirt,
            4 => Block::Grass,
            5 => Block::Sand,
            6 => Block::Gravel,
            7 => Block::Log,
            8 => Block::Leaves,
            9 => Block::Planks,
            10 => Block::Water,
            11 => Block::Lava,
            12 => Block::CoalOre,
            13 => Block::IronOre,
            14 => Block::DiamondOre,
            15 => Block::Bedrock,
            16 => Block::Obsidian,
            17 => Block::Table,
            18 => Block::Furnace,
            19 => Block::Torch,
            20 => Block::Magma,
            21 => Block::Bamboo,
            22 => Block::Chain,
            23 => Block::Dripstone,
            24 => Block::Netherrack,
            25 => Block::Fence,
            26 => Block::Basalt,
            27 => Block::Cobweb,
            28 => Block::Melon,
            29 => Block::Blackstone,
            30 => Block::QuartzOre,
            31 => Block::Ice,
            32 => Block::Cactus,
            33 => Block::Spawner,
            34 => Block::Chest,
            35 => Block::Fire,
            36 => Block::SoulFire,
            37 => Block::SoulSand,
            38 => Block::Bed,
            39 => Block::Cocoa,
            40 => Block::Amethyst,
            41 => Block::Dripleaf,
            42 => Block::Sculk,
            43 => Block::Stair,
            44 => Block::Trapdoor,
            45 => Block::Slab,
            46 => Block::Door,
            47 => Block::Ladder,
            48 => Block::Candle,
            49 => Block::Pot,
            _ => return None,
        })
    }

    #[inline]
    pub fn is_solid(self) -> bool {
        !matches!(
            self,
            Block::Air
                | Block::Water
                | Block::Lava
                | Block::Torch
                | Block::Cobweb
                | Block::Fire
                | Block::SoulFire
                | Block::Ladder
        )
    }

    #[inline]
    pub fn is_full_cube(self) -> bool {
        self.is_solid()
            && !matches!(
                self,
                Block::Bamboo
                    | Block::Chain
                    | Block::Dripstone
                    | Block::Fence
                    | Block::Cactus
                    | Block::Chest
                    | Block::SoulSand
                    | Block::Bed
                    | Block::Cocoa
                    | Block::Amethyst
                    | Block::Dripleaf
                    | Block::Sculk
                    | Block::Stair
                    | Block::Trapdoor
                    | Block::Slab
                    | Block::Door
                    | Block::Candle
                    | Block::Pot
            )
    }

    #[inline]
    pub fn is_opaque(self) -> bool {
        self.is_full_cube() && !matches!(self, Block::Leaves | Block::Ice)
    }

    #[inline]
    pub fn is_fluid(self) -> bool {
        matches!(self, Block::Water | Block::Lava)
    }

    #[inline]
    pub fn is_hazard(self) -> bool {
        matches!(
            self,
            Block::Lava
                | Block::Magma
                | Block::Dripstone
                | Block::Cobweb
                | Block::Cactus
                | Block::Fire
                | Block::SoulFire
        )
    }

    #[inline]
    pub fn is_falling(self) -> bool {
        matches!(self, Block::Sand | Block::Gravel)
    }
}

/// Compact flat voxel grid (`x + sx * (z + sz * y)`) for collision, hazard and raycast kernels.
#[derive(Debug, Clone)]
pub struct VoxelGrid {
    pub sx: usize,
    pub sy: usize,
    pub sz: usize,
    cells: Vec<Block>,
    dirty: Vec<u32>,
}

impl VoxelGrid {
    pub fn new(sx: usize, sy: usize, sz: usize) -> Result<Self, String> {
        let len = sx
            .checked_mul(sy)
            .and_then(|v| v.checked_mul(sz))
            .ok_or_else(|| "voxel grid dimensions overflow".to_string())?;
        if len > 4_000_000 {
            return Err(format!("voxel grid too large: {len} cells"));
        }
        Ok(Self {
            sx,
            sy,
            sz,
            cells: vec![Block::Air; len],
            dirty: Vec::new(),
        })
    }

    #[inline]
    fn index(&self, x: i32, y: i32, z: i32) -> Option<usize> {
        if x < 0 || y < 0 || z < 0 {
            return None;
        }
        let (ux, uy, uz) = (x as usize, y as usize, z as usize);
        if ux >= self.sx || uy >= self.sy || uz >= self.sz {
            return None;
        }
        Some(ux + self.sx * (uz + self.sz * uy))
    }

    #[inline]
    pub fn set(&mut self, x: i32, y: i32, z: i32, block: Block) -> bool {
        if let Some(idx) = self.index(x, y, z) {
            let prev = self.cells[idx];
            if prev != block {
                self.cells[idx] = block;
                if prev != Block::Air || block != Block::Air {
                    self.dirty.push(idx as u32);
                }
            }
            true
        } else {
            false
        }
    }

    #[inline]
    pub fn get(&self, x: i32, y: i32, z: i32) -> Block {
        self.index(x, y, z)
            .map(|idx| self.cells[idx])
            .unwrap_or(Block::Air)
    }

    #[inline]
    pub fn in_bounds(&self, x: i32, y: i32, z: i32) -> bool {
        self.index(x, y, z).is_some()
    }

    pub fn non_air_count(&self) -> usize {
        self.cells.iter().filter(|b| **b != Block::Air).count()
    }

    /// Overwrite every cell. Used when resetting a reused world buffer.
    pub fn fill(&mut self, block: Block) {
        self.cells.fill(block);
        self.dirty.clear();
    }

    /// Restore every cell written since the last clear back to air.
    pub fn clear_dirty(&mut self) {
        for idx in self.dirty.drain(..) {
            self.cells[idx as usize] = Block::Air;
        }
    }

    pub fn dirty_len(&self) -> usize {
        self.dirty.len()
    }

    pub fn len(&self) -> usize {
        self.cells.len()
    }

    pub fn is_empty(&self) -> bool {
        self.cells.is_empty()
    }

    pub fn count_matching(&self, pred: impl Fn(Block) -> bool) -> usize {
        self.cells.iter().filter(|b| pred(**b)).count()
    }

    /// Allocation-free 3D DDA voxel line-of-sight check between two block-space points.
    /// Returns `true` if no opaque block obstructs the segment before reaching the target cell.
    pub fn line_of_sight(&self, from: [f64; 3], to: [f64; 3]) -> bool {
        let mut x = from[0].floor() as i32;
        let mut y = from[1].floor() as i32;
        let mut z = from[2].floor() as i32;
        let tx = to[0].floor() as i32;
        let ty = to[1].floor() as i32;
        let tz = to[2].floor() as i32;

        if x == tx && y == ty && z == tz {
            return true;
        }

        let dx = to[0] - from[0];
        let dy = to[1] - from[1];
        let dz = to[2] - from[2];

        let step_x = if dx > 0.0 {
            1
        } else if dx < 0.0 {
            -1
        } else {
            0
        };
        let step_y = if dy > 0.0 {
            1
        } else if dy < 0.0 {
            -1
        } else {
            0
        };
        let step_z = if dz > 0.0 {
            1
        } else if dz < 0.0 {
            -1
        } else {
            0
        };

        let t_delta_x = if dx != 0.0 {
            (1.0 / dx).abs()
        } else {
            f64::INFINITY
        };
        let t_delta_y = if dy != 0.0 {
            (1.0 / dy).abs()
        } else {
            f64::INFINITY
        };
        let t_delta_z = if dz != 0.0 {
            (1.0 / dz).abs()
        } else {
            f64::INFINITY
        };

        let mut t_max_x = if dx > 0.0 {
            ((x as f64 + 1.0) - from[0]) * t_delta_x
        } else if dx < 0.0 {
            (from[0] - x as f64) * t_delta_x
        } else {
            f64::INFINITY
        };
        let mut t_max_y = if dy > 0.0 {
            ((y as f64 + 1.0) - from[1]) * t_delta_y
        } else if dy < 0.0 {
            (from[1] - y as f64) * t_delta_y
        } else {
            f64::INFINITY
        };
        let mut t_max_z = if dz > 0.0 {
            ((z as f64 + 1.0) - from[2]) * t_delta_z
        } else if dz < 0.0 {
            (from[2] - z as f64) * t_delta_z
        } else {
            f64::INFINITY
        };

        let max_steps = (tx - x).abs() + (ty - y).abs() + (tz - z).abs() + 2;
        for _ in 0..max_steps {
            if t_max_x <= t_max_y && t_max_x <= t_max_z {
                x += step_x;
                t_max_x += t_delta_x;
            } else if t_max_y <= t_max_z {
                y += step_y;
                t_max_y += t_delta_y;
            } else {
                z += step_z;
                t_max_z += t_delta_z;
            }
            if x == tx && y == ty && z == tz {
                return true;
            }
            if self.get(x, y, z).is_opaque() {
                return false;
            }
        }
        true
    }

    /// Count exposed non-air blocks within `radius` that have an unobstructed sight line from `eye`.
    /// Models the pure computational core of M-06k's sight sweep without any world mutation.
    pub fn sight_sweep_count(&self, eye: [f64; 3], radius: i32) -> usize {
        let cx = eye[0].floor() as i32;
        let cy = eye[1].floor() as i32;
        let cz = eye[2].floor() as i32;
        let r2 = radius * radius;
        let mut visible = 0usize;
        for y in (cy - radius)..=(cy + radius) {
            if y < 0 || y >= self.sy as i32 {
                continue;
            }
            for z in (cz - radius)..=(cz + radius) {
                if z < 0 || z >= self.sz as i32 {
                    continue;
                }
                for x in (cx - radius)..=(cx + radius) {
                    if x < 0 || x >= self.sx as i32 {
                        continue;
                    }
                    let ddx = x - cx;
                    let ddy = y - cy;
                    let ddz = z - cz;
                    if ddx * ddx + ddy * ddy + ddz * ddz > r2 {
                        continue;
                    }
                    let b = self.get(x, y, z);
                    if b == Block::Air {
                        continue;
                    }
                    let exposed = !self.get(x + 1, y, z).is_opaque()
                        || !self.get(x - 1, y, z).is_opaque()
                        || !self.get(x, y + 1, z).is_opaque()
                        || !self.get(x, y - 1, z).is_opaque()
                        || !self.get(x, y, z + 1).is_opaque()
                        || !self.get(x, y, z - 1).is_opaque();
                    if exposed
                        && self.line_of_sight(eye, [x as f64 + 0.5, y as f64 + 0.5, z as f64 + 0.5])
                    {
                        visible += 1;
                    }
                }
            }
        }
        visible
    }

    /// Analyze immediate player-space geometry and hazards for diagnostics and triage.
    /// Does not execute AI policy or claim native qualification.
    pub fn analyze_player(&self, at: [f64; 3]) -> GeometryDiagnostics {
        let fx = at[0].floor() as i32;
        let fy = at[1].floor() as i32;
        let fz = at[2].floor() as i32;
        let below = self.get(fx, fy - 1, fz);
        let feet = self.get(fx, fy, fz);
        let head = self.get(fx, fy + 1, fz);
        let mut lava_nearby = 0usize;
        let mut water_nearby = 0usize;
        let mut falling_overhead = 0usize;
        for dy in -2..=3 {
            for dz in -3..=3 {
                for dx in -3..=3 {
                    let b = self.get(fx + dx, fy + dy, fz + dz);
                    if b == Block::Lava {
                        lava_nearby += 1;
                    } else if b == Block::Water {
                        water_nearby += 1;
                    }
                    if dy >= 2 && dx.abs() <= 1 && dz.abs() <= 1 && b.is_falling() {
                        falling_overhead += 1;
                    }
                }
            }
        }
        let mut escape_directions = 0u8;
        for (dx, dz) in [(1, 0), (-1, 0), (0, 1), (0, -1)] {
            let walkable_same = !self.get(fx + dx, fy, fz + dz).is_solid()
                && !self.get(fx + dx, fy + 1, fz + dz).is_solid()
                && self.get(fx + dx, fy - 1, fz + dz).is_solid();
            let walkable_step_up = !self.get(fx + dx, fy + 1, fz + dz).is_solid()
                && !self.get(fx + dx, fy + 2, fz + dz).is_solid()
                && !self.get(fx, fy + 2, fz).is_solid()
                && self.get(fx + dx, fy, fz + dz).is_solid();
            if walkable_same || walkable_step_up {
                escape_directions += 1;
            }
        }
        let eye = [at[0], at[1] + 1.62, at[2]];
        GeometryDiagnostics {
            non_air_blocks: self.non_air_count(),
            standing_supported: below.is_solid(),
            feet_in_solid: feet.is_solid(),
            head_blocked: head.is_solid(),
            in_fluid: feet.is_fluid() || head.is_fluid(),
            in_hazard: feet.is_hazard() || below.is_hazard(),
            lava_nearby,
            water_nearby,
            falling_overhead,
            escape_directions,
            visible_blocks_r8: self.sight_sweep_count(eye, 8),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct GeometryDiagnostics {
    pub non_air_blocks: usize,
    pub standing_supported: bool,
    pub feet_in_solid: bool,
    pub head_blocked: bool,
    pub in_fluid: bool,
    pub in_hazard: bool,
    pub lava_nearby: usize,
    pub water_nearby: usize,
    pub falling_overhead: usize,
    pub escape_directions: u8,
    pub visible_blocks_r8: usize,
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn block_roundtrip_and_predicates() {
        for b in [
            Block::Air,
            Block::Stone,
            Block::Water,
            Block::Lava,
            Block::Leaves,
            Block::Torch,
            Block::Sand,
            Block::Gravel,
            Block::Magma,
            Block::Bamboo,
            Block::Chain,
            Block::Dripstone,
            Block::Netherrack,
            Block::Fence,
            Block::Basalt,
            Block::Cobweb,
            Block::Melon,
            Block::Blackstone,
            Block::QuartzOre,
            Block::Ice,
            Block::Cactus,
            Block::Spawner,
            Block::Chest,
            Block::Fire,
            Block::SoulFire,
            Block::SoulSand,
            Block::Bed,
            Block::Cocoa,
            Block::Amethyst,
            Block::Dripleaf,
            Block::Sculk,
            Block::Stair,
            Block::Trapdoor,
            Block::Slab,
            Block::Door,
            Block::Ladder,
            Block::Candle,
            Block::Pot,
        ] {
            assert_eq!(Block::from_sim_name(b.as_sim_name()), Some(b));
        }
        assert!(Block::Lava.is_hazard());
        assert!(Block::Lava.is_fluid());
        assert!(!Block::Lava.is_solid());
        assert!(Block::Leaves.is_solid());
        assert!(!Block::Leaves.is_opaque());
        assert!(Block::Magma.is_hazard());
        assert!(Block::Magma.is_full_cube());
        assert!(Block::Magma.is_opaque());
        assert!(Block::Dripstone.is_hazard());
        assert!(!Block::Dripstone.is_full_cube());
        assert!(!Block::Dripstone.is_opaque());
        assert!(Block::Cobweb.is_hazard());
        assert!(!Block::Cobweb.is_solid());
        assert!(!Block::Cobweb.is_opaque());
        assert!(Block::Ice.is_full_cube());
        assert!(!Block::Ice.is_opaque());
        assert!(!Block::Bamboo.is_full_cube());
        assert!(!Block::Chain.is_full_cube());
        assert!(!Block::Fence.is_full_cube());
        assert!(Block::Netherrack.is_full_cube());
        assert!(Block::Basalt.is_full_cube());
        assert!(Block::Blackstone.is_full_cube());
        assert!(Block::Melon.is_full_cube());
        assert!(Block::QuartzOre.is_full_cube());
        assert!(Block::Sand.is_falling());
        assert!(Block::Gravel.is_falling());
        assert!(Block::Cactus.is_hazard());
        assert!(!Block::Cactus.is_full_cube());
        assert!(Block::Spawner.is_full_cube());
        assert_eq!(Block::from_sim_name("SPAWNER"), Some(Block::Spawner));
        assert!(!Block::Chest.is_full_cube());
        assert!(Block::Chest.is_solid());
        assert_eq!(Block::from_sim_name("CHEST"), Some(Block::Chest));
        assert!(Block::Fire.is_hazard());
        assert!(!Block::Fire.is_solid());
        assert!(Block::SoulFire.is_hazard());
        assert!(!Block::SoulSand.is_full_cube());
        assert!(Block::SoulSand.is_solid());
        assert!(!Block::Bed.is_full_cube());
        assert!(!Block::Stair.is_full_cube());
        assert_eq!(Block::from_u8(44), Some(Block::Trapdoor));
        assert!(!Block::Slab.is_full_cube());
        assert!(Block::Slab.is_solid());
        assert!(!Block::Ladder.is_solid());
        assert_eq!(Block::from_u8(49), Some(Block::Pot));
    }

    #[test]
    fn dda_line_of_sight_detects_wall_and_leaves() {
        let mut g = VoxelGrid::new(10, 6, 10).unwrap();
        assert!(g.line_of_sight([1.5, 2.5, 1.5], [8.5, 2.5, 1.5]));
        // Leaves are translucent to sight
        g.set(4, 2, 1, Block::Leaves);
        assert!(g.line_of_sight([1.5, 2.5, 1.5], [8.5, 2.5, 1.5]));
        // Solid stone blocks sight
        g.set(5, 2, 1, Block::Stone);
        assert!(!g.line_of_sight([1.5, 2.5, 1.5], [8.5, 2.5, 1.5]));
    }

    #[test]
    fn capability_matrix_never_claims_autonomous_ai() {
        let matrix = capability::capability_matrix();
        assert!(matrix.iter().any(|c| c.id == "ai.decision_loop"
            && c.level == capability::SupportLevel::Unsupported));
        assert!(capability::capabilities_for_mode("closed_loop_env")
            .iter()
            .all(|id| *id != "ai.decision_loop"));
        assert!(!matrix.is_empty());
    }

    #[test]
    fn dirty_clear_removes_written_cells_only() {
        let mut g = VoxelGrid::new(4, 4, 4).unwrap();
        g.set(1, 1, 1, Block::Stone);
        g.set(2, 2, 2, Block::Lava);
        assert_eq!(g.get(1, 1, 1), Block::Stone);
        g.clear_dirty();
        assert_eq!(g.get(1, 1, 1), Block::Air);
        assert_eq!(g.get(2, 2, 2), Block::Air);
        assert_eq!(g.dirty_len(), 0);
        g.set(1, 1, 1, Block::Dirt);
        assert_eq!(g.get(1, 1, 1), Block::Dirt);
        assert_eq!(g.get(0, 0, 0), Block::Air);
    }

    #[test]
    fn geometry_diagnostics_detects_pit_hazard_and_overhead_sand() {
        let mut g = VoxelGrid::new(9, 9, 9).unwrap();
        // Floor with lava below, walls all around player at (4, 3, 4), sand above
        g.set(4, 2, 4, Block::Lava);
        for (dx, dz) in [(1, 0), (-1, 0), (0, 1), (0, -1)] {
            g.set(4 + dx, 3, 4 + dz, Block::Stone);
            g.set(4 + dx, 4, 4 + dz, Block::Stone);
        }
        g.set(4, 6, 4, Block::Sand);
        let d = g.analyze_player([4.5, 3.0, 4.5]);
        assert!(d.in_hazard);
        assert!(!d.standing_supported);
        assert_eq!(d.escape_directions, 0);
        assert_eq!(d.falling_overhead, 1);
        assert!(d.lava_nearby >= 1);
    }
}
