package dev.kindred.fabric;

import dev.kindred.core.construction.BlockSpec;
import dev.kindred.core.construction.BuildNeeds;
import dev.kindred.core.construction.Blueprint;
import dev.kindred.core.construction.BuildSite;
import dev.kindred.core.construction.ConstructionPlanner;
import dev.kindred.core.construction.Placement;
import dev.kindred.core.construction.PlaceWalks;
import dev.kindred.core.construction.Pos;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In plain terms: an AI player building something from a plan, block by block, with its own blocks: walking
 * to where it can reach, placing each block the right way round, clearing what is in the way, and putting up
 * and taking down scaffolding. When short of blocks it builds what it can and then fetches, gathers or crafts
 * the rest. What is built is read from the world, so it can pick up again where it left off.
 *
 * Technical: A build in progress for one player (E-08b): a blueprint placed at an origin and turned, built
 * from the player's own blocks one recorded step at a time. Each pass it looks at the world round the build,
 * asks the construction planner (E-08a) for the next step and turns it into a task for the runtime's own
 * skills: walk to the spot to stand, place a block with the look that gives its state, break what is in the
 * way, pillar a scaffold, take the scaffold down. Progress is read from the world, so nothing but the project
 * itself is remembered: what is built is built.
 */
final class BuildRunner {
    /** Blocks it scaffolds with, the cheapest first: none of them is ever taken from what the build needs. */
    private static final List<Item> SCAFFOLD = List.of(Items.DIRT, Items.COBBLESTONE, Items.NETHERRACK, Items.COBBLED_DEEPSLATE);
    /** A block placed in the wrong state twice is left for the operator, not fought over. */
    private static final int TRIES = 2;
    /** How far round the build the world is looked at. */
    private static final int MARGIN = 6;
    /** The label of a prop's placement. */
    private static final String PROP = "Prop at ";
    /** Tasks failing one after another before the build stops and says why. */
    private static final int STUCK = 8;

    final Blueprint blueprint;
    final BlockPos origin;
    final int turns;
    private final List<Blueprint.Block> blocks;
    private final List<Pos> clear;
    private final Set<Pos> scaffold = new HashSet<>();
    private final Map<Pos, Integer> wrong = new HashMap<>();
    private final Set<Pos> givenUp = new HashSet<>();
    private final Map<Pos, Integer> refused = new HashMap<>();
    /** How often it has gone back, all else built, to what it gave up on as it went. */
    private int givenUpRounds;
    /** Cells whose placement was refused with an animal or another mob standing in them. */
    private final Set<Pos> obstructed = new HashSet<>();
    /**
     * Rounds back to what it gave up on, all else built, a 2 s wait before each (about 4 s a round with its tries), when a
     * cell given up on had an animal or another mob standing in it: about 20 s for it to move, as a player waits for an
     * animal to step out of a gateway, before the build is given up as before. With nothing in the cell, one round, as before.
     */
    static final int OBSTRUCTED_ROUNDS = 5;
    /** How often each given-up block has been tried again because another waited on it (E-70a1). */
    private final Map<Pos, Integer> setAsideRetries = new HashMap<>();
    /** The most times a given-up block is tried again for a block that waits on it. */
    private static final int SET_ASIDE_RETRIES = 3;
    /** Spots where the server refused a step the plan thought sound; avoided until the build gets on again. */
    private final Set<Pos> shunned = new HashSet<>();
    /**
     * Its blocks refused with nothing placed, its inventory changed meanwhile (a drop picked up as it placed): tried again
     * from the same stance, a couple of times a cell, not counted as refused nor the stance shunned (F-25c4eg). Shunned, the
     * stance was its only one in #745's job 157360495402: its pasture's first block, then 982 waits "No way to reach".
     */
    private final StaleRetry staleRetry = new StaleRetry();
    /** Where the feet stood for the place or break last given. */
    private Pos issuedFrom;
    /** A break it is walking to, and where from: broken on arriving, not planned again from there. */
    private Pos breakTarget, breakStance;
    /** The breaks it was last planned for, and the spot it was to stand at for the latest, to know a to and fro (F-22c10). */
    private Pos lastBreakTo, breakToBefore, lastBreakStance;
    private int breakWalks;
    /**
     * Walks to a break that ended with no break made between them, and the last time the state was logged: in a full
     * local suite the farm ward walked 1,959 times each way between two spots, each the spot for the block under the
     * other, and neither of F-22c10's two guards broke one. Not reproduced in 22 copies since; logged the next time
     * (F-22c29's diagnostics).
     */
    private int walksWithoutBreak, walksLogged;
    static final int WALKS_LOGGED = 16;
    /** A placement it walked over to make, to be made there, as it was planned when it set out. */
    private ConstructionPlanner.Step placeStep;
    /** The cells it has asked a pillar step of its scaffold for, until it sees whether a block went down there (F-22c9). */
    private final Set<Pos> pillarsAsked = new HashSet<>();
    /** Breaks refused in a row for nothing solid there (F-22c9). */
    private int goneInARow;
    /**
     * Its last walks over to place, to see it walk to and fro between two blocks (F-22c10), told only as such a walk ends,
     * with that walk's own step (F-22c201): the runtime asks for the next step in mid-walk, and an ask past the middle,
     * naming the other block, once moved the record on, so that the check never fired on arrival.
     */
    private final PlaceWalks<ConstructionPlanner.Step> placeWalks = new PlaceWalks<>();
    /**
     * The walks to place asked for, by their task's label, until the one that ran ends: its step, told to {@link #placeWalks}.
     * Forgotten whole at 64 labels, the running walk's too: the guard then misses that one walk, which is harmless.
     */
    private final Map<String, ConstructionPlanner.Step> placeWalkSteps = new HashMap<>();
    /** The placement the to-and-fro guard chose to make from where it stands, held until that placement's task ends (F-22c15). */
    private ConstructionPlanner.Step heldPlace;
    /** The scaffold top last called out of reach to take down, the plan before: a second time running ends the build (F-22c47). */
    private Pos outOfReachTop;
    /** The spot it last walked to, to place from, and how often in a row the walk ended short of standing just there. */
    private Pos lastStance;
    private int stanceWalks;
    /** Walks in a row to one spot to place from, never there by the plan's reckoning, before that spot is avoided. */
    private static final int WALKS_TO_A_SPOT = 12;
    /** Waits in a row for a landing before it looks for a way round a block it cannot reach. */
    private int airWaits;
    private int failures;
    private String lastFailure = "";
    /** The step to a sight of its storage (E-75a). */
    private final SightWalk storageWalk = new SightWalk();
    /** The storage it stands back from until it may look again (E-75a), since when, and its walks back to it. */
    private BlockPos awaited;
    private long awaitedSince;
    private int backWalks;
    /** A walk round to the ground beside what it cannot reach from where it is, and how many such walks in a row found no way. */
    private static final String OVER = "; over to it from ";
    private int overFailed;
    /**
     * After a step fails, a second's pause before the next, so that eight failures in a row take eight seconds at
     * least: tried again every tick, eight route searches failed within a second of its coming down off its scaffold,
     * and stopped a cabin short of its roof (the seed fixtures, 2026-10-24). The pause is no step of its own.
     */
    private static final String PAUSE = "A moment before trying again";
    private boolean pause;
    /** The scaffold being put up: its foot and how high it is to go. */
    private Pos column;
    private int columnTop;
    private String progress = "Starting";
    private boolean done;

    /** A build of the given plan at the given spot, turned the given number of quarter turns. */
    BuildRunner(Blueprint blueprint, BlockPos origin, int turns) {
        this.blueprint = blueprint;
        this.origin = origin.toImmutable();
        this.turns = Math.floorMod(turns, 4);
        this.blocks = blueprint.placed(pos(origin), this.turns);
        this.clear = blueprint.placedClear(pos(origin), this.turns);
    }

    String progress() { return progress; }
    List<Blueprint.Block> blocks() { return blocks; }

    /** The last give-up {@link #logCannotPlaceYet} reported, so that each is logged once while it lasts. */
    private String cannotPlaceLogged;

    /**
     * Diagnostic, log only (F-22c107): when the planner gives up on the rest as "blocks it cannot place yet", each block
     * not yet in its state, with what the site reads in its cell, what the world holds there, its placement rule and
     * whether it was given up on, refused or came out wrong. CI saw a hideout's last two planks so (#397, #417); alone,
     * the class passes. Logged once for each such set, not every tick it lasts.
     */
    private void logCannotPlaceYet(ConstructionPlanner.Step step, BuildSite site, net.minecraft.server.world.ServerWorld world) {
        if (step.kind() != ConstructionPlanner.Kind.BLOCKED || !step.reason().equals("The rest are blocks it cannot place yet")) {
            cannotPlaceLogged = null;
            return;
        }
        var rest = new StringBuilder();
        for (var b : blocks) {
            var cell = site.cell(b.at());
            if (cell.map(c -> c.state().sameAs(b.spec())).orElse(false)) continue;
            if (!rest.isEmpty()) rest.append("; ");
            rest.append(b.at()).append(" wants ").append(b.spec()).append(": site ")
                    .append(cell.map(c -> c.kind() + " " + c.state() + (c.floor() ? " floor" : "")).orElse("unknown"))
                    .append(", world ").append(world.getBlockState(blockPos(b.at())))
                    .append(", rule ").append(Placement.rule(b.spec()))
                    .append(givenUp.contains(b.at()) ? ", given up" : "").append(refused.containsKey(b.at()) ? ", refused" : "")
                    .append(wrong.containsKey(b.at()) ? ", came out wrong" : "");
        }
        String line = rest.toString();
        if (line.equals(cannotPlaceLogged)) return;
        cannotPlaceLogged = line;
        KindredMod.LOGGER.info("Build {}: the rest are blocks it cannot place yet: {}", blueprint.name(), line);
    }

    /** Item counts in the inventory, by id. */
    static Map<String, Integer> counts(ServerPlayerEntity player) {
        var counts = new HashMap<String, Integer>();
        for (int s = 0; s < 36; s++) {
            ItemStack stack = player.getInventory().getStack(s);
            if (!stack.isEmpty()) counts.merge(Registries.ITEM.getId(stack.getItem()).toString(), stack.getCount(), Integer::sum);
        }
        return counts;
    }
    boolean done() { return done; }

    /**
     * What a build's needs draw on (E-08c): the run's own gathering and crafting, and the player's own assigned
     * storage, if it has one (null otherwise); the animals it never hunts for them (its ranch's), and the iron its run
     * keeps for itself, which shears are not made from.
     */
    record Supply(PortalRunCampaign campaign, BlockPos storage, java.util.function.Predicate<net.minecraft.entity.passive.PassiveEntity> spare, int ironKept) {
        /** Supplies from the run and the given storage, sparing no animals and keeping no iron back. */
        Supply(PortalRunCampaign campaign, BlockPos storage) {
            this(campaign, storage, animal -> false, 0);
        }
    }

    /** How far its own storage may be for stepping over to it to count as easy. */
    private static final int STORAGE_NEAR = 24;

