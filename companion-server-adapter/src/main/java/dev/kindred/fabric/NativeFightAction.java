package dev.kindred.fabric;

import dev.kindred.core.ActionAdmission;
import dev.kindred.core.ActionLease;
import dev.kindred.core.ActionRecord;
import dev.kindred.core.Checkpoint;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Recorded fight with one mob: chase it with ordinary movement and strike with vanilla attacks whenever reach and
 * the attack cooldown allow, until it dies, gets away or the bounded time runs out. One continuous action, as a
 * player fights, rather than a walk and a single swing per task while a skeleton keeps shooting. The only effects
 * a fight may have on owned items are weapon, shield and armor wear (or one breaking) and drops picked up on the way.
 * The chase never steps into lava, fire or a drop deeper than the navigator allows; when that leaves no way to the
 * target, the player backs away from the edge before giving up. A creeper is fought hit and run, backing off while
 * the cooldown recovers, and any creeper that starts to hiss nearby is run from, or faced behind a raised shield when
 * the player has one in its off hand. A shooter is closed in on behind that shield, lowered for each swing.
 */
final class NativeFightAction extends NativeRecordedAction {
    static final int MAX_TICKS = 300;
    /** How far off its target may be before the fight breaks off, in blocks (F-25c6m names it; unchanged). */
    static final double REACH = 24;
    static final String LOST_SIGHT = "Lost sight of the target";
    static final double STRIKE_RANGE = 2.8;
    /** Within this of an enderman it looks below its eyes (F-25c6i11): the four at which vanilla's blinks from a look, and room. */
    private static final double LOOK_DOWN_WITHIN = 8;
    /** A hissing creeper this close is run from; it stops its fuse once the player is beyond seven blocks. */
    private static final double CREEPER_FLEE = 7.5;
    /** Whether a hit landed either way in this fight (F-25c4er). */
    private boolean touched;
    private static final int UNSAFE_TICKS = 40;
    /** How long the shield stays up after a shooter stops drawing: long enough for the arrow to arrive. */
    private static final int SHOT_GUARD_TICKS = 12;
    /** Ticks a raised shield takes before it guards (vanilla's five). */
    private static final int SHIELD_WARMUP = 5;
    /**
     * How far the swing has recovered when the player jumps for a critical hit: with about a dozen ticks in the air, it
     * lands the swing just past the top of the jump, when the cooldown is full and the player is falling.
     */
    private static final float JUMP_AT = 0.5f;

    private final NativePlayerBody body;
    private final Supplier<ActionLease> lease;
    private final ActionAdmission.Writer writer;
    private final Consumer<Runnable> dispatch;
    private final UUID targetId;
    private int slot;
    private ActionLease issuedLease;
    private ActionAdmission admission;
    private InventoryEvidence before;
    private boolean halted, unknown, fighting;
    /** When E-07e2's no-jump line was last said, so it is said at most once a second. */
    private long noJumpToldAt = Long.MIN_VALUE / 2;
    /** The step away from lava it is on, with the tick it gives it up at, and whether a blow was struck or taken since its last (E-07e4). */
    private dev.kindred.core.route.LavaStep.Spot lavaStep;
    private long lavaStepUntil;
    private boolean blowSinceStep = true;
    /** Whether its last look found no better ground: its jump goes by the older length until one does, or it is out of a throw's reach. */
    private boolean noBetterGround;
    /** For its one line a fight: the first look's lava and answer, the steps it took, and the longest look's time. */
    private String lavaSaid;
    private int lavaSteps, lavaLooks, lavaStayed, lavaSlow;
    private long lavaLongest, lavaClock;
    /** Looks this server has made: its first two, the code not yet compiled, are left out of the times told. */
    private static int looksMade;
    private int hurtBefore;
    /** When E-07e5's line was last said, the same. */
    private long groundedToldAt = Long.MIN_VALUE / 2;
    /** How long a mob is in reach with no swing made before the fight says so (log only, E-07e5). */
    private static final int IDLE_TICKS = 40;
    private boolean idleTold;
    /** How far round it a mob in a blow's reach is looked for: vanilla's three from the eyes, and some over (F-25c4fc). */
    private static final double REACH_ROUND = 4;
    /** Blows at others in reach on the way to its foe, and when that was last said (F-25c4fc). */
    private int nearHits;
    private long nearToldAt = Long.MIN_VALUE / 2;
    private int idle, idleReady, idleSeen, idleHits;
    private final Map<String, Integer> idleDecisions = new java.util.TreeMap<>();
    private int ticks, unseen, hits, crits, unsafe, guardTicks;
    private Step result;
    private CompletableFuture<ActionRecord> flush;
    /** The fight's record (E-41a): what was seen, chosen and confirmed each tick. */
    private dev.kindred.core.tactics.EncounterRecorder recorder;
    private String decision = "";
    private final java.util.List<String> events = new java.util.ArrayList<>();
    private int shieldWear = -1;
    /**
     * The melee of a fight with another player (E-41b): the move each tick by {@link dev.kindred.core.tactics.Melee}.
     * Null against a mob, or with the tactics off (the declared baseline: close in and strike when the swing is full).
     */
    private final dev.kindred.core.tactics.MeleePolicy melee;
    private int strafe = 1, strafeTicks;
    /** When the opponent was last seen to swing, and whether it was swinging the tick before. */
    private long opponentSwungAt = -1_000_000L;
    private boolean opponentWasSwinging;
    /** Food eaten in the fight, by item: what eating may take from the pack. */
    private final Map<Item, Integer> eaten = new HashMap<>();
    /** Bites it began, by food: each may take one of it, whenever the game finishes it (one called away mid-bite too). */
    private final Map<Item, Integer> bitten = new HashMap<>();
    /** Each owned item's breakings as the game counts them, at the start: a shield or armor worn out in the fight is wear. */
    private final Map<Item, Integer> brokenBefore = new HashMap<>();
    /** What conservation last found lost, for the log. */
    private String loss = "";
    private Item eating;
    private int eatingBefore;
    /** What it has learned of this opponent (E-41c), kept across its fights with it; null with it off (the control). */
    private final dev.kindred.core.tactics.Tendencies tendencies;
    private boolean wasGuardable, guardWatched, guardSeen;
    /** The turn off straight away it last fled along, and when: the side it keeps to. */
    private float fleeTurn = Float.NaN;
    private long fledAt;
    /** When it last jumped for a critical, until it swings or lands; -1 when not in one. */
    private long jumpedAt = -1;
    /** Whether it closes in on where the opponent will be rather than where it is (E-41c); off for the control. */
    private final boolean predicts;
    private double lastOpponentX = Double.NaN, lastOpponentZ;
    /**
     * A declared opponent's fixed style for the benchmarks and the mechanics suite (E-41b, E-41c), null for the
     * player's own fight: "turtle" keeps its shield up but for each full swing; "spammer" swings whenever in reach,
     * however little its swing has recovered; "evade" only runs.
     */
    private final String style;
    /** The strategist's proposal for the fight as it stands (E-41f), asked for and checked by the runtime; or null. */
    private java.util.function.BiFunction<net.minecraft.server.network.ServerPlayerEntity, net.minecraft.entity.player.PlayerEntity,
            Optional<dev.kindred.core.tactics.CombatProposals.Tactic>> advisor;
    private dev.kindred.core.tactics.CombatProposals.Tactic leaning;

    NativeFightAction(NativePlayerBody body, Supplier<ActionLease> lease, ActionAdmission.Writer writer, Consumer<Runnable> dispatch,
                      UUID targetId, int slot) {
        this(body, lease, writer, dispatch, targetId, slot, true, null, false, null, null);
    }

    NativeFightAction(NativePlayerBody body, Supplier<ActionLease> lease, ActionAdmission.Writer writer, Consumer<Runnable> dispatch,
                      UUID targetId, int slot, boolean tactics, dev.kindred.core.tactics.Tendencies tendencies, boolean predicts, String style,
                      dev.kindred.core.tactics.LearnedMelee.Model learned) {
        this.body = body; this.lease = lease; this.writer = writer; this.dispatch = dispatch;
        this.targetId = targetId; this.slot = slot;
        if (!(body.entity().getServerWorld().getEntity(targetId) instanceof LivingEntity target) || !target.isAlive()) {
            throw new IllegalArgumentException("Nothing to fight");
        }
        // The hand-set melee, or a model trained offline that an operator turned on (E-41e).
        this.melee = !(tactics && target instanceof net.minecraft.entity.player.PlayerEntity) ? null
                : learned != null ? new dev.kindred.core.tactics.LearnedMelee(learned) : new dev.kindred.core.tactics.Melee();
        this.tendencies = melee == null ? null : tendencies;
        this.predicts = melee != null && predicts;
        this.style = melee == null && target instanceof net.minecraft.entity.player.PlayerEntity ? style : null;
    }

    /** This fight advised by {@code advisor} (E-41f): its proposal leans the melee while it holds. */
    NativeFightAction advised(java.util.function.BiFunction<net.minecraft.server.network.ServerPlayerEntity, net.minecraft.entity.player.PlayerEntity,
            Optional<dev.kindred.core.tactics.CombatProposals.Tactic>> advisor) {
        this.advisor = advisor;
        return this;
    }

    /** Whether its target is an enderman hunted for its pearl, not one it defends itself from (F-25c6i11); and whether that is said. */
    private boolean pearl, pearlTold;

    /** This fight, for the pearl of an enderman it hunts. */
    NativeFightAction forPearl(boolean pearl) {
        this.pearl = pearl;
        return this;
    }

    /** Whether it stays where it stands, under its low roof (F-25c6i17a), and whether it draws the enderman there with a look. */
    private boolean stays, draws;
    /** Whether it only knocks the enderman back out of a cell its roof still wants, at once and with what is in hand: a sword drawn first costs a swing. */
    private boolean pushes;

    /** This fight with an enderman, from under a low roof: no step taken, struck where it is seen; {@code draws}, looked in the eye until it comes. */
    NativeFightAction underRoof(boolean stays, boolean draws, boolean pushes) {
        this.stays = stays;
        this.pushes = pushes;
        this.draws = draws;
        return this;
    }

    /** Why a fight from its dig ended with its foe never come. */
    static final String NOT_COMING = "It doesn't come to the dig; let be";
    /** The cell of its own dig this fight is fought from (F-25c6k35), or null; and the ticks it has waited there for a foe out of reach. */
    private net.minecraft.util.math.BlockPos dig;
    private int waited;

    /** This fight, from its own dig below ground: a mob on foot is let come, not followed out. */
    NativeFightAction fromItsDig(net.minecraft.util.math.BlockPos dig, int waited) {
        this.dig = dig;
        this.waited = waited;
        return this;
    }

    private Step waiting() { return Step.running(Map.of("durableAction", phase(), "hits", String.valueOf(hits)), false); }

