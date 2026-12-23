package dev.kindred.core.survival;

import dev.kindred.core.VanillaIds;

import dev.kindred.core.construction.Pos;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A ranch in Co-op Survival (M-01a): a fenced pen with a gate, a pair of animals led into it by the food they follow,
 * shut in and fed until a young one is born, and the gate shut behind the player as it leaves. One pass at a time from
 * what the player sees, so it carries on from wherever the world stands; it remembers only which animal it is leading,
 * which ones it gave up on, and how long it has waited. Pure.
 *
 * <p>The pen is a ring of fences {@code width} by {@code depth} from its north-west corner, the gate in the middle of
 * its south side. Inside is everything within the ring.
 */
public final class Ranch {
    /** The animals a pen is for, each with the food it follows and is bred with, as vanilla has them. */
    public enum Kind {
        COW(VanillaIds.COW, List.of(VanillaIds.WHEAT)),
        SHEEP(VanillaIds.SHEEP, List.of(VanillaIds.WHEAT)),
        PIG(VanillaIds.PIG, List.of(VanillaIds.CARROT, VanillaIds.POTATO, VanillaIds.BEETROOT)),
        CHICKEN(VanillaIds.CHICKEN, List.of(VanillaIds.WHEAT_SEEDS, VanillaIds.MELON_SEEDS, VanillaIds.PUMPKIN_SEEDS,
                VanillaIds.BEETROOT_SEEDS, VanillaIds.TORCHFLOWER_SEEDS));

        public final String entity;
        public final List<String> food;

        Kind(String entity, List<String> food) {
            this.entity = entity;
            this.food = food;
        }

        public String noun() { return name().toLowerCase(java.util.Locale.ROOT); }

        /** Its plural, as said: cows, sheep, pigs, chickens. */
        public String plural() { return this == SHEEP ? noun() : noun() + "s"; }

        public static Optional<Kind> of(String entity) {
            for (Kind kind : values()) if (kind.entity.equals(entity)) return Optional.of(kind);
            return Optional.empty();
        }
    }

    /** One animal seen: grown, ready to breed (no cooldown, not in love), in love. */
    public record Animal(UUID id, Kind kind, Pos at, boolean adult, boolean ready, boolean inLove) { }

    /**
     * What the player sees on a pass.
     *
     * @param feet     the block its feet are in
     * @param built    every fence and the gate of the pen stand
     * @param gateOpen the pen's gate stands open
     * @param food     how many of the kind's food it carries
     * @param animals  the animals of every kind in sight round the pen
     * @param tick     the server's tick, for how long it has waited
     * @param middle   whether it stands in the middle of its cell, not pushed to its side
     * @param ahead    whether one of its kind is between it and the gate: in the cell just inside it on the gate's side of the player, or in the gateway
     */
    public record Observation(Pos feet, boolean built, boolean gateOpen, int food, List<Animal> animals, long tick, boolean middle, boolean ahead) {
        /** In the middle of its cell, with none ahead of it. */
        public Observation(Pos feet, boolean built, boolean gateOpen, int food, List<Animal> animals, long tick) {
            this(feet, built, gateOpen, food, animals, tick, true, false);
        }
    }

    /** What to do next. */
    public sealed interface Step {
        /** Build the pen: its fences and gate. */
        record Build() implements Step { }

        /** Walk toward {@code target} until within {@code range}, holding the food (or not), at most {@code leg} blocks. */
        record Go(Pos target, double range, boolean holdFood, int leg, String why) implements Step { }

        /** Open or shut the pen's gate, from within reach of it. */
        record Gate(boolean open, String why) implements Step { }

        /** Feed the animal, in reach, so it breeds. */
        record Feed(UUID animal, String why) implements Step { }

        /** Stand a second, holding the food (or not). */
        record Wait(boolean holdFood, String why) implements Step { }

        /** The ranch is done, or can go no further; the outcome in words. */
        record Done(String outcome, boolean bred) implements Step { }
    }

    /** How far it looks for animals round the pen, and leads one from. */
    public static final int RANGE = 32;
    /** Close enough that the animal follows the food; farther, it walks up to it again. */
    static final double FOLLOWING = 6;
    /** How far it walks before looking back for the animal it leads. */
    static final int LEG = 4;
    /** Behind by more than this, it waits for the animal to catch up. */
    static final double LAGGING = 4.5;
    /** Ticks it waits for a led animal to come into the pen, and for the young one, before giving up. */
    static final long COME_IN = 300, BIRTH = 600;
    /** Ticks it draws a following animal from one spot before trying the other. */
    static final long DRAW = 60;
    /** Ticks it waits for animals to move off the gate before opening it to go out anyway. */
    static final long CLEAR = 200;
    /** How near the middle of the cell inside the gate it walks before it opens it, and the times it walks to it from within that cell. */
    public static final double MIDDLE = 0.2;
    static final int MIDDLES = 3;
    /** Ticks a pair stands jammed at a way in one wide before it puts the food away, and how long it then waits. */
    static final long JAM = 100, LOOSEN = 200;
    /** Times it goes back out for one animal hung on the fence beside the gate, to bring it round in line again. */
    static final int RELINES = 2;
    /** Within this of an animal it feeds it (a player reaches three blocks to an entity's box). */
    static final double FEEDING = 2.5;
    /** Within this of the gate it works it. */
    static final double AT_GATE = 3;

    enum Phase { BUILD, FETCH, SHUT, BREED, LEAVE, RETURN, DONE }