    private final BuildNeeds needs = new BuildNeeds();
    private PortalRunCampaign.Task needsTask;
    private String needsNote = "";
    /** What it cannot get for the rest of the build, once nothing it can do gets it; null while it still can. */
    private String wanting;
    /**
     * Its own site, never a source of blocks for it: the build's box, a block round it, and three below it, so that
     * stone mined for the walls never digs out the ground the floor stands on.
     */
    private boolean onSite(Pos p) {
        if (box == null) {
            box = new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
            for (var b : blocks) {
                box[0] = Math.min(box[0], b.at().x()); box[1] = Math.min(box[1], b.at().y()); box[2] = Math.min(box[2], b.at().z());
                box[3] = Math.max(box[3], b.at().x()); box[4] = Math.max(box[4], b.at().y()); box[5] = Math.max(box[5], b.at().z());
            }
        }
        return p.x() >= box[0] - 1 && p.x() <= box[3] + 1 && p.z() >= box[2] - 1 && p.z() <= box[5] + 1 && p.y() >= box[1] - 3 && p.y() <= box[4];
    }

    /** Within the build's box itself. */
    private boolean inBox(Pos p) {
        onSite(p);
        return p.x() >= box[0] && p.x() <= box[3] && p.y() >= box[1] && p.y() <= box[4] && p.z() >= box[2] && p.z() <= box[5];
    }

    /** The build's box, min x y z then max x y z, once worked out. */
    private int[] box;

    private static Pos feet(ServerPlayerEntity player) { return pos(player.getBlockPos()); }

    /**
     * Up from where it dug for stone to the ground round the site: by a route that digs, bridges or pillars where
     * walking will not do (F-10e), its own staircase perhaps mined away; else up as the goal climbs out.
     */
    private Optional<PortalRunCampaign.Task> backUp(NativePlayerBody body, Supply supply) {
        Pos feet = feet(body.entity());
        onSite(feet);
        int floor = siteFloor();
        BlockPos toward = new BlockPos(Math.max(box[0] - 1, Math.min(box[3] + 1, feet.x())), floor, Math.max(box[2] - 1, Math.min(box[5] + 1, feet.z())));
        // Its way up made of blocks the build does not take before those it does: climbing out of a pit beside a wall
        // with the wall's last cobblestone, it had to go off for more (E-08g).
        java.util.function.Predicate<Item> spare = item -> !buildItems().contains(item);
        // Never one its owner has to keep (F-22c84 cause #3): a bring's door put back climbed out on a dirt of the bring's
        // own, taken back from its line, and left it standing, the bring a dirt short.
        java.util.function.Predicate<Item> never = kept::contains;
        var route = supply.campaign().buildRoute(body, toward, p -> {
            Pos at = pos(p);
            return p.getY() >= floor && !onSite(at) && nearSite(at);
        }, false, "Back up to the build", spare, never);
        return route.isPresent() ? route : supply.campaign().climbOut(body, spare, never);
    }

    private Set<Item> buildItems;

    /** Items its owner has to keep, never spent on its way up to the build (F-22c84 cause #3); none unless set. */
    private Set<Item> kept = Set.of();

    /** The items its owner has to keep: never spent on its way up to the build. */
    void keep(Set<Item> items) { kept = Set.copyOf(items); }

    /** The items the build's blocks are placed from. */
    private Set<Item> buildItems() {
        if (buildItems == null) {
            var items = new java.util.HashSet<Item>();
            for (var b : blocks) items.add(Registries.ITEM.get(Identifier.of(dev.kindred.core.construction.Placement.item(b.spec()))));
            buildItems = Set.copyOf(items);
        }
        return buildItems;
    }

    /** The square of the distance across the ground between two cells, height aside. */
    private static int flat(Pos a, Pos b) {
        int dx = a.x() - b.x(), dz = a.z() - b.z();
        return dx * dx + dz * dz;
    }

    /** Up off the ground on the build: over its floor by more than a step, within its box. */
    private boolean up(Pos feet) {
        onSite(feet);
        return feet.y() > siteFloor() + 1 && feet.x() >= box[0] && feet.x() <= box[3] && feet.z() >= box[2] && feet.z() <= box[5];
    }

    /**
     * To {@code spot} outside the build, and no nearer than a block of it: a walk that may end anywhere within reach of
     * its spot can end inside the walls, from where the roof has no stance.
     */
    private PortalRunCampaign.Task outside(Pos spot, String reason) {
        progress = blueprint.name() + ": " + reason;
        return new PortalRunCampaign.Task("native_goto", Map.of("x", str(spot.x()), "y", str(spot.y()), "z", str(spot.z()), "range", "1.0"), reason);
    }

    /**
     * Ground to stand on outside the build near {@code at}: the spot two blocks out from the side nearest it, at the
     * floor's height, or where that is no place to stand (a tree's trunk, a fence, water), the nearest place round it
     * that is, a block up or down at most. Aimed at a spot no one could stand on, the walk was "no walkable route" eight
     * times, and a cabin in the woods stopped short of its roof (a seed fixture, in a suite run).
     */
    private Pos groundBeside(Pos at, ServerWorld world) {
        return groundBeside(at, world, 0);
    }

