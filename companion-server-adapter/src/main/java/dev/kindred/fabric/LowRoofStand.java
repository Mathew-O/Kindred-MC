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
import net.minecraft.util.math.Vec3d;

/**
 * In plain terms: losing to an enderman, a player puts a low roof over itself, two blocks high, and strikes the enderman's legs
 * from under it. An enderman is nearly three blocks tall: it can't come in, and it strikes only what it sees, its eyes to the
 * player's, with the roof in between.
 *
 * Technical: F-25c6i17a and b ({@link LowRoof} says when). STAGED in a passage, 120 of 120
 * endermen killed and no player dead. A block goes over the player's head, and over each of the eight cells beside it that an enderman fits
 * in, at the player's level or one below: one standing off a corner sees in past the block overhead. Nothing here is a wall: the
 * way stays open. An enderman does not forget a player it once saw, in no time and out of any sight, so waiting it out is no
 * way; it is struck. One player's state, asked on the server's thread.
 */
final class LowRoofStand {
    static final String ROOF = "Low roof: a block over ", FIGHT = "Fight enderman from under a low roof", WAIT = "Low roof: wait for the enderman", ALONG = "Low roof: along under it toward the enderman";
    /** Ticks for the roof to be up and the enderman struck once, and with no blow landed after that, before it is given up. */
    static final int NO_HEADWAY = 400;
    /** Ticks it looks one in the eye from under its roof before it leaves it: one that can come is after it within a second or two. */
    static final int NOT_DRAWN = 100;
    /** Ticks with no blow landed and none to be had from where it stands, before it goes along under its roof to where there is (F-25c6i17d). */
    static final int OUT_OF_REACH = 60;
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
        /** Whether something is there to set a block against. */
        boolean solid(BlockPos cell);
        /** Whether a block may go there by the campaign's rules, whatever there is to set it against. */
        boolean allowed(BlockPos cell);
        /** How many blocks it holds that a roof can be made of. */
        int blocks();
        /** A mob that shoots, after the player and in sight: a roof keeps no shot off. */
        boolean shotAt();
        /** Whether it holds any block a roof can be made of that an enderman can't carry off. */
        boolean holdsLasting();
    }

    private long calledAt;
    private UUID foe, aside;
    private long asideUntil = Long.MIN_VALUE, headwayAt, begunAt, drawnFrom, seenAt, saidAt = Long.MIN_VALUE / 2;
    /** Where something other than an enderman or a cube hurt it under its roof: none again within two blocks of there. */
    private BlockPos hurtAt;
    /** The last such place, kept after it has left it: it goes along to no cell within two blocks of there (F-25c6i17d). */
    private BlockPos hurtLast;
    /** Its enderman's death, as the player saw it. */
    private boolean foeDead;
    private String name = "";
    private LowRoof.Why why = LowRoof.Why.NOT;
    private double foeHealth = -1;
    private float lastBlow, health = -1;
    private int blowsTaken, blocks;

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

    /** What each blow takes, either way, from the health of the two, and what else hurts it: asked at each decision, and each tick of its fight. */
    void watch(ServerPlayerEntity player) {
        float now = player.getHealth();
        long tick = player.getServerWorld().getServer().getTicks();
        boolean standing = why != LowRoof.Why.NOT;
        if (standing) seenAt = tick;
        name = player.getName().getString();
        if (health >= 0 && now < health) {
            // The last thing that hurt it, not the hurt flash: one struck before its own turn in the tick has that a tick on already.
            var source = player.getRecentDamageSource();
            var by = source == null ? null : source.getAttacker();
            if (by instanceof EndermanEntity) {
                lastBlow = health - now;
                if (standing) blowsTaken++;
            } else if (standing && by instanceof SlimeEntity) {
                KindredMod.LOGGER.info("F-25c6i17a: {} struck under its roof by a {}: {}", name, net.minecraft.registry.Registries.ENTITY_TYPE.getId(by.getType()).getPath(), one(health - now));
            } else if (standing) {
                hurtAt = hurtLast = SupportLevel.standsIn(player);
                KindredMod.LOGGER.info("F-25c6i17a: {} hurt under its roof by {}: {}", name, source == null ? "no one" : source.getName(), one(health - now));
            }
        }
        health = now;
        if (hurtAt != null && !hurtAt.isWithinDistance(SupportLevel.standsIn(player), 2)) hurtAt = null;
        // Dead as it saw it, whole or in part, as one struck from under its roof is. One out of its sight may be anything.
        if (foe != null && player.getServerWorld().getEntity(foe) instanceof EndermanEntity mob && !mob.isAlive()
                && (player.canSee(mob) || NativePlayerBody.seenPart(player, mob) != null)) foeDead = true;
        var mob = after(player);
        // One struck with its eyes behind the roof doesn't turn on the player, and is none the less struck (F-25c6i17f).
        if (mob == null && standing && struckHidden && foe != null && player.getServerWorld().getEntity(foe) instanceof EndermanEntity by && by.isAlive()) mob = by;
        if (mob == null) return;
        double believed = NativePlayerBody.believedHealth(player, mob);
        if (mob.getUuid().equals(foe) && foeHealth > believed) {
            headwayAt = tick;
            // One it can't see is neither after it nor wanted: a blow landed on it says it is still there (F-25c6i17f).
            if (standing) calledAt = tick;
        }
        if (!standing || mob.getUuid().equals(foe)) stands(mob, believed);
    }

    private void stands(EndermanEntity mob, double believed) {
        if (!mob.getUuid().equals(foe)) foeDead = false;
        foe = mob.getUuid();
        foeHealth = believed;
    }

    /** Whether the player is to be under a roof now; what {@link PortalRunCampaign#stopFor} asks of a fight under way. */
    LowRoof.Why why(ServerPlayerEntity player, EndermanEntity wanted, Ground ground) {
        var mob = after(player);
        long tick = player.getServerWorld().getServer().getTicks();
        boolean standing = why != LowRoof.Why.NOT;
        if (!player.isAlive() || otherInReach(player) || hurtAt != null || player.isInsideWall()
                || !player.getServerWorld().getFluidState(player.getBlockPos()).isEmpty()) return LowRoof.Why.NOT;
        if (!standing && ground.shotAt()) return LowRoof.Why.NOT;
        if (mob == null && wanted == null) return standing && foe != null && !foeDead && tick - calledAt <= BACK_SOON ? why : LowRoof.Why.NOT;
        UUID id = (mob != null ? mob : wanted).getUuid();
        if (id.equals(aside) && tick < asideUntil) return LowRoof.Why.NOT;
        // Once under it, it stays till the enderman is dead or gone: healed past ten there, it does not step out to it.
        calledAt = tick;
        // Nor does the one it wants a pearl of slip its mind for the roof between them.
        if (standing && mob != null) return why;
        // Only one that comes near is met so: far off, it is not yet losing to it.
        if (mob != null && !standing && wanted == null && player.squaredDistanceTo(mob) > 16 * 16) return LowRoof.Why.NOT;
        return LowRoof.why(mob != null, player.getHealth(), wanted != null);
    }

    /**
     * Why no whole roof can be had over {@code cells} from {@code feet}, or null: too few blocks for them all, or a cell with nothing to
     * set its block against, those before it counted. Read from the ground as it is each time it is asked, so what was refused in
     * the open is not held against the tunnel two steps on.
     */
    static String cannot(BlockPos feet, List<BlockPos> cells, Ground ground) {
        if (cells.size() > ground.blocks()) return cells.size() + " cell(s) to cover, " + ground.blocks() + " block(s)";
        var left = new ArrayList<BlockPos>(cells);
        var set = new java.util.HashSet<BlockPos>();
        for (boolean more = true; more; ) {
            more = false;
            for (var each = left.iterator(); each.hasNext(); ) {
                BlockPos cell = each.next();
                if (!ground.allowed(cell)) return "no block may go at " + cell.toShortString();
                boolean held = false;
                for (var side : net.minecraft.util.math.Direction.values()) {
                    BlockPos by = cell.offset(side);
                    held |= set.contains(by) || !by.equals(feet) && !by.equals(feet.up()) && ground.solid(by);
                }
                if (!held) continue;
                set.add(cell);
                each.remove();
                more = true;
            }
        }
        return left.isEmpty() ? null : "nothing to set a block against at " + left.getFirst().toShortString();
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
        var now = why(player, wanted, ground);
        var mob = after(player) != null ? after(player) : wanted;
        if (now != LowRoof.Why.NOT && mob == null && why == LowRoof.Why.FOR_ITS_PEARL && player.isOnGround()) {
            // None it wants in sight any more: one may stand right by it with its eyes behind the roof, its legs in view (F-25c6i17f).
            BlockPos feet = SupportLevel.standsIn(player);
            var cells = wanted(feet, ground, player.getServerWorld());
            var knocked = cells.contains(feet.up(2)) ? Optional.<PortalRunCampaign.Task>empty() : knock(player, cells, tick);
            if (knocked.isPresent()) return knocked;
        }
        if (now != LowRoof.Why.NOT && mob == null) return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), WAIT));
        if (now == LowRoof.Why.NOT) {
            ended(hurtAt != null ? "hurt there by something else" : mob == null ? "the enderman dead or gone" : otherInReach(player) ? "another mob in reach" : "no longer called for", tick);
            return Optional.empty();
        }
        BlockPos feet = SupportLevel.standsIn(player); // Not the soul sand it stands on (F-25c6n11a): its own head is no cell for a roof.
        // Off its feet from a blow, in its stand: it stays and strikes back. Left to what else it had in mind it broke its own roof for a
        // way up, or backed off to the passage's end, and the roof it left kept the enderman from ever coming near.
        if (!player.isOnGround()) return why != LowRoof.Why.NOT && inReach(player, mob) ? Optional.of(strike(player, mob, true)) : Optional.empty();
        var cells = wanted(feet, ground, player.getServerWorld());
        if (why == LowRoof.Why.NOT) {
            String cannot = cannot(feet, cells, ground);
            if (cannot != null) {
                if (tick - saidAt >= 100) {
                    saidAt = tick;
                    KindredMod.LOGGER.info("F-25c6i17a: {} finds no low roof at {}, {}; met as before there (tick {})", player.getName().getString(), feet.toShortString(), cannot, tick);
                }
                return Optional.empty();
            }
            why = now;
            begunAt = seenAt = tick;
            drawnFrom = 0;
            blowsTaken = blocks = 0;
            headwayAt = tick;
            stands(mob, NativePlayerBody.believedHealth(player, mob));
            KindredMod.LOGGER.info("F-25c6i17a: {} goes under a low roof, {}: health {}, its last blow {}, the enderman's health {}, {} block(s) wanted, {} held (tick {})",
                    player.getName().getString(), now == LowRoof.Why.LOSING ? "losing to an enderman" : "for its pearl", one(player.getHealth()), one(lastBlow), one(foeHealth), cells.size(), ground.blocks(), tick);
        }
        if (tick - headwayAt > NO_HEADWAY) {
            aside = mob.getUuid();
            asideUntil = tick + ASIDE;
            ended("given up: no blow landed in " + NO_HEADWAY + " ticks", tick);
            return Optional.empty();
        }
        if (cells.size() > ground.blocks()) {
            ended("given up: " + cells.size() + " cell(s) to cover, " + ground.blocks() + " block(s)", tick);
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
        }
        // Over its head it goes first where it can; with only a block beside to set it against, after that one.
        if (overhead && !ground.occupied(feet.up(2))) {
            ended("given up: no block goes over its head", tick);
            return Optional.empty();
        }
        // The enderman stands where the block over its head goes: struck out of there, and no step taken.
        if (overhead) return inReach(player, mob) ? Optional.of(strike(player, mob, true)) : Optional.empty();
        // One not after it yet, in a cell of its roof or against it: its eyes are behind the roof, so no look draws it, and it may stand there
        // for good. A blow does both, with health for two of its own (F-25c6i17f).
        var knocked = wanted == null ? Optional.<PortalRunCampaign.Task>empty() : knock(player, cells, tick);
        if (knocked.isPresent()) return knocked;
        // One not after it yet is drawn only from under a whole roof; one that stands in a cell of it, waited out.
        if (mob.getTarget() != player && !cells.isEmpty()) {
            if (cells.stream().anyMatch(cell -> ground.occupied(cell) || near(player, cell))) return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), WAIT));
            ended("given up: a cell of it stays open", tick);
            return Optional.empty();
        }
        if (player.squaredDistanceTo(mob) > (mob.getTarget() == player ? 16 * 16 : DRAWN * DRAWN)) return Optional.of(new PortalRunCampaign.Task("native_wait", Map.of("seconds", "1"), WAIT));
        var along = along(player, mob, cells, ground);
        if (along.isPresent()) {
            if (tick - alongSaidAt > NO_HEADWAY) KindredMod.LOGGER.info("F-25c6i17d: {} goes along under its roof from {} to {}, the enderman {} off and out of reach: health {} (tick {})",
                    player.getName().getString(), feet.toShortString(), along.get().toShortString(), one(player.distanceTo(mob)), one(player.getHealth()), tick);
            alongSaidAt = tick;
            return Optional.of(PortalRunCampaign.go(along.get(), 0.3, false, ALONG));
        }
        if (mob.getTarget() == player) drawnFrom = 0;
        else if (drawnFrom == 0) drawnFrom = tick;
        else if (tick - drawnFrom > NOT_DRAWN) {
            aside = mob.getUuid();
            asideUntil = tick + ASIDE;
            ended("given up: looked at for " + NOT_DRAWN + " ticks, it doesn't come, " + one(player.distanceTo(mob)) + " off, its eyes " + (player.canSee(mob) ? "in sight" : "hidden"), tick);
            return Optional.empty();
        }
        // In a cell still open: every blow it landed, STAGED, came as it stepped back into one.
        return Optional.of(strike(player, mob, !cells.isEmpty()));
    }

    private long alongSaidAt = Long.MIN_VALUE / 2;

    /**
     * The next cell along under its own roof toward an enderman that roof keeps out of reach (F-25c6i17d), or none. Knocked along and
     * roofed again, the player stood under a roof longer than its arm, the enderman at the end of it, and neither could strike. Only from
     * under a whole roof onto a cell with as whole a one, on the level, and nearer to the enderman; none by where something else hurt it.
     */
    private Optional<BlockPos> along(ServerPlayerEntity player, EndermanEntity mob, List<BlockPos> cells, Ground ground) {
        var world = player.getServerWorld();
        if (!cells.isEmpty() || !player.isOnGround() || mob.getTarget() != player || world.getServer().getTicks() - headwayAt < OUT_OF_REACH || NativePlayerBody.seenPart(player, mob) != null) return Optional.empty();
        BlockPos feet = SupportLevel.standsIn(player), best = null;
        double off = Vec3d.ofBottomCenter(feet).squaredDistanceTo(mob.getPos());
        for (var side : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
            BlockPos cell = feet.offset(side);
            double there = Vec3d.ofBottomCenter(cell).squaredDistanceTo(mob.getPos());
            if (there >= off || hurtLast != null && hurtLast.isWithinDistance(cell, 2) || !ground.passable(cell) || !ground.passable(cell.up()) || ground.passable(cell.down()) || ground.occupied(cell) || !wanted(cell, ground, world).isEmpty()) continue;
            off = there;
            best = cell;
        }
        return Optional.ofNullable(best);
    }

    /** Whether {@code task} is a block of its roof refused for an enderman in its cell, and for nothing else (F-25c6i17e). */
    static boolean inTheWay(PortalRunCampaign.Task task, String why) {
        return "native_place".equals(task.skill()) && task.label().startsWith(ROOF) && why != null && why.startsWith(NativePlaceAction.NO_EFFECT) && why.endsWith("(in the way: enderman)");
    }

    /** In want of a pearl, the blow at an enderman, none after it yet, that stands in a cell its roof wants or so near that it can be struck; or none. */
    private Optional<PortalRunCampaign.Task> knock(ServerPlayerEntity player, List<BlockPos> cells, long tick) {
        var by = knockable(player);
        if (by == null) return Optional.empty();
        if (tick - knockSaidAt > NOT_DRAWN) KindredMod.LOGGER.info("F-25c6i17f: {} knocks an enderman not after it, {} off, its eyes {}, {} cell(s) of its roof open: health {}, a blow of its {} (tick {})", player.getName().getString(),
                one(player.distanceTo(by)), player.canSee(by) ? "in sight" : "hidden", cells.size(), one(player.getHealth()), one(blow(player)), tick);
        knockSaidAt = strikeableAt = tick;
        drawnFrom = 0; // A look after it has its own hundred ticks.
        var args = new java.util.HashMap<>(PortalRunCampaign.strike(player, by, FIGHT).args());
        args.put("roof", "true");
        args.put("pearl", "true");
        // With its sword, till it is dead or comes: where it can't see the player it only stands there, and what is in hand, a block, takes one of its forty.
        struckHidden = true;
        stands(by, NativePlayerBody.believedHealth(player, by));
        return Optional.of(new PortalRunCampaign.Task("native_fight", Map.copyOf(args), FIGHT));
    }

    /** The enderman that {@link #knock} would strike now, or null. */
    private EndermanEntity knockable(ServerPlayerEntity player) {
        if (after(player) != null || player.getHealth() <= 2 * blow(player)) return null;
        return player.getServerWorld().getEntitiesByClass(EndermanEntity.class, player.getBoundingBox().expand(3), mob -> mob.isAlive() && NativePlayerBody.seenPart(player, mob) != null).stream()
                .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    private long knockSaidAt = Long.MIN_VALUE / 2;
    /** It strikes one that isn't after it. */
    private boolean struckHidden;

    /** What an enderman's blow takes from the player as it is armoured, on this difficulty: the last it took, if that was more. */
    private float blow(ServerPlayerEntity player) {
        float full = switch (player.getServerWorld().getDifficulty()) {
            case HARD -> 10.5f;
            case NORMAL -> 7;
            default -> 4.5f;
        };
        return Math.max(lastBlow, net.minecraft.entity.DamageUtil.getDamageLeft(player, full, player.getDamageSources().generic(), player.getArmor(),
                (float) player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ARMOR_TOUGHNESS)));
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
        for (BlockPos cell : wanted(SupportLevel.standsIn(player), ground, player.getServerWorld())) {
            if (!ground.occupied(cell) && !near(player, cell) && ground.place(cell, ROOF).isPresent()) return true;
        }
        return false;
    }

    static final String FIRST = "Losing to the enderman; under a low roof first";

    /** Whether a fight in the open, or a back-off, is to end for its roof: losing, on its feet, and with a whole roof to be had here. */
    boolean due(ServerPlayerEntity player, Ground ground) {
        if (!player.isOnGround() || why(player, null, ground) != LowRoof.Why.LOSING) return false;
        BlockPos feet = SupportLevel.standsIn(player);
        return cannot(feet, wanted(feet, ground, player.getServerWorld()), ground) == null;
    }

    static final String NEAR_ENOUGH = "An enderman it looks at to draw it stands near enough to strike; the blow instead", LOOK_AGAIN = "No enderman near enough to strike any more; a look at it again";
    /** When one was last after it or near enough for {@link #knock}, as a fight under its roof ran. */
    private long strikeableAt = Long.MIN_VALUE / 2;

    /**
     * Why {@code running}, the fight or the wait under its roof, should stop, or null: a gap that can be shut now, or the stand no longer called for; and
     * a look to draw one, begun before one stood so near that the step is a blow at it (F-25c6i17i): the look went on till it was given up, no blow struck.
     * A blow with none in its reach gives way to a look in turn, but only after {@link #OUT_OF_REACH} ticks of that, so the two never alternate faster.
     */
    String stops(ServerPlayerEntity player, EndermanEntity wanted, Ground ground, PortalRunCampaign.Task running) {
        watch(player); // Hurt by something else in this tick, it ends in this tick.
        if (why(player, wanted, ground) == LowRoof.Why.NOT) return "No longer under its low roof for an enderman";
        if (gap(player, ground)) return "A gap in its low roof; shut it first";
        String turn = turns(player, wanted, running);
        if (turn != null) return turn;
        var mob = after(player);
        if (mob != null && why != LowRoof.Why.NOT && along(player, mob, wanted(SupportLevel.standsIn(player), ground, player.getServerWorld()), ground).isPresent()) return "Out of reach of the enderman; along under its roof first";
        return null;
    }

    /** Whether a look under way gives way to the blow, or the blow to a look: {@link #NEAR_ENOUGH}, {@link #LOOK_AGAIN} or null (F-25c6i17i). */
    private String turns(ServerPlayerEntity player, EndermanEntity wanted, PortalRunCampaign.Task running) {
        if (!running.label().startsWith(FIGHT)) return null;
        long tick = player.getServerWorld().getServer().getTicks();
        var near = knockable(player);
        if (near != null || after(player) != null) strikeableAt = tick;
        if ("true".equals(running.args().get("draw"))) {
            if (near == null) return null;
            if (tick - turnSaidAt >= OUT_OF_REACH) KindredMod.LOGGER.info("F-25c6i17i: {} stops its look at an enderman for a blow at it, {} off, its eyes {}: health {} (tick {})", player.getName().getString(),
                    one(player.distanceTo(near)), player.canSee(near) ? "in sight" : "hidden", one(player.getHealth()), tick);
            turnSaidAt = tick;
            return NEAR_ENOUGH;
        }
        return wanted != null && tick - strikeableAt >= OUT_OF_REACH ? LOOK_AGAIN : null;
    }

    private long turnSaidAt = Long.MIN_VALUE / 2;

    /** The stand over, said once: how it ended, the ticks of it, the blows it took under its roof and the blocks it spent. */
    private void ended(String how, long tick) {
        if (why == LowRoof.Why.NOT) return;
        why = LowRoof.Why.NOT;
        struckHidden = false;
        KindredMod.LOGGER.info("F-25c6i17a: {} done under its low roof, {}: {} ticks, health {}, {} blow(s) taken there, {} block(s) (tick {})", name, how,
                tick - begunAt, one(Math.max(0, health)), blowsTaken, blocks, tick);
    }

    /** Let go of at a death or a new goal. */
    void clear() {
        ended("its death or a new goal", seenAt);
        foe = aside = null;
        hurtAt = hurtLast = null;
        foeDead = false;
        foeHealth = health = -1;
        lastBlow = 0;
    }

    /** A block an enderman can't carry off: not of its own list (dirt kinds, sand, gravel, clay, nylium). */
    static boolean lasting(Item item) {
        return item instanceof BlockItem block && !holdable(block.getBlock().getDefaultState());
    }

    private static boolean holdable(BlockState state) { return state.isIn(BlockTags.ENDERMAN_HOLDABLE); }

    private static String one(double value) { return String.format(Locale.ROOT, "%.1f", value); }
}