    /** How many times it brings back animals that got out as it left, before it says one got away. */
    static final int RETURNS = 3;

    private final Pos origin;
    private final int width, depth;
    private final Kind kind;
    /**
     * Where the pen is walled in (M-06a's pasture ward): the spot two out from the doorway in the wall, in line with
     * it, that a led animal is brought up to from outside; null in the open.
     */
    private final Pos approach;
    private long alignSince = -1;
    /** When two of the kind were first seen jammed at a way in one wide; -1 while they are not. */
    private long jamSince = -1;
    /** When it began to wait for the animal it leads to catch up; -1 while it is close enough. */
    private long catchSince = -1;
    private Phase phase = Phase.BUILD;
    private UUID leading;
    /**
     * One of its kind standing in the open gateway while it waits inside for another to come in, drawn in first (F-22c129);
     * the one it was waiting on, led again once the gateway is clear; and when the drawing began.
     */
    private UUID blocker, behind;
    private long blockedSince = -1;
    private int relined;
    /**
     * The one it is on its way out to bring round to the gate, and since when (F-22c88): asked again before its walk out has begun, as the
     * game asks it, it is still going. Null while it is not.
     */
    private UUID rounding;
    private long roundSince = -1;
    /** Whether this go has been said yet, and what there is to say of it (F-22c88), for the log. */
    private boolean roundSaid;
    private String roundNote;
    private long waitingSince = -1, clearSince = -1, gatewaySince = -1;
    /** Whether its last step, and this one, was of its way out: with another step between, the next is another, its wait afresh (F-22c88b1). */
    private boolean wasOut, isOut;
    /** Whether its last step was its walk to the middle of the cell inside the gate, and whether that walk was refused this way out (F-22c88b1). */
    private boolean toGate, gateRefused;
    /** Whether the gate opened from inside has been said yet, this way out (F-22c88b1). */
    private boolean openSaid;
    /** Walks to that cell's middle from within the cell, this way out (F-22c88b1). */
    private int middled;
    /** What there is to say of the gate opened from inside, once a way out (F-22c88b1), for the log. */
    private String openNote;
    /** Whether the animal it leads has been brought round to the front of the gate. */
    private boolean lined;
    private final Set<UUID> givenUp = new HashSet<>();
    /** Why each it gave up on was given up, for {@link #diagnosis()}: kept when it tries them again. */
    private final java.util.Map<UUID, String> givenUpWhy = new java.util.LinkedHashMap<>();
    /** The one the last walk it asked for went toward, or whose last-seen spot it went to ({@link #goingToSpot}); none for others. */
    private UUID goingFor;
    private boolean goingToSpot;
    /** How many times it has gone back to the animals it gave up on. */
    private int retried, refetched;
    private static final int RETRIES = 2;
    /** Where it last saw each animal it might bring in, outside the pen; and how many such spots it has looked in. */
    private final java.util.Map<UUID, Pos> lastSeen = new java.util.HashMap<>();
    private int searched;
    /** Spots it looks in for strays before it gives them up; and how near it an animal is fetched though far from the gate. */
    private static final int SEARCHES = 3, NEAR = 16;
    /** How far from the gate it goes looking for a stray: twice the range it fetches from, and no farther. */
    private static final int SEARCH = 2 * RANGE;
    /** The young of its kind it saw as it first began to breed them (F-22c102); null until then. */
    private Set<UUID> youngAtBreed;
    private String outcome = "";
    private boolean bred;
    /** The animals it shut in, and the young born to them: those it checks are still in as it leaves. */
    private final Set<UUID> penned = new HashSet<>();
    private int returns;

    public Ranch(Pos origin, int width, int depth, Kind kind) {
        this(origin, width, depth, kind, null);
    }

    /** A pen walled in, its animals led in by a doorway, from {@code approach} two out from it (or null, in the open). */
    public Ranch(Pos origin, int width, int depth, Kind kind, Pos approach) {
        if (width < 5 || depth < 5 || width > 15 || depth > 15 || width % 2 == 0) {
            throw new IllegalArgumentException("A pen 5 to 15 blocks a side, an odd width so its gate is in the middle");
        }
        this.origin = origin;
        this.width = width;
        this.depth = depth;
        this.kind = kind;
        this.approach = approach;
    }

    public Kind kind() { return kind; }

    public Pos origin() { return origin; }

    public int width() { return width; }

    public int depth() { return depth; }

    /** The gate's block, in the middle of the south side. */
    public Pos gate() { return origin.add(width / 2, 0, depth - 1); }

    /** Just outside the gate, to the south. */
    public Pos outside() { return gate().add(0, 0, 1); }

    /** Out in front of the gate, a few blocks off: where a led animal is lined up with it. */
    public Pos front() { return gate().add(0, 0, 4); }

    /** Just inside the gate. */
    public Pos inner() { return gate().add(0, 0, -1); }

    /** Inside, across from the gate: where it stands for the animals to come in. */
    public Pos far() { return origin.add(width / 2, 0, 1); }

    /** Within the ring of fences. */
    public boolean inside(Pos at) {
        return at.x() > origin.x() && at.x() < origin.x() + width - 1 && at.z() > origin.z() && at.z() < origin.z() + depth - 1
                && Math.abs(at.y() - origin.y()) <= 2;
    }

