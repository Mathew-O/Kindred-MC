package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * In plain terms: whether a player held at its portal for food is getting anywhere: something it wanted in its bag, higher ground than before, nearer to what it
 * walks to, or ground it has not been on. Digging at rock that will not break, going up and down the same steps and pacing to and fro are none of these.
 *
 * Technical: F-25c4ea1, the lead's definition, for {@link CrossingHold}'s give-up; no Minecraft types. Each is against its best so far in this hold, so nothing
 * done twice counts twice.
 */
final class HoldGains {
    /**
     * This far from everywhere it has stood in this hold is new ground, and a target there, when first asked for, is somewhere to walk to. One nearer is ground it has
     * already: across the sealed chamber of Starveling's case, eight blocks corner to corner, it gained by it 357 ticks in, and once by some 650, and gave up too late.
     */
    static final int NEW_GROUND = 16;
    private int[] bag;
    private int topY;
    private final List<int[]> stood = new ArrayList<>();
    private final Map<List<Integer>, Double> nearest = new HashMap<>();

    void reset() {
        bag = null;
        stood.clear();
        nearest.clear();
    }

    /**
     * What it gained since the last pass, or null for nothing. {@code wanted}: how much it holds of each thing the hold's work wants, never the stone of its own digging;
     * {@code target}: where its step goes, or null.
     */
    String gained(int[] wanted, int x, int y, int z, int[] target) {
        if (bag == null) {
            bag = wanted.clone();
            topY = y;
            stood.add(new int[] {x, y, z});
            toward(x, y, z, target);
            return null;
        }
        String gain = null;
        if (toward(x, y, z, target)) gain = "nearer to where it goes";
        if (stood.stream().allMatch(at -> off(at, x, y, z) >= NEW_GROUND)) {
            stood.add(new int[] {x, y, z});
            gain = "new ground";
        }
        if (y > topY) {
            topY = y;
            gain = "higher than before";
        }
        for (int i = 0; i < bag.length; i++) if (wanted[i] > bag[i]) {
            bag[i] = wanted[i];
            gain = "something it wanted";
        }
        return gain;
    }

    /** A block nearer than it has been to a target that was new ground when first asked for. */
    private boolean toward(int x, int y, int z, int[] target) {
        if (target == null) return false;
        var key = Arrays.stream(target).boxed().toList();
        double off = off(target, x, y, z);
        Double best = nearest.get(key);
        if (best == null) {
            if (stood.stream().allMatch(at -> off(at, target[0], target[1], target[2]) >= NEW_GROUND)) nearest.put(key, off);
            return false;
        }
        if (off > best - 1) return false;
        nearest.put(key, off);
        return true;
    }

    private static double off(int[] at, int x, int y, int z) {
        double dx = at[0] - x, dy = at[1] - y, dz = at[2] - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
