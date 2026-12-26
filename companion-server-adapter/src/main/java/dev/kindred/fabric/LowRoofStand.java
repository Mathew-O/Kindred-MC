package dev.kindred.fabric;

import dev.kindred.core.survival.LowRoof;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * In plain terms: losing to an enderman, a player puts a low roof over itself, two blocks high, and strikes the enderman's legs
 * from under it. An enderman is nearly three blocks tall: it can't come in, and it strikes only what it sees, its eyes to the
 * player's, with the roof in between.
 *
 * Technical: F-25c6i17a and b ({@link LowRoof} says when). STAGED in a passage, 60 of 60 endermen killed for one blow in all, where 35 of 60
 * players died as it was. A block goes over the player's head, and over each of the eight cells beside it that an enderman fits
 * in, at the player's level or one below: one standing off a corner sees in past the block overhead. Nothing here is a wall: the
 * way stays open. An enderman does not forget a player it once saw, in no time and out of any sight, so waiting it out is no
 * way; it is struck. One player's state, asked on the server's thread.
 */
final class LowRoofStand {
    static final String ROOF = "Low roof: a block over ", FIGHT = "Fight enderman from under a low roof", WAIT = "Low roof: wait for the enderman";
    /** Blocks it takes at most; with more to cover it is open ground, and as before. */
    static final int MOST = 5;
    /** Ticks for the roof to be up and the enderman struck once, and with no blow landed after that, before it is given up. */
    static final int NO_HEADWAY = 400;
    /** Ticks an enderman given up on so is met as before. */
    static final int ASIDE = 2400;
    /** Ticks it stays under its roof with the enderman out of the way: one that blinked off is back in a moment, and forgets nothing. */
    static final int BACK_SOON = 100;
    /** How far off one after the player still counts as after it. */
    private static final double FAR = 32;
    /** How far off one is for its pearl: seen, and near enough to come when looked at. */
    static final double DRAWN = 24;

    /** What the campaign lends: a block placed by its own rules, and the ground as it reads it. */
    interface Ground {
        Optional<PortalRunCampaign.Task> place(BlockPos cell, String label);
        boolean passable(BlockPos cell);
        boolean opening(BlockPos cell);
        boolean occupied(BlockPos cell);
        /** Whether it holds any block a roof can be made of that an enderman can't carry off. */
        boolean holdsLasting();
    }

    private long calledAt;
    private UUID foe, aside;
    private long asideUntil = Long.MIN_VALUE, headwayAt;
    private LowRoof.Why why = LowRoof.Why.NOT;
    private double foeHealth = -1, landed;
    private float lastBlow = LowRoof.BLOW, health = -1;
    private int blowsTaken, blocks;
    private boolean told;