    @Override
    public Step tick(Map<String, String> args, Optional<Checkpoint> checkpoint, boolean fresh) {
        if (halted || checkpoint.isPresent()) return Step.blocked("A recorded fight never replays", true);
        if (admission == null) {
            issuedLease = lease.get();
            before = InventoryEvidence.capture(body);
            for (ItemStack stack : before.stacks()) if (stack.isDamageable()) brokenBefore.put(stack.getItem(), broken(stack.getItem()));
            admission = new ActionAdmission(ActionRecord.prepare(issuedLease.actionId(), issuedLease, "native_fight",
                    "target=" + targetId + "; slot=" + slot), before.description(), writer, dispatch);
        }
        if (admission.phase() == ActionAdmission.Phase.BLOCKED) {
            unknown = true;
            return Step.blocked("Durable fight acknowledgement is uncertain; reconcile", true);
        }
        if (result != null) {
            if (flush != null) {
                if (!flush.isDone()) return waiting();
                if (flush.isCompletedExceptionally()) { unknown = true; return Step.blocked("Fight close outcome uncertain", true); }
                return result;
            }
            return switch (admission.phase()) {
                case VERIFIED, FAILED, UNCERTAIN -> result;
                default -> waiting();
            };
        }
        var player = body.entity();
        var entity = player.getServerWorld().getEntity(targetId);
        LivingEntity target = entity instanceof LivingEntity living && living.isAlive() && !living.isRemoved() ? living : null;
        if (admission.phase() == ActionAdmission.Phase.READY) {
            if (target == null) {
                result = Step.blocked("The target is gone; nothing to fight", true);
                flush = admission.close();
                return waiting();
            }
            if (admission.take().isEmpty()) return waiting();
            fighting = true;
            recorder = new dev.kindred.core.tactics.EncounterRecorder(issuedLease.actionId().toString(), player.getUuidAsString(),
                    player.getServerWorld().getTime());
            // Given no weapon, none being in its hotbar, it strikes with what there hits hardest, as a player with no sword
            // fights with its pickaxe. In the long run on a286cc8 Kindred, its last torch just placed, fought a zombie with
            // the empty hand left selected: nine critical punches did not kill it, and the zombie went on to (F-25c4r).
            int strikeWith = slot >= 0 ? slot : Weapons.hardestInHotbar(player);
            if (strikeWith >= 0 && strikeWith < 9 && !pushes) body.selectHotbar(issuedLease, strikeWith);
        }
        if (admission.phase() != ActionAdmission.Phase.ISSUED || !fighting) return waiting();
        if (target == null) { settle("The target was defeated or is gone", true); return waiting(); }
        // A player is fought only while the match both joined runs (M-00a, D7).
        if (!body.mayStrike(target)) { settle("No running match allows striking that player", false); return waiting(); }
        // Hurt by it, or its blow taken on the shield (F-25c4er): the game's own note of who last struck the player.
        if (player.getAttacker() == target && player.age - player.getLastAttackedTime() <= 1) touched = true;
        if (++ticks > MAX_TICKS || player.squaredDistanceTo(target) > REACH * REACH) { brokeOff(target, "The fight broke off"); return waiting(); }
        boolean visible = player.canSee(target);
        unseen = visible ? 0 : unseen + 1;
        if (unseen > 60 && !stays) { brokeOff(target, LOST_SIGHT); return waiting(); } // Eyes to eyes its roof is between them.

        double dx = target.getX() - player.getX(), dz = target.getZ() - player.getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        double distance = player.distanceTo(target);
        // A full swing (E-39e): vanilla scales a hit by 0.2 + 0.8 * charge², and a critical needs more than 0.9.
        boolean ready = player.getAttackCooldownProgress(0.5f) >= 1.0f;
        if (player.hurtTime > hurtBefore) { // A blow taken, wherever it threw it: any step it was on is over, and it may step again (E-07e4).
            lavaStep = null;
            blowSinceStep = true;
        }
        hurtBefore = player.hurtTime;
        var navigator = new NativeNavigator(player.getServerWorld());
        CreeperEntity hissing = hissingCreeper(player);
        boolean moved;
        boolean shield = player.getOffHandStack().isOf(Items.SHIELD);
        if (stays && hissing == null && target instanceof net.minecraft.entity.mob.EndermanEntity enderman) {
            moved = underItsRoof(player, enderman, yaw, ready);
        } else if (hissing != null && shield) {
            // A raised shield facing the blast stops it, as players do; running would turn the shield away.
            float toward = (float) Math.toDegrees(Math.atan2(-(hissing.getX() - player.getX()), hissing.getZ() - player.getZ()));
            moved = body.move(issuedLease, 0, 0, false, false, toward);
            guard(true);
            decision = "face the hissing creeper behind the shield";
        } else if (hissing != null) {
            moved = flee(navigator, hissing);
            decision = "run from the hissing creeper";
        } else if (target instanceof CreeperEntity && !ready && distance < 4.0) {
            // Hit and run: out of its reach while the swing recovers, so it never gets close enough to light.
            moved = flee(navigator, target);
            decision = "back off while the swing recovers";
        } else if (melee != null && target instanceof net.minecraft.entity.player.PlayerEntity opponent) {
            moved = melee(player, opponent, navigator, yaw, distance, visible, ready);
        } else if (style != null) {
            moved = styled(player, target, navigator, yaw, distance, visible, ready);
        } else if (shotsDue(player, target, distance, visible)) {
            // The blaze about to shoot, or shooting: the shield up and still till it is dark again, and then the swing (F-25c6i15).
            moved = body.move(issuedLease, 0, 0, false, false, toward(player, shooter));
            guard(true);
            decision = "the shield up for the blaze's shots";
        } else if (dig != null && stepsIntoItsDig(player)) {
            // Backward, its face to them: a step or two (F-25c6k35).
            moved = body.move(issuedLease, -1, 0, false, false, (float) Math.toDegrees(Math.atan2(-(player.getX() - dig.getX() - 0.5), player.getZ() - dig.getZ() - 0.5)));
            decision = "back into its dig before several";
        } else if (atArmsReach(player, target, navigator, yaw, distance, visible)) {
            waited = 0;
            moved = strikeAtArmsReach(player, target, navigator, yaw, distance, ready);
        } else if (distance > STRIKE_RANGE || !visible || player.isOnGround() && !reaches(player, target)) {
            // Near by the feet and out of a blow's reach by the eyes, as a silverfish two down in its own stair: closer first
            // (F-25c4fb). It hopped on the lip of that drop for 21 fights, each strike refused, and never swung.
            if (distance <= STRIKE_RANGE && visible) tellOutOfReach(player, target, distance);
            var near = ready ? nearInReach(player, target, visible) : null; // Out of reach by either rule (F-25c4fc).
            boolean kept = near == null && dig != null && keepsToItsDig(player, target, yaw, distance);
            if (kept && ++waited > dev.kindred.core.survival.FightsFromDig.WAITS) { brokeOff(target, NOT_COMING); return waiting(); }
            moved = near != null ? strikeNear(player, target, near, distance, yaw)
                    : kept ? body.move(issuedLease, 0, 0, false, false, yaw) : closeIn(player, target, navigator, yaw, dx, dz, visible);
            if (decision.equals("unsafe")) { brokeOff(target, "The way to the target is unsafe"); return waiting(); }
        } else {
            waited = 0;
            moved = strikeInReach(player, target, navigator, yaw, ready);
        }
        // Hunted for its pearl, its eyes kept off an enderman's for the whole fight, not for the blow alone (F-25c6i11): the look
        // is left where the last thing put it, and level with an enderman a block lower is in its eyes. In a fight to defend
        // itself it looks as it does at any mob: an enderman that blinks away from a hurt player has let it go.
        if (moved && pearl && !stays && target instanceof net.minecraft.entity.mob.EndermanEntity enderman && distance < LOOK_DOWN_WITHIN) {
            if (!pearlTold) {
                pearlTold = true;
                KindredMod.LOGGER.info("F-25c6i11: {} keeps its look below the enderman's eyes, for its pearl", player.getName().getString());
            }
            body.tilt(issuedLease, NativePlayerBody.belowItsEyes(player.getEyePos(), enderman));
        }
        watchIdle(player, target, visible, ready, distance);
        record(player, target, visible, distance);
        if (!moved) settle("Movement authority denied", false);
        return Step.running(Map.of("hits", String.valueOf(hits), "distance", String.format("%.1f", distance), "decision", decision == null ? "" : decision), true);
    }


    /** What it has seen of each blaze's fire in this fight, its target's and any other's (F-25c6i15, F-25c6i23). */
    private final Map<Integer, BlazeRhythm> rhythms = new java.util.HashMap<>();
    /** The blaze its shield is to face: the one whose shot comes next. Set by {@link #shotsDue}. */
    private LivingEntity shooter;
    private boolean shotsTold, severalTold;