    /**
     * As {@link #groundBeside(Pos, ServerWorld)}, from the {@code side}-th nearest side of the build (0 the nearest, of
     * four): a walk round to the nearest side that found no way is tried next at the one after (#82: a cabin's roof
     * stairs, eight walks in a row to the same spot "no walkable route", in suite runs 40 and 41).
     */
    private Pos groundBeside(Pos at, ServerWorld world, int side) {
        Pos want = groundBeside(at, side);
        for (int r = 0; r <= 3; r++) {
            Pos best = null;
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                for (int dy : new int[] {0, 1, -1}) {
                    Pos p = want.add(dx, dy, dz);
                    if (onSite(p) || !standable(world, blockPos(p))) continue;
                    if (best == null || flat(p, want) < flat(best, want)) best = p;
                    break;
                }
            }
            if (best != null) return best;
        }
        return want;
    }

    /**
     * Whether the block at {@code at} is one of its own it can dig out from under itself: a scaffold block of the kinds it
     * scaffolds with, above the build's floor, and none the plan places there.
     */
    /** Whether a blocked step's target is its own scaffold straight under {@code feet}, in the same column (F-22c20). */
    private boolean under(ConstructionPlanner.Step step, Pos feet) {
        Pos t = step.target();
        return t != null && scaffold.contains(t) && t.x() == feet.x() && t.z() == feet.z() && t.y() < feet.y();
    }

    private boolean offPlan(Pos at, ServerWorld world) {
        if (at.y() < siteFloor()) return false;
        var item = world.getBlockState(blockPos(at)).getBlock().asItem();
        if (!SCAFFOLD.contains(item)) return false;
        for (var b : blocks) if (b.at().equals(at)) return false;
        return true;
    }

    /** Ground with a full top under {@code feet}, and room for a player's body above it. */
    private static boolean standable(ServerWorld world, BlockPos feet) {
        if (!world.isChunkLoaded(feet)) return false;
        BlockPos below = feet.down();
        return world.getBlockState(below).isSideSolidFullSquare(world, below, net.minecraft.util.math.Direction.UP)
                && world.getBlockState(feet).getCollisionShape(world, feet).isEmpty() && world.getFluidState(feet).isEmpty()
                && world.getBlockState(feet.up()).getCollisionShape(world, feet.up()).isEmpty();
    }

    /** The ground two blocks outside the build nearest {@code at}, clear of scaffolds against its walls, at the floor's height. */
    private Pos groundBeside(Pos at) {
        return groundBeside(at, 0);
    }

    /** The ground two blocks outside the {@code side}-th nearest side of the build to {@code at} (0 the nearest), at the floor's height. */
    private Pos groundBeside(Pos at, int side) {
        onSite(at);
        int x = Math.max(box[0], Math.min(box[3], at.x())), z = Math.max(box[2], Math.min(box[5], at.z()));
        // West, east, north and south, by how far each side is from it: the nearest first, ties in that order.
        int[] far = {x - box[0], box[3] - x, z - box[2], box[5] - z};
        Integer[] sides = {0, 1, 2, 3};
        java.util.Arrays.sort(sides, java.util.Comparator.comparingInt(i -> far[i]));
        switch (sides[Math.floorMod(side, 4)]) {
            case 0 -> x = box[0] - 2;
            case 1 -> x = box[3] + 2;
            case 2 -> z = box[2] - 2;
            default -> z = box[5] + 2;
        }
        // At the floor's height, not its lowest block's: a tower's foundation is a course under the ground, and its walk
        // over to a block aimed into the ground, "no walkable route", eight times, and stopped (the hall's south-east
        // tower, M-06a).
        return new Pos(x, siteFloor(), z);
    }

    /**
     * The height of the build's floor: its lowest course, or its origin's height where it goes below that, as the
     * keep's way in under its wall does (M-06a). Measured from its lowest block, a player on a scaffold beside the
     * keep's cabin was "up on the build" and waited there rather than walk round to a roof stair it could not reach.
     */
    private int siteFloor() {
        onSite(new Pos(0, 0, 0));
        return Math.max(box[1], origin.getY());
    }

    /** Within a few blocks of the site, where a staircase dug down for stone could run under it. */
    private boolean nearSite(Pos feet) {
        onSite(feet);
        return feet.x() >= box[0] - 4 && feet.x() <= box[3] + 4 && feet.z() >= box[2] - 4 && feet.z() <= box[5] + 4
                && feet.y() >= box[1] - 4 && feet.y() <= box[4] + 1;
    }

    /**
     * A spot eight blocks out from the site's side nearest {@code feet}, at the floor's height: somewhere to dig, clear
     * of {@link #nearSite} however short of it the walk there ends (2.5 blocks).
     */
    private Pos offSite(Pos feet) {
        onSite(feet);
        int west = feet.x() - box[0], east = box[3] - feet.x(), north = feet.z() - box[2], south = box[5] - feet.z();
        int least = Math.min(Math.min(west, east), Math.min(north, south));
        int x = Math.max(box[0], Math.min(box[3], feet.x())), z = Math.max(box[2], Math.min(box[5], feet.z()));
        if (least == west) x = box[0] - OFF_SITE;
        else if (least == east) x = box[3] + OFF_SITE;
        else if (least == north) z = box[2] - OFF_SITE;
        else z = box[5] + OFF_SITE;
        return new Pos(x, box[1], z);
    }

    private static final int OFF_SITE = 8;

    private static final String OFF_TO_DIG = "Off its site to dig for stone";
    /** Where the last walk off its site began, and that cell again if the walk did not get there (E-08c1). */
    private Pos offWalkFrom, offWalkFailedFrom;

    /** The label of a pillar step up the build's own scaffold. */
    private static final String UP_THE_SCAFFOLD = "Up the scaffold";

    /** The blocks it has stood on below its build's floor, digging for stone: its own staircase, never mined. */
    private final Set<Pos> stood = new HashSet<>();

    /** How far under the floor it digs for stone before it tunnels along. */
    private static final int STONE_DEPTH = 6;

    /** One-second waits for a way up out of where it dug, before it gives the rest of the build up. */
    private int belowWaits;
    private static final int BELOW_WAITS = 30;
    /**
     * Times it has waited, with no way on to stone, for the spots it set aside to come free (about a minute's worth)
     * before the build ends without its stone.
     */
    private int stoneWaits;
    private static final int STONE_WAITS = 60;

    private boolean complete;

    /** Whether the build ended whole: every block in its state, nothing left wanting. */
    boolean complete() { return complete; }
    /** Walks out to look for what the trip still wants and has not seen; at most {@link #LOOKS} a trip. */
    private int looks;
    private static final int LOOKS = 4;
    /** Whether this trip has said why its log gather passed over the logs it knows ({@link PortalRunCampaign#knownLogsKeptOut}). */
    private boolean logsExplained;

    /** Whether {@code task} was one the build's needs gave (taken, crafted or gathered), not a placement. */
    boolean needsTask(PortalRunCampaign.Task task) {
        return task != null && task.equals(needsTask);
    }

    /** What the build's needs are about, for its progress line. */
    String needsNote() { return needsNote; }

    private int trips;

    /** How many trips it has set out on for the build's shortfall. */
    int trips() { return trips; }

    /** The scaffold it put up and has still to take down, as it stands now. */
    Set<Pos> scaffold() { return Set.copyOf(scaffold); }

    /**
     * Scaffold it put up before a restart, to take down as its own when the build is done (F-13). A block no longer
     * standing there is dropped at the next step, as one taken down is.
     */
    void restoreScaffold(Set<Pos> standing) { scaffold.addAll(standing); }

    /** The next task, or empty when the build is done. */
    Optional<PortalRunCampaign.Task> next(NativePlayerBody body) {
        return next(body, null);
    }

    /**
     * The next task, or empty when the build is done. With a {@code supply}, a build short of blocks builds what it can
     * with what it holds, then fetches the whole shortfall in one trip (its own storage, then what it gathers and
     * crafts), taking at once what its storage close by holds and making at once what it can from what it carries.
     */
    Optional<PortalRunCampaign.Task> next(NativePlayerBody body, Supply supply) {
        if (done) return Optional.empty();
        var back = backToStorage(body);
        if (back.isPresent()) return back;
        if (failures >= STUCK) {
            done = true;
            progress = blueprint.name() + ": stopped, " + STUCK + " steps failed one after another (last: " + lastFailure + ")";
            return Optional.empty();
        }
        if (pause) {
            pause = false;
            return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), PAUSE));
        }
        var player = body.entity();
        var world = player.getServerWorld();
        if (player.isOnGround()) airWaits = 0;
        var site = snapshot(world);
        Pos feet = standing(player, site);
        planSite = site;
        planFeet = feet;
        // A block a pillar step of its scaffold put down is its scaffold, however the step ended. Counted only when the
        // step ended completed, a block it put down before it was stopped or planned again was nobody's: stood on top
        // of it, its scaffold's one known block under it was "out of reach to take down", and a house cabin was left
        // with its scaffold standing (CI run 392) (F-22c9).
        for (var asked = pillarsAsked.iterator(); asked.hasNext(); ) {
            Pos cell = asked.next();
            boolean solid = site.cell(cell).map(c -> c.kind() == BuildSite.Kind.SOLID).orElse(false);
            if (solid && blocks.stream().noneMatch(b -> b.at().equals(cell))) scaffold.add(cell);
            if (solid || feet.y() > cell.y() + 1 || feet.x() != cell.x() || feet.z() != cell.z()) asked.remove();
        }
        // Scaffolding it no longer finds standing (broken by another, or a pillar step that did not land) is forgotten.
        scaffold.removeIf(p -> site.cell(p).map(c -> c.kind() != BuildSite.Kind.SOLID).orElse(false));
        var wanted = blocks.stream().filter(b -> !givenUp.contains(b.at())).toList();
        var items = held(player);
        // A scaffold being put up is finished first: the planner looks again only from its top.
        if (column != null) {
            Pos cell = pos(player.getBlockPos());
            boolean onColumn = cell.x() == column.x() && cell.z() == column.z() && cell.y() < columnTop;
            if (onColumn && !player.isOnGround()) return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1", "landed", "true"), "Landing on the scaffold"));
            if (onColumn) {
                int slot = scaffoldSlot(player, wanted, site);
                if (slot < 0) return Optional.of(wait("No blocks to spare for a scaffold"));
                if (slot >= 9) return Optional.of(swap(player, slot, "Ready a block for the scaffold"));
                progress = blueprint.name() + ": up the scaffold to " + columnTop;
                pillarsAsked.add(cell);
                return Optional.of(new PortalRunCampaign.Task("native_pillar", Map.of("x", str(cell.x()), "y", str(cell.y()), "z", str(cell.z()),
                        "slot", str(slot)), UP_THE_SCAFFOLD));
            }
            if (feet.y() >= columnTop || !(feet.x() == column.x() && feet.z() == column.z())) column = null;
        }
        // Back from a trip down for stone with all it went for: out of the ground first, as the goal climbs out. Only
        // from where it dug, begun off the site: a hollow beside the build (a blast's crater) is where it works from.
        if (supply != null && !needs.onTrip() && !onSite(feet) && !nearSite(feet) && feet.y() < siteFloor()) {
            var out = backUp(body, supply);
            if (out.isPresent()) {
                needsTask = out.get();
                progress = blueprint.name() + ": climbing out to the build";
                return out;
            }
        }
        // A break it set out for is walked to the end and made there, not planned again on the way. Planned again, the
        // block underfoot came first, to be broken from the far end of a passage it was digging: it walked there, and
        // there the block underfoot came first again, back at the other end, so it walked to and fro breaking neither
        // (the keep, M-06a). Arrived is standing in the spot, as the plan reckons where it stands.
        if (walksWithoutBreak != walksLogged && (walksWithoutBreak == WALKS_LOGGED || walksWithoutBreak % (WALKS_LOGGED * 16) == 0)) {
            walksLogged = walksWithoutBreak;
            KindredMod.LOGGER.info("{} {}: {} walks to a break without one; going to {} from {} (walks {}), feet {} at {}, {}, {} on the ground {},"
                            + " last breaks {} then {} from {}, {} there {}, {} there {}", player.getName().getString(), blueprint.name(), walksWithoutBreak,
                    breakTarget, breakStance, breakWalks, feet, player.getX(), player.getY(), player.getZ(), player.isOnGround(),
                    breakToBefore, lastBreakTo, lastBreakStance, breakToBefore, there(world, breakToBefore), lastBreakTo, there(world, lastBreakTo));
        }
        if (breakTarget != null) {
            Pos target = breakTarget, from = breakStance;
            boolean there = !world.getBlockState(blockPos(target)).isAir();
            if (there && feet.equals(from) && player.isOnGround()) {
                breakTarget = breakStance = null;
                issuedFrom = from;
                return Optional.of(breakTask(target, feet, "The break it walked over to"));
            }
            // Counted as each walk there ends (below), not as it is asked for: the runtime asks again and again while a
            // walk is under way, and counted so, eight asks dropped the break before the walk arrived. Planned again from
            // there, the block under its feet came first, broken from the spot it had just left, and it walked between
            // the two to the end of a hideout's ticks (a full local suite, 5 November) (F-22c10).
            if (there && breakWalks <= 8) {
                return Optional.of(player.isOnGround() ? go(from, "To break " + target + " from " + feet + ", to stand at " + from)
                        : new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1", "landed", "true"), "Landing to break " + target));
            }
            breakTarget = breakStance = null;
        }
        var walkedTo = placeWalkedTo(player, site);
        // What it gave up on for now is still the build's: no prop or scaffold goes in its cells (E-70a1).
        var setAside = blocks.stream().filter(b -> givenUp.contains(b.at())).toList();
        var step = walkedTo != null ? walkedTo : ConstructionPlanner.next(wanted, clear, site, feet, items, scaffold, shunned,
                spareScaffold(player, wanted, site), setAside);
        logCannotPlaceYet(step, site, world);
        // A block with nothing to be set against but one it gave up on (a bed's foot over a floor plank an animal stood
        // in): that block is tried again now, a few times at most, rather than the bed left for good (E-70a1).
        if (step.kind() == ConstructionPlanner.Kind.BLOCKED && step.target() != null && step.reason().startsWith(ConstructionPlanner.WAITS_ON_SET_ASIDE)
                && givenUp.contains(step.target()) && setAsideRetries.merge(step.target(), 1, Integer::sum) <= SET_ASIDE_RETRIES) {
            givenUp.remove(step.target());
            refused.remove(step.target());
            wrong.remove(step.target());
            progress = blueprint.name() + ": once more at " + step.target() + ", which " + step.reason().substring(
                    step.reason().indexOf(" for ") + 5) + " waits on";
            return Optional.of(wait("Once more at a block another waits on"));
        }
        // Blocked high up its own scaffold, the ground beneath more than a drop down: down the column first, the block
        // underfoot dug out, before any walk off (a walk round, or one out to fetch what it lacks) that the navigator cannot
        // take from up there. In #123's CI (run 42758107947, the life-first cabin; and #113's, #117's and #119's) the builder,
        // four up its own column, had its plan come back "No way to reach minecraft:oak_stairs"; its walks over to the ground
        // were "no walkable route" eight times and the cabin stopped short of its roof (F-22c46).
        if (step.kind() == ConstructionPlanner.Kind.BLOCKED && player.isOnGround() && highOnItsScaffold(feet, site)) {
            Pos below = feet.down();
            progress = blueprint.name() + ": blocked up its scaffold, down it first";
            return Optional.of(downTheScaffold(player, feet, below));
        }
        if (supply != null && step.kind() != ConstructionPlanner.Kind.DONE) {
            var fetch = fetch(body, supply, wanted, site, step);
            if (fetch.isPresent()) {
                needsTask = fetch.get();
                var tally = ConstructionPlanner.progress(blocks, clear, site);
                progress = blueprint.name() + ": " + tally.placed() + "/" + tally.total() + " placed - " + needsNote;
                return fetch;
            }
            // Built all it can, and nothing it can do gets the rest: it ends there and says what the build still wants,
            // rather than wait on blocks that will not come.
            if (wanting != null && step.kind() == ConstructionPlanner.Kind.BLOCKED) {
                // Its storage only let be a while for want of a sight (E-75a) may well hold the rest: the build stays, and
                // the storage is tried once more when its while is up, before it ends without.
                if (supply.storage() != null && storageWalk.gaveUp() < 2
                        && storageWalk.aside(supply.storage(), player.getServerWorld().getTime())) {
                    var tally = ConstructionPlanner.progress(blocks, clear, site);
                    progress = blueprint.name() + ": " + tally.placed() + "/" + tally.total() + " placed - waiting to see into its storage again";
                    if (awaited == null) awaitedSince = player.getServerWorld().getTime();
                    awaited = supply.storage();
                    backWalks = 0;
                    return Optional.empty();
                }
                done = true;
                var tally = ConstructionPlanner.progress(blocks, clear, site);
                progress = blueprint.name() + ": built but for " + wanting + ", " + tally.placed() + "/" + tally.total() + " blocks";
                return Optional.empty();
            }
        }
        if (step.kind() == ConstructionPlanner.Kind.PLACE || step.kind() == ConstructionPlanner.Kind.BREAK
                || step.kind() == ConstructionPlanner.Kind.SUPPORT) issuedFrom = step.stance();
        var tally = ConstructionPlanner.progress(blocks, clear, site);
        progress = blueprint.name() + ": " + tally.placed() + "/" + tally.total() + " placed - " + step.reason();
        // Wanted elsewhere while on its own scaffold: down it first, digging out the block underfoot, as a player gets
        // off a pillar too high to jump from.
        Pos under = feet.down();
        boolean down = scaffold.contains(under) && site.cell(under).map(c -> c.kind() == BuildSite.Kind.SOLID).orElse(false) && (step.kind() == ConstructionPlanner.Kind.PLACE
                || step.kind() == ConstructionPlanner.Kind.SUPPORT
                || step.kind() == ConstructionPlanner.Kind.SCAFFOLD || step.kind() == ConstructionPlanner.Kind.BREAK) && !feet.equals(step.stance());
        // Still dropping onto the next block of it, the block underfoot just dug out: landed first, then on down. Planned
        // from mid-drop, the walk to the next spot set out from that block's top and left the rest of the column standing,
        // and stubs so left round a cell walled it in (#82: a seed cabin's roof and a spruce cabin's, in CI suites).
        if (down && !player.isOnGround() && ++airWaits <= 5) {
            progress = blueprint.name() + ": landing on its scaffold";
            return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1", "landed", "true"), "Landing on its scaffold"));
        }
        if (down && player.isOnGround()) return Optional.of(downTheScaffold(player, feet, under));
        // Down in a hollow below the build's floor, nothing of the build in reach and a walk round already failed: up out
        // of it first, as from a trip down for stone, by a route or by climbing. Fallen three blocks into a hollow beside
        // its cabin, its walks round to the last scaffold found "no walkable route" eight times and the build stopped (#82:
        // an oak cabin in CI 9). Not from within the build's own box: a hideout's room dug below its floor is the build.
        if (step.kind() == ConstructionPlanner.Kind.BLOCKED && supply != null && player.isOnGround() && overFailed >= 1 && feet.y() < siteFloor()
                && !inBox(feet)) {
            var out = backUp(body, supply);
            if (out.isPresent()) {
                progress = blueprint.name() + ": up out of the hollow to the build";
                return out;
            }
        }
        return switch (step.kind()) {
            case DONE -> {
                // What it gave up on as it went (a break refused while its own scaffold stood on the cell, a placement
                // refused while it stood in it) is tried once more when all else is built: what was in the way is
                // likely gone. A cabin's floor plank so left had kept a base unfinished until its retry five minutes on.
                // With something standing in a cell given up on, a few rounds, for it to move: a pen's gate, its last
                // block, was refused from six spots in one second with an animal in the gateway, tried once more at once,
                // and the pen given up at 23 of 24 (#359's CI, run 43729280146, chickens; #357's, the pigs on main).
                boolean standing = givenUp.stream().anyMatch(obstructed::contains);
                if (!givenUp.isEmpty() && givenUpRounds < (standing ? OBSTRUCTED_ROUNDS : 1) && tally.placed() < tally.total()) {
                    givenUpRounds++;
                    // The spots it was refused from were not the trouble, the animal was: each round may use them again.
                    // Kept, they ran out round the gate in a few rounds, and the plan was "No way to reach" it, waited on for good.
                    if (standing) shunned.clear();
                    givenUp.clear();
                    refused.clear();
                    wrong.clear();
                    progress = blueprint.name() + ": " + tally.placed() + "/" + tally.total() + " placed - once more at what it gave up on";
                    yield Optional.of(wait("Once more at what it gave up on"));
                }
                done = true;
                complete = tally.placed() == tally.total();
                progress = blueprint.name() + ": built, " + tally.placed() + "/" + tally.total() + " blocks"
                        + (tally.unsupported().isEmpty() ? "" : ", without " + String.join(", ", tally.unsupported()));
                yield Optional.empty();
            }
            // Out of reach from here of something it can see: over to it, by the navigator's own way, to plan again
            // from beside it. Anything else is waited out.
            // Over to the ground beside it, never onto the build itself (a walk to a roof's cell walks onto the roof); and
            // stuck up on the build, back down to the ground beside it.
            // In the air (just down off its scaffold), it lands first: every route looked for from mid-fall was "no
            // walkable route", and eight in a row within a second stopped a cabin short of its roof (a seed fixture,
            // and the nine by seven cabin in full run 19).
            case BLOCKED -> !player.isOnGround() && ++airWaits <= 5 ? Optional.of(landing("Landing first"))
                    // Walks round failing from up on a block that is none of the build's (a scaffold's foot it lost count
                    // of, a pillar's): off it, the block underfoot dug out, as a player steps off a stray block (#82).
                    // Or straight away when what it cannot reach is its own scaffold right under it, in the column it stands
                    // on, with an untracked block between: no walk round is asked for there, so none fails, and a cabin's
                    // player stood on such a column waiting for 42 seconds, 197 times, till night took it to bed and the
                    // roof ran into a third night (main's CI on fc38c94) (F-22c20).
                    : (overFailed >= 2 || under(step, feet)) && player.isOnGround() && offPlan(feet.down(), world) ? Optional.of(new PortalRunCampaign.Task("native_break",
                            Map.of("x", str(feet.down().x()), "y", str(feet.down().y()), "z", str(feet.down().z()), "collect", "true", "underfoot", "true", "building", "true"),
                            "Off what it stands on"))
                    : step.target() != null && flat(feet, step.target()) > 9 && !up(feet)
                    ? Optional.of(outside(groundBeside(step.target(), world, overFailed), step.reason() + OVER + feet))
                    : step.target() != null && up(feet) && !scaffold.contains(feet.down())
                    ? Optional.of(outside(groundBeside(feet, world), step.reason() + "; down off the build first"))
                    : outOfReachTwice(step, tally, player.isOnGround())
                    ? Optional.empty()
                    : Optional.of(wait(step.reason() + " (standing at " + feet + ")"));
            case BREAK -> {
                // Its own scaffold's block in the column it stands on, wanted gone: dug out from on top, the block underfoot
                // first, never a walk to the ground beside from up a pillar it cannot step down from. Asked for such a
                // walk, eight in a row found "no walkable route" and stopped a cabin with all its blocks placed (#82; suite
                // run 49, and runs 22 and 48 before it).
                if (scaffold.contains(step.target()) && step.target().x() == feet.x() && step.target().z() == feet.z() && step.target().y() < feet.y()) {
                    if (!player.isOnGround()) yield Optional.of(landing("Landing first"));
                    yield Optional.of(downTheScaffold(player, feet, under));
                }
                // Planned again for the block it set out for two walks ago, another between: it walks to and fro (two
                // blocks of a hideout's floor, each to be broken from on top of the other, 1,231 walks each way to the end
                // of its ticks, 5 November). It breaks the one it walked over for, from the spot it walked to for it, as
                // a placement does (F-22c10).
                if (step.target().equals(breakToBefore) && lastBreakTo != null && feet.equals(lastBreakStance) && player.isOnGround()
                        && !world.getBlockState(blockPos(lastBreakTo)).isAir()) {
                    Pos walkedFor = lastBreakTo;
                    lastBreakTo = breakToBefore = lastBreakStance = null;
                    issuedFrom = feet;
                    yield Optional.of(breakTask(walkedFor, feet, "The break it had walked over for"));
                }
                if (!step.target().equals(lastBreakTo)) {
                    breakToBefore = lastBreakTo;
                    lastBreakTo = step.target();
                    lastBreakStance = step.stance();
                }
                if (!at(player, step.stance())) {
                    breakTarget = step.target();
                    breakStance = step.stance();
                    breakWalks = 0;
                    yield Optional.of(go(step.stance(), "To break " + step.target() + " from " + feet + ", to stand at " + step.stance()));
                }
                yield Optional.of(breakTask(step.target(), feet, step.reason()));
            }
            case SCAFFOLD -> {
                if (!at(player, step.stance())) yield Optional.of(go(step.stance(), "To the foot of a scaffold from " + feet));
                column = step.stance();
                columnTop = step.stance().y() + step.height();
                yield next(body);
            }
            case SUPPORT -> {
                if (!at(player, step.stance())) yield Optional.of(go(step.stance(), "To a spot to prop " + step.target() + " from " + feet));
                int slot = scaffoldSlot(player, wanted, site);
                if (slot < 0) yield Optional.of(wait("No blocks to spare for a prop"));
                if (slot >= 9) yield Optional.of(swap(player, slot, "Ready a block for a prop"));
                yield Optional.of(new PortalRunCampaign.Task("native_place", Map.of("x", str(step.target().x()), "y", str(step.target().y()),
                        "z", str(step.target().z()), "side", step.face().id(), "slot", str(slot),
                        "yaw", String.format(Locale.ROOT, "%.3f", step.yaw()), "pitch", String.format(Locale.ROOT, "%.3f", step.pitch()),
                        "hit", String.format(Locale.ROOT, "%.4f,%.4f,%.4f", step.hit()[0], step.hit()[1], step.hit()[2])),
                        PROP + step.target()));
            }
            case PLACE -> {
                // The placement the guard below chose, while it stands where it chose it and the block is still to go:
                // the runtime may ask for the next step again before that placement starts, and planned afresh, with the
                // guard's record cleared, it walked away again. A hideout walked between two spots 1,700 times, each
                // to place a block from the other, 266 of 345 placed (CI on PR #25, b3f1590) (F-22c15).
                if (heldPlace != null) {
                    var held = heldPlace;
                    boolean done = site.cell(held.target()).map(c -> c.state() != null && c.state().sameAs(held.spec())).orElse(false);
                    if (done || !player.isOnGround() || !standing(player).equals(held.stance())) heldPlace = null;
                    else yield placeTask(player, held);
                }
                // Planned again for the block it walked over for two walks ago, another between, and standing in the spot
                // it walked to for the one between: that one is placed from here. Committed to the block planned again, it
                // was never "at" that block's spot on arriving, and it walked between the two, 1,104 walks each way, a
                // farm ward 195 of 480 placed at the end of its ticks (CI, PR #25) (F-22c10). The walks are those that ended
                // (F-22c201): see placeWalks.
                var between = player.isOnGround() ? placeWalks.between(step.target(), standing(player)) : null;
                if (between != null && !site.cell(between.target()).map(c -> c.state() != null && c.state().sameAs(between.spec())).orElse(false)) {
                    KindredMod.LOGGER.info("F-22c201: {} walked to and fro for {} and {}: places {} from where it stands", player.getName().getString(),
                            step.target(), between.target(), between.target());
                    placeWalks.clear();
                    lastStance = null;
                    stanceWalks = 0;
                    heldPlace = between;
                    yield placeTask(player, between);
                }
                // Walked to the same spot three times over, its feet in that spot's own block but never standing just
                // there (on a stair it had just placed, the walk called it there and the runner did not, 7040 times, in
                // the hall): placed from where it stands, the placement aimed from its own eyes. Short of the block, it
                // walks on as before.
                boolean walkedThere = step.stance().equals(lastStance) && stanceWalks >= 3 && player.isOnGround()
                        && standing(player).equals(step.stance());
                if (!walkedThere && !at(player, step.stance())) {
                    // Walked to the same spot a dozen times and never there by the plan's reckoning (the hut's last
                    // stair from its scaffold, in a suite run): that spot is avoided until the build gets on, and
                    // another found to place from.
                    if (step.stance().equals(lastStance) && stanceWalks > WALKS_TO_A_SPOT) {
                        shunned.add(step.stance());
                        stanceWalks = 0;
                        lastStance = null;
                        yield Optional.of(wait("Another spot to place " + shortName(step.spec()) + " from, not " + step.stance()));
                    }
                    // The walk's own step, kept by its label until the walk that runs ends (taskFinished): nothing of the
                    // record changes on asking, as the runtime may ask again and again, in mid-walk too (F-22c201).
                    var walk = go(step.stance(), "To " + step.stance() + " to place " + shortName(step.spec()) + " at " + step.target() + " from " + feet);
                    if (placeWalkSteps.size() >= 64) placeWalkSteps.clear();
                    placeWalkSteps.put(walk.label(), step);
                    yield Optional.of(walk);
                }
                lastStance = null;
                stanceWalks = 0;
                yield placeTask(player, step);
            }
        };
    }

    /** The placement of {@code step} from where it stands: its block readied in hand first. */
    private Optional<PortalRunCampaign.Task> placeTask(ServerPlayerEntity player, ConstructionPlanner.Step step) {
        Item item = Registries.ITEM.get(Identifier.of(step.item()));
        int slot = slotOf(player, item);
        if (slot < 0) return Optional.of(wait("No " + shortName(step.spec()) + " in hand"));
        if (slot >= 9) return Optional.of(swap(player, slot, "Ready " + shortName(step.spec())));
        return Optional.of(new PortalRunCampaign.Task("native_place", Map.of("x", str(step.target().x()), "y", str(step.target().y()),
                "z", str(step.target().z()), "side", step.face().id(), "slot", str(slot),
                "yaw", String.format(Locale.ROOT, "%.3f", step.yaw()), "pitch", String.format(Locale.ROOT, "%.3f", step.pitch()),
                "hit", String.format(Locale.ROOT, "%.4f,%.4f,%.4f", step.hit()[0], step.hit()[1], step.hit()[2])),
                "Place " + shortName(step.spec()) + " at " + step.target()));
    }

    /** The build's needs this pass, as a task, or empty to go on building. */
    private Optional<PortalRunCampaign.Task> fetch(NativePlayerBody body, Supply supply, List<Blueprint.Block> wanted, BuildSite site,
                                                   ConstructionPlanner.Step step) {
        var player = body.entity();
        var held = counts(player);
        var bill = dev.kindred.core.construction.BillOfMaterials.of(wanted, site, held);
        wanting = null;
        if (bill.missing().isEmpty()) {
            needs.allInHand();
            needsNote = "";
            return Optional.empty();
        }
        String missing = bill.missing().entrySet().stream().map(e -> e.getValue() + " " + shortName(e.getKey()))
                .collect(java.util.stream.Collectors.joining(", "));
        // A drop of what it is short of lying in sight close by, its own not picked up (a block it dug out, whose drop
        // landed out of its reach): picked up first, once each, before it fetches, gathers or crafts any. On #101's CI a
        // pasture doorway's shut stopped a plank short, "Nothing in hand to place", for good (F-22c44).
        for (var item : bill.missing().keySet()) {
            if (item.endsWith("_wool")) continue;
            var lying = pickUp(player, Registries.ITEM.get(Identifier.of(item)), 1);
            if (lying.isPresent()) return lying;
        }
        boolean placeable = step.kind() == ConstructionPlanner.Kind.PLACE || step.kind() == ConstructionPlanner.Kind.SUPPORT
                || step.kind() == ConstructionPlanner.Kind.BREAK || step.kind() == ConstructionPlanner.Kind.SCAFFOLD;
        Map<String, Integer> stored = Map.of();
        boolean near = false;
        if (supply.storage() != null && player.getServerWorld().isChunkLoaded(supply.storage())
                && player.getServerWorld().getBlockEntity(supply.storage()) instanceof Inventory chest
                && player.getBlockPos().getSquaredDistance(supply.storage()) <= 64 * 64
                && !storageWalk.aside(supply.storage(), player.getServerWorld().getTime())) { // Not one it can't see (E-75a).
            stored = contents(chest);
            near = player.getBlockPos().getSquaredDistance(supply.storage()) <= STORAGE_NEAR * STORAGE_NEAR;
        }
        boolean pickaxe = false;
        for (int s = 0; s < 36; s++) if (player.getInventory().getStack(s).isIn(net.minecraft.registry.tag.ItemTags.PICKAXES)) pickaxe = true;
        boolean wasOnTrip = needs.onTrip();
        var next = needs.next(bill.needed(), held, placeable, stored, near, wood(), pickaxe);
        if (!wasOnTrip && needs.onTrip()) {
            trips++;
            looks = 0;
            logsExplained = false;
            KindredMod.LOGGER.info("Build {}: out for the rest of the build, trip {}: {}", blueprint.name(), trips, bill.missing());
        }
        switch (next) {
            case BuildNeeds.Step.Build b -> {
                needsNote = needs.onTrip() ? needsNote : "";
                return Optional.empty();
            }
            case BuildNeeds.Step.Take t -> {
                var first = t.items().entrySet().iterator().next();
                needsNote = t.why() + ": " + first.getValue() + " " + shortName(first.getKey());
                Vec3d centre = Vec3d.ofCenter(supply.storage());
                if (player.getEyePos().squaredDistanceTo(centre) > 4.2 * 4.2) return Optional.of(near(pos(supply.storage()), "To its storage for " + shortName(first.getKey())));
                // In reach and out of sight (E-75a): a step to see it; with nowhere to, the storage is let be and what it wants
                // is got another way.
                if (!body.seesBlock(supply.storage())) {
                    var stand = storageWalk.next(player, supply.storage(), player.getServerWorld().getTime());
                    if (stand.isPresent()) {
                        progress = blueprint.name() + ": to see its storage";
                        return Optional.of(new PortalRunCampaign.Task("native_goto", SightWalk.to(stand.get()), "To see its storage"));
                    }
                    needsNote = "cannot see into its storage: " + storageWalk.why();
                    return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), PAUSE));
                }
                storageWalk.seen(supply.storage());
                return Optional.of(new PortalRunCampaign.Task("native_take", Map.of("item", first.getKey(), "count", str(first.getValue())),
                        "Take " + first.getValue() + " " + shortName(first.getKey()) + " from its storage"));
            }
            case BuildNeeds.Step.Craft c -> {
                needsNote = c.why() + ": " + shortName(c.recipe().item());
                return supply.campaign().craftAtTable(body, Identifier.of(c.recipe().item()).getPath());
            }
            case BuildNeeds.Step.Gather g -> {
                needsNote = g.why() + " (" + g.count() + ")";
                if (g.item().endsWith("_wool")) return wool(body, supply, g.item(), missing);
                var kind = g.item().endsWith("_log") ? WorldKnowledge.Kind.LOG : WorldKnowledge.Kind.STONE;
                String what = kind == WorldKnowledge.Kind.LOG ? "logs" : "stone";
                // Stone as the goal gets it: close by, else a staircase down, begun off the build's site.
                if (kind == WorldKnowledge.Kind.STONE) {
                    Pos feet = pos(player.getBlockPos());
                    // The walk off its site digs and pillars nothing, and from the foot of a shaft it never began, asked 39,031
                    // times in one game. Only where it has just failed, from this very cell below the floor, out first by
                    // a way that may dig (E-08c1); climbed for every hollow, a builder went back to its build between blocks.
                    if (nearSite(feet) && feet.y() < siteFloor() && feet.equals(offWalkFailedFrom)) {
                        var out = backUp(body, supply);
                        if (out.isPresent()) {
                            KindredMod.LOGGER.info("Build {}: climbing out after a failed walk off its site (E-08c1)", blueprint.name());
                            needsNote = "Out of the ground for " + what;
                            return out;
                        }
                    }
                    if (nearSite(feet)) {
                        offWalkFrom = feet;
                        return Optional.of(near(offSite(feet), OFF_TO_DIG));
                    }
                    // Down to a fixed depth under the floor, then along it: not deeper each time it runs out in sight.
                    // Never the steps it stood on going down: they are its way back up.
                    if (feet.y() < siteFloor()) stood.add(feet.down());
                    var dig = supply.campaign().stoneFor(body, siteFloor() - STONE_DEPTH, p -> !onSite(pos(p)) && !stood.contains(pos(p)));
                    // No way on from here, every stone in sight walled off from walking and every step down refused: a
                    // tunnel straight on away from the site, else a wait for the spots it set aside to come free, before
                    // the build ends without its stone (a cabin ended so with 61 of its 62 cobblestone in hand).
                    if (dig.isEmpty() && feet.y() < siteFloor()) {
                        onSite(feet);
                        int dx = feet.x() - (box[0] + box[3]) / 2, dz = feet.z() - (box[2] + box[5]) / 2;
                        Direction away = Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? Direction.EAST : Direction.WEST) : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
                        dig = supply.campaign().tunnelAlong(body, away, "Dig for stone");
                    }
                    if (dig.isEmpty() && ++stoneWaits < STONE_WAITS) {
                        needsNote = "Finding a way on to stone";
                        return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), "Finding a way on to stone"));
                    }
                    if (dig.isPresent()) stoneWaits = 0;
                    if (dig.isEmpty()) {
                        needsNote = "No way to stone from here for the rest of the build";
                        wanting = missing;
                    }
                    return dig;
                }
                // Trees are found from the ground: up out of where it dug for stone first.
                if (feet(player).y() < siteFloor()) {
                    var out = backUp(body, supply);
                    if (out.isPresent()) {
                        belowWaits = 0;
                        needsNote = "Out of the ground for " + what;
                        return out;
                    }
                    // A way up refused for now (a step that did not land is set aside a while): it waits and tries
                    // again, rather than end the build for want of trees it cannot see from below.
                    if (++belowWaits < BELOW_WAITS) {
                        needsNote = "Finding a way up for " + what;
                        return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), "Finding a way up for " + what));
                    }
                }
                // Logs of its own wood: a cherry build is not made of the oak beside it (E-29a).
                String log = g.item();
                var world = player.getServerWorld();
                var task = supply.campaign().gather(body, kind, 64, what, p -> !onSite(pos(p)) && (kind != WorldKnowledge.Kind.LOG
                        || net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(p).getBlock()).toString().equals(log)));
                // Diagnostic only, once a trip: none of the logs it knows would do, and why each was passed over.
                if (task.isEmpty() && kind == WorldKnowledge.Kind.LOG && !logsExplained) {
                    logsExplained = supply.campaign().knownLogsKeptOut(body, 64, p -> onSite(pos(p)) ? "on its site"
                            : !net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(p).getBlock()).toString().equals(log)
                            ? "not its wood (" + net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(p).getBlock()) + ")" : null,
                            "Build " + blueprint.name() + ", trip " + trips + ", for " + log);
                }
                // None in sight: out over the ground to look, a few times, before the build ends without them.
                if (task.isEmpty() && looks < LOOKS) {
                    task = supply.campaign().lookFor(body, what);
                    if (task.isPresent()) needsNote = "Looking for " + what + " for the rest of the build";
                }
                if (task.isEmpty()) {
                    needsNote = "No " + shortName(g.item()) + " in sight for the rest of the build";
                    wanting = missing;
                }
                return task;
            }
            case BuildNeeds.Step.Short shortOf -> {
                needsNote = shortOf.why();
                wanting = missing;
                return Optional.empty();
            }
        }
    }

    /** How often it has gone for each drop of wool, walked or waited, which it lets go after a few (one that keeps drifting off). */
    private final Map<java.util.UUID, Integer> woolWalks = new HashMap<>();
    /** The drop of wool its last pick-up went for, and that pick-up's label: counted in {@link #woolWalks} once it ends. */
    private java.util.UUID woolFor;
    private String woolLabel;
    /**
     * Whose walk the last pick-up was, and how often a walk for each block's drop ended short of it, out of the player's
     * reach, with the drop still lying (F-22c112): such a walk is not counted against the drop, up to {@link #SHORT_ENDS}
     * times. Wool keeps its six walks as they were.
     */
    private java.util.UUID woolBy;
    /** The walks the last pick-up allowed its drop: one for a block's drop, six for wool's, which is left as it was. */
    private int woolTimes;
    private final Map<java.util.UUID, Integer> shortEnds = new HashMap<>();
    /** How many walks for one drop may end short of it, the drop still lying out of reach, before they count against it. */
    static final int SHORT_ENDS = 3;

    /**
     * Wool for the build (a trading hall's beds, E-45d), as players get it: what has dropped picked up first; a sheep of
     * its colour sheared with shears it holds, which drops one to three and grows it again, shears made first from iron
     * it can spare; else a sheep of its colour hunted, one wool a sheep, never one of its ranch's or one named. None in
     * sight: out over the ground to look, a few times, before the build ends without it.
     */
    /**
     * A walk to (or a moment beside) the nearest drop of {@code item} in sight within twelve blocks, each drop walked to
     * {@code times} at most; empty when there is none to go for.
     */
    private Optional<PortalRunCampaign.Task> pickUp(ServerPlayerEntity player, Item item, int times) {
        String name = shortName(Registries.ITEM.getId(item).toString());
        var drops = player.getServerWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, player.getBoundingBox().expand(12, 4, 12),
                drop -> drop.isAlive() && drop.getStack().isOf(item) && woolWalks.getOrDefault(drop.getUuid(), 0) < times && player.canSee(drop));
        if (drops.isEmpty()) return Optional.empty();
        var drop = drops.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElseThrow();
        needsNote = "Picking up " + name + " for the rest of the build";
        // Counted once the wait or walk has ended, not here: the plan is asked for its next step again and again while
        // one runs, and a count kept here passed six in a wait for a drop to land, which was then let lie (on CI on
        // #12, short of the beds' wool after all nine sheep were shorn).
        woolFor = drop.getUuid();
        woolBy = player.getUuid();
        woolTimes = times;
        woolLabel = "Pick up " + name;
        // Beside it already: a moment for it, as a drop is not picked up in its first half second. Still falling: a
        // moment for it to land, a walk to a block in the air being no walk at all.
        if (player.getBoundingBox().expand(1, 0.5, 1).intersects(drop.getBoundingBox()) || !drop.isOnGround()) {
            return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), woolLabel));
        }
        return Optional.of(PortalRunCampaign.go(drop.getBlockPos(), 0.6, false, woolLabel));
    }

    private Optional<PortalRunCampaign.Task> wool(NativePlayerBody body, Supply supply, String wool, String missing) {
        var player = body.entity();
        var world = player.getServerWorld();
        Item item = Registries.ITEM.get(Identifier.of(wool));
        var colour = net.minecraft.util.DyeColor.byName(Identifier.of(wool).getPath().replace("_wool", ""), null);
        if (colour == null) {
            needsNote = "No way to " + shortName(wool) + " for the rest of the build";
            wanting = missing;
            return Optional.empty();
        }
        var picking = pickUp(player, item, 6);
        if (picking.isPresent()) return picking;
        int shears = -1;
        for (int s = 0; s < 36 && shears < 0; s++) if (player.getInventory().getStack(s).isOf(Items.SHEARS)) shears = s;
        if (shears < 0 && player.getInventory().count(Items.IRON_INGOT) - supply.ironKept() >= 2) {
            var make = supply.campaign().craft(body, "shears");
            if (make.isPresent()) {
                needsNote = "Making shears for " + shortName(wool);
                return make;
            }
        }
        boolean shearing = shears >= 0;
        var sheep = world.getEntitiesByClass(net.minecraft.entity.passive.SheepEntity.class, player.getBoundingBox().expand(24, 8, 24),
                s -> s.isAlive() && !s.isBaby() && s.getColor() == colour && player.canSee(s)
                        && (shearing ? s.isShearable() : !s.isSheared() && !s.hasCustomName() && !supply.spare().test(s)));
        if (!sheep.isEmpty()) {
            var nearest = sheep.stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElseThrow();
            if (shearing) {
                needsNote = "Shearing sheep for " + shortName(wool);
                if (shears >= 9) return Optional.of(new PortalRunCampaign.Task("native_swap", Map.of("source", str(shears), "target", "8"), "Shears to hand"));
                if (!player.canInteractWithEntity(nearest, 0)) return Optional.of(PortalRunCampaign.go(nearest.getBlockPos(), 2.0, false, "Approach a sheep to shear"));
                return Optional.of(new PortalRunCampaign.Task("native_shear", Map.of("target", nearest.getUuid().toString(), "slot", str(shears)), "Shear a sheep"));
            }
            needsNote = "Hunting sheep for " + shortName(wool);
            return Optional.of(supply.campaign().strikeOrApproach(player, nearest, "Hunt a sheep for its wool", "Approach a sheep for its wool"));
        }
        if (looks < LOOKS) {
            var look = supply.campaign().lookFor(body, "sheep");
            if (look.isPresent()) {
                needsNote = "Looking for sheep for the rest of the build";
                return look;
            }
        }
        needsNote = "No sheep in sight for the rest of the build";
        wanting = missing;
        return Optional.empty();
    }

    /** The wood the build is mostly made of, for recipes that take any planks; oak if none. */
    private String wood() {
        var count = new HashMap<String, Integer>();
        for (var b : blocks) {
            String id = b.spec().block().substring(b.spec().block().indexOf(':') + 1);
            for (String w : BuildNeeds.WOODS) if (id.startsWith(w + "_")) count.merge(w, 1, Integer::sum);
        }
        return count.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("oak");
    }

    private static Map<String, Integer> contents(Inventory chest) {
        var counts = new HashMap<String, Integer>();
        for (int slot = 0; slot < chest.size(); slot++) {
            ItemStack stack = chest.getStack(slot);
            if (!stack.isEmpty()) counts.merge(Registries.ITEM.getId(stack.getItem()).toString(), stack.getCount(), Integer::sum);
        }
        return counts;
    }

    /**
     * A task the runner gave has ended: a placement in the wrong state is counted, and after {@link #TRIES} the block is
     * given up on (the planner breaks it and places it again until then, as anything else in a target's way).
     */
    void finished(PortalRunCampaign.Task task, boolean completed, String reason, ServerWorld world) {
        if (woolFor != null && task.label().equals(woolLabel)) {
            // A walk counts against the drop it went for when it failed, or ended with the drop gone or within the player's
            // reach. One that completed short of it, the drop still lying out of reach, does not, up to SHORT_ENDS times
            // (F-22c112): the navigator ends a walk to a drop's block well short of it (1.8 to 4.2 blocks on the trading
            // hall's wool), and a block's drop, allowed one walk, was then never gone for again, its build a block short.
            var lying = world.getEntity(woolFor) instanceof net.minecraft.entity.ItemEntity drop && drop.isAlive() ? drop : null;
            var by = woolBy == null ? null : world.getPlayerByUuid(woolBy);
            boolean outOfReach = woolTimes == 1 && completed && lying != null && by != null && !by.getBoundingBox().expand(1, 0.5, 1).intersects(lying.getBoundingBox());
            int shorts = outOfReach ? shortEnds.merge(woolFor, 1, Integer::sum) : 0;
            if (outOfReach && shorts <= SHORT_ENDS) {
                KindredMod.LOGGER.info("Build {}: {} ended {} short of the drop it went for, out of reach; not counted against it ({} of {}) (F-22c112)",
                        blueprint.name(), woolLabel, String.format(java.util.Locale.ROOT, "%.2f", Math.sqrt(by.squaredDistanceTo(lying))), shorts, SHORT_ENDS);
            } else {
                woolWalks.merge(woolFor, 1, Integer::sum);
            }
            woolFor = null;
        }
        // A step for the build's needs is no placement: the run's own gathering keeps account of those that fail.
        if (needsTask(task)) {
            needsTask = null;
            if ("native_goto".equals(task.skill()) && task.label().startsWith("Explore")) looks++;
            // Only a walk that found no way: one broken off by a threat or a meal also ends not completed (E-08c1).
            if (OFF_TO_DIG.equals(task.label())) {
                if (completed) offWalkFailedFrom = null;
                else if (reason.contains("No walkable route")) offWalkFailedFrom = offWalkFrom;
            }
            if (completed) failures = 0;
            return;
        }
        if (PAUSE.equals(task.label())) return;
        if ("native_place".equals(task.skill())) heldPlace = null; // Made or not, the held placement has had its go.
        // A walk to a spot to place from is counted when it ends, not when it is asked for: the runtime may ask for the
        // next step more than once before it sets out, and a count kept there passed a dozen in two walks, in the farm
        // ward's first course, and gave up every spot round a block it could reach.
        // A walk to a break that found no way there lets the break go, to be planned again from where it is: kept, the
        // same walk was asked for again, and eight such failures in a row stopped a hideout at its first steps (F-22c10).
        if ("native_break".equals(task.skill()) && completed) walksWithoutBreak = 0;
        // A block broken or placed since: the next "out of reach to take down" counts as the first again. Coming down its own
        // column, a plan made mid-descent called the top below out of reach twice running, the break between them under
        // way, and ended a seed cabin with that scaffold left standing (F-22c47's class run).
        if (completed && ("native_break".equals(task.skill()) || "native_place".equals(task.skill()) || "native_pillar".equals(task.skill()))) {
            outOfReachTop = null;
        }
        if ("native_goto".equals(task.skill()) && task.label().startsWith("To break ")) {
            breakWalks++;
            if (completed) walksWithoutBreak++;
            if (!completed) breakTarget = breakStance = null;
        }
        if ("native_goto".equals(task.skill()) && task.label().startsWith("To ") && task.label().contains(" to place ")) {
            Pos to = new Pos(Integer.parseInt(task.args().get("x")), Integer.parseInt(task.args().get("y")), Integer.parseInt(task.args().get("z")));
            stanceWalks = to.equals(lastStance) ? stanceWalks + 1 : 1;
            lastStance = to;
            // The walk that ran, ended: told to the to-and-fro record now, with its own step (F-22c201). A walk back for
            // the block it walked for two walks ago, another between, is committed to: there it places it, as planned
            // when it set out. Committed to every placement walked to, the keep's last roof blocks, and a cabin's, came
            // to be left where no scaffold reached them.
            var walked = placeWalkSteps.get(task.label());
            placeWalkSteps.clear();
            if (walked != null) {
                if (placeWalks.walkedBefore(walked.target())) placeStep = walked;
                placeWalks.walked(walked.target(), walked.stance(), walked);
            }
        }
        if ("native_goto".equals(task.skill()) && task.label().contains(OVER)) overFailed = completed ? 0 : overFailed + 1;
        if ("native_goto".equals(task.skill()) && !completed && task.label().startsWith("To ") && reason.contains("No walkable route")
                && routeLogs < ROUTE_LOGS) {
            routeLogs++;
            logPlannedRoute(task, world);
        }
        // A break refused for nothing solid there is a block already gone, as the step wanted: no failure, and no longer
        // its scaffold. Counted as one, a cabin taking its scaffold down stopped short with eight in a row, "Down the
        // scaffold: Nothing solid to break" (CI run 384, and a full local suite on 5 November) (F-22c9).
        // Eight such in a row count as failures again, so that a plan that keeps asking for it still stops.
        boolean gone = "native_break".equals(task.skill()) && !completed && reason.contains("Nothing solid to break") && ++goneInARow <= STUCK;
        if (!gone && completed) goneInARow = 0;
        if (gone) {
            scaffold.remove(new Pos(Integer.parseInt(task.args().get("x")), Integer.parseInt(task.args().get("y")), Integer.parseInt(task.args().get("z"))));
            pause = true;
            return;
        }
        if (completed) {
            failures = 0;
        } else if (!"native_wait".equals(task.skill())) {
            failures++;
            pause = true;
            // With the cell it was at, which a label such as "Down the scaffold" does not name (F-22c1's diagnostics).
            lastFailure = task.label() + (task.args().containsKey("x") && !task.label().contains(" at ")
                    ? " at " + task.args().get("x") + ", " + task.args().get("y") + ", " + task.args().get("z") : "")
                    + (reason.isEmpty() ? "" : ": " + reason);
        }
        boolean placing = "native_place".equals(task.skill()), breaking = "native_break".equals(task.skill());
        boolean pillar = "native_pillar".equals(task.skill());
        if (!placing && !breaking && !pillar) return;
        Pos at = new Pos(Integer.parseInt(task.args().get("x")), Integer.parseInt(task.args().get("y")), Integer.parseInt(task.args().get("z")));
        if (pillar) {
            // The block it jumped and put under its feet, on a scaffold of the build's own: not a pillar a route out of
            // where it dug for stone put up, however often the build planned again while that ran.
            if (completed && UP_THE_SCAFFOLD.equals(task.label())) scaffold.add(at);
            return;
        }
        boolean staleRetried = placing && !completed
                && staleRetry.refused(blockPos(at).asLong(), reason, world.getTime()) == StaleRetry.Verdict.RETRY;
        if (completed) {
            shunned.clear();
            if (placing) staleRetry.completed(blockPos(at).asLong());
        } else if (!staleRetried && issuedFrom != null && !"Down the scaffold".equals(task.label())) shunned.add(issuedFrom);
        // A prop is scaffolding once it stands, as the task it was placed by says (re-planning may run before this does).
        if (placing && task.label().startsWith(PROP)) {
            if (completed) scaffold.add(at);
            return;
        }
        if (breaking) {
            if (completed) scaffold.remove(at);
            // A block in the build's place that may not be broken (a container placed in another state) is left as it is,
            // rather than refused again between every placement.
            else if (refused.merge(at, 1, Integer::sum) >= 3) givenUp.add(at);
            return;
        }
        // A block whose placement is refused again and again (the server's policy, another's claim) is left.
        if (!completed) {
            if (staleRetried) {
                KindredMod.LOGGER.info("Build {}: {} refused with nothing placed, its inventory changed meanwhile; tried again (F-25c4eg)",
                        blueprint.name(), task.label());
                return;
            }
            // Something standing in the cell, which no block goes into: named. An animal or another mob there is waited
            // out at the end (see DONE); a player there (its own body, a stance off the middle) is only named.
            var in = world.getOtherEntities(null, new net.minecraft.util.math.Box(blockPos(at)),
                    e -> !e.isSpectator() && (e instanceof net.minecraft.entity.LivingEntity living ? living.isAlive() : e.isCollidable()));
            if (!in.isEmpty()) {
                boolean mob = in.stream().anyMatch(e -> !(e instanceof net.minecraft.entity.player.PlayerEntity));
                if (mob) obstructed.add(at);
                KindredMod.LOGGER.info("Build {}: {} refused with {} in the cell", blueprint.name(), task.label(),
                        in.stream().map(e -> e instanceof net.minecraft.entity.player.PlayerEntity p ? "the player " + p.getName().getString()
                                : Registries.ENTITY_TYPE.getId(e.getType()).toString()).distinct().toList());
            }
            if (refused.merge(at, 1, Integer::sum) >= 3) givenUp.add(at);
            return;
        }
        var want = blocks.stream().filter(b -> b.at().equals(at)).findFirst();
        if (want.isEmpty()) return;
        var got = spec(world.getBlockState(blockPos(at)));
        if (got.sameAs(want.get().spec())) return;
        int count = wrong.merge(at, 1, Integer::sum);
        KindredMod.LOGGER.info("Build {}: {} came out as {} rather than {} ({} of {})", blueprint.name(), at, got, want.get().spec(), count, TRIES);
        if (count >= TRIES) givenUp.add(at);
    }

    /** What the world holds round the build, cell by cell, as the planner wants it. */
    BuildSite snapshot(ServerWorld world) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (var b : blocks) {
            minX = Math.min(minX, b.at().x()); minY = Math.min(minY, b.at().y()); minZ = Math.min(minZ, b.at().z());
            maxX = Math.max(maxX, b.at().x()); maxY = Math.max(maxY, b.at().y()); maxZ = Math.max(maxZ, b.at().z());
        }
        var cells = new HashMap<Pos, BuildSite.Cell>();
        var mutable = new BlockPos.Mutable();
        for (int x = minX - MARGIN; x <= maxX + MARGIN; x++) for (int z = minZ - MARGIN; z <= maxZ + MARGIN; z++) {
            if (!world.isChunkLoaded(mutable.set(x, minY, z))) continue;
            for (int y = minY - 4; y <= maxY + MARGIN; y++) {
                mutable.set(x, y, z);
                cells.put(new Pos(x, y, z), cell(world, mutable));
            }
        }
        return new BuildSite(cells);
    }

    /**
     * What a block in the world is to the build: air, danger, a filled container not to touch, or something
     * to replace, pass through or stand on.
     */
    static BuildSite.Cell cell(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) return BuildSite.Cell.AIR;
        var spec = spec(state);
        if (state.getFluidState().isIn(FluidTags.LAVA) || state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE)) {
            return new BuildSite.Cell(BuildSite.Kind.DANGER, spec, false);
        }
        BlockEntity entity = world.getBlockEntity(pos);
        if (entity instanceof Inventory inventory && !inventory.isEmpty()) return new BuildSite.Cell(BuildSite.Kind.PROTECTED, spec, false);
        if (state.isReplaceable()) return new BuildSite.Cell(BuildSite.Kind.REPLACEABLE, spec, false);
        var shape = state.getCollisionShape(world, pos);
        if (shape.isEmpty()) return new BuildSite.Cell(BuildSite.Kind.PASSABLE, spec, false);
        return new BuildSite.Cell(BuildSite.Kind.SOLID, spec, state.isSideSolidFullSquare(world, pos, Direction.UP));
    }

    /** A block as the plans write it, with its state. */
    static BlockSpec spec(BlockState state) {
        return BlockSpec.parse(BlockArgumentParser.stringifyBlockState(state));
    }

    /** Item ids in the inventory. */
    private static Set<String> held(ServerPlayerEntity player) {
        var items = new HashSet<String>();
        for (int s = 0; s < 36; s++) {
            ItemStack stack = player.getInventory().getStack(s);
            if (!stack.isEmpty()) items.add(Registries.ITEM.getId(stack.getItem()).toString());
        }
        return items;
    }

    /**
     * Stood on its own scaffold, a solid block of it underfoot, with the ground under the column more than a walk's drop
     * ({@link ConstructionPlanner#MAX_DROP}) below its feet (F-22c46).
     */
    private boolean highOnItsScaffold(Pos feet, BuildSite site) {
        Pos at = feet.down();
        if (!scaffold.contains(at) || !site.cell(at).map(c -> c.kind() == BuildSite.Kind.SOLID).orElse(false)) return false;
        while (scaffold.contains(at)) at = at.down();
        return feet.y() - (at.y() + 1) > ConstructionPlanner.MAX_DROP;
    }

    /** How many blocks it holds that it can spare for scaffolding, beyond what the build still needs of them (F-22c45). */
    private static int spareScaffold(ServerPlayerEntity player, List<Blueprint.Block> wanted, BuildSite site) {
        var bill = dev.kindred.core.construction.BillOfMaterials.of(wanted, site, Map.of());
        int spare = 0;
        for (Item item : SCAFFOLD) {
            int need = bill.needed().getOrDefault(Registries.ITEM.getId(item).toString(), 0);
            spare += Math.max(0, player.getInventory().count(item) - need);
        }
        return spare;
    }

    /**
     * The same scaffold top out of reach to take down at two plans running, nothing else asked between: the build is ended
     * there, built, with that scaffolding left standing, rather than waited on till its ticks run out (F-22c47). In a local
     * class run the house cabin's builder, slid off its column onto the cabin, waited so on "out of reach to take down" until
     * the fixture's ticks ran out. Refused once, as before; the second time it says so and stops.
     */
    private boolean outOfReachTwice(ConstructionPlanner.Step step, ConstructionPlanner.Progress tally, boolean onGround) {
        boolean outOfReach = step.reason().endsWith("is out of reach to take down") && step.target() != null;
        // A plan made mid-fall, just down off a block of its own column, counts for nothing: it lands lower and plans again.
        if (outOfReach && !onGround) return false;
        if (!outOfReach) {
            outOfReachTop = null;
            return false;
        }
        if (!step.target().equals(outOfReachTop)) {
            outOfReachTop = step.target();
            return false;
        }
        done = true;
        complete = tally.placed() == tally.total();
        progress = blueprint.name() + ": built, " + tally.placed() + "/" + tally.total() + " blocks; scaffolding at " + step.target()
                + " out of reach to take down, left standing";
        return true;
    }

    /** A slot holding a block it can spare for scaffolding: one the build needs no more of. */
    private static int scaffoldSlot(ServerPlayerEntity player, List<Blueprint.Block> wanted, BuildSite site) {
        var bill = dev.kindred.core.construction.BillOfMaterials.of(wanted, site, Map.of());
        for (Item item : SCAFFOLD) {
            int need = bill.needed().getOrDefault(Registries.ITEM.getId(item).toString(), 0);
            if (player.getInventory().count(item) > need) {
                int slot = slotOf(player, item);
                if (slot >= 0) return slot;
            }
        }
        return -1;
    }

    private static int slotOf(ServerPlayerEntity player, Item item) {
        for (int s = 0; s < 36; s++) if (player.getInventory().getStack(s).isOf(item)) return s;
        return -1;
    }

    private static PortalRunCampaign.Task swap(ServerPlayerEntity player, int slot, String label) {
        var inventory = player.getInventory();
        int target = 8;
        for (int s = 0; s < 9; s++) if (inventory.getStack(s).isEmpty()) { target = s; break; }
        return new PortalRunCampaign.Task("native_swap", Map.of("source", str(slot), "target", str(target)), label);
    }

    /**
     * The cell the feet stand in, as the planner counts standing: the block position, or, for a body over the edge of
     * a block or just off the ground, the cell below or beside it whose floor bears it.
     */
    static Pos standing(ServerPlayerEntity player, BuildSite site) {
        Pos feet = pos(player.getBlockPos());
        if (site.standable(feet)) return feet;
        if (site.standable(feet.down())) return feet.down();
        var box = player.getBoundingBox();
        Pos best = feet;
        double nearest = Double.MAX_VALUE;
        for (double x : new double[] {box.minX + 0.01, box.maxX - 0.01}) for (double z : new double[] {box.minZ + 0.01, box.maxZ - 0.01}) {
            Pos corner = new Pos((int) Math.floor(x), feet.y(), (int) Math.floor(z));
            double d = Math.hypot(corner.x() + 0.5 - player.getX(), corner.z() + 0.5 - player.getZ());
            if (site.standable(corner) && d < nearest) {
                nearest = d;
                best = corner;
            }
        }
        return best;
    }

    /** On the spot, near its middle (the walk there stops within 0.4 of it). */
    /** Break {@code target}, collecting the drop; the block it stands on with the leave to step down onto what is below. */
    /** The site and spot of the latest plan, for the diagnostics of a walk it counted on. */
    private BuildSite planSite;
    private Pos planFeet;
    private int routeLogs;
    private static final int ROUTE_LOGS = 4;

    /**
     * A walk the plan counted on that the navigator found no way for: the plan's own way there, and the first step of
     * it the navigator will not take, with what it makes of either end. A hut's builder on #153's CI was sent to a spot
     * on its floor the plan could walk to and the navigator could not, 6,000 nodes searched, eight times in a row; which
     * step they differ on could not be told (F-22c59's diagnostics).
     */
    private void logPlannedRoute(PortalRunCampaign.Task task, ServerWorld world) {
        if (planSite == null || planFeet == null) return;
        Pos goal = new Pos(Integer.parseInt(task.args().get("x")), Integer.parseInt(task.args().get("y")), Integer.parseInt(task.args().get("z")));
        var route = ConstructionPlanner.walkRoute(planSite, planFeet, goal, scaffold);
        if (route.isEmpty()) {
            KindredMod.LOGGER.info("Build walk with no way in the plan either: from {} toward {} [{}]", planFeet, goal, task.label());
            return;
        }
        var navigator = new NativeNavigator(world).throughDoors();
        String first = "none: the navigator takes every step of it";
        for (int i = 0; i + 1 < route.size(); i++) {
            BlockPos a = blockPos(route.get(i)), b = blockPos(route.get(i + 1));
            if (navigator.moves(a).stream().noneMatch(m -> m.to().equals(b))) {
                first = a.toShortString() + " to " + b.toShortString() + " (from standable " + navigator.standable(a) + ", to standable "
                        + navigator.standable(b) + "; under it " + world.getBlockState(b.down()) + ", in it " + world.getBlockState(b) + ", above it "
                        + world.getBlockState(b.up()) + "; the navigator's moves from there "
                        + navigator.moves(a).stream().map(m -> m.to().toShortString()).toList() + ")";
                break;
            }
        }
        KindredMod.LOGGER.info("Build walk the plan has a way for and the navigator not: {} steps from {} toward {} [{}]; the first it will not take: {}; the way {}",
                route.size() - 1, planFeet, goal, task.label(), first, route.size() <= 24 ? route : route.subList(0, 24) + " …");
    }

    /** How far off its column's middle the body may stand to dig out the block underfoot: its box clear of the next cell. */
    static final double DOWN_OFF_MIDDLE = 0.18;
    /** The walks over its column's middle asked for one cell in a row, at most {@link #CENTRE_TRIES} before it digs anyway. */
    private Pos centringAt;
    private int centringTries;
    private static final int CENTRE_TRIES = 3;

    /**
     * Down its own scaffold, the block underfoot dug out, with the body over the column's middle first. A body more than
     * 0.2 off the middle overlaps the next cell; as the block gave way, a bottom slab of the cabin's roof there caught it
     * half a block down. It slid onto the roof, where no walk could start, and the cabin stopped short of its roof
     * (#136's CI, run 42826864347; this morning's house cabin) (F-22c57).
     */
    private PortalRunCampaign.Task downTheScaffold(ServerPlayerEntity player, Pos feet, Pos under) {
        double off = Math.max(Math.abs(player.getX() - (feet.x() + 0.5)), Math.abs(player.getZ() - (feet.z() + 0.5)));
        if (!feet.equals(centringAt)) {
            centringAt = feet;
            centringTries = 0;
        }
        if (off > DOWN_OFF_MIDDLE && centringTries++ < CENTRE_TRIES) {
            return new PortalRunCampaign.Task("native_goto", Map.of("x", str(feet.x()), "y", str(feet.y()), "z", str(feet.z()),
                    "range", "0", "centre_within", "0.15"), "Over the middle of its scaffold");
        }
        return new PortalRunCampaign.Task("native_break", Map.of("x", str(under.x()), "y", str(under.y()), "z", str(under.z()),
                "collect", "true", "underfoot", "true", "building", "true"), "Down the scaffold");
    }

    /** Whether a block stands at {@code at}, for the diagnostics; null for no cell. */
    private static Boolean there(ServerWorld world, Pos at) {
        return at == null ? null : !world.getBlockState(blockPos(at)).isAir();
    }

    private static PortalRunCampaign.Task breakTask(Pos target, Pos feet, String reason) {
        var args = new HashMap<String, String>(Map.of("x", str(target.x()), "y", str(target.y()), "z", str(target.z()), "collect", "true", "building", "true"));
        if (target.equals(feet.down())) args.put("underfoot", "true");
        return new PortalRunCampaign.Task("native_break", Map.copyOf(args), reason + " at " + target);
    }

    /**
     * The placement it walked over to make, as planned when it set out, if it stands in the spot it set out for and the
     * block is still to be placed; else null, to plan the whole build again. Planned again with the rest, the nearest
     * block from the spot for a plank was a stone whose spot was back where it came from, and from there the plank's
     * again: it walked to and fro placing neither (the farm ward's own way in, M-06a). Planned again for the plank
     * alone, it found another spot for it, and walked on. Kept while it is not yet there: the runtime may ask for the
     * next step again before the walk starts, and taken then, the commitment was gone before it set out.
     */
    private ConstructionPlanner.Step placeWalkedTo(ServerPlayerEntity player, BuildSite site) {
        var step = placeStep;
        if (step == null) return null;
        boolean placed = site.cell(step.target()).map(c -> c.state() != null && c.state().sameAs(step.spec())).orElse(false);
        if (placed) placeStep = null;
        if (placed || !at(player, step.stance())) return null;
        placeStep = null;
        return step;
    }

    private static boolean at(ServerPlayerEntity player, Pos stance) {
        return standing(player).equals(stance)
                && Math.hypot(player.getX() - (stance.x() + 0.5), player.getZ() - (stance.z() + 0.5)) < 0.45 && player.isOnGround();
    }

    /**
     * The block it stands in as a plan reckons it, on top of whatever it stands on: on a stair's step, a slab or
     * farmland, the block above that, not the stair's own. Stood on a stair it had just placed in the hall's house,
     * half a block up, it was never "at" the spot on top of the stair it walked to, and walked there again more than 4700 times.
     */
    private static Pos standing(ServerPlayerEntity player) {
        return new Pos(player.getBlockX(), net.minecraft.util.math.MathHelper.floor(player.getY() + 0.5), player.getBlockZ());
    }

    private static PortalRunCampaign.Task go(Pos stance, String label) {
        return new PortalRunCampaign.Task("native_goto", Map.of("x", str(stance.x()), "y", str(stance.y()), "z", str(stance.z()),
                "range", "0", "centre", "true"), label);
    }

    /** Within a few blocks of {@code target}, wherever the navigator finds to stand. */
    /** Whether it stands back from its storage for now, out of sight of it (E-75a): what comes after it has the turn. */
    boolean waiting(long tick) {
        return awaited != null && storageWalk.aside(awaited, tick);
    }

    /**
     * Its while over, the walk back to the storage it stood back from, by however far other work took it; a few walks that
     * do not arrive and it goes on as it can.
     */
    private Optional<PortalRunCampaign.Task> backToStorage(NativePlayerBody body) {
        var player = body.entity();
        long now = player.getServerWorld().getTime();
        if (awaited == null || storageWalk.aside(awaited, now)) return Optional.empty();
        double off = Math.sqrt(player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(awaited)));
        if (backWalks == 0) {
            KindredMod.LOGGER.info("{} build {}: back to its storage after {} ticks, {} blocks off (E-75a)", player.getGameProfile().getName(),
                    blueprint.name(), now - awaitedSince, Math.round(off));
        }
        if (off > 4.2 && backWalks++ < 3) return Optional.of(near(pos(awaited), "Back to its storage"));
        awaited = null;
        return Optional.empty();
    }

    /** How often it has given up on a sight of its storage since it last had one (fixtures). */
    int storageGaveUp() {
        return storageWalk.gaveUp();
    }

    /** A walk ended, with these arguments: if it was the step to a sight of its storage, the next ask judges it (E-75a). */
    boolean walkEnded(Map<String, String> args) {
        return storageWalk.ended(args);
    }

    private PortalRunCampaign.Task near(Pos target, String reason) {
        progress = blueprint.name() + ": " + reason;
        return new PortalRunCampaign.Task("native_goto", Map.of("x", str(target.x()), "y", str(target.y()), "z", str(target.z()), "range", "2.5"), reason);
    }

    /** A wait for the body to land, over once it has (F-22c8). */
    private PortalRunCampaign.Task landing(String reason) {
        progress = blueprint.name() + ": " + reason;
        return new PortalRunCampaign.Task("native_wait", Map.of("seconds", "2", "landed", "true"), "Wait: " + reason);
    }

    private PortalRunCampaign.Task wait(String reason) {
        progress = blueprint.name() + ": " + reason;
        return new PortalRunCampaign.Task("native_wait", Map.of("seconds", "2"), "Wait: " + reason);
    }

    private static String shortName(BlockSpec spec) {
        return shortName(spec.block());
    }

    private static String shortName(String id) {
        return id.substring(id.indexOf(':') + 1).replace('_', ' ');
    }

    /**
     * The look a build placement asked for, from where the eyes really are: toward the planned point on the face, keeping
     * the planned facing if the body stands a little off its spot and the straight look would turn it a quarter round.
     * Null for a placement that asked for none.
     */
    static NativePlayerBody.PlaceLook aim(ServerPlayerEntity player, Map<String, String> args) {
        if (!args.containsKey("hit")) return null;
        String[] parts = args.get("hit").split(",");
        if (parts.length != 3) throw new IllegalArgumentException("A hit is x,y,z");
        var hit = new Vec3d(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), Double.parseDouble(parts[2]));
        var delta = hit.subtract(player.getEyePos());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) Math.toDegrees(-Math.atan2(delta.y, Math.hypot(delta.x, delta.z)));
        if (args.containsKey("yaw")) {
            float planned = Float.parseFloat(args.get("yaw"));
            if (Placement.facingOf(yaw) != Placement.facingOf(planned)) yaw = planned;
        }
        return new NativePlayerBody.PlaceLook(yaw, pitch, hit);
    }

    static Pos pos(BlockPos p) { return new Pos(p.getX(), p.getY(), p.getZ()); }

    static BlockPos blockPos(Pos p) { return new BlockPos(p.x(), p.y(), p.z()); }

    private static String str(int v) { return String.valueOf(v); }
}