    /** The enderman after the player, the nearest within {@link #FAR}; null with none. */
    static EndermanEntity after(ServerPlayerEntity player) {
        return player.getServerWorld().getEntitiesByClass(EndermanEntity.class, player.getBoundingBox().expand(FAR, 16, FAR),
                mob -> mob.isAlive() && mob.getTarget() == player && mob.squaredDistanceTo(player) <= FAR * FAR).stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** Another mob on foot after the player and within reach, a cube or slime not counted: a roof keeps none of those off. */
    static boolean otherInReach(ServerPlayerEntity player) {
        return !Threats.in(player.getServerWorld(), player.getBoundingBox().expand(3, 1.5, 3),
                mob -> mob.isAlive() && !(mob instanceof EndermanEntity) && !(mob instanceof SlimeEntity) && mob.getTarget() == player && !Threats.airborne(mob)
                        && player.distanceTo(mob) < 3 && player.canSee(mob), player, "low roof").isEmpty();
    }

    /** What each blow takes, either way, read every tick from the health of the two: as a player sees it. */
    void watch(ServerPlayerEntity player) {
        float now = player.getHealth();
        // The last thing that hurt it, not the hurt flash: one struck before its own turn in the tick has that a tick on already.
        var source = player.getRecentDamageSource();
        if (health >= 0 && now < health && source != null && source.getAttacker() instanceof EndermanEntity) {
            lastBlow = health - now;
            if (why != LowRoof.Why.NOT) blowsTaken++;
        } else if (health >= 0 && now < health && why != LowRoof.Why.NOT && source != null && source.getAttacker() instanceof SlimeEntity) {
            KindredMod.LOGGER.info("F-25c6i17a: {} struck under its roof by a {}: {}", player.getName().getString(),
                    net.minecraft.registry.Registries.ENTITY_TYPE.getId(source.getAttacker().getType()).getPath(), one(health - now));
        }
        health = now;
        var mob = after(player);
        if (mob == null) return;
        double believed = NativePlayerBody.believedHealth(player, mob);
        if (mob.getUuid().equals(foe) && foeHealth > believed) {
            landed = foeHealth - believed;
            headwayAt = player.getServerWorld().getServer().getTicks();
        }
        if (!mob.getUuid().equals(foe) && why == LowRoof.Why.NOT) landed = 0;
        if (why == LowRoof.Why.NOT || mob.getUuid().equals(foe)) {
            foe = mob.getUuid();
            foeHealth = believed;
        }
    }

    /** Whether the player is to be under a roof now, or finishing; what {@link PortalRunCampaign#stopFor} asks of a fight under way. */
    LowRoof.Why why(ServerPlayerEntity player, EndermanEntity wanted) {
        var mob = after(player);
        long tick = player.getServerWorld().getServer().getTicks();
        if (!player.isAlive() || otherInReach(player)) return LowRoof.Why.NOT;
        if (mob == null && wanted == null) return why != LowRoof.Why.NOT && foeAlive(player) && tick - calledAt <= BACK_SOON ? why : LowRoof.Why.NOT;
        UUID id = (mob != null ? mob : wanted).getUuid();
        if (id.equals(aside) && tick < asideUntil) return LowRoof.Why.NOT;
        // Once under it, it stays till the enderman is dead or gone: healed past ten there, it does not step out to it.
        calledAt = tick;
        // Nor does the one it wants a pearl of slip its mind for the roof between them.
        if (why != LowRoof.Why.NOT && mob != null) return why;
        // Only one that comes near is met so: far off, it is not yet losing to it.
        if (mob != null && why == LowRoof.Why.NOT && wanted == null && player.squaredDistanceTo(mob) > 16 * 16) return LowRoof.Why.NOT;
        return LowRoof.why(mob != null, player.getHealth(), lastBlow, mob == null ? wanted.getHealth() : NativePlayerBody.believedHealth(player, mob), landed, wanted != null);
    }

    /** Whether the enderman it stands against is, for all it knows, alive: not killed by its own blow or gone from the world. */
    private boolean foeAlive(ServerPlayerEntity player) {
        return foe != null && !(player.getServerWorld().getEntity(foe) instanceof EndermanEntity mob && !mob.isAlive()) && player.getServerWorld().getEntity(foe) != null;
    }

    /** The blocks its roof still wants from {@code feet}: over its head first, then over each cell beside it an enderman fits in. */
    static List<BlockPos> wanted(BlockPos feet, Ground ground, ServerWorld world) {
        var cells = new ArrayList<BlockPos>();
        if (ground.opening(feet.up(2))) cells.add(feet.up(2));
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0) continue;
            BlockPos beside = feet.add(dx, 0, dz);
            for (int down = 0; down >= -1; down--) {
                BlockPos floor = beside.up(down);
                if (!ground.passable(floor)) break; // Solid: none stands in it, nor under it.
                if (ground.passable(floor.down())) continue; // No floor there; one lower, perhaps.
                if (ground.passable(floor.up()) && ground.opening(floor.up(2))) cells.add(floor.up(2));
                break;
            }
        }
        return cells;
    }

    /**
     * Its step under a low roof, or none: a block for it, the strike from under it, or a wait for the enderman to come near.
     * {@code wanted} is the one it wants a pearl of in the stage of looking for them, the hunt held off for its health; or null.
     */
    Optional<PortalRunCampaign.Task> step(ServerPlayerEntity player, EndermanEntity wanted, Ground ground) {
        long tick = player.getServerWorld().getServer().getTicks();
        var now = why(player, wanted);
        var mob = after(player) != null ? after(player) : wanted;
        if (now != LowRoof.Why.NOT && mob == null) return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), WAIT));
        if (now == LowRoof.Why.NOT) {
            ended(player, mob == null ? "the enderman dead or gone" : otherInReach(player) ? "another mob in reach" : "no longer called for", tick);
            return Optional.empty();
        }
        BlockPos feet = player.getBlockPos();
        if (!player.getServerWorld().getFluidState(feet).isEmpty()) return Optional.empty();
        // Off its feet from a blow, in its stand: it stays and strikes back. Left to what else it had in mind it broke its own roof for a
        // way up, or backed off to the passage's end, and the roof it left kept the enderman from ever coming near (STAGED, 1 of 30).
        if (!player.isOnGround()) return why != LowRoof.Why.NOT && inReach(player, mob) ? Optional.of(strike(player, mob, true)) : Optional.empty();
        var cells = wanted(feet, ground, player.getServerWorld());
        if (why == LowRoof.Why.NOT) {
            if (cells.size() > MOST) {
                aside(player, mob, "open ground: " + cells.size() + " cells to cover", tick);
                return Optional.empty();
            }
            why = now;
            blowsTaken = blocks = 0;
            headwayAt = tick;
            foe = mob.getUuid();
            foeHealth = NativePlayerBody.believedHealth(player, mob);
            told = true;
            KindredMod.LOGGER.info("F-25c6i17a: {} goes under a low roof, {}: health {}, its last blow {}, the enderman's health {}, its own last blow on it {}, {} block(s) wanted (tick {})",
                    player.getName().getString(), now == LowRoof.Why.LOSING ? "losing to an enderman" : "for its pearl", one(player.getHealth()), one(lastBlow), one(foeHealth), one(landed), cells.size(), tick);
        }
        if (tick - headwayAt > NO_HEADWAY) {
            aside(player, mob, "no blow landed in " + NO_HEADWAY + " ticks", tick);
            return Optional.empty();
        }
        boolean overhead = cells.contains(feet.up(2));
        for (BlockPos cell : cells) {
            // The enderman in it, or a step from it: knocked back first. A block that finds it back there is refused, and the cell then
            // passed over for minutes as one that can't be built in.
            if (ground.occupied(cell) || !cell.equals(feet.up(2)) && near(player, cell)) continue;
            var place = ground.place(cell, ROOF + (cell.equals(feet.up(2)) ? "its head" : "the cell beside it") + " at " + cell.toShortString());
            if (place.isPresent()) {
                if (blocks++ == 0 && !ground.holdsLasting()) KindredMod.LOGGER.info("F-25c6i17a: {} has no stone kind for its roof: of what it has, which an enderman can carry off", player.getName().getString());
                return place;
            }
            if (cell.equals(feet.up(2))) {
                aside(player, mob, "nothing to set the block over its head against", tick);
                return Optional.empty();
            }
        }
        // The enderman stands where the block over its head goes: struck out of there, and no step taken.
        if (overhead) return inReach(player, mob) ? Optional.of(strike(player, mob, true)) : Optional.empty();
        if (player.squaredDistanceTo(mob) > (mob.getTarget() == player ? 16 * 16 : DRAWN * DRAWN)) return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), WAIT));
        // In a cell still open: every blow it landed, STAGED, came as it stepped back into one.
        return Optional.of(strike(player, mob, !cells.isEmpty()));
    }

    /** After the player and near enough to be struck. */
    private static boolean inReach(ServerPlayerEntity player, EndermanEntity mob) {
        return mob.getTarget() == player && player.squaredDistanceTo(mob) <= 4 * 4;
    }

    /** The strike from where it stands: one blow that knocks the enderman back ({@code push}), or till it is dead; one not after it yet is looked at till it comes. */
    private static PortalRunCampaign.Task strike(ServerPlayerEntity player, EndermanEntity mob, boolean push) {
        var args = new java.util.HashMap<>(PortalRunCampaign.strike(player, mob, FIGHT).args());
        args.put("roof", "true");
        args.put("pearl", "true");
        if (mob.getTarget() != player) args.put("draw", "true");
        else if (push) args.put("push", "true");
        return new PortalRunCampaign.Task("native_fight", Map.copyOf(args), FIGHT);
    }

    /** Whether the wait under its roof ends: the enderman is back, near enough to be struck. */
    boolean back(ServerPlayerEntity player) {
        var mob = after(player);
        return mob != null && player.squaredDistanceTo(mob) <= 4 * 4;
    }

    /** Whether an enderman stands so near {@code cell}'s column that it is in it before a block is. */
    private static boolean near(ServerPlayerEntity player, BlockPos cell) {
        return !player.getServerWorld().getEntitiesByClass(EndermanEntity.class, new net.minecraft.util.math.Box(cell).expand(0.25, 3, 0.25), MobEntity::isAlive).isEmpty();
    }

    /** Whether a block its roof still wants can go in now: the fight from under it is stopped for that. */
    private boolean gap(ServerPlayerEntity player, Ground ground) {
        if (why == LowRoof.Why.NOT) return false;
        for (BlockPos cell : wanted(player.getBlockPos(), ground, player.getServerWorld())) {
            if (!ground.occupied(cell) && !near(player, cell) && ground.place(cell, ROOF).isPresent()) return true;
        }
        return false;
    }

    static final String FIRST = "Losing to the enderman; under a low roof first";

    /** Whether a fight in the open, or a back-off, is to end for its roof: losing, on its feet, and with a roof to be had here. */
    boolean due(ServerPlayerEntity player, Ground ground) {
        if (!player.isOnGround() || !player.getServerWorld().getFluidState(player.getBlockPos()).isEmpty() || why(player, null) != LowRoof.Why.LOSING) return false;
        var cells = wanted(player.getBlockPos(), ground, player.getServerWorld());
        BlockPos overhead = player.getBlockPos().up(2);
        return cells.size() <= MOST && (!cells.contains(overhead) || ground.place(overhead, ROOF).isPresent());
    }

    /** Why the fight from under its roof should stop, or null: a gap that can be shut now, or the stand no longer called for. */
    String stopsFight(ServerPlayerEntity player, EndermanEntity wanted, Ground ground) {
        if (why(player, wanted) == LowRoof.Why.NOT) return "No longer under its low roof for an enderman";
        if (gap(player, ground)) return "A gap in its low roof; shut it first";
        return null;
    }

    private void aside(ServerPlayerEntity player, EndermanEntity mob, String reason, long tick) {
        aside = mob.getUuid();
        asideUntil = tick + ASIDE;
        if (why == LowRoof.Why.NOT) KindredMod.LOGGER.info("F-25c6i17a: {} finds no low roof here, {}; met as before (tick {})", player.getName().getString(), reason, tick);
        else ended(player, "given up: " + reason, tick);
    }

    /** The stand over, said once: how it ended, the blows it took under its roof and the blocks it spent. */
    private void ended(ServerPlayerEntity player, String how, long tick) {
        if (why == LowRoof.Why.NOT) return;
        why = LowRoof.Why.NOT;
        landed = 0;
        if (told) KindredMod.LOGGER.info("F-25c6i17a: {} done under its low roof, {}: health {}, {} blow(s) taken there, {} block(s) (tick {})", player.getName().getString(), how,
                one(player.getHealth()), blowsTaken, blocks, tick);
        told = false;
    }

    /** Let go of at a death or a new goal. */
    void clear() {
        why = LowRoof.Why.NOT;
        foe = aside = null;
        landed = 0;
        foeHealth = health = -1;
        lastBlow = LowRoof.BLOW;
        told = false;
    }

    /** A block an enderman can't carry off: not of its own list (dirt kinds, sand, gravel, clay, nylium). */
    static boolean lasting(Item item) {
        return item instanceof BlockItem block && !holdable(block.getBlock().getDefaultState());
    }

    private static boolean holdable(BlockState state) { return state.isIn(BlockTags.ENDERMAN_HOLDABLE); }

    private static String one(double value) { return String.format(Locale.ROOT, "%.1f", value); }
}
