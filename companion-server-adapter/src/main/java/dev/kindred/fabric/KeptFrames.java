package dev.kindred.fabric;

import dev.kindred.fabric.PortalRunCampaign.PortalSite;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * In plain terms: the portal frames a player let go with most of their obsidian in them. It remembers up to two, keeps new frames off them, and takes one up again,
 * once, when it stands near it from somewhere else.
 *
 * Technical: F-25c4hp. On thirty games three frames with seven, nine and eight of ten cast were let go, the player beside them again with lava in hand within 750 ticks,
 * and 160,509 ticks went by to those players' next lit portals. No world access here: the campaign counts and looks. Not kept across a server's restart, as the campaign
 * keeps none of its frames; a kept moment has them (the goal's memory).
 */
final class KeptFrames {
    /** The least of its obsidian a frame is remembered for, and how many are. */
    static final int LEAST = 6, MOST = 2;
    /** How near its stand it is looked for, how many steps the walk there may take, and how far off the last refusal another try has to be. */
    static final double WITHIN = 8, ELSEWHERE = 3;
    static final int STEPS = 24;
    /** How often it is asked, and how long a cast may look for a site before the moulds are given free. */
    static final long EVERY = 40, NO_ROOM = 1200;

    /** What a frame was let go for: something of the place it stood in, a block its tools don't harvest, or nothing a second try would change (water). */
    enum Cause { PLACE, BLOCK, FOR_GOOD }

    /** A frame let go: in which world, from where, for what and in which words; {@code block} what it could not harvest, else null. */
    record Kept(PortalSite site, String world, BlockPos from, Cause cause, String why, BlockState block) { }

    private final List<Kept> kept = new ArrayList<>();
    private final Set<String> taken = new HashSet<>();
    private final java.util.Map<Kept, BlockPos> noWalkFrom = new java.util.HashMap<>();
    private long askedAt = Long.MIN_VALUE / 2, noRoomSince = -1;
    private boolean mouldsFree;

    private static String key(PortalSite site, String world) { return world + " " + site.origin().toShortString() + " " + site.toward(); }

    List<Kept> all() { return List.copyOf(kept); }

    /** A frame let go with {@code cast} of its obsidian standing; what became of that, in words for its line, or empty when there is nothing to remember. */
    Optional<String> letGo(Kept frame, int cast, ToIntFunction<Kept> standing) {
        if (cast < LEAST) return Optional.empty();
        kept.removeIf(k -> key(k.site(), k.world()).equals(key(frame.site(), frame.world())));
        if (frame.cause() == Cause.FOR_GOOD) return Optional.of("forgets it: " + frame.why());
        if (taken.contains(key(frame.site(), frame.world()))) return Optional.of("forgets it: taken up again once already");
        kept.add(frame);
        mouldsFree = false;
        noRoomSince = -1;
        if (kept.size() <= MOST) return Optional.of("keeps it in mind");
        Kept least = kept.stream().min(java.util.Comparator.comparingInt(standing)).orElseThrow();
        kept.remove(least);
        return Optional.of(least == frame ? "forgets it: two with as many cast are kept" : "keeps it in mind, and forgets the one at " + least.site().origin().toShortString());
    }

    /** Whether it is time to ask again; the time is taken as asked. */
    boolean due(long tick) {
        if (kept.isEmpty() || tick - askedAt < EVERY) return false;
        askedAt = tick;
        return true;
    }

    /**
     * The frame to take up again from {@code feet}: in this world, within {@link #WITHIN} of its stand, more of its obsidian standing than {@code now} and
     * {@link #LEAST} at least, what let it go changed, and a walk to it. A walk not found is not looked for again till it stands {@link #ELSEWHERE} off.
     */
    Optional<Kept> again(String world, BlockPos feet, int now, ToIntFunction<Kept> standing, Predicate<BlockState> harvests, Predicate<Kept> walk) {
        for (Kept frame : List.copyOf(kept)) {
            if (!frame.world().equals(world) || far(feet, frame.site().stand(), WITHIN)) continue;
            if (frame.cause() == Cause.BLOCK ? !harvests.test(frame.block()) : !off(feet, frame.from())) continue;
            BlockPos asked = noWalkFrom.get(frame);
            if (asked != null && !off(feet, asked)) continue;
            int there = standing.applyAsInt(frame);
            if (there < LEAST || there <= now) continue;
            if (!walk.test(frame)) {
                noWalkFrom.put(frame, feet.toImmutable());
                continue;
            }
            kept.remove(frame);
            noWalkFrom.remove(frame);
            taken.add(key(frame.site(), frame.world()));
            return Optional.of(frame);
        }
        return Optional.empty();
    }

    /** The frames {@code site} stands on or across, by its own obsidian: each has had its one time by that, and is no longer kept. */
    List<Kept> takenBy(PortalSite site, String world) {
        var by = kept.stream().filter(k -> k.world().equals(world) && across(site, cells(k, true))).toList();
        for (Kept frame : by) {
            kept.remove(frame);
            noWalkFrom.remove(frame);
            taken.add(key(frame.site(), world));
        }
        return by;
    }

    private static boolean far(BlockPos a, BlockPos b, double within) { return a.getSquaredDistance(b) > within * within; }

    private static boolean off(BlockPos feet, BlockPos from) { return from == null || feet.getSquaredDistance(from) >= ELSEWHERE * ELSEWHERE; }

    /** The cells no new site may lie across: the frames' own and, till they are given free, the moulds behind them. */
    Set<Long> cells(String world) {
        Set<Long> cells = new HashSet<>();
        for (Kept frame : kept) if (frame.world().equals(world)) cells.addAll(cells(frame, !mouldsFree));
        return cells;
    }

    private static Set<Long> cells(Kept frame, boolean moulds) {
        Set<Long> cells = new HashSet<>();
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 5; up++) {
            if (up <= 4) cells.add(frame.site().at(across, up).asLong());
            if (moulds) cells.add(frame.site().at(across, up).offset(frame.site().toward()).asLong());
        }
        return cells;
    }

    /** Whether {@code site}'s frame, opening, row in front or the row over them lies across one of {@code cells}. */
    static boolean across(PortalSite site, Set<Long> cells) {
        if (cells.isEmpty()) return false;
        for (int across = 0; across <= 3; across++) for (int up = 0; up <= 5; up++) {
            if (cells.contains(site.at(across, up).asLong()) || cells.contains(site.front(across, up).asLong())) return true;
        }
        return false;
    }

    /** A site found, or none: none for {@link #NO_ROOM} ticks gives the moulds free. True as it does. */
    boolean looked(boolean found, String world, long tick) {
        if (found || mouldsFree || kept.stream().noneMatch(k -> k.world().equals(world))) {
            noRoomSince = -1;
            return false;
        }
        if (noRoomSince < 0) noRoomSince = tick;
        if (tick - noRoomSince < NO_ROOM) return false;
        mouldsFree = true;
        noRoomSince = -1;
        return true;
    }
}