    /** What it is doing, in words. */
    /**
     * What it gave up and how far it got with its tries, for the log: each animal it gave up on (its id's first eight
     * characters) and why, whether still given up or tried again since, and the counts of its searches, retries,
     * re-lines and re-fetches. Not spoken: the outcome it says is {@link Step.Done}'s.
     */
    public String diagnosis() {
        var gave = givenUpWhy.entrySet().stream()
                .map(e -> e.getKey().toString().substring(0, 8) + " " + e.getValue() + (givenUp.contains(e.getKey()) ? "" : ", tried again"))
                .toList();
        return "given up " + gave + "; searched " + searched + " of " + SEARCHES + ", retried " + retried + " of " + RETRIES
                + ", relined " + relined + " of " + RELINES + ", refetched " + refetched + "; leading "
                + (leading == null ? "none" : leading.toString().substring(0, 8));
    }

    public String phase() {
        return switch (phase) {
            case BUILD -> "building the pen";
            case FETCH -> "leading " + kind.plural() + " into the pen";
            case SHUT -> "shutting the gate";
            case BREED -> "breeding the " + kind.plural();
            case LEAVE -> "leaving the pen";
            case RETURN -> "bringing a " + kind.noun() + " back into the pen";
            case DONE -> outcome;
        };
    }

    public boolean done() { return phase == Phase.DONE; }

    public boolean bred() { return bred; }

    /** An animal of its kind it saw before the ranch began (as it chose to keep them), to look for there if it strays. */
    public void remember(UUID id, Pos at) {
        lastSeen.put(id, at);
    }