    /**
     * Whether, its target a blaze, a blaze's shots are due, with a shield that serves (F-25c6i15): in 167 of 194 kills a
     * healthy player lost five health or more, hit as it swung at a blaze already in reach. At any distance: with six
     * blocks for a limit it was hit as the blaze drifted past them, and from 28 off the first shots came on the way.
     *
     * <p>Of any blaze in its sight, not its target alone (F-25c6i23): left down with a second one in sight, 4 of 40 healthy
     * players died between two. A shield keeps off one side only, so {@link #shooter} is the one to face: whose shot is
     * nearest in the air, else who has burned longest and shoots first. It stays up while any of them is due.
     */
    private boolean shotsDue(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, double distance, boolean visible) {
        if (!(target instanceof net.minecraft.entity.mob.BlazeEntity)) return false;
        var world = player.getServerWorld();
        long now = world.getTime();
        List<net.minecraft.entity.mob.BlazeEntity> seen = world.getEntitiesByClass(net.minecraft.entity.mob.BlazeEntity.class, player.getBoundingBox().expand(REACH), blaze -> blaze != target && blaze.isAlive() && player.canSee(blaze));
        for (var blaze : seen) rhythms.computeIfAbsent(blaze.getId(), id -> new BlazeRhythm()).saw(now, blaze.isOnFire(), player.distanceTo(blaze));
        var own = rhythms.computeIfAbsent(target.getId(), id -> new BlazeRhythm());
        if (visible) own.saw(now, target.isOnFire(), distance);
        // A shot in the air is its shooter's, which a player sees it come from; one of a blaze not in sight is put down to the target, as with one blaze.
        var shots = world.getEntitiesByClass(net.minecraft.entity.projectile.SmallFireballEntity.class, player.getBoundingBox().expand(SHOT_NEAR), player::canSee);
        for (var shot : shots) (shot.getOwner() instanceof net.minecraft.entity.mob.BlazeEntity by && seen.contains(by) ? rhythms.get(by.getId()) : own).shot(now);
        var shield = player.getOffHandStack();
        if (!shield.isOf(Items.SHIELD) || player.getItemCooldownManager().isCoolingDown(Items.SHIELD) || shield.getMaxDamage() - shield.getDamage() <= SHIELD_LEFT) return false;
        List<LivingEntity> due = new java.util.ArrayList<>();
        if (own.due(now)) due.add(target);
        for (var blaze : seen) if (rhythms.get(blaze.getId()).due(now)) due.add(blaze);
        if (due.isEmpty()) return false;
        shooter = shots.stream().filter(shot -> shot.getOwner() instanceof LivingEntity by && due.contains(by)).min(java.util.Comparator.comparingDouble(player::squaredDistanceTo))
                .map(shot -> (LivingEntity) shot.getOwner())
                .orElseGet(() -> due.stream().min(java.util.Comparator.comparingLong(blaze -> rhythms.get(blaze.getId()).litAt())).orElseThrow());
        // A shot a shield stops throws the player as far all the same: not with lava or a drop behind it.
        if (!safeFrom(new NativeNavigator(world), player.getX(), player.getY(), player.getZ(), toward(player, shooter) + 180, shooter)) return false;
        if (!shotsTold) KindredMod.LOGGER.info("{} fight waits out the blaze's shots behind its shield, {} off ({} health, {} hits) (F-25c6i15)", player.getName().getString(),
                String.format(java.util.Locale.ROOT, "%.1f", distance), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), hits);
        shotsTold = true;
        if (!severalTold && !seen.isEmpty()) {
            severalTold = true;
            KindredMod.LOGGER.info("F-25c6i23: {} has its shield up with {} blazes in its sight, {} of them due, toward the one {} off", player.getName().getString(), seen.size() + (visible ? 1 : 0), due.size(),
                    String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(shooter)));
        }
        return true;
    }

    /** The way to turn from the player toward {@code to}. */
    private static float toward(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity to) {
        return (float) Math.toDegrees(Math.atan2(-(to.getX() - player.getX()), to.getZ() - player.getZ()));
    }
    /** How far off a fireball in the air brings the shield up: it takes seven ticks and more over that, a shield five to guard. */
    private static final int SHOT_NEAR = 10;
    /** Points a shield has at least: three fireballs of five wear it by six each. */
    private static final int SHIELD_LEFT = 18;

    /**
     * A fight with another player (E-41b): the move {@link dev.kindred.core.tactics.Melee} chooses from what the player
     * sees, made with the body's controls. Its opponent's swing is reckoned recovered from the time since it was last
     * seen to swing and the weapon it holds; its health as the player believes it. A strafe goes round it one way, and
     * the other after a while or when it meets a wall or an edge; a step back only where the ground behind is safe.
     * Eating, well out of reach, puts the weapon back in hand once done.
     */
    private boolean melee(net.minecraft.server.network.ServerPlayerEntity player, net.minecraft.entity.player.PlayerEntity opponent,
                          NativeNavigator navigator, float yaw, double distance, boolean visible, boolean ready) {
        long now = player.getServerWorld().getTime();
        // How far it moved this tick, as seen (a client's player has no velocity the server knows).
        double vx = Double.isNaN(lastOpponentX) ? 0 : opponent.getX() - lastOpponentX, vz = Double.isNaN(lastOpponentX) ? 0 : opponent.getZ() - lastOpponentZ;
        lastOpponentX = opponent.getX();
        lastOpponentZ = opponent.getZ();
        double opponentCooldown = opponent.getAttackCooldownProgressPerTick();
        if (opponent.handSwinging && !opponentWasSwinging) {
            // A swing seen: one of its chances to swing uncharged, and whether it did (E-41c).
            if (tendencies != null) tendencies.chance(dev.kindred.core.tactics.Tendencies.Habit.SPAMS, now - opponentSwungAt < 0.9 * opponentCooldown);
            opponentSwungAt = now;
        }
        opponentWasSwinging = opponent.handSwinging;
        // Ready, or near enough that a shield raised now (it guards only after five ticks up) is up in time for it.
        boolean opponentReady = now - opponentSwungAt >= opponentCooldown - SHIELD_WARMUP - 1;
        // The opponent's chance to raise its shield against the player, and whether it did: once a swing, whether its
        // shield came up at any time while that swing recovered with the player a few blocks off (one that shields only
        // while its swing recovers is a blocker as much as one that never lowers it); or, never seen to swing, each time
        // the player comes near. Raised, as a player sees a shield come up, whether or not it guards yet.
        long sinceSwing = now - opponentSwungAt;
        boolean near = distance <= STRIKE_RANGE + 3 && visible;
        boolean raised = opponent.isUsingItem() && opponent.getActiveItem().isOf(Items.SHIELD);
        if (opponentSwungAt < 0) {
            if (near && !wasGuardable) blocksChance(raised);
            wasGuardable = near;
        } else {
            boolean recovering = sinceSwing > 0 && sinceSwing < opponentCooldown;
            if (recovering && near) {
                guardWatched = true;
                guardSeen |= raised;
            }
            if (!recovering && guardWatched) {
                blocksChance(guardSeen);
                guardWatched = guardSeen = false;
            }
        }
        var inventory = player.getInventory();
        int food = -1;
        for (int s = 0; s < 9 && food < 0; s++) {
            var stack = inventory.getStack(s);
            var component = stack.get(net.minecraft.component.DataComponentTypes.FOOD);
            if (component != null && !stack.isOf(Items.ROTTEN_FLESH) && !stack.isOf(Items.SPIDER_EYE) && !stack.isOf(Items.POISONOUS_POTATO)
                    && !stack.isOf(Items.PUFFERFISH) && player.canConsume(component.canAlwaysEat())) food = s;
        }
        boolean shield = player.getOffHandStack().isOf(Items.SHIELD) && !player.getItemCooldownManager().isCoolingDown(Items.SHIELD);
        // Against one it has learned keeps its shield up (E-41c), the axe in hand, which disables a shield it strikes;
        // the change costs a swing's recovery, so it is made once, and only when it is sure enough.
        if (tendencies != null && tendencies.likely(dev.kindred.core.tactics.Tendencies.Habit.BLOCKS) > 0.65
                && !(inventory.getMainHandStack().getItem() instanceof net.minecraft.item.AxeItem)) {
            for (int s = 0; s < 9; s++) {
                if (inventory.getStack(s).getItem() instanceof net.minecraft.item.AxeItem && body.selectHotbar(issuedLease, s)) {
                    slot = s;
                    events.add("weapon axe: it keeps its shield up");
                    break;
                }
            }
        }
        boolean axe = inventory.getMainHandStack().getItem() instanceof net.minecraft.item.AxeItem;
        // Food it set out to eat, eaten once it stops using it with one fewer.
        if (eating != null && !player.isUsingItem()) {
            if (inventory.count(eating) < eatingBefore) eaten.merge(eating, eatingBefore - inventory.count(eating), Integer::sum);
            eating = null;
            if (slot >= 0 && slot < 9) body.selectHotbar(issuedLease, slot);
        }
        var sight = new dev.kindred.core.tactics.Melee.Sight(distance * dev.kindred.core.tactics.Melee.REACH / STRIKE_RANGE,
                player.getAttackCooldownProgress(0.5f), player.getHealth(), food >= 0, shield, opponentReady, opponent.isBlocking(),
                NativePlayerBody.believedHealth(player, opponent), visible,
                tendencies == null ? 0.5 : tendencies.likely(dev.kindred.core.tactics.Tendencies.Habit.BLOCKS),
                tendencies == null ? 0.5 : tendencies.likely(dev.kindred.core.tactics.Tendencies.Habit.SPAMS), axe);
        if (advisor != null) {
            var tactic = advisor.apply(player, opponent).orElse(null);
            if (tactic != leaning) events.add("proposal " + (tactic == null ? "none" : tactic.name().toLowerCase(java.util.Locale.ROOT)));
            leaning = tactic;
            melee.lean(tactic);
        }
        var choice = melee.next(sight, now);
        var move = choice.move();
        decision = choice.why();
        // A jump for a critical, once made, ends in its swing on the way down (the jump itself lifts it a little out of
        // the reach the melee reckons by), unless the fight is being lost.
        if (jumpedAt >= 0 && (player.isOnGround() && now - jumpedAt > 1 || now - jumpedAt > 20)) jumpedAt = -1;
        if (jumpedAt >= 0 && move != dev.kindred.core.tactics.Melee.Move.RETREAT) {
            move = dev.kindred.core.tactics.Melee.Move.STRIKE;
            decision = "the jump's swing on the way down";
        }
        if (move != dev.kindred.core.tactics.Melee.Move.EAT && eating != null) {
            // Called away from eating: the weapon back in hand.
            body.stopInputs();
            eating = null;
            if (slot >= 0 && slot < 9) body.selectHotbar(issuedLease, slot);
        }
        switch (move) {
            case APPROACH -> {
                double tx = opponent.getX(), tz = opponent.getZ();
                if (predicts) {
                    // Toward where it will be by the time the player is in reach, a sprint's pace away, not where it is.
                    var at = dev.kindred.core.tactics.Tendencies.predict(tx, tz, vx, vz, (int) Math.ceil(Math.max(0, distance - STRIKE_RANGE) / 0.28));
                    tx = at[0];
                    tz = at[1];
                }
                double dx = tx - player.getX(), dz = tz - player.getZ();
                return closeIn(player, opponent, navigator, (float) Math.toDegrees(Math.atan2(-dx, dz)), dx, dz, visible);
            }
            case STRIKE -> {
                return strikeInReach(player, opponent, navigator, yaw, ready);
            }
            case BLOCK -> {
                guard(true);
                return body.move(issuedLease, 0, 0, false, false, yaw);
            }
            case BACK_OFF -> {
                guard(false);
                if (player.isOnGround() && safeFrom(navigator, player.getX(), player.getY(), player.getZ(), yaw + 180, opponent)) {
                    return body.move(issuedLease, -1, 0, false, false, yaw);
                }
                return strafe(player, opponent, navigator, yaw);
            }
            case STRAFE -> {
                guard(false);
                return strafe(player, opponent, navigator, yaw);
            }
            case RETREAT -> {
                guard(false);
                return flee(navigator, opponent);
            }
            case EAT -> {
                guard(false);
                if (eating == null && food >= 0) {
                    eating = inventory.getStack(food).getItem();
                    eatingBefore = inventory.count(eating);
                    if (!body.selectHotbar(issuedLease, food) || !body.eat(issuedLease)) eating = null;
                    else bitten.merge(eating, 1, Integer::sum);
                }
                return body.move(issuedLease, 0, 0, false, false, yaw);
            }
        }
        return body.move(issuedLease, 0, 0, false, false, yaw);
    }

    private void blocksChance(boolean took) {
        if (tendencies == null) return;
        tendencies.chance(dev.kindred.core.tactics.Tendencies.Habit.BLOCKS, took);
        events.add("chance blocks=" + took);
    }

    /** A declared opponent's fight in its fixed {@link #style}. */
    private boolean styled(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, NativeNavigator navigator,
                           float yaw, double distance, boolean visible, boolean ready) {
        double dx = target.getX() - player.getX(), dz = target.getZ() - player.getZ();
        switch (style) {
            case "evade" -> {
                guard(false);
                decision = "run";
                return flee(navigator, target);
            }
            case "spammer" -> {
                if (distance > STRIKE_RANGE || !visible) return closeIn(player, target, navigator, yaw, dx, dz, visible);
                boolean moved = body.move(issuedLease, 0, 0, false, false, yaw);
                decision = "swing, however little recovered";
                if (moved && player.getAttackCooldownProgress(0.5f) >= 0.3f && body.attack(issuedLease, targetId, slot, pearl)) hits++;
                return moved;
            }
            default -> {
                // "turtle": its shield up but for a full swing in reach.
                if (distance > STRIKE_RANGE || !visible) {
                    boolean moved = closeIn(player, target, navigator, yaw, dx, dz, visible);
                    guard(true);
                    return moved;
                }
                if (!ready) {
                    guard(true);
                    decision = "shield up while the swing recovers";
                    return body.move(issuedLease, 0, 0, false, false, yaw);
                }
                guard(false);
                boolean moved = body.move(issuedLease, 0, 0, false, false, yaw);
                decision = "strike, the swing full";
                if (moved && body.attack(issuedLease, targetId, slot, pearl)) hits++;
                return moved;
            }
        }
    }

    /** Round {@code opponent} sideways, facing it; the other way after a while, or where this way meets a wall or an edge. */
    private boolean strafe(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity opponent, NativeNavigator navigator, float yaw) {
        if (++strafeTicks > 30 || player.horizontalCollision
                || !safeFrom(navigator, player.getX(), player.getY(), player.getZ(), yaw + (strafe > 0 ? -90 : 90), opponent)) {
            strafe = -strafe;
            strafeTicks = 0;
        }
        return body.move(issuedLease, 0, strafe, false, false, yaw);
    }

    /** Closing in on {@code target}, behind a shield against a shooter, or back from an edge when the way is unsafe. */
    private boolean closeIn(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, NativeNavigator navigator,
                            float yaw, double dx, double dz, boolean visible) {
        boolean moved;
        // Thrown toward lava and out of a heavy hitter's reach, it steps away before it closes in again, and finishes a step it was
        // on (E-07e4): waiting for the mob where it came down, it was struck there again, 4 from the lava.
        if (heavy(target) && player.isOnGround() && stepsFromLava(player, target, navigator,
                dev.kindred.core.route.KnockbackGuard.lava(navigator.core(), player.getX(), player.getY(), player.getZ(), yaw + 180))) {
            guard(false);
            decision = "step away from the lava";
            return walkStep(player, yaw);
        }
        decision = visible ? "close in" : "close in out of sight";
        // In the air with lava under the way it is being steered: it comes down where it is, not on after its foe (F-25c6n32).
        if (!player.isOnGround() && !player.isTouchingWater() && navigator.core().lavaAlong(player.getX(), player.getY(), player.getZ(), yaw, AIR_DRIFT, overLava(player)) < Double.POSITIVE_INFINITY) {
            tellFooting(player, target, "in the air, lava under its way: it steers no further");
            guard(false);
            decision = "down where it is, by the lava";
            return body.move(issuedLease, 0, 0, false, false, yaw);
        }
        if (footing(player, navigator, yaw, WALK_ON)) {
            guardClosingIn(target, visible);
            boolean climb = player.isOnGround() && (player.horizontalCollision || target.getY() > player.getY() + 0.6 && Math.hypot(dx, dz) < 1.5);
            if (climb && !heavy(target) && player.distanceTo(target) < BLOW_NEAR && intoLava(player, navigator, target, yaw + 180, true)) {
                tellFooting(player, target, "no hop up to it, lava within a blow's reach behind it");
                climb = false;
                if (++unsafe > UNSAFE_TICKS) decision = "unsafe"; // Pushing against that step gets it no nearer: the fight is given up as at any edge.
            } else if (climb && !navigator.core().hopLandsSafe(player.getX(), player.getY(), player.getZ(), yaw, player.getWidth(), HOP_IN)) {
                // As in {@link #flee}: a hop off a wall only where it comes down safe (F-25c6n44). Refused, it goes along the wall; with no way, it stands off it, and the fight is given up as at any edge.
                Float along = alongTheWall(player, navigator, yaw);
                tellNoHopIn(player, target, along);
                if (along != null) {
                    unsafe = 0;
                    decision = "along the wall, no hop";
                    return body.move(issuedLease, 1.0f, 0, false, false, along);
                }
                decision = ++unsafe > UNSAFE_TICKS ? "unsafe" : "no hop by the edge";
                return body.move(issuedLease, 0, 0, false, false, yaw);
            } else unsafe = 0;
            moved = body.move(issuedLease, 1.0f, 0, climb || player.isTouchingWater(), false, yaw);
        } else if (navigator.fireAhead(player, yaw) && roundTheFire(player, navigator, yaw) instanceof Float round) {
            guardClosingIn(target, visible);
            moved = body.move(issuedLease, 1.0f, 0, false, false, round);
            decision = "round the fire";
        } else {
            tellBack(player, navigator, target, yaw);
            // Cannot get at it from here (a ledge, lava between): step back from the edge, where a hit or an
            // arrow could knock the player over, until giving up on this fight.
            moved = flee(navigator, target);
            decision = "back from the edge";
            if (++unsafe > UNSAFE_TICKS) decision = "unsafe";
        }
        return moved;
    }

    /**
     * Whether it stays by its dig rather than close in (F-25c6k35): the step would take it more than two blocks from the dig's cell, or
     * down a drop. Followed out, the first mob led it to the others. Said once a spell.
     */
    private boolean keepsToItsDig(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, float yaw, double distance) {
        double x = player.getX() - Math.sin(Math.toRadians(yaw)) * 0.7, z = player.getZ() + Math.cos(Math.toRadians(yaw)) * 0.7;
        double cx = dig.getX() + 0.5, cz = dig.getZ() + 0.5;
        var ahead = net.minecraft.util.math.BlockPos.ofFloored(x, player.getY() + 0.2, z);
        var world = player.getServerWorld();
        boolean drop = !ahead.equals(SupportLevel.standsIn(player)) && open(world, ahead) && open(world, ahead.down()) && open(world, ahead.down(2));
        if (!dev.kindred.core.survival.FightsFromDig.keeps(Math.hypot(player.getX() - cx, player.getZ() - cz), Math.hypot(x - cx, z - cz), drop)) return false;
        decision = "let it come to its dig";
        // Standing still there, its shield is up against another that shoots at it: a fight that closes in moves on out of the line.
        guard(!Threats.in(player.getServerWorld(), player.getBoundingBox().expand(20, 10, 20), mob -> mob.isAlive() && mob.getTarget() == player && mob instanceof RangedAttackMob
                && player.canSee(mob), player, "shot at by its dig").isEmpty());
        long now = world.getServer().getTicks();
        if (now - body.keptToDigSaidAt > dev.kindred.core.survival.FightsFromDig.WAITS) {
            var seen = Threats.in(world, player.getBoundingBox().expand(12, 6, 12), mob -> mob.isAlive() && player.canSee(mob), player, "by its dig");
            KindredMod.LOGGER.info("F-25c6k35: {} keeps to its dig at {}: the {} {} off, {} in sight within 12, health {}{}", player.getName().getString(), dig.toShortString(),
                    net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(), String.format(java.util.Locale.ROOT, "%.1f", distance), seen.size(),
                    String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), drop ? ", a drop before it" : "");
        }
        body.keptToDigSaidAt = now;
        return true;
    }

    /** Ticks its step back into the dig has taken, or 0; given up after a dozen, with something in the way. */
    private int steppingIn;

    /** Whether it is stepping back into its dig's own cell now, two or more mobs on foot in reach of it (F-25c6k35). Said once a spell. */
    private boolean stepsIntoItsDig(net.minecraft.server.network.ServerPlayerEntity player) {
        double cx = dig.getX() + 0.5, cz = dig.getZ() + 0.5, off = Math.hypot(player.getX() - cx, player.getZ() - cz);
        if (steppingIn > 0) {
            if (off > 0.3 && ++steppingIn <= 12) return true;
            steppingIn = 0;
            return false;
        }
        if (!player.isOnGround() || player.getBlockY() != dig.getY()) return false;
        var world = player.getServerWorld();
        var by = Threats.in(world, player.getBoundingBox().expand(STRIKE_RANGE + 1), mob -> mob.isAlive() && mob.getTarget() == player && Threats.melee(mob) && !Threats.airborne(mob)
                && !(mob instanceof CreeperEntity) && player.distanceTo(mob) <= STRIKE_RANGE, player, "several by its dig");
        boolean nearer = by.stream().anyMatch(mob -> mob.getY() > dig.getY() - 1 && Math.hypot(mob.getX() - cx, mob.getZ() - cz) <= off);
        if (!dev.kindred.core.survival.FightsFromDig.stepsIn(by.size(), off, nearer, body.steppedIntoDigAge > player.age || player.getLastAttackTime() > body.steppedIntoDigAge)) return false;
        body.steppedIntoDigAge = player.age;
        steppingIn = 1;
        long now = world.getServer().getTicks();
        if (now - body.steppedIntoDigSaidAt > dev.kindred.core.survival.FightsFromDig.WAITS) {
            KindredMod.LOGGER.info("F-25c6k35: {} steps back into its dig at {} before {} in reach, health {} (tick {})", player.getName().getString(), dig.toShortString(), by.size(),
                    String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), now);
        }
        body.steppedIntoDigSaidAt = now;
        return true;
    }

    private static boolean open(net.minecraft.server.world.ServerWorld world, net.minecraft.util.math.BlockPos cell) {
        return world.getBlockState(cell).getCollisionShape(world, cell).isEmpty();
    }

    /**
     * Closing in on a shooter, the shield goes up while it draws its bow and a moment after, as players do: arrows stop at the shield, and the rest of the way is covered at
     * full pace.
     */
    private void guardClosingIn(LivingEntity target, boolean visible) {
        if (target instanceof RangedAttackMob && visible && target.isUsingItem()) guardTicks = SHOT_GUARD_TICKS;
        guard(guardTicks-- > 0);
    }

    /** The side it last went round a fire, 1 or -1, and when: one way round it, not to and fro. */
    private int fireSide = 1;
    private long fireSideAt = Long.MIN_VALUE / 2;
    private boolean fireTold;

    /**
     * The heading past a fire on the ground between it and its foe (F-25c6i20), the least turn first, or null with none clear of it. A blaze's shots light the
     * floor, on netherrack for good, and one flame between the two had the player step up to it and back until the fight's time was up, fight after fight.
     */
    private Float roundTheFire(net.minecraft.server.network.ServerPlayerEntity player, NativeNavigator navigator, float yaw) {
        long now = player.getServerWorld().getTime();
        if (now - fireSideAt > 40) fireSide = 1;
        for (int side : new int[] {fireSide, -fireSide}) for (int turn : new int[] {45, 70, 90, 115}) {
            float heading = yaw + side * turn;
            double sx = -Math.sin(Math.toRadians(heading)), sz = Math.cos(Math.toRadians(heading));
            if (!navigator.safeHeading(player, heading) || !open(player, heading) || inFire(player, player.getBoundingBox().offset(sx * 0.3, 0, sz * 0.3))) continue;
            fireSide = side;
            fireSideAt = now;
            if (!fireTold) KindredMod.LOGGER.info("F-25c6i20: {} goes round a fire between it and its foe", player.getName().getString());
            fireTold = true;
            return heading;
        }
        return null;
    }

    private static boolean inFire(net.minecraft.server.network.ServerPlayerEntity player, net.minecraft.util.math.Box box) {
        return net.minecraft.util.math.BlockPos.stream(box.contract(0.01)).anyMatch(at -> player.getServerWorld().getBlockState(at).isIn(net.minecraft.registry.tag.BlockTags.FIRE));
    }

    private boolean backTold;

    /** What lay ahead as it first stepped back in this fight, for the record: an edge, lava or a fire with no way round (F-25c6i20). */
    private void tellBack(net.minecraft.server.network.ServerPlayerEntity player, NativeNavigator navigator, LivingEntity target, float yaw) {
        if (backTold) return;
        backTold = true;
        KindredMod.LOGGER.info("F-25c6i20: {} steps back, the {} {} off, ahead {}", player.getName().getString(), net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(),
                String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(target)), navigator.headingRefusal(player, yaw));
    }

    /**
     * The nearest other mob after the player that a blow from where it stands gets to, while its foe is out of reach (F-25c4fc);
     * null when there is none, off the ground, or with the shield wanted against the foe's shot. Not a creeper: a blow in passing
     * does not kill it, and it is hit and run from. Reach is asked from the eyes, as {@link NativePlayerBody#attack} asks it.
     */
    private net.minecraft.entity.mob.MobEntity nearInReach(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity foe, boolean visible) {
        if (!player.isOnGround()) return null;
        boolean shot = guardTicks > 0 || foe instanceof RangedAttackMob && visible && foe.isUsingItem();
        if (shot && player.getOffHandStack().isOf(Items.SHIELD)) return null;
        return player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, player.getBoundingBox().expand(REACH_ROUND),
                mob -> mob != foe && !(mob instanceof CreeperEntity) && mob.isAlive() && mob.getTarget() == player
                        && reaches(player, mob) && player.canSee(mob)).stream()
                .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /**
     * One blow at {@code near} from where it stands, its foe out of reach (F-25c4fc): from the ground, with no jump, and no step in
     * that tick, as the blow turns it to face the mob. It is no blow at the foe: not in this fight's hits, nor in whether the two
     * ever touched. In e40c14 seven fights went two seconds and more like this, the swing full, and four ended in the player's death.
     */
    private boolean strikeNear(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity foe, net.minecraft.entity.mob.MobEntity near,
                               double distance, float yaw) {
        guard(false);
        boolean moved = body.move(issuedLease, 0, 0, false, false, yaw);
        decision = "strike the one in reach";
        if (!moved || !body.attack(issuedLease, near.getUuid(), slot)) return moved;
        nearHits++;
        events.add("hit-near target=" + shortId(near));
        long now = player.getServerWorld().getTime();
        if (now - nearToldAt >= 20) {
            nearToldAt = now;
            KindredMod.LOGGER.info("{} strikes the {} in reach, {} off, its foe the {} {} off (F-25c4fc)", player.getName().getString(),
                    net.minecraft.registry.Registries.ENTITY_TYPE.getId(near.getType()).getPath(), String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(near)),
                    net.minecraft.registry.Registries.ENTITY_TYPE.getId(foe.getType()).getPath(), String.format(java.util.Locale.ROOT, "%.1f", distance));
        }
        return moved;
    }

    /** Whether a blow from where it stands gets to {@code target}, as {@link NativePlayerBody#attack} asks: from its eyes to the body. */
    static boolean reaches(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target) {
        return player.canInteractWithEntity(target, 0);
    }

    /** Whether it has said, this fight, that its foe is near and out of reach (F-25c4fb). */
    private boolean outOfReachTold;
    /** Whether it has said, this fight, why a strike was refused. */
    private boolean refusalTold;

    private void tellOutOfReach(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, double distance) {
        if (outOfReachTold) return;
        outOfReachTold = true;
        KindredMod.LOGGER.info("F-25c4fb: {} goes closer to the {}: {} off by the feet, but {} from its eyes, out of a blow's reach", player.getName().getString(),
                net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(), String.format(java.util.Locale.ROOT, "%.1f", distance),
                String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(target.getBoundingBox().squaredMagnitude(player.getEyePos()))));
    }

    /** In reach of {@code target}: a jump as the swing recovers and the strike on the way down, off any edge first. */
    private boolean strikeInReach(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, NativeNavigator navigator,
                                  float yaw, boolean ready) {
        boolean moved;
        // In reach, a player jumps as the swing recovers and strikes on the way down: a falling hit is a critical one,
        // half as much again (an iron sword's kill on a zombie takes three of those, not four). A creeper keeps to hit
        // and run, and in water or on a ladder a jump is no fall.
        // A blow on a raised shield only disables it (with an axe): no jump for a critical there.
        // With a shield, against a mob that strikes in reach (not a creeper, run from as before): up while the swing
        // recovers, down for each swing, as a player fights; no jump for a critical, which needs it down. In the kept
        // replay kindred-43985-707, three zombies on Kindred in a dead end, its shield never once came up (F-25c4db).
        boolean shielding = player.getOffHandStack().isOf(Items.SHIELD) && !player.getItemCooldownManager().isCoolingDown(Items.SHIELD)
                && !(target instanceof CreeperEntity) && target instanceof net.minecraft.entity.mob.HostileEntity;
        boolean jumping = jumps(player, target) && !target.isBlocking() && !shielding;
        boolean airborne = !player.isOnGround();
        boolean heavy = heavy(target);
        double x = player.getX(), y = player.getY(), z = player.getZ();
        // Off lava first, a heavy hitter's: where it stands now settles which rule its jump goes by. A step to better ground, as far
        // as a blow throws it (E-07e4); from a light one it steps off lava as off any edge.
        double lava = airborne || !heavy ? Double.POSITIVE_INFINITY : dev.kindred.core.route.KnockbackGuard.lava(navigator.core(), x, y, z, yaw + 180);
        boolean fromLava = !airborne && heavy && stepsFromLava(player, target, navigator, lava);
        if (!airborne && lava > dev.kindred.core.route.KnockbackGuard.HEAVY_STANDING) noBetterGround = false;
        // A hoglin's blow throws a player in a jump farther than one standing. With no better ground it jumps by the older length:
        // its criticals kill a hoglin before it lands a blow, and without them it was struck between two lavas in half the trials (E-07e4).
        boolean jumpSafe = noBetterGround ? safeFrom(navigator, x, y, z, yaw + 180, target)
                : dev.kindred.core.route.KnockbackGuard.safeInAJump(navigator.core(), x, y, z, yaw + 180, heavy);
        // A light one's blow carries it into lava from farther than 1.6 too, and farther in a jump (F-25c6n32).
        boolean lavaBehind = false;
        if (!airborne && !heavy) {
            if (jumpSafe && intoLava(player, navigator, target, yaw + 180, true)) {
                jumpSafe = false;
                if (jumping) tellFooting(player, target, "no jump, lava within a blow's reach behind it");
            }
            lavaBehind = intoLava(player, navigator, target, yaw + 180, false);
        }
        // No jump for a critical while a blow could carry the player into lava or a drop behind it (E-07e2): its guards
        // below are read on the ground only, and a blow taken in the air carries it from there. In each of E-07e2's three
        // failures on main, every strike was a critical (13 of 13), the player 0.5 from the trench's edge, and its hazard
        // spell came with its feet in the air over the lava.
        boolean jumpReady = jumping && !airborne && player.getAttackCooldownProgress(0.5f) >= JUMP_AT;
        boolean jump = jumpReady && jumpSafe;
        if (jumpReady && !jumpSafe) {
            long now = player.getServerWorld().getTime();
            if (now - noJumpToldAt >= 20) {
                noJumpToldAt = now;
                KindredMod.LOGGER.info("{} no jump for a critical on {}: a blow could carry it into lava or a drop behind it, {} blocks (E-07e2)",
                        player.getName().getString(), net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(),
                        !heavy ? dev.kindred.core.route.KnockbackGuard.LIGHT : noBetterGround ? dev.kindred.core.route.KnockbackGuard.HEAVY : dev.kindred.core.route.KnockbackGuard.HEAVY_JUMP);
            }
        }
        // With an edge behind (lava, a drop), a hit would knock the player over it: a player sidesteps round the mob
        // until the ground behind is safe, still facing it (a hoglin threw the staged End run into a fortress's lava).
        // Off any other edge, as before.
        int[] step = !airborne && !fromLava && lava > dev.kindred.core.route.KnockbackGuard.HEAVY && (lavaBehind || !safeFrom(navigator, x, y, z, yaw + 180, target))
                ? offTheEdge(navigator, target, yaw) : new int[]{0, 0};
        boolean stepping = fromLava || step[0] != 0 || step[1] != 0;
        moved = fromLava ? walkStep(player, yaw) : body.move(issuedLease, step[0], step[1], jump && !stepping, false, yaw);
        if (moved && jump && !stepping) jumpedAt = player.getServerWorld().getTime();
        decision = fromLava ? "step away from the lava" : stepping ? "sidestep off the edge" : jump && !stepping ? "jump for a critical" : "wait for the swing";
        if (shielding && !ready) {
            guard(true);
            decision = fromLava ? "step away from the lava, the shield up" : stepping ? "sidestep off the edge, the shield up" : "the shield up while the swing recovers";
        }
        boolean falling = airborne && player.getVelocity().y < 0 && player.fallDistance > 0;
        // With the jump ruled out by the edge there is no fall to wait for: it strikes from the ground, stepping off or not.
        // Waiting on, a player with its back to lava and no step off it never swung at the mob on it (E-07e5).
        boolean grounded = jumping && !airborne && !jumpSafe;
        if (moved && ready && (!jumping || falling || grounded)) {
            guard(false); // The shield comes down for the swing.
            boolean critical = critical(player);
            decision = critical ? "strike, critical" : "strike";
            if (grounded) tellGrounded(player, target, stepping);
            jumpedAt = -1;
            blow(player, target, critical);
        }
        return moved;
    }

    /** The blow at its foe, and what is confirmed to have come of it. */
    private void blow(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, boolean critical) {
        if (body.attack(issuedLease, targetId, slot, pearl)) {
            hits++;
            blowSinceStep = true;
            if (critical) crits++;
            // Confirmed only as a player sees it: the target's hurt flash, from this blow.
            var source = target.getRecentDamageSource();
            boolean landed = target.hurtTime == target.maxHurtTime && source != null && source.getAttacker() == player;
            touched |= landed;
            events.add((landed ? "hit-landed" : "hit-unseen") + " target=" + shortId(target) + (critical ? " critical" : ""));
            // Its own blow killed it (F-25c4fi): the fight's ending says the same of a foe that is only gone.
            if (landed && !target.isAlive()) events.add("killed target=" + shortId(target));
        } else if (!refusalTold) {
            refusalTold = true; // Once a fight: a strike refused without a word took a red test to find (F-25c4fb).
            KindredMod.LOGGER.info("F-25c4fb: {}'s strike at the {} refused: {}", player.getName().getString(),
                    net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(), !reaches(player, target)
                            ? "out of reach, " + String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(target.getBoundingBox().squaredMagnitude(player.getEyePos()))) + " from its eyes"
                            : !player.canSee(target) ? "hidden" : "not allowed now");
        }
    }

    /** How far over the player's feet a foe's are for getting nearer to be no use (F-25c6i33). */
    private static final double OVERHEAD = 1.5;
    /** The height of the ground the player last stood on in this fight, and whether its blow at arm's reach has been told. */
    private double groundY = Double.NaN;
    private boolean armsReachTold;

    /**
     * Whether its foe is in a blow's reach from the eyes, though farther than {@link #STRIKE_RANGE} by the feet, with no getting nearer (F-25c6i33): over it by
     * {@link #OVERHEAD}, or the step toward it refused. In e40c16 303 Kindred stood under a blaze on a fence for its last two fights, in reach for 421 of 425 ticks, and never
     * swung. Any other foe is closed in on as before, for the critical blow; a creeper is not struck so, nor a slime or a magma cube, which are over it only in
     * their jump; and a heavy hitter keeps its rules by lava.
     */
    private boolean atArmsReach(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, NativeNavigator navigator, float yaw, double distance, boolean visible) {
        if (player.isOnGround()) groundY = player.getY();
        if (!visible || distance <= STRIKE_RANGE || target instanceof CreeperEntity || target instanceof net.minecraft.entity.mob.SlimeEntity || heavy(target)
                || !reaches(player, target)) return false;
        if (overhead(player, target)) return true;
        // Standing still at the edge, a blow throws it backward: not with lava or a drop there. It steps back, as before.
        return player.isOnGround() && !footing(player, navigator, yaw, WALK_ON) && !(navigator.fireAhead(player, yaw) && roundTheFire(player, navigator, yaw) != null)
                && !intoLava(player, navigator, target, yaw + 180, false) && safeFrom(navigator, player.getX(), player.getY(), player.getZ(), yaw + 180, target);
    }

    /** Whether its foe's feet are {@link #OVERHEAD} or more over the ground it last stood on, or over its own feet in a fight begun in the air. */
    private boolean overhead(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target) {
        return target.getY() - (Double.isNaN(groundY) ? player.getY() : groundY) >= OVERHEAD;
    }

    /**
     * The blow from where it is (F-25c6i33), no step nearer. Over it: as in reach, the jump for a critical blow with it, which lifts its eyes 1.25 too. At a refused step no
     * jump: it stands and waits for the swing there, its shield up if it has one.
     */
    private boolean strikeAtArmsReach(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, NativeNavigator navigator, float yaw, double distance, boolean ready) {
        boolean over = overhead(player, target), moved;
        int before = hits;
        if (over) moved = strikeInReach(player, target, navigator, yaw, ready);
        else {
            moved = body.move(issuedLease, 0, 0, false, false, yaw);
            guard(!ready);
            decision = ready ? "strike at arm's reach" : "wait for the swing at arm's reach";
            if (moved && ready) blow(player, target, critical(player));
        }
        if (hits > before) tellArmsReach(player, target, distance, over);
        return moved;
    }

    private void tellArmsReach(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, double distance, boolean over) {
        if (armsReachTold) return;
        armsReachTold = true;
        KindredMod.LOGGER.info("F-25c6i33: {} strikes the {} at arm's reach, {} off by the feet, {} from its eyes, {} (health {})", player.getName().getString(),
                net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(), String.format(java.util.Locale.ROOT, "%.1f", distance),
                String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(target.getBoundingBox().squaredMagnitude(player.getEyePos()))),
                over ? "over it" : "no step nearer", String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()));
    }

    /**
     * Under its low roof (F-25c6i17a): it stands still, and strikes the enderman where it sees it as each swing is full. Out of
     * the sweep of its look till then: its eyes below the enderman's, for one looked at blinks away. One it is to draw, and not
     * after it yet, it looks in the eye.
     */
    private boolean underItsRoof(net.minecraft.server.network.ServerPlayerEntity player, net.minecraft.entity.mob.EndermanEntity enderman, float yaw, boolean ready) {
        if (!body.move(issuedLease, 0, 0, false, false, yaw)) return false;
        if (draws && enderman.getTarget() != player) {
            decision = "look it in the eye, to draw it";
            double across = Math.hypot(enderman.getX() - player.getX(), enderman.getZ() - player.getZ());
            return body.tilt(issuedLease, (float) -Math.toDegrees(Math.atan2(enderman.getEyeY() - player.getEyeY(), across)));
        }
        decision = "wait under its roof";
        if (ready && body.strikeSeenPart(issuedLease, enderman, pushes ? -1 : slot)) {
            decision = "strike from under its roof";
            hits++;
            var source = enderman.getRecentDamageSource();
            boolean landed = enderman.hurtTime == enderman.maxHurtTime && source != null && source.getAttacker() == player;
            touched |= landed;
            events.add((landed ? "hit-landed" : "hit-unseen") + " target=" + shortId(enderman));
            if (landed && !enderman.isAlive()) events.add("killed target=" + shortId(enderman));
            // One blow and done: the cell it is knocked out of is free for a moment only, and a fight stopped for the block was too late for it.
            if (pushes) settle("Knocked back out of the way of its roof", true);
            return true;
        }
        return body.tilt(issuedLease, NativePlayerBody.belowItsEyes(player.getEyePos(), enderman));
    }

    /**
     * Whether it is on a step away from lava this tick (E-07e4): one under way, or one begun now, with lava as near as a heavy hitter's
     * blow could carry it, and of what it sees. One is begun only when it ends a block farther from the lava than it stands, and
     * not again until a blow is struck or taken; else it fights where it is.
     */
    private boolean stepsFromLava(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, NativeNavigator navigator, double lava) {
        if (lavaStep != null) return stillStepping(player, navigator);
        double standing = dev.kindred.core.route.KnockbackGuard.HEAVY_STANDING;
        if (lava > standing || !blowSinceStep) return false;
        long started = System.nanoTime(), cpu = cpuTime();
        double clear = (target.getWidth() + player.getWidth()) / 2;
        var shore = lavaShoreSeen(player, navigator.core(), (int) Math.ceil(standing) + dev.kindred.core.route.LavaStep.FARTHEST);
        lavaStep = dev.kindred.core.route.LavaStep.away(navigator.core(), shore, player.getX(), player.getY(), player.getZ(), target.getX(), target.getZ(), clear,
                standing + dev.kindred.core.route.LavaStep.WORTH).orElse(null);
        noBetterGround = lavaStep == null;
        lavaLooks++;
        if (noBetterGround) lavaStayed++;
        if (++looksMade > 2) {
            cpu = cpuTime() - cpu;
            lavaLongest = Math.max(lavaLongest, cpu);
            lavaClock = Math.max(lavaClock, System.nanoTime() - started);
            if (cpu > 2_000_000) lavaSlow++;
        }
        if (lavaSaid == null) {
            lavaSaid = String.format(java.util.Locale.ROOT, "with lava %.1f behind it: %s", lava, lavaStep == null ? "stayed, no better ground, jumps as before"
                    : String.format(java.util.Locale.ROOT, "stepped away, to %.1f, %.1f, %.1f from it", lavaStep.x(), lavaStep.z(), lavaStep.room()));
        }
        if (lavaStep == null) {
            blowSinceStep = false; // Looked for once a blow, not every tick.
            return false;
        }
        lavaSteps++;
        lavaStepUntil = player.getServerWorld().getTime() + 10 + (long) (8 * Math.hypot(lavaStep.x() - player.getX(), lavaStep.z() - player.getZ()));
        return true;
    }

    /**
     * The near edge of the lava it sees from where it stands, within {@code reach} across, at its feet or as far under as a safe
     * drop goes: the open tops with open ground beside them, each with a clear line from its eyes (from any ground, the nearest lava
     * is one of those). Each column is read down to its first solid block, and only what it sees is in it.
     */
    private static java.util.List<dev.kindred.core.route.Cell> lavaShoreSeen(net.minecraft.server.network.ServerPlayerEntity player, dev.kindred.core.route.Navigator navigator, int reach) {
        var world = player.getServerWorld();
        int fx = (int) Math.floor(player.getX()), fy = (int) Math.floor(player.getY() + 0.2), fz = (int) Math.floor(player.getZ());
        int width = 2 * reach + 1;
        // The height of the lava's open top in each column, or of its first solid block, marked as one or the other.
        int none = Integer.MIN_VALUE;
        int[] top = new int[width * width];
        java.util.Arrays.fill(top, none);
        var at = new BlockPos.Mutable();
        net.minecraft.world.chunk.WorldChunk chunk = null;
        for (int dx = 0; dx < width; dx++) for (int dz = 0; dz < width; dz++) {
            if ((dx - reach) * (dx - reach) + (dz - reach) * (dz - reach) > reach * reach) continue;
            int x = fx - reach + dx, z = fz - reach + dz;
            if (chunk == null || chunk.getPos().x != x >> 4 || chunk.getPos().z != z >> 4) chunk = world.getChunkManager().getWorldChunk(x >> 4, z >> 4);
            if (chunk == null) continue;
            for (int y = fy; y >= fy - dev.kindred.core.route.Navigator.MAX_SAFE_DROP - 1; y--) {
                var state = chunk.getBlockState(at.set(x, y, z));
                if (state.isAir()) continue;
                if (state.getFluidState().isIn(net.minecraft.registry.tag.FluidTags.LAVA)) top[dx * width + dz] = y;
                else if (state.getCollisionShape(world, at).isEmpty()) continue;
                break;
            }
        }
        var eye = player.getEyePos();
        var shore = new java.util.ArrayList<dev.kindred.core.route.Cell>();
        for (int dx = 0; dx < width; dx++) for (int dz = 0; dz < width; dz++) {
            int y = top[dx * width + dz];
            if (y == none) continue;
            int x = fx - reach + dx, z = fz - reach + dz;
            boolean edge = false;
            for (var side : SIDES) {
                int ox = dx + side.getOffsetX(), oz = dz + side.getOffsetZ();
                if (edge || ox < 0 || oz < 0 || ox >= width || oz >= width || top[ox * width + oz] != none) continue;
                edge = navigator.clear(new dev.kindred.core.route.Cell(x + side.getOffsetX(), fy, z + side.getOffsetZ()));
            }
            if (edge && PortalRunCampaign.seesLavaTop(world, player, eye, at.set(x, y, z))) shore.add(new dev.kindred.core.route.Cell(x, y, z));
        }
        return shore;
    }

    private static final java.util.List<net.minecraft.util.math.Direction> SIDES = net.minecraft.util.math.Direction.Type.HORIZONTAL.stream().toList();

    /** This thread's own CPU time, in nanoseconds: by the clock a look also counts what the server waited through. */
    private static long cpuTime() {
        return java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();
    }

    /** Whether the step it is on goes on; once there, out of time or its way no longer safe, it is over. */
    private boolean stillStepping(net.minecraft.server.network.ServerPlayerEntity player, NativeNavigator navigator) {
        double dx = lavaStep.x() - player.getX(), dz = lavaStep.z() - player.getZ();
        if (Math.hypot(dx, dz) > 0.35 && player.getServerWorld().getTime() < lavaStepUntil && navigator.safeHeading(player, (float) Math.toDegrees(Math.atan2(-dx, dz)))) return true;
        lavaStep = null;
        blowSinceStep = false;
        return false;
    }

    /** A tick of that step, facing {@code yaw}, the mob. */
    private boolean walkStep(net.minecraft.server.network.ServerPlayerEntity player, float yaw) {
        double turn = Math.toRadians(yaw) - Math.atan2(-(lavaStep.x() - player.getX()), lavaStep.z() - player.getZ());
        return body.move(issuedLease, (float) Math.cos(turn), (float) Math.sin(turn), false, false, yaw);
    }

    /** Says, at most once a second, that it strikes from the ground as an edge behind rules out the jump (E-07e5). */
    private void tellGrounded(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, boolean stepping) {
        long now = player.getServerWorld().getTime();
        if (now - groundedToldAt < 20) return;
        groundedToldAt = now;
        KindredMod.LOGGER.info("{} strikes {} from the ground, {}: an edge behind it rules out the jump (E-07e5)", player.getName().getString(),
                net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(), stepping ? "stepping off it" : "with no safe step off it");
    }

    /**
     * Whether to jump for critical hits on {@code target}: not a creeper (hit and run keeps it from lighting), and only
     * where a jump is a fall (not in water or lava, on a ladder or vine, or blinded).
     */
    private static boolean jumps(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target) {
        return !(target instanceof CreeperEntity) && !player.isTouchingWater() && !player.isInLava() && !player.isClimbing()
                && !player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS) && !player.hasVehicle();
    }

    /** Vanilla's test for a critical hit, as the swing about to be made will meet it: falling, swing recovered, not sprinting. */
    private static boolean critical(net.minecraft.server.network.ServerPlayerEntity player) {
        return player.getAttackCooldownProgress(0.5f) > 0.9f && player.fallDistance > 0 && !player.isOnGround() && !player.isClimbing()
                && !player.isTouchingWater() && !player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS)
                && !player.hasVehicle() && !player.isSprinting();
    }

    /** The heavy hitters, whose hits toss a player well back. */
    private static boolean heavy(LivingEntity target) {
        return target instanceof net.minecraft.entity.mob.HoglinEntity || target instanceof net.minecraft.entity.mob.ZoglinEntity
                || target instanceof net.minecraft.entity.mob.RavagerEntity || target instanceof net.minecraft.entity.passive.IronGolemEntity
                || target instanceof net.minecraft.entity.mob.PiglinBruteEntity;
    }

    /**
     * Whether a hit from {@code target} cannot push a player at x, y, z over an edge, pushed toward {@code away}. A
     * heavy hitter's toss is not only straight back: vanilla adds a second push turned by a random angle (a hoglin's,
     * `Hoglin.knockback`, is turned by up to ten radians, so it can point almost anywhere), so the ground to the sides
     * must be safe too; a hoglin's toss threw the player into the lava beside it when only the ground behind was.
     */
    private static boolean safeFrom(NativeNavigator navigator, double x, double y, double z, float away, LivingEntity target) {
        return dev.kindred.core.route.KnockbackGuard.safe(navigator.core(), x, y, z, away, heavy(target));
    }

    /**
     * The step (forward, sideways) off an edge the player stands with its back to, still facing the mob along
     * {@code yaw}: round it forward and to a side, or straight to a side, the first that is safe to walk and leaves safe
     * ground behind a hit from where it lands; else the first that is safe to walk; else none.
     */
    private int[] offTheEdge(NativeNavigator navigator, LivingEntity target, float yaw) {
        var player = body.entity();
        int[][] steps = {{1, 1}, {1, -1}, {0, 1}, {0, -1}};
        int[] walkable = {0, 0};
        for (int[] step : steps) {
            float heading = yaw - (step[0] != 0 ? 45 : 90) * step[1];
            if (!footing(player, navigator, heading, WALK_ON)) continue;
            if (walkable[0] == 0 && walkable[1] == 0) walkable = step;
            double radians = Math.toRadians(heading);
            double x = player.getX() - Math.sin(radians), z = player.getZ() + Math.cos(radians);
            float away = (float) Math.toDegrees(Math.atan2(-(x - target.getX()), z - target.getZ()));
            if (safeFrom(navigator, x, player.getY(), z, away, target)
                    && (heavy(target) || !dev.kindred.core.route.KnockbackGuard.lightIntoLava(navigator.core(), x, player.getY(), z, away, false, overLava(player)))) return step;
        }
        return walkable;
    }

    /** How far on a body goes that walks off an edge or is steered in the air, and how near a foe's blow may come at it in a hop (F-25c6n32). */
    private static final double AIR_DRIFT = 1.6, BLOW_NEAR = 5;
    /** How far a body's side is kept out of lava along a step: a tick's walk or run and the slide after it, with a little over (F-25c6n32). */
    private static final double WALK_ON = 0.6, RUN_ON = 1.0;
    private static final float[] WALKED_TURNS = {0, 35, -35, 70, -70, 90, -90, 105, -105, 140, -140};
    private long footingToldAt = Long.MIN_VALUE / 2;

    /** Where a drop too deep to be safe is taken for lava: the Nether, whose floor it is (F-25c6n32). */
    private static boolean overLava(net.minecraft.server.network.ServerPlayerEntity player) { return player.getServerWorld().getDimension().ultrawarm(); }

    /** Whether a light hitter's blow toward {@code away} could carry it into lava from where it stands (F-25c6n32). */
    private static boolean intoLava(net.minecraft.server.network.ServerPlayerEntity player, NativeNavigator navigator, LivingEntity target, float away, boolean jumping) {
        return dev.kindred.core.route.KnockbackGuard.lightIntoLava(navigator.core(), player.getX(), player.getY(), player.getZ(), away, jumping, overLava(player));
    }

    /**
     * A heading of the fight's own that is safe to take: the ground ahead ({@link NativeNavigator#safeHeading}), and no lava its body would brush on the way (F-25c6n32).
     * In e40c16 two players backing off in 606's portal slid along its frame until a side of them was in the lava, the cell under their middle still their own.
     */
    private boolean footing(net.minecraft.server.network.ServerPlayerEntity player, NativeNavigator navigator, float heading, double way) {
        if (!navigator.safeHeading(player, heading)) {
            if (!toesSaid && navigator.byItsToes(player) && navigator.safeAhead(player, heading)) tellToes(player, heading);
            return false;
        }
        if (player.isInLava() || !navigator.core().wades(player.getX(), player.getY(), player.getZ(), heading, player.getWidth(), way)) return true;
        tellFooting(player, null, "no step that way, its side would be in the lava");
        return false;
    }

    private boolean toesSaid;

    /** Its acting line, once a fight: a heading it would have taken before (F-25c6n46). */
    private void tellToes(net.minecraft.server.network.ServerPlayerEntity player, float heading) {
        toesSaid = true;
        KindredMod.LOGGER.info("F-25c6n46: {} stands by its toes over a drop at {} {} {}: not on along {}, only back onto its block", player.getName().getString(),
                String.format(java.util.Locale.ROOT, "%.2f", player.getX()), String.format(java.util.Locale.ROOT, "%.2f", player.getY()), String.format(java.util.Locale.ROOT, "%.2f", player.getZ()),
                Math.round(net.minecraft.util.math.MathHelper.wrapDegrees(heading)));
    }

    /** Its acting line, at most once a second (F-25c6n32). */
    private void tellFooting(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, String what) {
        long now = player.getServerWorld().getTime();
        if (now - footingToldAt < 20) return;
        footingToldAt = now;
        KindredMod.LOGGER.info("F-25c6n32: {} fights by lava at {}{}: {}", player.getName().getString(), player.getBlockPos().toShortString(),
                target == null ? "" : ", " + net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(), what);
    }

    /** Raise or lower an off-hand shield, if the player has one; a no-op otherwise. */
    private void guard(boolean up) {
        var player = body.entity();
        boolean raised = player.isUsingItem() && player.getActiveItem().isOf(Items.SHIELD);
        if (up == raised || up && !player.getOffHandStack().isOf(Items.SHIELD)) return;
        body.block(issuedLease, up);
    }

    /** The nearest creeper within flee range whose fuse is burning. */
    private static CreeperEntity hissingCreeper(net.minecraft.server.network.ServerPlayerEntity player) {
        return player.getServerWorld().getEntitiesByClass(CreeperEntity.class, player.getBoundingBox().expand(CREEPER_FLEE),
                        creeper -> creeper.isAlive() && creeper.getFuseSpeed() > 0 && player.distanceTo(creeper) < CREEPER_FLEE)
                .stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
    }

    /** Sprint away from {@code threat} along the safest heading near straight away from it; stand if none is safe. */
    private boolean flee(NativeNavigator navigator, net.minecraft.entity.Entity threat) {
        var player = body.entity();
        float away = (float) Math.toDegrees(Math.atan2(-(player.getX() - threat.getX()), player.getZ() - threat.getZ()));
        long now = player.getServerWorld().getTime();
        // Straight away where that is open; else along the wall rather than into it; else wherever is safe; the least
        // turn first, and of two as small, the side it turned to a moment ago: running along a wall, one way, not back
        // and forth.
        float side = Float.isNaN(fleeTurn) || now - fledAt > 20 || fleeTurn == 0 ? 1 : Math.signum(fleeTurn);
        // Touching a wall it hops, a step or not: only where the hop comes down safe (F-25c6n40). With a step ahead and no hop, another heading first.
        boolean touches = player.isOnGround() && player.horizontalCollision, kept = false;
        for (boolean wanted : new boolean[]{true, false}) {
            for (float magnitude : new float[]{0, 35, 70, 105, 140}) {
                for (float turn : magnitude == 0 ? new float[]{0} : new float[]{side * magnitude, -side * magnitude}) {
                    float yaw = away + turn;
                    if (!footing(player, navigator, yaw, RUN_ON) || wanted && !open(player, yaw)) continue;
                    boolean hop = touches && navigator.core().hopLandsSafe(player.getX(), player.getY(), player.getZ(), yaw, player.getWidth(), HOP);
                    if (touches && !hop) {
                        kept = true;
                        tellNoHop(player, threat);
                        if (stepAhead(player, yaw)) continue;
                    }
                    fleeTurn = turn;
                    fledAt = now;
                    return body.move(issuedLease, 1.0f, 0, hop || player.isTouchingWater(), true, yaw);
                }
            }
        }
        // In a lane between lava no way is wide enough for a run: at a walk, then, rather than stand by what it runs from (F-25c6n32).
        for (boolean wanted : new boolean[]{true, false}) for (float turn : WALKED_TURNS) {
            float yaw = away + turn;
            if (!footing(player, navigator, yaw, WALK_ON) || wanted && !open(player, yaw) || kept && stepAhead(player, yaw)) continue;
            fleeTurn = turn;
            fledAt = now;
            if (!navigator.core().wades(player.getX(), player.getY(), player.getZ(), yaw, player.getWidth(), RUN_ON)) tellWalkedOff(player, threat, turn);
            return body.move(issuedLease, 1.0f, 0, player.isTouchingWater(), false, yaw);
        }
        return body.move(issuedLease, 0, 0, false, false, away);
    }

    /** How far a walk's hop carries as it closes in (F-25c6n44): of 2,873 in the recorded fights 99 in a hundred came down within 2.0. */
    private static final double HOP_IN = 2.0;
    private boolean noHopInSaid;
    private int alongSide = 1;

    /** The heading along a wall that keeps it from its foe where no hop is safe (F-25c6n44), the least turn first and the side it went a moment ago before the other, or null with none safe. */
    private Float alongTheWall(net.minecraft.server.network.ServerPlayerEntity player, NativeNavigator navigator, float yaw) {
        for (float turn : new float[]{35, 70, 105}) for (int side : new int[]{alongSide, -alongSide}) {
            float way = yaw + side * turn;
            if (!footing(player, navigator, way, WALK_ON) || !open(player, way) || stepAhead(player, way)) continue;
            alongSide = side;
            return way;
        }
        return null;
    }

    /** Its acting line, once a fight (F-25c6n44). */
    private void tellNoHopIn(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, Float along) {
        if (noHopInSaid) return;
        noHopInSaid = true;
        KindredMod.LOGGER.info("F-25c6n44: {} touches a wall at {} as it closes in on the {} {} off: no hop, lava or a deep drop where it would come down; {}", player.getName().getString(),
                player.getBlockPos().toShortString(), net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(), String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(target)),
                along == null ? "it stands off it" : "along it instead");
    }

    /** How far a sprinting hop carries on the level (F-25c6n40): of a hundred in the recorded fights, 97 came down within 3.7. */
    private static final double HOP = 3.7;
    private boolean noHopSaid;

    /** Its acting line, once a fight (F-25c6n40). */
    private void tellNoHop(net.minecraft.server.network.ServerPlayerEntity player, net.minecraft.entity.Entity threat) {
        if (noHopSaid) return;
        noHopSaid = true;
        KindredMod.LOGGER.info("F-25c6n40: {} touches a wall at {} as it steps back from the {} {} off: no hop, lava or a deep drop where it would come down", player.getName().getString(),
                player.getBlockPos().toShortString(), net.minecraft.registry.Registries.ENTITY_TYPE.getId(threat.getType()).getPath(), String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(threat)));
    }

    /** Something at its feet a stride ahead along {@code yaw} that only a hop would take it over, or nothing would (F-25c6n40). */
    private static boolean stepAhead(net.minecraft.server.network.ServerPlayerEntity player, float yaw) {
        double radians = Math.toRadians(yaw);
        var world = player.getServerWorld();
        BlockPos feet = BlockPos.ofFloored(player.getX() - Math.sin(radians) * 0.8, player.getY() + 0.2, player.getZ() + Math.cos(radians) * 0.8);
        var shape = world.getBlockState(feet).getCollisionShape(world, feet);
        return !shape.isEmpty() && feet.getY() + shape.getMax(net.minecraft.util.math.Direction.Axis.Y) > player.getY() + player.getStepHeight();
    }

    private long walkedOffToldAt = Long.MIN_VALUE / 2;

    /** Said where it flees at a walk and no lava is why, at most once a second: before F-25c6n32 it stood still there. */
    private void tellWalkedOff(net.minecraft.server.network.ServerPlayerEntity player, net.minecraft.entity.Entity threat, float turn) {
        long now = player.getServerWorld().getTime();
        if (now - walkedOffToldAt < 20) return;
        walkedOffToldAt = now;
        KindredMod.LOGGER.info("F-25c6n32: {} at {} flees the {} {} off at a walk, turned {}: no way safe for a run, no lava by it", player.getName().getString(), player.getBlockPos().toShortString(),
                net.minecraft.registry.Registries.ENTITY_TYPE.getId(threat.getType()).getPath(), String.format(java.util.Locale.ROOT, "%.1f", player.distanceTo(threat)), Math.round(turn));
    }

    /** No wall a stride ahead along {@code yaw}: nothing solid at head height (a step at the feet alone is jumped). */
    private static boolean open(net.minecraft.server.network.ServerPlayerEntity player, float yaw) {
        double radians = Math.toRadians(yaw);
        var world = player.getServerWorld();
        for (double reach : new double[]{0.8, 1.6}) {
            BlockPos head = BlockPos.ofFloored(player.getX() - Math.sin(radians) * reach, player.getY() + 1.2, player.getZ() + Math.cos(radians) * reach);
            if (!world.getBlockState(head).getCollisionShape(world, head).isEmpty()) return false;
        }
        return true;
    }

    /**
     * Lost nothing but wear (worn-out weapons, tools, armor or shields, as many as the game counts broken: a pickaxe
     * struck with from the hotbar included); anything eaten was bitten in the fight; anything gained was picked up. A
     * hunt's compass is the match's: taken back when the fight ends the hunt, it was never the player's to lose.
     */
    private boolean conserved(InventoryEvidence after) {
        creditEating();
        Map<Item, Integer> lost = new HashMap<>();
        for (ItemStack stack : before.stacks()) if (!stack.isEmpty() && !HuntCompass.handed(stack)) lost.merge(stack.getItem(), stack.getCount(), Integer::sum);
        for (ItemStack stack : after.stacks()) if (!stack.isEmpty() && !HuntCompass.handed(stack)) lost.merge(stack.getItem(), -stack.getCount(), Integer::sum);
        for (var entry : lost.entrySet()) {
            if (entry.getValue() <= 0) continue;
            // Eaten in the fight (E-41b): no more than the bites it began.
            if (entry.getValue() <= Math.max(eaten.getOrDefault(entry.getKey(), 0), bitten.getOrDefault(entry.getKey(), 0))) continue;
            // Worn out in the fight: whatever it struck with (a pickaxe from the hotbar, with no sword), or the armour or
            // shield it was struck through, as many as the game counts broken. Counted as lost, not as an outcome to
            // reconcile: in the live run on a286cc8, Sol's stone pickaxe broke on its last blow, and its body was taken
            // out for the rest of the run (F-25c4o).
            Integer was = brokenBefore.get(entry.getKey());
            if (was == null || entry.getValue() > broken(entry.getKey()) - was) {
                loss = entry.getValue() + " " + net.minecraft.registry.Registries.ITEM.getId(entry.getKey()).getPath();
                return false;
            }
        }
        return true;
    }

    private int broken(Item item) {
        return body.entity().getStatHandler().getStat(net.minecraft.stat.Stats.BROKEN.getOrCreateStat(item));
    }

    /**
     * Food it was eating when the fight ended, credited (E-41b): a fight can end on the tick the game takes a bite,
     * before the melee's own credit comes round, and what was eaten is not lost.
     */
    private void creditEating() {
        if (eating == null) return;
        int now = body.entity().getInventory().count(eating);
        if (now < eatingBefore) eaten.merge(eating, eatingBefore - now, Integer::sum);
        eatingBefore = now;
    }

    /**
     * Log only (E-07e5): a mob that has the player as its target in strike reach for {@link #IDLE_TICKS} ticks in a row and no
     * swing made in them is said once a fight, with what the fight decided in each. In #844's CI a player stood 80 ticks among
     * magma cubes and never swung, and its log could not say why. The mob in reach need not be the one fought; the line tells
     * the two apart, and how many of the ticks its swing was ready and its target seen. Nothing the fight decides reads this.
     */
    private void watchIdle(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, boolean visible, boolean ready, double distance) {
        if (idleTold) return;
        var near = player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, player.getBoundingBox().expand(STRIKE_RANGE),
                mob -> mob.isAlive() && mob.getTarget() == player && player.distanceTo(mob) <= STRIKE_RANGE);
        if (hits + nearHits != idleHits || near.isEmpty()) {
            idleHits = hits + nearHits;
            idle = idleReady = idleSeen = 0;
            idleDecisions.clear();
            return;
        }
        idle++;
        if (ready) idleReady++;
        if (visible) idleSeen++;
        idleDecisions.merge(decision == null || decision.isEmpty() ? "none" : decision, 1, Integer::sum);
        if (idle < IDLE_TICKS) return;
        idleTold = true;
        KindredMod.LOGGER.info("{} has not swung in {} ticks with {} mobs after it in reach: fighting {} {} off, {} of them; swing ready {} ticks, target seen {}, on the ground now {}; decided {} (E-07e5)",
                player.getName().getString(), idle, near.size(), net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(),
                String.format(java.util.Locale.ROOT, "%.1f", distance), near.contains(target) ? "one" : "none", idleReady, idleSeen, player.isOnGround(), idleDecisions);
    }

    /** This tick in the fight's record: the player, the target as it could know it, the choice, the confirmed events. */
    private void record(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, boolean visible, double distance) {
        if (recorder == null) return;
        if (player.hurtTime > 0 && player.hurtTime == player.maxHurtTime) {
            var source = player.getRecentDamageSource();
            var attacker = source == null ? null : source.getAttacker();
            events.add("hit-taken from=" + (attacker == null ? "unknown" : net.minecraft.registry.Registries.ENTITY_TYPE.getId(attacker.getType()).getPath()));
        }
        var shield = player.getOffHandStack();
        int wear = shield.isOf(Items.SHIELD) ? shield.getDamage() : -1;
        if (shieldWear >= 0 && wear > shieldWear) events.add("blocked");
        shieldWear = wear;
        var belief = body.beliefs().of(target.getUuid(), target.getMaxHealth(), target instanceof net.minecraft.entity.player.PlayerEntity,
                player.getServerWorld().getTime());
        var seen = new dev.kindred.core.tactics.EncounterRecorder.Seen(shortId(target),
                net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(), distance, visible,
                NativePlayerBody.believedHealth(player, target), belief.confidence(),
                target instanceof net.minecraft.entity.mob.MobEntity mob && mob.getTarget() == player,
                target.getX() - player.getX(), target.getY() - player.getY(), target.getZ() - player.getZ());
        var self = new dev.kindred.core.tactics.EncounterRecorder.Self(player.getX(), player.getY(), player.getZ(), player.getHealth(),
                player.getAttackCooldownProgress(0.5f), player.isOnGround(), player.isBlocking(),
                net.minecraft.registry.Registries.ITEM.getId(player.getMainHandStack().getItem()).toString(), Math.max(0, player.getFireTicks()));
        recorder.record(new dev.kindred.core.tactics.EncounterRecorder.Frame(player.getServerWorld().getTime(), self, java.util.List.of(seen), decision, events));
        events.clear();
    }

    private static String shortId(net.minecraft.entity.Entity entity) {
        return entity.getUuidAsString().substring(0, 8);
    }

    /** The fight given up with the foe alive: noted for the plan, with whether either ever touched the other (F-25c4er). */
    private void brokeOff(LivingEntity target, String reason) {
        body.fightEnded(new NativePlayerBody.FightEnd(targetId, touched, body.entity().distanceTo(target), target.getPos(), reason));
        settle(reason, false);
    }

    private void settle(String reason, boolean won) {
        body.stopInputs();
        if (recorder != null) {
            recorder.end(reason);
            EncounterLog.write(body.entity().getServer(), body.entity().getUuid(), recorder);
            recorder = null;
        }
        if (lavaSaid != null) {
            KindredMod.LOGGER.info("{} fought a heavy hitter {}; {} looks, {} steps, stayed {}; of CPU time the longest look {} ms, {} over 2 ms, by the clock {} ms (E-07e4)",
                    body.entity().getName().getString(), lavaSaid, lavaLooks, lavaSteps, lavaStayed, String.format(java.util.Locale.ROOT, "%.2f", lavaLongest / 1.0E6), lavaSlow,
                    String.format(java.util.Locale.ROOT, "%.2f", lavaClock / 1.0E6));
        }
        if (hits > 0) KindredMod.LOGGER.info("{} fight: {} hits, {} critical - {}", body.entity().getName().getString(), hits, crits, reason);
        var after = InventoryEvidence.capture(body);
        if (conserved(after)) {
            admission.verify(after.description() + "; hits=" + hits + "; crits=" + crits, reason);
            result = won ? Step.completed(Map.of("hits", String.valueOf(hits), "outcome", reason)) : Step.blocked(reason, true);
        } else {
            unknown = true;
            KindredMod.LOGGER.warn("{} fight: owned items changed beyond wear and pickups: {} lost; eaten {}, bites begun {}",
                    body.entity().getName().getString(), loss, eaten, bitten);
            admission.uncertain(reason + "; owned items changed beyond wear and pickups");
            result = Step.blocked("Fight outcome requires reconciliation", true);
        }
    }

    @Override boolean permits(NativePlayerBody.Intent intent, BlockPos requested) {
        if (halted || admission == null || admission.phase() != ActionAdmission.Phase.ISSUED || !fighting || result != null) return false;
        return intent == NativePlayerBody.Intent.MOVE || intent == NativePlayerBody.Intent.ATTACK || intent == NativePlayerBody.Intent.SELECT_SLOT
                || intent == NativePlayerBody.Intent.BLOCK || intent == NativePlayerBody.Intent.EAT && melee != null;
    }
    @Override boolean uncertain() { return unknown; }
    @Override ActionRecord snapshot() { return admission == null ? null : admission.snapshot(); }
    @Override String phase() { return admission == null ? "NOT_PREPARED" : admission.phase().name(); }
    @Override CompletableFuture<ActionRecord> close() {
        halted = true;
        body.stopInputs();
        if (flush != null) return flush;
        if (admission != null && admission.phase() == ActionAdmission.Phase.ISSUED && result == null) settle("The fight was interrupted", false);
        flush = admission == null ? CompletableFuture.completedFuture(null) : admission.close();
        return flush;
    }
    @Override public void halt() { close(); }
    @Override public boolean settled() { return true; }
}
