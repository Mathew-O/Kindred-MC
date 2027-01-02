package dev.kindred.fabric;

import dev.kindred.core.EditPolicy;
import dev.kindred.core.guide.Need;
import dev.kindred.core.guide.Objective;
import dev.kindred.core.survival.EyeFlights;
import dev.kindred.core.survival.PearlHunt;
import dev.kindred.core.survival.PortalRunPlanner;
import dev.kindred.core.survival.PortalRunSnapshot;
import dev.kindred.core.survival.StrongholdRunPlanner;
import dev.kindred.core.survival.StrongholdRunSnapshot;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In plain terms: the middle of an AI player's run, from its lit Nether portal to the End portal: into the
 * Nether for a fortress, blaze rods and ender pearls, back to make eyes of ender, throwing them to find the
 * stronghold, travelling there (by boat across water if need be) and digging down to the portal room. It
 * remembers what it learnt on the way, such as where its portals are and where the eyes pointed.
 *
 * Technical: The goal's way on from its lit Nether portal to the End portal (F-25c6), as {@link
 * StrongholdRunPlanner} plans it. The campaign's own rules still come first (getting out of water and walls,
 * fights, holing up, eating), and the Overworld work it already knows (hunting, stone, crafting) is done its
 * way. This keeps what the player has learnt on the trip: where its portals are, the fortress it found, each
 * eye's flight and where they cross.
 */
final class StrongholdLeg {
    /** How far to the side of the first flight the second eye is thrown from. */
    static final int SIDE_THROW = 200;
    /** Within this many blocks of the crossing, it digs down. */
    static final int NEAR = 24;
    /** Game time without a new pearl after which the hunt counts as stalled. */
    static final long PEARL_STALL_TICKS = 20L * 60 * 10;
    /** One walk toward a far place covers at most this far. */
    private static final int LEG = 80;

    private final PortalRunCampaign campaign;
    private BlockPos overworldPortal, netherPortal, fortress;
    /**
     * Its Nether portal is only where it stood when this leg first looked (F-31k): after a restart the leg does not know how it
     * got there, and its saved memory is read after that first look. A guess never stands against a remembered portal.
     */
    private boolean netherPortalGuessed;
    /**
     * It has seen a lit portal at its place in the Nether (F-25c6k45): only such a one can be seen to have gone out. Not so where it took the
     * place from its own feet as it came through, nor from a save that does not say.
     */
    private boolean netherPortalSeen;

    /**
     * The Nether portal it remembers, its way home, or null (F-25c6i3a reads it), what it sees noted first: F-25c6i3a's
     * cover is asked before this leg's step, from the tick it comes out, so the portal it came out by was not yet noted.
     */
    BlockPos netherPortal(ServerPlayerEntity player) {
        observe(player);
        return netherPortal;
    }
    /** The Nether portal it remembers as it is, nothing looked at or noted for the asking (F-25c6i17c, for the log). */
    BlockPos netherPortalAsNoted() { return netherPortal; }
    private final List<EyeFlights.Flight> flights = new ArrayList<>();
    private double[] estimate;
    private BlockPos asideFor;
    /** When the pearl hunt began, in server ticks; {@link #UNSET} before its first snapshot. */
    private long pearlHuntSince = UNSET;
    private static final long UNSET = Long.MIN_VALUE;
    private int pearlsAtHunt;
    private String dimension = "";
    private Direction heading;
    /** Exploring: where the heading was taken, the furthest gained along it, and passes since it last gained. */
    private BlockPos exploreFrom;
    private double exploreBest;
    private long exploreSince;
    /**
     * Exploring by made ways: passes left before walking to stands again, and where it began; passes left in which a
     * made way must change something; passes without headway; where the last walk to a stand set out from. Counted in
     * passes as well as time: at a sprinted server's pace a timed spell ran out within two passes, and the explorer
     * flipped between walking and making a way in one spot (staged run 9).
     */
    private int makePasses, editOnlyPasses, stallPasses;
    private BlockPos makeFrom, lastWalkFrom;
    private static final int MAKE_PASSES = 16, STALL_PASSES = 24;
    /** Sight lines per pass, and how far they reach. */
    private static final int FAR_RAYS = 24;
    static final double FAR_SIGHT = 128;
    /**
     * How far off a chunk's centre may lie to be counted as unseen ground toward a way (F-25c6v): the farthest a look's own
     * marked chunk can. The look runs {@link #FAR_SIGHT}, the point it marks is {@link NetherCoverage#PAST} on, and that
     * chunk's centre is up to 8 * sqrt(2) = 11.3 from the point: 128 + 16 + 12 = 156. Change the sight and this follows.
     */
    static final double COVER_REACH = FAR_SIGHT + NetherCoverage.PAST + 12;
    private int farSweep;
    /** The level coverage lines a pass (F-25c6v), along its four ways and between them, the between-ways alternating. */
    private static final int COVER_RAYS = 8;
    private int coverSweep;
    /** Game time without headway (as well as {@link #STALL_PASSES} passes) before a heading is given up. */
    private static final long EXPLORE_PATIENCE = 800;

    /**
     * A leg task has ended: a failed walk while exploring turns to making a way or cutting through for a while, and a
     * failed walk along a made way leaves only ways that change something for a while.
     */
    void taskFinished(PortalRunCampaign.Task task, boolean completed, long tick) {
        if ("native_break".equals(task.skill())) breaking = false;
        if (completed || !task.skill().equals("native_goto")) return;
        if (task.label().startsWith("Explore ")) startMaking(null);
        if (task.label().startsWith("Make a way ")) editOnlyPasses = MAKE_PASSES;
    }

    private void startMaking(BlockPos from) {
        if (makePasses == 0) makeFrom = from;
        makePasses = MAKE_PASSES;
        lastWalkFrom = null;
    }

    private double along(BlockPos from, BlockPos to) {
        return (to.getX() - from.getX()) * heading.getOffsetX() + (to.getZ() - from.getZ()) * heading.getOffsetZ();
    }
    private final Set<Long> visited = new HashSet<>();
    /** How far off the fortress was when the last walk there set out, or -1. */
    private double fortressWalkFrom = -1;
    /**
     * Ticks a made way to the fortress is kept to once a walk there has stalled (F-25c6n): thirty seconds, time to bridge
     * a trench or pillar a step, where giving the walk back on the very next plan had it walk and make a way by turns, the
     * stall never counted (e40c7 303 Kindred, 474 walks at a brick it could not stand on).
     */
    static final int FORTRESS_MADE_WAY_TICKS = 600;
    /** Until when a stalled walk to the fortress is given up for the made way (F-25c6n). */
    private long fortressMadeWayUntil = -1;
    /** The cell beside the fortress's seen brick the walk last aimed at, told once (F-25c6n). */
    private BlockPos fortressAim;
    /** The fortress last told to have no cell seen open beside its brick, told once (F-25c6n2's log line for F-25c6n). */
    private BlockPos fortressNoStand;
    /**
     * Fortresses given up after a stuck spell on the walk there (F-25c6k3, slice c): a brick within
     * {@link #FORTRESS_AREA} of one is the same fortress, never taken as the fortress again, so one it can never reach
     * gets one spell, not a spell every clock. Not kept across a restart: the fortress recalled then gets one more.
     */
    private final Set<BlockPos> fortressesSetAside = new HashSet<>();
    /** How near a brick is to a fortress set aside to be counted part of it (F-25c6k3, slice c). */
    static final int FORTRESS_AREA = 32;
    /**
     * Blaze spawners given up after a stuck spell in the fight for blaze rods (F-25c6k3, slice d), by position, for the
     * session: one whose blazes never come gets one spell, not a spell every clock. Not kept across a restart.
     */
    private final Set<BlockPos> spawnersSetAside = new HashSet<>();
    /**
     * Mobs given up after a stuck spell in the fight for their drop (F-25c6k3, slice d), by UUID, for the session unless
     * one's health falls, from any blow: then it is taken up again (the lead's ruling D). The fight is melee only, so a
     * mob in its reach is not one it can strike: a blaze hovering over lava within reach, taken up as it came in, earned a
     * second spell (the drifting fixture). Its health as set aside is the value. Neither fought nor closed on, nor "in
     * sight" to the plan, while set aside. Not kept across a restart.
     */
    private final java.util.Map<java.util.UUID, Float> mobsSetAside = new java.util.HashMap<>();
    /** The blazes and endermen fought or closed on since the fight for their drop last made headway (slice d). */
    private final Set<java.util.UUID> blazesFought = new HashSet<>(), endermenFought = new HashSet<>();
    /** The blaze spawner waited by since the fight for blaze rods last made headway, or null (slice d). */
    private BlockPos spawnerWaited;
    /** Each mob fought's lowest health seen (slice d): a blow is its health at a new low, a fresh mob's first included. */
    private final java.util.Map<java.util.UUID, Float> lowestHealth = new java.util.HashMap<>();
    /**
     * The fight for blaze rods' and for ender pearls' headway (slice d): each rod (or pearl or eye) newly held and each
     * blow landed adds one, so the clock's distance, its negative, falls with every one. Counted from what it held on
     * the last pass, so a rod ground to powder takes nothing back and the next rod still counts.
     */
    private long rodGain, pearlGain;
    private int rodsHeld = -1, pearlsHeld = -1;
    /** Chunk columns it has explored through in this dimension: a heading back over them is a poor one. */
    private final Set<Long> explored = new HashSet<>();
    /**
     * The fortress search's coverage (F-25c6v), by its own sight only ({@link NetherCoverage}): the chunks its sight lines
     * have passed through in this dimension, and its frontier, the chunk just past a line that ran its full length in open
     * air that carries on, not yet seen. Rock it sees bounds what it knows and adds no frontier.
     */
    private final NetherCoverage coverage = new NetherCoverage();
    /** Its turn back toward its Nether entry (F-25c6v), why, once taken; null before. */
    private String turnedBack;
    /** Its ways given up near here, and whether it has moved along the way it last turned to (F-25c6v). */
    private final SearchTurns turned = new SearchTurns();
    /** The clock's turn back, after the watchdog's own moves (F-25c6v, ruling (e)). */
    private final ClockTurn clockTurn = new ClockTurn();
    private StrongholdRunPlanner.Stage stage;
    private StrongholdRunSnapshot lastSnapshot;
    private boolean killRemembered;

    /** On the dragon goal, past the End portal: the fight (E-39). */
    private final EndFightLeg endFight;

    EndFightLeg endFight() { return endFight; }

    /** The follow-up queue's chunks this pass (F-25c7). */
    private StrongholdRunPlanner.Provisions provisions = StrongholdRunPlanner.Provisions.NONE;
    private String progress = "";
    private BlockPos endPortal;
    private boolean arrived, pinned;
    /** The last dry ground it stood on in the Overworld: where to dig down from when the place is out at sea. */
    private BlockPos lastDryLand;
    /** Deep enough to be in or below most strongholds' upper parts, and still above the deepest. */
    static final int DIG_TO = 8;
    /**
     * Exploring the Nether stays above this: the lava sea's surface is at 31, and fortresses stand well above it. Below,
     * every way on is lava; live staged run 5 tunnelled down to 32 and spent its time there.
     */
    static final int NETHER_FLOOR = 40;

    /** The way to the End portal for the given goal, with the dragon fight to follow. */
    StrongholdLeg(PortalRunCampaign campaign) {
        this.endFight = new EndFightLeg(campaign, this);
        this.campaign = campaign;
    }

    /** The leg has begun: the portal is lit, or the player has already been through it. */
    boolean active(ServerPlayerEntity player) {
        // Back from the End with nothing: the run's own early stages make a pickaxe again before the leg goes on.
        if (endFight.restocking() && !pickaxe(player)) return false;
        // Its portal here forgotten for one that is out, and the Nether still ahead (F-25c6k45): the run's own stages make another. Having been
        // through before, it would else stay on the leg, whose steps make none.
        if (portalLost && overworldPortal == null && overworld(player) && (stage == StrongholdRunPlanner.Stage.NETHER || stage == StrongholdRunPlanner.Stage.PREPARE)
                && campaign.litPortal(player).isEmpty() && seenPortal(player).isEmpty()) return false;
        return overworldPortal != null || netherPortal != null || player.getServerWorld().getRegistryKey() != World.OVERWORLD
                || campaign.litPortal(player).isPresent() || seenPortal(player).isPresent();
    }

    private static boolean pickaxe(ServerPlayerEntity player) {
        for (int slot = 0; slot < 36; slot++) {
            var stack = player.getInventory().getStack(slot);
            if (stack.isIn(net.minecraft.registry.tag.ItemTags.PICKAXES) && PortalRunCampaign.tier(stack.getItem()) >= 2) return true;
        }
        return false;
    }

    /** A lit portal it has seen, its own or one it came across, as players use any portal they find. */
    private Optional<BlockPos> seenPortal(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        return campaign.knowledge().nearest(world, WorldKnowledge.Kind.PORTAL, player.getBlockPos(),
                b -> world.isChunkLoaded(b) && world.getBlockState(b).isOf(Blocks.NETHER_PORTAL));
    }

    StrongholdRunPlanner.Stage stage() { return stage; }

    /**
     * A fixture's stall (F-25c6e), STAGED: the pearl hunt's clock set back as if it had begun {@code ticks} ago, once, so
     * a test need not wait the ten game minutes; what follows is the leg's own (the clock's own resets included).
     */
    void pearlHuntBegunForTest(long ticks) {
        pearlHuntSince = campaign.lastTick() - ticks;
    }

    /**
     * A fixture's eyes (F-25c6k3, slice e), STAGED: the stronghold estimated at {@code x}, {@code z} as if two eyes thrown
     * earlier had crossed there, so a test need not find a stronghold in its world; what follows is the leg's own.
     */
    void strongholdEstimateForTest(double x, double z) {
        estimate = new double[] {x, z};
        pinned = false;
        arrived = false;
        digCorner = 0;
        memoryRevision++;
    }

    /** The column the dig goes down at now, for the fixtures (F-25c6k3, slice e). */
    BlockPos digColumnForTest() { return estimate == null ? null : digColumn(); }

    /** On the move between places (across water, too), rather than working where it stands. */
    boolean crossing() {
        return stage == StrongholdRunPlanner.Stage.TRAVEL || stage == StrongholdRunPlanner.Stage.LOCATE
                || stage == StrongholdRunPlanner.Stage.NETHER || stage == StrongholdRunPlanner.Stage.RETURN
                || stage == StrongholdRunPlanner.Stage.FORTRESS || stage == StrongholdRunPlanner.Stage.PEARLS;
    }
    String progress() { return progress; }
    /** Where it found the End portal, once it has. */
    Optional<BlockPos> endPortal() { return Optional.ofNullable(endPortal); }

    /**
     * Its respawn point is a bed in the Overworld within the portal room's reach of the End portal it found (E-39g):
     * the bed is down already, so none need be carried, and a death in the End starts again here.
     */
    boolean spawnByPortal(ServerPlayerEntity player) {
        BlockPos spawn = player.getSpawnPointPosition();
        if (endPortal == null || spawn == null || player.getSpawnPointDimension() != World.OVERWORLD || !spawn.isWithinDistance(endPortal, 24)) return false;
        var overworld = player.getServer().getOverworld();
        return !overworld.isChunkLoaded(spawn) || overworld.getBlockState(spawn).isIn(net.minecraft.registry.tag.BlockTags.BEDS);
    }

    private static boolean overworld(ServerPlayerEntity player) {
        return player.getServerWorld().getRegistryKey() == World.OVERWORLD;
    }

    private static boolean nether(ServerPlayerEntity player) {
        return player.getServerWorld().getRegistryKey() == World.NETHER;
    }

    /** Keeps track of the portals as the player goes through them, and of the fortress once seen. */
    private void observe(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        String here = world.getRegistryKey().getValue().toString();
        BlockPos feet = player.getBlockPos();
        boolean firstLook = dimension.isEmpty(), arrived = !here.equals(dimension);
        dimension = here;
        if (arrived) { // Another dimension's coordinates.
            explored.clear();
            walkedAlong.clear();
            refusedUntil.clear();
            sidesRefused.clear();
            alongTo = null;
            upTo = null;
            upSince = -1;
            deckReturn.forget();
            coverage.clear();
            coverPassAt = -1;
            coverBrokenOff = false;
            turnedBack = null;
            clockTurn.reset();
            turned.clear();
            searchWalks.forget();
        }
        if (overworld(player) && player.isOnGround() && !player.isTouchingWater() && world.getFluidState(feet.down()).isEmpty()) {
            lastDryLand = feet.toImmutable();
        }
        var known = java.util.Arrays.asList(overworldPortal, netherPortal, fortress, endPortal);
        if (overworld(player)) {
            if (overworldPortal == null) overworldPortal = campaign.litPortal(player).or(() -> seenPortal(player)).orElse(null);
            if (arrived) portalAt(world, feet).ifPresent(p -> overworldPortal = p);
            if (overworldPortal != null) portalLost = false;
        } else if (nether(player)) {
            // Stood in a portal, that is its way home. Come through one with none about it, its feet, as before. On a first look
            // with none about it, its feet only when it remembers no other, and only as a guess (F-31k).
            if (arrived) {
                var stoodIn = portalAt(world, feet);
                if (stoodIn.isPresent() || !firstLook || netherPortal == null) {
                    netherPortal = stoodIn.orElse(feet.toImmutable());
                    netherPortalGuessed = firstLook && stoodIn.isEmpty();
                    netherPortalSeen = stoodIn.isPresent();
                }
            }
            if (fortress == null) campaign.knowledge().nearest(world, WorldKnowledge.Kind.NETHER_BRICK, feet, p -> !setAside(p)).ifPresent(p -> {
                fortress = p;
                // Its near sight's find (the knowledge sweep's), logged as a sighting like the far look's (F-25c6v): in the
                // first x20's THICK run A6 it found the fortress so, silently, and the metric read "never".
                KindredMod.LOGGER.info("{} sees a fortress at {} (near sight)", player.getName().getString(), p.toShortString());
            });
            if (fortress == null) lookFar(player);
        }
        if (endPortal == null && overworld(player)) {
            campaign.knowledge().nearest(world, WorldKnowledge.Kind.END_PORTAL_FRAME, feet, p -> true).ifPresent(p -> endPortal = p);
        }
        if (!known.equals(java.util.Arrays.asList(overworldPortal, netherPortal, fortress, endPortal))) memoryRevision++;
        tellPortalOut(player);
    }

    /** How near its portal it looks whether it is lit; and the portal it last found unlit, said once until it is lit again. */
    static final int PORTAL_LOOK = 32;
    private BlockPos portalOut;

    /**
     * Log only (F-25c6i13): where a player first sees that the portal it remembers here is out, and the monsters it sees about.
     * A ghast's fireball puts one out, and no console said so.
     */
    private void tellPortalOut(ServerPlayerEntity player) {
        BlockPos portal = overworld(player) ? overworldPortal : nether(player) && !netherPortalGuessed ? netherPortal : null;
        if (portal == null || player.age % 10 != 0 || !portal.isWithinDistance(player.getBlockPos(), PORTAL_LOOK)) return;
        var world = player.getServerWorld();
        if (world.getBlockState(portal).isOf(Blocks.NETHER_PORTAL)) {
            if (portal.equals(portalOut)) portalOut = null;
            return;
        }
        if (portal.equals(portalOut) || !PortalRunCampaign.portalSeenGone(player, portal)) return;
        portalOut = portal;
        String about = world.getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, player.getBoundingBox().expand(PORTAL_LOOK),
                        mob -> mob.isAlive() && mob.getType().getSpawnGroup() == net.minecraft.entity.SpawnGroup.MONSTER && player.canSee(mob)).stream()
                .sorted(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).limit(3)
                .map(mob -> net.minecraft.registry.Registries.ENTITY_TYPE.getId(mob.getType()).getPath() + " " + Math.round(player.distanceTo(mob)) + " off")
                .collect(java.util.stream.Collectors.joining(", "));
        KindredMod.LOGGER.info("F-25c6i13: {} finds its portal at {} in {} unlit, from {} ({} health); it sees {}", player.getName().getString(),
                portal.toShortString(), world.getRegistryKey().getValue().getPath(), player.getBlockPos().toShortString(),
                String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), about.isEmpty() ? "nothing about" : about);
    }

    // ------------------------------------------------------------------ what outlasts a restart

    /** Bumped whenever the leg learns something worth keeping. */
    private int memoryRevision;

    int memoryRevision() { return memoryRevision; }

    /** What the leg knows, to be kept in the player's memory of this world. */
    PlayerMemoryStore.Memory remember(PlayerMemoryStore.Memory into) {
        into.dragonKilled = endFight.dragonKilled();
        into.overworldPortal = place("minecraft:overworld", overworldPortal);
        into.netherPortal = place("minecraft:the_nether", netherPortal);
        into.portalLost = portalLost;
        into.netherPortalSeen = netherPortalSeen;
        into.fortress = place("minecraft:the_nether", fortress);
        into.endPortal = place("minecraft:overworld", endPortal);
        into.flights = new ArrayList<>(flights.stream().map(f -> new PlayerMemoryStore.Flight(f.x(), f.z(), f.dx(), f.dz())).toList());
        into.stronghold = estimate == null ? null : estimate.clone();
        into.pinned = pinned;
        into.roomCells = new ArrayList<>(roomCells);
        return into;
    }

    /** What the player remembers of this world from before a restart; what it has learnt since stands. */
    void recall(PlayerMemoryStore.Memory memory) {
        endFight.dragonKilled(memory.dragonKilled);
        if (overworldPortal == null) overworldPortal = pos(memory.overworldPortal);
        if (overworldPortal == null) portalLost |= memory.portalLost;
        if ((netherPortal == null || netherPortalGuessed) && memory.netherPortal != null) {
            if (netherPortal != null) {
                KindredMod.LOGGER.info("F-31k: its way home in the Nether is the portal it remembers, {}, not {} where it woke", pos(memory.netherPortal), netherPortal);
            }
            netherPortal = pos(memory.netherPortal);
            netherPortalGuessed = false;
            netherPortalSeen = memory.netherPortalSeen;
        }
        if (fortress == null) fortress = pos(memory.fortress);
        if (endPortal == null) endPortal = pos(memory.endPortal);
        if (flights.isEmpty() && memory.flights != null) {
            for (var f : memory.flights) flights.add(new EyeFlights.Flight(f.x(), f.z(), f.dx(), f.dz()));
        }
        if (estimate == null && memory.stronghold != null && memory.stronghold.length == 2) {
            estimate = memory.stronghold.clone();
            pinned = memory.pinned;
        }
        if (roomCells.isEmpty() && memory.roomCells != null) {
            for (Long c : memory.roomCells) if (c != null && roomCells.size() < ROOM_CELLS) roomCells.add(c);
        }
        if (fortress != null || estimate != null) {
            KindredMod.LOGGER.info("Remembered: portals {} / {}, fortress {}, {} eye flights, stronghold {}{}", overworldPortal, netherPortal, fortress,
                    flights.size(), estimate == null ? "unknown" : Math.round(estimate[0]) + " " + Math.round(estimate[1]), pinned ? " (pinned)" : "");
        }
    }

    // ------------------------------------------------------------------ what a replay keeps (F-27a13)

    /**
     * What the leg knows, for a replay whose box stands at {@code origin}: its own places, its eye flights and where it reckons
     * the stronghold, nothing read from the world. Without them a player recorded in "End: Prepare" was replayed as if its
     * portal had never been lit. A place in the scene's own dimension is kept from the box's corner, in or out of the box: it is
     * remembered, not walked on. One in another dimension is kept as it is; the box moves only in its own. Null when it knows nothing.
     */
    com.google.gson.JsonObject memoryIn(BlockPos origin) {
        if (overworldPortal == null && netherPortal == null && fortress == null && endPortal == null && flights.isEmpty() && estimate == null) return null;
        var memory = new com.google.gson.JsonObject();
        memory.addProperty("dimension", dimension);
        keep(memory, "overworldPortal", overworldPortal, OVERWORLD, origin);
        keep(memory, "netherPortal", netherPortal, NETHER, origin);
        keep(memory, "fortress", fortress, NETHER, origin);
        keep(memory, "endPortal", endPortal, OVERWORLD, origin);
        int x = dimension.equals(OVERWORLD) ? origin.getX() : 0, z = dimension.equals(OVERWORLD) ? origin.getZ() : 0;
        if (!flights.isEmpty()) {
            var list = new com.google.gson.JsonArray();
            for (var f : flights) list.add(numbers(f.x() - x, f.z() - z, f.dx(), f.dz()));
            memory.add("flights", list);
        }
        if (estimate != null) {
            memory.add("stronghold", numbers(estimate[0] - x, estimate[1] - z));
            memory.addProperty("pinned", pinned);
        }
        if (endFight.dragonKilled()) memory.addProperty("dragonKilled", true);
        return memory;
    }

    /** Puts back what {@link #memoryIn} kept, the box now at {@code origin}; what does not read is dropped and noted. */
    void restoreMemory(com.google.gson.JsonObject memory, BlockPos origin, List<String> dropped) {
        for (String key : memory.keySet()) if (!REPLAY_KEYS.contains(key)) dropped.add("leg " + key + ": not known");
        // The dimension with them: a leg that thinks it has just arrived takes where it stands for its portal home (observe).
        dimension = memory.has("dimension") ? memory.get("dimension").getAsString() : "";
        overworldPortal = kept(memory, "overworldPortal", OVERWORLD, origin, dropped);
        netherPortal = kept(memory, "netherPortal", NETHER, origin, dropped);
        fortress = kept(memory, "fortress", NETHER, origin, dropped);
        endPortal = kept(memory, "endPortal", OVERWORLD, origin, dropped);
        int x = dimension.equals(OVERWORLD) ? origin.getX() : 0, z = dimension.equals(OVERWORLD) ? origin.getZ() : 0;
        try {
            if (memory.has("flights")) for (var one : memory.getAsJsonArray("flights")) {
                var f = one.getAsJsonArray();
                flights.add(new EyeFlights.Flight(f.get(0).getAsDouble() + x, f.get(1).getAsDouble() + z, f.get(2).getAsDouble(), f.get(3).getAsDouble()));
            }
            if (memory.has("stronghold")) {
                var at = memory.getAsJsonArray("stronghold");
                estimate = new double[] {at.get(0).getAsDouble() + x, at.get(1).getAsDouble() + z};
                pinned = memory.has("pinned") && memory.get("pinned").getAsBoolean();
            }
        } catch (RuntimeException malformed) {
            dropped.add("leg flights or stronghold: " + malformed.getMessage());
        }
        if (memory.has("dragonKilled")) endFight.dragonKilled(memory.get("dragonKilled").getAsBoolean());
        KindredMod.LOGGER.info("Replay: its leg's memory put back: portals {} / {}, fortress {}, end portal {}, {} eye flights (F-27a13)",
                overworldPortal, netherPortal, fortress, endPortal, flights.size());
    }

    private static final String OVERWORLD = "minecraft:overworld", NETHER = "minecraft:the_nether";
    private static final java.util.Set<String> REPLAY_KEYS = java.util.Set.of("dimension", "overworldPortal", "netherPortal", "fortress",
            "endPortal", "flights", "stronghold", "pinned", "dragonKilled");

    private void keep(com.google.gson.JsonObject memory, String key, BlockPos pos, String in, BlockPos origin) {
        if (pos == null) return;
        BlockPos at = in.equals(dimension) ? pos.subtract(origin) : pos;
        memory.add(key, numbers(at.getX(), at.getY(), at.getZ()));
    }

    private BlockPos kept(com.google.gson.JsonObject memory, String key, String in, BlockPos origin, List<String> dropped) {
        if (!memory.has(key)) return null;
        try {
            var at = memory.getAsJsonArray(key);
            BlockPos pos = new BlockPos(at.get(0).getAsInt(), at.get(1).getAsInt(), at.get(2).getAsInt());
            return in.equals(dimension) ? pos.add(origin) : pos;
        } catch (RuntimeException malformed) {
            dropped.add("leg " + key + ": " + memory.get(key));
            return null;
        }
    }

    private static com.google.gson.JsonArray numbers(Number... all) {
        var list = new com.google.gson.JsonArray();
        for (Number one : all) list.add(one);
        return list;
    }

    private static PlayerMemoryStore.Place place(String dimension, BlockPos pos) {
        return pos == null ? null : new PlayerMemoryStore.Place(dimension, pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockPos pos(PlayerMemoryStore.Place place) {
        return place == null ? null : new BlockPos(place.x(), place.y(), place.z());
    }

    /**
     * A look round across the Nether, further than the knowledge sweep reaches: a fortress's dark bricks stand out
     * from a long way off, as players spot one across a lava sea. A fan of sight lines out to {@link #FAR_SIGHT} blocks,
     * a different part of the circle each pass; only what such a line meets first counts, and never past loaded ground.
     */
    private void lookFar(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        var eye = player.getEyePos();
        // Level lines along its four ways and between them (F-25c6v): the far fan's lines climb and fall up to 25 degrees,
        // and down a passage six blocks high next to none of them ran its length, so a passage it had not walked showed no
        // frontier and it walked the walked ones again (the FAR fixture, its side arms never taken). They see as the far
        // fan's do: a fortress's bricks one meets first are a sighting. Seen as rock only, the bricks on a hall's axis
        // bounded its quarter, and it turned away from the fortress (THICK, the first x20's run A9).
        for (int i = 0; i < COVER_RAYS; i++) {
            double yaw = Math.toRadians(i * (360.0 / COVER_RAYS) + (coverSweep % 2) * (180.0 / COVER_RAYS));
            var end = eye.add(-Math.sin(yaw) * FAR_SIGHT, 0, Math.cos(yaw) * FAR_SIGHT);
            if (!world.isChunkLoaded(BlockPos.ofFloored(end))) continue;
            var hit = world.raycast(new net.minecraft.world.RaycastContext(eye, end, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            boolean miss = hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS;
            covered(player, eye, miss ? end : hit.getPos(), end.subtract(eye).normalize(), miss);
            if (sighted(player, hit, eye)) {
                coverSweep++;
                return;
            }
        }
        coverSweep++;
        for (int i = 0; i < FAR_RAYS; i++) {
            double yaw = Math.toRadians((farSweep++ * 137.5) % 360), pitch = Math.toRadians(((farSweep * 53) % 50) - 25);
            var end = eye.add(-Math.sin(yaw) * Math.cos(pitch) * FAR_SIGHT, -Math.sin(pitch) * FAR_SIGHT, Math.cos(yaw) * Math.cos(pitch) * FAR_SIGHT);
            if (!world.isChunkLoaded(BlockPos.ofFloored(end))) continue;
            var hit = world.raycast(new net.minecraft.world.RaycastContext(eye, end, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            covered(player, eye, hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? end : hit.getPos(), end.subtract(eye).normalize(),
                    hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS);
            if (sighted(player, hit, eye)) return;
        }
    }

    /**
     * The block a sight line stopped at (the far fan's or a level coverage line's, cast alike): a fortress's bricks
     * within far sight are a sighting ({@link SightLine}), remembered, and the fortress unless it is one it gave up
     * (F-25c6k3, slice c: the look goes on round); warped ground is remembered. True when it is the fortress now.
     */
    private boolean sighted(ServerPlayerEntity player, net.minecraft.util.hit.BlockHitResult hit, net.minecraft.util.math.Vec3d eye) {
        if (hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK) return false;
        BlockPos at = hit.getBlockPos();
        var kind = WorldKnowledge.classify(player.getServerWorld().getBlockState(at));
        if (kind == WorldKnowledge.Kind.WARPED) campaign.knowledge().remember(kind, at);
        boolean brick = kind == WorldKnowledge.Kind.NETHER_BRICK;
        if (!SightLine.seesFortress(brick ? SightLine.Met.BRICK : SightLine.Met.OTHER, hit.getPos().distanceTo(eye), FAR_SIGHT)) return false;
        campaign.knowledge().remember(kind, at);
        if (setAside(at)) return false;
        fortress = at.toImmutable();
        KindredMod.LOGGER.info("{} sees a fortress at {}", player.getName().getString(), at.toShortString());
        return true;
    }

    /**
     * One far sight line's coverage (F-25c6v): each chunk it passed through, from the eye to {@code to}, is seen; a line
     * that reached its full length in open air ({@code open}) marks the chunk just past its end, if not yet seen, as
     * frontier. A line that met rock marks none: rock bounds what it knows.
     */
    private void covered(ServerPlayerEntity player, net.minecraft.util.math.Vec3d eye, net.minecraft.util.math.Vec3d to, net.minecraft.util.math.Vec3d way, boolean open) {
        boolean openPast = false;
        if (open) {
            // Only where the open air goes on into it: a line that ended a few blocks short of a wall saw open air, not past
            // the wall (the FAR fixture's arm ends, whose far side it took for frontier and walked back to, end after end).
            var past = to.add(way.multiply(NetherCoverage.PAST));
            var world = player.getServerWorld();
            openPast = !world.isChunkLoaded(BlockPos.ofFloored(past)) || world.raycast(new net.minecraft.world.RaycastContext(to, past,
                    net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, player))
                    .getType() == net.minecraft.util.hit.HitResult.Type.MISS;
        }
        coverage.line(eye.x, eye.z, to.x, to.z, way.x, way.z, open, openPast);
    }

    /** How many frontier chunks lie in the quarter round {@code side} from {@code feet}, within its far sight (F-25c6v). */
    private int frontierToward(BlockPos feet, Direction side) {
        return coverage.toward(feet.getX(), feet.getZ(), side.getOffsetX(), side.getOffsetZ(), COVER_REACH);
    }

    /** The coverage search's last pass, and whether something else has had the player since it last got on along its way. */
    private long coverPassAt = -1;
    private boolean coverBrokenOff;
    /** Passes this far apart had something else between them (a fight, a meal, the night, a rescue): it is asked every second. */
    private static final int COVER_GAP = 30;
    private long coverTurnSaid = Long.MIN_VALUE / 2;

    /** It takes {@link #heading} for the unseen ground counted that way (F-25c6v). */
    private void coverTake(BlockPos feet) {
        coverBrokenOff = false;
        coverage.take(feet.getX(), feet.getZ(), heading.getOffsetX(), heading.getOffsetZ(), COVER_REACH);
    }

    /** Its way ended, {@code why}: a miss for the unseen ground it was after, unless something else broke it off (F-25c6v). */
    private void coverEnded(ServerPlayerEntity player, String why) {
        int out = coverage.leave(!coverBrokenOff);
        if (out > 0) coverLeftOut.add(player.getName().getString() + " leaves out " + out + " unseen chunk(s), " + coverage.justLeftOutText() + ", it went " + heading.asString()
                + " for twice and did not get to: " + why + " at " + player.getBlockPos().toShortString() + "; " + unseenText(player.getBlockPos()) + " (F-25c6v)");
    }

    /** What this pass left out, said once the pass has found a way on; boxed in, it is taken back and not said. */
    private final java.util.List<String> coverLeftOut = new java.util.ArrayList<>();
    /** This pass ended with no way on in any direction. */
    private boolean coverBoxedIn;

    /** A turn for {@code why} from {@code was} to {@link #heading}, said once a second at most: a pass can try every way (F-25c6v). */
    private void saidTurn(ServerPlayerEntity player, Direction was, String why) {
        if (was == heading || campaign.lastTick() - coverTurnSaid < 20) return;
        coverTurnSaid = campaign.lastTick();
        BlockPos feet = player.getBlockPos();
        KindredMod.LOGGER.info("{} its way {} ended, {}, at {}: takes {}; {} (F-25c6v)", player.getName().getString(), was.asString(), why,
                feet.toShortString(), heading.asString(), unseenText(feet));
    }

    /** Where it takes the unseen ground to be, for its turns' lines: counted each way, the nearest and how far, how many left out. */
    private String unseenText(BlockPos feet) {
        var b = new StringBuilder("unseen");
        for (Direction side : Direction.Type.HORIZONTAL) b.append(' ').append(side.asString()).append(' ').append(frontierToward(feet, side));
        int[] nearest = coverage.nearest(feet.getX(), feet.getZ());
        if (nearest == null) b.append(", none anywhere");
        else b.append(", the nearest ").append(nearest[0]).append(", ").append(nearest[1]).append(", ")
                .append(Math.round(Math.hypot(nearest[0] - feet.getX(), nearest[1] - feet.getZ()))).append(" off");
        return b.append(", ").append(coverage.leftOut()).append(" left out").toString();
    }

    /** Whether a look along {@code side} from the eye meets nothing for {@link #COVER_OPEN} blocks: a way it could go. */
    private static boolean openToward(ServerPlayerEntity player, Direction side) {
        var eye = player.getEyePos();
        var end = eye.add(side.getOffsetX() * COVER_OPEN, 0, side.getOffsetZ() * COVER_OPEN);
        var hit = player.getServerWorld().raycast(new net.minecraft.world.RaycastContext(eye, end, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS;
    }

    /**
     * With no frontier in its heading's quarter and some elsewhere (F-25c6v): how far on along its heading the nearest
     * frontier chunk stands square to the side, at least 1; else no cap.
     */
    private int coverCap(BlockPos feet) {
        if (coverage.noFrontier() || frontierToward(feet, heading) > 0) return Integer.MAX_VALUE;
        int[] nearest = coverage.nearest(feet.getX(), feet.getZ());
        int along = (nearest[0] - feet.getX()) * heading.getOffsetX() + (nearest[1] - feet.getZ()) * heading.getOffsetZ();
        return along > 0 ? Math.max(1, along) : Integer.MAX_VALUE;
    }

    /** How far open a way must look to be taken by the coverage's choice (F-25c6v). */
    private static final int COVER_OPEN = 6;

    /**
     * The fortress search's heading by its coverage (F-25c6v), among the open headings not in {@code skip}, its opposite
     * {@code back} only when no other open heading has frontier: the most frontier in its quarter within far sight; a
     * heading whose next 32 blocks bring it nearer its entry is barred while another open one does not; then the most net
     * distance from its entry; then its own side. With no frontier toward any, the way to the nearest frontier chunk; with
     * none anywhere, {@code openest}. Logged when it turns.
     */
    private Direction coverHeading(ServerPlayerEntity player, Set<Direction> skip, Direction back) {
        BlockPos feet = player.getBlockPos();
        Direction own = Direction.fromHorizontal(Math.floorMod((int) player.getUuid().getMostSignificantBits(), 4));
        BlockPos entry = netherPortal;
        java.util.List<Direction> open = new java.util.ArrayList<>();
        for (Direction side : Direction.Type.HORIZONTAL) if (!skip.contains(side) && openToward(player, side)) open.add(side);
        boolean othersHaveFrontier = open.stream().anyMatch(side -> side != back && frontierToward(feet, side) > 0);
        if (back != null && othersHaveFrontier) open.remove(back);
        if (open.isEmpty()) return openest(player, skip);
        java.util.function.ToDoubleFunction<Direction> outward = side -> entry == null ? 0
                : Math.hypot(feet.getX() + side.getOffsetX() * 32 - entry.getX(), feet.getZ() + side.getOffsetZ() * 32 - entry.getZ());
        double now = entry == null ? 0 : Math.hypot(feet.getX() - entry.getX(), feet.getZ() - entry.getZ());
        boolean someNotNearer = open.stream().anyMatch(side -> outward.applyAsDouble(side) >= now - 1);
        Direction best = null;
        int bestFrontier = -1;
        double bestNet = -1;
        for (Direction side : open) {
            if (someNotNearer && outward.applyAsDouble(side) < now - 1) continue;
            int f = frontierToward(feet, side);
            double d = outward.applyAsDouble(side);
            boolean better = best == null || f > bestFrontier || f == bestFrontier && (d > bestNet + 1 || Math.abs(d - bestNet) <= 1 && side == own);
            if (better) {
                best = side;
                bestFrontier = f;
                bestNet = d;
            }
        }
        if (bestFrontier <= 0) {
            // Nothing new toward any heading within its sight: on to the nearest frontier it knows, else as before.
            int[] nearest = coverage.nearest(feet.getX(), feet.getZ());
            if (nearest == null) return openest(player, skip);
            int dx = nearest[0] - feet.getX(), dz = nearest[1] - feet.getZ();
            Direction toward = Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST) : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
            if (open.contains(toward)) return toward;
            return best;
        }
        return best;
    }

    /**
     * Its turn back toward its Nether entry on the fortress search (F-25c6v): on its clock, at a second watchdog spell in a
     * row with no chunk newly seen since the one before ({@link ClockTurn}). Once taken, it walks back through its portal;
     * logged once. What it has to eat turns nothing here: that is F-25c4eq's, with the bag and the hunger bar together.
     */
    private Optional<PortalRunCampaign.Task> turnBack(NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        if (!nether(player) || netherPortal == null) return Optional.empty();
        // Its way home only a guess (F-31k) and no portal seen: nowhere to go back to, and turned back it searches no more.
        if (netherPortalGuessed) {
            var world = player.getServerWorld();
            if (campaign.knowledge().nearest(world, WorldKnowledge.Kind.PORTAL, player.getBlockPos(),
                    b -> world.getBlockState(b).isOf(Blocks.NETHER_PORTAL)).isEmpty()) return Optional.empty();
        }
        if (turnedBack == null) {
            turnedBack = clockTurn.pass(campaign.stuckLevel(), coverage.seenCount());
            if (turnedBack == null) return Optional.empty();
            heldUntil = campaign.lastTick() + 2 * campaign.stuckTicks();
            KindredMod.LOGGER.info("{} turns back toward its Nether entry at {}: {} (F-25c6v)", player.getName().getString(),
                    netherPortal.toShortString(), turnedBack);
            // It stops where it turns: a walk out it was on, or one dispatched and not yet begun, would run on to its end
            // while the way back was given. The runtime ends it, whichever tick it begins ({@link #searchWalkToEnd}).
            searchWalks.turnedBack();
        }
        // Turned back, it goes back and only back: with no way to its portal this pass, a look round, never the search
        // again. Falling through to the search, it stepped a block to the portal and a block on, pass after pass, and the
        // watchdog saw headway in the shuffle (the End leg's THIRD case, two spells where three were due).
        // The look round stays under the walk's headway, timed by the leg's own clock (F-25c6k3) as the walk is.
        return enterPortal(body, policy).or(() -> Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), "Look round for a way back to the portal")));
    }

    /**
     * Its way back into the Nether held after a turn back (F-25c6v), until two of the watchdog's clocks have passed since
     * ({@code heldUntil}). Turned back and straight through again, it was back at the same want: the loop of crossings a
     * turn back would otherwise make. While held, it hunts or seeks food as before a hungry crossing, else waits. Kept
     * across its crossings; logged when it starts and when it ends.
     */
    private Optional<PortalRunCampaign.Task> reentryHeld(StrongholdRunPlanner.Step step, PortalRunSnapshot p, NativePlayerBody body,
                                                         EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        if (!overworld(player) || step.stage() != StrongholdRunPlanner.Stage.NETHER) return Optional.empty();
        long now = campaign.lastTick();
        if (heldUntil >= 0 && now >= heldUntil) heldUntil = -1;
        if (heldUntil < 0) {
            if (reentryHeldSaid) {
                reentryHeldSaid = false;
                KindredMod.LOGGER.info("{} may go back through (F-25c6v)", player.getName().getString());
            }
            return Optional.empty();
        }
        if (!reentryHeldSaid) {
            reentryHeldSaid = true;
            KindredMod.LOGGER.info("{} holds off going back through: its clock turned it back; {} ticks yet (F-25c6v)",
                    player.getName().getString(), heldUntil - now);
        }
        return shared(PortalRunPlanner.Action.HUNT, "", step, p, body, policy)
                .or(() -> shared(PortalRunPlanner.Action.SEEK_FOOD, "", step, p, body, policy))
                .or(() -> Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "2"), "Hold off going back through")));
    }

    /** What holds its way back into the Nether after a turn back (F-25c6v): kept across its crossings, unlike the turn itself. */
    private long heldUntil = -1;
    private boolean reentryHeldSaid;

    /** What the fortress search looks for: its walks' labels end "for a fortress". */
    static final String FORTRESS_SEARCH = "a fortress";

    /** The search's own walks, for its turn back to end (F-25c6v). */
    private final OwnSearchWalks searchWalks = new OwnSearchWalks();

    /** Whether {@code running} is a search walk given out before its turn back, for the runtime to end (F-25c6v). */
    boolean searchWalkToEnd(PortalRunCampaign.Task running) { return searchWalks.toEnd(running); }

    /** It died: no walk of its last life is left to end (F-25c6v). */
    void searchWalksForgotten() { searchWalks.forget(); }

    /** The portal block the player stands in or right beside, as it is when it has just come through. */
    private static Optional<BlockPos> portalAt(ServerWorld world, BlockPos feet) {
        for (BlockPos near : BlockPos.iterateOutwards(feet, 2, 2, 2)) {
            if (world.getBlockState(near).isOf(Blocks.NETHER_PORTAL)) return Optional.of(near.toImmutable());
        }
        return Optional.empty();
    }

    /** The craft a table was just made for, and until when (F-25c6j5): that table goes down with craftAtTable's hold. */
    private String tableMadeFor;
    private long tableMadeUntil;
    private static final long TABLE_MADE_TICKS = 200;

    /**
     * The End trip's CRAFT. F-25c6q3's path first, unchanged whenever it acts: the craft, or a carried table put down. Else
     * craftAtTable (F-25c6j5): its crafts asked for a table within 16 and never made one, and on e40c9 its spare pickaxe and
     * Sol's sword waited to the run's end. A table craftAtTable has just made is set down by craftAtTable, with its hold
     * against "take workstations along" (F-25c7a): q3's {@code CarriedTable.placeIt} keeps no such hold, so q3's path
     * sees only tables that were carried already.
     */
    private Optional<PortalRunCampaign.Task> craftStep(NativePlayerBody body, String item) {
        long now = body.entity().getServerWorld().getTime();
        // Not cleared here: the leg is asked twice in a tick and the first answer can be dropped (on 77681695 q3's path set
        // every Maker table down). It ends with its window, or with no table carried.
        if (item.equals(tableMadeFor) && now <= tableMadeUntil && body.entity().getInventory().count(Items.CRAFTING_TABLE) > 0) {
            Optional<PortalRunCampaign.Task> set = campaign.craftAtTable(body, item);
            if (set.isPresent()) return set;
        }
        // Not for a shield it has not the makings of (F-25c4gy): its table put down by the trees stayed there as it went for the iron, and
        // the next one took four of the shield's planks. Nor for a chestplate it has not the makings of (F-25c4gz): in arm B its table went
        // down for the chestplate past its first iron, "not the makings", and was climbed back for.
        boolean keeps = (item.equals(KitHold.SHIELD) || item.equals(KitHold.CHESTPLATE)) && !campaign.hasMakings(body, item);
        if (keeps && tableKeptIn != campaign.deaths() && campaign.setsTableDown(body)) {
            tableKeptIn = campaign.deaths();
            KindredMod.LOGGER.info("F-25c4gy: {} at {} keeps its table: not the {}'s makings yet (tick {})", body.entity().getName().getString(),
                    body.entity().getBlockPos().toShortString(), item.equals(KitHold.SHIELD) ? "shield" : "chestplate",
                    body.entity().getServerWorld().getServer().getTicks());
        }
        Optional<PortalRunCampaign.Task> q3 = keeps ? Optional.empty() : campaign.craftOrPlaceTable(body, item);
        if (q3.isPresent()) return q3;
        Optional<PortalRunCampaign.Task> task = campaign.craftAtTable(body, item);
        if (task.isPresent() && "crafting_table".equals(task.get().args().get("recipe"))) {
            tableMadeFor = item;
            tableMadeUntil = now + TABLE_MADE_TICKS;
        }
        return task;
    }

    /**
     * Where the trip stands now: what the player carries for it, where it is, and what it has found and seen.
     */
    StrongholdRunSnapshot snapshot(ServerPlayerEntity player, PortalRunSnapshot p) {
        int rods = 0, powder = 0, pearls = 0, eyes = 0, blocks = 0, armor = 0, boats = 0, planks = 0, logs = 0, pickaxeStone = 0, sticks = 0;
        int weapon = 0, slots = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            int n = stack.getCount();
            // Its best weapon (F-25c6j6): a sword or an axe, as its fights wield either (PortalRunCampaign's weapon pick).
            if (stack.isIn(net.minecraft.registry.tag.ItemTags.SWORDS) || stack.isIn(net.minecraft.registry.tag.ItemTags.AXES)) {
                weapon = Math.max(weapon, PortalRunCampaign.tier(stack.getItem()));
            }
            if (stack.isOf(Items.BLAZE_ROD)) rods += n;
            else if (stack.isOf(Items.BLAZE_POWDER)) powder += n;
            else if (stack.isOf(Items.ENDER_PEARL)) pearls += n;
            else if (stack.isOf(Items.ENDER_EYE)) eyes += n;
            else if (stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.COBBLED_DEEPSLATE) || stack.isOf(Items.NETHERRACK)) blocks += n;
            if (stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.COBBLED_DEEPSLATE) || stack.isOf(Items.BLACKSTONE)) pickaxeStone += n;
            else if (armorPiece(stack)) {
                armor++; // Worn (the inventory's armor slots) or carried.
                slots |= armorSlot(stack); // And the place it fills (F-25c4he).
            }
            else if (stack.getItem() instanceof net.minecraft.item.BoatItem) boats += n;
            else if (stack.isIn(net.minecraft.registry.tag.ItemTags.PLANKS)) planks += n;
            else if (stack.isIn(net.minecraft.registry.tag.ItemTags.LOGS)) logs += n;
            else if (stack.isOf(Items.STICK)) sticks += n;
        }
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        boolean inNether = nether(player);
        StrongholdRunSnapshot.Dimension dim = inNether ? StrongholdRunSnapshot.Dimension.NETHER
                : overworld(player) ? StrongholdRunSnapshot.Dimension.OVERWORLD : StrongholdRunSnapshot.Dimension.END;
        // A pearl hunt that has gone on a long while without a pearl is stalled; a new pearl restarts the clock, and
        // so does anything else it was doing before (the clock is the hunt's own, not the trip's). The way home it
        // stalled into is not "anything else": restarted there, the hunt was not stalled the next pass and the stage
        // went back to PEARLS a step after RETURN, so it never walked home (F-25c6e, NativeStrongholdGameTests).
        long now = campaign.lastTick();
        boolean hunting = stage == StrongholdRunPlanner.Stage.PEARLS || stage == StrongholdRunPlanner.Stage.RETURN;
        if (!hunting || pearls + eyes > pearlsAtHunt || pearlHuntSince == UNSET) {
            pearlHuntSince = now;
            pearlsAtHunt = pearls + eyes;
        }
        boolean stalled = now - pearlHuntSince > PEARL_STALL_TICKS;
        // Once there, it stays there to dig, even from dry land some way off when the place is under water.
        double off = estimate == null ? Double.MAX_VALUE : Math.hypot(estimate[0] - player.getX(), estimate[1] - player.getZ());
        if (off < NEAR) arrived = true;
        else if (off > 300) arrived = false;
        boolean near = estimate != null && arrived;
        // Stone bricks count as the stronghold only near where the eyes pointed, below ground.
        boolean strongholdSeen = overworld(player) && estimate != null && campaign.knowledge().nearest(world, WorldKnowledge.Kind.STONE_BRICK, feet,
                b -> Math.hypot(b.getX() - estimate[0], b.getZ() - estimate[1]) < 160 && b.getY() < world.getSeaLevel()).isPresent();
        return new StrongholdRunSnapshot(dim, inNether ? netherPortal != null : overworldPortal != null,
                p.edibleFood(), p.foodLevel(), p.swordTier(), p.pickaxeTier(), p.pickaxes(), armor, p.shields(), blocks, p.ironIngots(),
                rods, powder, pearls, eyes, inNether && fortress != null, inNether && inSight(player, BlazeEntity.class, 32) != null,
                inSight(player, EndermanEntity.class, 24) != null, stalled, flights.size(), estimate != null, near, strongholdSeen,
                endPortal != null, 0, boats + (inBoat(player) ? 1 : 0), planks, logs, campaign.hurtSpell(player), pickaxeStone, sticks,
                Math.max(weapon, p.swordTier()), p.foodPoints(),
                rodsHome(player, campaign.hurtSpell(player), p.edibleFood() == 0), PearlHunt.may(player.getHealth(), huntRunning), slots);
    }

    /**
     * Whether it goes home with the rods in its bag (F-25c6i8): in the Nether with one or more, once it is badly hurt, or
     * under {@link PortalRunCampaign#HURT_SPELL_END} health with nothing to eat. Kept until it is through or has none left:
     * asked afresh, a player healed behind its cover went straight back to the spawner (e40c13's 303 Echo). On a
     * trip begun low, its wait at home given up, only badly hurt again: it would turn round as it came out.
     */
    private boolean rodsHome(ServerPlayerEntity player, boolean hurt, boolean unfed) {
        var inventory = player.getInventory();
        int rods = inventory.count(Items.BLAZE_ROD), powder = inventory.count(Items.BLAZE_POWDER);
        boolean carries = rods > 0 || powder >= 2;
        String why = null;
        if (!nether(player) || !carries) {
            if (rodsHome) why = carries ? "home with its rods" : "has no rod left to take home";
            rodsHome = false;
            if (!carries) cameLow = false;
        } else {
            boolean low = player.getHealth() < PortalRunCampaign.HURT_SPELL_END;
            if (!low) cameLow = false;
            if (!rodsHome && player.isAlive() && (campaign.tooHurtToFight(player) || !cameLow && (hurt || low && unfed))) {
                rodsHome = true;
                why = hurt ? "goes home, badly hurt" : "goes home, low with nothing to eat";
            }
        }
        if (why != null) {
            KindredMod.LOGGER.info("F-25c6i8: {} {}: {} rod(s), {} powder, {} pearl(s); {} health, food {}", player.getName().getString(), why,
                    rods, powder, inventory.count(Items.ENDER_PEARL), String.format(Locale.ROOT, "%.1f", player.getHealth()), player.getHungerManager().getFoodLevel());
        }
        return rodsHome;
    }

    /**
     * Badly hurt now, by the campaign's own watch (F-25c6i8): it rests and keeps its cover ahead of this leg, so the leg is not
     * asked again before the spell is over, and would not have known of it.
     */
    void badlyHurt(ServerPlayerEntity player) { rodsHome(player, true, false); }

    /** Going home with its rods (F-25c6i8), until it is through or has none. */
    private boolean rodsHome;
    /** It went through low, its wait to heal or eat given up (F-25c6i8): that alone does not turn it round. */
    private boolean cameLow;

    /** In a boat now: it has one, on the water. */
    private static boolean inBoat(ServerPlayerEntity player) {
        return player.getVehicle() instanceof net.minecraft.entity.vehicle.BoatEntity;
    }

    /** The place an armour piece fills, as {@link StrongholdRunSnapshot#armorSlots} counts them (F-25c4he). */
    private static int armorSlot(ItemStack stack) {
        String id = Registries.ITEM.getId(stack.getItem()).getPath();
        return id.endsWith("_helmet") ? StrongholdRunSnapshot.HEAD : id.endsWith("_chestplate") ? StrongholdRunSnapshot.CHEST
                : id.endsWith("_leggings") ? StrongholdRunSnapshot.LEGS : StrongholdRunSnapshot.FEET;
    }

    private static boolean armorPiece(ItemStack stack) {
        String id = Registries.ITEM.getId(stack.getItem()).getPath();
        boolean piece = id.endsWith("_helmet") || id.endsWith("_chestplate") || id.endsWith("_leggings") || id.endsWith("_boots");
        return piece && (id.startsWith("iron_") || id.startsWith("diamond_") || id.startsWith("netherite_"));
    }

    /**
     * After a death in the End: the End fight's own needs gathered again at its gate, as before the first descent, with
     * the same clocks (half a day without progress, half a minute with nothing to be had), then back to the fight.
     */
    private Optional<PortalRunCampaign.Task> restock(NativePlayerBody body, PortalRunSnapshot p, StrongholdRunSnapshot s, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        var followUps = campaign.followUps();
        provisions = followUps.assess(player, p, java.util.EnumSet.of(Objective.END_FIGHT, Objective.SURVIVAL), java.util.Set.of(Objective.END_FIGHT),
                s.swordTier(), false, StrongholdRunPlanner.armed(s));
        stage = StrongholdRunPlanner.Stage.PROVISION;
        onwardStage();
        if (!provisions.due(Objective.END_FIGHT)) {
            endFight.restocked();
            return Optional.empty();
        }
        for (var chunk : provisions.gated().getOrDefault(Objective.END_FIGHT, java.util.List.of())) {
            Optional<PortalRunCampaign.Task> task = followUps.realize(chunk.need(), chunk.count(), true, chunk.why(), p, body, policy, s.swordTier());
            if (task.isPresent() && !campaign.setAside(task.get())) {
                followUps.idle(Objective.END_FIGHT, player, true);
                progress = "End: restocking after a death in the End - " + task.get().label();
                return task;
            }
        }
        followUps.idle(Objective.END_FIGHT, player, false);
        progress = "End: restocking after a death in the End - nothing of it to be had here yet";
        return Optional.of(new PortalRunCampaign.Task("native_wait", java.util.Map.of("seconds", "2"), "Wait: nothing to restock here yet"));
    }

    /** The next task toward the End portal, or empty when nothing can be done from here now. */
    Optional<PortalRunCampaign.Task> next(NativePlayerBody body, PortalRunSnapshot p, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        observe(player);
        var s = snapshot(player, p);
        lastSnapshot = s;
        noteFightGains(s);
        // Back from the End with the dragon alive: the End fight's kit gathered again before going back through.
        if (campaign.dragonFight()) endFight.noteWhere(player);
        if (campaign.dragonFight() && endFight.restocking() && s.dimension() != StrongholdRunSnapshot.Dimension.END) {
            leaveDescent(player.getBlockPos(), "restocking after the End");
            var restock = restock(body, p, s, policy);
            if (restock.isPresent()) return restock;
        }
        // On the dragon goal, once the End portal is found (or over there already): the fight's own steps.
        if (campaign.dragonFight() && (s.dimension() == StrongholdRunSnapshot.Dimension.END || s.portalRoomSeen())) {
            leaveDescent(player.getBlockPos(), "the End fight's steps");
            stage = StrongholdRunPlanner.Stage.DONE;
            onwardStage();
            Optional<PortalRunCampaign.Task> fight = endFight.next(body, p, policy);
            progress = endFight.progress();
            if (endFight.dragonKilled() && !killRemembered) {
                killRemembered = true;
                memoryRevision++;
            }
            return fight;
        }
        var followUps = campaign.followUps();
        // Over there the trip has begun; back here for more, its gate is due again.
        if (nether(player)) followUps.reopen(Objective.NETHER_TRIP);
        provisions = followUps.assess(player, p, ahead(s), atGate(s), s.swordTier(), false, StrongholdRunPlanner.armed(s));
        // On its way down to the portal the dig's own budget has counted its pickaxes (F-25c6k6): one of two worn out is no
        // reason to go back up for a spare. On main it left the dig for Prepare there, some 125 down, in 4 of 4 runs.
        // Nor on its way across at the portal's level (F-25c6k24): it went 35 up for one, thought better of it, and dug down again.
        // Nor from its foot, for the last blocks into the portal, nor standing in it till it is over there (F-25c6k24b): let go as it
        // stood in it, it stepped out again in the seconds the crossing takes.
        if (atFoot != null && !overworld(player)) atFoot = null;
        if ((descentOpen() || onWayAcross(player) || atItsFoot(player)) && !provisions.spareGivenUp()) {
            if (!descentOpen() && !onWayAcross(player)) sayAtItsFoot(player, s.pickaxes() < 2 ? "with " + s.pickaxes() + " pickaxe(s): not back up for a spare" : null);
            if (s.pickaxes() < 2 && !spareHeldSaid && (descentOpen() || onWayAcross(player))) KindredMod.LOGGER.info("{} on its way down to the portal at {} with {} pickaxe(s): not back up for a spare (F-25c6k6)",
                    player.getName().getString(), (descentOpen() ? descentPortal : farAcross).toShortString(), s.pickaxes());
            spareHeldSaid |= s.pickaxes() < 2;
            provisions = provisions.withSpareGivenUp();
        }
        stage = StrongholdRunPlanner.stage(s, provisions);
        onwardStage();
        // Which of the gate's terms holds Prepare, for its lines (F-25c6k3j1): the step list cannot show it, cut short when starving.
        prepareGate = stage == StrongholdRunPlanner.Stage.PREPARE ? StrongholdRunPlanner.gate(s, provisions) : null;
        if (s.pickaxes() >= 2 || provisions.spareGivenUp() || !overworld(player)) spareGatherFloor = null;
        if (stage == StrongholdRunPlanner.Stage.DESCEND) followUps.end(Objective.END_FIGHT, player, "going down to the stronghold");
        if (stage == StrongholdRunPlanner.Stage.NETHER && overworld(player)) followUps.end(Objective.NETHER_TRIP, player, "going through to the Nether");
        // Its gold at the crossing (F-25c6p8) is said as it waits in the portal; out of the Overworld, ready to say it again.
        if (!overworld(player)) followUps.crossing(player);
        Objective gate = stage == StrongholdRunPlanner.Stage.PREPARE ? Objective.NETHER_TRIP
                : stage == StrongholdRunPlanner.Stage.PROVISION ? Objective.END_FIGHT : null;
        refused.setLength(0);
        var steps = StrongholdRunPlanner.plan(s, provisions, hungryHome(player, s));
        // Once a life each (F-25c4he), what main would have asked for and this rule does not, by name: held back for its
        // chestplate, or a place it already has a piece for. The gate and RUNNER 2 read by these lines.
        // Only while Prepare is planning its crafts.
        var withheld = steps.stream().anyMatch(step -> step.stage() == StrongholdRunPlanner.Stage.PREPARE)
                ? StrongholdRunPlanner.withheld(s, provisions) : new StrongholdRunPlanner.Withheld(List.of(), List.of());
        if (!withheld.forChestplate().isEmpty() && ironHeldSaidIn != campaign.deaths()) {
            ironHeldSaidIn = campaign.deaths();
            KindredMod.LOGGER.info("F-25c4he: {} holds {} iron for its chestplate{}: no {} from it first ({} iron held, tick {})", player.getName().getString(),
                    Math.min(s.ironIngots(), StrongholdRunPlanner.ironKept(provisions)), provisions.kit().contains(KitHold.SHIELD) ? " and its shield" : "",
                    String.join(", ", withheld.forChestplate()), s.ironIngots(), campaign.lastTick());
        }
        if (!withheld.placeHeld().isEmpty() && placeHeldSaidIn != campaign.deaths()) {
            placeHeldSaidIn = campaign.deaths();
            KindredMod.LOGGER.info("F-25c4he: {} makes no {}: a place it already has a piece for ({} iron held, tick {})", player.getName().getString(),
                    String.join(", ", withheld.placeHeld()), s.ironIngots(), campaign.lastTick());
        }
        // The enderman fight held off in a hurt spell (F-25c6k3i): said at most once a second, by the game's tick.
        if (s.hurt() && s.endermanSeen() && s.enderPearls() + s.eyes() < StrongholdRunPlanner.PEARLS_TARGET && StrongholdRunPlanner.armed(s)
                && campaign.lastTick() - hurtEndermanToldAt >= 20) {
            hurtEndermanToldAt = campaign.lastTick();
            KindredMod.LOGGER.info("F-25c6k3i: {} badly hurt ({} health), the enderman in sight not fought: {}", player.getName().getString(),
                    String.format(Locale.ROOT, "%.1f", player.getHealth()), steps.isEmpty() ? "nothing else" : steps.getFirst().why());
        }
        huntSaid(player, s, steps);
        boolean spareTried = false, spareGot = false, swordTried = false;
        // Its descent to the portal is the portal step's alone (the lead's review of F-25c6k): a stage with no such step ends
        // it, and another step given out ahead of it (a hunt, a fight, a follow-up) ends it once given. The campaign put the
        // heading back before this pass, so no such step digs along the descent's.
        if (steps.stream().noneMatch(step -> step.action() == StrongholdRunPlanner.Action.ENTER_PORTAL)) {
            leaveDescent(player.getBlockPos(), "stage " + label(stage));
        }
        // A piglin it sees and no gold worn (F-25c6p): not on toward the fortress or its blazes. Its gold, where it can be had,
        // comes ahead of these as a follow-up; where it cannot, the navigator's danger routing and the threat handling have
        // the turn, and the stuck-spell watchdog bounds the wait. e40c9 202 Sol found the fortress 37 s into the Nether, its
        // gold walk refused, and two piglins took it from 20 to 3 health in 5 s: slain by a piglin, no rod.
        // Seen, or remembered where it lost sight of one (F-25c6p2 (i), the lead's ruling): an onward step given the moment a
        // piglin drops out of sight walked it off the ledge toward the piglin it had just seen. The memory's own bounds end it.
        PiglinSight.Nearest piglin = nether(player) ? PiglinSight.nearestWithinReach(player) : null;
        Optional<PortalRunCampaign.Task> along = tableAlong(body);
        if (along.isPresent()) {
            progress = "End: " + label(stage) + ": take its table along - " + along.get().label();
            return along;
        }
        for (var step : steps) {
            if (piglin != null && ONWARD.contains(step.action())) {
                refused.append(refused.length() == 0 ? "" : "; ").append(step.action()).append(" (").append(step.why()).append("): a piglin ")
                        .append(piglin.how()).append(", no gold worn");
                long now = player.getServerWorld().getTime();
                if (now - piglinHeldSaid >= 20) {
                    piglinHeldSaid = now;
                    KindredMod.LOGGER.info("{} held from {}: a piglin {} {} off, no gold worn (F-25c6p{})", player.getName().getString(),
                            step.action() == StrongholdRunPlanner.Action.FIND_FORTRESS ? "the fortress" : "the blazes",
                            piglin.how(), String.format(Locale.ROOT, "%.1f", piglin.distance()), piglin.seen() ? "" : "2: remembered, none seen");
                }
                continue;
            }
            // On its way down to the portal its pickaxe is for the way down (F-25c6k6): no errand taken up till it is there. On
            // e40c12r 505 Kindred left the dig five times in 11 levels for gravel for flint, on the pickaxe it dug with. Fighting,
            // eating, the night and being hurt are not follow-ups, and go on as they are. Nor on its way back to the dry ground the
            // dig is to begin from (F-25c6k4b): on e40c13's 606 seven such walks of 12 were left for one.
            BlockPos holding = descentPortal != null ? descentPortal : dryStart != null ? approachPortal : onWayAcross(player) ? farAcross
                    : atItsFoot(player) ? atFoot : null; // Nor on its way across (F-25c6k24), nor from the foot of its dig (F-25c6k24b).
            if (holding != null && step.action() == StrongholdRunPlanner.Action.FOLLOW_UP) {
                refused.append(refused.length() == 0 ? "" : "; ").append(step.action()).append(" (").append(step.why()).append("): not on its way down");
                if (!holding.equals(errandHeldFor)) {
                    errandHeldFor = holding;
                    KindredMod.LOGGER.info("{} on its way {} at {}: no errand taken up, first {} ({})", player.getName().getString(),
                            descentPortal != null ? "down to the portal" : dryStart != null ? "to dry ground to dig down to the portal" : onWayAcross(player) ? "across to the portal" : "into the portal", holding.toShortString(), step.why(),
                            descentPortal != null ? "F-25c6k6 rule 4" : dryStart != null ? "F-25c6k4b" : onWayAcross(player) ? "F-25c6k24" : "F-25c6k24b");
                }
                continue;
            }
            Optional<PortalRunCampaign.Task> task = realize(step, s, p, body, policy);
            // A fight it has failed at three times running is set aside (F-25c6i34): passed over, and the plan's next step asked for. Given all the same, the campaign dropped the
            // whole plan for it, and the player stood without a step in the blaze's sight: in e40c16 303 Sol from 17.2 health to 8.6 in 490 ticks, the fight before it unhurt.
            // Nor the walk up to that same foe, asked for once it is farther than a fight reaches: it led the player straight back to it.
            // The fight's clock (F-25c6k3) runs on while its foe is in sight and passed over, unless the next step has one of its own: stopped, that foe was given up for good after twice
            // the time, NativeFightForDropGameTests.
            if (task.isPresent() && (step.action() == StrongholdRunPlanner.Action.FIGHT_BLAZE || step.action() == StrongholdRunPlanner.Action.FIGHT_ENDERMAN)
                    && passesOver(task.get())) {
                refused.append(refused.length() == 0 ? "" : "; ").append(step.action()).append(" (").append(step.why()).append("): set aside");
                if (campaign.lastTick() - fightPassedAt >= 200) {
                    KindredMod.LOGGER.info("F-25c6i34: {} passes over \"{}\", set aside, for the plan's next step ({} health, tick {})", player.getName().getString(), task.get().label(),
                            String.format(Locale.ROOT, "%.1f", player.getHealth()), campaign.lastTick());
                }
                fightPassedAt = campaign.lastTick();
                continue;
            }
            if (task.isPresent() && stage == StrongholdRunPlanner.Stage.NETHER && PortalRunCampaign.floorStep(step.why())) ownLook(player, s, p, task.get());
            boolean spare = step.why().equals(StrongholdRunPlanner.SPARE_STONE) || step.why().equals(StrongholdRunPlanner.SPARE_PICKAXE);
            if (spare) {
                spareTried = true;
                spareGot |= task.isPresent();
            }
            swordTried |= step.why().equals(StrongholdRunPlanner.SWORD);
            // The spare pickaxe's own clocks (F-25c6j5): judged only on a pass that came to its steps.
            if (task.isPresent() && spareTried) followUps.spare(player, s.pickaxes(), s.pickaxeStone(), spareGot);
            if (task.isPresent() && step.action() != StrongholdRunPlanner.Action.ENTER_PORTAL) {
                leaveDescent(player.getBlockPos(), "another step, " + step.action());
            }
            if (task.isEmpty()) refused.append(refused.length() == 0 ? "" : "; ").append(step.action()).append(" (").append(step.why()).append("): no task");
            if (task.isPresent()) {
                progress = "End: " + label(stage) + ": " + step.why() + " - " + task.get().label();
                if (gate != null) followUps.idle(gate, player, true);
                // The task given for a step on toward the fortress or its blazes, by its step, not its words (F-25c6p1): the
                // one the hold stops once a piglin is seen with no gold worn. Any other task given in its place clears it.
                givenOnward = ONWARD.contains(step.action()) ? task.get() : null;
                if (swordTried) followUps.weapon(player, false);
                return task;
            }
        }
        if (spareTried) followUps.spare(player, s.pickaxes(), s.pickaxeStone(), spareGot);
        if (gate != null) followUps.idle(gate, player, false);
        // Nothing here to do toward a weapon it lacks (F-25c6j6): after half a minute of it, a move elsewhere for its makings.
        if (swordTried) followUps.weapon(player, true);
        progress = stage == StrongholdRunPlanner.Stage.DONE ? "End: found the End portal" : "End: " + label(stage) + ": waiting for a feasible step";
        // Nothing to do and no step of its own judged (F-25c6k3, slice f): the campaign's fallbacks run, judged by its own
        // progress, under a clock of their own for this stage.
        if (stage != StrongholdRunPlanner.Stage.DONE && headway == null) {
            headway = new Headway(WAITING_FOR_A_STEP + " (" + label(stage) + ")", null, -campaign.progressMarks(), null);
        }
        return Optional.empty();
    }

    /** The portal whose way down an errand was last held for, for its one line (F-25c6k6). */
    private BlockPos errandHeldFor;
    private boolean spareHeldSaid;

    /** The steps on toward the fortress or its blazes that a piglin seen with no gold worn holds (F-25c6p) and stops (F-25c6p1). */
    static final java.util.Set<StrongholdRunPlanner.Action> ONWARD = java.util.EnumSet.of(StrongholdRunPlanner.Action.FIND_FORTRESS,
            StrongholdRunPlanner.Action.SEEK_BLAZE, StrongholdRunPlanner.Action.FIGHT_BLAZE);

    /**
     * The task last given for one of the {@link #ONWARD} steps, this very object, until another is given in its place
     * (F-25c6p1). The plan is asked again while a task runs, and each asking gives a new object: only the one dispatched is
     * kept running, in {@link #runningOnward}.
     */
    private PortalRunCampaign.Task givenOnward;
    /** The onward task dispatched and running now, that very object (F-25c6p1); null once it ends or the stage changes. */
    private PortalRunCampaign.Task runningOnward;
    /** The stage the two were given in: a new stage clears them. */
    private StrongholdRunPlanner.Stage onwardStage;

    /** A new stage: no onward task carries over into it (F-25c6p1). */
    private void onwardStage() {
        if (stage != onwardStage) {
            onwardStage = stage;
            givenOnward = null;
            runningOnward = null;
        }
    }

    /**
     * The campaign dispatched {@code task}: running onward if it is the very task last given for an onward step (F-25c6p1);
     * and, given one, whether it breaks a block and what it was, for the walk to the portal's clock and its line (F-25c6k5).
     */
    void taskStarted(PortalRunCampaign.Task task) {
        if (task == null || !task.equals(pickaxeStep)) elsewhere(); // F-25c6n31.
        searchWalks.started(task); // One of the search's own, for its turn back to end (F-25c6v).
        runningOnward = task != null && task == givenOnward ? task : null;
        runningLook = task != null && task.equals(heldLook) ? task : null;
        if (task != null) {
            breaking = "native_break".equals(task.skill());
            lastLegTask = task.label();
            var way = wayOf(task);
            if (way == null) keptWay.cutShort();
            else keptWay.started(way);
        }
        huntRunning = task != null && "native_fight".equals(task.skill()) && "true".equals(task.args().get("pearl")) && !"true".equals(task.args().get("roof")); // Not from under a roof (F-25c6i17a).
    }

    /** {@code task} ended, finished, cancelled or stopped: no longer running onward (F-25c6p1). */
    void taskEnded(PortalRunCampaign.Task task) { over(task, false); }

    private void over(PortalRunCampaign.Task task, boolean completed) {
        if (task != null && task == runningOnward) runningOnward = null;
        // The hold's look walked to its end (F-25c4ea1): what it found is asked on the next pass. Refused, or cut short by a mob or the night, it is no look.
        if (task != null && task == runningLook) {
            runningLook = null;
            if (completed) crossingHold.looked();
        }
        huntRunning = false;
    }

    /** As {@link #taskEnded(PortalRunCampaign.Task)}, and what its way to the portal is judged by (F-35c2). */
    void taskEnded(PortalRunCampaign.Task task, boolean completed) {
        if (task != null && task.equals(shieldLogs)) {
            if (completed) shieldWood.worked();
            else shieldWood.refused();
        }
        over(task, completed);
        var way = task == null ? null : wayOf(task);
        if (way != null) keptWay.ended(way, completed);
    }

    /** The ways it knows down to its portals (F-25c6k50). */
    private KnownWayDown knownWay;

    KnownWayDown knownWay() {
        if (knownWay == null) knownWay = new KnownWayDown(campaign);
        return knownWay;
    }

    /** For fixtures only: how often it took a way it knew, and found one cut. */
    int knownWaysTakenForTest() { return knownWay().taken(); }
    int knownWaysDroppedForTest() { return knownWay().dropped(); }

    /** Each pass of the campaign's plan (F-25c6k50). */
    void notesItsWay(ServerPlayerEntity player) {
        if (overworld(player)) knownWay().note(player, overworldPortal != null ? overworldPortal : campaign.litPortal(player).orElse(null), campaign.wayInHere(player), campaign.wayFootingHere(player));
    }

    /** Where its dig down to {@code portal} would begin: down a way it knows instead (F-25c6k50). */
    private Optional<PortalRunCampaign.Task> byItsOwnWay(NativePlayerBody body, BlockPos portal, int below) {
        var player = body.entity();
        if (!overworld(player) || below < PORTAL_FAR_BELOW || waitsForDanger(portal)) return Optional.empty();
        return knownWay().offered(body, portal, campaign.wayInHere(player), campaign.wayFootingHere(player));
    }

    /** It died: whatever was found of its way to the portal was found from elsewhere (F-35c2). */
    void died() {
        knownWay().leaves();
        ownLook.reset(); // A new life has a look of its own (F-25c4ea3).
        // And a hold of its own (F-25c4ea1): given up in the life before, it went through at food 6 and an empty bag without being held (20261030 Sol, 245018).
        if (crossingHoldOver) KindredMod.LOGGER.info("F-25c4ea1: {}'s hold at its crossing, given up in its last life, is asked again in this one", holdWho.isEmpty() ? "it" : holdWho);
        crossingHoldOver = healingHoldOver = false;
        pickaxeWait.reset(); // F-25c6n31.
        stemOver(); // F-25c4io.
        hoglinAt = null;
        keptWay.reset();
        keptClimb.reset();
        tellClimb(null);
    }

    /** For the unit test: the way to the portal it keeps to (F-35c2). */
    dev.kindred.core.route.KeptWay keptWayForTest() { return keptWay; }

    /** Its step was cut short for a fight: no verdict on its way to the portal (F-35c2). */
    void taskCutShort() { keptWay.cutShort(); }

    /**
     * Which of its two ways to the portal {@code task} is a step of, or null (F-35c2). Going home for food its walk has another name (F-25c6n24):
     * not known as the walk, a refusal of it ended nothing, and it was asked for again for 200 ticks before a way was made.
     */
    private dev.kindred.core.route.KeptWay.Way wayOf(PortalRunCampaign.Task task) {
        if (TO_PORTAL.equals(task.label()) || PortalRunCampaign.HOME_FOR_FOOD.equals(task.label())) return dev.kindred.core.route.KeptWay.Way.WALK;
        // A plant brushed off before a dig of the way (F-25c4go) is no step of it: the dig is still to come, and it is as far off as before.
        if (task.label().contains(PortalRunCampaign.BRUSH_OFF)) return null;
        return task == madeStep || task.label().startsWith(WAY_TO_PORTAL) ? dev.kindred.core.route.KeptWay.Way.MAKE : null;
    }

    /** For the unit test: what is kept, {given, running} (F-25c6p1). */
    PortalRunCampaign.Task[] onwardKeptForTest() { return new PortalRunCampaign.Task[] {givenOnward, runningOnward}; }

    /** For the unit test: the last task dispatched, and whether it breaks a block (F-25c6k5). */
    String lastTaskForTest() { return lastLegTask + (breaking ? ", breaking" : ""); }

    /** For the unit test: as a plan pass gives {@code task}, for an onward step or not (F-25c6p1). */
    void givenForTest(PortalRunCampaign.Task task, boolean onwardStep) { givenOnward = onwardStep ? task : null; }

    /**
     * Whether {@code running} is the onward task running now, that very task (F-25c6p1): by the step it was given for, never
     * by its words. A retreat, a way home, cover, eating or a fight back is never such a task, so it is never this.
     */
    boolean onwardRunning(PortalRunCampaign.Task running) {
        return stopsOnward(running, runningOnward, true);
    }

    /** {@link #onwardRunning}'s rule, with whether a piglin is seen and no gold worn: stopped only when both hold. */
    static boolean stopsOnward(PortalRunCampaign.Task running, PortalRunCampaign.Task runningOnward, boolean piglinSeenNoGold) {
        return piglinSeenNoGold && running != null && running == runningOnward;
    }

    /** When its line for a step held for a piglin it sees was last said: at most once a second (F-25c6p). */
    private long piglinHeldSaid = Long.MIN_VALUE / 2;

    /**
     * An adult piglin it sees from its own eyes within that piglin's follow range, the distance a piglin notices a player
     * at, with no gold worn (F-25c6p); null for none. Not a brute, which gold does not calm.
     */
    static net.minecraft.entity.mob.PiglinEntity piglinSeenNoGold(ServerPlayerEntity player) {
        if (wearsGold(player)) return null;
        return player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.PiglinEntity.class, player.getBoundingBox().expand(32, 16, 32),
                piglin -> piglin.isAlive() && !piglin.isBaby() && player.canSee(piglin)
                        && piglin.squaredDistanceTo(player) <= Math.pow(followRange(piglin), 2))
                .stream().min(java.util.Comparator.comparingDouble(piglin -> piglin.squaredDistanceTo(player))).orElse(null);
    }

    /** Whether any piece it wears is golden (F-25c6p): piglins let such a player be. */
    static boolean wearsGold(ServerPlayerEntity player) {
        for (var slot : List.of(net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET)) {
            if (FollowUps.golden(player.getEquippedStack(slot))) return true;
        }
        return false;
    }

    /** The distance a piglin notices a player at: its follow range. */
    static double followRange(net.minecraft.entity.mob.PiglinEntity piglin) {
        return piglin.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FOLLOW_RANGE);
    }

    /**
     * The adult piglins it perceives (F-25c6p1): seen from its own eyes ({@code canSee}), as {@link #piglinSeenNoGold} sees
     * them, as {x, y, z, follow range}; none while it wears gold. Only what it sees: never a piglin read near a landing it
     * has not looked at.
     */
    static List<double[]> piglinsPerceivedNoGold(ServerPlayerEntity player) {
        if (wearsGold(player)) return List.of();
        return player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.PiglinEntity.class, player.getBoundingBox().expand(32, 16, 32),
                piglin -> piglin.isAlive() && !piglin.isBaby() && player.canSee(piglin))
                .stream().map(piglin -> new double[] {piglin.getX(), piglin.getY(), piglin.getZ(), followRange(piglin)}).toList();
    }

    /**
     * Whether a landing at {@code landing} (a cell's bottom centre) is within the follow range of a piglin it perceives
     * ({@code piglins}, from {@link #piglinsPerceivedNoGold}: none while gold is worn, and then today's rule stands).
     */
    static boolean landingByPiglin(double[] landing, List<double[]> piglins) {
        for (double[] p : piglins) {
            double dx = p[0] - landing[0], dy = p[1] - landing[1], dz = p[2] - landing[2];
            if (dx * dx + dy * dy + dz * dz <= p[3] * p[3]) return true;
        }
        return false;
    }

    /** F-25c4do: the trip's steps that gave nothing at its last plan, for the once-a-spell "waiting" line. */
    private final StringBuilder refused = new StringBuilder();
    /** When it last passed over a fight set aside, so that its line is said once a spell (F-25c6i34). */
    private long fightPassedAt = Long.MIN_VALUE / 2;
    /** The foe of the fight it last passed over, and the tick that fight's setting aside ends at (F-25c6i34). */
    private String passedFoe = "";
    private long passedTill = Long.MIN_VALUE;

    /** Whether a step to fight is passed over (F-25c6i34): its fight is set aside, or it is the walk up to the foe whose fight is. */
    private boolean passesOver(PortalRunCampaign.Task task) {
        String target = task.args().get("target");
        if (campaign.setAside(task)) {
            if (target != null) {
                passedFoe = target;
                passedTill = campaign.setAsideUntil(task);
            }
            return true;
        }
        return target == null && closingOn != null && passedFoe.equals(closingOn.toString()) && campaign.lastTick() < passedTill;
    }

    String refusedSteps() { return (prepareGate == null ? "" : prepareGate.text() + "; ") + (refused.length() == 0 ? "none" : refused.length() <= 600 ? refused.toString() : refused.substring(0, 600) + " ..."); }
    /** In Prepare, the gate's terms as last read (F-25c6k3j1); null in any other stage. */
    private StrongholdRunPlanner.Gate prepareGate;

    /** A stage of the trip in words, such as Blaze rods. */
    static String label(StrongholdRunPlanner.Stage stage) {
        String name = stage.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private Optional<PortalRunCampaign.Task> realize(StrongholdRunPlanner.Step step, StrongholdRunSnapshot s, PortalRunSnapshot p,
                                                     NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        return switch (step.action()) {
            case DONE -> standBy(player);
            case HUNT -> shared(PortalRunPlanner.Action.HUNT, "", step, p, body, policy);
            case SEEK_FOOD -> shared(PortalRunPlanner.Action.SEEK_FOOD, "", step, p, body, policy).map(task -> {
                // Hurt and unfed, no animal in sight (F-25c6k3j): its line, as Prepare's makings have theirs.
                if (step.why().equals(StrongholdRunPlanner.HURT_SEEK_FOOD)) {
                    long now = player.getServerWorld().getTime();
                    if (!"SEEK_FOOD".equals(makingsSaid) || now - makingsSaidAt >= 20) {
                        makingsSaid = "SEEK_FOOD";
                        makingsFor = "SEEK_FOOD for food";
                        makingsSaidAt = now;
                        KindredMod.LOGGER.info("F-25c6k3j: {} Prepare makings → SEEK_FOOD for food: {}", player.getName().getString(), task.label());
                    }
                }
                return task;
            });
            case GATHER_STONE -> !overworld(player) ? Optional.empty()
                    // The spare pickaxe's stone, kept off its portal and its feet (F-25c6j5).
                    : step.why().equals(StrongholdRunPlanner.SPARE_STONE) ? campaign.spareStone(body, overworldPortal, spareFloor(player))
                    : shared(PortalRunPlanner.Action.GATHER_STONE, "", step, p, body, policy);
            case CRAFT -> smeltedFirst(step, p, body, policy).or(() -> craftStep(body, step.item())).or(() -> prepareMakings(step, body, policy));
            case ENTER_PORTAL -> reentryHeld(step, p, body, policy).or(() -> crossingFood(step, s, p, body, policy)).or(() -> enterPortal(body, policy));
            case FIND_FORTRESS -> pickaxeInTheNether(body, policy).or(() -> turnBack(body, policy)).or(() -> fortress != null && fortress.getSquaredDistance(player.getBlockPos()) > 6 * 6 ? toFortress(body) : explore(body, FORTRESS_SEARCH));
            case FIGHT_BLAZE -> fightOrClose(player, BlazeEntity.class, 32, "Fight blaze", "Close on the blaze");
            case SEEK_BLAZE -> pickaxeInTheNether(body, policy).or(() -> seekBlaze(body));
            case FIGHT_ENDERMAN -> fightOrClose(player, EndermanEntity.class, 24, "Fight enderman", CLOSE_ON_ENDERMAN);
            case SEEK_ENDERMAN -> pickaxeInTheNether(body, policy).or(() -> seekEnderman(body));
            case THROW_EYE -> throwEye(body);
            case TRAVEL_TO_STRONGHOLD -> travel(body);
            case DIG_TO_STRONGHOLD -> descend(body);
            case FIND_PORTAL_ROOM -> portalRoom(body);
            case FOLLOW_UP -> followUp(step, s, p, body, policy);
        };
    }

    /** The campaign's own way with Overworld work it already does. */
    private Optional<PortalRunCampaign.Task> shared(PortalRunPlanner.Action action, String item, StrongholdRunPlanner.Step step,
                                                    PortalRunSnapshot p, NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        return campaign.realize(new PortalRunPlanner.Step(action, item, Math.max(1, step.count()), PortalRunPlanner.Stage.DONE, step.why()), p, body, policy);
    }

    /** When its line for Prepare's makings was last said, and for what: at most once a second for the same step (F-25c6k3j). */
    private long makingsSaidAt = Long.MIN_VALUE / 2;
    private String makingsSaid = "", makingsFor = "";

    /** What Prepare's makings were last said to be gathering and for what, within the last hundred ticks; else empty (F-25c4hg, log only). */
    String makingsSaidLately(long now) { return makingsFor.isEmpty() || now - makingsSaidAt > 100 ? "" : makingsFor; }

    /**
     * Prepare's spare pickaxe or sword with no task (F-25c6k3j): no makings, or no table. The portal run's own next step
     * toward it ({@link PortalRunCampaign#makingsFor}): logs, planks, sticks, a table placed, a wooden pickaxe first with no
     * pickaxe, cobblestone, then the item. Probe p11 (main f40904fc), seeds 303 and 707: all 14 latched "waiting for a
     * feasible step (Prepare)" spells were these crafts, "no task", and nothing walked back for what they are made of. In
     * the Overworld only, the portal lit, as all 14 were.
     */
    private Optional<PortalRunCampaign.Task> prepareMakings(StrongholdRunPlanner.Step step, NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        if (step.stage() != StrongholdRunPlanner.Stage.PREPARE || !overworld(player)) return Optional.empty();
        // An iron sword's stick and table as well (F-25c6k3l): on p11's 505 Sol asked for it 186 times, "not the makings".
        // The Nether trip's kit after a death (F-25c6k7): a shield or an iron chestplate by the Iron stage's own chain.
        if (!step.item().equals("stone_pickaxe") && !step.item().equals("stone_sword") && !step.item().equals("iron_sword")
                && !step.item().equals(KitHold.SHIELD) && !step.item().equals(KitHold.CHESTPLATE)) return Optional.empty();
        if (step.item().equals(KitHold.SHIELD)) {
            var wood = woodBeforeIron(body, policy);
            if (wood.isPresent()) return wood;
        }
        // Off for the kit's iron, or the coal that smelts it, with the shield or chestplate still wanted (F-25c4gz): its own table, set
        // down near here for whatever, taken along first, every time it goes by day (not by night: see tableAlong).
        if (step.item().equals(KitHold.SHIELD) || step.item().equals(KitHold.CHESTPLATE)) {
            var off = campaign.stepToward(body, step.item()).map(PortalRunPlanner.Step::action)
                    .filter(lacks -> lacks == PortalRunPlanner.Action.MINE_IRON || lacks == PortalRunPlanner.Action.MINE_COAL);
            var along = off.isPresent() ? campaign.tableAlong(body) : Optional.<PortalRunCampaign.Task>empty();
            if (along.isPresent()) {
                if (tableAlongSaidIn != campaign.deaths()) {
                    tableAlongSaidIn = campaign.deaths();
                    KindredMod.LOGGER.info("F-25c4gz: {} at {} takes its table along: off for the {}'s {} (tick {})", player.getName().getString(),
                            player.getBlockPos().toShortString(), step.item().equals(KitHold.SHIELD) ? "shield" : "chestplate",
                            off.get() == PortalRunPlanner.Action.MINE_IRON ? "iron" : "coal", player.getServerWorld().getServer().getTicks());
                }
                return along;
            }
        }
        // Prepare's spare pickaxe (F-25c6j5's step): its handle first, the give-up its own with nothing to be had, and its stone
        // only by spareStone.
        boolean spare = step.why().equals(StrongholdRunPlanner.SPARE_PICKAXE);
        var makings = campaign.makingsFor(body, policy, step.item(), spare,
                () -> campaign.spareStone(body, overworldPortal, spareFloor(player)));
        if (makings.isEmpty()) return Optional.empty();
        var toward = makings.get().getKey();
        String said = toward.action() + " " + toward.item() + " (" + toward.why() + ")";
        long now = player.getServerWorld().getTime();
        if (!said.equals(makingsSaid) || now - makingsSaidAt >= 20) {
            makingsSaid = said;
            makingsFor = said + " for " + step.item();
            makingsSaidAt = now;
            KindredMod.LOGGER.info("F-25c6k3j: {} Prepare makings → {} for {}: {}", player.getName().getString(), said, step.item(),
                    makings.get().getValue().label());
        }
        return Optional.of(makings.get().getValue());
    }

    /** The count of deaths in which it last said that it holds iron for its chestplate (F-25c4he): once a life. */
    private int ironHeldSaidIn = -1;
    /** The count of deaths in which it last said that it makes no piece for a place it has one for (F-25c4he): once a life. */
    private int placeHeldSaidIn = -1;

    private final ShieldWood shieldWood = new ShieldWood();
    private BlockPos shieldWoodFrom;
    /** The count of deaths in which it last said that it keeps its table (F-25c4gy): once a life. */
    private int tableKeptIn = -1;
    /** The count of deaths in which it last said that it takes its table along for the kit's iron (F-25c4gz): once a life. */
    private int tableAlongSaidIn = -1;
    private long shieldWoodAgainAt;
    /** The last task given for that wood: its refusals count toward the end of it (F-25c4gy). */
    private PortalRunCampaign.Task shieldLogs;

    /**
     * In plain terms: with trees close by, the shield's wood before its iron, so that the shield is made where the iron is smelted.
     *
     * Technical: F-25c4gy. {@link PortalRunPlanner#shieldWood} says whether and how much, {@link ShieldWood} when it may begin and when it
     * ends. Nothing of {@link KitHold}: asked wherever Prepare wants a shield. With no log to go to it is not begun, or over.
     */
    private Optional<PortalRunCampaign.Task> woodBeforeIron(NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        long now = player.getServerWorld().getServer().getTicks();
        shieldWood.life(campaign.deaths());
        boolean active = shieldWood.active();
        long left = campaign.dayLeft(player);
        // What costs least first: its try over, or no time to begin, and nothing else is looked at.
        if (!shieldWood.open() || !active && (left < ShieldWood.DAY_LEFT || now < shieldWoodAgainAt || PortalRunCampaign.underground(player))) return Optional.empty();
        var wood = campaign.shieldWood(body);
        Optional<PortalRunCampaign.Task> logs = Optional.empty();
        if (active ? wood.lacks() : wood.near()) {
            if (!active) shieldWoodFrom = player.getBlockPos().toImmutable();
            logs = campaign.shieldLogs(body, policy, shieldWoodFrom).filter(given -> !campaign.setAside(given));
            // No log it could go to: not begun, and not asked again at once.
            if (!active && logs.isEmpty()) shieldWoodAgainAt = now + ShieldWood.AGAIN;
        }
        var verdict = shieldWood.pass(now, campaign.deaths(), active ? wood.lacks() : logs.isPresent(), left > 0, left);
        switch (verdict) {
            case BEGINS -> KindredMod.LOGGER.info("F-25c4gy: {} at {} takes the wood for its shield before the iron: {} planks' worth held, {} wanted, a tree {} off, {} ticks of day left (tick {})",
                        player.getName().getString(), player.getBlockPos().toShortString(), wood.held(), wood.wanted(), wood.treeOff(), left, now);
            case DONE -> KindredMod.LOGGER.info("F-25c4gy: {} at {} has the wood for its shield, {} planks' worth, {} ticks on: now the iron (tick {})", player.getName().getString(),
                    player.getBlockPos().toShortString(), wood.held(), shieldWood.spent(now), now);
            case WITHOUT -> KindredMod.LOGGER.info("F-25c4gy: {} at {} leaves the wood for its shield after {} ticks, {} walk(s) refused, {} planks' worth held: the iron without it (tick {})",
                    player.getName().getString(), player.getBlockPos().toShortString(), shieldWood.spent(now), shieldWood.refusals(), wood.held(), now);
            default -> { }
        }
        if (verdict != ShieldWood.Verdict.BEGINS && verdict != ShieldWood.Verdict.FIRST) return Optional.empty();
        if (logs.isEmpty()) {
            long spent = shieldWood.spent(now);
            boolean over = shieldWood.end();
            if (!over) shieldWoodAgainAt = now + ShieldWood.AGAIN;
            KindredMod.LOGGER.info("F-25c4gy: {} at {} has no log left to go to, {} planks' worth held after {} ticks: {} (tick {})", player.getName().getString(),
                    player.getBlockPos().toShortString(), wood.held(), spent, over ? "the iron without it" : "carried off by a walk begun before, not a try", now);
        }
        shieldLogs = logs.orElse(null);
        return logs;
    }

    /**
     * What its furnace has finished, taken out before Prepare spends iron ({@link PortalRunPlanner#smeltedFirst}, F-25c6k7b): the
     * snapshot counts it as held, and neither the craft nor its makings take it out. In the Overworld only, as they are.
     */
    private Optional<PortalRunCampaign.Task> smeltedFirst(StrongholdRunPlanner.Step step, PortalRunSnapshot p, NativePlayerBody body,
                                                          EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        if (step.stage() != StrongholdRunPlanner.Stage.PREPARE || !overworld(player)) return Optional.empty();
        // Iron only, and not while it is set aside: with no room in its pack the furnace refuses it, and after three refusals the
        // craft and its makings have their turn.
        var task = PortalRunPlanner.smeltedFirst(p, step.item()).filter(take -> campaign.ironFinishedNear(player))
                .flatMap(take -> campaign.realize(take, p, body, policy)).filter(take -> !campaign.setAside(take));
        long now = player.getServerWorld().getTime();
        if (task.isPresent() && now - smeltedSaidAt >= 20) {
            smeltedSaidAt = now;
            KindredMod.LOGGER.info("{}: the {} smelted taken out before its {}: {} (F-25c6k7b)", player.getName().getString(), p.furnaceOutput(),
                    step.item(), task.get().label());
        }
        return task;
    }

    /** When its line for iron taken out first was last said: at most once a second (F-25c6k7b). */
    private long smeltedSaidAt = Long.MIN_VALUE / 2;

    /** The feet's Y when the spare pickaxe's stone began to be gathered, held for the whole gather; null for none (F-25c6j5). */
    private Integer spareGatherFloor;

    private int spareFloor(ServerPlayerEntity player) {
        if (spareGatherFloor == null) spareGatherFloor = player.getBlockY();
        return spareGatherFloor;
    }

    private static boolean climbs(PortalRunCampaign.Task task) { return task.label().startsWith("Climb "); }

    /** At or below this food, with nothing to eat, stocking up is left to the trip's own hold for food at any stage (F-25c6j1). */
    static final int HUNGRY_CROSSING = 6;
    /** How long its look for food is let be once its climb out gains no height (F-25c4ea1). */
    private static final int CLIMB_RESTS = 1200;
    /** Daylight on end with nothing gained, and the hold is given up (F-25c4ea1). */
    private static final int NOTHING_GAINED = 1800;
    /**
     * The hold's look for food last given, and the one running now, begun since its last meal (F-25c4ea1); its food bar on the last pass, what it held to eat then,
     * and what it has eaten in this hold.
     */
    private PortalRunCampaign.Task heldLook, runningLook;
    private String heldToEat = "", heldAte = "";
    private int heldFood = -1;
    /** The hold's clocks (F-25c4ea1): a whole day's light. */
    private final CrossingHold crossingHold = new CrossingHold(CrossingHold.LIGHT, NOTHING_GAINED, FollowUps.IDLE_TICKS, CLIMB_RESTS);
    /** When a held line was last said, at most one a second (F-25c6j1). */
    private long crossingSaidAt = -1;
    /** This hold given up: the crossing goes on without food, until it is through or fed (F-25c4ea1). */
    private boolean crossingHoldOver;
    /** ...and that hold was the one to heal, low with a rod and food in its bag (F-25c6i8): food does not clear it, being healed does. */
    private boolean healingHoldOver;
    /** Let through hungry after a whole day held (F-25c4ea1), until it is fed or home. */
    private boolean letInHungry;
    private final HungryTrip hungryTrip = new HungryTrip();
    private boolean hungryHomeSaid, hungryRestSaid;

    /** Its crossing is held for food, now or at its next pass (F-25c4ea1): the food floor and the stocking up leave the look for food to it. */
    boolean holdsCrossing(int edibleFood, int foodLevel) {
        return edibleFood == 0 && (foodLevel <= HUNGRY_CROSSING || stage == StrongholdRunPlanner.Stage.NETHER && !crossingHoldOver);
    }

    /** The food floor's own look at this hold (F-25c4ea3), where it began, and how far out it has been. */
    private final OwnLook ownLook = new OwnLook();
    private BlockPos ownLookFrom = BlockPos.ORIGIN;
    private double ownLookFar;

    boolean ownLookOver() { return ownLook.over(); }

    /**
     * The floor's own look for animals has the player at a crossing held for food (F-25c4ea3), alone, before the hold's: {@code task} is its step. The hold's clock runs
     * meanwhile, by the same gains; run out, the hold is given up as ever, and it goes through once this look has ended.
     */
    private void ownLook(ServerPlayerEntity player, StrongholdRunSnapshot s, PortalRunSnapshot p, PortalRunCampaign.Task task) {
        if (!overworld(player) || !campaign.ownLookFirst(player, p) || !crossingHeld(player, s.edibleFood() == 0, s.carriesRod(), s.hurt())) return;
        long now = campaign.lastTick();
        BlockPos feet = player.getBlockPos();
        if (ownLook.step(now)) {
            ownLookFrom = feet.toImmutable();
            ownLookFar = 0;
            KindredMod.LOGGER.info("F-25c4ea3: {} held at its crossing with nothing to eat (food {}): its own look first{}, from {}: {}", player.getName().getString(),
                    s.foodLevel(), ownLook.begun() > 1 ? " again" : "", feet.toShortString(), task.label());
        }
        ownLookFar = Math.max(ownLookFar, Math.hypot(feet.getX() - ownLookFrom.getX(), feet.getZ() - ownLookFrom.getZ()));
        String why = crossingHold.pass(now, player.getServerWorld().getTimeOfDay(), player.getBlockY(), CrossingHold.Step.OTHER,
                holdGains(player, s, p, PortalRunCampaign.position(task.args())));
        if (why == null) return;
        crossingHoldOver = true;
        endHold(player, s, "let through hungry, " + why + ", once its own look has ended");
    }

    /** Its own look at this hold over (F-25c4ea3), or for now ({@link OwnLook}): said. */
    private void ownLookEnds(ServerPlayerEntity player, String why) {
        boolean on = ownLook.on();
        long ticks = ownLook.ticks(campaign.lastTick());
        ownLook.ends();
        if (on) KindredMod.LOGGER.info("F-25c4ea3: {}'s own look over after {} ticks, {} blocks out at the farthest, at {}: {}{}", player.getName().getString(), ticks, (int) ownLookFar,
                player.getBlockPos().toShortString(), why, ownLook.over() ? "; the hold's look from here on" : "");
    }

    /** Low with a rod in its bag (F-25c6i8). */
    private static boolean lowWithRod(ServerPlayerEntity player, boolean rod) { return rod && player.getHealth() < PortalRunCampaign.HURT_SPELL_END; }

    /**
     * Whether its way through to the Nether is held at home, asked alike by the hold ({@link #crossingFood}) and by the night's bed
     * ({@link #crossingComesFirst}): with nothing to eat, or {@code hurt} and low with a {@code rod} in its bag (F-25c6i8), and not given up.
     */
    private boolean crossingHeld(ServerPlayerEntity player, boolean nothingToEat, boolean rod, boolean hurt) {
        return !crossingHoldOver && (nothingToEat || hurt && lowWithRod(player, rod));
    }

    /** A blaze fight of its own is under way. */
    private boolean fightsBlaze() { return runningOnward != null && "Fight blaze".equals(runningOnward.label()); }

    CrossingHold crossingHoldForFixtures() { return crossingHold; }

    /** Whose hold it is, for the lines said without a player at hand, and what it last said it keeps. */
    private String holdWho = "", keptMealSaid = "";

    /** Whether its meal is kept for the way through ({@link CrossingHold#keepsMeal}), said once for each thing it keeps in a hold (F-25c4ea1). */
    boolean keepsMeal(ServerPlayerEntity player) {
        if (!overworld(player) || !crossingHold.keepsMeal(player.getHungerManager().getFoodLevel(), player.getHealth() < player.getMaxHealth())) return false;
        String held = PortalRunCampaign.foodHeld(player);
        if (!held.equals(keptMealSaid)) KindredMod.LOGGER.info("F-25c4ea1: {} keeps its {} for the way through, food {}, {} ticks held", player.getName().getString(), held,
                player.getHungerManager().getFoodLevel(), crossingHold.ticks());
        keptMealSaid = held;
        return true;
    }

    /**
     * Once a pass (F-25c4ea1). In the Nether with nothing to eat and too little food to heal: home for food, at whatever health
     * ({@link HungryTrip}); a blaze fight under way is finished first. Its hold's end, once out of the Overworld.
     */
    private boolean hungryHome(ServerPlayerEntity player, StrongholdRunSnapshot s) {
        if (heldFood >= 0 && s.foodLevel() > heldFood && crossingHold.held()) {
            crossingHold.ate(s.foodLevel());
            runningLook = null; // Begun before the meal.
            heldAte += (heldAte.isEmpty() ? "" : ", ") + heldToEat + " (food " + heldFood + " to " + s.foodLevel() + ")";
        }
        heldFood = s.foodLevel();
        holdWho = player.getName().getString();
        if (s.edibleFood() > 0) heldToEat = PortalRunCampaign.foodHeld(player);
        if (overworld(player)) {
            letInHungry = false;
            // Fed, a hold given up is forgotten; one to heal, given up with food in its bag, only once it is healed: it would begin again at once.
            if (healingHoldOver ? player.getHealth() >= PortalRunCampaign.HURT_SPELL_END : s.edibleFood() > 0) crossingHoldOver = healingHoldOver = false;
            hungryHomeSaid = false;
            return false;
        }
        endHold(player, s, s.edibleFood() > 0 ? "through with food" : "out of the Overworld");
        if (crossingHoldOver) letInHungry = true;
        crossingHoldOver = healingHoldOver = false;
        if (s.edibleFood() > 0) letInHungry = false;
        long now = campaign.lastTick();
        BlockPos feet = player.getBlockPos();
        boolean sign = nether(player) && s.edibleFood() == 0 && s.foodLevel() < StrongholdRunPlanner.STARVING_BELOW && !player.getAbilities().creativeMode;
        double off = netherPortal == null ? -1 : Math.sqrt(feet.getSquaredDistance(netherPortal));
        boolean home = hungryTrip.home(now, sign && !fightsBlaze(), letInHungry, s.foodLevel(), off);
        if (home && !hungryHomeSaid) {
            hungryHomeSaid = true;
            KindredMod.LOGGER.info("{} goes home for food: nothing to eat, food {}, {} health, its portal {} off{} (F-25c4ea1)", player.getName().getString(), s.foodLevel(),
                    String.format(Locale.ROOT, "%.1f", player.getHealth()), Math.round(off), letInHungry ? ", let in hungry" : "");
        }
        boolean rests = hungryTrip.resting(now);
        if (rests && !hungryRestSaid) {
            hungryHomeSaid = false;
            KindredMod.LOGGER.info("{} gets no nearer home, {} off after {} ticks: back to its work for {} (F-25c4ea1)", player.getName().getString(), Math.round(off),
                    HungryTrip.STALLED, HungryTrip.REST);
        }
        hungryRestSaid = rests;
        return home;
    }

    /** The line at a hold's end (F-25c4ea1): how long, how much by day, how much with no task, and how it ended. */
    private void endHold(ServerPlayerEntity player, StrongholdRunSnapshot s, String how) {
        if (!crossingHold.held()) return;
        KindredMod.LOGGER.info("{} crossing held {} ticks, {} by day, {} with no task; ended: {}; food {}, {} to eat, ate {} (F-25c4ea1)", player.getName().getString(), crossingHold.ticks(),
                crossingHold.lit(), crossingHold.idled(), how, s.foodLevel(), s.edibleFood(), heldAte.isEmpty() ? "nothing" : heldAte);
        heldAte = keptMealSaid = "";
        heldLook = runningLook = null;
        crossingHold.reset();
        ownLook.reset();
        lowIdleSince = -1;
        holdGains.reset();
    }

    /** Since when a hold low with a rod has had no step toward food and could not heal, or -1 (F-25c6i8). */
    private long lowIdleSince = -1;
    private final HoldGains holdGains = new HoldGains();
    /** When its last line of a gain was said, at most one a second. */
    private long gainSaidAt = Long.MIN_VALUE / 2;

    /** Whether its hold has gained anything since its last pass ({@link HoldGains}): of its bag, food and what a shield and iron armour are made of, never stone. */
    private boolean holdGains(ServerPlayerEntity player, StrongholdRunSnapshot s, PortalRunSnapshot p, BlockPos target) {
        int[] wanted = {s.foodPoints(), 4 * p.logs() + p.planks(), p.coal(), p.rawIron() + p.ironIngots() + p.furnaceOutput(), s.shields(), s.armorPieces(), s.swordTier(),
                // Its health too, low with a rod in its bag: that hold is for healing (F-25c6i8), and each point is a gain once.
                s.carriesRod() ? (int) player.getHealth() : 0};
        BlockPos feet = player.getBlockPos();
        String gain = holdGains.gained(wanted, feet.getX(), feet.getY(), feet.getZ(),
                player.isOnGround() || player.isClimbing() || player.isTouchingWater(), target == null ? null : new int[] {target.getX(), target.getY(), target.getZ()});
        if (gain != null && campaign.lastTick() - gainSaidAt >= 20) {
            gainSaidAt = campaign.lastTick();
            KindredMod.LOGGER.info("{} crossing held: gained, {}, {} ticks in, at {}{} (F-25c4ea1)", player.getName().getString(), gain, crossingHold.ticks(), feet.toShortString(),
                    target == null ? "" : ", on its way to " + target.toShortString());
        }
        return gain != null;
    }

    /**
     * Not through to the Nether with nothing to eat (F-25c4ea1; F-25c6j1 at food {@value #HUNGRY_CROSSING} or less): in the Overworld, on the step that goes
     * through to the Nether (not the way back), food first, decided before the walk into the portal and its wait there. The step is the
     * trip's own: an animal in sight hunted, or a fish with its own rod; else its look for food, with that look's climb out and its
     * held climb ({@code SEEK_FOOD}). With none, the rest of its preparations ({@link StrongholdRunPlanner#whileHeld}); with
     * nothing at all it waits a moment where it is. Given up after a whole day's light held, or {@value #NOTHING_GAINED} ticks
     * of daylight on end with nothing gained ({@link CrossingHold}); then it goes through.
     */
    private Optional<PortalRunCampaign.Task> crossingFood(StrongholdRunPlanner.Step step, StrongholdRunSnapshot s, PortalRunSnapshot p,
                                                         NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        // Nor low with a rod in its bag (F-25c6i8), with nothing to eat or not yet healed of being badly hurt: over there it
        // would come straight back.
        boolean lowWithRod = lowWithRod(player, s.carriesRod()), heals = lowWithRod && s.hurt() && s.edibleFood() > 0;
        if (!overworld(player) || step.stage() != StrongholdRunPlanner.Stage.NETHER || crossingHoldOver) return Optional.empty();
        long now = campaign.lastTick();
        // Something to eat: through with it, unless it has yet to heal. The hold is over once it is through; eaten on the way, it is held on.
        if (!crossingHeld(player, s.edibleFood() == 0, s.carriesRod(), s.hurt())) {
            if (crossingHold.held()) crossingHold.pass(now, player.getServerWorld().getTimeOfDay(), player.getBlockY(), CrossingHold.Step.WORK, holdGains(player, s, p, null));
            return Optional.empty();
        }
        // Its own look first (F-25c4ea3), and this pass it gave nothing: over once that lasts, in the air or between two steps only a wait. Never by turns with the hold's.
        if (campaign.ownLookFirst(player, p)) {
            if (ownLook.waits(now)) return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), "Look for food before going through"));
            ownLookEnds(player, "it gives no step");
        } else if (ownLook.on()) {
            ownLookEnds(player, "spent, or not to be had now");
        }
        // First, food: game in sight, else the look for some. It has food: a wait while it eats and heals (F-25c6i8).
        Optional<PortalRunCampaign.Task> task = heals ? Optional.empty() : shared(PortalRunPlanner.Action.HUNT, "", step, p, body, policy);
        // Its bag empty again after a meal in this hold, no game in sight and none to be got by looking: through, whatever its bar over six (the lead's ruling).
        if (task.isEmpty() && !lowWithRod && crossingHold.fedEnough(s.foodLevel())) {
            crossingHoldOver = true;
            endHold(player, s, "let through hungry, its meal eaten and " + (s.foodLevel() <= CrossingHold.BURNT_TO ? "its bar burnt down again" : "a look since found no more"));
            return Optional.empty();
        }
        if (task.isEmpty() && !heals && crossingHold.looks(now)) {
            task = shared(PortalRunPlanner.Action.SEEK_FOOD, "", step, p, body, policy);
            if (task.isPresent() && task.get().label().startsWith("Explore ")) heldLook = task.get();
        }
        // SEEK_FOOD's climb out is a step toward food only while it gains height (CrossingHold).
        // Healing is a step too while it can (F-25c6i8).
        var kind = task.isEmpty() && lowWithRod && (heals || s.foodLevel() >= StrongholdRunPlanner.STARVING_BELOW) ? CrossingHold.Step.OTHER
                : task.isEmpty() ? CrossingHold.Step.NONE
                : climbs(task.get()) ? CrossingHold.Step.CLIMB : CrossingHold.Step.OTHER;
        // Second, and only once the look for food has ended or failed ({@link CrossingHold#works}), its other work, for one turn; then the look is asked again.
        if (!lowWithRod && crossingHold.works(now, task.isPresent())) { // Not low with a rod: it heals, no digging for iron on ten health.
            for (var other : StrongholdRunPlanner.whileHeld(s, provisions)) {
                // A climb out for its makings is no better than one for food: let be as long, and nothing to do while it gains no height.
                task = realize(other, s, p, body, policy).filter(t -> crossingHold.looks(now) || !climbs(t));
                if (task.isPresent()) {
                    kind = climbs(task.get()) ? CrossingHold.Step.CLIMB : CrossingHold.Step.WORK;
                    break;
                }
            }
            // Nothing of that either, by night and deep: up toward the food meanwhile (F-25c4ea5). A climb that gains no height rests as by day.
            if (task.isEmpty() && crossingHold.looks(now)) {
                task = campaign.climbsForHeldFood(body);
                if (task.isPresent()) kind = climbs(task.get()) ? CrossingHold.Step.NIGHT_CLIMB : CrossingHold.Step.OTHER;
            }
        }
        String why = crossingHold.pass(now, player.getServerWorld().getTimeOfDay(), player.getBlockY(), kind,
                holdGains(player, s, p, task.map(t -> PortalRunCampaign.position(t.args())).orElse(null)));
        // That one is given up as before too: no step toward food, and not healing, for the trip's own idle clock.
        if (kind != CrossingHold.Step.NONE || !lowWithRod) lowIdleSince = -1;
        else if (lowIdleSince < 0) lowIdleSince = now;
        else if (why == null && now - lowIdleSince >= FollowUps.IDLE_TICKS) why = "no step toward food in " + FollowUps.IDLE_TICKS + " ticks";
        var hunger = player.getHungerManager();
        String saturation = String.format(Locale.ROOT, "%.1f", hunger.getSaturationLevel());
        if (why != null) {
            crossingHoldOver = true;
            healingHoldOver = heals;
            cameLow = lowWithRod;
            endHold(player, s, "let through " + (heals ? "low, " : "hungry, ") + why);
            KindredMod.LOGGER.info("{} crossing held: given up, {}; goes through at food {}, saturation {} (F-25c6j1)",
                    player.getName().getString(), why, hunger.getFoodLevel(), saturation);
            return Optional.empty();
        }
        var given = task.orElseGet(() -> new PortalRunCampaign.Task("native_wait", Map.of("seconds", "2"),
                heals ? "Heal before going back through with its rods" : "Look for food before going through"));
        if (crossingSaidAt < 0 || now - crossingSaidAt >= 20) {
            crossingSaidAt = now;
            if (lowWithRod) KindredMod.LOGGER.info("F-25c6i8: {} not back through yet, {} with a rod in its bag: {} health, food {}, {} to eat: {}",
                    player.getName().getString(), s.hurt() ? "badly hurt" : "low", String.format(Locale.ROOT, "%.1f", player.getHealth()),
                    s.foodLevel(), s.edibleFood(), given.label());
            else KindredMod.LOGGER.info("{} crossing held: nothing to eat (food {}, saturation {}): {} (F-25c6j1)",
                    player.getName().getString(), hunger.getFoodLevel(), saturation, given.label());
        }
        return Optional.of(given);
    }

    /** Nearer than this, the walk into the portal is asked for as one walk; farther, a leg at a time (F-35c). */
    private static final int PORTAL_NEAR = 6;
    /** How near its lit portal it cooks its raw meat before it goes through (F-25c4ea2). */
    private static final int COOKS_WITHIN = 16;
    /** The longest leg of a walk to a far portal, well inside what one route goes (160). */
    static final int PORTAL_LEG = 96;
    static final String TO_PORTAL = "Walk to the portal";
    static final String WAY_TO_PORTAL = "Make a way to the portal";
    /** The walk to the portal or the way made to it, whichever it has begun, kept to (F-35c2). */
    private final dev.kindred.core.route.KeptWay keptWay = new dev.kindred.core.route.KeptWay();
    /** The made way's step last given: given again while it runs, not planned again. */
    private PortalRunCampaign.Task madeStep;
    private long keptWaySaid = Long.MIN_VALUE / 2;
    /** The climb out from where neither was found, kept to (F-35c3), and the tick it last found neither. */
    private final dev.kindred.core.route.KeptClimb keptClimb = new dev.kindred.core.route.KeptClimb();
    private long noWayAt = Long.MIN_VALUE / 2;
    /** Whose climb it is, for its lines. */
    private String climber;

    /** The campaign's climb "to find another way" at tick {@code now}: a step of it given at {@code feet}, or none to give (F-35c3). */
    void climbsOut(BlockPos feet, boolean given, long now) {
        if (!given) keptClimb.refused();
        else if (noWayAt == now) keptClimb.step(NativeNavigator.cell(feet), now);
        tellClimb(feet);
    }

    /** When a way back down into its pit was last refused it with walls still round it: no climb is kept then, and the campaign is to give it one (F-35c3). */
    private long climbsOnAt = Long.MIN_VALUE / 2;

    boolean climbsOn(long now) { return climbsOnAt == now; }

    /** Whether a climb out is kept to (F-35c3). */
    boolean climbing() { return keptClimb.held(); }

    /** Neither underground nor below a rim nor walled in, the campaign asks for no climb: one kept is over, and up (F-35c3). Whether one was. */
    boolean climbedIntoTheOpen(BlockPos feet) {
        boolean was = keptClimb.open();
        tellClimb(feet);
        return was;
    }

    /** Whether {@code landing} is the bottom it has just climbed out of (F-35c3): no place to jump down to, for a while. Said once a climb. */
    boolean climbedOutOf(BlockPos landing, BlockPos feet) {
        if (!keptClimb.from(NativeNavigator.cell(landing), campaign.lastTick())) return false;
        if (keptClimb.tellJump()) KindredMod.LOGGER.info("F-35c3: {} doesn't jump down from {} to {}, the bottom it climbed out of", climber, feet.toShortString(), landing.toShortString());
        return true;
    }

    /** A climb begun to be kept to, and one ended and why: said once each, as deaths are read by such lines (F-35c3). */
    private void tellClimb(BlockPos feet) {
        String who = climber == null ? "?" : climber, at = feet == null ? "its death" : feet.toShortString();
        if (keptClimb.tellBegun()) KindredMod.LOGGER.info("F-35c3: {} keeps to its climb out from {}, for {} up", who, at, keptClimb.far());
        var ended = keptClimb.tellEnded();
        if (ended != null) KindredMod.LOGGER.info("F-35c3: {}'s climb out ends at {}: {}", who, at, ended);
    }
    /** The step through this portal entry has been logged (F-25c6j): once an entry, cleared on stepping out. */
    private boolean stepThroughLogged;
    /**
     * A portal this far below the feet or more, with no way down to it made, is dug down to (F-25c6k): past the walk into
     * it ({@link #PORTAL_NEAR}). On e40c8's 8675309 and 606 the portal was 97 down.
     */
    static final int PORTAL_FAR_BELOW = 7;
    /** ...and at most this far off across, so the portal is under the player rather than off beyond the hills (F-25c6k). */
    static final int PORTAL_BELOW_ACROSS = 12;
    static final String DIG_TO_PORTAL = "Dig down to the portal";
    /** The dig down to a portal below it in the Nether, and how far above it that begins (F-25c6n24). */
    static final String DOWN_IN_THE_NETHER = "Dig down to its portal in the Nether";
    static final int NETHER_ABOVE = 2;
    /** Refusals of the dig down to one portal before it is given up for that portal (F-25c6k). */
    static final int MAX_DESCENT_REFUSALS = 2;
    /** Ways made into the portal after a descent that gain nothing, before that way is given up for the descent (F-25c6k). */
    static final int MAX_MADE_WAY_INTO = 3;
    /**
     * The portal the walk's, the made way's and the descent's memory below is about (F-25c6k): another portal, and it is
     * all forgotten, so nothing learned toward one portal acts toward another.
     */
    private BlockPos approachPortal;
    /** How far off the portal was when a way to it was last made, or -1: the next made way that gains nothing is futile (F-25c6k). */
    private double madeWayFrom = -1;
    /** The portal it is digging down to, or null when it is not (F-25c6k); with the dimension and where it began. */
    private BlockPos descentPortal;
    private net.minecraft.registry.RegistryKey<World> descentDimension;
    private BlockPos descentStart;
    private String descentWho;
    /**
     * The heading its staircases dug along before this descent turned them round the portal (F-25c6k): put back when the
     * descent ends, however it ends, so the stronghold's own descent and every later dig go on as they would have.
     */
    private Direction headingBeforeDescent;
    /** Its digs down to {@link #approachPortal} refused, and whether that portal's descent is given up (F-25c6k). */
    private int descentRefusals;
    private boolean descentGivenUp;
    /**
     * The dry cell it goes back to, to begin its dig down to {@link #approachPortal} from (F-25c6k4), or null; how far off
     * it was as it last set out for it, and its misses in a row since it last set out nearer. {@link #descentFromDry}: the open descent began there.
     */
    private BlockPos dryStart;
    private String dryStartWho;
    private final dev.kindred.core.route.WalkTries dryStartWalks = new dev.kindred.core.route.WalkTries(1);
    private boolean descentFromDry;
    /** Its walk to {@link #approachPortal}, and whether it makes for the portal's column at its own height now (F-25c6k5). */
    private final dev.kindred.core.route.WalkClock walkClock = new dev.kindred.core.route.WalkClock();
    /** A block being broken now, which pauses that clock, and what it was last given to do, for its line. */
    private boolean breaking;
    private String lastLegTask = "nothing yet";
    private boolean atHeight;
    /** The portal it fetches wood for, before its dig down to it (F-25c6k6), or null; since when; and what its budget said last. */
    private BlockPos woodFor;
    /** Where that trip began (F-25c6k6a): what is near is near there, not wherever it has got to. */
    private BlockPos woodFrom;
    /** Its bound: no wood to be found, it digs with the pickaxe it has. */
    private final dev.kindred.core.survival.WoodSearch woodSearch = new dev.kindred.core.survival.WoodSearch();
    /** The portal that search is for. Not {@link #approachPortal}, which {@link #noHeadway} forgets every 3,600 ticks: with it the bound was never come to. */
    private BlockPos woodSearchFor;
    private String budgetSaid = "";
    /** Dry starts tried for {@link #approachPortal}, never chosen again for it (F-25c6k4). */
    private final Set<dev.kindred.core.route.Cell> dryStartsSpent = new HashSet<>();
    /** The portal it has said why it chose no dry start for (F-25c6k21): once a portal, though {@link #noHeadway} forgets {@link #approachPortal}. */
    private BlockPos noDryStartSaid;
    static final String TO_DRY_START = "Back to dry ground to dig down to the portal";
    /**
     * The portal its farther starts are for (F-25c6k24, {@link dev.kindred.core.route.WaterMarks}), how many of them have failed, and
     * whether the next is due: from a dig that broke into water until one is down at the portal's level, or all are spent.
     */
    private BlockPos farPortal;
    private int farFailed;
    private boolean farDue;
    /** {@link #dryStart} is a farther one, and the column its staircase winds round; the open descent's, or null round the portal. */
    private BlockPos farShaft, descentShaft;
    /** Farther starts tried for {@link #farPortal}: none near one again. */
    private final Set<dev.kindred.core.route.Cell> farTried = new HashSet<>();
    /** Its walk away from the water, with no dry ground it stood on far enough off: how clear it was, and its misses in a row. */
    private final dev.kindred.core.route.WalkTries awayWalks = new dev.kindred.core.route.WalkTries(2);
    /** Gone aside from a cave's ceiling on its way down: which way, from where, the ways tried there, and how often. */
    private Direction asideWay;
    private BlockPos asideFrom;
    private int asideTurns, asides;
    /** Aside from places where mobs beat it (F-25c6k20): how many cells, or 0 from a ceiling; how often this dig, and the ways refused. */
    private int asideNeed, dangerAsides;
    /** Gone aside from a danger: the column its dig makes for again on the way down, and how far off that was then (F-25c6k20a); or null. */
    private BlockPos asideHome;
    private double asideHomeFrom;
    private final Set<dev.kindred.core.route.Side> asideRefused = java.util.EnumSet.noneOf(dev.kindred.core.route.Side.class);
    /** The portal whose dig waits for a danger to lapse, aside refused too, and the tick it is asked again. */
    private BlockPos dangerFor;
    private long dangerUntil;
    /** The portal it goes across to at its level, a farther start's way down done; the foot of that way, where alone it rests first, and for how long. */
    private BlockPos farAcross, farFoot;
    /** The portal in the Nether it is digging down to, while it is; and the last such, till it is in a portal or makes for another (F-25c6n24). */
    private BlockPos netherDown, netherDownFor;
    /** How far across from that portal the dig first began, or the nearest it has dug since; and the lowest it has been, dug or not, since it began. */
    private double netherDownFrom;
    private int netherDownLow;
    /** How often in a row it ended no lower than before; and till when it is left alone for that. */
    private int netherDownNoLower;
    private long netherDownRestsUntil;
    static final int NETHER_DOWN_RESTS = 1200;
    /** Whether it has dug or stepped since it was last begun; the column it stands in and the one before it; and the digger's heading before it. */
    private boolean netherDownStepped;
    private BlockPos netherDownAt, netherDownLast;
    private Direction netherDownBefore;
    /** The column its stair winds round, the portal's till it has gone aside; its way aside through the rock, where that began, and how many this dig. */
    private BlockPos netherDownRound, netherAsideFrom;
    private Direction netherAsideWay;
    private int netherAsides;
    private boolean netherAsideSaid;
    static final String ACROSS_IN_THE_NETHER = "Across to its portal in the Nether at its level";
    static final String ASIDE_IN_THE_NETHER = "Aside to dig down to its portal in the Nether";
    private boolean netherDownSaid;
    private double farAcrossFrom;
    private int farRested;
    /** Where the dig that last failed began: up its own stairs to there before it sets out for the next start; and the walks there that failed. */
    private BlockPos farVia;
    private final dev.kindred.core.route.WalkTries farViaWalks = new dev.kindred.core.route.WalkTries(1);
    private boolean farViaClimbSaid;
    private String farWho = "?";
    /** Of {@link #farFailed}, those it never stood at, and their starts: tried again after a move elsewhere (F-25c6k24d). */
    private int farUnstood;
    private final Set<dev.kindred.core.route.Cell> farUnreached = new HashSet<>();
    /** The farther start last dug down from and its staircase's column: begun at again when its way was left and not refused, at most {@link #MAX_AGAIN} times. */
    private BlockPos farTop, farTopShaft;
    private boolean farAgain;
    private int farAgains;
    static final String UP_ITS_STAIRS = "Back up its own stairs to dig down to the portal elsewhere";
    /** Up out of that hole by a climb, where its stairs are not to be walked (F-25c6k24d). */
    static final String OUT_OF_ITS_HOLE = "Climb out of its dig to dig down to the portal elsewhere";
    static final String AWAY_FROM_WATER = "Away from the water to dig down to the portal";
    static final String FAR_REST = "Rest before the way across to the portal";
    static final String FAR_ACROSS = "Across to the portal at its level";
    /** So often is one farther start begun at again. */
    private static final int MAX_AGAIN = 3;
    /** Cells aside from a ceiling, and at most this often a start. */
    static final int ASIDE_CELLS = 8, MAX_ASIDES = 4;
    /** Health it goes across in the dark with, rested for at most this many seconds. */
    private static final int FAR_HEALTH = 14, FAR_REST_SECONDS = 60;
    /**
     * Walks to a dry start in a row that did not get there or set out no nearer than the last, before it is given up as not
     * got back to (F-25c6k4). Counted as a walk is dispatched or ends, not as the goal is asked: asked several times while
     * one walk is under way, and the walk under way as the start is chosen, toward the portal, is first let end.
     */
    static final int MAX_DRY_START_MISSES = 3;
    /**
     * Dug down to its portal's level (F-25c6k): the stair's foot is in the rock beside the portal's chamber, so a walk into
     * it that gains nothing is followed by a way made into it, across, as the made way digs. -1 when not, else how far off
     * the portal was when the walk into it was last asked for, or 0 before the first.
     */
    private double dugToPortalWalkFrom = -1;
    /**
     * Its way into the portal after a descent (F-25c6k): whether it is making one now (step on step, while the plan gives
     * steps), how many it has begun since the descent, and whether the first was logged.
     */
    private boolean makingWayInto;
    private int madeWaysInto;
    /**
     * A way made into its portal because the walk in was refused from beside it (F-25c6j7), and how many of those since it
     * last came near the portal: at most {@link #MAX_MADE_WAY_INTO}, then the walk alone until it has been away.
     */
    private boolean refusedWalkIn;
    private int refusedWaysInto;
    /**
     * A look at a way into its portal while in the air (F-25c6k18): the planner answers nothing there, which is not "no way".
     * On e40c12 20261030's ground 24 of 24 such ways ended in the air, three on one step up, and it climbed about beside its
     * portal for up to 3,900 ticks. The step the way was given stands until it lands, {@link AirHold#LANDS_WITHIN} at most.
     */
    private final dev.kindred.core.route.AirHold airHold = new dev.kindred.core.route.AirHold();
    private PortalRunCampaign.Task wayIntoStep;
    private boolean wayHeldSaid;
    /** A way into its portal once begun is kept to this far off, its own first step up out of a stair's foot with it (F-25c6k18). */
    private static final int WAY_INTO_KEPT = 8;
    private boolean madeWayIntoLogged;

    /** When that way last gave a step, for how long after it still counts as under way, and whether flint left on it was said (F-25c6k24e). */
    private long wayIntoAt = Long.MIN_VALUE / 2;
    static final int WAY_INTO_GOES_ON = 100;
    private boolean flintLeftSaid;

    /**
     * In plain terms: a player digging its way into its lit portal does not turn aside for flint that fell out of the gravel.
     *
     * Technical: F-25c6k24e. In CI's four red plays of {@code NativeWayInGameTests} two to five steps for flint on this way put it past its time:
     * waits for it to fall, walks refused, walks done. It lay in the way's own cells, where it is picked up in passing. Lit as far as the player
     * knows: not one it sees is out. Whether {@code drop} is left.
     */
    boolean leavesFlint(ServerPlayerEntity player, BlockPos drop) {
        BlockPos portal = overworld(player) ? overworldPortal : nether(player) ? netherPortal : null, feet = player.getBlockPos();
        if (portal == null || campaign.lastTick() - wayIntoAt > WAY_INTO_GOES_ON || !portal.isWithinDistance(feet, WAY_INTO_KEPT)
                || PortalRunCampaign.portalSeenGone(player, portal)) return false;
        if (!flintLeftSaid) KindredMod.LOGGER.info("F-25c6k24e: {} leaves the flint at {} lying: it makes its way into its portal at {}", player.getName().getString(),
                drop.toShortString(), portal.toShortString());
        flintLeftSaid = true;
        return true;
    }

    /**
     * Into the portal and stand in it until it takes the player across. A portal far off or deep (cast at the lava's
     * level, the player on the surface) is walked to a leg at a time; a leg that got it no closer is followed by a way
     * made there, down a stair or through the rock as a player digs. Asked for as one walk, it was refused every time:
     * e40c2-d640518's 707 "Goto target is too far for one route" 555 times, and "No walkable route" on three seeds.
     */
    /**
     * What the leg's step under way is judged by (F-25c6k3): its stage and target, how far off the target is, and the
     * reason when the step is a wait that is no time stuck. Set by a step that has one, on the pass that gives it out;
     * the campaign clears it before each pass. On the way to the End the campaign's watchdog is off: a step with no
     * bound of its own, given out again and again with no headway, ended nowhere.
     */
    record Headway(String stage, BlockPos target, double off, String waiting, String label) {
        Headway(String stage, BlockPos target, double off, String waiting) { this(stage, target, off, waiting, null); }
    }

    private Headway headway;

    /** The walk to its portal's stage name for the leg's clock and its line (F-25c6k3): near and far alike. */
    static final String WALK_TO_PORTAL = "the walk to the portal";

    /**
     * The walk to a fortress it saw, the stage name for the leg's clock and its line (F-25c6k3, slice c): its walk, its
     * made way and its explore on toward it alike, judged by the fortress's brick getting nearer.
     */
    static final String WALK_TO_FORTRESS = "the walk to the fortress";

    /**
     * The fight for blaze rods and the fight for ender pearls, the stage names for the leg's clock and its line (F-25c6k3,
     * slice d): one clock an item and dimension over every mob and the spawner's wait, judged by a rod (a pearl or an
     * eye) newly held or a blow that takes the mob fought to a new low.
     */
    static final String FIGHT_FOR_RODS = "the fight for blaze rods", FIGHT_FOR_PEARLS = "the fight for ender pearls";

    /**
     * The travel to the stronghold, the stage name for the leg's clock and its line (F-25c6k3, slice e): its walk legs,
     * its made way and its crossing by boat alike, judged by the eyes' estimate getting nearer across the ground.
     */
    static final String TRAVEL_TO_STRONGHOLD = "the travel to the stronghold";

    /**
     * The dig down to the stronghold, the stage name for the leg's clock and its line (F-25c6k3, slice e): its dig down,
     * its tunnel toward, its way to dry land or inland and its tunnel round the spot alike, judged by the dig column at
     * {@link #DIG_FLOOR} getting nearer.
     */
    static final String DIG_TO_STRONGHOLD = "the dig to the stronghold";

    /** How deep the dig goes over the spot before it tunnels round it. */
    static final int DIG_FLOOR = -40;

    /** How long the leg end a travel spell was walking to stays set aside (F-25c6k3, slice e): a game day. */
    static final long TRAVEL_END_ASIDE = 24_000;

    /**
     * The corners round the eyes' estimate the dig goes down at, by turns (F-25c6k3, slice e): the stronghold's starting
     * staircase lies two to six in from the corner the eyes point at, and a spell on the dig sets the spot dug round aside
     * for the next corner.
     */
    private static final int[][] DIG_CORNERS = {{4, 4}, {-4, 4}, {-4, -4}, {4, -4}};
    private int digCorner;

    /** The leg end the travel's last walk or made way was making for (F-25c6k3, slice e), set aside on a spell. */
    private BlockPos travelEnd;

    /**
     * The search for the portal room, the stage name for the leg's clock and its line (F-25c6k3, slice f): its walks to
     * bricks and its cut through the stronghold alike, judged by brick cells walked to ({@link #roomCells}).
     */
    static final String SEARCH_FOR_ROOM = "the search for the portal room";

    /**
     * A pass where the leg's plan gave nothing ("End: … waiting for a feasible step") and the campaign's fallbacks ran
     * (F-25c6k3, slice f): the stage name for its own clock, followed by the stage in words; judged by the campaign's own
     * progress, something gained or new ground ({@link PortalRunCampaign#progressMarks}).
     */
    static final String WAITING_FOR_A_STEP = "waiting for a feasible step";

    /**
     * Brick cells (8 blocks a side, {@link #cell}) the search for the portal room has walked to (F-25c6k3, slice f): its
     * headway is this set growing. Bounded at {@link #ROOM_CELLS}, and kept across a restart under its own key
     * ({@code roomCells} in the player's memory of this world); {@link #visited}, which the Nether's searches share, is not.
     */
    private final Set<Long> roomCells = new HashSet<>();
    /** At most this many room cells are kept: a stronghold is some 30 cells across, so the bound is never met in play. */
    static final int ROOM_CELLS = 4096;

    /** Whether {@code stage} is a fight for a drop (slice d), whose headway is gains, not a distance. */
    static boolean fightStage(String stage) {
        return FIGHT_FOR_RODS.equals(stage) || FIGHT_FOR_PEARLS.equals(stage);
    }

    /** Its stages whose spell is one a stall: the clock spent until headway (F-25c6k3, slices e and f; F-25c6k3a1). */
    static boolean oneSpellAStall(String stage) {
        // The walk to its portal, near and far (F-25c6k3a1): within reach and unable to step in, it earned a spell every
        // clock, 21 for one stall on 303 in e40c9.
        return TRAVEL_TO_STRONGHOLD.equals(stage) || DIG_TO_STRONGHOLD.equals(stage) || SEARCH_FOR_ROOM.equals(stage)
                || stage.startsWith(WAITING_FOR_A_STEP) || WALK_TO_PORTAL.equals(stage);
    }

    /** The step's headway on this pass, or null when the step given out has none (F-25c6k3). */
    Headway headway() { return headway; }

    void clearHeadway() { headway = null; }

    /**
     * The campaign counted a spell with no headway for the step under way, at {@code stage} (F-25c6k3): the walk into its
     * portal is begun afresh after the move elsewhere, its memory of the approach forgotten as for another portal. A spell
     * on the walk to the fortress (slice c) sets that fortress aside ({@link #fortressesSetAside}): the plan goes back to
     * finding one, and a fortress it can never reach is not walked at again, clock after clock. A spell in the fight for
     * blaze rods or ender pearls (slice d) sets aside what held it: the spawner it waited by, for the session, and the mobs
     * it fought or closed on, until one's health falls (the lead's ruling D). A spell on the travel to the stronghold
     * (slice e) sets the leg end it was making for aside for {@link #TRAVEL_END_ASIDE}; one on the dig down to it moves the
     * dig to the estimate's next corner. Returns what was set aside, in words for the campaign's line, or null.
     */
    String noHeadway(String stage) {
        if (WALK_TO_PORTAL.equals(stage)) farGivenBack(farWho);
        approachPortal = null;
        farAcross = null; // Not held to it for good (F-25c6k24): looked at again as its walk and made way go.
        atFoot = null; // Nor to the last blocks into it (F-25c6k24b).
        if (FIGHT_FOR_RODS.equals(stage) || FIGHT_FOR_PEARLS.equals(stage)) {
            boolean rods = FIGHT_FOR_RODS.equals(stage);
            var fought = rods ? blazesFought : endermenFought;
            var given = new ArrayList<String>();
            if (rods && spawnerWaited != null) {
                spawnersSetAside.add(spawnerWaited);
                given.add("the blaze spawner at " + spawnerWaited.toShortString());
            }
            if (!fought.isEmpty()) given.add(fought.size() + (rods ? " blaze(s)" : " enderman(s)") + " it could not get at");
            if (mobsSetAside.size() > 512) mobsSetAside.clear(); // Bounded: the long gone forgotten with the rest.
            for (var id : fought) mobsSetAside.put(id, lowestHealth.getOrDefault(id, Float.MAX_VALUE));
            fought.clear();
            if (rods) spawnerWaited = null;
            closingOn = null;
            return given.isEmpty() ? null : String.join(" and ", given) + ": no headway in " + stage + "; looks elsewhere";
        }
        if (TRAVEL_TO_STRONGHOLD.equals(stage)) {
            // The line it was taking (slice e): that leg end set aside for a day, so the next leg takes another.
            if (travelEnd == null) return null;
            BlockPos given = travelEnd;
            campaign.setAside(given, campaign.lastTick() + TRAVEL_END_ASIDE);
            travelEnd = null;
            return "the leg end at " + given.toShortString() + ": no headway on the travel to the stronghold; takes another line";
        }
        if (DIG_TO_STRONGHOLD.equals(stage)) {
            // The spot dug round (slice e): the next corner round the estimate, its tunnel heading afresh.
            if (estimate == null) return null;
            BlockPos given = digColumn();
            digCorner = (digCorner + 1) % DIG_CORNERS.length;
            heading = null;
            return "the spot dug round at " + given.toShortString() + ": no headway on the dig to the stronghold; digs at "
                    + digColumn().toShortString();
        }
        if (SEARCH_FOR_ROOM.equals(stage)) {
            // The heading it was cutting along (slice f): turned, so the cut goes another way.
            Direction was = heading == null ? Direction.NORTH : heading;
            heading = was.rotateYClockwise();
            return "the cut " + was.asString() + " through the stronghold: no headway on the search for the portal room; cuts " + heading.asString();
        }
        if (stage.startsWith(WAITING_FOR_A_STEP)) {
            // Nothing of its own to set aside: what the plan's steps said, for the line.
            return "nothing: no headway while " + stage + "; its steps: " + refusedSteps();
        }
        if (!WALK_TO_FORTRESS.equals(stage) || fortress == null) return null;
        BlockPos given = fortress;
        fortressesSetAside.add(given);
        fortress = null;
        fortressAim = null;
        fortressWalkFrom = -1;
        fortressMadeWayUntil = -1;
        exploreFrom = null;
        return "the fortress at " + given.toShortString() + ": no headway on its walk there; looks for another";
    }

    /**
     * Rods (and pearls and eyes) newly held since the last pass, each one headway for its fight (F-25c6k3, slice d); with
     * one, what was fought or waited by since is no longer what holds it.
     */
    private void noteFightGains(StrongholdRunSnapshot s) {
        int rods = s.blazeRods(), pearls = s.enderPearls() + s.eyes();
        if (rodsHeld >= 0 && rods > rodsHeld) {
            rodGain += rods - rodsHeld;
            blazesFought.clear();
            spawnerWaited = null;
        }
        if (pearlsHeld >= 0 && pearls > pearlsHeld) {
            pearlGain += pearls - pearlsHeld;
            endermenFought.clear();
        }
        rodsHeld = rods;
        pearlsHeld = pearls;
    }

    /** A blow on {@code mob} since its last look, its health at a new low (a fresh mob's first blow included): headway. */
    private boolean blowLanded(LivingEntity mob) {
        Float lowest = lowestHealth.get(mob.getUuid());
        float health = mob.getHealth();
        if (lowestHealth.size() > 256) lowestHealth.clear();
        lowestHealth.put(mob.getUuid(), lowest == null ? Math.min(health, mob.getMaxHealth()) : Math.min(lowest, health));
        float before = lowest == null ? mob.getMaxHealth() : lowest;
        return health < before - 0.01f;
    }

    /**
     * The fight for its drop's headway on this pass (F-25c6k3, slice d), the task the leg gives out for it named so that
     * the campaign's clock counts this fight as work, not as a fight of its own (a wait).
     */
    private Optional<PortalRunCampaign.Task> fighting(LivingEntity mob, Optional<PortalRunCampaign.Task> task) {
        if (task.isEmpty()) return task;
        boolean blaze = mob instanceof BlazeEntity;
        if (blowLanded(mob)) {
            if (blaze) {
                rodGain++;
                blazesFought.clear();
                spawnerWaited = null;
            } else {
                pearlGain++;
                endermenFought.clear();
            }
        }
        (blaze ? blazesFought : endermenFought).add(mob.getUuid());
        headway = new Headway(blaze ? FIGHT_FOR_RODS : FIGHT_FOR_PEARLS, null, -(blaze ? rodGain : pearlGain), null, task.get().label());
        return task;
    }

    /**
     * The nearest mob of this kind in sight within {@code range} that is not set aside (F-25c6k3, slice d). One set aside
     * whose health has fallen since is taken up again, and said once.
     */
    private <T extends LivingEntity> T inSight(ServerPlayerEntity player, Class<T> type, double range) {
        if (!mobsSetAside.isEmpty()) {
            for (T mob : player.getServerWorld().getEntitiesByClass(type, player.getBoundingBox().expand(range, range / 2, range),
                    m -> m.isAlive() && m.getHealth() < Math.min(mobsSetAside.getOrDefault(m.getUuid(), -1f), m.getMaxHealth()) - 0.01f)) {
                mobsSetAside.remove(mob.getUuid());
                lowestHealth.put(mob.getUuid(), mob.getHealth());
                KindredMod.LOGGER.info("{} takes up the {} it set aside: struck, its health {} of {}, {} off (F-25c6k3)", player.getName().getString(),
                        mob.getType().getName().getString().toLowerCase(Locale.ROOT), mob.getHealth(), mob.getMaxHealth(),
                        Math.round(Math.sqrt(player.squaredDistanceTo(mob))));
            }
        }
        return player.getServerWorld().getEntitiesByClass(type, player.getBoundingBox().expand(range, range / 2, range),
                        mob -> mob.isAlive() && !mobsSetAside.containsKey(mob.getUuid()) && player.canSee(mob)).stream()
                .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** Whether {@code brick} is part of a fortress set aside after a stuck spell (F-25c6k3, slice c). */
    private boolean setAside(BlockPos brick) {
        for (BlockPos given : fortressesSetAside) if (given.getSquaredDistance(brick) <= FORTRESS_AREA * FORTRESS_AREA) return true;
        return false;
    }

    /** How far above its feet a portal's foot is, at least, for the climb up to it (F-25c6r). */
    static final int PORTAL_ABOVE = 2;
    /** The label of the climb up to a portal above it (F-25c6r). */
    static final String CLIMB_TO_PORTAL = "Climb up to the portal";
    /** How many positions the look for a walkable way up to the portal may search (F-25c6r). */
    static final int PORTAL_UP_NODES = 600;
    /** The last verdict on a walkable way up to the portal, the portal and feet it was for, and when (F-25c6r). */
    private BlockPos portalUpFor, portalUpFrom;
    private long portalUpAt = Long.MIN_VALUE / 2;
    private boolean portalUpWalkable;
    /** When F-25c6r's line was last said, so it is said at most once a second. */
    private long climbToPortalToldAt = Long.MIN_VALUE / 2;

    /**
     * Up to its own portal above it (F-25c6r), in the Overworld: its foot {@link #PORTAL_ABOVE} or more over the feet,
     * within {@link #PORTAL_BELOW_ACROSS} across, and no walkable way to it (the navigator's look, at most {@link
     * #PORTAL_UP_NODES} positions, judged once a second for the same feet and portal). A staircase up toward the portal's
     * level, heading toward it, by the digger's own climb ({@code Digger.vertical}). Empty otherwise, or when every step up
     * is refused: the walk in and the made way as before.
     */
    private Optional<PortalRunCampaign.Task> climbToPortal(NativePlayerBody body, BlockPos portal, BlockPos feet, int below, double across) {
        var player = body.entity();
        if (!overworld(player) || -below < PORTAL_ABOVE || across > PORTAL_BELOW_ACROSS) return Optional.empty();
        if (!portal.equals(portalUpFor) || !feet.equals(portalUpFrom) || campaign.lastTick() - portalUpAt >= 20) {
            portalUpFor = portal.toImmutable();
            portalUpFrom = feet.toImmutable();
            portalUpAt = campaign.lastTick();
            // The walk's own search (F-25c6j5b), so "walkable" here is what the walk into the portal will find: before, a plain
            // navigator from the feet to any cell within one of it said walkable, the walk found no route, and #733's Quarry
            // waited out its watch in its pit.
            portalUpWalkable = NativeGoToSkill.walkIntoPortalFinds(player, portal);
        }
        if (portalUpWalkable) {
            climbHandedOver(player, feet, portal, "the walk into it finds its route");
            return Optional.empty();
        }
        int dx = portal.getX() - feet.getX(), dz = portal.getZ() - feet.getZ();
        Direction heading = dx == 0 && dz == 0 ? null
                : Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
        Optional<PortalRunCampaign.Task> step = campaign.climbUpToward(body, portal.getY(), heading, CLIMB_TO_PORTAL);
        if (step.isEmpty()) climbHandedOver(player, feet, portal, "no step up (" + campaign.digRefusal() + ")");
        if (step.isPresent() && campaign.lastTick() - climbToPortalToldAt >= 20) {
            climbToPortalToldAt = campaign.lastTick();
            KindredMod.LOGGER.info("{} climbs up to the portal: at {}, the portal at {}, {} above and {} across (F-25c6r)",
                    player.getName().getString(), feet.toShortString(), portal.toShortString(), -below,
                    String.format(java.util.Locale.ROOT, "%.1f", across));
        }
        return step;
    }

    /** When and from where F-25c6j5b's hand-over line was last said: once a second, or on new feet. */
    private long climbHandedToldAt = Long.MIN_VALUE / 2;
    private BlockPos climbHandedFrom;

    /** Why the climb up to its portal gave the turn to the walk in (F-25c6j5b, a diagnostic that acts on nothing). */
    private void climbHandedOver(ServerPlayerEntity player, BlockPos feet, BlockPos portal, String why) {
        if (feet.equals(climbHandedFrom) && campaign.lastTick() - climbHandedToldAt < 20) return;
        climbHandedFrom = feet.toImmutable();
        climbHandedToldAt = campaign.lastTick();
        KindredMod.LOGGER.info("F-25c6j5b: {} climb up to the portal hands over at {}, the portal at {}: {}", player.getName().getString(),
                feet.toShortString(), portal.toShortString(), why);
    }

    /** The label of the steps that take a portal's one step up under a low roof (F-25c6r1). */
    static final String STEP_UP_INTO = "Step up into the portal";
    /** When F-25c6r1's line was last said, so it is said at most once a second. */
    private long stepUpToldAt = Long.MIN_VALUE / 2;

    /**
     * A portal whose interior's foot is one step up from a stand in front of it, with no head room over that stand for the
     * jump (F-25c6r1): e40c9's 303 Sol cast its frame standing on the floor and was refused the walk in four times before
     * night. The stand in front of the interior's foot nearest the player, room to stand there and a full floor under it,
     * the cell two over it blocking: walked to, then that cell cleared from it, when it is seen and may be broken now (the
     * campaign's own checks: no liquid released, no column falling, never obsidian or the portal). With no such stand, or
     * a cell it may not clear, nothing: the walk in as before.
     */
    private Optional<PortalRunCampaign.Task> stepUpInto(NativePlayerBody body, BlockPos portal) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var state = world.getBlockState(portal);
        if (!state.isOf(Blocks.NETHER_PORTAL)) return Optional.empty();
        var axis = state.get(net.minecraft.block.NetherPortalBlock.AXIS);
        Direction along = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Direction[] fronts = axis == Direction.Axis.X ? new Direction[]{Direction.NORTH, Direction.SOUTH} : new Direction[]{Direction.EAST, Direction.WEST};
        BlockPos best = null;
        for (BlockPos foot : new BlockPos[]{portal, portal.offset(along), portal.offset(along.getOpposite())}) {
            if (!world.getBlockState(foot).isOf(Blocks.NETHER_PORTAL) || world.getBlockState(foot.down()).isOf(Blocks.NETHER_PORTAL)) continue;
            for (Direction side : fronts) {
                BlockPos stand = foot.offset(side).down();
                if (!PortalRunCampaign.roomToStandAt(world, stand)) continue;
                BlockPos head = stand.up(2);
                if (world.getBlockState(head).getCollisionShape(world, head).isEmpty()) continue;
                if (best == null || stand.getSquaredDistance(feet) < best.getSquaredDistance(feet)) best = stand.toImmutable();
            }
        }
        if (best == null) return Optional.empty();
        if (!feet.equals(best)) {
            if (campaign.lastTick() - stepUpToldAt >= 20) {
                stepUpToldAt = campaign.lastTick();
                KindredMod.LOGGER.info("{} walks to {} to step up into the portal at {}, no head room over it (F-25c6r1)",
                        player.getName().getString(), best.toShortString(), portal.toShortString());
            }
            return Optional.of(PortalRunCampaign.go(best, 0.4, false, STEP_UP_INTO + ": to its stand"));
        }
        BlockPos head = best.up(2);
        Optional<PortalRunCampaign.Task> clear = campaign.clearHeadRoom(body, head, STEP_UP_INTO + ": clear " + head.toShortString());
        if (clear.isPresent() && campaign.lastTick() - stepUpToldAt >= 20) {
            stepUpToldAt = campaign.lastTick();
            KindredMod.LOGGER.info("{} clears head room at {} to step up into the portal at {} (F-25c6r1)",
                    player.getName().getString(), head.toShortString(), portal.toShortString());
        }
        return clear;
    }

    /** Whether the walk in found its way when last looked for, from where, into which portal, and when (F-25c6k45). */
    private boolean walksIn;
    /** The walk to a stand by its portal let go as no way leads there, and the portal its line was last said for (F-25c6k52). */
    private PortalRunCampaign.Task standLetGo;
    private BlockPos standLetGoFor;
    private BlockPos walksInFrom, walksInto, walksInTold;
    private long walksInAt = Long.MIN_VALUE / 2;

    /**
     * In plain terms: a portal open on one side is walked into by that side, whatever hangs over the other.
     *
     * Technical: F-25c6k45. {@link #stepUpInto} looks only at the stands with a block over them. e40c16's 202 Echo stood by the open side of
     * its portal and was sent to the stand behind it, under rock and cut off by the portal itself, for 34 minutes. Asked of the walk's own
     * search ({@link NativeGoToSkill#walkIntoPortalFinds}), once a second from one place; a walk in that was refused is not asked for again.
     */
    private boolean walksIn(ServerPlayerEntity player, BlockPos portal, BlockPos feet, PortalRunCampaign.Task walkIn) {
        if (campaign.setAside(walkIn)) return false;
        if (!feet.equals(walksInFrom) || !portal.equals(walksInto) || campaign.lastTick() - walksInAt >= 20) {
            walksInFrom = feet.toImmutable();
            walksInto = portal.toImmutable();
            walksInAt = campaign.lastTick();
            walksIn = NativeGoToSkill.walkIntoPortalFinds(player, portal);
        }
        if (walksIn && !portal.equals(walksInTold)) {
            walksInTold = portal.toImmutable();
            KindredMod.LOGGER.info("F-25c6k45: {} walks into its portal at {} by its open side, from {}", player.getName().getString(), portal.toShortString(), feet.toShortString());
        }
        return walksIn;
    }

    /**
     * How near the place it remembers a lit portal it knows is that very portal (F-25c6k45): as far as the game itself looks round for one to
     * come out by in the Nether, so that two apart are hardly ever nearer.
     */
    static final int PORTAL_BESIDE = 16;
    /** The label of the steps that light a portal of its own that went out (F-25c6k45). */
    static final String LIGHT_AGAIN = "Light its portal again";
    /** Its portal in the Overworld was forgotten, seen out and not to be lit again, and no other is known since (F-25c6k45). Outlasts a restart. */
    private boolean portalLost;

    /**
     * The portal it sees is out lit again (F-25c6k45), with flint and steel on it: back to within reach first, and only there is its frame
     * judged, whole or not, by the game's own look at one. None where it is not whole, or where a step of it was refused of late.
     */
    private Optional<PortalRunCampaign.Task> lightAgain(NativePlayerBody body, BlockPos portal) {
        var player = body.entity();
        var world = player.getServerWorld();
        int slot = PortalRunCampaign.hotbarSlot(body, Items.FLINT_AND_STEEL), anywhere = PortalRunCampaign.slotOf(body, Items.FLINT_AND_STEEL);
        if (anywhere < 0) return Optional.empty();
        boolean far = player.getEyePos().squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(portal)) > 4.5 * 4.5;
        if (!far && net.minecraft.world.dimension.NetherPortal.getNewPortal(world, portal, Direction.Axis.X).isEmpty()) return Optional.empty();
        PortalRunCampaign.Task step = far
                ? PortalRunCampaign.go(portal, 2, false, LIGHT_AGAIN + ": back to it")
                : slot < 0 ? campaign.swapToHotbar(body, anywhere, LIGHT_AGAIN + ": ready flint and steel")
                : new PortalRunCampaign.Task("native_ignite_portal", Map.of("x", String.valueOf(portal.getX()), "y", String.valueOf(portal.getY()),
                        "z", String.valueOf(portal.getZ()), "slot", String.valueOf(slot)), LIGHT_AGAIN);
        if (campaign.setAside(step)) return Optional.empty();
        if (!far && !portal.equals(lightTold)) {
            lightTold = portal.toImmutable();
            KindredMod.LOGGER.info("F-25c6k45: {} lights its portal at {} again, its frame whole", player.getName().getString(), portal.toShortString());
        }
        return Optional.of(step);
    }

    private BlockPos lightTold, guessTold;

    /** A portal it sees is out, and can't light again, is no way through (F-25c6k45): forgotten, in this dimension only. */
    private void forgetPortal(ServerPlayerEntity player, BlockPos portal) {
        if (overworld(player)) {
            overworldPortal = null;
            portalLost = true;
        } else {
            netherPortal = null;
            netherPortalGuessed = netherPortalSeen = false;
        }
        memoryRevision++;
        KindredMod.LOGGER.info("F-25c6k45: {} forgets its portal at {} in {}: out, and not to be lit again", player.getName().getString(),
                portal.toShortString(), player.getServerWorld().getRegistryKey().getValue().getPath());
    }

    /** A hunt's own fight is running, by the task dispatched (F-25c6i17): its health is asked only as one begins. */
    private boolean huntRunning;
    /** The meetings with an enderman it wants, for their lines (F-25c6i17). */
    private final PearlHunt pearlHunt = new PearlHunt();

    /**
     * The hunt held off for its health, once a meeting, and whether it was begun after all or never (F-25c6i17). Each line
     * carries health, food and the endermen in sight, for a script to say of the meetings held off how many came to nothing.
     */
    private void huntSaid(ServerPlayerEntity player, StrongholdRunSnapshot s, List<StrongholdRunPlanner.Step> steps) {
        var told = pearlHunt.pass(campaign.lastTick(), StrongholdRunPlanner.wantsEnderman(s), s.huntsPearls() && !s.hurt(), huntRunning);
        if (told == PearlHunt.Told.NOTHING) return;
        long inSight = player.getServerWorld().getEntitiesByClass(EndermanEntity.class, player.getBoundingBox().expand(24),
                mob -> mob.isAlive() && player.canSee(mob)).size();
        KindredMod.LOGGER.info("F-25c6i17: {} {}: health {}, food {}, meals {}, endermen in sight {}, at {}{} (tick {})", player.getName().getString(),
                switch (told) {
                    case HELD -> "pearl hunt held off";
                    case BEGUN_AFTER_ALL -> "pearl hunt begun after all";
                    default -> "pearl hunt never begun, the meeting over";
                }, String.format(Locale.ROOT, "%.1f", player.getHealth()), s.foodLevel(), s.edibleFood(), inSight, stage,
                told == PearlHunt.Told.HELD ? "; instead: " + (steps.isEmpty() ? "nothing" : steps.getFirst().why()) : "", campaign.lastTick());
    }

    /**
     * The enderman in sight whose pearl it is looking for and is too hurt to hunt (F-25c6i17b): met from under a low roof, not
     * left for another. Only in the stage of looking for pearls, as on the last plan; null otherwise.
     */
    EndermanEntity pearlFromUnderARoof(ServerPlayerEntity player) {
        if (stage != StrongholdRunPlanner.Stage.PEARLS || lastSnapshot == null || !StrongholdRunPlanner.armed(lastSnapshot) || player.getHealth() >= PearlHunt.BEGIN
                || lastSnapshot.goesHomeWithRods() || player.getInventory().count(Items.ENDER_PEARL) + lastSnapshot.eyes() >= StrongholdRunPlanner.PEARLS_TARGET) return null;
        return inSight(player, EndermanEntity.class, LowRoofStand.DRAWN);
    }

    /** When the enderman fight held off in a hurt spell was last said (F-25c6k3i). */
    private long hurtEndermanToldAt = Long.MIN_VALUE / 2;

    /** Its step out of the portal it came through has been told, once a stay in it (F-25c6k3i). */
    private boolean steppedOutLogged;
    /** That it has no way out of the portal has been told, once a stay in it (F-25c6k3m). */
    private boolean noWayOutLogged;
    /** Each way out of the portal asked for in this stay and when first: one that has not gone in a while gives way to the next. */
    private final Map<String, Long> outAsked = new java.util.HashMap<>();
    /** How long one way out has: a walk of a cell or two, a block laid. A dig has {@link #OUT_DIG}, by hand the longest. */
    static final long OUT_WALK = 100, OUT_DIG = 400;
    /** Every way out of time, and since when: after this long they are all asked for again. */
    static final long OUT_AGAIN = 600;
    private long outSpentAt = -1;
    /** The sides whose wall it may not dig, found once it has leaned to them. */
    private final java.util.Set<Direction> outShut = java.util.EnumSet.noneOf(Direction.class);

    /**
     * Out of the portal it came through, to cross back (F-25c6k3i, F-25c6k3m): to the nearest cell beside it, one or two
     * away, on its level, else a step down or up; else to one it opens in front of the portal, a floor laid over a drop or
     * the block at head or feet height dug. Never into lava, never the frame, and beside lava it sees only when there is no
     * other way, as on main before. In F-31l's fixture, 1 run in
     * 32, and again on CI, the portal it arrived by had no cell on its level, and it waited in it for good, hurt and unfed.
     * With none of these it says so once, with what lies round it.
     */
    private Optional<PortalRunCampaign.Task> stepOut(NativePlayerBody body, BlockPos feet, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        var navigator = new NativeNavigator(world);
        long now = campaign.lastTick();
        Optional<PortalRunCampaign.Task> walk = walkOut(player, navigator, feet, now, label, new int[]{0, -1, 1}, false);
        if (walk.isPresent()) return walk;
        var axis = world.getBlockState(feet).get(net.minecraft.block.NetherPortalBlock.AXIS);
        Direction[] fronts = axis == Direction.Axis.X ? new Direction[]{Direction.NORTH, Direction.SOUTH} : new Direction[]{Direction.EAST, Direction.WEST};
        // A floor laid where the way is open and it sees the drop, before a wall dug with what lies behind it not known.
        for (boolean open : new boolean[]{true, false}) for (Direction side : fronts) {
            BlockPos out = feet.offset(side), head = out.up(), floor = out.down();
            if (open != (clear(world, out) && clear(world, head))) continue;
            Optional<PortalRunCampaign.Task> step;
            if (open) {
                // Open and not stepped onto: no floor, or no longer worth asking for.
                if (navigator.standable(out) || lavaBeside(world, out)) continue;
                step = campaign.layFloor(body, feet, side, label + ": a floor at " + floor.toShortString());
                if (step.isEmpty() || !asked("lay " + floor.asLong(), now, OUT_WALK)) continue;
            } else {
                if (outShut.contains(side)) continue;
                BlockPos cell = clear(world, head) ? out : head;
                // From the portal's middle its own sheet is in the way of anything past it: to that side of it first.
                double off = (player.getX() - feet.getX() - 0.5) * side.getOffsetX() + (player.getZ() - feet.getZ() - 0.5) * side.getOffsetZ();
                if (off < NativeStepInSkill.LEAN - 0.05 && asked("lean " + side, now, OUT_WALK)) {
                    return Optional.of(new PortalRunCampaign.Task("native_step_in", Map.of("x", String.valueOf(feet.getX()), "y", String.valueOf(feet.getY()),
                            "z", String.valueOf(feet.getZ()), "lean", side.asString()), label + ": to the " + side.asString() + " side of it"));
                }
                // Lava behind it is the dig's own check, as for any block it digs; what the hole shows is judged above once open.
                step = campaign.clearBeside(body, cell, label + ": clear " + cell.toShortString());
                if (step.isEmpty() || !asked("dig " + cell.asLong(), now, OUT_DIG)) {
                    outShut.add(side); // Refused from that side of the portal: not leaned to again, by turns with the other.
                    continue;
                }
            }
            if (!steppedOutLogged) {
                steppedOutLogged = true;
                KindredMod.LOGGER.info("F-25c6k3m: {} makes itself a way out of the portal it came through, no cell to step to beside it: {}; {}",
                        player.getName().getString(), step.get().label(), roundPortal(world, feet));
            }
            return step;
        }
        // To cross back, after that last walk: refused it, the player waits with no step to take, its cooldown runs out, and it goes
        // through from where it stands with no block set (F-25c6n26: main home so in about 75 ticks, ten plays of ten).
        boolean back = STEP_OUT.equals(label);
        Optional<PortalRunCampaign.Task> over = back ? Optional.empty() : overLava(body, feet, label);
        if (over.isPresent()) return over;
        // Last, any cell on its level main stepped to before F-25c6k3m: one with lava beside it, or one two away whose near
        // cell is blocked, gone round to by the portal's other column. Better than to wait in the portal for good.
        walk = walkOut(player, navigator, feet, now, label, new int[]{0}, true);
        if (walk.isPresent()) return walk;
        if (back) over = overLava(body, feet, label);
        if (over.isPresent()) return over;
        // Every way tried and its time out: a mob may have stood in the only one. All over again in a while.
        if (outSpentAt < 0) outSpentAt = now;
        else if (now - outSpentAt >= OUT_AGAIN) {
            outSpentAt = -1;
            outAsked.clear();
            outShut.clear();
        }
        if (!noWayOutLogged) {
            noWayOutLogged = true;
            KindredMod.LOGGER.info("F-25c6k3m: {} has no way out of the portal it came through and waits in it at {}: {}", player.getName().getString(),
                    feet.toShortString(), roundPortal(world, feet));
        }
        return Optional.empty();
    }

    /**
     * A walk to the nearest cell beside the portal at these heights, no lava beside it and the way there clear; or, {@code
     * lastly}, to any it could stand on there, as before F-25c6k3m.
     */
    private Optional<PortalRunCampaign.Task> walkOut(net.minecraft.server.network.ServerPlayerEntity player, NativeNavigator navigator, BlockPos feet, long now, String label,
                                                     int[] heights, boolean lastly) {
        var world = player.getServerWorld();
        for (int dy : heights) for (int n = 1; n <= 2; n++) for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos out = feet.offset(side, n).up(dy);
            if (world.getBlockState(out).isOf(Blocks.NETHER_PORTAL) || !navigator.standable(out)) continue;
            // Off its level, or past the first cell, only with the cells between clear to walk through.
            if (!lastly && n == 2 && !navigator.passable(feet.offset(side).up(Math.max(dy, 0)))) continue;
            if (dy == -1 && !navigator.passable(feet.offset(side, n)) || dy == 1 && !navigator.passable(feet.up(2))) continue;
            boolean byLava = lavaBeside(world, out);
            if (byLava && !lastly || !asked("walk " + out.asLong(), now, OUT_WALK)) continue;
            if (!steppedOutLogged) {
                steppedOutLogged = true;
                KindredMod.LOGGER.info("F-25c6k3i: {} steps out of the portal it came through {}{}", player.getName().getString(), STEP_OUT.equals(label) ? "to cross back: its cooldown holds it in place" : "to climb",
                        lastly ? (byLava ? " (beside lava" : " (round to it") + ", no other way out, F-25c6k3m)" : dy == 0 ? "" : dy < 0 ? " (a step down, F-25c6k3m)" : " (a step up, F-25c6k3m)");
            }
            return Optional.of(PortalRunCampaign.go(out.toImmutable(), 0.4, false, label));
        }
        return Optional.empty();
    }

    /** How long it has for its step over the lava, a move in the portal, a block and a walk; then none for {@link #OUT_AGAIN}. */
    static final long OVER_LAVA = 400;
    private long overLavaSince = Long.MIN_VALUE / 2, overLavaSaid = Long.MIN_VALUE / 2;

    /**
     * In plain terms: in its portal with lava on the floor along it, a player sets one block into the lava where it sees dry
     * ground just past it, steps up on to the block and down on the dry side.
     *
     * Technical: F-25c6n26. Only while no walk leaves the portal by a cell before it ({@link #walkOut}'s own, by lava or not).
     * The block goes into a cell before one of the portal's own, holding lava at the height of its foot over a full solid
     * floor, with two clear cells over it and no lava or fire over it or beside those; next to it dry ground the player
     * sees, level with the block's top or one down. From another of the portal's cells it goes to the one before that lava
     * first. A step already there beside the lava, its own block or any other, it goes over. In main-t74 one layer of lava
     * along both sides of 606's portal penned all three players in it for 165 stuck minutes.
     */
    private Optional<PortalRunCampaign.Task> overLava(NativePlayerBody body, BlockPos feet, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        var here = world.getBlockState(feet);
        if (!here.isOf(Blocks.NETHER_PORTAL) || world.getBlockState(feet.down()).isOf(Blocks.NETHER_PORTAL)) return Optional.empty();
        long now = campaign.lastTick();
        if (now - overLavaSince > OVER_LAVA && now - overLavaSince <= OVER_LAVA + OUT_AGAIN) return Optional.empty();
        var navigator = new NativeNavigator(world);
        boolean x = here.get(net.minecraft.block.NetherPortalBlock.AXIS) == Direction.Axis.X;
        Direction[] fronts = x ? new Direction[]{Direction.NORTH, Direction.SOUTH} : new Direction[]{Direction.EAST, Direction.WEST};
        var cells = new java.util.ArrayList<BlockPos>(java.util.List.of(feet));
        for (Direction along : x ? new Direction[]{Direction.WEST, Direction.EAST} : new Direction[]{Direction.NORTH, Direction.SOUTH}) {
            for (int n = 1; n <= 3 && world.getBlockState(feet.offset(along, n)).isOf(Blocks.NETHER_PORTAL); n++) cells.add(feet.offset(along, n));
        }
        cells.sort(java.util.Comparator.comparingInt(c -> c.getManhattanDistance(feet)));
        for (BlockPos cell : cells) for (Direction side : fronts) {
            BlockPos out = cell.offset(side);
            if (navigator.standable(out) || navigator.standable(out.down()) && navigator.passable(out)
                    || navigator.standable(out.up()) && !lavaBeside(world, out.up())) return Optional.empty();
        }
        for (BlockPos cell : cells) for (Direction side : fronts) {
            BlockPos out = cell.offset(side), top = out.up();
            boolean step = navigator.standable(top);
            if (!step && !shallow(world, navigator, out)) continue;
            BlockPos dry = dryBeyond(player, navigator, out, side.getOpposite());
            if (dry == null) continue;
            Optional<PortalRunCampaign.Task> task = !cell.equals(feet)
                    ? Optional.of(new PortalRunCampaign.Task("native_step_in", Map.of("x", String.valueOf(cell.getX()), "y", String.valueOf(cell.getY()),
                            "z", String.valueOf(cell.getZ()), "within", "true"), label + ": to its cell at " + cell.toShortString()))
                    : step ? Optional.of(PortalRunCampaign.go(dry, 0.4, false, label + ": over the block in the lava"))
                    : campaign.placeBlock(body, out, label + ": a block into the lava at " + out.toShortString());
            if (task.isEmpty()) continue; // No block to spare, or that cell refused for now.
            if (now - overLavaSince > OVER_LAVA) overLavaSince = now;
            if (now - overLavaSaid > 1200) {
                KindredMod.LOGGER.info("F-25c6n26: {} {} before its portal, no walk leaving it: at {}, for the dry ground at {}; {}",
                        player.getName().getString(), step ? "goes over the step in the lava" : "sets a block into the lava", out.toShortString(), dry.toShortString(), roundPortal(world, feet));
            }
            overLavaSaid = now;
            overLavaOut = out.toImmutable();
            overLavaDry = dry.toImmutable();
            overLavaAt = now;
            return task;
        }
        return Optional.empty();
    }

    /** The lava cell its last step over the lava was for, the dry ground past it, and when. */
    private BlockPos overLavaOut, overLavaDry;
    private long overLavaAt = Long.MIN_VALUE / 2;

    /**
     * The search's own way on waits till it is over its block and down on the dry ground (F-25c6n26). Once the block was set the
     * headings had a way on again, and from the top of it the search in one play of 34 bridged on with a second block.
     */
    private Optional<PortalRunCampaign.Task> downFromLava(ServerPlayerEntity player) {
        if (overLavaOut == null) return Optional.empty();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        boolean here = world.getBlockState(feet).isOf(Blocks.NETHER_PORTAL) || feet.equals(overLavaOut.up());
        if (!here && player.isOnGround() || campaign.lastTick() - overLavaAt > OUT_WALK) {
            overLavaOut = null;
            return Optional.empty();
        }
        if (!firm(world, new NativeNavigator(world), overLavaOut)) return Optional.empty(); // Not set yet.
        var walk = PortalRunCampaign.go(overLavaDry, 0.4, false, "Out of the portal: over the block in the lava");
        return campaign.setAside(walk) ? Optional.empty() : Optional.of(walk);
    }

    /** Lava a block set into it makes ground of: over a full floor, two clear cells above it and no lava or fire about those. */
    private static boolean shallow(ServerWorld world, NativeNavigator navigator, BlockPos out) {
        return lava(world, out) && firm(world, navigator, out.down()) && open(world, navigator, out.up(), null) && open(world, navigator, out.up(2), null);
    }

    /** How long it has for its way in past the lava, a walk or two and a block each; then none for {@link #OUT_AGAIN} (F-25c6n22). */
    static final long PAST_LAVA = 600;
    private long pastLavaSince = Long.MIN_VALUE / 2, pastLavaSaid = Long.MIN_VALUE / 2;
    /** Its last step at the portal was one past the lava: the walk in, set aside before, is asked again. */
    private boolean pastLavaDone;

    /**
     * In plain terms: at its portal, kept from walking in by lava on the floor along it, a player sets a block into that lava
     * from where it sees the floor under it, till one of the portal's cells has none beside it; then it walks in as always.
     * With no block to set or no place to set it from, and well enough, it steps in slowly beside the lava.
     *
     * Technical: F-25c6n22. Asked only where the walk in is not found and every foot cell of the portal is refused, one at
     * least for lava at a side. The cell with the fewest such sides first, each side lava as {@link #overLava} takes it. The
     * block is set from a stand whose view of that floor no portal's sheet crosses, as a person's click would meet the sheet;
     * at any health. The step in, from the stand right before the cell, only above {@value #BY_LAVA_ABOVE} health. In
     * main-t72c Sol stood one step from 606's portal at one health for some 14 minutes, refused by lava on its far side.
     */
    private Optional<PortalRunCampaign.Task> pastLava(NativePlayerBody body, BlockPos portal, BlockPos feet, PortalRunCampaign.Task walkIn) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (!world.getBlockState(portal).isOf(Blocks.NETHER_PORTAL)) return Optional.empty(); // The one it remembers has gone out.
        var navigator = new NativeNavigator(world);
        boolean x = world.getBlockState(portal).get(net.minecraft.block.NetherPortalBlock.AXIS) == Direction.Axis.X;
        var cells = new java.util.ArrayList<BlockPos>(java.util.List.of(portal));
        for (Direction along : x ? new Direction[]{Direction.WEST, Direction.EAST} : new Direction[]{Direction.NORTH, Direction.SOUTH}) {
            for (int n = 1; n <= 3 && world.getBlockState(portal.offset(along, n)).isOf(Blocks.NETHER_PORTAL); n++) cells.add(portal.offset(along, n));
        }
        var sides = new java.util.HashMap<BlockPos, java.util.List<BlockPos>>();
        for (BlockPos cell : cells) {
            if (navigator.standable(cell)) { // The walk in has a cell to go to.
                if (pastLavaDone) campaign.takeUpAgain(walkIn);
                pastLavaDone = false;
                return Optional.empty();
            }
            var wet = new java.util.ArrayList<BlockPos>();
            for (Direction side : Direction.Type.HORIZONTAL) if (lava(world, cell.offset(side)) || lava(world, cell.up().offset(side))) wet.add(cell.offset(side));
            if (!wet.isEmpty()) sides.put(cell, wet);
        }
        long now = campaign.lastTick();
        if (sides.isEmpty() || now - pastLavaSince > PAST_LAVA && now - pastLavaSince <= PAST_LAVA + OUT_AGAIN
                || NativeGoToSkill.walkIntoPortalFinds(player, portal)) return Optional.empty();
        cells.removeIf(cell -> !sides.containsKey(cell));
        cells.sort(java.util.Comparator.<BlockPos>comparingInt(cell -> sides.get(cell).size()).thenComparingDouble(cell -> cell.getSquaredDistance(feet)));
        Optional<PortalRunCampaign.Task> task = Optional.empty();
        for (BlockPos cell : cells) {
            var wet = sides.get(cell);
            if (!wet.stream().allMatch(out -> shallow(world, navigator, out))) continue;
            // One it can set from where it stands before one it has to walk for.
            for (BlockPos out : wet) {
                if (task.isEmpty() && setsFrom(player, player.getEyePos(), out)) task = campaign.placeBlock(body, out, "Into the portal: a block into the lava at " + out.toShortString());
            }
            if (task.isEmpty() && campaign.hasBlockFor(player, wet.getFirst())) for (BlockPos out : wet) {
                if (task.isEmpty()) task = toSetFrom(player, navigator, feet, out);
            }
            if (task.isPresent()) break;
        }
        if (task.isEmpty() && player.getHealth() > BY_LAVA_ABOVE) task = stepInByLava(player, navigator, cells, feet);
        if (task.isEmpty()) return task;
        if (now - pastLavaSince > PAST_LAVA) pastLavaSince = now;
        if (now - pastLavaSaid > 1200) {
            KindredMod.LOGGER.info("F-25c6n22: {} at {} has no walk into its portal at {} for the lava along it, health {}: {}; {}", player.getName().getString(),
                    feet.toShortString(), portal.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), task.get().label(), roundPortal(world, cells.getFirst()));
        }
        pastLavaSaid = now;
        pastLavaDone = true;
        return task;
    }

    /** No step in beside lava at this health or less: one touch of it and its fire take more. */
    static final float BY_LAVA_ABOVE = 6;

    /** Whether a block can be set on the floor of {@code out} from these eyes: in reach, and seen with no portal's sheet between. */
    private static boolean setsFrom(ServerPlayerEntity player, net.minecraft.util.math.Vec3d eye, BlockPos out) {
        var floor = new net.minecraft.util.math.Vec3d(out.getX() + 0.5, out.getY() + 0.01, out.getZ() + 0.5);
        if (eye.distanceTo(floor) > 4.3) return false;
        return player.getServerWorld().raycast(new net.minecraft.world.RaycastContext(eye, floor, net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                net.minecraft.world.RaycastContext.FluidHandling.NONE, player)).getType() == net.minecraft.util.hit.HitResult.Type.MISS;
    }

    /** A walk to the nearest stand a block can be set into {@code out} from. */
    private Optional<PortalRunCampaign.Task> toSetFrom(ServerPlayerEntity player, NativeNavigator navigator, BlockPos feet, BlockPos out) {
        var stands = new java.util.ArrayList<BlockPos>();
        for (BlockPos at : BlockPos.iterate(out.add(-4, -1, -4), out.add(4, 2, 4))) {
            if (!at.equals(feet) && navigator.standable(at) && !player.getServerWorld().getBlockState(at).isOf(Blocks.NETHER_PORTAL)
                    && setsFrom(player, new net.minecraft.util.math.Vec3d(at.getX() + 0.5, at.getY() + player.getStandingEyeHeight(), at.getZ() + 0.5), out)) stands.add(at.toImmutable());
        }
        stands.sort(java.util.Comparator.comparingDouble(at -> at.getSquaredDistance(feet)));
        return stands.stream().map(at -> PortalRunCampaign.go(at, 0.4, false, "Into the portal: to where a block goes into the lava at " + out.toShortString()))
                .filter(walk -> !campaign.setAside(walk)).findFirst();
    }

    /** To the stand right before one of the portal's cells, level with it or a step up, and from there slowly in. */
    private Optional<PortalRunCampaign.Task> stepInByLava(ServerPlayerEntity player, NativeNavigator navigator, java.util.List<BlockPos> cells, BlockPos feet) {
        Optional<PortalRunCampaign.Task> to = Optional.empty();
        for (BlockPos cell : cells) for (Direction side : Direction.Type.HORIZONTAL) for (int up = 0; up <= 1; up++) {
            BlockPos before = cell.offset(side).up(up);
            if (!navigator.standable(before) || player.getServerWorld().getBlockState(before).isOf(Blocks.NETHER_PORTAL)) continue;
            if (before.equals(feet) && player.isOnGround()) {
                return Optional.of(new PortalRunCampaign.Task("native_step_in", Map.of("x", String.valueOf(cell.getX()), "y", String.valueOf(cell.getY()),
                        "z", String.valueOf(cell.getZ()), "within", "true"), "Into the portal: slowly in beside the lava, no block to set"));
            }
            var walk = PortalRunCampaign.go(before, 0.4, false, "Into the portal: to the stand before it");
            if (to.isEmpty() && !campaign.setAside(walk)) to = Optional.of(walk);
        }
        return to;
    }

    /** Dry ground next to {@code out}, level with a block's top there or one down, that the player sees; not back toward the portal. */
    private static BlockPos dryBeyond(ServerPlayerEntity player, NativeNavigator navigator, BlockPos out, Direction back) {
        var world = player.getServerWorld();
        for (int dy = 1; dy >= 0; dy--) for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos dry = out.offset(side).up(dy);
            if (side == back || !firm(world, navigator, dry.down()) || !open(world, navigator, dry, out) || !open(world, navigator, dry.up(), out)
                    || dy == 0 && !open(world, navigator, dry.up(2), out)) continue;
            boolean lava = false;
            for (Direction by : Direction.Type.HORIZONTAL) lava |= !dry.down().offset(by).equals(out) && lava(world, dry.down().offset(by));
            if (!lava && seesFloor(player, dry)) return dry;
        }
        return null;
    }

    /** Whether the player's eyes reach the floor of {@code stand}, its middle or near a corner; through a portal, as anyone sees. */
    private static boolean seesFloor(ServerPlayerEntity player, BlockPos stand) {
        for (double[] at : new double[][]{{0.5, 0.5}, {0.1, 0.1}, {0.1, 0.9}, {0.9, 0.1}, {0.9, 0.9}}) {
            var hit = player.getServerWorld().raycast(new net.minecraft.world.RaycastContext(player.getEyePos(),
                    new net.minecraft.util.math.Vec3d(stand.getX() + at[0], stand.getY() + 0.01, stand.getZ() + at[1]), net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS) return true;
        }
        return false;
    }

    /** A full block to stand on that does not burn. */
    private static boolean firm(ServerWorld world, NativeNavigator navigator, BlockPos floor) {
        return world.getBlockState(floor).isFullCube(world, floor) && !navigator.hazard(floor);
    }

    /** A cell a body can be in: clear, no fluid, and no lava or fire in it or on any side of it but in {@code but}. */
    private static boolean open(ServerWorld world, NativeNavigator navigator, BlockPos cell, BlockPos but) {
        if (!clear(world, cell) || !world.getFluidState(cell).isEmpty() || navigator.hazard(cell)) return false;
        for (Direction by : Direction.Type.HORIZONTAL) {
            BlockPos beside = cell.offset(by);
            if (!beside.equals(but) && (lava(world, beside) || navigator.hazard(beside))) return false;
        }
        return true;
    }

    private static boolean lava(ServerWorld world, BlockPos cell) {
        return world.getFluidState(cell).isIn(net.minecraft.registry.tag.FluidTags.LAVA);
    }

    private static boolean clear(ServerWorld world, BlockPos cell) {
        return world.getBlockState(cell).getCollisionShape(world, cell).isEmpty();
    }

    /** Whether this way out still has time left, first asked for now if it was not before. */
    private boolean asked(String way, long now, long limit) {
        return now - outAsked.computeIfAbsent(way, w -> now) <= limit;
    }

    /** Lava in, under or on any side of a stand's feet or head cell, or of the floor's. */
    private static boolean lavaBeside(ServerWorld world, BlockPos stand) {
        for (int dy = -1; dy <= 1; dy++) {
            if (world.getFluidState(stand.up(dy)).isIn(net.minecraft.registry.tag.FluidTags.LAVA)) return true;
            for (Direction side : Direction.Type.HORIZONTAL) {
                if (world.getFluidState(stand.up(dy).offset(side)).isIn(net.minecraft.registry.tag.FluidTags.LAVA)) return true;
            }
        }
        return false;
    }

    /** What lies on each side of the portal's foot: the cells at the feet and the head, the floor, and lava beside them. */
    private static String roundPortal(ServerWorld world, BlockPos feet) {
        var sides = new java.util.StringJoiner("; ");
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos out = feet.offset(side);
            sides.add(side.asString() + " feet " + named(world, out) + ", head " + named(world, out.up()) + ", floor " + named(world, out.down())
                    + (lavaBeside(world, out) ? ", lava beside" : ""));
        }
        return sides.toString();
    }

    private static String named(ServerWorld world, BlockPos cell) {
        return net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(cell).getBlock()).getPath();
    }

    /** The portal cell a climb's step out was last said from, and when: once a spell (F-25c6k22). */
    private BlockPos climbOutOf;
    private long climbOutSaid = Long.MIN_VALUE / 2;

    /** Out of the portal it stands in for a climb that has no wall to go to but the portal's own cells (F-25c6k22). */
    Optional<PortalRunCampaign.Task> stepOutToClimb(NativePlayerBody body, String label) {
        BlockPos feet = body.entity().getBlockPos();
        if (!body.entity().getServerWorld().getBlockState(feet).isOf(Blocks.NETHER_PORTAL)) return Optional.empty();
        long now = campaign.lastTick();
        // Another stay in it than the last: every way asked for afresh, as when it leaves the portal on its way through.
        if (!feet.equals(climbOutOf) || now - climbOutSaid > 1200) {
            outAsked.clear();
            outShut.clear();
            outSpentAt = -1;
            noWayOutLogged = false;
            steppedOutLogged = true; // Its own line below.
            climbOutOf = feet.toImmutable();
            climbOutSaid = now;
            KindredMod.LOGGER.info("F-25c6k22: {} is in a portal at {} with no wall to climb from but its cells: out of it first; {}",
                    body.entity().getName().getString(), feet.toShortString(), roundPortal(body.entity().getServerWorld(), feet));
        }
        return stepOut(body, feet, label + ": out of the portal");
    }

    /** The portal cell a shelter's step out was last said from, and when: once a stay (F-25c6p15). */
    private BlockPos shelterOutOf;
    private long shelterOutSaid = Long.MIN_VALUE / 2;

    /**
     * Out of the portal it stands in before the first block of a night's shelter or a seal (F-25c6p15 (b)), by the step out
     * of a portal it came through; empty with its feet out of one, or no way out.
     */
    Optional<PortalRunCampaign.Task> stepOutToShelter(NativePlayerBody body, String label) {
        BlockPos feet = body.entity().getBlockPos();
        var world = body.entity().getServerWorld();
        if (!world.getBlockState(feet).isOf(Blocks.NETHER_PORTAL)) return Optional.empty();
        long now = campaign.lastTick();
        if (!feet.equals(shelterOutOf) || now - shelterOutSaid > 1200) {
            outAsked.clear();
            outShut.clear();
            outSpentAt = -1;
            noWayOutLogged = false;
            steppedOutLogged = true; // Its own line below.
            shelterOutOf = feet.toImmutable();
            shelterOutSaid = now;
            KindredMod.LOGGER.info("{} F-25c6p15: asked for \"{}\" in a portal at {} ({}, its cooldown {}): out of it before the first block; {}",
                    body.entity().getName().getString(), label, feet.toShortString(), world.getRegistryKey().getValue().getPath(),
                    body.entity().hasPortalCooldown() ? "on" : "off", roundPortal(world, feet));
        }
        return stepOut(body, feet, label + ": out of the portal first");
    }

    static final String STEP_OUT = "Step out of the portal to cross back";

    /**
     * The next step of the trip's own way to the portal it came by, for the hurt spell's walk home when that is more than a leg
     * off (F-25c6i7): the walk home with rods and a turn back from the search go this way already. By what it knows: the
     * portal's place, and the ground each walk and made way reads as it goes.
     */
    Optional<PortalRunCampaign.Task> wayHome(NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        return enterPortal(body, policy);
    }

    /** How long it may stand by its lit portal at night without going through before its night's bed comes first again (F-25c6j7a). */
    static final int NIGHT_CROSSING = 1200;
    /** Since when it has been by its lit portal at night, to go through, and when it was last asked (F-25c6j7a). */
    private long nightCrossingSince = -1, nightCrossingAsked = Long.MIN_VALUE / 2, nightCrossingToldAt = Long.MIN_VALUE / 2;

    /**
     * In plain terms: at night, a player about to go through its own lit portal goes through; it does not first make a pocket
     * for its bed beside it or in it.
     *
     * Technical: F-25c6j7a. Its stage is to go through from the Overworld, and the lit portal it knows is within
     * {@link #PORTAL_NEAR}. The night's bed is asked before this leg, and a body crosses only while its plan is to:
     * e40c12r's 202 Kindred, standing in its portal, asked for room for its bed there for over 1,200 ticks, and the blocks it
     * had put round it kept it out for 158 minutes. For at most {@value #NIGHT_CROSSING} ticks in a row: one that cannot get
     * in has its bed after all.
     */
    boolean crossingComesFirst(ServerPlayerEntity player) {
        BlockPos portal = overworldPortal;
        if (stage != StrongholdRunPlanner.Stage.NETHER || !overworld(player) || portal == null
                || player.getBlockPos().getSquaredDistance(portal) > PORTAL_NEAR * PORTAL_NEAR
                || !player.getServerWorld().getBlockState(portal).isOf(Blocks.NETHER_PORTAL)) return false;
        // Held at home, for food or to heal, it does not go through (F-25c6j1, F-25c4ea1): its night as before.
        var bag = player.getInventory();
        if (crossingHeld(player, PortalRunCampaign.foodHeld(player).equals("none"), bag.count(Items.BLAZE_ROD) > 0 || bag.count(Items.BLAZE_POWDER) >= 2,
                campaign.hurtSpell(player))) return false;
        long tick = campaign.lastTick();
        if (nightCrossingSince < 0 || tick - nightCrossingAsked > 200) nightCrossingSince = tick;
        nightCrossingAsked = tick;
        if (tick - nightCrossingSince >= NIGHT_CROSSING) return false;
        if (tick - nightCrossingToldAt >= 20) {
            nightCrossingToldAt = tick;
            KindredMod.LOGGER.info("{} goes through its portal at {} before its bed for the night, {} ticks by it so far (F-25c6j7a)",
                    player.getName().getString(), portal.toShortString(), tick - nightCrossingSince);
        }
        return true;
    }

    private Optional<PortalRunCampaign.Task> enterPortal(NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // No way through without a pickaxe it could soon have (F-25c6n31): before the portal, the walk to it and the way down.
        Optional<PortalRunCampaign.Task> first = pickaxeBeforeThePortal(body, policy, feet);
        if (first.isPresent()) return first;
        // Its raw meat cooked by its lit portal before it goes in (F-25c4ea2).
        if (overworld(player) && overworldPortal != null && feet.getSquaredDistance(overworldPortal) <= COOKS_WITHIN * COOKS_WITHIN
                && !world.getBlockState(feet).isOf(Blocks.NETHER_PORTAL) && world.getBlockState(overworldPortal).isOf(Blocks.NETHER_PORTAL)) {
            Optional<PortalRunCampaign.Task> cooks = campaign.cooksBeforeCrossing(body);
            if (cooks.isPresent()) return cooks;
        }
        if (world.getBlockState(feet).isOf(Blocks.NETHER_PORTAL)) {
            // What it takes across, once an entry (F-25c6j): its food and saturation and the food it holds. In E-40's
            // consoles a crossing's food was never logged; three of seven crossings began at food 6 or less or saturation
            // 0, none was seen to eat after, and all three died within five minutes on the other side.
            if (!stepThroughLogged) {
                stepThroughLogged = true;
                var hunger = player.getHungerManager();
                KindredMod.LOGGER.info("{} steps through the portal from {}: food {}, saturation {}, food held {} (F-25c6j), health {}, {} (E-40u)",
                        player.getName().getString(), world.getRegistryKey().getValue().getPath(), hunger.getFoodLevel(),
                        String.format(java.util.Locale.ROOT, "%.1f", hunger.getSaturationLevel()), PortalRunCampaign.foodHeld(player),
                        String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), PortalRunCampaign.crossingKit(player));
            }
            if (descentPortal != null) endPortalDescent(player, feet, "in the portal");
            if (overworld(player)) caveNote.forget(); // There by whatever way (F-25c6k24c).
            farAcross = null; // Across (F-25c6k24).
            netherDown = null;
            netherDownFor = null;
            dugToPortalWalkFrom = -1;
            makingWayInto = false;
            // Just come through it, the portal will not take it back while its cooldown lasts: standing in it starts the cooldown
            // again every tick, so it never crosses (F-25c6k3i). Hurt and unfed in the Nether, "Back through the portal for food"
            // waited in its arrival portal for the whole watch. A player steps out and back in: out to the nearest cell beside it.
            if (player.hasPortalCooldown()) {
                Optional<PortalRunCampaign.Task> out = stepOut(body, feet, STEP_OUT);
                if (out.isPresent()) {
                    headway = new Headway("in the portal", feet.toImmutable(), 0, "in the portal, stepping out to cross back");
                    return out;
                }
            }
            headway = new Headway("in the portal", feet.toImmutable(), 0, "in the portal, its crossing not yet come");
            if (overworld(player)) campaign.followUps().crossing(player);
            return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "4"), PortalRunCampaign.IN_PORTAL));
        }
        stepThroughLogged = false;
        steppedOutLogged = false;
        noWayOutLogged = false;
        outAsked.clear();
        outShut.clear();
        outSpentAt = -1;
        BlockPos portal = overworld(player) ? overworldPortal : nether(player) ? netherPortal : null;
        // A lit portal it knows by the place it remembers is its portal (F-25c6k45): one that came through and stood in none as it first looked
        // remembers its feet. The place is put right; taken for a portal that is out, its way home was forgotten with the portal in sight.
        if (portal != null && world.isChunkLoaded(portal) && !world.getBlockState(portal).isOf(Blocks.NETHER_PORTAL)) {
            BlockPos place = portal;
            BlockPos beside = campaign.knowledge().nearest(world, WorldKnowledge.Kind.PORTAL, portal, b -> b.isWithinDistance(place, PORTAL_BESIDE)
                    && world.isChunkLoaded(b) && world.getBlockState(b).isOf(Blocks.NETHER_PORTAL)).orElse(null);
            if (beside != null) {
                portal = beside.toImmutable();
                if (overworld(player)) overworldPortal = portal;
                else {
                    netherPortal = portal;
                    netherPortalGuessed = false;
                    netherPortalSeen = true;
                }
                memoryRevision++;
            }
        }
        if (nether(player) && !netherPortalSeen && portal != null && portal.isWithinDistance(feet, PORTAL_LOOK) && world.isChunkLoaded(portal)) {
            // Lit there by its own look: a portal it has kept by sight at that very cell.
            BlockPos place = portal;
            if (world.getBlockState(place).isOf(Blocks.NETHER_PORTAL)
                    && campaign.knowledge().nearest(world, WorldKnowledge.Kind.PORTAL, place, place::equals).isPresent()) {
                netherPortalSeen = true;
                memoryRevision++;
            }
        }
        // Its own portal, seen to be out (F-25c6k45): lit again, or no way through any more. By its own look only. A place it only guessed at
        // (F-31k), or took from its own feet as it came through, stays what it is, but seen empty it is nothing to walk into, or to make a way to.
        if (portal != null && portal.isWithinDistance(feet, PORTAL_LOOK) && world.isChunkLoaded(portal)
                && !world.getBlockState(portal).isOf(Blocks.NETHER_PORTAL) && PortalRunCampaign.portalSeenGone(player, portal)) {
            if (!(nether(player) && (netherPortalGuessed || !netherPortalSeen))) {
                Optional<PortalRunCampaign.Task> light = lightAgain(body, portal);
                if (light.isPresent()) return light;
                forgetPortal(player, portal);
            } else if (!portal.equals(guessTold)) {
                guessTold = portal.toImmutable();
                KindredMod.LOGGER.info("F-25c6k45: {} sees no portal at {}, where it took its way home to be", player.getName().getString(), portal.toShortString());
            }
            portal = null;
        }
        if (portal == null || !world.getBlockState(portal).isOf(Blocks.NETHER_PORTAL)) {
            portal = campaign.knowledge().nearest(world, WorldKnowledge.Kind.PORTAL, feet, b -> world.getBlockState(b).isOf(Blocks.NETHER_PORTAL)).orElse(portal);
        }
        if (portal == null) return Optional.empty();
        // The portal's lowest block: its feet cell.
        while (world.getBlockState(portal.down()).isOf(Blocks.NETHER_PORTAL)) portal = portal.down();
        double off = Math.sqrt(feet.getSquaredDistance(portal));
        int below = feet.getY() - portal.getY();
        double across = Math.hypot(feet.getX() - portal.getX(), feet.getZ() - portal.getZ());
        // Its headway, near or far, its dig down and its made ways included, is the portal's foot getting nearer (F-25c6k3,
        // slices a and b): one clock for the walk to this portal on both sides of PORTAL_NEAR.
        headway = headwayTo(portal, feet, off, below);
        // Another portal than its memory is about: the descent toward the old one ends, and the rest is forgotten (F-25c6k).
        if (!portal.equals(approachPortal)) {
            if (descentPortal != null) endPortalDescent(player, feet, "left the descent: its portal is now " + portal.toShortString());
            approachPortal = portal;
            keptWay.reset();
            keptClimb.reset();
            tellClimb(feet);
            madeWayFrom = -1;
            dugToPortalWalkFrom = -1;
            makingWayInto = false;
            descentRefusals = 0;
            descentGivenUp = false;
            dryStart = null;
            farShaft = null;
            if (!portal.equals(farAcross)) farAcross = null;
            if (!portal.equals(atFoot)) atFoot = null;
            dryStartsSpent.clear();
            walkClock.reset();
            atHeight = false;
            woodFor = null;
        }
        // No pickaxe, and one in its pack in pieces: made before any walk, made way or climb (F-25c4fz).
        // In the Nether too, but badly hurt only once its walk home is refused: with the way open, it is home sooner (F-25c6n24).
        Optional<PortalRunCampaign.Task> pickaxe = overworld(player) ? pickaxeFirst(body, policy)
                : player.getHealth() >= BADLY_HURT || campaign.homeWalkRefused() ? pickaxeInTheNether(body, policy) : Optional.empty();
        if (pickaxe.isPresent()) return pickaxe;
        // Its portal above it with no walkable way up to it (F-25c6r): up to its level by the staircase up, as the dig down
        // goes down to one below. e40c9's 303 Sol, dug in beside its portal for the night, stood 4 to 7 below and 3 to 5
        // across inside rock for its last 46 minutes, every walk in refused and every made way a partial plan that only
        // dug across.
        Optional<PortalRunCampaign.Task> up = climbToPortal(body, portal, feet, below, across);
        if (up.isPresent()) return up;
        // Digging down to it (F-25c6k): step on step, down the staircase the stronghold's descent digs, with its checks, to
        // the portal's level. It ends there, and nowhere above it for being near: five above, with stone between, the walk
        // and the made way cannot go down. Left and come back (another dimension, or off across beyond where it began: a
        // death, the Prepare stage for a worn pick), it ends before anything else, rather than dig down from where it stands.
        if (descentPortal != null) {
            if (player.getServerWorld().getRegistryKey() != descentDimension) {
                endPortalDescent(player, feet, "left the descent: in another dimension");
            } else if (asideWay != null && goneFromAside(asideFrom, feet, asideNeed > 0 ? asideNeed : ASIDE_CELLS)) {
                // Taken elsewhere on its way aside (another step, a fight), it does not dig down where it comes back (F-25c6k20).
                farLeft();
                endPortalDescent(player, feet, "left the descent: gone from its way aside at " + asideFrom.toShortString());
            } else if (descentShaft == null && asideWay == null && (descentFromDry || lastFrom != null ? !dev.kindred.core.route.DryStart.goesOn(across, below, PORTAL_BELOW_ACROSS) : across > PORTAL_BELOW_ACROSS)
                    || descentShaft != null && Math.hypot(feet.getX() - descentShaft.getX(), feet.getZ() - descentShaft.getZ())
                            > (asideHome != null ? Math.max(asideHomeFrom, PORTAL_BELOW_ACROSS) : PORTAL_BELOW_ACROSS) + ASIDE_CELLS && asideNeed == 0) {
                if (descentFromDry) {
                    dryStartsSpent.add(NativeNavigator.cell(descentStart));
                    if (descentShaft == null) descentRefused(player, portal);
                }
                endPortalDescent(player, feet, "left the descent: " + String.format(java.util.Locale.ROOT, "%.1f", across) + " across from the portal");
            } else if (campaign.dugInForTheNight(player)) {
                farLeft();
                endPortalDescent(player, feet, "dug in for the night");
            } else if (below <= 1) {
                if (descentShaft != null && !portal.equals(asideHome)) {
                    farDue = false;
                    farAcross = portal;
                    farAcrossFrom = across;
                    farFoot = feet;
                    farRested = 0;
                    KindredMod.LOGGER.info("{} farther start for its dig down to the portal: down at the portal's level at {}, {} to go across (F-25c6k24)",
                            player.getName().getString(), feet.toShortString(), String.format(java.util.Locale.ROOT, "%.0f", across));
                } else if (off > PORTAL_NEAR) {
                    // Its stairs wind up to 7 off, a step further than the old shaft ended and out of reach of the ways in from there: it
                    // walked and climbed about at the foot. Straight across till it is in reach, with no rest for so short a way.
                    farAcross = portal;
                    farAcrossFrom = across;
                    farFoot = feet;
                    farRested = FAR_REST_SECONDS;
                    KindredMod.LOGGER.info("{} dig down to the portal: its stairs end at {}, {} off, out of reach; straight across (F-25c6k24a)",
                            player.getName().getString(), feet.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", off));
                }
                atFoot = portal;
                atFootReach = Math.max(across, Math.hypot(descentStart.getX() - portal.getX(), descentStart.getZ() - portal.getZ())) + 2;
                atFootSaid = false;
                endPortalDescent(player, feet, "at the portal's level");
                dugToPortalWalkFrom = 0;
                makingWayInto = false;
                madeWaysInto = 0;
                madeWayIntoLogged = false;
            } else {
                Optional<PortalRunCampaign.Task> next = nextPickaxe(body, policy, below + acrossAsLevels(asideNeed));
                if (next.isPresent()) return next;
                if (asideWay != null) {
                    Optional<PortalRunCampaign.Task> on = goAside(body, portal, feet);
                    if (on.isPresent()) return on;
                }
                Optional<PortalRunCampaign.Task> down = campaign.digDownToward(body, portal.getY(), homeward(feet, winding(feet, descentShaft != null ? descentShaft : portal)), DIG_TO_PORTAL);
                if (down.isPresent()) {
                    sayPassedOver(player, feet);
                    return down;
                }
                String why = campaign.digRefusal();
                boolean far = descentShaft != null && !portal.equals(asideHome);
                backUpFirst(descentStart);
                // Down there is where mobs beat it (F-25c6k20): aside through its own rock till it is clear, and down from there. It says
                // nothing of the place for good, so it is not one of the dig's refusals.
                if (forDanger(why)) {
                    Optional<PortalRunCampaign.Task> on = asideFromDanger(body, portal, feet);
                    if (on.isPresent()) return on;
                    farLeft();
                    endPortalDescent(player, feet, "refused (" + why + "); asked again when the danger has lapsed");
                    return Optional.empty();
                }
                // Over a cave's ceiling: aside through the rock, and down from there (F-25c6k24). Off from the portal first, then to
                // the side it is on and to the other: how far the cave goes it cannot see. An ordinary dig too: winding all the way round, it
                // comes over the cave its portal stands in where the old shaft on one side might have missed it.
                if (!dev.kindred.core.route.WaterMarks.forWater(why) && asides < MAX_ASIDES) {
                    asides++;
                    asideTurns = 0;
                    asideFrom = feet;
                    asideWay = awayFrom(portal, feet, asides);
                    KindredMod.LOGGER.info("{} dig down to the portal: no step down at {} ({}); aside through the rock, time {} (F-25c6k24)",
                            player.getName().getString(), feet.toShortString(), why, asides);
                    Optional<PortalRunCampaign.Task> on = goAside(body, portal, feet);
                    if (on.isPresent()) return on;
                }
                if (descentFromDry) dryStartsSpent.add(NativeNavigator.cell(descentStart));
                if (far) farTried.add(NativeNavigator.cell(descentStart));
                endPortalDescent(player, feet, "refused (" + why + "); back to the walk and the made way");
                descentRefused(player, portal, feet, why, far);
            }
        }
        // On a way it knows, to its end (F-25c6k50).
        if (overworld(player)) {
            Optional<PortalRunCampaign.Task> own = knownWay().next(body, portal);
            if (own.isPresent()) return own;
        }
        // Digging down to it in the Nether: step on step, near or far (F-25c6n24).
        if (netherDown != null) {
            Optional<PortalRunCampaign.Task> down = netherDownOn(body, portal, feet, below, across);
            if (down.isPresent()) return down;
        }
        // Dug in for the night in its sealed shelter (the campaign's own knowing, from where it dug in tonight), the walk
        // to its portal is the one walk into it, as before the legs: refused from the shelter, it stays in till daylight
        // rather than dig its way out to the portal in the dark. With the legs at night, a player sealed in five below
        // its portal dug out to it and back, and the night shelter's fixture (F-25c4bx) failed in the suite (F-35c1).
        if (off <= PORTAL_NEAR && portal.equals(farAcross)) {
            farAcross = null;
            KindredMod.LOGGER.info("{} farther start for its dig down to the portal: across to the portal at {}, at {} (F-25c6k24)",
                    player.getName().getString(), portal.toShortString(), feet.toShortString());
        }
        boolean inAir = airHold.holds(world.getTime(), PortalRunCampaign.inTheAir(player));
        if (off <= PORTAL_NEAR || makingWayInto && off <= WAY_INTO_KEPT || campaign.dugInForTheNight(player)) {
            // Within reach and unable to step in, no other bound ends this (F-25c6k3): dug in for the night it is a wait.
            if (campaign.dugInForTheNight(player)) headway = new Headway(WALK_TO_PORTAL, portal.toImmutable(), off, "dug in for the night");
            keptWay.reset();
            madeWayFrom = -1;
            // Refused the walk in from beside it, time and again (F-25c6j7): a way made into it, by the same steps and bound as
            // after its dig down to it. e40c12r's 101 Echo stood one below its portal with a pit in front of it for 116 minutes,
            // refused 340 times, until a dig down to the portal let it make its way in: one stair and one walk.
            PortalRunCampaign.Task walkIn = PortalRunCampaign.goInto(portal, 0.4, PortalRunCampaign.INTO_PORTAL);
            if (!inAir && !campaign.dugInForTheNight(player)) {
                Optional<PortalRunCampaign.Task> past = pastLava(body, portal, feet, walkIn);
                if (past.isPresent()) return past;
            }
            if (!inAir && dugToPortalWalkFrom < 0 && refusedWaysInto < MAX_MADE_WAY_INTO && campaign.setAside(walkIn) && !campaign.dugInForTheNight(player)) {
                refusedWaysInto++;
                makingWayInto = true;
                wayIntoStep = null;
                wayHeldSaid = flintLeftSaid = false;
                refusedWalkIn = true;
                dugToPortalWalkFrom = 0;
                KindredMod.LOGGER.info("{} makes a way into the portal: at {}, the portal at {}, {} off, its walk in refused, way {} of {} (F-25c6j7)",
                        player.getName().getString(), feet.toShortString(), portal.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", off),
                        refusedWaysInto, MAX_MADE_WAY_INTO);
            }
            // At the foot of its own stair down to the portal, a walk into it that got it no nearer is followed by a way
            // made into it through the rock between (F-25c6k): step on step while the plan gives steps, then the walk into
            // it again; at most MAX_MADE_WAY_INTO such ways a descent. Elsewhere the walk into it, as before.
            if (dugToPortalWalkFrom >= 0 && !campaign.dugInForTheNight(player)) {
                if (makingWayInto) {
                    if (inAir && wayIntoStep != null) {
                        if (!wayHeldSaid) KindredMod.LOGGER.info("{} way into the portal kept in the air: {}, at {}, the portal {} off (F-25c6k18)",
                                player.getName().getString(), wayIntoStep.label(), feet.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", off));
                        wayHeldSaid = true;
                        return Optional.of(wayIntoStep);
                    }
                    BlockPos into = portal;
                    Optional<PortalRunCampaign.Task> step = campaign.buildRoute(body, into, pos -> pos.getSquaredDistance(into) <= 1, false, "Make a way into the portal");
                    if (step.isPresent()) {
                        step = Optional.of(campaign.settledFirst(player, step.get(), "Make a way into the portal"));
                        wayIntoStep = step.get();
                        wayIntoAt = campaign.lastTick();
                        return step;
                    }
                    makingWayInto = false;
                    dugToPortalWalkFrom = 0;
                    // The way made, or none to be made: the walk in asked again, and refused again it may make another (F-25c6j7).
                    if (refusedWalkIn) {
                        refusedWalkIn = false;
                        dugToPortalWalkFrom = -1;
                        campaign.takeUpAgain(walkIn);
                        if (standLetGo != null) campaign.takeUpAgain(standLetGo); // The way made may lead to its stand now (F-25c6k52).
                        standLetGo = null;
                    }
                    Optional<PortalRunCampaign.Task> down = beginNetherDown(body, portal, feet, below, across);
                    if (down.isPresent()) return down;
                } else {
                    // A block and a half off or less, the walk in is one step: never a stall for a way to be made.
                    boolean intoStalled = dugToPortalWalkFrom > 0 && off > 1.5 && off > dugToPortalWalkFrom - 1;
                    if (inAir) {
                        // Neither a stall nor a way to be begun until it lands (F-25c6k18): what it walked from stands.
                    } else if (intoStalled && madeWaysInto < MAX_MADE_WAY_INTO) {
                        madeWaysInto++;
                        wayIntoStep = null;
                        wayHeldSaid = flintLeftSaid = false;
                        makingWayInto = true;
                        dugToPortalWalkFrom = 0;
                        // Its own line, apart from the descent's (F-25c6k): a second way it acts, counted on its own, once a descent.
                        if (!madeWayIntoLogged) KindredMod.LOGGER.info("{} make a way into the portal: at {}, the portal at {}, {} off, after its dig down to it (F-25c6k)",
                                player.getName().getString(), feet.toShortString(), portal.toShortString(),
                                String.format(java.util.Locale.ROOT, "%.1f", off));
                        madeWayIntoLogged = true;
                        BlockPos into = portal;
                        Optional<PortalRunCampaign.Task> step = campaign.buildRoute(body, into, pos -> pos.getSquaredDistance(into) <= 1, false, "Make a way into the portal");
                        if (step.isPresent()) {
                            step = Optional.of(campaign.settledFirst(player, step.get(), "Make a way into the portal"));
                            wayIntoStep = step.get();
                            wayIntoAt = campaign.lastTick();
                            return step;
                        }
                        makingWayInto = false;
                    } else if (intoStalled) {
                        KindredMod.LOGGER.info("{} make a way into the portal: spent at {}, {} ways made, the portal {} off (F-25c6k)",
                                player.getName().getString(), feet.toShortString(), madeWaysInto, String.format(java.util.Locale.ROOT, "%.1f", off));
                        dugToPortalWalkFrom = -1;
                    } else {
                        dugToPortalWalkFrom = off;
                    }
                }
            }
            // Its interior's foot a step up from its stand with no head room over the stand for the jump: to the stand, and
            // the cell over its head cleared (F-25c6r1). Before, the walk in was refused there and nothing else was asked.
            // Not where the walk in finds its way as things stand, by a side with nothing over it (F-25c6k45).
            Optional<PortalRunCampaign.Task> stepUp = stepUpInto(body, portal);
            // Nor to a stand no way leads to (F-25c6k52): refused, it is let go, and the walk in asked, whose refusal has the way in made. e40c19's
            // 606 Sol, six from its portal with rock between, was sent to such a stand for 17 minutes, a climb each time that walk was set aside.
            if (stepUp.isPresent() && campaign.setAside(stepUp.get())) {
                if (!portal.equals(standLetGoFor)) KindredMod.LOGGER.info("F-25c6k52: {} lets its stand by the portal at {} go, no way to it from {}, {} off",
                        player.getName().getString(), portal.toShortString(), feet.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", off));
                standLetGoFor = portal.toImmutable();
                standLetGo = stepUp.get();
                stepUp = Optional.empty();
            }
            if (stepUp.isPresent() && walksIn(player, portal, feet, walkIn)) return Optional.of(walkIn);
            if (stepUp.isPresent()) return stepUp;
            return Optional.of(walkIn);
        }
        refusedWaysInto = 0;
        if (refusedWalkIn) { // Gone from beside it before that way was made.
            refusedWalkIn = false;
            makingWayInto = false;
            dugToPortalWalkFrom = -1;
        }
        // Fetching the wood its dig down lacks (F-25c6k6): until it has enough, not back to the portal between two trees.
        if (woodFor != null) {
            Optional<PortalRunCampaign.Task> wood = woodForDig(body, policy, portal, below);
            if (wood.isPresent()) return wood;
        }
        // Gone from the portal's level, or off along it, before it was across (called up for food, a fight): that way across is over.
        // From up there it would be a staircase dug wherever it stood, over the same water (F-25c6k24, the lead's review).
        if (farAcross != null && (Math.abs(below) >= PORTAL_FAR_BELOW || across > farAcrossFrom + ASIDE_CELLS)) {
            KindredMod.LOGGER.info("{} farther start for its dig down to the portal: way across left at {}, {} above the portal and {} across; from the same start again (F-25c6k24)",
                    player.getName().getString(), feet.toShortString(), below, String.format(java.util.Locale.ROOT, "%.0f", across));
            farAcross = null;
            farAgain = farTop != null && portal.equals(farPortal);
            farDue |= farAgain;
        }
        caveLater(player, portal, below);
        // Its dig down broke into water: from well clear of it instead (F-25c6k24).
        if (farDue && portal.equals(farPortal) && dryStart == null && overworld(player) && below >= PORTAL_FAR_BELOW && !descentGivenUp) {
            Optional<PortalRunCampaign.Task> own = byItsOwnWay(body, portal, below);
            if (own.isPresent()) return own;
            Optional<PortalRunCampaign.Task> far = fartherStart(body, policy, portal, feet, below);
            if (far.isPresent()) return far;
        }
        // Down at its level some way off: rested first, at the foot of its own shaft and nowhere further on, since the way across is a dark cave's (F-25c6k24).
        if (portal.equals(farAcross) && feet.getSquaredDistance(farFoot) <= 2 && player.getHealth() < FAR_HEALTH && player.getHungerManager().getFoodLevel() >= 18 && farRested < FAR_REST_SECONDS) {
            farRested += 4;
            return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "4"), FAR_REST));
        }
        // Then straight across to it through the rock, a block's bridge over a drop, no step but one that closes on it (F-25c6k24).
        // Left to the walk and the made way it went back up its own stairs and down again, each partial plan another way.
        if (portal.equals(farAcross)) {
            // Two cells a block across for a level's three, the next pickaxe made as on the way down (F-25c6k6).
            Optional<PortalRunCampaign.Task> next = nextPickaxe(body, policy, (int) Math.ceil(across * 2 / 3));
            if (next.isPresent()) return next;
        }
        if (portal.equals(farAcross) && pickaxeUses(player) > 0) {
            Optional<PortalRunCampaign.Task> on = campaign.digToward(body, portal.down(), FAR_ACROSS);
            if (on.isPresent()) return on;
        }
        // On its way back to dry ground to dig down from there (F-25c6k4).
        if (dryStart != null) {
            Optional<PortalRunCampaign.Task> fromDry = fromDryStart(body, portal, feet, below, across);
            if (fromDry.isPresent()) return fromDry;
        }
        // Far below and off to the side, and no nearer it for a while, it makes for the portal's column at its own height, and
        // digs down once it is by it (F-25c6k5). A leg on the straight line down to the portal ends inside rock, where no way is walked to: on
        // e40c12's 20261030 the portal was 90 down and 140 across from the flooded cave two of its players were held in,
        // and each walk there took them back down into the water they had just climbed out of, for the rest of the run.
        BlockPos aim = aimAtHeight(player, portal, feet, off, below, across);
        BlockPos toward = Math.sqrt(feet.getSquaredDistance(aim)) > PORTAL_LEG ? PortalRunCampaign.legToward(feet, aim, PORTAL_LEG) : aim;
        // Afloat over it, far above and inside the dig's own ring: no walk or made way goes down through the water's floor, so it goes back
        // to dry ground to dig from at once, not when the walk has ended (F-35c2). Kept to its walk it swam on to the portal's column, and out again.
        if (digsFromDry(player, portal, feet, below, across)) {
            Optional<PortalRunCampaign.Task> own = byItsOwnWay(body, portal, below);
            if (own.isPresent()) return own;
        }
        if (digsFromDry(player, portal, feet, below, across) && chooseDryStart(player, portal, feet)) {
            Optional<PortalRunCampaign.Task> fromDry = fromDryStart(body, portal, feet, below, across);
            if (fromDry.isPresent()) return fromDry;
        }
        // Neither way found from here, it climbs: kept to for a few blocks, and then the made way and the dig down asked for from up there
        // before the walk, which leads back down (F-35c3). Nothing given here goes on to the campaign's own climb.
        climber = player.getName().getString();
        boolean climbs = keptClimb.holds(NativeNavigator.cell(feet), player.isOnGround(), campaign.lastTick());
        tellClimb(feet);
        // The danger its dig from a last place waited for has lapsed: asked again there and then, a climb kept or not (F-25c6k25). Left to when the climb had
        // ended, it was asked under a roof it could not dig, 1,700 to 3,300 ticks later.
        if (portal.equals(dangerFor) && !waitsForDanger(portal) && player.isOnGround() && lastPlace(portal, player, feet)) {
            Optional<PortalRunCampaign.Task> down = digsFromHere(body, policy, portal, feet, below, across);
            if (down.isPresent()) {
                dangerFor = null;
                keptClimb.refused();
                tellClimb(feet);
                return down;
            }
        }
        if (climbs) {
            noWayAt = campaign.lastTick();
            return Optional.empty();
        }
        if (keptClimb.gotUp()) keptWay.climbed();
        // Up out of there, no way that leads back down into it for a while, walked or made (F-35c3): on up while walls stand round it, and in the
        // open to a start for its dig farther off. Every way toward a portal under the pit ends in the pit, which is the nearest to it.
        if (keptClimb.outOf(NativeNavigator.cell(feet), campaign.lastTick()) && leadsBack(body, toward)) {
            if (keptClimb.tellWay()) KindredMod.LOGGER.info("F-35c3: {} takes no way from {} back down to {}, the bottom it climbed out of", climber, feet.toShortString(), NativeNavigator.pos(keptClimb.pit()).toShortString());
            // Its dig down from here, before it climbs on (the lead): in the pit it was refused, and from three up it was 27 over the portal in 6,000
            // ticks where a climb right out had not begun one. Where it is given up, or water was met by, on up.
            Optional<PortalRunCampaign.Task> down = digsFromHere(body, policy, portal, feet, below, across);
            if (down.isPresent()) return down;
            if (!PortalRunCampaign.outInTheOpen(player)) {
                noWayAt = climbsOnAt = campaign.lastTick();
                return Optional.empty();
            }
            Optional<PortalRunCampaign.Task> far = awayFromItsPit(body, policy, portal, feet, below);
            if (far.isPresent()) return far;
        }
        // One of the two at a time, kept to until it ends or gets nowhere (F-35c2). Chosen between at every ask, by whether the
        // portal was nearer than at the last one, they took turns while one walk ran, and led to and fro.
        long now = world.getTime();
        var way = keptWay.ask(now, off);
        if (keptWay.begun() && now - keptWaySaid >= 200) {
            keptWaySaid = now;
            KindredMod.LOGGER.info("F-35c2: {} keeps to {} from {}, the portal {} off", player.getName().getString(),
                    way == dev.kindred.core.route.KeptWay.Way.WALK ? "its walk to the portal" : "the way it makes to the portal", feet.toShortString(),
                    String.format(java.util.Locale.ROOT, "%.1f", off));
        }
        if (way == dev.kindred.core.route.KeptWay.Way.WALK) {
            return Optional.of(PortalRunCampaign.go(toward, 2, true, TO_PORTAL));
        }
        // A way to it made last time gained nothing, and the portal is far below, under it: no way made walks or digs down
        // (the route planner digs only across and climbs), so it digs down to it. On e40c8's 8675309 Echo and 606 Sol
        // stood over their portals 97 down for the rest of the run, the walk ending where they stood and every made way
        // a partial plan of the 2,500 positions that only walked (14,857 and 11,881 "Walk to the portal" goal lines).
        // In the Overworld only: a dig down toward a portal over the Nether's lava lakes wants its own evidence first.
        // Judged as a way is begun, and as a step of it ends.
        boolean judged = keptWay.begun() || keptWay.stepDone() && !keptWay.running();
        boolean wayFutile = judged && madeWayFrom >= 0 && off > madeWayFrom - 2;
        if (judged && !wayFutile || madeWayFrom < 0) madeWayFrom = off;
        // At its level some way off, down stairs of its own from before (a death since), and neither walk nor made way any nearer:
        // straight across, as from the foot of its way down (F-25c6k24). Only to a portal it has met water over.
        if (wayFutile && overworld(player) && farAcross == null && portal.equals(farPortal) && Math.abs(below) < PORTAL_FAR_BELOW && pickaxeUses(player) > 0) {
            Optional<PortalRunCampaign.Task> on = campaign.digToward(body, portal.down(), FAR_ACROSS);
            if (on.isPresent()) {
                farAcross = portal;
                farAcrossFrom = across;
                farFoot = feet;
                farRested = 0;
                KindredMod.LOGGER.info("{} farther start for its dig down to the portal: at the portal's level again at {}, {} to go across (F-25c6k24)",
                        player.getName().getString(), feet.toShortString(), String.format(java.util.Locale.ROOT, "%.0f", across));
                return on;
            }
        }
        if (wayFutile) {
            Optional<PortalRunCampaign.Task> own = byItsOwnWay(body, portal, below);
            if (own.isPresent()) return own;
        }
        if (wayFutile && overworld(player) && below >= PORTAL_FAR_BELOW && across <= PORTAL_BELOW_ACROSS && (!descentGivenUp || lastPlace(portal, player, feet)) && !waitsForDanger(portal)) {
            // Not begun with too little pickaxe to finish it (F-25c6k6): the wood for more first.
            Optional<PortalRunCampaign.Task> wood = woodForDig(body, policy, portal, below + dangerAsLevels(feet, portal));
            if (wood.isPresent()) return wood;
            // By water a dig of its own broke into, for this portal or another: not here again (F-25c6k24).
            boolean last = lastPlace(portal, player, feet);
            if (last) {
                // But with no farther start left, from here after all, once a place (F-25c6k25).
                tellLast(player, feet);
            } else if (campaign.waterMarks().clearOf(world.getRegistryKey(), NativeNavigator.cell(feet)) < dev.kindred.core.route.WaterMarks.clear(0)) {
                farStartsFor(portal);
                if (farFailed < dev.kindred.core.route.WaterMarks.STARTS) {
                    farDue = true;
                    Optional<PortalRunCampaign.Task> far = fartherStart(body, policy, portal, feet, below);
                    if (far.isPresent()) return far;
                }
                return madeWay(body, toward);
            }
            // Afloat over it, with dry ground it stood on further out and none near: back there first (F-25c6k4).
            if (chooseDryStart(player, portal, feet)) {
                Optional<PortalRunCampaign.Task> fromDry = fromDryStart(body, portal, feet, below, across);
                if (fromDry.isPresent()) return fromDry;
            }
            lastFrom = last ? feet : null;
            Optional<PortalRunCampaign.Task> down = beginDescent(body, portal, feet, below, across);
            if (down.isPresent()) return down;
        }
        // In the Nether above its portal, and no made way any nearer (F-25c6n24).
        if (wayFutile && toward.equals(portal)) {
            Optional<PortalRunCampaign.Task> down = beginNetherDown(body, portal, feet, below, across);
            if (down.isPresent()) return down;
        }
        if (keptWay.running() && madeStep != null) return Optional.of(madeStep);
        BlockPos leg = toward;
        Optional<PortalRunCampaign.Task> made = madeWay(body, leg);
        // No way on across at its level, and in water: that is where the water is too, and this start has failed (F-25c6k24).
        if (made.isEmpty() && portal.equals(farAcross) && player.isTouchingWater()) {
            farAcross = null;
            backUpFirst(farTop);
            waterMet(player, portal, feet, true, false);
        }
        return made;
    }

    /** Whether the way to {@code leg} goes down into the pit it climbed out of (F-35c3). In the air none is planned: as it was last found. */
    private boolean leadsBack(NativePlayerBody body, BlockPos leg) {
        if (campaign.buildRoute(body, leg, pos -> pos.getSquaredDistance(leg) <= 3 * 3, false, WAY_TO_PORTAL).isPresent()) wayLedBack = campaign.wayGoes(keptClimb::into);
        else if (body.entity().isOnGround()) wayLedBack = false;
        return wayLedBack;
    }

    private boolean wayLedBack;

    /** Its dig down to {@code portal} begun where it stands, or the wood for it, by the tests a made way that gained nothing is followed by (F-25c6k); else empty. */
    private Optional<PortalRunCampaign.Task> digsFromHere(NativePlayerBody body, EditPolicy.ServerPolicy policy, BlockPos portal, BlockPos feet, int below, double across) {
        var player = body.entity();
        // A way it knows needs no portal under it (F-25c6k50): 31102026 Echo, 17 across, climbed on by hand.
        Optional<PortalRunCampaign.Task> own = byItsOwnWay(body, portal, below);
        if (own.isPresent()) return own;
        if (!overworld(player) || below < PORTAL_FAR_BELOW || across > PORTAL_BELOW_ACROSS || waitsForDanger(portal)) return Optional.empty();
        // With no farther start left, here too, once a place (F-25c6k25): kept from it for the marks, it climbed on to the top.
        boolean last = lastPlace(portal, player, feet);
        if (!last && (descentGivenUp || campaign.waterMarks().clearOf(player.getServerWorld().getRegistryKey(), NativeNavigator.cell(feet)) < dev.kindred.core.route.WaterMarks.clear(0))) return Optional.empty();
        Optional<PortalRunCampaign.Task> wood = woodForDig(body, policy, portal, below + dangerAsLevels(feet, portal));
        if (wood.isPresent()) return wood;
        if (last) tellLast(player, feet);
        lastFrom = last ? feet : null;
        return beginDescent(body, portal, feet, below, across);
    }

    private void tellLast(ServerPlayerEntity player, BlockPos feet) {
        KindredMod.LOGGER.info("{} dig down to the portal: no farther start left; tries it from where it stands, {}, {} from its nearest water mark, time {}{} (F-25c6k25)",
                player.getName().getString(), feet.toShortString(), campaign.waterMarks().nearest(player.getServerWorld().getRegistryKey(), NativeNavigator.cell(feet))
                        .map(at -> String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(at.squaredDistance(NativeNavigator.cell(feet))))).orElse("none"), lastTried.size() + 1,
                lastTried.size() + 1 == dev.kindred.core.route.WaterMarks.LAST_TRIES ? ", the last for this portal" : "");
    }

    /**
     * Out in the open over its pit (F-35c3): to a start for its dig down {@value dev.kindred.core.route.WaterMarks#APART} blocks from there or
     * more, as from water a dig met (F-25c6k24), but with no mark set, for none was met. A dig given up was given up at that pit: from
     * there it has its tries again, bounded by the farther starts'. Empty with none left, or none to go to.
     */
    private Optional<PortalRunCampaign.Task> awayFromItsPit(NativePlayerBody body, EditPolicy.ServerPolicy policy, BlockPos portal, BlockPos feet, int below) {
        if (!overworld(body.entity()) || below < PORTAL_FAR_BELOW) return Optional.empty();
        farStartsFor(portal);
        if (farFailed >= dev.kindred.core.route.WaterMarks.STARTS) return Optional.empty();
        farPit = keptClimb.pit();
        farTried.add(farPit);
        farDue = true;
        descentGivenUp = false;
        descentRefusals = 0;
        return fartherStart(body, policy, portal, feet, below);
    }

    /** The pit it leaves for a farther start, or null: gone away from as from a mark, where there is none (F-35c3). */
    private dev.kindred.core.route.Cell farPit;
    static final String AWAY_FROM_PIT = "Away from its pit to dig down to the portal";

    /** In the water, or bobbing over it. */
    private static boolean inWaterHere(ServerPlayerEntity player, BlockPos feet) {
        return player.isTouchingWater() || player.getServerWorld().getFluidState(feet.down()).isIn(net.minecraft.registry.tag.FluidTags.WATER);
    }

    /**
     * Whether a dig down to {@code portal} is all that is left from here, were it on dry ground (F-35c2): the same tests as before its dig
     * where it stands, and pickaxe enough to begin without fetching wood first. Short of that, or by water a dig broke into, as before.
     */
    private boolean digsFromDry(ServerPlayerEntity player, BlockPos portal, BlockPos feet, int below, double across) {
        return below >= PORTAL_FAR_BELOW && across <= PORTAL_BELOW_ACROSS && inWaterHere(player, feet) && overworld(player) && !descentGivenUp && !waitsForDanger(portal)
                && dev.kindred.core.survival.DigBudget.verdict(below + dangerAsLevels(feet, portal), digUses(player)) == dev.kindred.core.survival.DigBudget.Verdict.BEGIN
                && campaign.waterMarks().clearOf(player.getServerWorld().getRegistryKey(), NativeNavigator.cell(feet)) >= dev.kindred.core.route.WaterMarks.clear(0);
    }

    /** The next step of the way it makes to {@code leg}, kept as the one it is at (F-35c2). */
    private Optional<PortalRunCampaign.Task> madeWay(NativePlayerBody body, BlockPos leg) {
        var player = body.entity();
        Optional<PortalRunCampaign.Task> step = campaign.buildRoute(body, leg, pos -> pos.getSquaredDistance(leg) <= 3 * 3, false, WAY_TO_PORTAL);
        madeStep = step.orElse(null);
        // None is planned in the air, bobbing on the water say: that is no verdict. No way to make is, and the walk is asked for next.
        if (step.isEmpty() && (player.isOnGround() || player.isTouchingWater())) {
            keptWay.ended(dev.kindred.core.route.KeptWay.Way.MAKE, false);
            noWayAt = campaign.lastTick();
        }
        return step;
    }

    /**
     * A mob it sees within {@code range}: fought when within the fight's own reach ({@link NativeFightAction#REACH}), as
     * the fight measures it; otherwise closed on first (F-25c6m). Its sight of a blaze reaches 32 in a box, the fight's
     * reach 24: in e40c7 on 303 the fight was asked for a blaze beyond it and broke off at once, three times in a second,
     * and no rod was taken.
     *
     * F-25c6m2, judged only from what it sees ({@link WorldKnowledge.Looks#firstSeen}, at most {@value #SAFE_LOOKS} sight
     * lines a decision): the close ends on a stand within {@link #CLOSE} of the mob with no lava in the nine cells round
     * its feet nor two on toward the mob, each of those cells seen ({@link #safeNear}); with none seen, no close is
     * asked. Within reach, a fight is asked only where it sees ground within strike range of the mob's column
     * ({@link #strikeGround}); a blaze over open lava is not fought from the rim. Either way the trip's next step has the
     * turn (the blaze looked for about the fortress, or on across the Nether), and the next plan asks again, so a blaze
     * that comes within reach is fought then. Over open lava the close walked to the rim and the fight, unable to close
     * in, stood there its 300 ticks, again and again: at a lava edge for most of 2,400 ticks in the probe, where a
     * fireball's knock would put it in the lava.
     */
    private Optional<PortalRunCampaign.Task> fightOrClose(ServerPlayerEntity player, Class<? extends LivingEntity> type, double range,
                                                          String fightLabel, String closeLabel) {
        LivingEntity mob = inSight(player, type, range);
        if (mob == null) return Optional.empty();
        String name = player.getName().getString(), kind = mob.getType().getName().getString().toLowerCase(Locale.ROOT);
        long off = Math.round(Math.sqrt(player.squaredDistanceTo(mob)));
        var looks = WorldKnowledge.looks(player, SAFE_LOOKS);
        var navigator = new NativeNavigator(player.getServerWorld());
        if (player.squaredDistanceTo(mob) <= NativeFightAction.REACH * NativeFightAction.REACH) {
            if (strikeGround(player, mob, looks, navigator)) return fight(player, type, range, fightLabel);
            if (!mob.getUuid().equals(noStrikeFor)) {
                noStrikeFor = mob.getUuid();
                KindredMod.LOGGER.info("F-25c6m2: {} sees no ground within strike range of the {} {} blocks off; no fight asked", name, kind, off);
            }
            return Optional.empty();
        }
        Optional<BlockPos> stand = safeNear(player, mob, looks, navigator);
        if (stand.isEmpty()) {
            if (!mob.getUuid().equals(noSafeFor)) {
                noSafeFor = mob.getUuid();
                KindredMod.LOGGER.info("F-25c6m2: {} sees no safe ground near the {} {} blocks off; no close asked", name, kind, off);
            }
            return Optional.empty();
        }
        closeSeenAt = campaign.lastTick();
        if (!mob.getUuid().equals(closingOn)) {
            closingOn = mob.getUuid();
            KindredMod.LOGGER.info("F-25c6m: {} closes on the {} {} blocks off before fighting it, to {}", name, kind, off, stand.get().toShortString());
        }
        return fighting(mob, Optional.of(PortalRunCampaign.goWary(stand.get(), 1, true, closeLabel, wanted())));
    }

    /** How near a close on a mob ends, in blocks: well within the fight's reach, so the handoff does not flap (F-25c6m). */
    static final double CLOSE = 12;
    /** The walk up to an enderman seen beyond the fight's reach (F-25c6i11). */
    static final String CLOSE_ON_ENDERMAN = "Close on the enderman";
    /** Ticks out of its sight after which the enderman walked up to is given up: the fight's own. */
    static final int CLOSE_UNSEEN = 60;
    /** When the mob it closes on was last seen. */
    private long closeSeenAt;

    /**
     * Whether the enderman it walks up to is lost (F-25c6i11): gone, dead, or out of its sight for {@link #CLOSE_UNSEEN}
     * ticks. Unlike a blaze, one may be off across the country in a blink; the walk to where it stood is not finished.
     */
    boolean endermanLost(ServerPlayerEntity player) {
        if (closingOn == null) return false;
        boolean seen = player.getServerWorld().getEntity(closingOn) instanceof LivingEntity mob && mob.isAlive() && player.canSee(mob);
        if (seen) closeSeenAt = campaign.lastTick();
        return !seen && campaign.lastTick() - closeSeenAt > CLOSE_UNSEEN;
    }
    /** Sight lines a decision may cast to judge ground near a mob (F-25c6m2). */
    static final int SAFE_LOOKS = 96;
    /** How far down from the mob a stand is looked for, and how far below it the mob may hover for a strike (F-25c6m2). */
    static final int BELOW = 6, STRIKE_BELOW = 4;
    /** The mob last closed on, and the last with no safe ground or no ground to strike from, so each line is said once. */
    private java.util.UUID closingOn, noSafeFor, noStrikeFor;

    /**
     * F-25c6m2: the nearest stand to it within {@link #CLOSE} of the mob's column that it sees as safe: a stand it can
     * stand on with its floor seen, and the nine floor cells round its feet and the two on toward the mob each seen and
     * none of them lava (nor lava at the feet's own height). A cell it cannot see is not known safe. Nothing unseen is
     * read: the place's own blocks rule a candidate out before a sight line is spent on it, as {@code firstSeen} allows.
     */
    private Optional<BlockPos> safeNear(ServerPlayerEntity player, LivingEntity mob, WorldKnowledge.Looks looks, NativeNavigator navigator) {
        var world = player.getServerWorld();
        BlockPos column = mob.getBlockPos();
        var stands = new ArrayList<BlockPos>();
        int r = (int) CLOSE;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz > CLOSE * CLOSE) continue;
            for (int dy = 0; dy >= -BELOW; dy--) {
                BlockPos feet = column.add(dx, dy, dz);
                if (!world.isChunkLoaded(feet)) break;
                if (navigator.standable(feet)) {
                    if (clearOfLava(world, feet, column)) stands.add(feet);
                    break;
                }
            }
        }
        stands.sort(java.util.Comparator.comparingDouble(b -> b.getSquaredDistance(player.getBlockPos())));
        for (BlockPos feet : stands) {
            if (looks.rays() >= SAFE_LOOKS) break;
            if (campaign.blocked(feet) || campaign.unreachable(feet)) continue;
            if (seenAll(looks, floorAround(feet, column))) return Optional.of(feet);
        }
        return Optional.empty();
    }

    /**
     * F-25c6m2: ground it sees within strike range of the mob's column: a stand within two of it, the mob at most
     * {@link #STRIKE_BELOW} over the stand, its floor seen.
     */
    private boolean strikeGround(ServerPlayerEntity player, LivingEntity mob, WorldKnowledge.Looks looks, NativeNavigator navigator) {
        var world = player.getServerWorld();
        BlockPos column = mob.getBlockPos();
        var floors = new ArrayList<BlockPos>();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            for (int dy = 1; dy >= -STRIKE_BELOW; dy--) {
                BlockPos feet = column.add(dx, dy, dz);
                if (!world.isChunkLoaded(feet)) break;
                if (navigator.standable(feet)) {
                    floors.add(feet.down());
                    break;
                }
            }
        }
        floors.sort(java.util.Comparator.comparingDouble(b -> b.getSquaredDistance(player.getBlockPos())));
        return looks.firstSeen(floors, b -> true).isPresent();
    }

    /** No lava in {@link #floorAround}, nor at the feet's height over it (F-25c6m2). */
    private static boolean clearOfLava(ServerWorld world, BlockPos feet, BlockPos mob) {
        for (BlockPos at : floorAround(feet, mob)) {
            if (world.getFluidState(at).isIn(net.minecraft.registry.tag.FluidTags.LAVA)
                    || world.getFluidState(at.up()).isIn(net.minecraft.registry.tag.FluidTags.LAVA)) return false;
        }
        return true;
    }

    /** The nine floor cells round {@code feet} and the floor cell two on from it toward {@code mob}: with the nine, the two on toward it (F-25c6m2). */
    private static List<BlockPos> floorAround(BlockPos feet, BlockPos mob) {
        var cells = new ArrayList<BlockPos>();
        BlockPos floor = feet.down();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) cells.add(floor.add(dx, 0, dz));
        double hx = mob.getX() - feet.getX(), hz = mob.getZ() - feet.getZ(), length = Math.hypot(hx, hz);
        if (length >= 1) for (int step = 2; step <= 2; step++) {
            BlockPos on = BlockPos.ofFloored(feet.getX() + 0.5 + hx / length * step, floor.getY(), feet.getZ() + 0.5 + hz / length * step);
            if (!cells.contains(on)) cells.add(on);
        }
        return cells;
    }

    /** Each of {@code cells} seen from its eyes, one sight line each (F-25c6m2). */
    private static boolean seenAll(WorldKnowledge.Looks looks, List<BlockPos> cells) {
        for (BlockPos cell : cells) if (looks.firstSeen(List.of(cell), b -> true).isEmpty()) return false;
        return true;
    }

    /**
     * Which way its next step down goes (F-25c6k): its staircase winds down on a ring beside the portal's column, in the
     * rock rather than over the portal's chamber, whose open height is a drop no step down takes. Six or more off across,
     * toward the column; three to six, round it, a quarter turn from the way toward it; nearer, away from it. A straight
     * staircase ends as far across as it went down; one over the chamber ends at its ceiling.
     */
    static Direction headingDown(BlockPos feet, BlockPos portal) {
        int dx = portal.getX() - feet.getX(), dz = portal.getZ() - feet.getZ();
        Direction toward = dx == 0 && dz == 0 ? Direction.NORTH
                : Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST) : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
        double across = Math.hypot(dx, dz);
        return across >= DOWN_RING_OUTER ? toward : across >= DOWN_RING_INNER ? toward.rotateYClockwise() : toward.getOpposite();
    }

    /** The column it stands in on its way down to its portal, and the one it stepped down from to there: {@link #winding}. */
    private BlockPos windingAt, windingFrom;
    private boolean windingSaid;

    /**
     * {@link #headingDown}, but never straight back under the cell it stepped down from (F-25c6k24a). At the ring's edge that rule
     * alone turned it out one step and back the next, for good: a shaft two cells wide, each step's floor dug from under the
     * one before, that nobody climbs out of. From every place within the dig's reach its staircase came to that. Turned on
     * once more instead, it winds all the way round, and what it came down it can go up again.
     */
    private Direction winding(BlockPos feet, BlockPos round) {
        // By columns: it steps out over the next one before it comes down in it.
        if (windingAt == null || feet.getX() != windingAt.getX() || feet.getZ() != windingAt.getZ()) {
            windingFrom = windingAt;
            windingAt = feet;
        }
        Direction way = winding(feet, windingFrom, round);
        if (!windingSaid && way != headingDown(feet, round)) {
            windingSaid = true;
            KindredMod.LOGGER.info("{} dig down to the portal: winds on at {} rather than back under its own stairs (F-25c6k24a)", descentWho, feet.toShortString());
        }
        return way;
    }

    /** Which way the next step down from {@code feet} goes, stepped down to from {@code from} (null for none), winding round {@code round}. */
    static Direction winding(BlockPos feet, BlockPos from, BlockPos round) {
        Direction way = headingDown(feet, round);
        BlockPos next = feet.offset(way);
        return from != null && next.getX() == from.getX() && next.getZ() == from.getZ() ? way.rotateYClockwise() : way;
    }

    /** Whether it had a pickaxe when its trip for wood was last asked for: with none it has no bound of its own, and the leg's clock runs (F-25c6k6a). */
    private boolean woodPickaxe;

    /** Every pass of the campaign's (F-25c6k6a): the trip for wood goes on whatever it does meanwhile, a night {@code dugIn} left out. */
    void woodTripPass(long tick, boolean dugIn) {
        woodSearch.pass(tick, dugIn);
    }

    /** Its trip for wood is over, with it or without: the way back is judged from here (F-25c6k6a). */
    private void woodTripOver() {
        if (woodFor == null) return;
        woodFor = null;
        campaign.legAfresh();
    }

    /**
     * Clear of the danger at {@code feet} (F-25c6k20a): down from here, and back toward where it was going on the way, not at the bottom. That
     * is the column its dig wound round before: the portal's, or the one a farther start keeps clear of the water by.
     */
    private void homeFromAside(BlockPos portal, BlockPos feet) {
        if (asideHome == null) asideHome = descentShaft != null ? descentShaft : portal;
        descentShaft = asideHome;
        asideHomeFrom = Math.hypot(feet.getX() - asideHome.getX(), feet.getZ() - asideHome.getZ());
        KindredMod.LOGGER.info("{} dig down to the portal: clear of the danger at {}, {} across from {}; back toward it on the way down (F-25c6k20a)", descentWho, feet.toShortString(),
                String.format(java.util.Locale.ROOT, "%.0f", asideHomeFrom), asideHome.toShortString());
    }

    /** Which way its next step down goes: {@code way}, or after an aside from a danger the one that brings it nearer again and no danger bars (F-25c6k20a). */
    private Direction homeward(BlockPos feet, Direction way) {
        if (asideHome == null) return way;
        return dev.kindred.core.route.HomeFromAside.way(NativeNavigator.cell(feet), windingFrom == null ? null : NativeNavigator.cell(windingFrom), NativeNavigator.cell(asideHome),
                DOWN_RING_OUTER, side -> campaign.dangerBarsDig(feet.offset(Direction.valueOf(side.name())).down())).map(side -> Direction.valueOf(side.name())).orElse(way);
    }

    /** The uses left on every pickaxe it holds (F-25c6k6). */
    static int pickaxeUses(ServerPlayerEntity player) {
        int uses = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isIn(net.minecraft.registry.tag.ItemTags.PICKAXES)) uses += stack.getMaxDamage() - stack.getDamage();
        }
        return uses;
    }

    /** What its pickaxes and its wood dig (F-25c6k6, {@link dev.kindred.core.survival.DigBudget}). */
    private static int digUses(ServerPlayerEntity player) {
        int sticks = 0, planks = 0, logs = 0, tables = 0;
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isOf(Items.STICK)) sticks += stack.getCount();
            else if (stack.isIn(net.minecraft.registry.tag.ItemTags.PLANKS)) planks += stack.getCount();
            else if (stack.isIn(net.minecraft.registry.tag.ItemTags.LOGS)) logs += stack.getCount();
            else if (stack.isOf(Items.CRAFTING_TABLE)) tables += stack.getCount();
        }
        return dev.kindred.core.survival.DigBudget.has(pickaxeUses(player), sticks, planks, logs, tables > 0);
    }

    /**
     * Before its dig down to {@code portal}, {@code below} it (F-25c6k6): a step toward the wood for the stone pickaxes it lacks,
     * or empty once it may begin. With none at all, a pickaxe by Prepare's own chain. A near miss fetches wood only with a tree
     * near. On e40c12r six players wore out the one pickaxe they had part-way down and stood there for the rest of the run.
     */
    private Optional<PortalRunCampaign.Task> woodForDig(NativePlayerBody body, EditPolicy.ServerPolicy policy, BlockPos portal, int below) {
        var player = body.entity();
        int has = digUses(player);
        if (!portal.equals(woodSearchFor)) {
            woodSearchFor = portal;
            woodSearch.reset();
        }
        // Judged by what it set out for till the trip is over: by where it has got to, or by another way down, it was over and begun again (F-25c6k6a).
        int levels = woodSearch.levels(below);
        var verdict = dev.kindred.core.survival.DigBudget.verdict(levels, has);
        // Begun on a near miss it stays one: its own climb out had made it "wood first", with no limit on how far (F-25c6k6a).
        if (woodSearch.nearMiss() && verdict == dev.kindred.core.survival.DigBudget.Verdict.WOOD_FIRST) verdict = dev.kindred.core.survival.DigBudget.Verdict.WOOD_IF_NEAR;
        boolean near = verdict == dev.kindred.core.survival.DigBudget.Verdict.WOOD_IF_NEAR
                && campaign.treeWithin(player, woodSearch.nearMiss() ? woodFrom : player.getBlockPos(), dev.kindred.core.survival.DigBudget.TREE_NEAR);
        String said = verdict + (near ? " near" : "") + " " + portal.toShortString();
        if (!said.equals(budgetSaid)) {
            budgetSaid = said;
            KindredMod.LOGGER.info("{} dig budget: {} uses for {} levels, {} needed: {}{} (F-25c6k6)", player.getName().getString(), has, levels,
                    dev.kindred.core.survival.DigBudget.needed(levels), verdict, near ? ", a tree near" : "");
        }
        long now = campaign.lastTick();
        woodPickaxe = pickaxeUses(player) > 0;
        if (verdict == dev.kindred.core.survival.DigBudget.Verdict.BEGIN
                || verdict == dev.kindred.core.survival.DigBudget.Verdict.WOOD_IF_NEAR && !near && !woodSearch.nearMiss()) {
            if (woodFor != null) KindredMod.LOGGER.info("{} looked for wood before a dig: {} ticks, {} uses for {} levels now (F-25c6k6)", player.getName().getString(),
                    woodSearch.spent(), has, below);
            woodSearch.got(has);
            woodTripOver();
            return Optional.empty();
        }
        if (woodSearch.givenUp(woodPickaxe)) {
            if (woodFor != null) KindredMod.LOGGER.info("{} looked for wood before a dig: not enough in {} ticks away; digs with what it has, {} uses for {} levels (F-25c6k6)",
                    player.getName().getString(), woodSearch.spent(), has, below);
            woodTripOver();
            return Optional.empty();
        }
        if (!woodSearch.on()) {
            woodFrom = player.getBlockPos().toImmutable();
            woodSearch.begin(now, below, has, verdict == dev.kindred.core.survival.DigBudget.Verdict.WOOD_IF_NEAR);
        }
        woodFor = portal;
        Optional<PortalRunCampaign.Task> step = woodPickaxe ? campaign.logsFor(body, policy, "Wood for the pickaxes its dig down lacks")
                : campaign.makingsFor(body, policy, "stone_pickaxe").map(Map.Entry::getValue);
        if (woodPickaxe && woodSearch.noneNear(now, near, step.isPresent() && !nearWood(step.get()))) {
            KindredMod.LOGGER.info("{} looked for wood before a dig: no tree left within {} of {} in {} ticks away; digs with what it has, {} uses for {} levels (F-25c6k6a)",
                    player.getName().getString(), dev.kindred.core.survival.DigBudget.TREE_NEAR, woodFrom.toShortString(), woodSearch.spent(), has, below);
            woodTripOver();
            return Optional.empty();
        }
        return step;
    }

    /** Whether a step of its trip for wood goes no further than what counted as near where it began (F-25c6k6a), by the place it names. */
    private boolean nearWood(PortalRunCampaign.Task step) {
        try {
            BlockPos at = new BlockPos(Integer.parseInt(step.args().get("x")), Integer.parseInt(step.args().get("y")), Integer.parseInt(step.args().get("z")));
            return at.isWithinDistance(woodFrom, dev.kindred.core.survival.DigBudget.TREE_NEAR + 2);
        } catch (NumberFormatException none) {
            return true; // A step that names no place.
        }
    }

    /** Under this it goes home by an open walk before it makes a pickaxe in the Nether (F-25c6n24): as the fight's own "badly hurt". */
    private static final float BADLY_HURT = 6;

    /**
     * In the Nether with no pickaxe held and a stone one's makings in its pack: made there as on its way to its portal in the Overworld
     * ({@link #pickaxeFirst}, F-25c6n24), as soon as it looks for its fortress, for blazes or for endermen, or goes home. Every way it
     * makes there goes through netherrack, which a way may not dig without one; the climb digs by hand, and only up. In main-t73's ten
     * games 172 of the 242 minutes stuck in the Nether with no pickaxe had the makings in the bag, 606 Kindred's 96 in one stay among
     * them, 25 blocks from its portal.
     *
     * <p>With stone for one and only the wood lacking, a log of a stem it knows or sees within {@value #STEM_WITHIN} blocks of where it first lacked it (F-25c4io), as
     * {@link #pickaxeBeforeThePortal} has it in the Overworld, and by its bounds ({@link dev.kindred.core.survival.PickaxeWait}): never a search for one, nor a climb. Not with a
     * mob after it, nor a hoglin it sees or saw near a while ago. In e40c22 202 Echo, 15 sticks and 144 cobbled deepslate in its pack and no table, knew 128 logs of crimson stem, the nearest a
     * block off, and stood without a pickaxe to the game's end, its last 75 minutes under the Nether's roof.
     */
    private Optional<PortalRunCampaign.Task> pickaxeInTheNether(NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        if (!nether(player)) return Optional.empty();
        Optional<PortalRunCampaign.Task> made = pickaxeFirst(body, policy);
        if (pickaxeUses(player) > 0) {
            if (stemWait.on()) KindredMod.LOGGER.info("F-25c4io: {} has its pickaxe, {} ticks after it went for a stem; its clock stood still for {} more", player.getName().getString(), stemWait.spent(), stemStood());
            stemOver();
            return made;
        }
        if (PortalRunCampaign.hostileAfterWithin(player, PICKAXE_MOB_NEAR) || hoglinAbout(player)) {
            if (stemWait.on()) stemWait.elsewhere(campaign.lastTick()); // Not its own time: a hoglin minded for as long as the wait may last would have used it up.
            return made;
        }
        var need = campaign.pickaxeNeed(body, PICKAXE_TABLE_WITHIN);
        Optional<PortalRunCampaign.Task> step = made;
        if (step.isEmpty() && need.stone() >= 3) {
            if (stemFrom == null) stemFrom = player.getBlockPos().toImmutable();
            // Begun, its trip's own walk may have carried it on: looked for from there as far again. Within sixteen of itself alone, a stem 16.3 off was none (CORNER, one of 30).
            // Its pack full, a slot for the log first: cut without one, it lies there.
            if (!need.makes()) step = campaign.logFor(body, policy, stemFrom, STEM_WITHIN, stemWait.on() ? 2 * STEM_WITHIN : STEM_WITHIN).map(log -> need.full() ? campaign.roomForWood(player).orElse(log) : log);
            // Cut, and its table refused where it stands, or its pack full: as before the portal (F-25c6n31). Only once it went for the stem; before that as it was.
            else if (stemWait.on()) step = campaign.towardPickaxe(body, PICKAXE_TABLE_WITHIN).or(() -> campaign.makingsFor(body, policy, "stone_pickaxe").map(Map.Entry::getValue)
                    .filter(task -> PortalRunCampaign.ROOM_FOR_STATION.equals(task.label())));
        }
        // Where three walks were just refused it sets out for nothing till it has moved on: that says nothing of the stem. Its way goes on, off that spot, and
        // it is asked again; held there, it waited out its moment and gave the pickaxe up with a stem fifteen blocks off, in 3 of 40 plays (F-25c4io, PASSING).
        if (stemWait.on() && step.isEmpty() && !need.makes() && campaign.stranded()) {
            stemWait.elsewhere(campaign.lastTick());
            return made;
        }
        if (!stemWait.on() && (made.isPresent() || step.isEmpty())) { // Made from its pack, or nothing in reach: as it was.
            if (step.isEmpty()) stemFrom = null;
            return made;
        }
        long now = campaign.lastTick();
        if (!stemWait.on()) stemBegan = now;
        switch (stemWait.pass(now, step.isPresent(), need.worth())) {
            case BEGINS -> KindredMod.LOGGER.info("F-25c4io: {} goes for a stem for its pickaxe in the Nether: none held, {} stone, {} sticks, {} planks, {} logs{} at {}: {} (tick {})",
                    player.getName().getString(), need.stone(), need.sticks(), need.planks(), need.logs(), need.full() ? ", its pack full," : "", player.getBlockPos().toShortString(), step.get().label(), now);
            case OVER -> KindredMod.LOGGER.info("F-25c4io: {} goes on without a pickaxe: {} in {} ticks at {} (tick {}); its clock stood still for {} more", player.getName().getString(),
                    step.isPresent() ? "nothing gained" : "nothing in reach", stemWait.spent(), player.getBlockPos().toShortString(), now, stemStood());
            default -> { }
        }
        if (!stemWait.on()) return Optional.empty();
        if (step.isEmpty()) step = Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), "Its pickaxe in the Nether: a moment"));
        pickaxeStep = step.get();
        return step;
    }

    /**
     * In the Nether its own table, something made at it since it was set down and no pickaxe still to be, back in its pack before its trip goes on (F-25c6n49): in reach of where it stands, never walked back for. Not with a mob
     * after it, a hoglin about, or lava by the table or on the way to it. Only after a pickaxe did it ask for it before: of 37 tables set down there for gold in forty games
     * 26 were left standing, and of 25 players whose lack of a pickaxe there ended badly 17 wanted a table alone.
     */
    private Optional<PortalRunCampaign.Task> tableAlong(NativePlayerBody body) {
        var player = body.entity();
        if (!nether(player) || !player.isOnGround() || !campaign.tableUsed() || campaign.moreGoldAtTable(player)) return Optional.empty();
        // Nor one a pickaxe is still to be made at: its makings held, its table was taken up as often as it was set down, and no pickaxe made.
        if (pickaxeUses(player) <= 0 && campaign.pickaxeNeed(body, PICKAXE_TABLE_WITHIN).makes()) return Optional.empty();
        Optional<PortalRunCampaign.Task> back = campaign.tableBack(body);
        if (back.isEmpty() || PortalRunCampaign.hostileAfterWithin(player, PICKAXE_MOB_NEAR) || hoglinAbout(player)) return Optional.empty();
        BlockPos table = PortalRunCampaign.position(back.get().args()), feet = player.getBlockPos();
        if (table == null) return Optional.empty();
        var world = player.getServerWorld();
        for (BlockPos cell : BlockPos.iterate(Math.min(table.getX(), feet.getX()) - 1, Math.min(table.getY(), feet.getY()) - 2, Math.min(table.getZ(), feet.getZ()) - 1,
                Math.max(table.getX(), feet.getX()) + 1, Math.max(table.getY(), feet.getY()) + 1, Math.max(table.getZ(), feet.getZ()) + 1))
            if (world.getFluidState(cell).isIn(net.minecraft.registry.tag.FluidTags.LAVA)) return Optional.empty();
        if (!table.equals(tableAlongSaid)) {
            tableAlongSaid = table;
            KindredMod.LOGGER.info("F-25c6n49: {} takes its table at {} along, its craft made, from {} (tick {})", player.getName().getString(), table.toShortString(), feet.toShortString(), campaign.lastTick());
        }
        return back;
    }

    /** The table its line was last said for (F-25c6n49). */
    private BlockPos tableAlongSaid;

    /** How far off a stem may be for its pickaxe in the Nether (F-25c4io). */
    static final int STEM_WITHIN = 16;
    private final dev.kindred.core.survival.PickaxeWait stemWait = new dev.kindred.core.survival.PickaxeWait();
    /** Where it first lacked its wood there, null while it has not. */
    private BlockPos stemFrom;

    /** When it went for a stem; and how long of the time since its wait did not count, its way going on or a hoglin minded: log only. */
    private long stemBegan;

    private long stemStood() { return Math.max(0, campaign.lastTick() - stemBegan - stemWait.spent()); }

    private void stemOver() {
        stemWait.reset();
        stemFrom = null;
    }

    /** Where it last saw a hoglin near, and when (F-25c4io). */
    private BlockPos hoglinAt;
    private long hoglinSeenAt;
    /** How long it minds a hoglin it no longer sees: behind the very trunk it would cut, one was out of its sight for a moment, and it walked up to it. */
    static final int HOGLIN_MINDED = 1_200;

    /** A hoglin it sees within {@value #PICKAXE_MOB_NEAR} blocks, after it or not, or saw there in the last {@value #HOGLIN_MINDED} ticks (F-25c4io). */
    private boolean hoglinAbout(ServerPlayerEntity player) {
        long now = campaign.lastTick();
        var seen = player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.HoglinEntity.class, player.getBoundingBox().expand(PICKAXE_MOB_NEAR), mob -> mob.isAlive() && player.canSee(mob));
        if (!seen.isEmpty()) {
            hoglinAt = seen.getFirst().getBlockPos().toImmutable();
            hoglinSeenAt = now;
        }
        return hoglinAt != null && now - hoglinSeenAt <= HOGLIN_MINDED && hoglinAt.isWithinDistance(player.getBlockPos(), PICKAXE_MOB_NEAR + STEM_WITHIN);
    }

    /** How near a mob after it keeps it from making its pickaxe (F-25c4fz), and how long it goes on asking for its table back. */
    private static final double PICKAXE_MOB_NEAR = 16;
    private static final int PICKAXE_TABLE_BACK = 200;
    /** Its pickaxe before the portal (F-25c6n31), and how far off its own table and a tree may be for it. */
    private final dev.kindred.core.survival.PickaxeWait pickaxeWait = new dev.kindred.core.survival.PickaxeWait();
    static final int PICKAXE_TABLE_WITHIN = 32, PICKAXE_TREE_WITHIN = 64;
    /** What a step on toward the portal under way is stopped for (F-25c6n31). */
    static final String PICKAXE_STOP = "No pickaxe, and one to be had; made before it goes through its portal";

    /** Whether {@code task} takes it on to its portal or into it: a walk, a way it makes, the wait inside (F-25c6n31). */
    static boolean towardPortal(PortalRunCampaign.Task task) {
        return PortalRunCampaign.throughPortal(task) || TO_PORTAL.equals(task.label()) || task.label().startsWith(WAY_TO_PORTAL) || task.label().startsWith("Make a way into the portal");
    }
    /** Where it began to look for its wood, null while it has not. */
    private BlockPos pickaxeWoodFrom;

    /** Whether its pickaxe is being made before the portal, so that no walk into it goes on (F-25c6n31). */
    boolean pickaxeBeforePortal(ServerPlayerEntity player) {
        // Asked what the step asks: with a mob after it the way on is given, and is not stopped either.
        return pickaxeWait.on() && overworld(player) && pickaxeUses(player) <= 0 && !PortalRunCampaign.hostileAfterWithin(player, PICKAXE_MOB_NEAR);
    }

    /** Whether {@code step}, the plan's, is one toward that pickaxe, and not a moment waited for one: a move elsewhere ends for it (F-25c6n31). */
    boolean pickaxeGoesFirst(PortalRunCampaign.Task step) {
        return pickaxeWait.on() && step != null && step.equals(pickaxeStep) && !"native_wait".equals(step.skill());
    }

    /** Whether a dig or walk of a move elsewhere under way is stopped for it: there is such a step now. */
    boolean pickaxeBeforeMove(ServerPlayerEntity player) { return pickaxeGoesFirst(pickaxeStep) && pickaxeBeforePortal(player); }

    /** The step toward that pickaxe last given out: any other task begun is not its time (F-25c6n31). */
    private PortalRunCampaign.Task pickaxeStep;

    /** A task of the runtime's own begun in the plan's place (F-25c6n31). */
    void elsewhere() {
        if (pickaxeWait.on()) pickaxeWait.elsewhere(campaign.lastTick());
        if (stemWait.on()) stemWait.elsewhere(campaign.lastTick()); // F-25c4io.
    }

    /**
     * In the Overworld on its way through its portal with no pickaxe held (F-25c6n31): a step toward a stone one, or empty to go on. By what it has:
     * made as {@link #pickaxeFirst} makes it, with room made for it in a full pack, and its own table walked to within {@value #PICKAXE_TABLE_WITHIN}
     * blocks; short of wood, by day and with the stone in its pack, a log of a tree it knows or sees within {@value #PICKAXE_TREE_WITHIN}. Asked
     * before the portal's own walk and dig down, so before it has left the trees, and in the portal too: 11 of e40c16's 95 crossings were
     * made without one, 4 with all it takes in the pack, one carried in by its walk 41 ticks after it had begun to make it; 7 of the 11 died over there
     * without. It ends by {@link dev.kindred.core.survival.PickaxeWait}. With a mob after it nothing is made, and nothing is held.
     */
    private Optional<PortalRunCampaign.Task> pickaxeBeforeThePortal(NativePlayerBody body, EditPolicy.ServerPolicy policy, BlockPos feet) {
        var player = body.entity();
        if (!overworld(player)) {
            pickaxeWait.reset();
            return Optional.empty();
        }
        stemOver(); // Back over here: the next time there is another (F-25c4io).
        hoglinAt = null;
        if (pickaxeUses(player) > 0) {
            boolean was = pickaxeWait.on();
            if (was) KindredMod.LOGGER.info("F-25c6n31: {} has its pickaxe, {} ticks after it began to make one before its portal", player.getName().getString(), pickaxeWait.spent());
            pickaxeWait.reset();
            if (was) keptWay.reset(); // Its way to the portal was stopped for this, not found wanting.
            pickaxeWoodFrom = null;
            return Optional.empty(); // Its table back in hand is pickaxeFirst's, asked below.
        }
        if (PortalRunCampaign.hostileAfterWithin(player, PICKAXE_MOB_NEAR)) return Optional.empty();
        var need = campaign.pickaxeNeed(body, PICKAXE_TABLE_WITHIN);
        boolean day = !campaign.nightNow(player);
        Optional<PortalRunCampaign.Task> step = Optional.empty();
        String lacks = "";
        if (need.makes()) {
            step = pickaxeFirst(body, policy).or(() -> campaign.towardPickaxe(body, PICKAXE_TABLE_WITHIN))
                    // Its table refused where it stood, its own body in the way: a few blocks on, not a wait for its time to run out.
                    .or(() -> campaign.makingsFor(body, policy, "stone_pickaxe").map(Map.Entry::getValue).filter(task -> PortalRunCampaign.ROOM_FOR_STATION.equals(task.label())));
            lacks = need.full() ? "room in its pack" : step.isPresent() && "native_goto".equals(step.get().skill()) ? "its table at hand" : "only the making";
        } else if (need.stone() >= 3 && day) {
            if (pickaxeWoodFrom == null) pickaxeWoodFrom = feet.toImmutable();
            step = campaign.logFor(body, policy, pickaxeWoodFrom, PICKAXE_TREE_WITHIN);
            lacks = "wood";
        }
        long now = campaign.lastTick();
        var verdict = pickaxeWait.pass(now, step.isPresent(), need.worth());
        switch (verdict) {
            case BEGINS -> KindredMod.LOGGER.info("F-25c6n31: {} makes a pickaxe before it goes through its portal: none held, it lacks {}; {} stone, {} sticks, {} planks, {} logs{} at {}: {} (tick {})",
                    player.getName().getString(), lacks, need.stone(), need.sticks(), need.planks(), need.logs(), need.table() ? ", a table," : "", feet.toShortString(), step.get().label(), now);
            case OVER -> {
                KindredMod.LOGGER.info("F-25c6n31: {} goes through its portal without a pickaxe: {} in {} ticks; {} stone, {} sticks, {} planks, {} logs at {} (tick {})", player.getName().getString(),
                        step.isPresent() ? "nothing gained" : "nothing in reach", pickaxeWait.spent(), need.stone(), need.sticks(), need.planks(), need.logs(), feet.toShortString(), now);
                pickaxeWoodFrom = null;
                keptWay.reset();
            }
            default -> { }
        }
        if (!pickaxeWait.on()) {
            if (verdict == dev.kindred.core.survival.PickaxeWait.Verdict.NONE) pickaxeWoodFrom = null;
            return Optional.empty();
        }
        // Not in the portal meanwhile, which would take it across.
        if (player.getServerWorld().getBlockState(feet).isOf(Blocks.NETHER_PORTAL)) {
            Optional<PortalRunCampaign.Task> out = stepOut(body, feet, STEP_OUT_FOR_PICKAXE);
            if (out.isPresent()) step = out;
        }
        if (step.isEmpty()) step = Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), "Its pickaxe before the portal: a moment"));
        pickaxeStep = step.get();
        return step;
    }

    static final String STEP_OUT_FOR_PICKAXE = "Step out of the portal to make its pickaxe first";

    /** When it last had a step toward that pickaxe, or -1 once its table is back in hand (F-25c4fz). */
    private long pickaxeFirstAt = -1;
    /** Its line that a table out of reach keeps it from making one, said since it last held a pickaxe (F-25c4fz). */
    private boolean pickaxeTableSaid;

    /**
     * On its way to its portal in the Overworld with no pickaxe held and a stone one's makings in its pack (F-25c4fz): the next
     * step of making it, and its table back in hand after. Only what it carries and a table at hand; never a walk, a gather or
     * a block broken for it. Not in the air or in water, nor with a mob after it. On e40c14 202 Sol went to and fro between the climb and its
     * portal for some 44,000 ticks with two logs, seventeen sticks and a hundred cobblestone in its pack, digging by hand:
     * only the dig down to the portal asked for a pickaxe, and it was not over it.
     */
    private Optional<PortalRunCampaign.Task> pickaxeFirst(NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        var player = body.entity();
        long now = campaign.lastTick();
        if (!overworld(player) && !nether(player) || !player.isOnGround() || player.isTouchingWater()) return Optional.empty();
        if (pickaxeUses(player) > 0) {
            pickaxeTableSaid = false;
            if (pickaxeFirstAt < 0) return Optional.empty();
            Optional<PortalRunCampaign.Task> back = now - pickaxeFirstAt > PICKAXE_TABLE_BACK ? Optional.empty() : campaign.tableBack(body);
            if (back.isEmpty()) pickaxeFirstAt = -1;
            return back;
        }
        int cobble = 0, sticks = 0, planks = 0, logs = 0;
        boolean tableNear = campaign.tableNear(body), table = tableNear;
        for (int s = 0; s < 36; s++) {
            var stack = player.getInventory().getStack(s);
            // Blackstone too, as the recipe and the chain asked below take it (F-25c6n31): 404 Echo stood in the Nether with 36.
            if (stack.isIn(net.minecraft.registry.tag.ItemTags.STONE_TOOL_MATERIALS)) cobble += stack.getCount();
            else if (stack.isOf(Items.STICK)) sticks += stack.getCount();
            else if (stack.isIn(net.minecraft.registry.tag.ItemTags.PLANKS)) planks += stack.getCount();
            else if (stack.isIn(net.minecraft.registry.tag.ItemTags.LOGS)) logs += stack.getCount();
            else if (stack.isOf(Items.CRAFTING_TABLE)) table = true;
        }
        if (!dev.kindred.core.survival.DigBudget.makesOne(cobble, sticks, planks, logs, table)
                || PortalRunCampaign.hostileAfterWithin(player, PICKAXE_MOB_NEAR)) return Optional.empty();
        Optional<PortalRunCampaign.Task> next = campaign.makingsFor(body, policy, "stone_pickaxe").map(Map.Entry::getValue);
        Optional<PortalRunCampaign.Task> make = next.filter(task -> !"native_goto".equals(task.skill()) && !"native_break".equals(task.skill()));
        // Log only: a table it knows, counted as at hand, is further than its reach, and it makes none of its own. Not while its making is under
        // way: its own table, just set down, is for a pass seen and not yet known.
        if (make.isEmpty() && tableNear && !pickaxeTableSaid && pickaxeFirstAt < 0) {
            pickaxeTableSaid = true;
            KindredMod.LOGGER.info("{} makes no pickaxe, the makings in its pack: a table it knows is out of its reach; next would be {}, at {} (F-25c4fz)",
                    player.getName().getString(), next.map(PortalRunCampaign.Task::label).orElse("nothing"), player.getBlockPos().toShortString());
        }
        if (make.isPresent()) {
            if (pickaxeFirstAt < 0) KindredMod.LOGGER.info("{} makes a pickaxe {}: none held, {} cobblestone, {} sticks, {} planks, {} logs{} in its pack, at {} ({})",
                    player.getName().getString(), overworld(player) ? "before going on to its portal" : "in the Nether", cobble, sticks, planks, logs, table ? ", a table" : "", player.getBlockPos().toShortString(),
                    overworld(player) ? "F-25c4fz" : "F-25c6n24");
            pickaxeFirstAt = now;
        }
        return make;
    }

    /**
     * On its way down with its last pickaxe nearly worn and the makings held (F-25c6k6): the next one made here, its table set
     * down on the staircase and taken back before the next step. Empty when there is nothing to make or take back.
     */
    private Optional<PortalRunCampaign.Task> nextPickaxe(NativePlayerBody body, EditPolicy.ServerPolicy policy, int below) {
        var player = body.entity();
        int uses = pickaxeUses(player);
        if (uses <= dev.kindred.core.survival.DigBudget.LAST_USES && player.getInventory().count(Items.COBBLESTONE) + player.getInventory().count(Items.COBBLED_DEEPSLATE) >= 3
                && (uses < dev.kindred.core.survival.DigBudget.needed(below))) {
            // By Prepare's own chain, its making and its table only, never a walk or a gather from here: asked of the table's
            // craft alone, logs and no planks gave nothing, and it dug on till the last pickaxe broke.
            Optional<PortalRunCampaign.Task> make = campaign.makingsFor(body, policy, "stone_pickaxe").map(Map.Entry::getValue)
                    .filter(task -> !"native_goto".equals(task.skill()) && !"native_break".equals(task.skill()));
            if (make.isPresent()) {
                if (!nextPickaxeSaid) KindredMod.LOGGER.info("{} makes its next pickaxe on the way down: {} uses left, {} levels to go (F-25c6k6)",
                        player.getName().getString(), uses, below);
                nextPickaxeSaid = true;
                return make;
            }
        }
        nextPickaxeSaid = false;
        return campaign.tableBack(body);
    }

    private boolean nextPickaxeSaid;

    /**
     * What its walk and its made way toward {@code portal} aim at (F-25c6k5): the portal itself, by which any way down there
     * is, is walked; and once that has brought it no nearer for {@link dev.kindred.core.route.WalkClock#AFTER} ticks of it, for the rest of the approach, the
     * portal's column at the player's own height, in the Overworld with the portal {@link #PORTAL_FAR_BELOW} or more below and
     * more than {@link #PORTAL_BELOW_ACROSS} across. No block is read for it. At its own height from the first, it walked past
     * the top of a stair that led to its portal and dug a hundred down beside it ({@code NativeDeepPortalGameTests}).
     */
    private BlockPos aimAtHeight(ServerPlayerEntity player, BlockPos portal, BlockPos feet, double off, int below, double across) {
        walkClock.pass(player.getServerWorld().getTime(), off, breaking);
        if (!overworld(player) || below < PORTAL_FAR_BELOW || across <= PORTAL_BELOW_ACROSS) return portal;
        if (!atHeight) {
            if (!walkClock.failed()) return portal;
            atHeight = true;
            KindredMod.LOGGER.info("{} walk to the portal: no nearer than {} for {} ticks; makes for its column at its own height, from {}, the portal at {}, {} below and {} across, last {} (F-25c6k5)",
                    player.getName().getString(), String.format(java.util.Locale.ROOT, "%.1f", walkClock.nearest()), walkClock.spent(), feet.toShortString(),
                    portal.toShortString(), below, String.format(java.util.Locale.ROOT, "%.1f", across), lastLegTask);
        }
        return portal.withY(feet.getY());
    }

    /** Gone from its way aside: more than its length and a few cells across from where that began, or off its level. */
    static boolean goneFromAside(BlockPos from, BlockPos feet, int length) {
        return Math.hypot(feet.getX() - from.getX(), feet.getZ() - from.getZ()) > length + 4 || Math.abs(feet.getY() - from.getY()) > 3;
    }

    /** Once a dig: a danger so far below that it bars this dig no longer (F-25c6k20). */
    private void sayPassedOver(ServerPlayerEntity player, BlockPos feet) {
        BlockPos danger = campaign.dangerPassedOver();
        if (danger == null || passedOverSaid) return;
        passedOverSaid = true;
        KindredMod.LOGGER.info("{} dig down to the portal: on down at {} over a danger at {}, {} below, too far to bar it (F-25c6k20)",
                player.getName().getString(), feet.toShortString(), danger.toShortString(), feet.getY() - danger.getY());
    }

    private boolean passedOverSaid;

    private void openDescent(ServerPlayerEntity player, BlockPos portal, BlockPos feet, int below, double across, Direction before) {
        descentShaft = farShaft;
        asideWay = null;
        asides = 0;
        asideNeed = 0;
        dangerAsides = 0;
        asideRefused.clear();
        passedOverSaid = false;
        headingBeforeDescent = before;
        descentPortal = portal;
        descentDimension = player.getServerWorld().getRegistryKey();
        descentStart = feet;
        descentWho = player.getName().getString();
        descentFromDry = false;
        keptWay.reset(); // F-35c2.
        madeWayFrom = -1;
        KindredMod.LOGGER.info("{} dig down to the portal: begun at {}, the portal at {}, {} below and {} across (F-25c6k)",
                player.getName().getString(), feet.toShortString(), portal.toShortString(), below,
                String.format(java.util.Locale.ROOT, "%.1f", across));
    }

    /** A dig down with some side refused for nothing but a danger below (F-25c6k20): water, a drop and the void are named before it. */
    static boolean forDanger(String refusal) { return refusal.contains("danger below"); }

    /** Whether the dig to {@code portal} waits for a danger to lapse, aside from it refused too (F-25c6k20). */
    private boolean waitsForDanger(BlockPos portal) { return portal.equals(dangerFor) && campaign.lastTick() < dangerUntil; }

    /** Cells across, two high, as levels of a dig three to the level: for its pickaxes (F-25c6k6). */
    private static int acrossAsLevels(int cells) { return (int) Math.ceil(cells * 2 / 3.0); }

    /** What it would go aside for the dangers it knows of on the way down to {@code portal}, in levels, for its pickaxes (F-25c6k20). */
    private int dangerAsLevels(BlockPos feet, BlockPos portal) {
        var marks = campaign.dangersUnder(feet, portal.getY()).stream().map(d -> NativeNavigator.cell(d.at())).toList();
        return marks.isEmpty() ? 0 : dev.kindred.core.route.DangerAside.soonest(NativeNavigator.cell(feet), marks, Set.of()).map(way -> acrossAsLevels(way.cells())).orElse(0);
    }

    /**
     * Aside from every danger that bars its way down, the shortest way (F-25c6k20). Empty when it has gone aside for danger
     * {@link dev.kindred.core.route.DangerAside#TIMES} times this dig, or no way is clear in reach or can be dug: then it is asked again as the first of them lapses.
     */
    private Optional<PortalRunCampaign.Task> asideFromDanger(NativePlayerBody body, BlockPos portal, BlockPos feet) {
        var dangers = campaign.dangersUnder(feet, feet.getY());
        var marks = dangers.stream().map(d -> NativeNavigator.cell(d.at())).toList();
        String who = body.entity().getName().getString();
        var said = new StringBuilder();
        for (var d : dangers) said.append(said.length() == 0 ? "" : "; ").append(d.at().toShortString()).append(", ").append(d.age()).append(" ticks old");
        while (dangerAsides < dev.kindred.core.route.DangerAside.TIMES && !marks.isEmpty()) {
            var way = dev.kindred.core.route.DangerAside.soonest(NativeNavigator.cell(feet), marks, asideRefused);
            if (way.isEmpty()) break;
            asideWay = Direction.valueOf(way.get().side().name());
            asideNeed = way.get().cells();
            asideFrom = feet;
            Optional<PortalRunCampaign.Task> on = goAside(body, portal, feet);
            if (on.isPresent()) {
                dangerAsides++;
                KindredMod.LOGGER.info("{} dig down to the portal: danger below at {} ({}); aside {} {} cells, time {}{} (F-25c6k20)", who, feet.toShortString(), said,
                        way.get().side(), way.get().cells(), dangerAsides, campaign.dangerBy(portal) ? "; a danger within reach of the portal itself" : "");
                return on;
            }
        }
        asideWay = null;
        asideNeed = 0;
        dangerFor = portal;
        dangerUntil = dangers.stream().mapToLong(PortalRunCampaign.Danger::until).min().orElse(campaign.lastTick() + 200);
        KindredMod.LOGGER.info("{} dig down to the portal: danger below at {} ({}) and no way aside; asked again in {} ticks (F-25c6k20)", who, feet.toShortString(), said,
                dangerUntil - campaign.lastTick());
        return Optional.empty();
    }

    /**
     * In the Nether above its portal, with a pickaxe, and neither the walk nor a made way any nearer (F-25c6n24): a made way digs only on the
     * level and climbs, so down to the portal's level by the staircase that winds round the portal in the Overworld ({@link #winding(BlockPos,
     * BlockPos, BlockPos)}), which turns from lava, a drop, a danger or a set-aside cell on each step. Where all four are such, over a cave or
     * lava, it goes aside through the rock as that dig does ({@link #goAside}), at most {@value #ASIDE_CELLS} cells a way and
     * {@value #MAX_ASIDES} ways, and down at the first cell with ground for a step.
     * Its bound is that dig's, {@value #PORTAL_BELOW_ACROSS} across or where it first began, and {@value #ASIDE_CELLS} more.
     * {@value #MAX_DESCENT_REFUSALS} endings in a row that got it no lower, and it is left alone for {@value #NETHER_DOWN_RESTS} ticks: the made
     * way may lead up, round what stopped the dig, and the dig would take it down there again.
     */
    private Optional<PortalRunCampaign.Task> beginNetherDown(NativePlayerBody body, BlockPos portal, BlockPos feet, int below, double across) {
        if (netherDown != null || !nether(body.entity()) || below < NETHER_ABOVE) return Optional.empty();
        long now = campaign.lastTick();
        if (!portal.equals(netherDownFor)) {
            netherDownFor = portal;
            netherDownFrom = across;
            netherDownLow = feet.getY() + 1;
            netherDownNoLower = 0;
            netherDownRestsUntil = Long.MIN_VALUE;
            netherDownSaid = false;
            netherAsideSaid = false;
        }
        if (now < netherDownRestsUntil || across > netherDownBound()) return Optional.empty();
        netherDown = portal;
        netherDownStepped = false;
        netherDownAt = null;
        netherDownLast = null;
        netherDownBefore = campaign.digHeading();
        netherDownRound = portal;
        netherAsideWay = null;
        netherAsides = 0;
        Optional<PortalRunCampaign.Task> down = netherDownOn(body, portal, feet, below, across);
        if (down.isPresent() && !netherDownSaid) {
            netherDownSaid = true;
            KindredMod.LOGGER.info("{} digs down to its portal in the Nether: at {}, the portal at {}, {} above it and {} across (F-25c6n24)",
                    body.entity().getName().getString(), feet.toShortString(), portal.toShortString(), below, String.format(java.util.Locale.ROOT, "%.0f", across));
        }
        return down;
    }

    private double netherDownBound() { return Math.max(netherDownFrom, PORTAL_BELOW_ACROSS) + ASIDE_CELLS; }

    /**
     * The next step of that dig, till it is at the portal's level and by it, has no pickaxe, is refused or is led off; or makes for another portal. Asked
     * before the walk: between two steps the walk took it back up its own stairs (F-25c6n24).
     */
    private Optional<PortalRunCampaign.Task> netherDownOn(NativePlayerBody body, BlockPos portal, BlockPos feet, int below, double across) {
        var player = body.entity();
        boolean itsOwn = nether(player) && portal.equals(netherDown);
        Optional<PortalRunCampaign.Task> down = Optional.empty();
        if (itsOwn) {
            if (feet.getY() < netherDownLow) {
                netherDownLow = feet.getY();
                netherDownNoLower = 0;
            }
            netherDownFrom = Math.min(netherDownFrom, across);
            // By columns, as the Overworld's: it steps out over the next one before it comes down in it.
            if (netherDownAt == null || feet.getX() != netherDownAt.getX() || feet.getZ() != netherDownAt.getZ()) {
                netherDownLast = netherDownAt;
                netherDownAt = feet;
            }
            if (below > 0 && across <= netherDownBound() && pickaxeUses(player) > 0) {
                down = campaign.digDownToward(body, portal.getY(), netherAsideWay != null ? netherAsideWay : winding(feet, netherDownLast, netherDownRound), DOWN_IN_THE_NETHER);
                if (down.isPresent() && netherAsideWay != null) {
                    // Ground under a step here: down at once, its stair ahead of it and not back over what it went aside from.
                    netherDownRound = feet.offset(netherAsideWay, DOWN_RING_OUTER);
                    netherDownLast = null;
                    netherAsideWay = null;
                }
                if (down.isEmpty()) down = netherAside(body, portal, feet);
            } else if (below <= 0 && feet.getSquaredDistance(portal) > PORTAL_NEAR * PORTAL_NEAR && pickaxeUses(player) > 0) {
                // Down, and its stairs end some way off: straight across to it, no step but one that closes on it, as from the foot of the
                // Overworld's (F-25c6k24). Left to the walk it went back up its own stairs.
                down = campaign.digToward(body, portal.down(), ACROSS_IN_THE_NETHER);
            }
        }
        if (down.isPresent()) {
            netherDownStepped = true;
            return down;
        }
        netherDown = null;
        campaign.digHeading(netherDownBefore);
        if (itsOwn && netherDownStepped && ++netherDownNoLower >= MAX_DESCENT_REFUSALS) {
            netherDownNoLower = 0;
            netherDownRestsUntil = campaign.lastTick() + NETHER_DOWN_RESTS;
            KindredMod.LOGGER.info("{} leaves its dig down to its portal in the Nether for {} ticks: at {}, the portal at {}, no lower than Y {}, last {} (F-25c6n24)",
                    player.getName().getString(), NETHER_DOWN_RESTS, feet.toShortString(), portal.toShortString(), netherDownLow, campaign.digRefusal());
        }
        return down;
    }

    /** Whether {@code step} is of a way it makes to its portal, pillar, stair, bridge or dig, and not a walk (F-25c6n24). */
    static boolean makesWay(PortalRunCampaign.Task step) {
        String label = step.label();
        return label.startsWith("Make a way") || label.startsWith(DOWN_IN_THE_NETHER) || label.startsWith(ACROSS_IN_THE_NETHER) || label.startsWith(ASIDE_IN_THE_NETHER);
    }

    /** No step down on any side: on along its way aside, else each way in turn that stays inside the bound, off from the portal first (F-25c6n24, as F-25c6k24's). */
    private Optional<PortalRunCampaign.Task> netherAside(NativePlayerBody body, BlockPos portal, BlockPos feet) {
        while (true) {
            if (netherAsideWay == null) {
                if (netherAsides >= MAX_ASIDES) return Optional.empty();
                netherAsides++;
                Direction way = awayFrom(portal, feet, netherAsides);
                // Not a way whose far end is at the dig's bound or over it: the ground it found there would end the dig, not go down.
                BlockPos end = feet.offset(way, ASIDE_CELLS);
                if (Math.hypot(end.getX() - portal.getX(), end.getZ() - portal.getZ()) >= netherDownBound() - 1) continue;
                netherAsideWay = way;
                netherAsideFrom = feet;
                if (!netherAsideSaid) KindredMod.LOGGER.info("{} goes aside on its dig down to its portal in the Nether: at {}, the portal at {}, {} (F-25c6n24)",
                        body.entity().getName().getString(), feet.toShortString(), portal.toShortString(), campaign.digRefusal());
                netherAsideSaid = true;
            }
            int gone = Math.abs(feet.getX() - netherAsideFrom.getX()) + Math.abs(feet.getZ() - netherAsideFrom.getZ());
            if (gone < ASIDE_CELLS) {
                Optional<PortalRunCampaign.Task> on = campaign.tunnelStraight(body, netherAsideWay, portal.getY() + 1, ASIDE_IN_THE_NETHER);
                if (on.isPresent()) return on;
            }
            netherAsideWay = null;
        }
    }

    /** Its dig down to {@code portal} begun where it stands (F-25c6k), or refused there, which counts. */
    private Optional<PortalRunCampaign.Task> beginDescent(NativePlayerBody body, BlockPos portal, BlockPos feet, int below, double across) {
        var player = body.entity();
        Direction before = campaign.digHeading();
        windingAt = null;
        windingFrom = null;
        windingSaid = false;
        Optional<PortalRunCampaign.Task> down = campaign.digDownToward(body, portal.getY(), winding(feet, farShaft != null ? farShaft : portal), DIG_TO_PORTAL);
        if (down.isPresent()) {
            openDescent(player, portal, feet, below, across, before);
            sayPassedOver(player, feet);
            return down;
        }
        // Its first step is over where mobs beat it: begun by going aside (F-25c6k20).
        if (forDanger(campaign.digRefusal())) {
            String why = campaign.digRefusal();
            openDescent(player, portal, feet, below, across, before);
            down = asideFromDanger(body, portal, feet);
            if (down.isEmpty()) endPortalDescent(player, feet, "refused (" + why + "); asked again when the danger has lapsed");
            return down;
        }
        campaign.digHeading(before);
        KindredMod.LOGGER.info("{} dig down to the portal: not begun at {}, refused ({}); the made way as before (F-25c6k)",
                player.getName().getString(), feet.toShortString(), campaign.digRefusal());
        descentRefused(player, portal, feet, campaign.digRefusal(), farShaft != null);
        return Optional.empty();
    }

    /**
     * Swimming where its dig down to {@code portal} would begin, over water it has seen: the dry cell it stood on in this
     * life to begin from instead, if there is one in reach by stairs and none within the dig's own ring (F-25c6k4,
     * {@link dev.kindred.core.route.DryStart}). In e40c12's 101 the portal lay 112 under a sea, the shore 34 across: its dig
     * was refused twice over the water and given up, and it swam about over the portal for the rest of the run.
     *
     * F-25c6k21: the water it is in or was in counts as the water it has seen does ({@link dev.kindred.core.route.WaterItWasIn}).
     * Afloat it looks about, not down, and its own column was not yet seen as water at either of its two tries.
     */
    private boolean chooseDryStart(ServerPlayerEntity player, BlockPos portal, BlockPos feet) {
        // In the water, its feet's cell or, bobbing, the one under: a dig underneath a sea is on a seen water column too.
        if (!inWaterHere(player, feet)) return false;
        var knowledge = campaign.knowledge();
        var was = campaign.waterItWasIn();
        java.util.function.Predicate<dev.kindred.core.route.Cell> water = c -> knowledge.seenWaterColumn(NativeNavigator.pos(c)) || was.water(c);
        dryStartAsked++;
        var chosen = dev.kindred.core.route.DryStart.choose(campaign.stoodHere(), water,
                NativeNavigator.cell(feet), NativeNavigator.cell(portal), PORTAL_BELOW_ACROSS, dryStartsSpent, was::stoodOn);
        if (chosen.isEmpty()) {
            sayNoDryStart(player, portal, feet, water);
            return false;
        }
        dryStart = NativeNavigator.pos(chosen.get());
        dryStartWho = player.getName().getString();
        dryStartWalks.reset();
        KindredMod.LOGGER.info("{} dry start for its dig down to the portal: chosen {}, {} across and {} over the portal at {}, from {} in the water (F-25c6k4)",
                player.getName().getString(), dryStart.toShortString(),
                String.format(java.util.Locale.ROOT, "%.1f", Math.hypot(dryStart.getX() - portal.getX(), dryStart.getZ() - portal.getZ())),
                dryStart.getY() - portal.getY(), portal.toShortString(), feet.toShortString());
        if (!knowledge.seenWaterColumn(feet)) {
            KindredMod.LOGGER.info("{} dry start for its dig down to the portal: the water at {} is known by its being in it, not by sight (F-25c6k21)",
                    player.getName().getString(), feet.toShortString());
        }
        if (dev.kindred.core.route.DryStart.backFromWater(chosen.get(), water)) {
            KindredMod.LOGGER.info("{} dry start for its dig down to the portal: {} is back from the water (F-25c6k4b)", player.getName().getString(), dryStart.toShortString());
        }
        return true;
    }

    /** Why no dry start was chosen, once a portal (F-25c6k21): its own column not known as water, dry ground in the dig's own ring, or none in reach. */
    private void sayNoDryStart(ServerPlayerEntity player, BlockPos portal, BlockPos feet, java.util.function.Predicate<dev.kindred.core.route.Cell> water) {
        if (portal.equals(noDryStartSaid)) return;
        noDryStartSaid = portal;
        String why;
        if (!water.test(NativeNavigator.cell(feet))) {
            why = "its own column is not known as water";
        } else {
            var inRing = campaign.stoodHere().stream().filter(c -> !water.test(c)
                    && Math.hypot(c.x() - portal.getX(), c.z() - portal.getZ()) <= PORTAL_BELOW_ACROSS).distinct().toList();
            var stood = inRing.stream().filter(campaign.waterItWasIn()::stoodDry).toList();
            why = inRing.isEmpty() ? "no dry ground it stood on is in reach by stairs, or all of it was tried"
                    : "dry ground in the dig's own ring, " + inRing.size() + " cells, " + stood.size() + " of them stood on and the rest only passed, the first at "
                            + NativeNavigator.pos(stood.isEmpty() ? inRing.getFirst() : stood.getFirst()).toShortString();
        }
        KindredMod.LOGGER.info("{} dry start for its dig down to the portal at {}: none from {}: {} (F-25c6k21)",
                player.getName().getString(), portal.toShortString(), feet.toShortString(), why);
    }

    /** To {@link #dryStart}, and there its dig down begun (F-25c6k4); empty once that start is spent. */
    private Optional<PortalRunCampaign.Task> fromDryStart(NativePlayerBody body, BlockPos portal, BlockPos feet, int below, double across) {
        var player = body.entity();
        BlockPos start = dryStart;
        // Another life or dimension since: that start is no longer its own memory of where it is.
        if (!overworld(player) || !campaign.stoodHere().contains(NativeNavigator.cell(start))) {
            endDryStart(feet, "left: not stood on in this life here");
            return Optional.empty();
        }
        if (feet.equals(start)) {
            boolean far = farShaft != null;
            if (far) {
                if (!start.equals(farTop)) farAgains = 0;
                farTop = start;
                farTopShaft = farShaft;
            }
            lastFrom = null;
            Optional<PortalRunCampaign.Task> down = beginDescent(body, portal, feet, below, across);
            endDryStart(feet, down.isPresent() ? "reached, its dig down begun" : "refused");
            descentFromDry = down.isPresent();
            if (!descentFromDry) dryStartsSpent.add(NativeNavigator.cell(start));
            if (far) farTried.add(NativeNavigator.cell(start));
            return down;
        }
        if (dryStartWalks.over(MAX_DRY_START_MISSES)) {
            dryStartsSpent.add(NativeNavigator.cell(start));
            boolean far = farShaft != null;
            if (far) farTried.add(NativeNavigator.cell(start));
            endDryStart(feet, "not got back to");
            if (far) farUnstood(start);
            descentRefused(player, portal, feet, "", far);
            return Optional.empty();
        }
        return Optional.of(PortalRunCampaign.go(start, 0.4, true, TO_DRY_START));
    }

    /** A walk to its dry start dispatched from {@code feet} (F-25c6k4). */
    void dryStartSetOut(BlockPos feet) {
        if (dryStart == null) return;
        dryStartWalks.setOut(Math.sqrt(feet.getSquaredDistance(dryStart)));
    }

    /** A walk to its dry start refused, or ended short of it (F-25c6k4). */
    void dryStartMissed() {
        if (dryStart != null) dryStartWalks.missed();
    }

    /** A walk up its own stairs, or away from the water, dispatched from {@code feet} (F-25c6k24): counted as {@link #dryStartSetOut} counts, by the walk and not by the ask. */
    void farWalkSetOut(String label, ServerPlayerEntity player) {
        if (UP_ITS_STAIRS.equals(label) && farVia != null) {
            farViaWalks.setOut(Math.sqrt(player.getBlockPos().getSquaredDistance(farVia)));
        } else if (AWAY_FROM_WATER.equals(label)) {
            awayWalks.setOut(-campaign.waterMarks().clearOf(player.getServerWorld().getRegistryKey(), NativeNavigator.cell(player.getBlockPos())));
        } else if (AWAY_FROM_PIT.equals(label) && farPit != null) {
            awayWalks.setOut(-Math.sqrt(player.getBlockPos().getSquaredDistance(NativeNavigator.pos(farPit))));
        }
    }

    /** Such a walk refused, or ended short (F-25c6k24). */
    void farWalkMissed(String label) {
        if (UP_ITS_STAIRS.equals(label)) farViaWalks.missed();
        else if (AWAY_FROM_WATER.equals(label) || AWAY_FROM_PIT.equals(label)) awayWalks.missed();
    }

    /** Before the next start, up the stairs it came down by, to {@code top}. */
    private void backUpFirst(BlockPos top) {
        farVia = top;
        farViaWalks.reset();
        farViaClimbSaid = false;
    }

    /** A farther start's way down left and not refused (the night, an errand): from the same start again (F-25c6k24). */
    private void farLeft() {
        if (descentShaft == null || !farDue || farTop == null || !descentStart.equals(farTop)) return;
        farAgain = true;
    }

    /** Dead (F-25c6k24): its way across, its stairs, the start they led from and the next one due are of the life before. The marks are the ground's and stay. */
    void farDied() {
        woodFor = null; // A trip of the life before (F-25c6k6a).
        woodSearch.reset();
        // Its way down was sound: not among the starts tried in vain, if it stands there in this life.
        if (farAcross != null && farTop != null) farTried.remove(NativeNavigator.cell(farTop));
        atFoot = null; // F-25c6k24b.
        farAcross = null;
        // To the portal as ever, and a start chosen once it is by the water again: due at once, it was the first ground it stood
        // on in the new life, however far off, and the way across as long.
        farDue = false;
        farVia = null;
        farTop = null;
        farAgain = false;
        awayWalks.reset();
    }

    private void endDryStart(BlockPos feet, String why) {
        KindredMod.LOGGER.info("{} dry start for its dig down to the portal: {} at {}, {} (F-25c6k4)",
                dryStartWho, dryStart.toShortString(), feet == null ? "?" : feet.toShortString(), why);
        dryStart = null;
        farShaft = null;
    }

    /** The ring its staircase down to a portal winds on: this far and nearer than {@link #DOWN_RING_OUTER} across (F-25c6k). */
    static final int DOWN_RING_INNER = 3, DOWN_RING_OUTER = 6;

    /** The farther starts for {@code portal} begun afresh, if the last were for another (F-25c6k24). The marks stay: they are the ground's. */
    private void farStartsFor(BlockPos portal) {
        if (portal.equals(farPortal)) return;
        lastTried.clear();
        farPortal = portal;
        farFailed = 0;
        farUnstood = 0;
        farUnreached.clear();
        farDue = false;
        farTried.clear();
        farPit = null;
        awayWalks.reset();
    }

    /** Where a dig down to this portal was tried in vain with no farther start left (F-25c6k25): once a place; and where the one under way began, or null. */
    private final List<dev.kindred.core.route.Cell> lastTried = new ArrayList<>();
    private BlockPos lastFrom;

    /**
     * No farther start left for {@code portal}, and {@code feet} a place to try the dig from all the same (F-25c6k25). Dry, by {@link #chooseDryStart}'s own
     * test: in the water that one takes over, and its start is asked neither the marks nor the earlier tries.
     */
    private boolean lastPlace(BlockPos portal, ServerPlayerEntity player, BlockPos feet) {
        return !inWaterHere(player, feet) && portal.equals(farPortal) && farFailed >= dev.kindred.core.route.WaterMarks.STARTS
                && campaign.waterMarks().lastPlace(player.getServerWorld().getRegistryKey(), NativeNavigator.cell(feet), lastTried);
    }

    /**
     * A dig down to {@code portal} broke into water at {@code feet} (F-25c6k24), or stands over an open {@code cave} there (F-25c6k24c): marked, and the
     * next start due, unless they are all spent.
     */
    private void waterMet(ServerPlayerEntity player, BlockPos portal, BlockPos feet, boolean far, boolean cave) {
        var marks = campaign.waterMarks();
        String who = player.getName().getString();
        if (marks.note(player.getServerWorld().getRegistryKey(), NativeNavigator.cell(feet))) {
            if (cave) KindredMod.LOGGER.info("{} an open cave under its dig down to the portal: marked at {}, {} marks (F-25c6k24c)", who, feet.toShortString(), marks.size());
            else KindredMod.LOGGER.info("{} water met by its dig down to the portal: marked at {}, {} marks (F-25c6k24)", who, feet.toShortString(), marks.size());
        }
        farStartsFor(portal);
        if (far) farFailed++;
        farDue = farFailed < dev.kindred.core.route.WaterMarks.STARTS;
        if (farDue) return;
        descentGivenUp = true;
        KindredMod.LOGGER.info("{} farther start for its dig down to the portal: given up for the portal at {}, {} failed (F-25c6k24)", who,
                portal.toShortString(), farFailed);
    }

    /**
     * What the walk to {@code portal} is judged by. A farther start leads away from it before it leads there: up the last dig's
     * stairs, to the start and down its shaft each count by what is left of them, a clock each (F-25c6k24). By how far off the
     * portal was, the clock ran out on a sound way down and the start was forgotten with it.
     */
    private Headway headwayTo(BlockPos portal, BlockPos feet, double off, int below) {
        // Away for wood it has a clock of its own, the trip's (F-25c6k6a). By how far off the portal was, a trip up out of the ground could
        // only lose, and the way back only make up what it had lost: on 707 it broke off a dig, or sent it elsewhere, in 9 of 11.
        if (woodFor != null && woodSearch.holdsTheLeg(woodPickaxe)) return new Headway(WALK_TO_PORTAL, portal.toImmutable(), off, "away for the wood its dig down lacks");
        // From its last place (F-25c6k25) on a clock of its own: begun after a climb it was no nearer than its walk had been, and was taken for stuck eleven down.
        if (descentPortal != null && descentShaft == null && lastFrom != null) return new Headway(WALK_TO_PORTAL, lastFrom, below, null);
        if (descentPortal != null && descentShaft != null) return new Headway(WALK_TO_PORTAL, (asideHome != null ? asideFrom : descentShaft).withY(portal.getY()), below, null);
        if (dryStart != null && farShaft != null) return new Headway(WALK_TO_PORTAL, dryStart, Math.sqrt(feet.getSquaredDistance(dryStart)), null);
        if (farDue && farVia != null) return new Headway(WALK_TO_PORTAL, farVia, Math.sqrt(feet.getSquaredDistance(farVia)), null);
        return new Headway(WALK_TO_PORTAL, portal.toImmutable(), off, null);
    }

    /**
     * To the next farther start and its dig there (F-25c6k24): dry ground it stood on, well clear of every mark, or away from the
     * nearest mark until there is some. Empty when neither gets anywhere: that counts as one failed.
     */
    private Optional<PortalRunCampaign.Task> fartherStart(NativePlayerBody body, EditPolicy.ServerPolicy policy, BlockPos portal, BlockPos feet, int below) {
        var player = body.entity();
        farWho = player.getName().getString();
        var marks = campaign.waterMarks();
        var dimension = player.getServerWorld().getRegistryKey();
        var here = NativeNavigator.cell(feet);
        // Out of the hole its last dig ended in first, by the stairs it came down: from the foot of it no one walk finds the way to a start some 50 off.
        if (farVia != null) {
            Optional<PortalRunCampaign.Task> up = feet.getY() >= farVia.getY() - 1 ? Optional.empty() : upItsStairs(body, feet);
            if (up.isPresent()) return up;
            farVia = null;
        }
        // Its way from the last start was sound and only left: there again, by the same stairs, not from one 16 off.
        if (farAgain) {
            farAgain = false;
            if (farTop != null && farAgains < MAX_AGAIN && campaign.stoodHere().contains(NativeNavigator.cell(farTop))) {
                farAgains++;
                dryStart = farTop;
                farShaft = farTopShaft;
                dryStartWho = player.getName().getString();
                dryStartWalks.reset();
                KindredMod.LOGGER.info("{} farther start for its dig down to the portal: {} again, its way down sound, time {} (F-25c6k24)", dryStartWho, dryStart.toShortString(), farAgains);
                return fromDryStart(body, portal, feet, below, Math.hypot(feet.getX() - portal.getX(), feet.getZ() - portal.getZ()));
            }
        }
        int clear = dev.kindred.core.route.WaterMarks.clear(farFailed);
        // Its pickaxes are for the way across too: two cells high, over at least that far.
        Optional<PortalRunCampaign.Task> wood = woodForDig(body, policy, portal, below + clear);
        if (wood.isPresent()) return wood;
        var knowledge = campaign.knowledge();
        var was = campaign.waterItWasIn();
        var start = marks.start(dimension, campaign.stoodHere(), was::stoodDry, c -> knowledge.seenWaterColumn(NativeNavigator.pos(c)) || was.water(c),
                NativeNavigator.cell(portal), PORTAL_FAR_BELOW, clear, farTried);
        if (start.isPresent()) {
            dryStart = NativeNavigator.pos(start.get());
            farShaft = NativeNavigator.pos(farPit != null && marks.nearest(dimension, start.get()).isEmpty()
                    ? dev.kindred.core.route.WaterMarks.on(start.get(), farPit, dev.kindred.core.route.WaterMarks.SHAFT_ON) : marks.shaft(dimension, start.get()));
            dryStartWho = player.getName().getString();
            dryStartWalks.reset();
            awayWalks.reset();
            KindredMod.LOGGER.info("{} farther start for its dig down to the portal: chosen {}, {} from the nearest water mark, {} across and {} over the portal at {}, number {} (F-25c6k24)",
                    dryStartWho, dryStart.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", marks.clearOf(dimension, start.get())),
                    String.format(java.util.Locale.ROOT, "%.1f", Math.hypot(dryStart.getX() - portal.getX(), dryStart.getZ() - portal.getZ())),
                    dryStart.getY() - portal.getY(), portal.toShortString(), farFailed + 1);
            return fromDryStart(body, portal, feet, below, Math.hypot(feet.getX() - portal.getX(), feet.getZ() - portal.getZ()));
        }
        if (awayWalks.over(MAX_DRY_START_MISSES)) {
            awayWalks.reset();
            waterMetNowhere(player, portal, feet, clear);
            return Optional.empty();
        }
        var mark = marks.nearest(dimension, here);
        if (mark.isEmpty() && farPit != null) return Optional.of(PortalRunCampaign.go(NativeNavigator.pos(dev.kindred.core.route.WaterMarks.on(here, farPit, 16)), 3, true, AWAY_FROM_PIT));
        if (mark.isEmpty()) {
            farDue = false;
            return Optional.empty();
        }
        return Optional.of(PortalRunCampaign.go(NativeNavigator.pos(dev.kindred.core.route.WaterMarks.on(here, mark.get(), 16)), 3, true, AWAY_FROM_WATER));
    }

    /**
     * Out of the hole its last dig ended in, to {@link #farVia} (F-25c6k24): its own table first, which may stand on them (F-25c6k24d), then up its own
     * stairs; and where no walk goes up them, by a climb as for wood. From the bottom of it no start is looked for. Empty when there is no way up at all.
     */
    private Optional<PortalRunCampaign.Task> upItsStairs(NativePlayerBody body, BlockPos feet) {
        Optional<PortalRunCampaign.Task> table = campaign.tableBack(body);
        if (table.isPresent()) return table;
        if (!farViaWalks.over(MAX_DRY_START_MISSES)) return Optional.of(PortalRunCampaign.go(farVia, 1, true, UP_ITS_STAIRS));
        if (!farViaClimbSaid) KindredMod.LOGGER.info("{} farther start for its dig down to the portal: its own stairs from {} to {} not to be walked; climbs out (F-25c6k24d)",
                body.entity().getName().getString(), feet.toShortString(), farVia.toShortString());
        farViaClimbSaid = true;
        return campaign.climbUp(body, OUT_OF_ITS_HOLE);
    }

    /** Whether {@code spot} is on the stairs it goes back up (F-25c6k24d): no place for its table while there is another. */
    boolean onItsStairs(BlockPos spot) {
        if (farVia == null) return false;
        var stood = campaign.stoodHere();
        return stood.contains(NativeNavigator.cell(spot)) || stood.contains(NativeNavigator.cell(spot.down()));
    }

    /** One of its starts gone without its having stood there (F-25c6k24d): it counts now, so that it ends, and is given back after a move elsewhere. */
    private void farUnstood(BlockPos start) {
        farUnstood++;
        if (start != null) farUnreached.add(NativeNavigator.cell(start));
    }

    /** After a move elsewhere: the starts it never stood at are to be tried again (F-25c6k24d). */
    private void farGivenBack(String who) {
        if (farUnstood == 0) return;
        farFailed = Math.max(0, farFailed - farUnstood);
        farTried.removeAll(farUnreached);
        KindredMod.LOGGER.info("{} farther start for its dig down to the portal: {} it never stood at given back, {} failed (F-25c6k24d)", who, farUnstood, farFailed);
        farUnstood = 0;
        farUnreached.clear();
        farDue = farFailed < dev.kindred.core.route.WaterMarks.STARTS;
    }

    /** No dry ground {@code clear} of its marks, and no walk to any (F-25c6k24). */
    private void waterMetNowhere(ServerPlayerEntity player, BlockPos portal, BlockPos feet, int clear) {
        farFailed++;
        farUnstood(null);
        farDue = farFailed < dev.kindred.core.route.WaterMarks.STARTS;
        KindredMod.LOGGER.info("{} farther start for its dig down to the portal: no dry ground {} from its water marks to be walked to from {} (F-25c6k24)",
                player.getName().getString(), clear, feet.toShortString());
        if (!farDue) descentGivenUp = true;
    }

    /** Which way it goes aside the {@code time}th time: off from the portal, then sideways, to the side of it that it is on first, then to the other. */
    static Direction awayFrom(BlockPos portal, BlockPos feet, int time) {
        int dx = feet.getX() - portal.getX(), dz = feet.getZ() - portal.getZ();
        Direction x = dx >= 0 ? Direction.EAST : Direction.WEST, z = dz >= 0 ? Direction.SOUTH : Direction.NORTH;
        boolean xFirst = Math.abs(dx) >= Math.abs(dz);
        Direction off = xFirst ? x : z, side = xFirst ? z : x;
        return time == 2 ? side : time == 3 ? side.getOpposite() : off;
    }

    /**
     * Aside through the rock on its way down (F-25c6k24): up to {@link #ASIDE_CELLS} on, down as soon as a step there has ground, else
     * each way in turn. Empty once it is there, its staircase's column moved on with it, or when no way gives two cells.
     */
    private Optional<PortalRunCampaign.Task> goAside(NativePlayerBody body, BlockPos portal, BlockPos feet) {
        while (asideWay != null) {
            int gone = Math.abs(feet.getX() - asideFrom.getX()) + Math.abs(feet.getZ() - asideFrom.getZ());
            // From a danger: as far as it takes, that way or not at all, and then down as ever, its staircase ahead of it (F-25c6k20).
            if (asideNeed > 0) {
                Optional<PortalRunCampaign.Task> on = gone >= asideNeed ? Optional.empty()
                        : campaign.tunnelStraight(body, asideWay, portal.getY() + 1, "Aside from danger to dig down to the portal");
                if (on.isPresent()) return on;
                if (gone >= asideNeed) homeFromAside(portal, feet);
                else asideRefused.add(dev.kindred.core.route.Side.valueOf(asideWay.name()));
                windingAt = null;
                windingFrom = null;
                asideWay = null;
                asideNeed = 0;
                return Optional.empty();
            }
            if (gone > 0) {
                // Ground under a step here: down at once, its staircase ahead of it (F-25c6k24).
                BlockPos shaft = feet.offset(asideWay, DOWN_RING_OUTER);
                Optional<PortalRunCampaign.Task> down = campaign.digDownToward(body, portal.getY(), asideWay, DIG_TO_PORTAL);
                if (down.isPresent()) {
                    windingAt = null;
                    windingFrom = null;
                    descentShaft = shaft;
                    asideHome = null;
                    asideWay = null;
                    return down;
                }
            }
            if (gone < ASIDE_CELLS) {
                Optional<PortalRunCampaign.Task> on = campaign.tunnelStraight(body, asideWay, portal.getY() + 1, "Aside from a drop to dig down to the portal");
                if (on.isPresent()) return on;
            }
            if (gone >= 2) {
                descentShaft = feet.offset(asideWay, DOWN_RING_OUTER);
                asideHome = null;
                asideWay = null;
            } else {
                asideWay = ++asideTurns < 4 ? asideWay.rotateYClockwise() : null;
            }
        }
        return Optional.empty();
    }

    /**
     * As {@link #descentRefused(ServerPlayerEntity, BlockPos)}, for {@code why} at {@code feet}: for water, that place is marked and the next start is
     * farther off (F-25c6k24).
     * Over an open cave, a drop on all four sides, that is noted for the giving-up; marked at once only where a farther start for one ended so
     * (F-25c6k24c).
     */
    private void descentRefused(ServerPlayerEntity player, BlockPos portal, BlockPos feet, String why, boolean far) {
        // Only here is a place tried in vain, by where its dig began (F-25c6k25; the lead's review): not for a danger that lapses, a night, an errand, or want
        // of a pickaxe.
        if (lastFrom != null && pickaxeUses(player) > 0) lastTried.add(NativeNavigator.cell(lastFrom));
        lastFrom = null;
        boolean overACave = overworld(player) && dev.kindred.core.route.WaterMarks.overACave(why), cave = overACave && far && portal.equals(caveStartsFor);
        if (overworld(player) && (cave || dev.kindred.core.route.WaterMarks.forWater(why))) {
            waterMet(player, portal, feet, far, cave);
            return;
        }
        if (far) {
            farFailed++;
            farDue = farFailed < dev.kindred.core.route.WaterMarks.STARTS;
            if (farDue) return;
        }
        refusedOver = overACave ? NativeNavigator.cell(feet) : null;
        descentRefused(player, portal);
        refusedOver = null;
    }

    /** Where its dig was given up over an open cave, and since when; kept past every reset of the leg (F-25c6k24c). */
    private final dev.kindred.core.route.CaveNote caveNote = new dev.kindred.core.route.CaveNote();
    /** The place of the refusal now judged, if it was for an open cave; and the portal whose farther starts are for one. */
    private dev.kindred.core.route.Cell refusedOver;
    private BlockPos caveStartsFor;

    /**
     * In plain terms: a player that gave up its dig down to its portal over an open cave, and is still not there a good while later, goes back and
     * digs from farther off, as it does for water.
     *
     * Technical: F-25c6k24c. {@value dev.kindred.core.route.CaveNote#LATER} ticks after the giving-up, all else having had its turn: the place is
     * marked, the giving-up taken back and the next farther start due, three in all. e40c16's 505 Kindred gave its dig up seven times on a ledge 24
     * over its portal and was not through an hour later; of the seven players in thirty games that met four drops, four got through without this.
     */
    private void caveLater(ServerPlayerEntity player, BlockPos portal, int below) {
        if (!overworld(player)) return;
        long now = campaign.lastTick();
        var at = caveNote.due(portal, now);
        if (at.isEmpty() || !descentGivenUp || descentPortal != null || dryStart != null || below < PORTAL_FAR_BELOW) return;
        farStartsFor(portal);
        if (farFailed >= dev.kindred.core.route.WaterMarks.STARTS) return;
        KindredMod.LOGGER.info("{} not at its portal at {} {} ticks after its dig down to it was given up over an open cave: marked at {}, a farther start due (F-25c6k24c)",
                player.getName().getString(), portal.toShortString(), caveNote.ago(now), NativeNavigator.pos(at.get()).toShortString());
        campaign.waterMarks().note(player.getServerWorld().getRegistryKey(), at.get());
        caveNote.forget();
        caveStartsFor = portal;
        descentGivenUp = false;
        descentRefusals = 0;
        farDue = true;
    }

    /** A dig down to {@code portal} refused (F-25c6k): after {@link #MAX_DESCENT_REFUSALS} it is given up for that portal. */
    private void descentRefused(ServerPlayerEntity player, BlockPos portal) {
        // For want of a tool it says nothing of the place (F-25c6k6): not one of its tries.
        if (pickaxeUses(player) <= 0) {
            KindredMod.LOGGER.info("{} dig down to the portal: refused with no pickaxe, not counted (F-25c6k6)", player.getName().getString());
            return;
        }
        if (++descentRefusals >= MAX_DESCENT_REFUSALS && !descentGivenUp) {
            descentGivenUp = true;
            KindredMod.LOGGER.info("{} dig down to the portal: given up for the portal at {} after {} refusals (F-25c6k)",
                    player.getName().getString(), portal.toShortString(), descentRefusals);
            if (refusedOver != null) caveNote.gaveUp(portal, refusedOver, campaign.lastTick());
        }
    }

    /**
     * A descent open and its pass gone elsewhere (the lead's review of F-25c6k): its heading put back and the descent ended
     * before anything else digs, however it was left (a death, another goal or none, another stage or step of the leg, its
     * feet in a portal), as on its own ends. Nothing for a body with no descent open. Come back to it, a descent is begun
     * afresh with its own line.
     */
    /**
     * Before each pass of the campaign, whatever it gives out (the lead's review of F-25c6k): with a descent open, the
     * staircases' heading from before it, so no other dig (stone's staircase, a shelter, the stronghold's descent) goes
     * along the descent's. The descent's own next step turns it round the portal again, as each of its steps does.
     */
    void descentHeadingBack() {
        if (descentPortal != null && headingBeforeDescent != null) campaign.digHeading(headingBeforeDescent);
    }

    void leaveDescent(BlockPos feet, String why) {
        if (dryStart != null) {
            if (farShaft != null && dryStart.equals(farTop)) { // Left on the walk back to it: still the next.
                farAgain = true;
                farAgains--;
            }
            endDryStart(feet, "left: " + why);
        }
        if (descentPortal == null) return;
        farLeft();
        endPortalDescent(descentWho == null ? "?" : descentWho, feet == null ? descentStart : feet, "left the descent: " + why);
    }

    /** Whether it is on its way back to a dry start of F-25c6k4's and F-25c6k21's choosing, and not to a farther one from its marks (fixtures only). */
    boolean dryStartOfItsOwnForTest() { return dryStart != null && farShaft == null; }

    /** How often this dig went aside from a danger (fixtures only). */
    int dangerAsidesForTest() { return dangerAsides; }

    /** For the fixture: digs down to {@code portal} have met water at {@code marks}, and every farther start is used up (F-35c3, F-25c6k25). */
    void farStartsSpentForTest(net.minecraft.registry.RegistryKey<World> dimension, BlockPos portal, List<BlockPos> marks) {
        approachPortal = portal;
        marks.forEach(mark -> campaign.waterMarks().note(dimension, NativeNavigator.cell(mark)));
        farStartsFor(portal);
        farFailed = dev.kindred.core.route.WaterMarks.STARTS;
    }

    /** The places used up with no farther start left (F-25c6k25; fixtures only). */
    List<BlockPos> lastTriedForTest() { return lastTried.stream().map(NativeNavigator::pos).toList(); }

    /** Whether its dig down to this portal is given up (fixtures only). */
    boolean descentGivenUpForTest() { return descentGivenUp; }

    /** How often that choice was asked, afloat over its portal (fixtures only). */
    int dryStartAskedForTest() { return dryStartAsked; }

    /** For the fixture: its dig down to {@code portal} given up already, as after two refusals (F-35c3). */
    void descentGivenUpForTest(BlockPos portal) {
        approachPortal = portal;
        descentGivenUp = true;
    }

    private int dryStartAsked;

    /** Whether a descent to its portal is open (fixtures only). */
    boolean descentOpenForTest() { return descentOpen(); }

    /**
     * Its dig down to the portal begun and neither ended nor left (F-25c6k6). While it is, no climb for food starts: before it
     * begins the food floor comes first, and eating what it holds and the climb when hurt and unfed are as ever.
     */
    boolean descentOpen() { return descentPortal != null; }

    /**
     * On its way across to its portal, at the portal's level (F-25c6k24): no spare and no errand gone for, as on the way down. Only
     * there: called up to the ground or through the portal it is over, though {@link #farAcross} is let go at the portal's own step.
     */
    boolean onWayAcross(ServerPlayerEntity player) {
        return farAcross != null && overworld(player) && Math.abs(player.getBlockY() - farAcross.getY()) < PORTAL_FAR_BELOW;
    }

    /** The portal it has dug down to the level of and is not through yet (F-25c6k24b), and how far across from it that holds. */
    private BlockPos atFoot;
    private double atFootReach;
    private boolean atFootSaid;

    /**
     * From the foot of its dig on into the portal (F-25c6k24b): no spare and no errand gone for, as on the way down. On 707's kept
     * world Sol, some six off its portal after a dig of 109, went back up for the logs of a spare pickaxe for the rest of the run. It ends
     * through the portal, with a death or another portal, off the portal's level, farther across than its dig began, and with the
     * ways into the portal used up, so that it is not held there for good.
     */
    boolean atItsFoot(ServerPlayerEntity player) {
        return atFoot != null && overworld(player) && Math.abs(player.getBlockY() - atFoot.getY()) < PORTAL_FAR_BELOW
                && Math.hypot(player.getBlockX() - atFoot.getX(), player.getBlockZ() - atFoot.getZ()) <= atFootReach
                && !(refusedWaysInto >= MAX_MADE_WAY_INTO && dugToPortalWalkFrom < 0);
    }

    /** Its one line a dig, when the hold there keeps it from something. */
    private void sayAtItsFoot(ServerPlayerEntity player, String held) {
        if (held == null || atFootSaid) return;
        atFootSaid = true;
        KindredMod.LOGGER.info("{} at the foot of its dig, by the portal at {}, {}; on into it (F-25c6k24b)", player.getName().getString(), atFoot.toShortString(), held);
    }

    /** The one line its dig down to the portal ends with (F-25c6k): from what Y to what Y, and why it ended. */
    private void endPortalDescent(ServerPlayerEntity player, BlockPos feet, String why) {
        endPortalDescent(player.getName().getString(), feet, why);
    }

    private void endPortalDescent(String who, BlockPos feet, String why) {
        KindredMod.LOGGER.info("{} dig down to the portal: from Y {} to Y {}, ended {} (F-25c6k)",
                who, descentStart.getY(), feet.getY(), why);
        if (descentFromDry) KindredMod.LOGGER.info("{} dig down from its dry start {}: ended at {}, {} (F-25c6k4)",
                who, descentStart.toShortString(), feet.toShortString(), why);
        descentFromDry = false;
        descentShaft = null;
        asideHome = null;
        asideWay = null;
        asideNeed = 0;
        dangerAsides = 0;
        asideRefused.clear();
        errandHeldFor = null;
        spareHeldSaid = false;
        descentPortal = null;
        descentDimension = null;
        descentStart = null;
        descentWho = null;
        if (headingBeforeDescent != null) campaign.digHeading(headingBeforeDescent);
        headingBeforeDescent = null;
    }

    private Optional<PortalRunCampaign.Task> fight(ServerPlayerEntity player, Class<? extends LivingEntity> type, double range, String label) {
        LivingEntity mob = inSight(player, type, range);
        if (mob == null) return Optional.empty();
        var strike = PortalRunCampaign.strike(player, mob, label);
        var args = new java.util.HashMap<>(strike.args());
        // An enderman hunted for its pearl is not to blink away (F-25c6i11). One it only defends itself from may: that is a rescue.
        if (mob instanceof EndermanEntity) args.put("pearl", "true");
        return fighting(mob, Optional.of(new PortalRunCampaign.Task("native_fight", Map.copyOf(args), strike.label())));
    }

    /**
     * The mobs it means to fight on its walks, which wary routes need not keep clear of: blazes while it is short of
     * rods, endermen while it is short of pearls (endermen only fight when looked at, but a route need not avoid one
     * it wants). Every other hostile mob a walk gives a wide berth where the ground allows.
     */
    private String wanted() {
        if (lastSnapshot == null) return "";
        var kinds = new ArrayList<String>();
        if (StrongholdRunPlanner.stage(lastSnapshot).ordinal() <= StrongholdRunPlanner.Stage.BLAZE_RODS.ordinal()
                && 2 * lastSnapshot.blazeRods() + lastSnapshot.blazePowder() + lastSnapshot.eyes() < StrongholdRunPlanner.PEARLS_TARGET) kinds.add("blaze");
        if (lastSnapshot.enderPearls() + lastSnapshot.eyes() < StrongholdRunPlanner.PEARLS_TARGET) kinds.add("enderman");
        if (provisions.chunks().stream().anyMatch(c -> c.need() == Need.STRING)) kinds.add("spider");
        return String.join(",", kinds);
    }

    // ------------------------------------------------------------------ follow-ups (F-25c7)

    /** The tasks still ahead at this point of the trip, from the stage the route alone would be at. */
    static Set<Objective> ahead(StrongholdRunSnapshot s) {
        var ahead = EnumSet.of(Objective.END_FIGHT, Objective.SURVIVAL);
        var base = StrongholdRunPlanner.stage(s, StrongholdRunPlanner.Provisions.NONE);
        if (base.ordinal() <= StrongholdRunPlanner.Stage.RETURN.ordinal()) ahead.add(Objective.NETHER_TRIP);
        if (base != StrongholdRunPlanner.Stage.DONE) ahead.add(Objective.STRONGHOLD);
        return ahead;
    }

    /**
     * The task whose gate the player stands at: the Nether trip while the next thing is going through, the End fight
     * at the stronghold before going down.
     */
    static Set<Objective> atGate(StrongholdRunSnapshot s) {
        var base = StrongholdRunPlanner.stage(s, StrongholdRunPlanner.Provisions.NONE);
        boolean overworld = s.dimension() == StrongholdRunSnapshot.Dimension.OVERWORLD;
        if (overworld && (base == StrongholdRunPlanner.Stage.PREPARE || base == StrongholdRunPlanner.Stage.NETHER)) return Set.of(Objective.NETHER_TRIP);
        if (base == StrongholdRunPlanner.Stage.DESCEND) return Set.of(Objective.END_FIGHT);
        return Set.of();
    }

    /** A chunk of the queue as a skill: searched for only when a task's gate is due it. */
    private Optional<PortalRunCampaign.Task> followUp(StrongholdRunPlanner.Step step, StrongholdRunSnapshot s, PortalRunSnapshot p,
                                                      NativePlayerBody body, EditPolicy.ServerPolicy policy) {
        Need need = Need.valueOf(step.item());
        boolean due = provisions.gated().values().stream().flatMap(List::stream).anyMatch(c -> c.need() == need);
        return campaign.followUps().realize(need, step.count(), due, step.why(), p, body, policy, s.swordTier());
    }

    /** The queue in words for the strategist, as it stood on the last pass. */
    String queueReport(ServerPlayerEntity player) {
        return campaign.followUps().describe(player);
    }

    /**
     * The brick a blaze search's walk along the fortress, or way made onto it, last picked, its label and how many cells over
     * it were asked seen open (F-25c6n2a). Test-only, as {@code PlayerRuntime.nativeTaskForTest}: no decision reads it and
     * it is never logged; a fixture judges the pick by what is over the brick, from where its eyes were as it picked it
     * ({@code eyes}, F-25c6n2b).
     */
    record BrickPick(BlockPos brick, String label, int cells, net.minecraft.util.math.Vec3d eyes) {}

    private BrickPick brickPickForTest;
    /** The picks its walk along the fortress and its way up onto it keep to, as they were made (F-25c6n8). Test-only too. */
    private BrickPick alongPick, upPick;

    /** The last {@link BrickPick}, or null (fixtures only, F-25c6n2a). */
    BrickPick brickPickForTest() { return brickPickForTest; }

    /** How near a brick it knows it counts as being at the fortress, for the search for blazes. */
    static final int ABOUT = 24;
    /** When it was last said to search on past the first brick's reach: at most once a second (F-25c6n6). */
    private long searchedOnSaid = Long.MIN_VALUE / 2;

    /** The brick its walk along the fortress is making for, and since when; given up after {@link #ALONG_TICKS} (F-25c6n8). */
    private BlockPos alongTo;
    private long alongSince;
    static final int ALONG_TICKS = 600;
    /** Its way up onto the fortress (F-25c6n8): since when, or -1; the brick it makes for; and the sides given up, until when. */
    private long upSince = -1;
    private BlockPos upTo;
    private final Map<BlockPos, Long> sidesRefused = new java.util.HashMap<>();
    static final int UP_TICKS = 600, SIDE = 8, SIDE_TICKS = 2400;
    /** Where the search along the fortress has been, a place every {@link #WALKED_APART} blocks, the last {@link #WALKED_KEPT} (F-25c6n8). */
    private final java.util.ArrayDeque<BlockPos> walkedAlong = new java.util.ArrayDeque<>();
    static final int WALKED_APART = 6, WALKED_KEPT = 64;
    /** When it last looked along the fortress's floor, and how long until it may again (F-25c6n8). */
    private long floorLookAt = Long.MIN_VALUE / 2;
    static final int FLOOR_LOOK_TICKS = 20, FLOOR_LOOKS = 256;
    /**
     * What a block of height off the level it stands on costs a brick, in blocks of distance (F-25c6n8): it walks along the
     * floor it is on. A parapet's top, a block up, led it over the side of the fortress, with no walk back up.
     */
    static final int LEVEL_COST = 8;
    /**
     * Bricks a search refused, and until when they are not asked again (F-25c6n8): {@link #COVERED_TICKS} for one it saw a
     * solid block over, {@link #UNSEEN_TICKS} for one whose cells it could not see from there. At most eight a search.
     */
    private final Map<BlockPos, Long> refusedUntil = new java.util.HashMap<>();
    static final int COVERED_TICKS = 1200, UNSEEN_TICKS = 100;

    /** Its way back up to the fortress from far below its deck: the stage and the clock (F-25c6n10). */
    private final DeckReturn deckReturn = new DeckReturn();
    /**
     * Bricks of the fortress it has stood on or seen room over, {@link #DECK_APART} apart, the last {@link #DECK_KEPT}
     * (F-25c6n10): what "level with the fortress" is measured from. Not any brick it knows: the bridges stand on brick legs
     * that reach the ground, and beside one a player is level with a brick and 28 under the deck.
     */
    private final java.util.ArrayDeque<BlockPos> decks = new java.util.ArrayDeque<>();
    static final int DECK_APART = 6, DECK_KEPT = 32, DECK_ACROSS = 32;
    /** The last place it stood level with the deck: the way it came leads back there. */
    private BlockPos levelAt;
    /** The brick its way across makes for, kept for the try. */
    private BlockPos acrossTo;
    private DeckReturn.Stage backStage = DeckReturn.Stage.NONE;
    private long levelKeptSaid = Long.MIN_VALUE / 2;
    static final String BACK_UP = "Back up to the fortress";

    /** A brick of the deck it has stood on or seen room over, kept (F-25c6n10). */
    private void deckKnown(BlockPos brick) {
        if (decks.stream().anyMatch(d -> d.isWithinDistance(brick, DECK_APART))) return;
        decks.addLast(brick.toImmutable());
        if (decks.size() > DECK_KEPT) decks.removeFirst();
    }

    private static double across(BlockPos a, BlockPos b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    /** The nearest brick across of the deck it knows room over, within {@link #DECK_ACROSS}, or null. */
    private BlockPos deckBy(BlockPos feet) {
        return decks.stream().filter(d -> across(d, feet) <= DECK_ACROSS && !setAside(d)).min(java.util.Comparator.comparingDouble(d -> across(d, feet))).orElse(null);
    }

    /**
     * The height its feet have on the deck over or by it (F-25c6n10): of the nearest brick it knows room over; with none known,
     * of the highest brick it knows within {@link #ABOUT} across, as from below it sees the deck's underside. Null with neither.
     */
    private Integer deckLevel(BlockPos feet) {
        BlockPos deck = deckBy(feet);
        if (deck != null) return deck.getY() + 1;
        return campaign.knowledge().all(WorldKnowledge.Kind.NETHER_BRICK).stream().filter(b -> across(b, feet) <= ABOUT)
                .map(b -> b.getY() + 1).max(Integer::compare).orElse(null);
    }

    /**
     * From far below the fortress's deck, back up to it before any look for blazes (F-25c6n10): the way it came, to the last
     * place it stood level with the deck; that refused, or none, up from here a few blocks a plan; then across to the deck.
     * Each is a short plan: one plan all the way up from under it used up its positions and gave nothing. Empty at the
     * fortress, or resting after a try given up. A way across that needs more blocks than it holds is not to be had until it
     * has them: it digs a short stair down where it stands for them, and comes up again.
     */
    private Optional<PortalRunCampaign.Task> backUpToDeck(NativePlayerBody body, long tick) {
        var player = body.entity();
        if (!nether(player)) return Optional.empty();
        BlockPos feet = player.getBlockPos();
        if (onFortress(player)) deckKnown(feet.down());
        Integer deck = deckLevel(feet);
        if (deck == null) return Optional.empty();
        int under = deck - feet.getY();
        if (player.isOnGround() && Math.abs(under) <= DeckReturn.LEVEL) levelAt = feet.toImmutable();
        boolean trail = levelAt != null && across(levelAt, feet) <= 2 * DECK_ACROSS && !feet.equals(levelAt);
        var walk = trail ? PortalRunCampaign.goWary(levelAt, 1, true, BACK_UP + ": the way it came", wanted()) : null;
        var before = backStage;
        backStage = deckReturn.pass(tick, under, trail ? Math.sqrt(levelAt.getSquaredDistance(feet)) : -1,
                walk != null && (campaign.setAside(walk) || campaign.unreachable(levelAt)), onFortress(player));
        String ended = deckReturn.ended();
        if (ended != null) saidBackUp(player, feet, under, ended + ", " + deckReturn.ticks(tick) + " ticks on");
        if (backStage != before && backStage != DeckReturn.Stage.NONE) {
            acrossTo = null;
            saidBackUp(player, feet, under, switch (backStage) {
                case TRAIL -> "goes back the way it came, to " + levelAt.toShortString();
                case CLIMB -> "climbs from where it is";
                default -> "level with it, makes its way across";
            });
        }
        Optional<PortalRunCampaign.Task> step = switch (backStage) {
            case NONE -> Optional.empty();
            case TRAIL -> Optional.of(walk);
            case CLIMB -> climbTowardDeck(body, feet, deck);
            case ACROSS -> acrossToDeck(body, feet);
        };
        if (step.isEmpty() && backStage != DeckReturn.Stage.NONE && player.isOnGround()) {
            // Level with it and no brick known with room over it: the search from up here sees for itself.
            boolean look = backStage == DeckReturn.Stage.ACROSS && (acrossTo == null || acrossTo.up().isWithinDistance(feet, 2));
            if (look) deckReturn.done("level with it, looks from here");
            else deckReturn.none("no step to be had", tick);
            saidBackUp(player, feet, under, deckReturn.ended() + ", " + deckReturn.ticks(tick) + " ticks on");
            backStage = DeckReturn.Stage.NONE;
        }
        return step;
    }

    /** Fixtures only: the last place it stood level with the deck forgotten, as for a player that never has. */
    void forgetLevelForTest() { levelAt = null; }

    private static void saidBackUp(ServerPlayerEntity player, BlockPos feet, int under, String what) {
        KindredMod.LOGGER.info("{} {} below the fortress's deck at {}: {} (F-25c6n10)", player.getName().getString(), under, feet.toShortString(), what);
    }

    /** Up a few blocks from here, walking, digging or on blocks of its own; or the digger's own stair, toward the deck. */
    private Optional<PortalRunCampaign.Task> climbTowardDeck(NativePlayerBody body, BlockPos feet, int deck) {
        int rise = Math.min(deck, feet.getY() + 4);
        BlockPos near = deckBy(feet);
        BlockPos toward = near == null ? feet.withY(rise) : new BlockPos(feet.getX() + Integer.signum(near.getX() - feet.getX()) * 4, rise,
                feet.getZ() + Integer.signum(near.getZ() - feet.getZ()) * 4);
        int dx = toward.getX() - feet.getX(), dz = toward.getZ() - feet.getZ();
        Direction way = dx == 0 && dz == 0 ? null : Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
        return campaign.buildRoute(body, toward, pos -> pos.getY() >= rise, false, BACK_UP + ": up")
                .or(() -> campaign.climbUpToward(body, deck, way, BACK_UP + ": up"));
    }

    /** Level with the deck: the way across to a brick of it that it knows room over. */
    private Optional<PortalRunCampaign.Task> acrossToDeck(NativePlayerBody body, BlockPos feet) {
        if (acrossTo == null) acrossTo = deckBy(feet);
        if (acrossTo == null) return Optional.empty();
        BlockPos stand = acrossTo.up();
        // The blocks first: with too few, a plan across came back in part and walked it down the slope again, over and over.
        double off = across(acrossTo, feet);
        if (off > 2 && campaign.wayBlocks(body.entity()) < (int) Math.ceil(off) + 2) {
            var dug = campaign.digDown(body, stand.getY() - DeckReturn.BELOW + 1, BACK_UP + ": blocks for the way across");
            if (dug.isPresent()) return dug;
        }
        return campaign.buildRoute(body, stand, pos -> pos.getSquaredDistance(stand) <= 1, false, BACK_UP + ": across");
    }

    /** By the fortress's spawner, where blazes keep coming; otherwise along the fortress for one. */
    private Optional<PortalRunCampaign.Task> seekBlaze(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var back = backUpToDeck(body, campaign.lastTick());
        if (back.isPresent()) return back;
        // A fortress seen from afar (staged run 9 saw one 125 blocks off): there first, before looking about it.
        // F-25c6n6: there is by any of its bricks, not by the first one seen: on it, the search goes the length of it.
        if (fortress != null && fortress.getSquaredDistance(feet) > ABOUT * ABOUT) {
            var by = campaign.knowledge().nearest(world, WorldKnowledge.Kind.NETHER_BRICK, feet,
                    b -> b.getSquaredDistance(feet) <= ABOUT * ABOUT && !setAside(b));
            if (by.isEmpty()) return toFortress(body);
            long now = campaign.lastTick();
            if (now - searchedOnSaid >= 20) {
                searchedOnSaid = now;
                KindredMod.LOGGER.info("{} searches on along the fortress: its first brick {} off, one it knows at {} (F-25c6n6)", player.getName().getString(),
                        Math.round(Math.sqrt(fortress.getSquaredDistance(feet))), by.get().toShortString());
            }
        }
        var spawner = campaign.knowledge().nearest(world, WorldKnowledge.Kind.SPAWNER, feet,
                b -> world.getBlockState(b).isOf(Blocks.SPAWNER) && !campaign.unreachable(b) && !spawnersSetAside.contains(b));
        if (spawner.isPresent()) {
            if (spawner.get().getSquaredDistance(feet) > 7 * 7) {
                return Optional.of(PortalRunCampaign.go(spawner.get(), 5, true, "Walk to the blaze spawner"));
            }
            // Its wait is the fight for blaze rods' (F-25c6k3, slice d): a spawner whose blazes never come ends in a spell.
            spawnerWaited = spawner.get().toImmutable();
            var wait = new PortalRunCampaign.Task("native_wait", Map.of("seconds", "3"), "Wait by the blaze spawner");
            headway = new Headway(FIGHT_FOR_RODS, null, -rodGain, null, wait.label());
            return Optional.of(wait);
        }
        // Along the fortress to bricks not yet walked to, a couple of dozen blocks on.
        // F-25c6n8: the brick picked is kept till it is come to or given up, and only then is walked to. This is asked while
        // another step still runs: marked as it was picked, a brick was used up unwalked.
        long tick = campaign.lastTick();
        if (walkedAlong.stream().noneMatch(at -> at.isWithinDistance(feet, WALKED_APART))) {
            walkedAlong.addLast(feet.toImmutable());
            if (walkedAlong.size() > WALKED_KEPT) walkedAlong.removeFirst();
        }
        if (alongTo != null) {
            boolean come = alongTo.up().isWithinDistance(feet, 3), noWalk = !come && campaign.setAside(alongWalk());
            if (come || noWalk || campaign.blocked(alongTo) || campaign.unreachable(alongTo) || tick - alongSince > ALONG_TICKS
                    || alongTo.getSquaredDistance(feet) > 4 * ABOUT * ABOUT) {
                KindredMod.LOGGER.info("{} {} the brick at {}, {} ticks on (F-25c6n8)", player.getName().getString(), come ? "came along the fortress to" : "gives up",
                        alongTo.toShortString(), tick - alongSince);
                visited.add(cell(alongTo));
                if (alongPicked != null) visited.add(cell(alongPicked));
                // Refused from beside or under it: up onto it first, and no other brick walked to till then. To that same brick:
                // it saw room over it as it picked it, and from under the fortress it sees room over none.
                if (noWalk && upSince < 0 && !onFortress(player)) {
                    upSince = tick;
                    BlockPos under = alongTo;
                    if (sidesRefused.keySet().stream().noneMatch(side -> side.isWithinDistance(under, SIDE))) {
                        upTo = alongTo;
                        upPick = new BrickPick(upTo, "Make a way onto the fortress", 1, alongPick.eyes()); // Its cell seen open then.
                        KindredMod.LOGGER.info("{} makes its way up onto the fortress, to the brick at {} from {} (F-25c6n8)", player.getName().getString(),
                                upTo.toShortString(), feet.toShortString());
                    }
                }
                alongTo = null;
            }
        }
        // F-25c6n2: room over a brick counts only as seen open from its eyes ({@link #seenOpen}), never read from the world.
        // F-25c6n8: a brick with one it knows on top of it is not asked: beside a wall, all of a search's tries went on those.
        // Nor one refused of late: a wall's top row under rock, or bricks out of its sight, took every try, plan after plan.
        var knowledge = campaign.knowledge();
        refusedUntil.values().removeIf(until -> tick >= until);
        java.util.function.BiConsumer<BlockPos, Boolean> refused = (b, covered) -> refusedUntil.put(b, tick + (covered ? COVERED_TICKS : UNSEEN_TICKS));
        Optional<PortalRunCampaign.Task> up = upOntoFortress(body, tick, refused);
        if (up.isPresent()) return up;
        // On the fortress it looks along its floor before it picks. The sweep's line goes to a block's middle, so on a level
        // floor it meets a nearer brick first: standing on a deck it knew the deck some two blocks on, took a parapet's top
        // instead, or found nothing and went exploring off the side.
        if (alongTo == null && tick - floorLookAt >= FLOOR_LOOK_TICKS && knowledge.nearest(world, WorldKnowledge.Kind.NETHER_BRICK, feet,
                b -> b.isWithinDistance(feet, 5)).isPresent()) {
            floorLookAt = tick;
            lookAlongFloor(player);
        }
        if (alongTo == null) {
            seenOpenOver(player, keep -> knowledge.best(world, WorldKnowledge.Kind.NETHER_BRICK,
                    b -> alongCost(b, feet),
                    b -> !knowledge.knows(WorldKnowledge.Kind.NETHER_BRICK, b.up()) && !refusedUntil.containsKey(b) && keep.test(b)
                            && !visited.contains(cell(b)) && !campaign.blocked(b) && !campaign.unreachable(b)), 1, refused, null).ifPresent(b -> {
                                alongPicked = b.toImmutable();
                                alongTo = offTheSide(player, alongPicked);
                                deckKnown(alongTo);
                                alongSince = tick;
                                alongPick = new BrickPick(alongTo, "Walk along the fortress for blazes", 1, player.getEyePos());
                                KindredMod.LOGGER.info("{} walks along the fortress to the brick at {}, {} off (F-25c6n8)", player.getName().getString(),
                                        alongTo.toShortString(), Math.round(Math.sqrt(alongTo.getSquaredDistance(feet))));
                            });
        }
        if (alongTo != null) {
            brickPickForTest = alongPick;
            return Optional.of(alongWalk());
        }
        // By the fortress with no brick walk left from here (it stands below, across lava): a way made onto it.
        var onto = seenOpenOver(player, keep -> knowledge.nearest(world, WorldKnowledge.Kind.NETHER_BRICK, feet,
                b -> !knowledge.knows(WorldKnowledge.Kind.NETHER_BRICK, b.up()) && !knowledge.knows(WorldKnowledge.Kind.NETHER_BRICK, b.up(2))
                        && !refusedUntil.containsKey(b) && keep.test(b) && !campaign.blocked(b.up())), 2, refused, null);
        onto.ifPresent(this::deckKnown);
        if (onto.isPresent() && onto.get().up().getSquaredDistance(feet) > 3 * 3) {
            BlockPos stand = onto.get().up();
            Optional<PortalRunCampaign.Task> made = campaign.buildRoute(body, stand, pos -> pos.getSquaredDistance(stand) <= 2 * 2, false,
                    "Make a way onto the fortress");
            if (made.isPresent()) {
                brickPickForTest = new BrickPick(onto.get().toImmutable(), "Make a way onto the fortress", 2, player.getEyePos());
                return made;
            }
        }
        return explore(body, BLAZES);
    }

    private static final String BLAZES = "blazes";

    /** Whether it stands on nether bricks: the floor under its own feet. */
    private static boolean onFortress(ServerPlayerEntity player) {
        return player.isOnGround() && WorldKnowledge.classify(player.getServerWorld().getBlockState(player.getBlockPos().down())) == WorldKnowledge.Kind.NETHER_BRICK;
    }

    /**
     * The way made up onto the fortress once a walk along it was refused from beside or under it (F-25c6n8): to the nearest
     * brick it sees room over, the same one until it stands on the fortress. Given up {@link #UP_TICKS} after it began, or as
     * no way there can be made: every brick within {@link #SIDE} of that one is then left out of it for {@link #SIDE_TICKS},
     * so the next way up is tried at another side, and with none the search goes on as before. Empty when none is under way.
     */
    private Optional<PortalRunCampaign.Task> upOntoFortress(NativePlayerBody body, long tick, java.util.function.BiConsumer<BlockPos, Boolean> refused) {
        if (upSince < 0) return Optional.empty();
        var player = body.entity();
        BlockPos feet = player.getBlockPos();
        if (onFortress(player)) {
            KindredMod.LOGGER.info("{} is up on the fortress at {}, {} ticks on (F-25c6n8)", player.getName().getString(), feet.toShortString(), tick - upSince);
            upSince = -1;
            upTo = null;
            return Optional.empty();
        }
        var knowledge = campaign.knowledge();
        sidesRefused.values().removeIf(until -> tick >= until);
        if (upTo == null) {
            seenOpenOver(player, keep -> knowledge.nearest(player.getServerWorld(), WorldKnowledge.Kind.NETHER_BRICK, feet,
                    b -> !knowledge.knows(WorldKnowledge.Kind.NETHER_BRICK, b.up()) && !knowledge.knows(WorldKnowledge.Kind.NETHER_BRICK, b.up(2))
                            && !refusedUntil.containsKey(b) && keep.test(b) && !campaign.blocked(b.up())
                            && sidesRefused.keySet().stream().noneMatch(side -> side.isWithinDistance(b, SIDE))), 2, refused, null).ifPresent(b -> {
                                upTo = b.toImmutable();
                                upPick = new BrickPick(upTo, "Make a way onto the fortress", 2, player.getEyePos());
                                KindredMod.LOGGER.info("{} makes its way up onto the fortress, to the brick at {} from {} (F-25c6n8)", player.getName().getString(),
                                        upTo.toShortString(), feet.toShortString());
                            });
        }
        if (upTo != null && tick - upSince <= UP_TICKS) {
            BlockPos stand = upTo.up();
            var made = campaign.buildRoute(body, stand, pos -> pos.getSquaredDistance(stand) <= 1, false, "Make a way onto the fortress");
            if (made.isPresent()) {
                brickPickForTest = upPick;
                return made;
            }
        }
        KindredMod.LOGGER.info("{} gives up its way up onto the fortress{}, {} ticks on (F-25c6n8)", player.getName().getString(),
                upTo == null ? ": no brick it sees room over" : " at " + upTo.toShortString(), tick - upSince);
        if (upTo != null) sidesRefused.put(upTo, tick + SIDE_TICKS);
        upSince = -1;
        upTo = null;
        return Optional.empty();
    }

    /**
     * What a brick costs as the next to walk along the fortress to, the least taken (F-25c6n8): half the way to it, less how
     * far it is from anywhere the search has been, up to {@link #ABOUT}; and {@link #LEVEL_COST} a block off its own level. On
     * fresh floor that is a brick {@link #ABOUT} on, as before; with fresh floor on one side only, it goes on that way, where
     * the brick nearest {@link #ABOUT} off was as often one behind it, over floor it had just walked.
     */
    private double alongCost(BlockPos b, BlockPos feet) {
        double fresh = ABOUT;
        for (BlockPos at : walkedAlong) fresh = Math.min(fresh, Math.sqrt(at.getSquaredDistance(b)));
        return Math.sqrt(b.getSquaredDistance(feet)) / 2 - fresh + LEVEL_COST * Math.abs(b.getY() + 1 - feet.getY());
    }

    /**
     * The nether bricks of the floor it stands on within {@link #ABOUT} whose tops it sees, remembered (F-25c6n8): a sight line
     * from its eyes to just within the middle of a brick's top, meeting that brick first. Nearest first, at most
     * {@link #FLOOR_LOOKS} lines; a brick already remembered costs none.
     */
    private void lookAlongFloor(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        var knowledge = campaign.knowledge();
        BlockPos floor = player.getBlockPos().down();
        var bricks = new ArrayList<BlockPos>();
        for (int dx = -ABOUT; dx <= ABOUT; dx++) for (int dz = -ABOUT; dz <= ABOUT; dz++) {
            if (dx * dx + dz * dz > ABOUT * ABOUT) continue;
            BlockPos at = floor.add(dx, 0, dz);
            if (world.isChunkLoaded(at) && WorldKnowledge.classify(world.getBlockState(at)) == WorldKnowledge.Kind.NETHER_BRICK
                    && !knowledge.knows(WorldKnowledge.Kind.NETHER_BRICK, at)) bricks.add(at);
        }
        bricks.sort(java.util.Comparator.comparingDouble(b -> b.getSquaredDistance(floor)));
        var eye = player.getEyePos();
        for (BlockPos at : bricks.subList(0, Math.min(FLOOR_LOOKS, bricks.size()))) {
            var top = new net.minecraft.util.math.Vec3d(at.getX() + 0.5, at.getY() + 0.99, at.getZ() + 0.5);
            var hit = world.raycast(new net.minecraft.world.RaycastContext(eye, top, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK && hit.getBlockPos().equals(at)) {
                knowledge.remember(WorldKnowledge.Kind.NETHER_BRICK, at);
            }
        }
    }

    /** The brick {@link #alongTo} was picked for, before a row further from the side was taken (F-25c6n45). */
    private BlockPos alongPicked;

    /**
     * F-25c6n45: {@code picked}, or a brick near it that is not at the side of the deck ({@link dev.kindred.core.route.InnerBrick}). Of 105 bricks picked beside an open side in twenty
     * games 95 lay in the outermost row, over the lava sea. Another brick is asked all the pick asks: the pick's {@code keep} leaves out those it doesn't see open over, and that is
     * looked at here itself. A side counts as open only as seen: a sight line to where a floor's top would be there meets none.
     */
    private BlockPos offTheSide(ServerPlayerEntity player, BlockPos picked) {
        var world = player.getServerWorld();
        var knowledge = campaign.knowledge();
        var navigator = new NativeNavigator(world);
        var eye = player.getEyePos();
        BlockPos inner = NativeNavigator.pos(dev.kindred.core.route.InnerBrick.inward(NativeNavigator.cell(picked), at -> {
            BlockPos b = NativeNavigator.pos(at);
            return knowledge.knows(WorldKnowledge.Kind.NETHER_BRICK, b) && !knowledge.knows(WorldKnowledge.Kind.NETHER_BRICK, b.up()) && !refusedUntil.containsKey(b) && !visited.contains(cell(b))
                    && !campaign.blocked(b) && !campaign.unreachable(b) && navigator.standable(b.up()) && looksOver(player, b.up()) && metToward(player, b.up()) == null;
        }, at -> {
            BlockPos side = NativeNavigator.pos(at);
            if (!world.isChunkLoaded(side) || !navigator.core().openDrop(at.up())) return false;
            var top = new net.minecraft.util.math.Vec3d(side.getX() + 0.5, side.getY() + 0.99, side.getZ() + 0.5);
            return looksOver(player, side.up()) && world.raycast(new net.minecraft.world.RaycastContext(eye, top, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player)).getType() == net.minecraft.util.hit.HitResult.Type.MISS;
        }));
        if (!inner.equals(picked)) KindredMod.LOGGER.info("F-25c6n45: {} takes the brick at {}, not {} at the deck's side", player.getName().getString(), inner.toShortString(), picked.toShortString());
        return inner.toImmutable();
    }

    /** The walk to {@link #alongTo}; set aside by the campaign once it has failed, and the brick then given up (F-25c6n8). */
    private PortalRunCampaign.Task alongWalk() {
        return PortalRunCampaign.goWary(alongTo.up(), 2, true, "Walk along the fortress for blazes", wanted());
    }

    /** To a warped forest seen, where endermen gather; otherwise on across the Nether. */
    private Optional<PortalRunCampaign.Task> seekEnderman(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (nether(player)) {
            var forest = seenOpenOver(player, keep -> campaign.knowledge().best(world, WorldKnowledge.Kind.WARPED,
                    b -> b.getSquaredDistance(feet), b -> keep.test(b) && !visited.contains(cell(b)) && !campaign.unreachable(b)), 1, "warped forest");
            if (forest.isPresent() && forest.get().getSquaredDistance(feet) > 6 * 6) {
                visited.add(cell(forest.get()));
                return Optional.of(PortalRunCampaign.go(forest.get().up(), 3, true, "Walk into the warped forest for endermen"));
            }
        }
        return explore(body, "endermen");
    }

    /**
     * To the fortress once seen: walking, and where the walk fails (across lava, up a cliff), the way a player would
     * make, bridging and pillaring with its own blocks and digging through.
     */
    private Optional<PortalRunCampaign.Task> toFortress(NativePlayerBody body) {
        var player = body.entity();
        BlockPos feet = player.getBlockPos();
        double off = Math.sqrt(fortress.getSquaredDistance(feet));
        // Its headway, the walk, the made way and the explore on toward it alike, is the fortress's brick getting nearer
        // (F-25c6k3, slice c): one clock for the fortress in this dimension, whichever of the three is given out.
        headway = new Headway(WALK_TO_FORTRESS, fortress, off, null);
        long now = campaign.lastTick();
        // A walk there that got no closer (a partial route ending where it began; staged run 9 walked there 293 times
        // from one spot) is given up for a made way, and the made way kept to for FORTRESS_MADE_WAY_TICKS: the stall is
        // counted across plans, not forgotten on the next one (F-25c6n).
        boolean stalled = fortressWalkFrom >= 0 && off > fortressWalkFrom - 2;
        if (stalled) {
            fortressMadeWayUntil = now + FORTRESS_MADE_WAY_TICKS;
            KindredMod.LOGGER.info("{} fortress walk stalled {} off (set out {} off): makes a way for {} ticks (F-25c6n)", player.getName().getString(),
                    String.format(java.util.Locale.ROOT, "%.1f", off), String.format(java.util.Locale.ROOT, "%.1f", fortressWalkFrom), FORTRESS_MADE_WAY_TICKS);
        }
        fortressWalkFrom = -1;
        BlockPos aim = fortressStand(player);
        if (now >= fortressMadeWayUntil && aim != null && !campaign.unreachable(aim)) {
            if (!aim.equals(fortressAim)) {
                fortressAim = aim;
                KindredMod.LOGGER.info("{} fortress at {}: walks to {}, a cell it saw beside the brick it saw (F-25c6n)", player.getName().getString(),
                        fortress.toShortString(), aim.toShortString());
            }
            fortressWalkFrom = off;
            return Optional.of(PortalRunCampaign.goWary(aim, 3, true, "Walk to the fortress", wanted()));
        }
        boolean tooFar = aim == null && !looksOver(player, fortress.up());
        if (tooFar) sayTooFar(player, "fortress", fortress);
        if (aim == null && !tooFar && now >= fortressMadeWayUntil && !fortress.equals(fortressNoStand)) {
            // Where main walked at the brick itself: told once a fortress, so the made way taken instead is in the log.
            fortressNoStand = fortress;
            KindredMod.LOGGER.info("{} fortress at {}: no cell seen open beside it; makes a way (F-25c6n)", player.getName().getString(),
                    fortress.toShortString());
        }
        BlockPos target = fortress;
        Optional<PortalRunCampaign.Task> made = madeWayToFortress(body, feet, target);
        // F-25c6n: a made way that has nothing to give ends the hold at once, and the walk is tried again: holding to it
        // then only had the player wait where it stood.
        if (made.isEmpty() && now < fortressMadeWayUntil && aim != null && !campaign.unreachable(aim)) {
            fortressMadeWayUntil = -1;
            KindredMod.LOGGER.info("{} fortress: no made way from {}; walks again (F-25c6n)", player.getName().getString(), feet.toShortString());
            fortressWalkFrom = off;
            return Optional.of(PortalRunCampaign.goWary(aim, 3, true, "Walk to the fortress", wanted()));
        }
        return made;
    }

    /** The made way to the fortress at {@code target}, or, with none planned from here, the explore on toward it. */
    private Optional<PortalRunCampaign.Task> madeWayToFortress(NativePlayerBody body, BlockPos feet, BlockPos target) {
        return campaign.buildRoute(body, target, pos -> pos.getSquaredDistance(target) <= 5 * 5, false, "Make a way to the fortress")
                .or(() -> {
                    // No way planned from here: explore on toward it.
                    int dx = target.getX() - feet.getX(), dz = target.getZ() - feet.getZ();
                    Direction toward = Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST) : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
                    if (heading != toward) {
                        heading = toward;
                        exploreFrom = null;
                    }
                    return explore(body, FORTRESS_SEARCH);
                });
    }

    /**
     * F-25c6n: a cell to walk to beside the fortress's brick it saw: one of the nether bricks it has seen (its knowledge,
     * which keeps only blocks a sight line reached) within 8 of that brick, with the two cells above it seen open from its
     * eyes ({@link #seenOpen}), the nearest to the player. Null if none; the made way is then the way there. None is looked for
     * over ground that is not loaded (F-25c4eo2): the way is made toward it, and the cell picked once it is in view.
     */
    private BlockPos fortressStand(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        return campaign.knowledge().nearest(world, WorldKnowledge.Kind.NETHER_BRICK, feet,
                        b -> b.getSquaredDistance(fortress) <= 8 * 8 && looksOver(player, b.up()) && seenOpen(player, b.up()) && seenOpen(player, b.up(2)))
                .map(BlockPos::up).orElse(null);
    }

    /**
     * F-25c6n: whether the player sees {@code cell} open from its eyes: a sight line to the cell's middle meets nothing that
     * collides. The cell is then known open by its own look, not read from the world unseen.
     */
    private static boolean seenOpen(ServerPlayerEntity player, BlockPos cell) {
        return metToward(player, cell) == null;
    }

    /** Whether all the ground to {@code cell} is loaded, so that it can look there at all, whatever it then meets (F-25c4eo2). */
    private static boolean looksOver(ServerPlayerEntity player, BlockPos cell) {
        return dev.kindred.core.route.Sight.loadedAlong(new WorldKnowledge.WorldSight(player.getServerWorld(), player), player.getX(), player.getZ(), cell.getX() + 0.5, cell.getZ() + 0.5);
    }

    /** The places too far off to look at that it has said it goes toward (F-25c4eo2). */
    private final Set<BlockPos> tooFarSaid = new HashSet<>();

    private void sayTooFar(ServerPlayerEntity player, String what, BlockPos at) {
        if (tooFarSaid.size() > 256) tooFarSaid.clear();
        if (tooFarSaid.add(at.toImmutable())) KindredMod.LOGGER.info("F-25c4eo2: {} goes toward the {} at {}, {} off, without a look at it: the ground between is not loaded",
                player.getName().getString(), what, at.toShortString(), Math.round(Math.sqrt(player.getBlockPos().getSquaredDistance(at))));
    }

    /** The bricks along or onto the fortress too far off to look at that it has said it passes over (F-25c4eo2). */
    private final Set<BlockPos> farBricksSaid = new HashSet<>();

    private void sayFarBrick(ServerPlayerEntity player, BlockPos at) {
        if (farBricksSaid.size() > 256) farBricksSaid.clear();
        if (farBricksSaid.add(at.toImmutable())) KindredMod.LOGGER.info("F-25c4eo2: {} passes over the brick at {}, {} off, for now: the ground between is not loaded",
                player.getName().getString(), at.toShortString(), Math.round(Math.sqrt(player.getBlockPos().getSquaredDistance(at))));
    }

    /** The block its sight line to {@code cell}'s middle meets, or null where it sees the cell open. */
    private static BlockPos metToward(ServerPlayerEntity player, BlockPos cell) {
        var eye = player.getEyePos();
        var to = net.minecraft.util.math.Vec3d.ofCenter(cell);
        var hit = player.getServerWorld().raycast(new net.minecraft.world.RaycastContext(eye, to,
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? null : hit.getBlockPos();
    }

    /** How many remembered blocks one search looks over before it gives up for this plan (F-25c6n2). */
    static final int SEEN_OPEN_TRIES = 8;

    /**
     * F-25c6n2: the block {@code query} picks (best or nearest, as its caller asks) among those not set aside, whose
     * {@code cells} cells above it it sees open ({@link #seenOpen}); one it does not see open over is set aside and the
     * query asked again, at most {@value #SEEN_OPEN_TRIES} times, so at most {@value #SEEN_OPEN_TRIES} x {@code cells}
     * sight lines a search. Room over a block it has not seen is not room to it: the walk there learns by trying.
     */
    private Optional<BlockPos> seenOpenOver(ServerPlayerEntity player,
            java.util.function.Function<java.util.function.Predicate<BlockPos>, Optional<BlockPos>> query, int cells, String toward) {
        return seenOpenOver(player, query, cells, (b, covered) -> { }, toward);
    }

    /**
     * The same, {@code refused} told each block it refused, and whether it saw a solid block over it itself (F-25c6n8). A block with
     * ground between that is not loaded it cannot look over, and that is no answer (F-25c4eo2): with {@code toward}, what it is
     * called, it is the one to go toward, unlooked at; without, it is passed over for now and not refused.
     */
    private Optional<BlockPos> seenOpenOver(ServerPlayerEntity player,
            java.util.function.Function<java.util.function.Predicate<BlockPos>, Optional<BlockPos>> query, int cells,
            java.util.function.BiConsumer<BlockPos, Boolean> refused, String toward) {
        Set<BlockPos> shut = new HashSet<>();
        for (int i = 0; i < SEEN_OPEN_TRIES; i++) {
            Optional<BlockPos> found = query.apply(b -> !shut.contains(b));
            if (found.isEmpty()) return found;
            BlockPos b = found.get();
            if (!looksOver(player, b.up())) {
                if (toward != null) {
                    sayTooFar(player, toward, b);
                    return found;
                }
                sayFarBrick(player, b);
                shut.add(b.toImmutable());
                continue;
            }
            boolean open = true, covered = false;
            for (int up = 1; up <= cells && open; up++) {
                BlockPos met = metToward(player, b.up(up));
                open = met == null;
                covered = b.up(up).equals(met);
            }
            if (open) return found;
            refused.accept(b.toImmutable(), covered);
            shut.add(b.toImmutable());
        }
        return Optional.empty();
    }

    /**
     * Onward across the Nether along one heading, as players do to find a fortress: to standing ground a couple of
     * dozen blocks on along it, a little up or down as the ground goes. Where a walk on fails it makes a way, digging,
     * bridging or pillaring by cost, and only then cuts straight through the netherrack. It keeps above the lava sea.
     * The heading turns only once it has stopped gaining ground for a while, never back and forth.
     */
    private Optional<PortalRunCampaign.Task> explore(NativePlayerBody body, String what) {
        Optional<PortalRunCampaign.Task> down = downFromLava(body.entity());
        if (down.isPresent()) return down;
        coverLeftOut.clear();
        coverBoxedIn = false;
        var way = explore(body, what, 0, java.util.EnumSet.noneOf(Direction.class));
        if (coverBoxedIn) coverage.boxedIn();
        else coverLeftOut.forEach(KindredMod.LOGGER::info);
        if (FORTRESS_SEARCH.equals(what)) way.ifPresent(searchWalks::given);
        return way;
    }

    /** {@code tried}: the headings this pass has given up on, and the way straight back from the first. */
    private Optional<PortalRunCampaign.Task> explore(NativePlayerBody body, String what, int turns, Set<Direction> tried) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // Only while it knows of no fortress: with one known and no way planned to it, this explore is on toward it.
        boolean covering = nether(player) && fortress == null && FORTRESS_SEARCH.equals(what);
        if (covering && turns == 0) {
            if (coverPassAt >= 0 && campaign.lastTick() - coverPassAt > COVER_GAP) coverBrokenOff = true;
            coverPassAt = campaign.lastTick();
            coverage.pass(coverPassAt);
        }
        if (heading == null || exploreFrom == null) {
            if (heading == null) {
                heading = covering ? coverHeading(player, Set.of(), null) : openest(player, Set.of());
                if (covering) coverTake(feet);
            }
            exploreFrom = feet;
            exploreBest = 0;
            // The way before was given up and this one not yet moved along: its clock runs on (F-25c6v).
            if (!covering || !turned.pending()) exploreSince = campaign.lastTick();
        }
        long now = campaign.lastTick();
        explored.add(net.minecraft.util.math.ChunkPos.toLong(feet.getX() >> 4, feet.getZ() >> 4));
        if (turns == 0 && editOnlyPasses > 0) editOnlyPasses--;
        double gained = along(exploreFrom, feet);
        if (gained > exploreBest + 1) {
            exploreBest = gained;
            coverBrokenOff = false;
            // After a turn on the fortress search, only once it has moved along the new way (F-25c6v): a turn is not headway.
            if (!covering || turned.headway(gained)) {
                exploreSince = now;
                stallPasses = 0;
                if (covering && turned.pending()) {
                    turned.settled();
                    makePasses = 0;
                }
            }
        } else if (turns == 0 && ++stallPasses > STALL_PASSES && now - exploreSince > EXPLORE_PATIENCE) {
            // The clock itself ran out: that way is given up, and the clock starts over for the next.
            Direction was = heading;
            if (covering) {
                turned.giveUp(heading.getId(), feet.getX(), feet.getZ());
                turned.settled();
                coverEnded(player, "no headway");
            }
            heading = covering ? coverHeading(player, Set.of(heading), heading.getOpposite()) : openest(player, Set.of(heading, heading.getOpposite()));
            if (covering) {
                coverTake(feet);
                saidTurn(player, was, "no headway");
            }
            exploreFrom = feet;
            exploreBest = 0;
            exploreSince = now;
            stallPasses = 0;
            makePasses = 0;
        }
        // Its heading's quarter holds no frontier while another open heading's does (F-25c6v): that way is seen out; on.
        // Not while the nearest frontier lies ahead (F-25c6v1): this is the way to it, and the cap stops the walk where it
        // stands square to the side. Nor to a way given up near here: it looked open and could not be walked, the pass fell
        // back to this heading, and the next turned again (3,459 times at one cell).
        if (covering && turns == 0 && frontierToward(feet, heading) == 0
                && !coverage.nearestAhead(feet.getX(), feet.getZ(), heading.getOffsetX(), heading.getOffsetZ())) {
            var skip = java.util.EnumSet.of(heading);
            for (Direction side : Direction.Type.HORIZONTAL) if (turned.barred(side.getId(), feet.getX(), feet.getZ())) skip.add(side);
            Direction next = skip.size() == 4 ? heading : coverHeading(player, skip, heading.getOpposite());
            if (next != null && !skip.contains(next) && frontierToward(feet, next) > 0) {
                KindredMod.LOGGER.info("{} its way {} seen out from {}: takes {}; {} (F-25c6v)", player.getName().getString(), heading.asString(),
                        feet.toShortString(), next.asString(), unseenText(feet));
                coverage.turnsToward(feet.getX(), feet.getZ(), next.getOffsetX(), next.getOffsetZ());
                coverEnded(player, "seen out");
                heading = next;
                coverTake(feet);
                exploreFrom = feet;
                exploreBest = 0;
                turned.turned();
            }
        }
        // Its heading now out over the lava sea it sees, while a heading over ground is open (F-25c6n5b, its second part):
        // the way it would make out over the sea is not made, the heading over ground taken instead. On the fixture's west
        // ground, its later turns brought it back east to the cliff and it bridged out over the sea. Seen once a stand.
        if (turns == 0 && nether(player) && seaAhead(player)) {
            // Never into a heading it has turned away from over the sea here: on its own bridge out over the sea the
            // bridge behind it is ground it sees, and it turned back along it and out again (the Seabound control). The
            // memory goes once it stands 24 blocks from where it last turned.
            if (seaTurnedAt != null && !feet.isWithinDistance(seaTurnedAt, 24)) seaTurnedFrom.clear();
            var skip = java.util.EnumSet.of(heading);
            skip.addAll(seaTurnedFrom);
            Direction other = openest(player, skip);
            // Only to a heading over ground it sees: unseen is unknown, not ground. From its platform's corner the lines
            // toward one side met its own rim, too few sea columns, and it turned there and back, never leaving it
            // (the Seabound control, 20 of 20, on the first form of this part).
            if (!skip.contains(other) && seaSeen(player, other) < SEA_WIDE && groundSeen(player, other) >= SEA_WIDE) {
                seaTurnedFrom.add(heading);
                seaTurnedAt = feet;
                KindredMod.LOGGER.info("{} keeps off the lava sea: its way {} over {} columns of open lava (seen) from {}; takes {} (F-25c6n5b)",
                        player.getName().getString(), heading.asString(), seaAheadCount, feet.toShortString(), other.asString());
                heading = other;
                exploreFrom = feet;
                exploreBest = 0;
                if (covering) {
                    turned.turned();
                    coverage.leave(false);
                    coverTake(feet);
                } else {
                    exploreSince = now;
                    stallPasses = 0;
                    makePasses = 0;
                }
                seaAheadAt = Long.MIN_VALUE;
            }
        }
        // A walk to a stand that got nowhere (a partial route that ended where it began) counts as a failed one.
        if (lastWalkFrom != null && turns == 0) {
            if (along(lastWalkFrom, feet) < 2) startMaking(feet);
            lastWalkFrom = null;
        }
        // Above the lava sea, unless a fortress it is after stands lower (bricks reach down to the lava's level).
        int seaFloor = !nether(player) ? Integer.MIN_VALUE : fortress != null ? Math.min(NETHER_FLOOR, fortress.getY() - 2) : NETHER_FLOOR;
        // Looking for blazes at the fortress, not down off its level (F-25c6n10): three of four players far below its deck in
        // e40c12r went there by this explore. Resting after a try to get back up, as before.
        Integer deck = BLAZES.equals(what) && nether(player) && !deckReturn.resting(now) ? deckLevel(feet) : null;
        int kept = deck == null || feet.getY() < deck - DeckReturn.BELOW ? Integer.MIN_VALUE : deck - DeckReturn.BELOW;
        int floor = Math.max(seaFloor, kept);
        // Down by the lava sea: up first, by the cheapest way there is.
        // Routes are planned on the first heading of a pass only: each plan is some milliseconds of the server's tick.
        if (feet.getY() < floor && turns == 0) {
            BlockPos up = feet.offset(heading, 12).withY(floor + 8);
            Optional<PortalRunCampaign.Task> climb = campaign.buildRoute(body, up, pos -> pos.getY() >= floor, false,
                    "Climb above the lava sea for " + what);
            if (climb.isPresent()) return climb;
        }
        // A walk that failed on this heading (the Nether's cliffs, ledges and lava): make a way on, else cut straight
        // on through the netherrack, as players tunnel, until it has made a dozen blocks' headway; then walk again.
        if (makePasses > 0) {
            if (makeFrom == null) makeFrom = feet;
            if (along(makeFrom, feet) >= 12) makePasses = 0;
            else {
                if (turns == 0) makePasses--;
                Optional<PortalRunCampaign.Task> made = turns > 0 ? Optional.empty() : makeWay(body, floor, what);
                if (made.isPresent()) return made;
                Optional<PortalRunCampaign.Task> cut = campaign.tunnelStraight(body, heading, floor, "Cut through " + heading.asString() + " for " + what);
                if (cut.isPresent()) return cut;
            }
        }
        var navigator = new NativeNavigator(world);
        // Seen out this way (F-25c6v): no farther on than where the nearest frontier stands square to the side, so the
        // next pass turns there rather than walking on into ground it has seen.
        int cap = covering ? coverCap(feet) : Integer.MAX_VALUE;
        int[] aheads = cap >= 24 ? new int[] {24, 16, 10} : java.util.stream.IntStream.of(Math.max(1, cap), Math.min(10, Math.max(1, cap))).distinct().toArray();
        for (int ahead : aheads) {
            BlockPos column = feet.offset(heading, ahead);
            if (!world.isChunkLoaded(column)) continue;
            for (int dy = 0; dy <= 6; dy++) {
                for (int sign : dy == 0 ? new int[] {1} : new int[] {1, -1}) {
                    BlockPos stand = column.up(dy * sign);
                    if (!navigator.standable(stand) || navigator.hazard(stand.down()) || campaign.blocked(stand) || campaign.unreachable(stand)) continue;
                    if (stand.getY() < kept) {
                        if (now - levelKeptSaid >= 20) {
                            levelKeptSaid = now;
                            KindredMod.LOGGER.info("{} keeps to the fortress's level: no walk down to {} for blazes, the deck at {} (F-25c6n10)",
                                    player.getName().getString(), stand.toShortString(), deck);
                        }
                        continue;
                    }
                    lastWalkFrom = feet;
                    return Optional.of(PortalRunCampaign.goWary(stand, 2, true, "Explore " + heading.asString() + " for " + what, wanted()));
                }
            }
        }
        Optional<PortalRunCampaign.Task> cut = campaign.tunnelStraight(body, heading, floor, "Cut through " + heading.asString() + " for " + what);
        if (cut.isPresent()) return cut;
        // Nothing to stand on ahead and no tunnel on (a ledge over a cavern or a lava lake): the way a player would make.
        if (turns == 0) {
            Optional<PortalRunCampaign.Task> made = makeWay(body, floor, what);
            if (made.isPresent()) {
                startMaking(feet);
                return made;
            }
        }
        // No way on along this heading at all, not even through the rock: another heading from here. With none on any,
        // a moment to look round, never nothing: the campaign's last resort is a jump down, and in the Nether that
        // led toward the lava sea (staged End run 7).
        if (turns == 0) tried.add(heading.getOpposite());
        tried.add(heading);
        exploreFrom = null;
        if (covering) {
            turned.giveUp(heading.getId(), feet.getX(), feet.getZ());
            turned.turned();
            coverEnded(player, "no way on");
        } else makePasses = 0;
        if (tried.size() < 4) {
            Direction was = heading;
            heading = covering ? coverHeading(player, tried, null) : openest(player, tried);
            if (covering) {
                coverTake(feet);
                saidTurn(player, was, "no way on");
            }
            return explore(body, what, turns + 1, tried);
        }
        coverBoxedIn = covering;
        // In the portal it came by, lava along it (F-25c6n26): none of the headings has a way on till it has a step over that.
        Optional<PortalRunCampaign.Task> over = overLava(body, player.getBlockPos(), "Out of the portal");
        if (over.isPresent()) return over;
        return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), "Look round for a way on"));
    }

    /** Twelve blocks or more on along the heading, by the cheapest way with digging, bridging and pillaring. */
    private Optional<PortalRunCampaign.Task> makeWay(NativePlayerBody body, int floor, String what) {
        BlockPos from = body.entity().getBlockPos();
        Direction way = heading;
        BlockPos ahead = from.offset(heading, 24);
        if (ahead.getY() < floor) ahead = ahead.withY(floor);
        return campaign.buildRoute(body, ahead,
                pos -> (pos.getX() - from.getX()) * way.getOffsetX() + (pos.getZ() - from.getZ()) * way.getOffsetZ() >= 12 && pos.getY() >= floor - 2,
                editOnlyPasses > 0, "Make a way " + heading.asString() + " for " + what);
    }

    /** How far a look along a heading reaches, at eye level and a little below: open ground a player would make for. */
    private static final double OPEN_SIGHT = 64;

    /**
     * The heading with the longest open view from here, as a player heads for open caverns rather than into rock:
     * any but those in {@code skip} (given up on, or straight back), and seldom toward ground it has already explored.
     * Ties go to the player's own side, so two players spread out.
     */
    private Direction openest(ServerPlayerEntity player, Set<Direction> skip) {
        var world = player.getServerWorld();
        var eye = player.getEyePos();
        Direction own = Direction.fromHorizontal(Math.floorMod((int) player.getUuid().getMostSignificantBits(), 4));
        Direction best = null;
        double bestReach = -1;
        // Over the lava sea last (F-25c6n5b): its view's rays pass through lava, so over the sea the view is longest, and
        // each of e40c10's three Nether lava deaths fell from its own way made out over it. A heading over open lava it
        // sees is taken only when no heading over ground is open; the best of the others otherwise.
        java.util.Map<Direction, Integer> sea = new java.util.EnumMap<>(Direction.class);
        if (nether(player)) {
            for (Direction side : Direction.Type.HORIZONTAL) if (!skip.contains(side)) sea.put(side, seaSeen(player, side));
        }
        boolean land = sea.values().stream().anyMatch(n -> n < SEA_WIDE);
        Direction seaBest = null;
        for (Direction side : Direction.Type.HORIZONTAL) {
            if (skip.contains(side)) continue;
            double reach = 0;
            for (double drop : new double[] {0, 12}) {
                double pitch = Math.toRadians(drop);
                var end = eye.add(side.getOffsetX() * Math.cos(pitch) * OPEN_SIGHT, -Math.sin(pitch) * OPEN_SIGHT, side.getOffsetZ() * Math.cos(pitch) * OPEN_SIGHT);
                var hit = world.raycast(new net.minecraft.world.RaycastContext(eye, end, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                        net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
                reach += hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? OPEN_SIGHT : hit.getPos().distanceTo(eye);
            }
            // Back over ground it has already explored counts for little: staged run 8 turned round and walked two
            // hundred blocks back along its own tunnel.
            BlockPos ahead = player.getBlockPos().offset(side, 32);
            if (explored.contains(net.minecraft.util.math.ChunkPos.toLong(ahead.getX() >> 4, ahead.getZ() >> 4))) reach *= 0.25;
            if (land && sea.getOrDefault(side, 0) >= SEA_WIDE) {
                if (seaBest == null || reach > bestReach + 1) seaBest = side;
                continue;
            }
            if (best == null || reach > bestReach + 1 || Math.abs(reach - bestReach) <= 1 && side == own) {
                bestReach = reach;
                best = side;
            }
        }
        long now = campaign.lastTick();
        if (!sea.isEmpty() && now - seaToldAt >= 20) {
            if (land && seaBest != null) {
                seaToldAt = now;
                KindredMod.LOGGER.info("{} keeps off the lava sea: heading {} over {} columns of open lava (seen), takes {} (F-25c6n5b)",
                        player.getName().getString(), seaBest.asString(), sea.get(seaBest), best == null ? own.asString() : best.asString());
            } else if (!land) {
                seaToldAt = now;
                KindredMod.LOGGER.info("{} every heading over the lava sea ({}); makes its way over it (F-25c6n5b)", player.getName().getString(), sea);
            }
        }
        return best != null ? best : own;
    }

    /** F-25c6n5b: lava more than this far below its feet, seen, is the sea's; nearer is a shore. */
    static final int SEA_DROP_MIN = 6;
    /** F-25c6n5b: how far below its feet it looks for the sea. */
    static final int SEA_DROP = 24;
    /** F-25c6n5b: columns of seen open lava along a heading's 24 that make it a heading over the sea. */
    static final int SEA_WIDE = 6;
    private long seaToldAt = Long.MIN_VALUE / 2;
    /** F-25c6n5b: where and along which heading the sea ahead was last judged, and what it saw: one look a stand. */
    private long seaAheadAt = Long.MIN_VALUE;
    private Direction seaAheadHeading;
    private int seaAheadCount;
    /** F-25c6n5b: the headings it has turned away from over the sea, and where it last did; forgotten 24 blocks on. */
    private final java.util.EnumSet<Direction> seaTurnedFrom = java.util.EnumSet.noneOf(Direction.class);
    private BlockPos seaTurnedAt;

    /** Its heading out over the lava sea it sees from where it stands ({@link #seaSeen}), judged once a stand and heading. */
    private boolean seaAhead(ServerPlayerEntity player) {
        long at = player.getBlockPos().asLong();
        if (at != seaAheadAt || heading != seaAheadHeading) {
            seaAheadAt = at;
            seaAheadHeading = heading;
            seaAheadCount = seaSeen(player, heading);
        }
        return seaAheadCount >= SEA_WIDE;
    }

    /**
     * Columns toward {@code side}, out to 32, where, from its eye, it sees lava more than {@link #SEA_DROP_MIN} and at most
     * {@link #SEA_DROP} below its feet with nothing solid on the way (F-25c6n5b). A sight line that meets rock first
     * counts nothing: unseen is unknown, not ground and not sea.
     */
    private int seaSeen(ServerPlayerEntity player, Direction side) {
        return seen(player, side)[0];
    }

    /**
     * Columns toward {@code side}'s next 24 whose own top it sees, from one up to {@link #SEA_DROP_MIN} below its feet, a
     * line to the column's top meeting that top, and a cell beside it the same (F-25c6n5b): ground two wide it sees. Rock above its feet, liquid,
     * and lines that meet another block or nothing, count nothing.
     */
    private int groundSeen(ServerPlayerEntity player, Direction side) {
        return seen(player, side)[1];
    }

    /** The top it sees of {@code column}'s ground, 1 to {@link #SEA_DROP_MIN} below its feet, by a line to it; else null. */
    private static BlockPos groundTop(ServerPlayerEntity player, BlockPos column, BlockPos feet) {
        var world = player.getServerWorld();
        var eye = player.getEyePos();
        var top = new net.minecraft.util.math.Vec3d(column.getX() + 0.5, feet.getY() + 0.05, column.getZ() + 0.5);
        var floor = world.raycast(new net.minecraft.world.RaycastContext(eye, top.add(top.subtract(eye).normalize().multiply(0.5)),
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.ANY, player));
        if (floor.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK || floor.getSide() != net.minecraft.util.math.Direction.UP) return null;
        BlockPos on = floor.getBlockPos();
        int drop = feet.getY() - on.getY();
        return drop >= 1 && drop <= SEA_DROP_MIN && world.getFluidState(on).isEmpty()
                && Math.abs(on.getX() - column.getX()) + Math.abs(on.getZ() - column.getZ()) <= 1 ? on : null;
    }

    /** {@link #seaSeen} and {@link #groundSeen} from the same sight lines: {sea columns, ground columns}. */
    private int[] seen(ServerPlayerEntity player, Direction side) {
        var world = player.getServerWorld();
        var eye = player.getEyePos();
        BlockPos feet = player.getBlockPos();
        java.util.Set<Long> columns = new java.util.HashSet<>(), ground = new java.util.HashSet<>();
        // One sight line a column, down past the shore's depth toward it and on (three times as far): from back on a ledge
        // the nearer lines meet its own rim, and the sea is seen where the lines clear it, as a player sees it.
        for (int ahead = 2; ahead <= 24; ahead++) {
            BlockPos column = feet.offset(side, ahead);
            var toward = new net.minecraft.util.math.Vec3d(column.getX() + 0.5, feet.getY() - SEA_DROP_MIN - 1, column.getZ() + 0.5);
            var end = eye.add(toward.subtract(eye).multiply(3));
            var hit = world.raycast(new net.minecraft.world.RaycastContext(eye, end, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.ANY, player));
            if (hit.getType() != net.minecraft.util.hit.HitResult.Type.BLOCK) continue;
            BlockPos at = hit.getBlockPos();
            int below = feet.getY() - at.getY();
            int out = Math.abs((at.getX() - feet.getX()) * side.getOffsetX() + (at.getZ() - feet.getZ()) * side.getOffsetZ());
            if (below > SEA_DROP_MIN && below <= SEA_DROP && out <= 32 && world.getFluidState(at).isIn(net.minecraft.registry.tag.FluidTags.LAVA)) {
                columns.add(net.minecraft.util.math.ChunkPos.toLong(at.getX(), at.getZ()));
            }
            // Ground: a line to the column's own top at its feet's level, as a player looks along the ground, and one to a cell
            // beside it, either side: ground two wide. A way one wide (its own bridge behind it, out over the sea) is no
            // ground to turn onto: on it, the Seabound control turned back along its bridge and out again.
            BlockPos on = groundTop(player, column, feet);
            if (on != null && (groundTop(player, column.offset(side.rotateYClockwise()), feet) != null
                    || groundTop(player, column.offset(side.rotateYCounterclockwise()), feet) != null)) {
                ground.add(net.minecraft.util.math.ChunkPos.toLong(on.getX(), on.getZ()));
            }
        }
        return new int[] {columns.size(), ground.size()};
    }

    private static long cell(BlockPos pos) {
        return BlockPos.asLong(pos.getX() >> 3, pos.getY() >> 3, pos.getZ() >> 3);
    }

    /** One eye up and watched; the second from well to the side of the first flight. */
    private Optional<PortalRunCampaign.Task> throwEye(NativePlayerBody body) {
        var player = body.entity();
        if (!overworld(player)) return Optional.empty();
        if (flights.size() == 1) {
            var first = flights.getFirst();
            if (asideFor == null) {
                double[] spot = EyeFlights.secondThrow(first, SIDE_THROW);
                asideFor = BlockPos.ofFloored(spot[0], player.getY(), spot[1]);
            }
            if (first.offLine(player.getX(), player.getZ()) < SIDE_THROW * 0.6) return walkToward(body, asideFor.getX(), asideFor.getZ(), "Walk to the side for a second throw");
        }
        int slot = PortalRunCampaign.hotbarSlot(body, Items.ENDER_EYE);
        if (slot < 0) {
            int anywhere = PortalRunCampaign.slotOf(body, Items.ENDER_EYE);
            return anywhere < 0 ? Optional.empty() : Optional.of(campaign.swapToHotbar(body, anywhere, "Ready an eye of ender"));
        }
        float yaw = flights.isEmpty() ? player.getYaw() : (float) flights.getLast().yaw();
        return Optional.of(new PortalRunCampaign.Task("native_throw_eye",
                Map.of("slot", String.valueOf(slot), "yaw", String.format(Locale.ROOT, "%.1f", yaw)), "Throw an eye of ender"));
    }

    /** A thrown eye's flight, as the throw reported it; two flights far enough apart give the crossing. */
    void eyeFlown(Map<String, String> result) {
        try {
            // Thrown close by, an eye flies straight to the stronghold's spot and no further: its stopping place is it,
            // even when that is right where it was thrown from.
            double flown = result.containsKey("dx") ? Math.hypot(Double.parseDouble(result.get("dx")), Double.parseDouble(result.get("dz"))) : 0;
            if (arrived && estimate != null && flown < 11.5 && result.containsKey("toX")) {
                estimate = new double[] {Double.parseDouble(result.get("toX")), Double.parseDouble(result.get("toZ"))};
                digCorner = 0;
                pinned = true;
                memoryRevision++;
                KindredMod.LOGGER.info("Stronghold pinned at {} {} by an eye thrown close by", Math.round(estimate[0]), Math.round(estimate[1]));
                return;
            }
            if (!result.containsKey("dx")) return; // Not seen to fly any way: nothing learnt.
            var flight = new EyeFlights.Flight(Double.parseDouble(result.get("fromX")), Double.parseDouble(result.get("fromZ")),
                    Double.parseDouble(result.get("dx")), Double.parseDouble(result.get("dz")));
            flights.add(flight);
            if (flights.size() > 4) flights.removeFirst();
            memoryRevision++;
            KindredMod.LOGGER.info("Eye of ender flew {} from {} {}", Math.round(flight.yaw()), Math.round(flight.x()), Math.round(flight.z()));
            for (int i = flights.size() - 2; i >= 0 && estimate == null; i--) {
                var crossing = EyeFlights.crossing(flights.get(i), flight);
                if (crossing.isPresent()) {
                    estimate = crossing.get();
                    digCorner = 0;
                    KindredMod.LOGGER.info("Stronghold estimated near {} {}", Math.round(estimate[0]), Math.round(estimate[1]));
                }
            }
        } catch (RuntimeException unreadable) {
            KindredMod.LOGGER.debug("Unreadable eye flight {}", result);
        }
    }

    private Optional<PortalRunCampaign.Task> travel(NativePlayerBody body) {
        var player = body.entity();
        if (estimate == null) return Optional.empty();
        double distance = Math.hypot(estimate[0] - player.getX(), estimate[1] - player.getZ());
        // Its headway, its walk legs, its made way and its crossing by boat alike, is the estimate getting nearer across the
        // ground (F-25c6k3, slice e); the leg end it makes for is kept, to be set aside on a spell.
        headway = new Headway(TRAVEL_TO_STRONGHOLD, travelTarget(player), distance, null);
        travelEnd = null;
        travelling = true;
        try {
            // Rounded, so the progress line changes every fifty blocks rather than every step.
            long about = Math.max(50, Math.round(distance / 50) * 50);
            return walkToward(body, estimate[0], estimate[1], "Head for the stronghold, about " + about + " blocks off");
        } finally {
            travelling = false;
        }
    }

    /** Within {@link #travel}: the leg end {@link #walkToward} picks is the travel's own (F-25c6k3, slice e). */
    private boolean travelling;

    /** The travel's target for its clock and its line (F-25c6k3, slice e): the estimate's column at sea level. */
    private BlockPos travelTarget(ServerPlayerEntity player) {
        return BlockPos.ofFloored(estimate[0], player.getServerWorld().getSeaLevel(), estimate[1]);
    }

    /** The column it digs down at (F-25c6k3, slice e): the estimate's corner dug at now, {@link #DIG_FLOOR} deep. */
    private BlockPos digColumn() {
        int[] corner = DIG_CORNERS[digCorner];
        return BlockPos.ofFloored(estimate[0] + corner[0], DIG_FLOOR, estimate[1] + corner[1]);
    }

    /**
     * The dig's target for its clock and its line (F-25c6k3, slice e): the estimate's column at {@link #DIG_FLOOR}, the
     * same whichever corner it digs at, so a spot set aside neither starts a fresh clock nor counts as headway.
     */
    private BlockPos digTarget() {
        return BlockPos.ofFloored(estimate[0], DIG_FLOOR, estimate[1]);
    }

    /** How far its feet are from the dig's target (F-25c6k3, slice e): across to the estimate, and down to the floor. */
    private double digOff(ServerPlayerEntity player) {
        double across = Math.hypot(estimate[0] - player.getX(), estimate[1] - player.getZ());
        return Math.hypot(across, Math.max(0, player.getY() - DIG_FLOOR));
    }

    /**
     * A walk toward a far point, at ground level where it ends: straight on as far as {@link #LEG} blocks, else a
     * shorter way, else off to one side or the other, skipping ends that a walk has already failed to reach (a cliff,
     * a ravine, a mountain in the way), as a player picks another line. With every line refused, it makes a way on:
     * up the cliff, over the ravine or through the hill, whichever costs least.
     */
    private Optional<PortalRunCampaign.Task> walkToward(NativePlayerBody body, double x, double z, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        double dx = x - player.getX(), dz = z - player.getZ(), distance = Math.hypot(dx, dz);
        if (distance < 2) return Optional.empty();
        Optional<PortalRunCampaign.Task> byBoat = byBoat(body, x, z, label);
        if (byBoat.isPresent()) return byBoat;
        double ux = dx / distance, uz = dz / distance;
        // A leg's end on ground it can see from where it stands; one out of its sight at its own height, for the route to
        // find the way (F-35m). One sight line a candidate, fifteen at most.
        var looks = WorldKnowledge.looks(player, 15);
        for (double leg : new double[] {LEG, 48, 24}) {
            double step = Math.min(distance, leg);
            for (double side : new double[] {0, 20, -20, 40, -40}) {
                int tx = (int) Math.floor(player.getX() + ux * step - uz * side), tz = (int) Math.floor(player.getZ() + uz * step + ux * side);
                BlockPos column = new BlockPos(tx, player.getBlockY(), tz);
                if (!world.isChunkLoaded(column)) continue;
                BlockPos end = looks.ground(tx, tz).map(BlockPos::up).orElse(column);
                if (campaign.blocked(end) || campaign.unreachable(end)) continue;
                if (travelling) travelEnd = end.toImmutable();
                return Optional.of(PortalRunCampaign.goWary(end, 4, true, label, wanted()));
            }
            if (step >= distance) break;
        }
        double px = player.getX(), pz = player.getZ(), want = Math.min(12, distance - 2);
        BlockPos ahead = BlockPos.ofFloored(px + ux * Math.min(distance, 24), player.getY(), pz + uz * Math.min(distance, 24));
        if (travelling) travelEnd = ahead.toImmutable();
        return campaign.buildRoute(body, ahead, pos -> (pos.getX() + 0.5 - px) * ux + (pos.getZ() + 0.5 - pz) * uz >= want, false,
                label + ": make a way");
    }

    // ------------------------------------------------------------------ water, by boat (F-10f)

    /** Where the boat is being rowed to, and what for; set when it takes to the water. */
    private double[] rowTarget;
    private String rowLabel = "";
    /** How the last row ended ("shore", "arrived", "far"), from its result. */
    private String lastRowEnd;
    /** Where the boat dropped when it was broken on landing, to be picked up again, and the tries at it. */
    private BlockPos boatDrop;
    private int boatPickups;

    /** A row has ended: how, from its result. */
    void rowed(Map<String, String> result) {
        lastRowEnd = result.get("ended");
    }

    /** A boat step has ended: on landing, where the broken boat's item lies. */
    void boatStep(String mode, Map<String, String> result) {
        if ("launch".equals(mode) || "board".equals(mode)) lastRowEnd = null;
        if (!"land".equals(mode)) return;
        rowTarget = null;
        lastRowEnd = null;
        try {
            boatDrop = result.containsKey("dropX") ? new BlockPos(Integer.parseInt(result.get("dropX")), Integer.parseInt(result.get("dropY")),
                    Integer.parseInt(result.get("dropZ"))) : null;
            boatPickups = 0;
        } catch (NumberFormatException unreadable) {
            boatDrop = null;
        }
    }

    /**
     * Afloat: row on toward where it was going; at a shore (land under the bow, or aground), or with nowhere left to
     * row to, out of the boat, which is broken to take it back. Nothing on land is done from a boat.
     */
    Optional<PortalRunCampaign.Task> afloat(NativePlayerBody body) {
        var player = body.entity();
        // Rowing is the travel's or the dig's own work (F-25c6k3, slice e): its headway as on land.
        if (estimate != null && stage == StrongholdRunPlanner.Stage.TRAVEL) {
            headway = new Headway(TRAVEL_TO_STRONGHOLD, travelTarget(player), Math.hypot(estimate[0] - player.getX(), estimate[1] - player.getZ()), null);
        } else if (estimate != null && stage == StrongholdRunPlanner.Stage.DESCEND) {
            headway = new Headway(DIG_TO_STRONGHOLD, digTarget(), digOff(player), null);
        }
        // Over the stronghold's spot at sea: pin it with an eye from the boat, as on land.
        if (estimate != null && !pinned && Math.hypot(estimate[0] - player.getX(), estimate[1] - player.getZ()) < NEAR
                && player.getInventory().count(Items.ENDER_EYE) > 0) {
            arrived = true;
            Optional<PortalRunCampaign.Task> look = throwEye(body);
            if (look.isPresent()) {
                progress = "End: " + label(stage) + ": at the spot, at sea - " + look.get().label();
                return look;
            }
        }
        boolean ashore = "shore".equals(lastRowEnd);
        boolean there = rowTarget == null || Math.hypot(rowTarget[0] - player.getX(), rowTarget[1] - player.getZ()) < 8 || "arrived".equals(lastRowEnd);
        if (there && !ashore) {
            // Where it was going, but at sea (staged run 10 got out over the ocean stronghold and swam): on to the
            // nearest dry land it can reach by water, and out there.
            var dry = nearestLand(player, player.getBlockPos(), LAND_SIGHT)
                    .or(() -> Optional.ofNullable(lastDryLand)); // Else back to the last dry ground it stood on.
            KindredMod.LOGGER.info("{} is where it was rowing to, at sea at {}; land to make for: {}", player.getName().getString(),
                    player.getBlockPos().toShortString(), dry.map(BlockPos::toShortString).orElse("none in sight"));
            if (dry.isPresent() && dry.get().getSquaredDistance(player.getBlockPos()) > 3 * 3) {
                rowTarget = new double[] {dry.get().getX() + 0.5, dry.get().getZ() + 0.5};
                rowLabel = "To the nearest dry land";
                lastRowEnd = null;
                there = false;
            }
        }
        if (ashore || there) {
            progress = "End: " + label(stage) + ": " + (ashore ? "a shore" : "across") + " - Out of the boat and take it back";
            return Optional.of(new PortalRunCampaign.Task("native_boat", Map.of("mode", "land"), "Out of the boat and take it back"));
        }
        progress = "End: " + label(stage) + ": by boat - " + rowLabel;
        return Optional.of(new PortalRunCampaign.Task("native_row", Map.of("x", String.format(Locale.ROOT, "%.1f", rowTarget[0]),
                "z", String.format(Locale.ROOT, "%.1f", rowTarget[1]), "range", "6", "seconds", "20"), "Row: " + rowLabel));
    }

    /**
     * Over open water by boat, as players cross it: where most of the next thirty blocks toward the place are water,
     * a boat it carries goes onto the water within reach and it gets in, or it walks to the water's edge first. The
     * boat broken on landing is picked up again before going on. With no boat it swims, as before.
     */
    private Optional<PortalRunCampaign.Task> byBoat(NativePlayerBody body, double x, double z, String label) {
        var player = body.entity();
        var world = player.getServerWorld();
        if (!overworld(player) || player.hasVehicle()) return Optional.empty();
        if (boatDrop != null) {
            var drop = world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(boatDrop).expand(6),
                    item -> item.isAlive() && item.getStack().getItem() instanceof net.minecraft.item.BoatItem).stream().findFirst();
            if (drop.isPresent() && boatPickups++ < 4) {
                return Optional.of(PortalRunCampaign.go(drop.get().getBlockPos(), 0.6, true, "Pick up the boat"));
            }
            boatDrop = null;
        }
        double dx = x - player.getX(), dz = z - player.getZ(), distance = Math.hypot(dx, dz);
        if (distance < 24) return Optional.empty();
        double ux = dx / distance, uz = dz / distance;
        // An empty boat on the water close by (its own, left by a restart or a landing that went wrong): back into it.
        var empty = world.getEntitiesByClass(net.minecraft.entity.vehicle.BoatEntity.class, player.getBoundingBox().expand(8, 3, 8),
                boat -> boat.isAlive() && !boat.hasPassengers()).stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo));
        if (empty.isPresent()) {
            rowTarget = new double[] {x, z};
            rowLabel = label;
            lastRowEnd = null;
            if (player.canInteractWithEntity(empty.get(), 0)) {
                return Optional.of(new PortalRunCampaign.Task("native_boat", Map.of("mode", "board"), "Back into the boat"));
            }
            return Optional.of(PortalRunCampaign.go(empty.get().getBlockPos(), 1.5, true, "Swim to the boat"));
        }
        // The water along the way as it sees it from where it stands (F-35m): one look for the boat's whole decision.
        var looks = WorldKnowledge.looks(player, WATER_LOOKS);
        if (!waterAhead(world, looks, player, ux, uz)) return Optional.empty();
        int slot = -1;
        var inventory = player.getInventory();
        for (int s = 0; s < 36 && slot < 0; s++) if (inventory.getStack(s).getItem() instanceof net.minecraft.item.BoatItem) slot = s;
        if (slot < 0) return Optional.empty();
        if (slot >= 9) return Optional.of(campaign.swapToHotbar(body, slot, "Ready the boat"));
        // Under the surface a boat cannot be put on it (the look meets the water, not its top), and staged run 13 kept
        // trying while it sank: up to the surface first, then the boat.
        if (player.isSubmergedInWater()) {
            BlockPos up = player.getBlockPos();
            while (up.getY() < player.getBlockY() + 16 && world.getFluidState(up.up()).isIn(net.minecraft.registry.tag.FluidTags.WATER)) up = up.up();
            return Optional.of(PortalRunCampaign.go(up, 0.5, true, "Get out of the water: up to the surface to put the boat in"));
        }
        BlockPos spot = launchSpot(world, looks, player, ux, uz);
        if (spot == null) {
            BlockPos edge = firstWater(world, looks, player, ux, uz);
            if (edge == null) return Optional.empty();
            // At the edge already, with no room for a boat within reach (staged run 10 walked to the edge over and over):
            // a few blocks out into the water, where it is open all round, as a player wades out to put a boat in.
            if (edge.getSquaredDistance(player.getBlockPos()) <= 3 * 3) {
                BlockPos out = surfaceWater(world, looks, (int) Math.floor(edge.getX() + 0.5 + ux * 3), (int) Math.floor(edge.getZ() + 0.5 + uz * 3));
                if (out != null) return Optional.of(PortalRunCampaign.go(out, 0.8, true, "Wade out to put the boat in"));
            }
            return Optional.of(PortalRunCampaign.go(edge, 2.5, true, "To the water's edge for the boat"));
        }
        rowTarget = new double[] {x, z};
        rowLabel = label;
        lastRowEnd = null;
        return Optional.of(new PortalRunCampaign.Task("native_boat", Map.of("mode", "launch", "slot", String.valueOf(slot),
                "x", String.valueOf(spot.getX()), "y", String.valueOf(spot.getY()), "z", String.valueOf(spot.getZ())), "Into the boat to cross the water"));
    }

    /** Sight lines the boat's decision may cast at the water along the way: ten ahead, ten in reach, thirty to the edge, one out (F-35m). */
    private static final int WATER_LOOKS = 51;

    /** How far out over water it looks round for land. */
    private static final int LAND_SIGHT = 160;

    /**
     * The nearest land in sight from the water to dig down from, as a player looks round for a shore: the nearest
     * column, out to {@code radius} blocks over loaded ground, whose top is solid ground with no water or lava within
     * two blocks of it or under it (a rock or a ruin poking out of the sea will not do: staged run 13 got out onto
     * one and could dig nowhere). Ring by ring, each ring's tops from the heightmap only to aim its sight lines at
     * (F-35m): a top it cannot see is not land in sight.
     */
    static Optional<BlockPos> nearestLand(ServerPlayerEntity player, BlockPos from, int radius) {
        var world = player.getServerWorld();
        // Land it can see from where it is (F-35m): the ring's dry tops, nearest first, each kept only if a sight line from
        // its eyes reaches it; a top out of its sight is no shore to it. The sight lines are capped for the whole look round.
        var looks = WorldKnowledge.looks(player, LAND_LOOKS);
        for (int r = 3; r <= radius && looks.rays() < LAND_LOOKS; r += 3) {
            var ring = new java.util.ArrayList<BlockPos>();
            for (int dx = -r; dx <= r; dx += 3) for (int dz = -r; dz <= r; dz += 3) {
                if (Math.abs(dx) != r && Math.abs(dz) != r) continue; // The ring only.
                int x = from.getX() + dx, z = from.getZ() + dz;
                if (!world.isChunkLoaded(new BlockPos(x, 0, z))) continue;
                ring.add(new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z));
            }
            ring.sort(java.util.Comparator.comparingDouble(top -> top.getSquaredDistance(from)));
            // Dry land is asked before the sight line only to spare it: water, or ground with water about it, is no shore.
            Optional<BlockPos> seen = looks.firstSeen(ring, top -> world.getFluidState(top).isEmpty()
                    && !world.getBlockState(top).getCollisionShape(world, top).isEmpty() && !wetAround(world, top.up()));
            if (seen.isPresent()) return Optional.of(seen.get().up());
        }
        return Optional.empty();
    }

    /** Sight lines a look round for land from the water may cast (F-35m). */
    static final int LAND_LOOKS = 48;

    /** The top of the column at {@code x}, {@code z} is water: the surface of a lake or the sea. */
    private static BlockPos surfaceWater(ServerWorld world, WorldKnowledge.Looks looks, int x, int z) {
        // Water it can see from where it stands (F-35m): a top out of its sight is not water to it.
        BlockPos top = looks.top(x, z).orElse(null);
        if (top == null) return null;
        return world.getFluidState(top).isIn(net.minecraft.registry.tag.FluidTags.WATER) && world.getBlockState(top.up()).isAir() ? top : null;
    }

    /** Most of the next thirty blocks along the way are open water. */
    private static boolean waterAhead(ServerWorld world, WorldKnowledge.Looks looks, ServerPlayerEntity player, double ux, double uz) {
        int wet = 0;
        for (int d = 3; d <= 30; d += 3) {
            if (surfaceWater(world, looks, (int) Math.floor(player.getX() + ux * d), (int) Math.floor(player.getZ() + uz * d)) != null) wet++;
        }
        return wet >= 7;
    }

    /** The first open water along the way, within thirty blocks. */
    private static BlockPos firstWater(ServerWorld world, WorldKnowledge.Looks looks, ServerPlayerEntity player, double ux, double uz) {
        for (int d = 1; d <= 30; d++) {
            BlockPos water = surfaceWater(world, looks, (int) Math.floor(player.getX() + ux * d), (int) Math.floor(player.getZ() + uz * d));
            if (water != null) return water;
        }
        return null;
    }

    /**
     * Water within reach along the way with room for a boat: open water all round it at the surface, so the boat
     * fits (vanilla refuses a boat that would touch the shore), and the surface close enough to the eyes.
     */
    private static BlockPos launchSpot(ServerWorld world, WorldKnowledge.Looks looks, ServerPlayerEntity player, double ux, double uz) {
        var eye = player.getEyePos();
        for (double d = 1.5; d <= 3.75; d += 0.25) {
            BlockPos water = surfaceWater(world, looks, (int) Math.floor(player.getX() + ux * d), (int) Math.floor(player.getZ() + uz * d));
            if (water == null || eye.distanceTo(net.minecraft.util.math.Vec3d.ofCenter(water).add(0, 0.4, 0)) > 4.0) continue;
            boolean room = true;
            for (int dx = -1; dx <= 1 && room; dx++) for (int dz = -1; dz <= 1 && room; dz++) {
                BlockPos at = water.add(dx, 0, dz);
                room = world.getFluidState(at).isIn(net.minecraft.registry.tag.FluidTags.WATER)
                        && world.getBlockState(at.up()).getCollisionShape(world, at.up()).isEmpty();
            }
            if (room) return water;
        }
        return null;
    }

    /**
     * At the crossing: one more eye to pin the spot (close by, an eye flies straight to it), then a staircase down
     * beside it, where the stronghold's starting staircase lies, two to six blocks in from the corner the eyes point at.
     * Under water, the staircase starts from the nearest dry land and a tunnel runs across under the bed.
     */
    private Optional<PortalRunCampaign.Task> descend(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        if (estimate == null) return Optional.empty();
        // Its headway, its dig down, its tunnel toward, its way to dry land or inland and its tunnel round the spot alike, is
        // the dig column at its floor getting nearer (F-25c6k3, slice e).
        headway = new Headway(DIG_TO_STRONGHOLD, digTarget(), digOff(player), null);
        double off = Math.hypot(estimate[0] - player.getX(), estimate[1] - player.getZ());
        if (!pinned && off < NEAR && player.getInventory().count(Items.ENDER_EYE) > 0) {
            Optional<PortalRunCampaign.Task> look = throwEye(body);
            if (look.isPresent()) return look;
        }
        BlockPos column = digColumn().withY(feet.getY());
        int dx = column.getX() - feet.getX(), dz = column.getZ() - feet.getZ();
        Direction toward = Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST) : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
        boolean over = Math.abs(dx) <= 2 && Math.abs(dz) <= 2;
        if (feet.getY() > DIG_TO) {
            if (PlayerRuntime.inDeepWater(player) || !world.getFluidState(feet).isEmpty()) {
                // Out at sea: the nearest dry land it can swim to, else the nearest it can see, else the last it stood
                // on on the way out (staged run 12 found none to swim to and rowed 1,100 blocks back to that).
                var shore = nearestLand(player, feet, LAND_SIGHT)
                        .or(() -> new NativeNavigator(world).nearestReachableDryStand(feet, 20_000, 96))
                        .or(() -> Optional.ofNullable(lastDryLand));
                if (shore.isEmpty()) return Optional.empty();
                BlockPos dry = shore.get();
                return dry.getSquaredDistance(feet) > LEG * LEG ? walkToward(body, dry.getX() + 0.5, dry.getZ() + 0.5, "To dry land to dig down from")
                        : Optional.of(PortalRunCampaign.go(dry, 1, true, "To dry land to dig down from"));
            }
            Optional<PortalRunCampaign.Task> down = campaign.digDown(body, DIG_TO, "Dig down toward the stronghold");
            if (down.isPresent()) return down;
            Optional<PortalRunCampaign.Task> along = campaign.tunnelAlong(body, toward, "Tunnel toward the stronghold");
            if (along.isPresent()) return along;
            // On a shore or an island, water refuses every step down: further inland, then down from there.
            return inland(body);
        }
        if (!over) return campaign.tunnelAlong(body, toward, "Tunnel toward the stronghold");
        // Over the spot with no bricks yet: further down, then out round about it.
        Optional<PortalRunCampaign.Task> deeper = feet.getY() > DIG_FLOOR ? campaign.digDown(body, DIG_FLOOR, "Dig down through the stronghold's depth") : Optional.empty();
        if (deeper.isPresent()) return deeper;
        if (heading == null) heading = Direction.NORTH;
        Optional<PortalRunCampaign.Task> cut = campaign.tunnelAlong(body, heading, "Tunnel round the stronghold's spot");
        if (cut.isEmpty()) heading = heading.rotateYClockwise();
        return cut;
    }

    /**
     * The nearest dry standing place, a few blocks off, with no water or lava anywhere a staircase dug down from it
     * would pass. Staged run 5's player stood on an ocean's shore, could dig down on no side for the sea, jumped back in
     * and swam out again, along the coast for ever.
     */
    private Optional<PortalRunCampaign.Task> inland(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        var navigator = new NativeNavigator(world);
        for (BlockPos near : BlockPos.iterateOutwards(feet, 16, 3, 16)) {
            if (near.getSquaredDistance(feet) < 3 * 3 || !world.isChunkLoaded(near)) continue;
            if (!navigator.standable(near) || campaign.blocked(near) || campaign.unreachable(near)) continue;
            if (wetAround(world, near)) continue;
            return Optional.of(PortalRunCampaign.go(near.toImmutable(), 0.5, false, "Inland, away from the water, to dig down"));
        }
        return Optional.empty();
    }

    private static boolean wetAround(ServerWorld world, BlockPos stand) {
        for (int dy = -4; dy <= 0; dy++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (!world.getFluidState(stand.add(dx, dy, dz)).isEmpty()) return true;
        }
        return false;
    }

    /** Through the stronghold toward bricks not yet walked to, until an End portal frame shows. */
    private Optional<PortalRunCampaign.Task> findRoom(NativePlayerBody body) {
        var player = body.entity();
        var world = player.getServerWorld();
        BlockPos feet = player.getBlockPos();
        // F-25c6n3: room over a brick counts only as seen open from its eyes ({@link #seenOpenOver}), never read from the world.
        var on = seenOpenOver(player, keep -> campaign.knowledge().best(world, WorldKnowledge.Kind.STONE_BRICK,
                b -> Math.abs(Math.sqrt(b.getSquaredDistance(feet)) - 16),
                b -> keep.test(b) && !visited.contains(cell(b)) && !campaign.blocked(b) && !campaign.unreachable(b)), 2, "stronghold brick");
        if (on.isPresent()) {
            visited.add(cell(on.get()));
            return Optional.of(PortalRunCampaign.go(on.get().up(), 2, true, "Explore the stronghold for the portal room"));
        }
        if (heading == null) heading = Direction.NORTH;
        Optional<PortalRunCampaign.Task> cut = campaign.tunnelAlong(body, heading, "Cut through the stronghold");
        if (cut.isEmpty()) heading = heading.rotateYClockwise();
        return cut;
    }

    /**
     * The search for the portal room under the leg's clock (F-25c6k3, slice f): {@link #findRoom} as it is, a brick cell
     * it gives out a walk to kept in {@link #roomCells}, and its headway that set growing, whatever it gave out.
     */
    private Optional<PortalRunCampaign.Task> portalRoom(NativePlayerBody body) {
        int before = visited.size();
        Optional<PortalRunCampaign.Task> task = findRoom(body);
        if (task.isPresent() && visited.size() > before && roomCells.size() < ROOM_CELLS) {
            var args = task.get().args();
            try {
                BlockPos to = new BlockPos(Integer.parseInt(args.get("x")), Integer.parseInt(args.get("y")), Integer.parseInt(args.get("z")));
                if (roomCells.add(cell(to.down()))) memoryRevision++;
            } catch (RuntimeException unreadable) {
                KindredMod.LOGGER.debug("Unreadable room walk {}", args);
            }
        }
        if (estimate != null) headway = new Headway(SEARCH_FOR_ROOM, BlockPos.ofFloored(estimate[0], 0, estimate[1]), -roomCells.size(), null);
        return task;
    }

    /** The room cells walked to, for the fixtures (F-25c6k3, slice f). */
    int roomCellsForTest() { return roomCells.size(); }

    /** A fixture's own portal (F-25c6j7), STAGED: known by this cell of it, as the player that lit or came through it knows one. */
    void ownPortalForTest(BlockPos cell) {
        overworldPortal = cell.toImmutable();
        dimension = "minecraft:overworld"; // Not newly arrived: the first look would take the portal cell nearest it.
        memoryRevision++;
    }

    /** The portal it knows in the Overworld, or null, for the fixtures (F-25c6k45). */
    BlockPos ownPortalForTest() { return overworldPortal; }

    /** Whether it gave up its portal in the Overworld, for the fixtures (F-25c6k45). */
    boolean portalLostForTest() { return portalLost; }

    /** A fixture's place in the Nether as an older save gives it (F-25c6k45), STAGED: known, and not said to be seen lit. */
    void netherPortalUnsaidForTest() { netherPortalSeen = false; }

    /** Whether it has seen a lit portal at its place in the Nether, for the fixtures (F-25c6k45). */
    boolean netherPortalSeenForTest() { return netherPortalSeen; }

    /** The portal it knows in the Nether, or null, for the fixtures (F-25c6k45). */
    BlockPos netherPortalForTest() { return netherPortal; }

    /** A fixture's own Nether portal (F-25c4eo2), STAGED: as {@link #ownPortalForTest}, for the one it came out by. */
    void ownNetherPortalForTest(BlockPos cell) {
        netherPortal = cell.toImmutable();
        netherPortalGuessed = false;
        netherPortalSeen = true;
        dimension = "minecraft:the_nether";
        memoryRevision++;
    }

    /** A fixture's lost way home (F-25c6k3, slice f), STAGED: the portals it knew forgotten, as after a portal broken unseen. */
    void forgetPortalsForTest() {
        if (overworldPortal == null && netherPortal == null) return;
        overworldPortal = null;
        netherPortal = null;
        memoryRevision++;
    }

    /** By the End portal: a few blocks from its frame, where a player stands to look at it. */
    private Optional<PortalRunCampaign.Task> standBy(ServerPlayerEntity player) {
        if (endPortal == null || endPortal.getSquaredDistance(player.getBlockPos()) <= 4 * 4) return Optional.empty();
        return Optional.of(PortalRunCampaign.go(endPortal.up(), 3, true, "Walk up to the End portal"));
    }
}