    public Step next(Observation seen) {
        goingFor = null;
        goingToSpot = false;
        toGate = false;
        wasOut = isOut;
        isOut = false;
        if (phase == Phase.DONE) return new Step.Done(outcome, bred);
        // Where it sees each grown one of its kind outside the pen, from the first: one may wander off while it builds.
        for (var a : seen.animals()) if (a.kind() == kind && a.adult() && !inside(a.at())) lastSeen.put(a.id(), a.at());
        if (!seen.built()) {
            phase = Phase.BUILD;
            return new Step.Build();
        }
        if (phase == Phase.BUILD) {
            phase = Phase.FETCH;
            // The herd it began with, the young too, counted penned at once: one that slips out through the open gate as it
            // goes in, before the gate shuts on them, is brought back before it is done (F-22c86: in CI on #344 a calf walked
            // out so, never counted, and the run said done with it outside).
            seen.animals().stream().filter(a -> a.kind() == kind && inside(a.at())).forEach(a -> penned.add(a.id()));
        }
        var adultsIn = seen.animals().stream().filter(a -> a.kind() == kind && a.adult() && inside(a.at())).toList();
        boolean in = inside(seen.feet());
        // Born since its breeding began, and out at the gate before it was counted (the gate opened meanwhile to fetch
        // one of the pair again): bred all the same, and penned, so that it is brought in as one that slipped out is.
        // Counting only young in the pen, the run took the pair for not ready to breed again and left with the lamb
        // outside (#359's CI) (F-22c102).
        if (youngAtBreed != null && !bred && phase != Phase.LEAVE && phase != Phase.RETURN) {
            var born = seen.animals().stream().filter(a -> a.kind() == kind && !a.adult() && !youngAtBreed.contains(a.id())
                    && a.at().distanceSquared(gate()) <= (long) RANGE * RANGE).toList();
            if (!born.isEmpty()) {
                bred = true;
                born.forEach(a -> penned.add(a.id()));
                seen.animals().stream().filter(a -> a.kind() == kind && inside(a.at())).forEach(a -> penned.add(a.id()));
                return leave(seen, "A young " + kind.noun() + " born in the pen");
            }
        }
        if (phase == Phase.RETURN) {
            var out = escaped(seen);
            if (out.isEmpty()) {
                phase = Phase.SHUT;
                leading = null;
                waitingSince = -1;
            } else {
                return fetch(seen, in, (int) seen.animals().stream().filter(a -> penned.contains(a.id()) && inside(a.at())).count(),
                        a -> out.contains(a.id()));
            }
        }
        if (phase == Phase.FETCH) {
            if (adultsIn.size() >= 2) {
                phase = Phase.SHUT;
                leading = null;
                waitingSince = -1;
            } else {
                return fetch(seen, in, adultsIn.size(), Animal::adult);
            }
        }
        if (phase == Phase.SHUT) {
            if (!in) {
                // Pushed out, or the pair walked in on its own: in through the gate first.
                if (!seen.gateOpen()) return gate(seen, true, outside(), false, "Open the gate");
                // Two in from the gate: within a block of the cell just inside it, it stood in the gateway, not in the
                // pen, and walked there again and again (one brought back that walked in on its own, the ranch
                // fixture on 2026-10-24).
                return go(inner().add(0, 0, -1), 1, false, 0, "Into the pen");
            }
            // Food put away first, so the animals stop following it to the gate.
            if (seen.gateOpen()) return gate(seen, false, inner(), false, "Shut the " + kind.plural() + " in");
            seen.animals().stream().filter(a -> a.kind() == kind && inside(a.at())).forEach(a -> penned.add(a.id()));
            // Brought back in after breeding: out again, the gate shut behind.
            if (bred) return leave(seen, outcome);
            // One that stood in the gateway as the gate shut is not in the pen: fetched again, not bred without. Bred without,
            // the pair "not ready", it left with one cow in the pen (the cattle fixture, once in ten).
            if (adultsIn.size() < 2) {
                phase = Phase.FETCH;
                return fetch(seen, in, adultsIn.size(), Animal::adult);
            }
            phase = Phase.BREED;
            // The young of its kind it sees as it first begins to breed them, anywhere: any other later is born of it.
            if (youngAtBreed == null) {
                youngAtBreed = new HashSet<>();
                seen.animals().stream().filter(a -> a.kind() == kind && !a.adult()).forEach(a -> youngAtBreed.add(a.id()));
            }
            waitingSince = -1;
        }
        if (phase == Phase.BREED) {
            // Born: a young one inside that was not about as breeding began (youngAtBreed), not a rise in the count of young
            // inside. A calf brought back in that still stood in the gateway as breeding began stepped in after the first
            // feed; counted, it was taken for one born, and the run left the pair unbred ("A young cow born in the pen" after
            // one feed, #685's CI; F-22c142).
            long young = seen.animals().stream().filter(a -> a.kind() == kind && !a.adult() && inside(a.at())
                    && (youngAtBreed == null || !youngAtBreed.contains(a.id()))).count();
            if (young > 0) {
                bred = true;
                seen.animals().stream().filter(a -> a.kind() == kind && inside(a.at())).forEach(a -> penned.add(a.id()));
                return leave(seen, "A young " + kind.noun() + " born in the pen");
            }
            // One that left the pen as the other was fed (pushed up onto the gate as it shut, and down outside) is fetched
            // again, not taken for one not ready: with one in the pen it left, the pair "not ready to breed again" (the
            // cattle fixture, once in ten).
            if (adultsIn.size() < 2) {
                phase = Phase.FETCH;
                return fetch(seen, in, adultsIn.size(), Animal::adult);
            }
            var inLove = adultsIn.stream().filter(Animal::inLove).toList();
            var ready = adultsIn.stream().filter(Animal::ready).sorted(Comparator.comparingLong(a -> a.at().distanceSquared(seen.feet()))).toList();
            // One walked out before the gate shut on the pair: fetched again, twice at most, rather than given up on
            // as not ready (the cattle fixture: "1 in the pen, 1 ready").
            if (adultsIn.size() < 2 && inLove.isEmpty() && refetched < RETRIES) {
                refetched++;
                phase = Phase.FETCH;
                return fetch(seen, in, adultsIn.size(), Animal::adult);
            }
            if (inLove.size() >= 2) {
                if (waitingSince < 0) waitingSince = seen.tick();
                if (seen.tick() - waitingSince > BIRTH) return leave(seen, "No young one came");
                return new Step.Wait(false, "Wait for the young " + kind.noun());
            }
            if (inLove.size() + ready.size() < 2) {
                return leave(seen, "The " + kind.plural() + " are not ready to breed again yet (" + adultsIn.size() + " in the pen, "
                        + ready.size() + " ready, " + inLove.size() + " in love)");
            }
            if (seen.food() <= 0) return leave(seen, "Out of " + foodName() + " to breed them");
            var next = ready.getFirst();
            if (Math.sqrt(next.at().distanceSquared(seen.feet())) > FEEDING) return go(next.at(), FEEDING - 0.5, true, 0, "Walk up to a " + kind.noun());
            return new Step.Feed(next.id(), "Feed a " + kind.noun() + " " + foodName());
        }
        // Leaving: out through the gate and shut it behind, the food put away so nothing follows.
        // In the gateway itself, with the gate open, it is not out yet: walked on out (F-22c105). Pushed into the gateway by
        // the cows as the gate opened, it was taken for out and the gate shut on it, which put it back in the pen; it opened
        // the gate again, 15 times, and looked back for the calf outside from within the shut pen (#417's CI).
        // And with the gate shut (F-22c124): in the gateway with the gate shut, it is not out either. Taken for out, it looked
        // back from within the shut gate's cell for a calf penned there with it, and its walk round to the gate's front had
        // no route ("1 got out", #493's CI): it opens the gate and walks on out, as from inside.
        boolean inGateway = seen.feet().x() == gate().x() && seen.feet().z() == gate().z();
        if (in || inGateway) return out(seen, "Open the gate to leave", "Out of the pen");
        if (seen.gateOpen()) {
            // One it penned standing in the gateway is neither in nor out, as the player there is not: the gate is not shut on
            // it while it is there, for a while, so that it steps in or out first (F-22c124). Shut on it, it was taken for one
            // that got out from where it stood in the shut gate's cell.
            boolean animalInGateway = seen.animals().stream().anyMatch(a -> penned.contains(a.id()) && a.at().x() == gate().x() && a.at().z() == gate().z());
            if (animalInGateway) {
                if (gatewaySince < 0) gatewaySince = seen.tick();
                if (seen.tick() - gatewaySince <= CLEAR) return new Step.Wait(false, "Wait for the " + kind.noun() + " to step off the gateway");
            }
            gatewaySince = -1;
            return gate(seen, false, outside(), false, "Shut the gate behind");
        }
        // The gate shut, it looks back: one that slipped out as it left is brought back in, a few times at most.
        var out = escaped(seen);
        if (!out.isEmpty() && returns < RETURNS && seen.food() > 0) {
            returns++;
            phase = Phase.RETURN;
            return next(seen);
        }
        if (!out.isEmpty()) outcome = outcome + "; " + out.size() + " got out";
        phase = Phase.DONE;
        return new Step.Done(outcome, bred);
    }

