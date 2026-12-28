package dev.kindred.fabric;

import dev.kindred.core.route.Cell;
import dev.kindred.core.route.KnockbackGuard;
import dev.kindred.core.route.Navigator;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * In plain terms: the short way round to a foe that a player sees from where it stands, when the straight way ends at an edge.
 *
 * Technical: F-25c6i34. A fight steers straight at its foe, so across a ledge it stepped up and back for its whole time: 25 of 38 recorded blaze fights without a kill. {@link #find}
 * looks once, outward from the player step by step, for the nearest ground within a blow's reach of the foe. It takes only cells the player sees the floor of from where it stands, or has
 * stood on in this fight, no step down of more than one block, and none beside lava or fire, or from which a blow or a shot away from the foe could carry it into lava (a deep drop counts as that in the Nether).
 */
final class LedgeWalk {
    /** The longest way, in steps; and how many cells a look goes through at most. */
    static final int STEPS = 24, CELLS = 600;
    /** How near its foe, eyes to body, the ground at the end lets it come: inside a blow's three, with room for a foe that drifts. */
    static final double BLOW = 2.6;

    /** The cells of the way, the player's own left out. */
    final List<Cell> cells;
    /** Where the foe was as it was found. */
    final Vec3d foe;
    int next;

    private LedgeWalk(List<Cell> cells, Vec3d foe) {
        this.cells = cells;
        this.foe = foe;
    }

    /** The way, or null with none; {@code looked} is given the number of cells gone through. */
    static LedgeWalk find(ServerPlayerEntity player, LivingEntity foe, Navigator navigator, Set<Cell> stood, int[] looked) {
        Cell from = new Cell(player.getBlockX(), (int) Math.floor(player.getY() + 0.2), player.getBlockZ());
        Map<Cell, Cell> parent = new HashMap<>();
        Map<Cell, Integer> steps = new HashMap<>();
        var open = new ArrayDeque<Cell>();
        parent.put(from, from);
        steps.put(from, 0);
        open.add(from);
        while (!open.isEmpty() && looked[0] < CELLS) {
            Cell at = open.poll();
            looked[0]++;
            if (!at.equals(from) && strikes(player, at, foe)) {
                var way = new ArrayList<Cell>();
                for (Cell cell = at; !cell.equals(from); cell = parent.get(cell)) way.add(0, cell);
                return new LedgeWalk(List.copyOf(way), foe.getPos());
            }
            if (steps.get(at) >= STEPS) continue;
            for (var move : navigator.moves(at)) {
                Cell to = move.to();
                if (to.y() < at.y() - 1 || parent.containsKey(to) || cutsACorner(navigator, at, to)) continue; // Never down more than it can step back up.
                parent.put(to, at); // Asked of once, whatever the answer.
                if (!navigator.standable(to) || !navigator.safeToEnter(to) || !stood.contains(to) && !seesFloor(player, to) || byLava(player, navigator, to, foe)) continue;
                steps.put(to, steps.get(at) + 1);
                open.add(to);
            }
        }
        return null;
    }

    /** Whether a blow from {@code cell} gets to the foe where it is now, with nothing between. */
    private static boolean strikes(ServerPlayerEntity player, Cell cell, LivingEntity foe) {
        var eye = new Vec3d(cell.x() + 0.5, cell.y() + player.getStandingEyeHeight(), cell.z() + 0.5);
        return foe.getBoundingBox().squaredMagnitude(eye) <= BLOW * BLOW && clear(player, eye, foe.getEyePos());
    }

    /** Whether a slant between the two passes a cell with no ground: over the corner of an edge. */
    private static boolean cutsACorner(Navigator navigator, Cell at, Cell to) {
        return at.x() != to.x() && at.z() != to.z() && (!navigator.standable(new Cell(to.x(), at.y(), at.z())) || !navigator.standable(new Cell(at.x(), at.y(), to.z())));
    }

    /**
     * Whether the step under way is safe still, as {@link NativeNavigator#safeHeading} and the fight's own look for lava beside the body have it, but only as far as the step goes: it turns
     * at its end, and what lies past that is no part of the way.
     */
    boolean safeStep(ServerPlayerEntity player, Navigator navigator) {
        Cell to = cells.get(next);
        double dx = to.x() + 0.5 - player.getX(), dz = to.z() + 0.5 - player.getZ(), off = Math.hypot(dx, dz);
        Cell feet = new Cell(player.getBlockX(), (int) Math.floor(player.getY() + 0.2), player.getBlockZ());
        for (double reach : new double[]{Math.min(0.6, off), Math.min(1.1, off)}) {
            double part = off < 1.0E-3 ? 0 : reach / off;
            Cell ahead = new Cell((int) Math.floor(player.getX() + dx * part), feet.y(), (int) Math.floor(player.getZ() + dz * part));
            if ((ahead.x() != feet.x() || ahead.z() != feet.z()) && !navigator.safeToEnter(ahead)) return false;
        }
        return player.isInLava() || !navigator.wades(player.getX(), player.getY(), player.getZ(), Math.toDegrees(Math.atan2(-dx, dz)), player.getWidth(), Math.min(0.6, off));
    }

    private static boolean byLava(ServerPlayerEntity player, Navigator navigator, Cell cell, LivingEntity foe) {
        for (var side : dev.kindred.core.route.Side.HORIZONTAL) if (navigator.hazard(cell.offset(side)) || navigator.hazard(cell.offset(side).down())) return true;
        double x = cell.x() + 0.5, z = cell.z() + 0.5;
        float away = (float) Math.toDegrees(Math.atan2(-(x - foe.getX()), z - foe.getZ()));
        return KnockbackGuard.lightIntoLava(navigator, x, cell.y(), z, away, false, player.getServerWorld().getDimension().ultrawarm());
    }

    private static boolean seesFloor(ServerPlayerEntity player, Cell cell) { return clear(player, player.getEyePos(), new Vec3d(cell.x() + 0.5, cell.y() + 0.05, cell.z() + 0.5)); }

    private static boolean clear(ServerPlayerEntity player, Vec3d from, Vec3d to) {
        return player.getServerWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
    }
}
