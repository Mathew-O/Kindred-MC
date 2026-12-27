package dev.kindred.fabric;

import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * In plain terms: a blaze's shot throws a player two or three blocks, straight away from the blaze, shield or no shield. On its own pillar or
 * bridge that is over the edge. When a player sees a blaze light up, this tells where its shot would throw it, on which sides a block at its
 * feet would hold it, and for how long the shots may still come.
 *
 * Technical: F-25c6n19. Of 72 runs of s1-fortress-4, 13 ended set alight on their own pillar, bridge or a deck's edge and thrown into the
 * lava. What it goes by is only what the player sees: a blaze in a clear line of its eyes, alight, within {@link #SIGHT}. The throw is the
 * game's own, 0.4 along and 0.36 up, moved tick by tick against the blocks round the player ({@link #thrown}). A blaze is alight
 * {@link #LIT} ticks, its three shots 60, 66 and 72 ticks in; a shot is slow at first and is worked out by its way ({@link #flight}).
 */
final class KnockBrace {
    /** How far off a blaze alight counts: as far as one shoots. */
    static final double SIGHT = 48;
    /** Ticks a blaze is alight, from lighting up to going dark after its third shot. */
    static final int LIT = 78;
    /** Ticks more, for the tick a thing is seen in and the tick it lands in. */
    static final int SPARE = 3;
    /** A blaze's round, one burst to the next; rounds waited out on one spot before it goes on all the same; and ticks it then does, or till it is off that spot. */
    static final int ROUND = 178, BURSTS = 3, GO_ON = 600;
    /** How far below its feet a thrown player's fall is looked at. */
    static final int DOWN = 24;
    /** Ground further below its feet than this holds it only if it sees it from where it stands. */
    static final int NEAR = 3;
    /** Health one shot costs, its burning with it. */
    static final int SHOT = 9;

    /** Ticks from lighting up to its first shot; and those it takes to get to the middle of its block and set five blocks, some 30, with some over. */
    static final int FIRST = 60, SETS = 45;

    /** A blaze seen alight: where, since when, whether it was seen to light up then, when last, and when it was seen to have gone dark, or -1. */
    private record Lit(Vec3d at, long since, boolean seenTo, long last, long dark, double off) { }

    /** When each blaze in sight was last seen dark. */
    private final Map<UUID, Long> seenDark = new HashMap<>();

    private final Map<UUID, Lit> lit = new HashMap<>();
    private BlockPos spot;
    private long waited, waitedAt;
    private long goOnTill = Long.MIN_VALUE;

    /** Ticks a blaze's shot takes over {@code off} blocks: from rest nearly, 0.1 a tick faster each tick, a twentieth lost. */
    static int flight(double off) {
        double way = 0, speed = 0.1;
        int ticks = 0;
        while (way < off && ticks < 200) {
            way += speed;
            speed = (speed + 0.1) * 0.95;
            ticks++;
        }
        return ticks;
    }

    /** The tick by which the last shot of a blaze has landed: seen dark at {@code dark}, or -1 and last seen alight, since {@code since}. */
    static long landed(long since, long last, long dark, double off) {
        // Lost from sight alight, it may have been so for less than it seemed: its shots come by LIT from when it was first seen so.
        long out = dark >= 0 ? dark : Math.max(last, since + LIT);
        return out + flight(off) + SPARE;
    }

    /** Looks for blazes alight: asked every tick in the Nether. */
    void look(ServerPlayerEntity player, long now) {
        for (var blaze : player.getServerWorld().getEntitiesByClass(BlazeEntity.class, player.getBoundingBox().expand(SIGHT),
                b -> b.isAlive() && b.squaredDistanceTo(player) <= SIGHT * SIGHT)) {
            var known = lit.get(blaze.getUuid());
            boolean burns = blaze.isOnFire();
            if (!player.canSee(blaze)) continue;
            Long dark = seenDark.get(blaze.getUuid());
            if (!burns) seenDark.put(blaze.getUuid(), now);
            if (!burns && known == null) continue;
            double off = blaze.distanceTo(player);
            if (burns) lit.put(blaze.getUuid(), known == null || known.dark >= 0 ? new Lit(blaze.getPos(), now, dark != null && dark >= now - 2, now, -1, off)
                    : new Lit(blaze.getPos(), known.since, known.seenTo, now, -1, off));
            else if (known.dark < 0) lit.put(blaze.getUuid(), new Lit(blaze.getPos(), known.since, known.seenTo, known.last, now, off));
        }
        lit.values().removeIf(l -> now > landed(l.since, l.last, l.dark, l.off));
        seenDark.values().removeIf(at -> now - at > LIT);
    }

    /** One of {@code of} seen alight whose shots are due and near enough in time to see to: which, since when, the tick its first shot lands at the soonest, and where it was last seen. */
    record Due(UUID blaze, long since, long first, Vec3d at) { }

    /** The nearest such, as far as the player has seen, or null (F-25c6i18 B). */
    Due due(java.util.Collection<UUID> of, long now) {
        return lit.entrySet().stream().filter(e -> of.contains(e.getKey()) && (!e.getValue().seenTo || now >= e.getValue().since + FIRST + flight(e.getValue().off) - SETS))
                .min(java.util.Comparator.comparingDouble(e -> e.getValue().off))
                .map(e -> new Due(e.getKey(), e.getValue().since, e.getValue().seenTo ? e.getValue().since + FIRST + flight(e.getValue().off) : now, e.getValue().at)).orElse(null);
    }

    /** Whether a shot may still come or land. */
    boolean shotsDue() { return !lit.isEmpty(); }

    /**
     * Whether it is time to brace: a blaze it saw light up shoots {@link #FIRST} ticks on, and its shot has its way to come, so till then it goes on;
     * one first seen alight may shoot at once.
     */
    boolean timeTo(long now) {
        return lit.values().stream().anyMatch(l -> !l.seenTo || now >= l.since + FIRST + flight(l.off) - SETS);
    }

    /** The nearest blaze whose shots are due, as it was last seen, how far off; infinite with none. */
    double nearest() { return lit.values().stream().mapToDouble(Lit::off).min().orElse(Double.POSITIVE_INFINITY); }

    /** The ways it could be thrown now, one a blaze: level, a block long, away from where each was last seen. */
    List<Vec3d> throwsOf(ServerPlayerEntity player) {
        var ways = new ArrayList<Vec3d>();
        for (Lit l : lit.values()) {
            Vec3d away = new Vec3d(player.getX() - l.at.x, 0, player.getZ() - l.at.z);
            if (away.lengthSquared() > 0.01) ways.add(away.normalize());
        }
        return ways;
    }

    /**
     * Whether a burst of three shots, each throwing the player {@code away}, puts it from {@code from} into lava, or down further than it would
     * live through: come to rest on a ledge a block or two on, the next shot throws it again.
     */
    static boolean thrown(ServerPlayerEntity player, Vec3d from, Vec3d away, List<BlockPos> blocks) {
        List<VoxelShape> more = blocks.stream().map(b -> VoxelShapes.cuboid(new Box(b))).toList();
        Vec3d at = from;
        for (int shot = 1; shot <= 3; shot++) {
            Vec3d rest = restsAt(player, at, from.y, away, more);
            if (rest == null || from.y - rest.y > 3 && from.y - rest.y - 3 >= player.getHealth() - SHOT) return true;
            if (rest.squaredDistanceTo(at) < 0.01) return false; // Held: the next does no more.
            at = rest;
        }
        return false;
    }

    /**
     * Where one shot leaves it, slid to a stand; null in lava, further down than {@link #DOWN}, or on ground or in water more than {@link #NEAR} below
     * {@code level}, its feet's height as it stands, that it does not see: what it has not seen does not catch it.
     */
    private static Vec3d restsAt(ServerPlayerEntity player, Vec3d from, double level, Vec3d away, List<VoxelShape> more) {
        var world = player.getServerWorld();
        double half = player.getWidth() / 2;
        Box box = new Box(from.x - half, from.y, from.z - half, from.x + half, from.y + player.getHeight(), from.z + half);
        double vx = away.x * 0.4, vy = 0.36, vz = away.z * 0.4;
        boolean ground = true;
        for (int tick = 0; tick < 120; tick++) {
            Vec3d to = net.minecraft.entity.Entity.adjustMovementForCollisions(player, new Vec3d(vx, vy, vz), box, world, more);
            // Off the ground the game takes the longer way where it is stopped level: along the floor, under a low ceiling's edge.
            if (ground && (Math.abs(to.x - vx) > 1.0E-6 || Math.abs(to.z - vz) > 1.0E-6)) {
                Vec3d low = net.minecraft.entity.Entity.adjustMovementForCollisions(player, new Vec3d(vx, 0, vz), box, world, more);
                if (low.horizontalLengthSquared() > to.horizontalLengthSquared() + 1.0E-6) to = low;
            }
            box = box.offset(to);
            Vec3d at = new Vec3d((box.minX + box.maxX) / 2, box.minY, (box.minZ + box.maxZ) / 2);
            BlockPos feet = BlockPos.ofFloored(at);
            if (!world.isChunkLoaded(feet) || world.getFluidState(feet).isIn(FluidTags.LAVA) || level - at.y > DOWN) return null;
            if (world.getFluidState(feet).isIn(FluidTags.WATER)) return level - at.y <= NEAR || sees(player, at, feet) ? at : null;
            double drag = ground ? 0.546 : 0.91; // Along the ground it stands on, or through the air.
            ground = vy < 0 && to.y > vy + 1.0E-6;
            if (ground && level - at.y > NEAR && !sees(player, at, BlockPos.ofFloored(at.x, at.y - 0.01, at.z))) return null;
            if (to.y < vy - 1.0E-6) vy = 0; // Its head met a block.
            vx = (Math.abs(to.x - vx) < 1.0E-6 ? vx : 0) * drag;
            vz = (Math.abs(to.z - vz) < 1.0E-6 ? vz : 0) * drag;
            if (ground && Math.abs(vx) < 0.003 && Math.abs(vz) < 0.003) return at;
            vy = ((ground ? 0 : vy) - 0.08) * 0.98;
        }
        return null;
    }

    /** Whether its eyes meet {@code cell}, the ground or the water at {@code at}, before anything else. */
    private static boolean sees(ServerPlayerEntity player, Vec3d at, BlockPos cell) {
        var hit = player.getServerWorld().raycast(new net.minecraft.world.RaycastContext(player.getEyePos(), at.add(0, -0.05, 0),
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.ANY, player));
        return hit.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK && hit.getBlockPos().equals(cell);
    }

    /** Whether any shot due would throw it over an edge from where it stands. */
    boolean overAnEdge(ServerPlayerEntity player) {
        return throwsOf(player).stream().anyMatch(away -> thrown(player, player.getPos(), away, List.of()));
    }

    /**
     * The cells beside {@code feet} that hold it against every shot due, a block in each: only as many as that takes. Empty where none are
     * needed; null where blocks beside it do not do. Reckoned from the middle of its block, where it stands behind them.
     */
    List<BlockPos> holds(ServerPlayerEntity player, BlockPos feet) {
        Vec3d middle = new Vec3d(feet.getX() + 0.5, player.getY(), feet.getZ() + 0.5);
        var cells = new ArrayList<BlockPos>();
        for (Vec3d away : throwsOf(player)) {
            if (!thrown(player, middle, away, cells)) continue;
            Direction first = Direction.getFacing(away.x, 0, away.z);
            BlockPos lee = feet.offset(first);
            if (!cells.contains(lee)) cells.add(lee);
            if (!thrown(player, middle, away, cells)) continue;
            // Slantwise it slides along that block and off the other side.
            Direction second = first.getAxis() == Direction.Axis.X ? (away.z > 0 ? Direction.SOUTH : Direction.NORTH) : away.x > 0 ? Direction.EAST : Direction.WEST;
            BlockPos side = feet.offset(second);
            if (!cells.contains(side)) cells.add(side);
            if (thrown(player, middle, away, cells)) return null;
        }
        return cells;
    }

    /** The cell beside {@code feet} on the side of the nearest blaze whose shots are due: a block there meets a level shot first. */
    BlockPos toward(ServerPlayerEntity player, BlockPos feet) {
        return lit.values().stream().min(java.util.Comparator.comparingDouble(Lit::off))
                .map(l -> feet.offset(Direction.getFacing(l.at.x - player.getX(), 0, l.at.z - player.getZ()))).orElse(null);
    }

    /** Whether it goes on for now from {@code feet}, having waited out {@link #BURSTS} rounds there and got nowhere. */
    boolean goesOn(BlockPos feet, long now) {
        if (now >= goOnTill) return false;
        if (spot != null && spot.isWithinDistance(feet, 1.1)) return true;
        goOnTill = Long.MIN_VALUE;
        return false;
    }

    /**
     * It holds at {@code feet} this tick. True the once it has done so for {@link #BURSTS} of a blaze's rounds, one blaze's or several by turns,
     * whose shots then never end: it goes on.
     */
    boolean waitedEnough(BlockPos feet, long now) {
        if (spot == null || !spot.isWithinDistance(feet, 1.1)) {
            spot = feet.toImmutable();
            waited = 0;
            waitedAt = now;
        }
        waited += Math.min(now - waitedAt, 20); // Not the time between, on its way.
        waitedAt = now;
        if (waited < BURSTS * ROUND) return false;
        goOnTill = now + GO_ON;
        waited = 0;
        return true;
    }
}