    /**
     * The walk it last asked for was refused: no route there the body would take (one it can come back from). Asked for
     * again it is refused again, over and over (the wheat fixture: thousands of times, for minutes, its cow past the
     * field's edge below a drop). So the one it walked toward, or led, is given up, and a spot where it looked for a stray
     * is crossed off as looked at; it goes on with the others, or leaves with what it has. Any other walk refused (into
     * or out of the pen, to the gate) is asked for again as before.
     */
    public void refused() {
        // Its walk to the gate's inner cell: the gate opened from where it stands, as before F-22c88b1; nothing given up for it.
        if (toGate) {
            toGate = false;
            gateRefused = true;
            return;
        }
        // Its way out to bring one round refused: that go spent, the one it goes for not given up for it (F-22c88).
        if (rounding != null) {
            endRound("its way out was refused");
            goingFor = null;
            goingToSpot = false;
            return;
        }
        if (goingFor == null) return;
        if (goingToSpot) {
            lastSeen.remove(goingFor);
            searched++;
        } else {
            givenUp.add(goingFor);
            givenUpWhy.put(goingFor, "its walk refused");
            lastSeen.remove(goingFor);
            if (goingFor.equals(leading)) leading = null;
        }
        goingFor = null;
        goingToSpot = false;
    }

    /** Its go at bringing one round spent without getting out: it waits inside again, as for any other (F-22c88). */
    private void endRound(String why) {
        roundNote = "its go at bringing the " + kind.noun() + " " + rounding.toString().substring(0, 8) + " round spent: " + why;
        rounding = null;
        roundSince = -1;
        waitingSince = -1;
    }

    /** What there is to say of its goes at bringing one round, once each, for the log (F-22c88); null when nothing. */
    public String takeRoundNote() {
        String note = roundNote;
        roundNote = null;
        return note;
    }

    /** Two or more of the kind outside in the row of {@code mouth}, within a block of it across: jammed at a way in one wide. */
    private boolean jammedAt(Observation seen, Pos mouth) {
        return seen.animals().stream().filter(a -> a.kind() == kind && !inside(a.at()) && a.at().z() == mouth.z()
                && Math.abs(a.at().x() - mouth.x()) <= 1).count() >= 2;
    }

    /** Those it shut in, now outside the pen within its reach. */
    private Set<UUID> escaped(Observation seen) {
        var out = new HashSet<UUID>();
        for (var a : seen.animals()) {
            if (penned.contains(a.id()) && !inside(a.at()) && a.at().distanceSquared(gate()) <= (long) RANGE * RANGE) out.add(a.id());
        }
        return out;
    }

