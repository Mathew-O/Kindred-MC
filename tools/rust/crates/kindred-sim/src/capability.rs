use serde::{Deserialize, Serialize};

/// How completely a simulation capability is implemented.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum SupportLevel {
    FullySupported,
    PartiallySupported,
    TraceDependent,
    Unsupported,
    Unverified,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Capability {
    pub id: &'static str,
    pub area: &'static str,
    pub level: SupportLevel,
    pub notes: &'static str,
}

/// Machine-readable capability matrix for the optional Rust simulator.
/// Closed-loop environmental replay is never an autonomous AI replay.
pub fn capability_matrix() -> Vec<Capability> {
    vec![
        Capability { id: "world.mutable_blocks", area: "world", level: SupportLevel::FullySupported, notes: "Trace set ops and scene blocks mutate a resident VoxelGrid." },
        Capability { id: "world.collision_shapes", area: "world", level: SupportLevel::PartiallySupported, notes: "Full-cube vs open/narrow predicates match SimWorld; no voxel mesh shapes." },
        Capability { id: "world.gravity", area: "world", level: SupportLevel::PartiallySupported, notes: "Closed-loop drops the player through non-full-cube cells; falling blocks are not simulated." },
        Capability { id: "world.fluids", area: "world", level: SupportLevel::PartiallySupported, notes: "Water/lava occupancy is modeled; fluid flow is not." },
        Capability { id: "world.hazards", area: "world", level: SupportLevel::FullySupported, notes: "Lava, magma, drowning, burning, cobweb, cactus contact, fire, and soul fire follow SimRun." },
        Capability { id: "world.block_breaking", area: "world", level: SupportLevel::TraceDependent, notes: "Breaks arrive as Java set AIR ops; Rust does not choose mining targets." },
        Capability { id: "world.block_placement", area: "world", level: SupportLevel::TraceDependent, notes: "Placements arrive as Java set ops." },
        Capability { id: "world.line_of_sight", area: "world", level: SupportLevel::FullySupported, notes: "3D DDA sweep over the SimWorld vocabulary." },
        Capability { id: "world.reachability", area: "world", level: SupportLevel::Unsupported, notes: "No independent pathfinder; Java Navigator remains authoritative." },
        Capability { id: "player.position", area: "player", level: SupportLevel::TraceDependent, notes: "Trace replay applies recorded moves; closed-loop keeps start cell unless gravity drops." },
        Capability { id: "player.movement", area: "player", level: SupportLevel::TraceDependent, notes: "No autonomous walking policy." },
        Capability { id: "player.jumping", area: "player", level: SupportLevel::Unsupported, notes: "Jump arcs are not modeled." },
        Capability { id: "player.falling", area: "player", level: SupportLevel::PartiallySupported, notes: "Closed-loop fall damage after a drop greater than 3; trace replay uses Java hurt ops." },
        Capability { id: "player.swimming", area: "player", level: SupportLevel::PartiallySupported, notes: "Water occupancy affects air and fire; swim movement is not modeled." },
        Capability { id: "player.health", area: "player", level: SupportLevel::FullySupported, notes: "Hurt, regen, starvation, and armor reduction match current SimRun." },
        Capability { id: "player.hunger", area: "player", level: SupportLevel::FullySupported, notes: "Exhaustion, saturation, food, eating, and starvation match SimRun." },
        Capability { id: "player.air", area: "player", level: SupportLevel::FullySupported, notes: "Air drain and drowning match SimRun, including legacy respawn that does not reset air." },
        Capability { id: "player.burning", area: "player", level: SupportLevel::FullySupported, notes: "Burn timer and fire damage match SimRun, including legacy respawn that does not clear fire." },
        Capability { id: "player.inventory", area: "player", level: SupportLevel::PartiallySupported, notes: "Scene items and chest tier are parsed. Closed-loop consumes edible items and can drop a chestplate in screening; it does not craft." },
        Capability { id: "player.item_consumption", area: "player", level: SupportLevel::PartiallySupported, notes: "Trace replay applies Java eat ops. Closed-loop eats parsed bread, cooked meat, or raw meat with SimRun's 32-tick animation and SurvivalPolicy.worthEating." },
        Capability { id: "player.tool_suitability", area: "player", level: SupportLevel::Unsupported, notes: "Mining speed and tool wear stay in Java." },
        Capability { id: "player.damage", area: "player", level: SupportLevel::TraceDependent, notes: "Mob and fall damage in differential replay come from Java hurt ops." },
        Capability { id: "player.respawn", area: "player", level: SupportLevel::FullySupported, notes: "Matches current SimRun.die(): health/food/sat/pos reset, inventory/armor cleared, air/fire/exhaustion kept." },
        Capability { id: "entity.identity", area: "entities", level: SupportLevel::PartiallySupported, notes: "Scene mob records are parsed; closed-loop does not tick them." },
        Capability { id: "entity.position", area: "entities", level: SupportLevel::Unsupported, notes: "Mob movement is not independently simulated." },
        Capability { id: "entity.health", area: "entities", level: SupportLevel::Unsupported, notes: "Mob health changes stay in Java traces as player hurt events." },
        Capability { id: "entity.hostile_targeting", area: "entities", level: SupportLevel::Unsupported, notes: "No independent mob AI." },
        Capability { id: "entity.attack_cooldowns", area: "entities", level: SupportLevel::Unsupported, notes: "Attack timing stays in Java." },
        Capability { id: "entity.melee_range", area: "entities", level: SupportLevel::Unsupported, notes: "Melee resolution stays in Java." },
        Capability { id: "entity.ranged_attacks", area: "entities", level: SupportLevel::Unsupported, notes: "Skeleton/witch projectiles stay in Java." },
        Capability { id: "entity.knockback", area: "entities", level: SupportLevel::Unsupported, notes: "Knockback is not modeled in Rust." },
        Capability { id: "action.movement", area: "actions", level: SupportLevel::TraceDependent, notes: "Replayed from Java traces." },
        Capability { id: "action.mining", area: "actions", level: SupportLevel::TraceDependent, notes: "Replayed as block mutations." },
        Capability { id: "action.placement", area: "actions", level: SupportLevel::TraceDependent, notes: "Replayed as block mutations." },
        Capability { id: "action.eating", area: "actions", level: SupportLevel::TraceDependent, notes: "Replayed as eat ops." },
        Capability { id: "action.attacking", area: "actions", level: SupportLevel::Unsupported, notes: "Rust does not choose or resolve attacks." },
        Capability { id: "action.hazard_escape", area: "actions", level: SupportLevel::Unsupported, notes: "No autonomous escape policy." },
        Capability { id: "action.interact", area: "actions", level: SupportLevel::Unsupported, notes: "Furnace, chest, and crafting interactions stay in Java." },
        Capability { id: "ai.decision_loop", area: "ai", level: SupportLevel::Unsupported, notes: "Production planner is Java-only; Rust must not duplicate it." },
    ]
}

pub fn capabilities_for_mode(mode: &str) -> Vec<&'static str> {
    match mode {
        "trace_replay" => vec![
            "world.mutable_blocks",
            "world.hazards",
            "world.block_breaking",
            "world.block_placement",
            "player.health",
            "player.hunger",
            "player.air",
            "player.burning",
            "player.item_consumption",
            "player.damage",
            "player.respawn",
            "action.movement",
            "action.mining",
            "action.placement",
            "action.eating",
        ],
        "closed_loop_env" => vec![
            "world.gravity",
            "world.fluids",
            "world.hazards",
            "player.falling",
            "player.health",
            "player.hunger",
            "player.air",
            "player.burning",
            "player.inventory",
            "player.item_consumption",
        ],
        _ => vec![],
    }
}