    private Step fetch(Observation seen, boolean in, int adultsIn, java.util.function.Predicate<Animal> wanted) {
        // In the gate's own cell it is neither in nor out, as LEAVE has it (F-22c124): out of the gateway first, the gate opened
        // if shut, never a walk asked from there. Set in the shut gate's cell as it turned back for a calf outside, its walk
        // round to the gate's front had no standable start, was refused three times and the calf given up ("its walk
        // refused"), the run done "No cows in sight to bring in; 1 got out" (CI run 45143611807) (F-22c129).
        if (!in && seen.feet().x() == gate().x() && seen.feet().z() == gate().z()) return out(seen, "Open the gate", "Out of the gateway");
        // One of its kind in the open gateway while it waits inside keeps the one behind it out: drawn in off the gateway first,
        // counted penned, and then the one behind led again, its wait to come in begun again (F-22c129). Waited past instead,
        // the pig behind a piglet in the gateway was given up as one that "would not come in", the run done "Only one pig in
        // the pen; no other in sight; 2 got out" (main's CI, run 45277563010). One that will not come off the gateway in its
        // own wait to come in is given up likewise, never waited on for good.
        if (in && seen.gateOpen()) {
            var inGateway = seen.animals().stream().filter(a -> a.kind() == kind && a.at().x() == gate().x() && a.at().z() == gate().z()
                    && !givenUp.contains(a.id()) && (leading == null || !a.id().equals(leading) || a.id().equals(blocker))).findFirst();
            if (inGateway.isPresent() && (leading != null || blocker != null)) {
                var b = inGateway.get();
                if (!b.id().equals(blocker)) {
                    behind = blocker == null ? leading : behind;
                    blocker = b.id();
                    blockedSince = seen.tick();
                    penned.add(b.id());
                }
                leading = b.id();
                goingFor = b.id();
                waitingSince = -1;
                if (seen.tick() - blockedSince > COME_IN) {
                    givenUp.add(b.id());
                    givenUpWhy.put(b.id(), "would not come off the gateway");
                    leading = behind;
                    blocker = behind = null;
                    blockedSince = -1;
                    return new Step.Wait(false, "That " + kind.noun() + " will not come off the gateway");
                }
                String draw = "Draw the " + kind.noun() + " in off the gateway";
                return Math.sqrt(far().distanceSquared(seen.feet())) > 1.5 ? go(far(), 1, true, LEG, draw) : new Step.Wait(true, draw);
            }
        }
        if (blocker != null) {
            // The gateway clear: the one behind led again, its wait begun again.
            leading = behind;
            blocker = behind = null;
            blockedSince = -1;
            waitingSince = -1;
        }
        // Where it last saw each it might bring in: one that wanders off while it works is looked for there.
        for (var a : seen.animals()) {
            if (a.kind() == kind && wanted.test(a) && !inside(a.at())) lastSeen.put(a.id(), a.at());
            else lastSeen.remove(a.id());
        }
        var candidates = seen.animals().stream()
                .filter(a -> a.kind() == kind && wanted.test(a) && !inside(a.at()) && !givenUp.contains(a.id())
                        && (a.at().distanceSquared(gate()) <= (long) RANGE * RANGE || a.at().distanceSquared(seen.feet()) <= (long) NEAR * NEAR))
                .sorted(Comparator.comparingLong(a -> a.at().distanceSquared(seen.feet())))
                .toList();
        var lead = candidates.stream().filter(a -> a.id().equals(leading)).findFirst().or(() -> candidates.stream().findFirst());
        // Those it gave up on, still in sight, tried again, twice: two led in together crowd the gate and both were
        // given up as they waited their turn, and it left with both standing at the gate (the cattle fixture).
        if (lead.isEmpty() && !givenUp.isEmpty() && retried < RETRIES && seen.animals().stream().anyMatch(a -> givenUp.contains(a.id())
                && !inside(a.at()) && a.at().distanceSquared(gate()) <= (long) RANGE * RANGE)) {
            retried++;
            givenUp.clear();
            return new Step.Wait(true, "Try the " + kind.plural() + " again");
        }
        if (lead.isEmpty() && searched < SEARCHES) {
            // Out of sight now: to where it was last seen, the food in hand, as a player goes to look for a stray. A spot it
            // has reached and found empty is crossed off.
            // One in sight but far off, beyond the gate's reach and its own: walked toward, the food in hand.
            var far = seen.animals().stream().filter(a -> a.kind() == kind && wanted.test(a) && !inside(a.at()) && !givenUp.contains(a.id())
                            && a.at().distanceSquared(gate()) <= (long) SEARCH * SEARCH)
                    .min(Comparator.comparingLong(a -> a.at().distanceSquared(seen.feet())));
            if (far.isPresent()) {
                goingFor = far.get().id();
                return new Step.Go(far.get().at(), 2, true, 0, "Look for the other " + kind.noun() + ": toward the one in sight far off");
            }
            var visible = new HashSet<UUID>();
            for (var a : seen.animals()) visible.add(a.id());
            var stray = lastSeen.entrySet().stream().filter(e -> !visible.contains(e.getKey()) && !givenUp.contains(e.getKey())
                            && e.getValue().distanceSquared(gate()) <= (long) SEARCH * SEARCH)
                    .min(Comparator.comparingLong(e -> e.getValue().distanceSquared(seen.feet())));
            if (stray.isPresent()) {
                if (stray.get().getValue().distanceSquared(seen.feet()) <= 9) {
                    lastSeen.remove(stray.get().getKey());
                    searched++;
                    return new Step.Wait(true, "Not where it was");
                }
                goingFor = stray.get().getKey();
                goingToSpot = true;
                return new Step.Go(stray.get().getValue(), 2, true, 0, "Look for the other " + kind.noun() + " where it was last seen");
            }
        }
        if (lead.isEmpty()) {
            // One given up and still in sight is not "no other in sight" (F-22c88).
            boolean stood = seen.animals().stream().anyMatch(a -> a.kind() == kind && wanted.test(a) && !inside(a.at()) && givenUp.contains(a.id()));
            if (stood) return leave(seen, (adultsIn == 1 ? "Only one " + kind.noun() + " in the pen; " : "") + "one in sight would not come in");
            return leave(seen, adultsIn == 1 ? "Only one " + kind.noun() + " in the pen; no other in sight" : "No " + kind.plural() + " in sight to bring in");
        }
        if (seen.food() <= 0) return leave(seen, "No " + foodName() + " to lead " + kind.plural() + " with");
        var animal = lead.get();
        goingFor = animal.id();
        if (!animal.id().equals(leading)) {
            leading = animal.id();
            waitingSince = -1;
            lined = false;
            relined = 0;
        }
        // Two side by side at a way in one wide, the pasture's doorway or the pen's gate, outside at the foot of the wall or the
        // fence, each against it beside the way in, hold each other there for good, the player going in and out between them
        // (the cattle fixture's pair, in four runs of twenty, at the doorway and at the gate). With the food put away they
        // wander off it, to be led up again one behind the other.
        boolean jammed = jammedAt(seen, outside()) || approach != null && jammedAt(seen, new Pos(approach.x(), approach.y(), approach.z() - 1));
        if (!jammed && (jamSince < 0 || seen.tick() - jamSince <= JAM)) jamSince = -1;
        else if (jamSince < 0) jamSince = seen.tick();
        if (jamSince >= 0 && seen.tick() - jamSince > JAM) {
            if (seen.tick() - jamSince <= JAM + LOOSEN) return new Step.Wait(false, "Let the " + kind.plural() + " wander off the way in");
            jamSince = -1;
            alignSince = -1;
            waitingSince = -1;
        }
        double apart = Math.sqrt(animal.at().distanceSquared(seen.feet()));
        // Out, its way out is done; and with another one led, or that one come in, there is none to make (F-22c88).
        if (rounding != null && (!in || !rounding.equals(animal.id()))) rounding = null;
        if (in) lined = false;
        if (in) {
            if (apart > FOLLOWING + 4) {
                // Not following: out for it with the food put away, so the one inside stays.
                waitingSince = -1;
                return out(seen, "Open the gate", "Out for another " + kind.noun());
            }
            // On its way out to bring this one round, till it is out (F-22c88). Asked again before the walk out had begun, it began
            // its wait inside anew, and the go was spent without a step outside; with every go lost so, a cow behind the pen or
            // at its fence was given up as one that "would not come in" (CI runs 51248441146 and 51264015375).
            if (rounding != null) {
                if (seen.tick() - roundSince <= COME_IN) {
                    if (!roundSaid) {
                        roundSaid = true;
                        roundNote = "still on its way out to bring the " + kind.noun() + " " + rounding.toString().substring(0, 8) + " round to the gate";
                    }
                    return out(seen, "Open the gate", "Out to bring the " + kind.noun() + " round to the gate");
                }
                endRound("not out after " + COME_IN + " ticks");
            }
            // Following: across the pen for it to come in. One that will not come in is left, and another fetched.
            if (waitingSince < 0) waitingSince = seen.tick();
            // One hung on the fence beside the gate, after a while drawn from inside, is brought round in line with
            // the gate again from outside, a couple of times, rather than given up: following the food it had walked
            // into the fence there and stayed (the ranch fixture, about one suite run in three).
            boolean beside = animal.at().z() == outside().z() && animal.at().x() != outside().x()
                    && Math.abs(animal.at().x() - outside().x()) <= 2;
            // One behind the pen, outside a fence other than the gate's, walks straight at it inside and stays pressed to
            // that fence: brought round to the gate from outside likewise (a sheep behind the far fence, the own-ranch
            // fixtures; a cow past the pen's far corner, the cattle fixture in CI).
            beside |= !inside(animal.at()) && animal.at().z() < outside().z();
            if (beside && seen.tick() - waitingSince > 2 * DRAW && relined < RELINES) {
                relined++;
                waitingSince = -1;
                rounding = animal.id();
                roundSince = seen.tick();
                roundSaid = false;
                return out(seen, "Open the gate", "Out to bring the " + kind.noun() + " round to the gate");
            }
            if (seen.tick() - waitingSince > COME_IN) {
                givenUp.add(animal.id());
                givenUpWhy.put(animal.id(), "would not come in");
                leading = null;
                waitingSince = -1;
                return new Step.Wait(false, "That " + kind.noun() + " will not come in");
            }
            if (!seen.gateOpen()) return gate(seen, true, inner(), true, "Open the gate for the " + kind.noun());
            // An animal following the food goes straight for it and can hang against the fence beside the gate; drawn
            // from across the pen, then from just inside the gate, by turns, it finds its way in.
            boolean fromGate = (seen.tick() - waitingSince) / DRAW % 2 == 1;
            Pos stand = fromGate ? inner() : far();
            return Math.sqrt(stand.distanceSquared(seen.feet())) > 1.5
                    ? go(stand, 1, true, LEG, fromGate ? "Just inside the gate to draw the " + kind.noun() + " in" : "Across the pen for the " + kind.noun() + " to follow")
                    : new Step.Wait(true, "Wait for the " + kind.noun() + " to come in");
        }
        waitingSince = -1;
        // The one already in shut in whenever it is out for the next, until the next is lined up at the gate's front: shut
        // only for one far off, the gate stood open as the player led the second up, the first walked out of it and on
        // through the pasture, down its way in, and hemmed the player in there (#98's CI) (F-22c43).
        if (seen.gateOpen() && adultsIn > 0 && !lined) return gate(seen, false, outside(), false, "Shut the gate on the " + kind.noun() + " inside");
        if (apart > FOLLOWING) {
            return go(animal.at(), 3, true, 0, "Walk up to a " + kind.noun() + " with " + foodName());
        }
        if (apart > LAGGING) {
            // Waited for a while, at most: an animal that stops just out of reach (in the pasture's doorway, behind the
            // player that went on through it) was waited on until the fixture ran out, 382 times. Back to it, then.
            if (catchSince < 0) catchSince = seen.tick();
            if (seen.tick() - catchSince <= 2 * DRAW) return new Step.Wait(true, "Let the " + kind.noun() + " catch up");
            // Still outside a walled pasture after that, in line with its doorway or at the wall's foot beside it (gone
            // for the food straight into the wall): back out through the doorway, to bring it up in line and through
            // again. Walked back to it across the wall, the player went on to the gate without it, again and again (the
            // cattle fixture, a cow a block beside the doorway outside).
            // One walk, all the way out: in legs, the first ended by the front of the gate, where it took the animal
            // for lined up again and went back to the gate without it.
            if (approach != null && animal.at().z() >= approach.z() - 2 && seen.feet().z() < approach.z() - 2) {
                lined = false;
                // Up to the doorway again, the wait for it to come into line begins afresh: kept from the first time,
                // the player went straight back through with the animal still beside the doorway (the cattle fixture).
                alignSince = -1;
                return go(approach, 1, true, 0, "Back out through the doorway for the " + kind.noun());
            }
            return go(animal.at(), 2, true, 0, "Back to the " + kind.noun() + ", which has stopped following");
        }
        catchSince = -1;
        // Walled in, from outside: up to the doorway, the animal brought up behind in line with it, then straight
        // through without stopping in it. Stopped to let it catch up there, the player stood in the doorway and the
        // animal could not pass it (the pasture fixture, 2026-10-24); led straight for the food, it walked into the wall.
        if (approach != null && seen.feet().z() >= approach.z() - 1) {
            if (Math.sqrt(approach.distanceSquared(seen.feet())) > 1.5) {
                alignSince = -1;
                return go(approach, 1, true, LEG, "Lead the " + kind.noun() + " up to the doorway");
            }
            boolean behind = Math.abs(animal.at().x() - approach.x()) <= 1 && animal.at().z() > approach.z();
            // One at a time through a doorway one wide: two side by side each overhang the wall beside it, and neither
            // steps in past the other (the cattle fixture's pair stood so for thousands of ticks).
            boolean abreast = seen.animals().stream().anyMatch(other -> other.kind() == kind && !other.id().equals(animal.id())
                    && !inside(other.at()) && other.at().z() == animal.at().z() && Math.abs(other.at().x() - animal.at().x()) <= 1);
            if (alignSince < 0) alignSince = seen.tick();
            if ((!behind || abreast) && seen.tick() - alignSince <= DRAW) {
                return new Step.Wait(true, abreast ? "Let the " + kind.plural() + " come up one behind the other"
                        : "Let the " + kind.noun() + " come up behind, in line with the doorway");
            }
            // The wait is not begun again here: asked again before the walk through has run, it is the same walk. Begun
            // again, the second asking waited, and the walk was never made (the pasture fixture, 2026-10-24).
            lined = false;
            return go(front(), 1, true, 0, "Through the doorway, the " + kind.noun() + " behind");
        }
        // Round to the front of the gate first, so the animal comes up behind it in line with the gate rather than
        // along the fence, where going straight for the food walks it into the fence.
        if (!lined) {
            if (Math.sqrt(front().distanceSquared(seen.feet())) > 1.5) return go(front(), 1, true, LEG, "Lead the " + kind.noun() + " round to the front of the gate");
            lined = true;
        }
        if (!seen.gateOpen()) return gate(seen, true, outside(), true, "Open the gate");
        return go(far(), 1, true, LEG, "Lead the " + kind.noun() + " into the pen");
    }

    /**
     * Out of the pen with the food put away: the gate opened only once no animal stands just inside it (or after a
     * while), then one step out, so the gate stands open as briefly as it can.
     */
    private Step out(Observation seen, String open, String step) {
        // The same way out however long each walk of it takes: asked for only as a step ends, and one that gets nowhere takes 40 ticks and more.
        if (!wasOut) {
            clearSince = -1;
            gateRefused = false;
            middled = 0;
            openSaid = false;
        }
        isOut = true;
        if (!seen.gateOpen()) {
            boolean near = Math.sqrt(gate().distanceSquared(seen.feet())) <= AT_GATE;
            if (inside(seen.feet())) {
                // To the middle of the cell just inside the gate first, and the gate opened only with none of its kind ahead of it there
                // (F-22c88b1). Opened from two or three blocks back, through its herd, one between it and the gate was walked out ahead of
                // it, or it was pushed off its line and stood jammed in the open gateway while they went by: 9 of 109 leaves.
                // One wait for both, from within reach of the gate; then opened from where it stands, as before.
                if (near && clearSince < 0) clearSince = seen.tick();
                boolean over = near && seen.tick() - clearSince > CLEAR;
                if (!over) {
                    boolean there = seen.feet().equals(inner());
                    // In its cell and pushed to the side of it, its middle is walked to a few times at most: the herd is all about it.
                    if (!gateRefused && (!there || !seen.middle() && middled < MIDDLES)) {
                        if (there) middled++;
                        toGate = true;
                        return go(inner(), MIDDLE, false, 0, "To the gate, before opening it");
                    }
                    if (near && seen.ahead()) return new Step.Wait(false, "Wait for the " + kind.plural() + " to move off the gate");
                }
                if (near && !openSaid) openNote = (seen.tick() - clearSince) + " ticks from within reach of it" + (over ? ", its wait run out" : "")
                        + (gateRefused ? ", its walk to it refused" : "") + (seen.ahead() ? ", one ahead of it" : ", none ahead of it");
                openSaid |= near;
            } else {
                // In the shut gate's own cell, or outside: no cell inside it to walk to.
                boolean crowded = seen.animals().stream().anyMatch(a -> a.kind() == kind && inside(a.at()) && a.at().distanceSquared(inner()) <= 2);
                if (crowded && near) {
                    if (clearSince < 0) clearSince = seen.tick();
                    if (seen.tick() - clearSince <= CLEAR) return new Step.Wait(false, "Wait for the " + kind.plural() + " to move off the gate");
                }
            }
            return gate(seen, true, inner(), false, open);
        }
        clearSince = -1;
        gateRefused = false;
        middled = 0;
        openSaid = false;
        return go(outside(), 0.6, false, 0, step);
    }

    /** What there is to say of the gate opened from inside, once each time (F-22c88b1), for the log; null when nothing. */
    public String takeOpenNote() {
        String note = openNote;
        openNote = null;
        return note;
    }

    /** Work the gate from within reach of it, else walk to {@code from} beside it first. */
    private Step gate(Observation seen, boolean open, Pos from, boolean food, String why) {
        if (Math.sqrt(gate().distanceSquared(seen.feet())) <= AT_GATE) return new Step.Gate(open, why);
        return go(from, 1, food, food ? LEG : 0, "To the gate: " + why.toLowerCase(java.util.Locale.ROOT));
    }

    private Step leave(Observation seen, String why) {
        phase = Phase.LEAVE;
        rounding = null;
        outcome = why;
        return next(seen);
    }

    private static Step go(Pos target, double range, boolean food, int leg, String why) {
        return new Step.Go(target, range, food, leg, why);
    }

    private String foodName() {
        return kind.food.getFirst().substring(VanillaIds.NAMESPACE.length()).replace('_', ' ');
    }
}
