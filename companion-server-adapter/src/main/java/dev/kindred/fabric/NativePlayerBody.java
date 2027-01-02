package dev.kindred.fabric;

import com.mojang.authlib.GameProfile;
import dev.kindred.core.ActionArbiter;
import dev.kindred.core.ActionLease;
import dev.kindred.core.BodyAdapter;
import dev.kindred.core.Companion;
import dev.kindred.core.guide.Makings;
import dev.kindred.core.logistics.ChestOrganizationPolicy;
import net.minecraft.block.BlockState;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.item.Item;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.network.ClientConnection;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.util.WorldSavePath;
import net.minecraft.network.NetworkState;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.DisconnectionInfo;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.PacketCallbacks;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.common.SyncedClientOptions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.RaycastContext;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import java.net.SocketAddress;
import java.net.InetSocketAddress;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.ShieldItem;
import net.minecraft.item.SwordItem;
import net.minecraft.block.CropBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * In plain terms: the AI player's actual body in the world: a real server player, moved, turned and acted
 * through the same game mechanics a human's player is (walking, jumping, mining, placing, using items,
 * fighting, eating, sleeping). It only carries out what it is told one step at a time; deciding what to do,
 * saving and permissions all live elsewhere.
 *
 * Technical: Native survival-mechanics backend; full player qualification remains F-25b.
 * The caller owns registration, saves, admission, claims and the existing arbiter. No autonomous
 * controller or work queue lives here. All methods, including native ticking, are server-thread only.
 */
final class NativePlayerBody implements BodyAdapter {
    enum Intent { MOVE, SELECT_SLOT, EAT, EQUIP, MINE, CRAFT, PLACE, SMELT, SWAP, ATTACK, BLOCK, TILL, PLANT, HARVEST, SLEEP, IGNITE_PORTAL, CHEST_ORGANIZE, TOSS, BUCKET, THROW, BOAT, FRAME, SHOOT, FEED, GATE, TAKE, DOOR, LOOK, RENAME, TRADE, CART, SHEAR, ENCHANT, BREW, SMITH, FISH, RIDE }

    /** Rechecks server policy, paid activity, revisions/claims and the task's authorized target. */
    @FunctionalInterface
    interface MutationGate {
        boolean permits(ActionLease lease, Intent intent, BlockPos target);
    }

    private NativePlayer player; // A vanilla respawn replaces the entity, as it does for every player.
    private final Companion identity;
    private final MutationGate gate;
    private ActionArbiter arbiter;
    private ActionLease controls;
    private float forward;
    private float sideways;
    private boolean jump;
    private boolean sprint;
    /**
     * The sneak held as a movement input (E-71a): set on the player each tick while held, so vanilla's own edge rule keeps
     * it on the block it stands on, and walking slows as a client slows it. Only a skill that steers with
     * {@link #crouchWalk} holds it; every halt lets it go.
     */
    private boolean sneak;
    /** Swimming down (F-25c4eo): the push down a sneaking player's client gives it in water, each tick while held. */
    private boolean diving;
    /** Vanilla's own push, {@code LivingEntity.knockDownwards}. */
    private static final double DIVE_PUSH = 0.04;
    /** F-25c6n5c: the last steer was a crouch walk, which only {@code native_bridge} steers with. */
    private boolean crouchSteered;
    /**
     * F-25c6n5c: a halt kept the crouch while the feet hung over an open edge after a bridge ({@link EdgeCrouchHold}). A
     * pose, not an input: set on the player each tick until the next skill acts, or it is off the ground or dead.
     */
    private boolean edgeHold;
    /** Paddle inputs while in a boat, set on the boat each tick as a client sets them. */
    private boolean rowForward, rowLeft, rowRight;
    private BlockPos miningTarget;
    private BlockState miningState;
    private float miningProgress;
    private long miningAttempt;
    private MiningReceipt miningReceipt;
    private NativeConnection connection;
    private boolean connected;
    private boolean preparedLoadCalled;
    private UUID saveReceipt;
    private long foodUses;
    private boolean portalTravelAuthorized = false;
    private Runnable tickHook = () -> { };
    /** Ticks this body has run, for a status line that asks whether it is ticking at all. */
    private long ticksRun;
    /** What this player can know of others' health from the hits it saw land (E-41a); never the server's number. */
    private final dev.kindred.core.tactics.HealthBeliefs beliefs = new dev.kindred.core.tactics.HealthBeliefs();

    /**
     * The drops of its own breaks, the last 64 (F-22c94a): a player knows where what it broke fell even when it is out of
     * sight, as the obsidian in the hole its lava left, under the shore it stood on. Only these; never another's. Kept in
     * memory only, never saved, and cleared as the body respawns.
     */
    private final java.util.LinkedHashSet<java.util.UUID> ownDrops = new java.util.LinkedHashSet<>();

    void knowOwnDrop(java.util.UUID drop) {
        ownDrops.remove(drop);
        ownDrops.add(drop);
        while (ownDrops.size() > 64) ownDrops.remove(ownDrops.iterator().next());
    }

    boolean ownDrop(java.util.UUID drop) { return ownDrops.contains(drop); }

    /** What it tossed to someone, left lying for them (F-25c4ij). */
    private final GiftsLeft giftsLeft = new GiftsLeft();
    GiftsLeft giftsLeft() { return giftsLeft; }

    /** Whether {@code drop} is what the AI player {@code player} gave away and leaves lying. */
    static boolean leavesGift(ServerPlayerEntity player, net.minecraft.entity.ItemEntity drop) {
        return player instanceof NativePlayer own && own.body().giftsLeft.leaves(drop);
    }
    private boolean creativeAllowed;
    private boolean adventureAllowed;
    /**
     * Whether this player may attack another player (M-00a, D7): only a joined participant of a running match it is in.
     * The runtime sets it; until then every player target is refused.
     */
    private java.util.function.BiPredicate<UUID, UUID> pvp = (attacker, target) -> false;
    /** The beliefs of a viewer that is no native player: every creature at its kind's full health. Read only. */
    private static final dev.kindred.core.tactics.HealthBeliefs NO_BELIEFS = new dev.kindred.core.tactics.HealthBeliefs();
    private Runnable deathHook = () -> { };
    /** What killed the body last, as the game gave it to its death (F-31's death event); null before any death. */
    private net.minecraft.entity.damage.DamageSource deathSource;
    /** Another player's hit that got through to the body: who, and what it took after armour, absorption included. */
    interface HitHook { void hit(ServerPlayerEntity by, float taken); }
    private HitHook hitHook = (by, taken) -> { };
    /** Any harm that got through to the body, whatever its source, and what it took (E-49). */
    interface HarmHook { void harmed(net.minecraft.entity.damage.DamageSource source, float taken); }
    private HarmHook harmHook = (source, taken) -> { };
    /** Something another player threw that the body picked up: who threw it, and what (E-49). */
    interface GiftHook { void gift(ServerPlayerEntity from, net.minecraft.item.ItemStack stack); }
    private GiftHook giftHook = (from, stack) -> { };
    private boolean respawning;

    /** Optional per-tick cap wired from {@link PlayerRuntime#MAX_BLOCK_CHECKS_PER_TICK}. */
    @FunctionalInterface
    interface BlockScanBudget {
        /** @return {@code true} when one block check was charged against the tick budget */
        boolean tryConsumeScan();
    }

    private BlockScanBudget blockScanBudget = () -> true;

    void bindBlockScanBudget(BlockScanBudget budget) {
        this.blockScanBudget = budget != null ? budget : () -> true;
    }

    /** Constructs dormant, unregistered mechanics; never replaces or loads an existing saved body. */
    NativePlayerBody(ServerWorld world, Companion identity, Vec3d position, MutationGate gate) {
        if (!world.getServer().isOnThread()) throw new IllegalStateException("Native player creation requires the server thread");
        this.identity = Objects.requireNonNull(identity);
        this.gate = Objects.requireNonNull(gate);
        Objects.requireNonNull(position);
        if (identity.entityId() == null) throw new IllegalArgumentException("A reconciled native body UUID is required");
        if (!world.getRegistryKey().getValue().toString().equals(identity.dimension())) {
            throw new IllegalArgumentException("Body dimension differs from metadata");
        }
        if (!Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)
                || !world.isChunkLoaded(BlockPos.ofFloored(position))
                || !world.getWorldBorder().contains(BlockPos.ofFloored(position))) {
            throw new IllegalArgumentException("Native body needs a finite position in an already loaded world area");
        }
        for (ServerWorld loaded : world.getServer().getWorlds()) {
            if (loaded.getEntity(identity.entityId()) != null) throw new IllegalStateException("Native body UUID is already loaded");
        }
        if (world.getServer().getPlayerManager().getPlayer(identity.entityId()) != null) {
            throw new IllegalStateException("Native body UUID is already connected");
        }
        // Stable profile name using canonical display name when valid; canonical roster skins use verified Mojang textures.
        String safeName = identity.displayName() != null && !identity.displayName().isBlank()
                ? identity.displayName().trim().replaceAll("[^a-zA-Z0-9_]", "")
                : "";
        if (safeName.length() > 16) safeName = safeName.substring(0, 16);
        if (safeName.isEmpty()) {
            safeName = "K_" + identity.entityId().toString().replace("-", "").substring(0, 14);
        }
        String profileName = safeName;
        player = new NativePlayer(world, RosterGameProfiles.forNativeBody(identity.entityId(), profileName, identity.displayName()));
        player.setCustomName(Text.literal(identity.displayName()));
        player.setCustomNameVisible(true);
        player.refreshPositionAndAngles(position.x, position.y, position.z, 0, 0);
        player.changeGameMode(GameMode.SURVIVAL);
        haltControls();
    }

    ServerPlayerEntity entity() { requireThread(); return player; }
    long foodUses() { requireThread(); return foodUses; }

    record MiningReceipt(long sequence, long attempt, UUID playerId, UUID nativeId, String dimension,
                         ActionLease lease, BlockPos position, int previousBlockState) { }
    Optional<MiningReceipt> miningReceipt() { requireThread(); return Optional.ofNullable(miningReceipt); }

    /** Observation only. Fabric attributes the successful break to its actual native player. */
    static void observedBreak(net.minecraft.world.World world, net.minecraft.entity.player.PlayerEntity actor,
                              BlockPos position, BlockState previousState) {
        if (actor instanceof NativePlayer nativePlayer && nativePlayer.getWorld() == world) {
            nativePlayer.recordBreak(position, previousState);
        }
    }

    static boolean allowBreak(net.minecraft.world.World world, net.minecraft.entity.player.PlayerEntity actor, BlockPos position, BlockState state) {
        if (!(actor instanceof NativePlayer nativePlayer)) return true;
        return nativePlayer.getWorld() == world && nativePlayer.allowBreak(position, state);
    }

    /** Cells its own breaks and places changed, the last few dozen, until its campaign's memory takes them (F-22c135j1). */
    private final java.util.ArrayDeque<BlockPos> ownEdits = new java.util.ArrayDeque<>();
    private static final int OWN_EDITS = 64;

    /** Hits it takes on blocks of its own (log only, F-25c6n37). */
    final OwnFootingHits footing = new OwnFootingHits();

    private void ownEdit(BlockPos position) {
        if (ownEdits.size() >= OWN_EDITS) ownEdits.removeFirst();
        ownEdits.addLast(position.toImmutable());
    }

    /** Each cell its own breaks and places changed since the last call, oldest first, handed over and let go (F-22c135j1). */
    void drainOwnEdits(java.util.function.Consumer<BlockPos> each) {
        requireThread();
        while (!ownEdits.isEmpty()) each.accept(ownEdits.removeFirst());
    }

    /** Its own last breaks, each with its number, receipt or none (F-22c229): a break that lands as its authority ends, or of a block changed under it, leaves no receipt. */
    private final java.util.ArrayDeque<Map.Entry<Long, BlockPos>> ownBreaks = new java.util.ArrayDeque<>();
    private long ownBreakCount;

    /** The number of its own last break: what an action keeps as it begins, to ask {@link #brokeSince}. */
    long ownBreakCount() { requireThread(); return ownBreakCount; }

    /** Whether it broke the block at {@code position} itself after its {@code since}th break; true as well where that is no longer known. */
    boolean brokeSince(long since, BlockPos position) {
        requireThread();
        if (ownBreakCount - since > ownBreaks.size()) return true;
        return ownBreaks.stream().anyMatch(own -> own.getKey() > since && own.getValue().equals(position));
    }

    private void recordMiningBreak(BlockPos position, BlockState previousState) {
        requireThread();
        if (ownBreaks.size() >= OWN_EDITS) ownBreaks.removeFirst();
        ownBreaks.addLast(Map.entry(++ownBreakCount, position.toImmutable()));
        if (player.getWorld().getBlockState(position) != previousState) ownEdit(position);
        if (!current(controls) || miningTarget == null || !miningTarget.equals(position) || miningState != previousState
                || player.getWorld().getBlockState(position) == previousState
                || (miningReceipt != null && miningReceipt.attempt() == miningAttempt)) return;
        miningReceipt = new MiningReceipt(miningReceipt == null ? 1 : Math.incrementExact(miningReceipt.sequence()),
                miningAttempt, identity.id(), player.getUuid(), identity.dimension(), controls, position.toImmutable(),
                net.minecraft.block.Block.getRawIdFromState(previousState));
    }

    void onTick(Runnable hook) { requireThread(); tickHook = Objects.requireNonNull(hook); }

    /**
     * Where a fault thrown in this player's turn goes on a real server (F-31m), or null where nothing is caught (game tests,
     * evaluation games), the default.
     */
    private java.util.function.Consumer<RuntimeException> turnFault;

    void onTurnFault(java.util.function.Consumer<RuntimeException> handler) { requireThread(); turnFault = handler; }

    /** This player's turn: its runtime's decision, then what its eyes keep of the piglins about it. */
    private void ownTurn() {
        tickHook.run();
        // F-25c6p2 (i): what its eyes see of the piglins about it, each tick in the Nether, so a piglin it lost sight of is
        // remembered where it last saw it.
        // F-25c6p5 (log only): a piglin's first blow in a fight told, read before the memory moves on a tick.
        PiglinFightLog.tick(player);
        if (PiglinSight.nether(player) && !StrongholdLeg.wearsGold(player)) PiglinSight.update(player);
    }

    /**
     * Its turn, caught where armed (F-31m): a fault in it, on a real server, stops this player's action, not the server,
     * and the body's own tick after it still runs. Where it is not armed (game tests, evaluation games) the fault goes up
     * as before, and the test or the game goes red. An {@link Error} is never caught.
     */
    private void turn() {
        var onFault = turnFault;
        if (onFault == null) {
            ownTurn();
            return;
        }
        try {
            ownTurn();
        } catch (RuntimeException fault) {
            onFault.accept(fault);
        }
    }

    /** For fixtures (F-31m): one turn of this player, as its tick runs it, outside the server's tick. */
    void turnForFixtures() { requireThread(); turn(); }

    long ticksRun() { return ticksRun; }

    dev.kindred.core.tactics.HealthBeliefs beliefs() { return beliefs; }

    /**
     * A fight that ended by itself, its foe still alive (F-25c4er): whether a hit landed either way, and where the foe was.
     * One stopped for something else (a hazard, a stop, the match's end) is not recorded.
     */
    record FightEnd(UUID foe, boolean touched, double distance, net.minecraft.util.math.Vec3d at, String why) { }

    private FightEnd fightEnd;

    void fightEnded(FightEnd end) { fightEnd = end; }

    /** When it was last said that it keeps to its dig in a fight (F-25c6k35): once a spell, not once a fight. */
    long keptToDigSaidAt = Long.MIN_VALUE / 2;
    /** When a walk of its own last asked what its way would have been without the price of a drop's side, in world ticks (F-25c6n45). */
    long offDropAskedAt = Long.MIN_VALUE / 2;
    /** Its age when it last stepped back into its dig before several mobs (F-25c6k35): not again before a blow of its own; and when that was last said. */
    int steppedIntoDigAge = Integer.MIN_VALUE;
    long steppedIntoDigSaidAt = Long.MIN_VALUE / 2;

    /** The last fight's end, once. */
    java.util.Optional<FightEnd> takeFightEnd() {
        var end = java.util.Optional.ofNullable(fightEnd);
        fightEnd = null;
        return end;
    }

    void pvp(java.util.function.BiPredicate<UUID, UUID> rule) { pvp = java.util.Objects.requireNonNull(rule); }

    /** Whether a strike at {@code target} is allowed at all: any creature but this player, a player only as {@link #pvp} allows. */
    boolean mayStrike(LivingEntity target) {
        return target != player && (!(target instanceof PlayerEntity) || pvp.test(player.getUuid(), target.getUuid()));
    }

    /**
     * The health {@code viewer} can believe {@code target} has (E-41a): worked out from the hits it saw land, as a player
     * would, never read from the server. The Dragon's is the exception, shown to every player on its boss bar.
     */
    static double believedHealth(ServerPlayerEntity viewer, LivingEntity target) {
        if (target instanceof net.minecraft.entity.boss.dragon.EnderDragonEntity) return target.getHealth();
        var beliefs = viewer instanceof NativePlayer nativePlayer ? nativePlayer.body().beliefs : NO_BELIEFS;
        return beliefs.of(target.getUuid(), target.getMaxHealth(), target instanceof PlayerEntity, viewer.getServerWorld().getTime()).value();
    }

    /**
     * A strike just made on {@code target}, recorded if the player saw it land (the target's hurt flash, from this
     * player's blow) as what the ruleset says it deals: the weapon at its charge, critical or not, through the armour the
     * player can see, and held to its excess within the damage immunity of the player's last hit.
     */
    private void recordHit(LivingEntity target, ItemStack weapon, float charge, boolean critical) {
        var source = target.getRecentDamageSource();
        if (target.hurtTime != target.maxHurtTime || source == null || source.getAttacker() != player) return;
        int strength = player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.STRENGTH)
                ? player.getStatusEffect(net.minecraft.entity.effect.StatusEffects.STRENGTH).getAmplifier() + 1 : 0;
        double raw = dev.kindred.core.tactics.DamageModel.hit(Weapons.of(weapon).orElse(dev.kindred.core.tactics.DamageModel.Weapon.HAND),
                charge, critical, strength, player.fallDistance);
        double dealt = dev.kindred.core.tactics.CombatRuleset.afterArmour(raw, target.getArmor(),
                target.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ARMOR_TOUGHNESS));
        beliefs.hit(target.getUuid(), target.getMaxHealth(), target instanceof PlayerEntity, dealt, player.getServerWorld().getTime());
    }
    /** Runs when the body dies, before vanilla drops its inventory, so in-flight work settles against real contents. */
    void onDeath(Runnable hook) { requireThread(); deathHook = Objects.requireNonNull(hook); }

    /** What killed the body last, or null. */
    net.minecraft.entity.damage.DamageSource deathSource() { return deathSource; }

    /** Runs when another player's hit gets through to the body and it lives (E-41g): what the hit took, measured. */
    void onHitByPlayer(HitHook hook) { requireThread(); hitHook = Objects.requireNonNull(hook); }

    /** Runs when any harm gets through to the body, killing or not (E-49): its source and what it took. */
    void onHarm(HarmHook hook) { requireThread(); harmHook = Objects.requireNonNull(hook); }

    /** Runs when the body picks up something another player threw (E-49): a gift, or what was taken given back. */
    void onGift(GiftHook hook) { requireThread(); giftHook = Objects.requireNonNull(hook); }

    /**
     * Vanilla respawn of this dead, still-registered body: the same identity at its spawn point with whatever
     * vanilla keeps (an empty inventory unless keepInventory is on). Nothing is restored or recreated here.
     */
    void respawn() {
        requireThread();
        if (!connected()) throw new IllegalStateException("Only a registered native body can respawn");
        if (player.isAlive()) throw new IllegalStateException("The native body is alive");
        if (controls != null && arbiter != null) arbiter.cancel(controls);
        haltControls();
        controls = null;
        ownDrops.clear(); // Its own breaks' drops are its last life's (F-22c94a).
        giftsLeft.clear();
        NativePlayer dead = player;
        var handler = dead.networkHandler;
        ServerPlayerEntity fresh;
        respawning = true;
        try {
            fresh = dead.server.getPlayerManager().respawnPlayer(dead, false, net.minecraft.entity.Entity.RemovalReason.KILLED);
        } finally {
            respawning = false;
        }
        if (!(fresh instanceof NativePlayer next)) throw new IllegalStateException("Respawn did not produce the native body");
        handler.player = next; // What a client's respawn packet handler does with the returned entity.
        player = next;
        next.setCustomName(Text.literal(identity.displayName()));
        next.setCustomNameVisible(true);
        next.changeGameMode(GameMode.SURVIVAL);
        haltControls();
    }
    void stopInputs() { requireThread(); haltControls(true); }

    UUID saveNow() {
        requireThread();
        if (!connected()) throw new IllegalStateException("Only a registered native body can be saved");
        saveReceipt = UUID.randomUUID();
        writeNativePlayerFile();
        return saveReceipt;
    }

    /** Same compressed layout as vanilla {@code PlayerManager#savePlayerData}, without statistics/advancement side paths that fail for native bodies. */
    private void writeNativePlayerFile() {
        Path directory = player.server.getSavePath(WorldSavePath.PLAYERDATA);
        Path file = directory.resolve(player.getUuidAsString() + ".dat");
        Path temp = directory.resolve(player.getUuidAsString() + ".dat_" + UUID.randomUUID());
        if (PlayerSaves.pending(player.getUuid())) {
            // A trade's save of this body is still being written: this one goes after it, never under it (M-06g).
            PlayerSaves.enqueue(player.getUuid(), directory, player.writeNbt(new NbtCompound()))
                    .whenComplete((ignored, failure) -> { if (failure != null) KindredMod.LOGGER.error("Native player save could not be written", failure); });
            return;
        }
        try {
            Files.createDirectories(directory);
            NbtCompound nbt = player.writeNbt(new NbtCompound());
            try (OutputStream output = Files.newOutputStream(temp, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                NbtIo.writeCompressed(nbt, output);
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException failure) {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) { }
            throw new IllegalStateException("Native player save could not be written", failure);
        }
    }

    void verifySave(NbtCompound saved, UUID expectedReceipt) {
        requireThread();
        validateSave(saved);
        if (!saved.containsUuid("KindredNativeSaveReceipt")
                || !saved.getUuid("KindredNativeSaveReceipt").equals(expectedReceipt)) {
            throw new IllegalStateException("Native save receipt mismatch; reconciliation required");
        }
    }

    /** Caller must distinguish an explicit new creation from a required native-save restoration. */
    void connect(Optional<NbtCompound> saved, boolean existingBody) {
        requireThread();
        if (connected || player.isRemoved() || player.server.getPlayerManager().getPlayer(player.getUuid()) != null) {
            throw new IllegalStateException("Native player is already registered");
        }
        if (arbiter == null) throw new IllegalStateException("Bind body authority before registration");
        if (existingBody && saved.isEmpty()) throw new IllegalStateException("Native save is missing; reconciliation required");
        if (!existingBody && saved.isPresent()) throw new IllegalStateException("New creation conflicts with an existing native save");
        saved.ifPresent(this::validateSave);
        player.preparedState = saved.map(NbtCompound::copy);
        connection = new NativeConnection();
        connection.who = identity.displayName();
        connection.tap = this::heardPacket; // E-71f: what it hears, into its earshot; nothing acts on it yet.
        try {
            player.server.getPlayerManager().onPlayerConnect(connection, player,
                    ConnectedClientData.createDefault(player.getGameProfile(), false));
            connected = player.server.getPlayerManager().getPlayer(player.getUuid()) == player;
            if (!connected) throw new IllegalStateException("Native player registration did not complete");
            if (!preparedLoadCalled) throw new IllegalStateException("Prepared native state hook did not run");
            player.changeGameMode(GameMode.SURVIVAL);
            player.onTeleportationDone();
            if (saved.map(tag -> tag.getBoolean("KindredNativeStopped")).orElse(false)
                    && !arbiter.snapshot().stopLatched()) arbiter.stop(dev.kindred.core.Actor.console());
            saveReceipt = saved.filter(tag -> tag.containsUuid("KindredNativeSaveReceipt"))
                    .map(tag -> tag.getUuid("KindredNativeSaveReceipt")).orElse(null);
            haltControls();
        } catch (RuntimeException failure) {
            // Only our validated physical state may have reached registration; save/remove it once.
            if (player.server.getPlayerManager().getPlayer(player.getUuid()) == player) {
                removeOwn("its registration failed");
            } else if (player.getServerWorld().getEntity(player.getUuid()) == player) {
                player.getServerWorld().removePlayer(player, net.minecraft.entity.Entity.RemovalReason.DISCARDED);
            }
            connected = false;
            connection.open = false;
            throw failure;
        }
    }

    void disconnect() {
        disconnect("not said");
    }

    /** As {@link #disconnect()}, saying why for the line its own removal logs (E-70a3): its runtime stopping, or a detach. */
    void disconnect(String why) {
        requireThread();
        earshot.clear(); // E-71f: nothing heard before it left is read after.
        if (arbiter != null && controls != null) arbiter.cancel(controls);
        haltControls();
        controls = null;
        if (connected && player.server.getPlayerManager().getPlayer(player.getUuid()) == player) {
            writeNativePlayerFile();
            removeOwn(why); // Physical state is already in the native player file.
        }
        connected = false;
        if (connection != null) connection.open = false;
    }

    boolean connected() {
        requireThread();
        return connected && player.server.getPlayerManager().getPlayer(player.getUuid()) == player;
    }

    boolean isPortalTravelAuthorized() {
        requireThread();
        return portalTravelAuthorized;
    }

    void setPortalTravelAuthorized(boolean authorized) {
        requireThread();
        this.portalTravelAuthorized = authorized;
    }

    private void validateSave(NbtCompound saved) {
        float health = saved.getFloat("Health");
        if (!Float.isFinite(health) || health <= 0) {
            throw new IllegalStateException("Dead or invalid native body requires qualified death recovery");
        }
        if (!saved.containsUuid("KindredNativeIdentity") || !saved.getUuid("KindredNativeIdentity").equals(identity.id())
                || !saved.containsUuid("UUID") || !saved.getUuid("UUID").equals(identity.entityId())) {
            throw new IllegalArgumentException("Native save identity mismatch; reconciliation required");
        }
        if (saved.getInt("DataVersion") != SharedConstants.getGameVersion().getSaveVersion().getId()) {
            throw new IllegalArgumentException("Native save data version is not the pinned version; explicit migration required");
        }
        if (!saved.getString("Dimension").equals(identity.dimension())) {
            throw new IllegalArgumentException("Native save dimension differs from metadata; reconcile before loading");
        }
        if (!saved.containsUuid("KindredWorldIdentity") || !saved.getUuid("KindredWorldIdentity").equals(identity.worldId())) {
            throw new IllegalArgumentException("Native save belongs to another world identity");
        }
        var position = saved.getList("Pos", net.minecraft.nbt.NbtElement.DOUBLE_TYPE);
        if (position.size() != 3) throw new IllegalArgumentException("Native save has no valid position");
        Vec3d pos = new Vec3d(position.getDouble(0), position.getDouble(1), position.getDouble(2));
        BlockPos block = BlockPos.ofFloored(pos);
        if (!Double.isFinite(pos.x) || !Double.isFinite(pos.y) || !Double.isFinite(pos.z)
                || !player.getServerWorld().isChunkLoaded(block) || !player.getServerWorld().isInBuildLimit(block)
                || !player.getServerWorld().getWorldBorder().contains(block)) {
            throw new IllegalStateException("Native saved area must be loaded and inside world bounds before reconnecting");
        }
    }

    /** Exactly one shared arbiter may be bound, before any lease is acquired. */
    void bind(ActionArbiter authority) {
        requireThread();
        if (arbiter != null) throw new IllegalStateException("Native body already has authority");
        Companion saved = Objects.requireNonNull(authority).snapshot();
        if (!saved.id().equals(identity.id()) || !saved.worldId().equals(identity.worldId())
                || !Objects.equals(saved.entityId(), player.getUuid())) {
            throw new IllegalArgumentException("Authority belongs to another identity/body");
        }
        arbiter = authority;
    }

    @Override public void start(ActionLease lease) {
        requireThread();
        if (arbiter == null || !arbiter.isCurrent(lease) || !lease.companionId().equals(identity.id())) {
            throw new IllegalStateException("Native controls require current shared authority");
        }
        haltControls(true);
        controls = lease;
    }

    @Override public void cancel(ActionLease lease) {
        requireThread();
        if (!Objects.equals(controls, lease)) return;
        haltControls(true);
        controls = null;
    }

    @Override public boolean isSettled(ActionLease lease) {
        requireThread();
        return forward == 0 && sideways == 0 && !jump && !sprint && !sneak
                && miningTarget == null && !player.isUsingItem();
    }

    boolean move(ActionLease lease, float forward, float sideways, boolean jump, boolean sprint, float yaw) {
        requireThread();
        if (!Float.isFinite(forward) || !Float.isFinite(sideways) || !Float.isFinite(yaw)
                || Math.abs(forward) > 1 || Math.abs(sideways) > 1) throw new IllegalArgumentException("Invalid movement input");
        return execute(lease, Intent.MOVE, null, () -> {
            this.forward = forward;
            this.sideways = sideways;
            this.jump = jump;
            this.sprint = sprint;
            if (this.sneak) player.setSneaking(false);
            this.sneak = false;
            diving = false;
            crouchSteered = false;
            player.setYaw(yaw);
            player.setHeadYaw(yaw);
        });
    }

    /**
     * Held over the middle of {@code cell} against a current (F-25c4eo), its look left as it is: the walk keys as far as it is
     * off it. Water pushes a body some seven tenths as hard as it swims, so it comes to rest about a tenth of a block off.
     */
    boolean holdOver(ActionLease lease, BlockPos cell, boolean jump) {
        double dx = cell.getX() + 0.5 - player.getX(), dz = cell.getZ() + 0.5 - player.getZ(), off = Math.hypot(dx, dz);
        double pace = off < 1e-3 ? 0 : Math.min(1, off / HOLD_FULL) / off, turn = Math.toRadians(player.getYaw());
        double ahead = -dx * Math.sin(turn) + dz * Math.cos(turn), aside = dx * Math.cos(turn) + dz * Math.sin(turn);
        return move(lease, (float) Math.clamp(ahead * pace, -1, 1), (float) Math.clamp(aside * pace, -1, 1), jump, false, player.getYaw());
    }

    /** How far off the middle of its cell it swims back with its whole strength. */
    private static final double HOLD_FULL = 0.15;

    /**
     * Walking with the sneak as an input of its own (E-71a), as a player bridging holds or lets go of the sneak key while
     * it walks: {@code forward} along {@code yaw} (backward when negative), the look at {@code pitch}, and the sneak held
     * while {@code sneak}. Held, vanilla keeps the player from walking off the edge of the block it stands on and the walk
     * slows to three tenths, as a client's does; never sprinting.
     */
    boolean crouchWalk(ActionLease lease, float forward, boolean sneak, float yaw, float pitch) {
        requireThread();
        if (!Float.isFinite(forward) || !Float.isFinite(yaw) || !Float.isFinite(pitch) || Math.abs(forward) > 1 || Math.abs(pitch) > 90) {
            throw new IllegalArgumentException("Invalid movement input");
        }
        return execute(lease, Intent.MOVE, null, () -> {
            this.forward = forward;
            this.sideways = 0;
            this.jump = false;
            this.sprint = false;
            this.sneak = sneak;
            diving = false;
            crouchSteered = true;
            player.setSneaking(sneak);
            player.setYaw(yaw);
            player.setHeadYaw(yaw);
            player.setPitch(pitch);
        });
    }

    /**
     * As {@link #move} for walking, turning as a player turns rather than snapping: the yaw closes half the remaining
     * angle each tick (at least six degrees, at most 45), the pitch eases toward where the player looks along its way,
     * and the head turns with the body, so a route's corners are rounded and the view never jerks.
     */
    boolean walk(ActionLease lease, float forward, float sideways, boolean jump, boolean sprint, float yaw, float pitch) {
        requireThread();
        if (!Float.isFinite(forward) || !Float.isFinite(sideways) || !Float.isFinite(yaw) || !Float.isFinite(pitch)
                || Math.abs(forward) > 1 || Math.abs(sideways) > 1) throw new IllegalArgumentException("Invalid movement input");
        return execute(lease, Intent.MOVE, null, () -> {
            this.forward = forward;
            this.sideways = sideways;
            this.jump = jump;
            this.sprint = sprint;
            if (this.sneak) player.setSneaking(false);
            this.sneak = false;
            diving = false;
            crouchSteered = false;
            float turn = net.minecraft.util.math.MathHelper.wrapDegrees(yaw - player.getYaw());
            float step = Math.min(Math.abs(turn), Math.min(45f, Math.max(6f, Math.abs(turn) * 0.5f)));
            player.setYaw(player.getYaw() + Math.signum(turn) * step);
            float tilt = pitch - player.getPitch();
            player.setPitch(player.getPitch() + Math.clamp(tilt * 0.35f, -10f, 10f));
            player.setHeadYaw(player.getYaw());
        });
    }

    /**
     * As {@link #walk}, swimming down (F-25c4eo): the sneak key held in water. Vanilla's client pushes a sneaking player
     * down a little each tick it is in water ({@code knockDownwards}); this body has no client, so {@link #beforeTick}
     * gives that push. Out of the water it is a crouched walk and no more.
     */
    boolean dive(ActionLease lease, float forward, float yaw, float pitch) {
        if (!walk(lease, forward, 0, false, false, yaw, pitch)) return false;
        sneak = true;
        diving = true;
        return true;
    }

    /** Blocks it has swum under water since its last air (F-25c4eo): 0 with its head out, or where that is not known. */
    private int swumUnder;
    int swumUnder() { return swumUnder; }
    /** When its head was last under, and how long it has been out since (F-25c4eo7): a bob over the top is not out. */
    private int underAt = Integer.MIN_VALUE / 2;
    int headOutFor() { return player.age - underAt; }
    /** Where a way refused at its start went under first (F-25c4eo7). */
    private BlockPos refusedInto;
    void refusedInto(BlockPos cell) { refusedInto = cell; }
    BlockPos refusedInto() { return refusedInto; }
    void swumUnder(int blocks) {
        swumUnder = blocks;
        if (blocks == 0) turning = false;
        toldAt = player.age;
        if (player.isSubmergedInWater()) underAt = player.age;
        if (!player.isSubmergedInWater()) {
            under = Under.NOT_ASKED;
            goesOnSaid = false;
        }
    }

    /** Its head under and its breath too short for its way (F-25c4fw): not asked yet, asked for the air it knows, or told that it knows none. */
    private enum Under { NOT_ASKED, ASKED, NONE_KNOWN }
    private Under under = Under.NOT_ASKED;
    private int toldAt = Integer.MIN_VALUE / 2;

    /** Whether something keeps what it knows of air, a goal or a build, and answers when asked. */
    boolean airKept() { return player.age - toldAt <= 2; }
    void askForAir() { if (under == Under.NOT_ASKED) under = Under.ASKED; }
    boolean asksForAir() { return under == Under.ASKED; }
    /** It knows of none: its own way then, however long, until its head is out. */
    void noAirKnown() { under = Under.NONE_KNOWN; }
    boolean goesOnUnder() { return under == Under.NONE_KNOWN; }

    /** The server's tick at which its walk last had it in a jump it had reckoned, over lava or a deep drop (F-25c6n9, F-25c6n12). */
    private long reckonedJumpAt = Long.MIN_VALUE / 2;

    void inReckonedJump() { reckonedJumpAt = entity().getServer().getTicks(); }

    /** Whether it is in the air in such a jump (F-25c6n32): cut short there, it comes down in what the jump was over. */
    boolean midReckonedJump() {
        return !entity().isOnGround() && !entity().isInLava() && !entity().isTouchingWater() && entity().getServer().getTicks() - reckonedJumpAt <= 1;
    }

    /** Once a time under, whichever walk says it. */
    private boolean goesOnSaid;
    boolean goesOnSaid() { return goesOnSaid; }
    void sayGoesOn() { goesOnSaid = true; }

    /** The air a way under water led to that it turned back from unseen, and where it turned (F-25c4eo); null for none. */
    private BlockPos tooLongTo, turnedAt;
    private net.minecraft.registry.RegistryKey<net.minecraft.world.World> turnedIn;
    void turnedBack(BlockPos air, BlockPos at) {
        tooLongTo = air;
        turnedAt = at;
        turnedIn = player.getWorld().getRegistryKey();
        turning = true;
        sawEnd = null;
    }

    /** On its way back to its last air, turned round under water, until its head is out. */
    private boolean turning;
    boolean turning() { return turning; }

    /** Whether {@code air} is the end of the way under water it turned back from, until it has stood on dry ground {@value #ELSEWHERE} blocks from there. */
    boolean tooLongUnder(BlockPos air) {
        forgetFarWay();
        if (tooLongTo != null && player.isOnGround() && !player.isTouchingWater() && !player.getBlockPos().isWithinDistance(turnedAt, ELSEWHERE)) tooLongTo = null;
        return tooLongTo != null && air.isWithinDistance(tooLongTo, 3);
    }
    private static final int ELSEWHERE = 16;

    /** The air at the end of that way now in its sight, from wherever it is: no longer too long for it. */
    BlockPos tooLongTo() {
        forgetFarWay();
        return tooLongTo;
    }

    /**
     * That way is forgotten in another world, or further than {@value #FAR_WAY} blocks from its air: a death has begun it again
     * somewhere else (F-25c4eo1). Looked toward from there, with nothing in between, the sight line loaded or made every
     * chunk on its way in one tick.
     */
    private void forgetFarWay() {
        if (tooLongTo == null) return;
        boolean elsewhere = !player.getWorld().getRegistryKey().equals(turnedIn);
        if (!elsewhere && player.getBlockPos().isWithinDistance(tooLongTo, FAR_WAY)) return;
        KindredMod.LOGGER.info("F-25c4eo1: {} forgets the way under water it turned back from to {}: {}", player.getName().getString(), tooLongTo.toShortString(),
                elsewhere ? "another world" : Math.round(Math.sqrt(player.getBlockPos().getSquaredDistance(tooLongTo))) + " blocks off");
        tooLongTo = null;
    }
    private static final int FAR_WAY = 128;
    void seesItsEnd() {
        sawEnd = tooLongTo;
        tooLongTo = null;
    }

    /**
     * That air, once seen, stays seen: turned round, 505 Sol saw it as it rose, dived by the same way again, and turned round at the same
     * place for want of having seen it, over and over (staged on its own ground).
     */
    private BlockPos sawEnd;
    boolean sawItsEnd(BlockPos air) { return air.equals(sawEnd); }

    /** How many degrees the yaw still has to turn to face {@code yaw}. */
    float turnLeft(float yaw) {
        return Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(yaw - player.getYaw()));
    }

    boolean selectHotbar(ActionLease lease, int slot) {
        requireThread();
        if (slot < 0 || slot >= 9) throw new IllegalArgumentException("Hotbar slot must be 0..8");
        return execute(lease, Intent.SELECT_SLOT, null, () -> {
            player.clearActiveItem();
            player.getInventory().selectedSlot = slot;
        });
    }

    boolean eat(ActionLease lease) {
        requireThread();
        var stack = player.getMainHandStack();
        var food = stack.get(DataComponentTypes.FOOD);
        if (food == null || !player.canConsume(food.canAlwaysEat())) return false;
        return execute(lease, Intent.EAT, null, () ->
                player.interactionManager.interactItem(player, player.getWorld(), stack, Hand.MAIN_HAND));
    }

    Optional<net.minecraft.entity.EquipmentSlot> equipmentDestination(int inventorySlot) {
        requireThread();
        if (inventorySlot < 0 || inventorySlot >= 36 || player.currentScreenHandler != player.playerScreenHandler
                || !player.playerScreenHandler.getCursorStack().isEmpty()) return Optional.empty();
        var stack = player.getInventory().getStack(inventorySlot);
        if (stack.getCount() != 1 || (!(stack.getItem() instanceof net.minecraft.item.ArmorItem)
                && !stack.isOf(net.minecraft.item.Items.SHIELD))) return Optional.empty();
        var target = player.getPreferredEquipmentSlot(stack);
        if (target == net.minecraft.entity.EquipmentSlot.MAINHAND || !player.canUseSlot(target)
                || !player.getEquippedStack(target).isEmpty()) return Optional.empty();
        int targetIndex = target == net.minecraft.entity.EquipmentSlot.OFFHAND ? 40 : 36 + target.getEntitySlotId();
        var from = player.playerScreenHandler.getSlotIndex(player.getInventory(), inventorySlot);
        var to = player.playerScreenHandler.getSlotIndex(player.getInventory(), targetIndex);
        if (from.isEmpty() || to.isEmpty() || !player.playerScreenHandler.getSlot(from.getAsInt()).canTakeItems(player)
                || !player.playerScreenHandler.getSlot(to.getAsInt()).canInsert(stack)) return Optional.empty();
        return Optional.of(target);
    }

    /**
     * The worn armour slot a piece in hotbar slot {@code hotbarSlot} would be swapped into, as a player swaps one with
     * the number key over the armour slot: an armour piece whose slot is already filled with one it may take off.
     */
    Optional<net.minecraft.entity.EquipmentSlot> wearDestination(int hotbarSlot) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || player.currentScreenHandler != player.playerScreenHandler
                || !player.playerScreenHandler.getCursorStack().isEmpty()) return Optional.empty();
        var stack = player.getInventory().getStack(hotbarSlot);
        if (stack.getCount() != 1 || !(stack.getItem() instanceof net.minecraft.item.ArmorItem)) return Optional.empty();
        var target = player.getPreferredEquipmentSlot(stack);
        if (target.getType() != net.minecraft.entity.EquipmentSlot.Type.HUMANOID_ARMOR || player.getEquippedStack(target).isEmpty()) return Optional.empty();
        var to = player.playerScreenHandler.getSlotIndex(player.getInventory(), 36 + target.getEntitySlotId());
        if (to.isEmpty() || !player.playerScreenHandler.getSlot(to.getAsInt()).canTakeItems(player)
                || !player.playerScreenHandler.getSlot(to.getAsInt()).canInsert(stack)) return Optional.empty();
        return Optional.of(target);
    }

    /** Swaps the piece in {@code hotbarSlot} with the one worn in its slot, with vanilla's own number-key swap. */
    boolean wearOwned(ActionLease lease, int hotbarSlot) {
        requireThread();
        var target = wearDestination(hotbarSlot);
        if (target.isEmpty()) return false;
        return execute(lease, Intent.EQUIP, null, () -> {
            int screenSlot = player.playerScreenHandler.getSlotIndex(player.getInventory(), 36 + target.get().getEntitySlotId()).orElseThrow();
            player.playerScreenHandler.onSlotClick(screenSlot, hotbarSlot, net.minecraft.screen.slot.SlotActionType.SWAP, player);
        });
    }

    boolean equipOwned(ActionLease lease, int inventorySlot) {
        requireThread();
        if (equipmentDestination(inventorySlot).isEmpty()) return false;
        return execute(lease, Intent.EQUIP, null, () -> {
            // Normal screen-handler transfer rules; never manufacture an equipped stack.
            int screenSlot = player.playerScreenHandler.getSlotIndex(player.getInventory(), inventorySlot).orElseThrow();
            player.playerScreenHandler.onSlotClick(screenSlot, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, player);
        });
    }

    boolean swapSlots(ActionLease lease, int fromSlot, int toSlot) {
        requireThread();
        if (fromSlot < 0 || fromSlot >= 36 || toSlot < 0 || toSlot >= 36 || fromSlot == toSlot) return false;
        if (player.currentScreenHandler != player.playerScreenHandler
                || !player.playerScreenHandler.getCursorStack().isEmpty()) return false;
        var from = player.getInventory().getStack(fromSlot);
        var to = player.getInventory().getStack(toSlot);
        if (from.isEmpty() && to.isEmpty()) return false;
        return execute(lease, Intent.SWAP, null, () -> {
            var temp = player.getInventory().getStack(toSlot);
            player.getInventory().setStack(toSlot, player.getInventory().getStack(fromSlot));
            player.getInventory().setStack(fromSlot, temp);
            player.getInventory().markDirty();
        });
    }

    /**
     * The pitch it looks at an enderman with (F-25c6i11): at its body, or lower still where that is near the line to its
     * eyes, as over it in a jump. An enderman after a player that looks it in the eye from within four blocks blinks away at
     * random, up to 32 each way (vanilla's {@code EndermanEntity.TeleportTowardsPlayerGoal}): a blow aimed at its eyes lost it.
     */
    static float belowItsEyes(Vec3d from, net.minecraft.entity.mob.EndermanEntity mob) {
        double across = Math.hypot(mob.getX() - from.x, mob.getZ() - from.z);
        double body = -Math.toDegrees(Math.atan2(mob.getY() + mob.getHeight() * 0.4 - from.y, across));
        double eyes = -Math.toDegrees(Math.atan2(mob.getEyeY() - from.y, across));
        return (float) Math.min(90, Math.max(body, eyes + EYES_CLEAR));
    }

    /** Degrees kept between its look and an enderman's eyes: vanilla's own cone is 13 at one block and 6 at four. */
    static final double EYES_CLEAR = 25;

    /**
     * The nearest point of an enderman's body the player can strike from under a low roof (F-25c6i17a): within the three blocks
     * of a client's reach, no higher than its own eyes, and with nothing solid on the line to it. Null with none. Eyes to eyes
     * there is a roof between them, and every other strike asks for that sight; its legs are in plain view.
     */
    static Vec3d seenPart(ServerPlayerEntity player, net.minecraft.entity.mob.EndermanEntity target) {
        Vec3d eye = player.getEyePos(), best = null;
        var box = target.getBoundingBox().contract(0.05);
        double[] xs = {box.minX, (box.minX + box.maxX) / 2, box.maxX}, zs = {box.minZ, (box.minZ + box.maxZ) / 2, box.maxZ};
        for (double y = box.minY; y <= Math.min(box.maxY, eye.y); y += 0.25) for (double x : xs) for (double z : zs) {
            Vec3d at = new Vec3d(x, y, z);
            double off = eye.squaredDistanceTo(at);
            if (off > 3 * 3 || best != null && off >= eye.squaredDistanceTo(best)) continue;
            var line = player.getServerWorld().raycast(new net.minecraft.world.RaycastContext(eye, at, net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            if (line.getType() == net.minecraft.util.hit.HitResult.Type.MISS) best = at;
        }
        return best;
    }

    /** Strikes {@code target} at the part of it in view, looking there (F-25c6i17a): only from under its low roof, and only an enderman. */
    boolean strikeSeenPart(ActionLease lease, net.minecraft.entity.mob.EndermanEntity target, int slot) {
        requireThread();
        if (!target.isAlive() || target.isRemoved() || !mayStrike(target) || !player.canInteractWithEntity(target, 0)) return false;
        Vec3d part = seenPart(player, target);
        if (part == null) return false;
        return execute(lease, Intent.ATTACK, null, () -> {
            if (slot >= 0 && slot < 9 && player.getInventory().selectedSlot != slot) {
                player.clearActiveItem();
                player.getInventory().selectedSlot = slot;
            }
            face(part);
            float charge = player.getAttackCooldownProgress(0.5f);
            ItemStack held = player.getMainHandStack().copy();
            player.attack(target);
            player.swingHand(Hand.MAIN_HAND);
            recordHit(target, held, charge, false);
        });
    }

    /** Tilts the look, the way it faces kept, as a player does while it moves (F-25c6i11). */
    boolean tilt(ActionLease lease, float pitch) {
        requireThread();
        if (!Float.isFinite(pitch) || Math.abs(pitch) > 90) throw new IllegalArgumentException("Invalid look");
        return execute(lease, Intent.MOVE, null, () -> player.setPitch(pitch));
    }

    boolean attack(ActionLease lease, UUID targetId, int slot) {
        return attack(lease, targetId, slot, false);
    }

    /** As {@link #attack(ActionLease, UUID, int)}; {@code belowEyes}, an enderman struck with the look kept off its eyes (F-25c6i11). */
    boolean attack(ActionLease lease, UUID targetId, int slot, boolean belowEyes) {
        requireThread();
        if (targetId == null) return false;
        var entity = player.getServerWorld().getEntity(targetId);
        if (!(entity instanceof LivingEntity target) || !target.isAlive() || target.isRemoved()) return false;
        // Another player only inside a running match both joined (M-00a, D7).
        if (!mayStrike(target)) return false;
        // A client's reach (E-41a): three blocks from the eyes to the target's hitbox, as the Dragon strike has it.
        if (!player.canInteractWithEntity(target, 0)) return false;
        if (!player.canSee(target)) return false;
        return execute(lease, Intent.ATTACK, null, () -> {
            if (slot >= 0 && slot < 9 && player.getInventory().selectedSlot != slot) {
                player.clearActiveItem();
                player.getInventory().selectedSlot = slot;
            }
            Vec3d diff = target.getEyePos().subtract(player.getEyePos());
            double diffXZ = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
            float yaw = (float) Math.toDegrees(Math.atan2(-diff.x, diff.z));
            float pitch = belowEyes && target instanceof net.minecraft.entity.mob.EndermanEntity enderman ? belowItsEyes(player.getEyePos(), enderman)
                    : (float) Math.toDegrees(-Math.atan2(diff.y, diffXZ));
            player.setYaw(yaw);
            player.setPitch(pitch);
            float charge = player.getAttackCooldownProgress(0.5f);
            boolean critical = dev.kindred.core.tactics.CombatRuleset.critical(new dev.kindred.core.tactics.CombatRuleset.Swing(charge,
                    player.fallDistance, player.isOnGround(), player.isClimbing(), player.isTouchingWater(),
                    player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS), player.hasVehicle(), player.isSprinting()));
            ItemStack held = player.getMainHandStack().copy();
            player.attack(target);
            player.swingHand(Hand.MAIN_HAND);
            recordHit(target, held, charge, critical);
        });
    }

    /**
     * Strikes a part of the Ender Dragon within reach (E-39d), as a player's click lands on the part it looks at: the
     * head takes the full blow, the rest a quarter. The parts are not entities the world can be asked for by id.
     */
    boolean strikeDragon(ActionLease lease, net.minecraft.entity.boss.dragon.EnderDragonPart part, int slot) {
        requireThread();
        if (part == null || part.owner == null || !part.owner.isAlive() || part.owner.getWorld() != player.getWorld()) return false;
        Vec3d at = part.getBoundingBox().getCenter();
        // Reach as the server allows a player's click on an entity: to its box, within the interaction range.
        if (!player.canInteractWithEntity(part, 0)) return false;
        return execute(lease, Intent.ATTACK, null, () -> {
            if (slot >= 0 && slot < 9 && player.getInventory().selectedSlot != slot) {
                player.clearActiveItem();
                player.getInventory().selectedSlot = slot;
            }
            face(at);
            player.attack(part);
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    /**
     * Home from the End's exit portal (E-39d), as a client's request after the credits brings a player back: vanilla takes
     * the player out of every world and waits for that request, and a native body has no client to send it. The same
     * player, with all it carries, at its spawn point in the Overworld; nothing is restored or recreated here.
     */
    boolean returnFromCredits() {
        requireThread();
        if (!connected() || !player.notInAnyWorld) return false;
        if (controls != null && arbiter != null) arbiter.cancel(controls);
        haltControls();
        controls = null;
        NativePlayer gone = player;
        var handler = gone.networkHandler;
        gone.notInAnyWorld = false;
        ServerPlayerEntity fresh;
        respawning = true;
        try {
            fresh = gone.server.getPlayerManager().respawnPlayer(gone, true, net.minecraft.entity.Entity.RemovalReason.CHANGED_DIMENSION);
        } finally {
            respawning = false;
        }
        if (!(fresh instanceof NativePlayer next)) throw new IllegalStateException("The return home did not produce the native body");
        handler.player = next;
        player = next;
        next.setCustomName(Text.literal(identity.displayName()));
        next.setCustomNameVisible(true);
        net.minecraft.advancement.criterion.Criteria.CHANGED_DIMENSION.trigger(next, net.minecraft.world.World.END, net.minecraft.world.World.OVERWORLD);
        haltControls();
        return true;
    }

    /** Out of every world after the exit portal's credits, waiting for the request home. */
    boolean awayAfterCredits() {
        requireThread();
        return connected() && player.notInAnyWorld;
    }

    boolean block(ActionLease lease, boolean active) {
        requireThread();
        if (!active) {
            return execute(lease, Intent.BLOCK, null, player::clearActiveItem);
        }
        Hand hand = null;
        if (player.getOffHandStack().isOf(net.minecraft.item.Items.SHIELD)) {
            hand = Hand.OFF_HAND;
        } else if (player.getMainHandStack().isOf(net.minecraft.item.Items.SHIELD)) {
            hand = Hand.MAIN_HAND;
        }
        if (hand == null) return false;
        // A shield an axe has put out of use cannot be raised, as vanilla refuses a player any item cooling down (E-41a).
        if (player.getItemCooldownManager().isCoolingDown(player.getStackInHand(hand).getItem())) return false;
        final Hand blockHand = hand;
        return execute(lease, Intent.BLOCK, null, () -> player.setCurrentHand(blockHand));
    }

    record CraftPlan(RecipeEntry<CraftingRecipe> recipe, int[] sourceSlots, ItemStack expectedResult,
                     boolean requiresWorkstation, BlockPos workstationPos) {
        int sourceSlotForGrid(int gridSlot) { return sourceSlots[gridSlot]; }
        int gridSize() { return requiresWorkstation ? 9 : 4; }
    }

    /** The vanilla crafting recipe of {@code recipeName}, by its id or its result's, that fits a 2x2 or a 3x3 grid. */
    private Optional<RecipeEntry<CraftingRecipe>> craftingRecipe(String recipeName) {
        var server = player.getServerWorld().getServer();
        var recipeManager = server.getRecipeManager();
        var registryManager = player.getServerWorld().getRegistryManager();

        Identifier id = recipeName.contains(":") ? Identifier.tryParse(recipeName) : Identifier.ofVanilla(recipeName);
        Optional<RecipeEntry<CraftingRecipe>> matchedEntry = Optional.empty();
        if (id != null) {
            var direct = recipeManager.get(id);
            if (direct.isPresent() && direct.get().value() instanceof CraftingRecipe cr && (cr.fits(2, 2) || cr.fits(3, 3))) {
                matchedEntry = Optional.of(new RecipeEntry<>(direct.get().id(), cr)); // The same entry, typed: no unchecked cast.
            }
        }
        if (matchedEntry.isEmpty()) {
            for (var entry : recipeManager.listAllOfType(RecipeType.CRAFTING)) {
                if (!entry.value().fits(2, 2) && !entry.value().fits(3, 3)) continue;
                var resultStack = entry.value().getResult(registryManager);
                var resultId = net.minecraft.registry.Registries.ITEM.getId(resultStack.getItem());
                if (resultId.getPath().equals(recipeName) || entry.id().getPath().equals(recipeName)) {
                    matchedEntry = Optional.of(entry);
                    break;
                }
            }
        }
        return matchedEntry;
    }

    /**
     * Whether what it holds makes {@code recipeName} at a crafting table, or would once its logs were planks (F-25c7a): the
     * recipe's slots and its inventory as item ids, for {@link Makings}. No table is looked for: this is asked before one
     * is set down. A recipe it does not know is {@link Makings.Choice#NONE}.
     */
    Makings.Choice makings(String recipeName) {
        requireThread();
        if (recipeName == null || recipeName.isBlank()) return Makings.Choice.NONE;
        var entry = craftingRecipe(recipeName);
        if (entry.isEmpty()) return Makings.Choice.NONE;
        var slots = new java.util.ArrayList<java.util.Set<String>>();
        for (Ingredient ingredient : entry.get().value().getIngredients()) {
            var ids = new java.util.HashSet<String>();
            for (ItemStack stack : ingredient.getMatchingStacks()) ids.add(net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).toString());
            slots.add(ids);
        }
        var held = new java.util.HashMap<String, Integer>();
        var planksOf = new java.util.HashMap<String, String>();
        var inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            var id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem());
            held.merge(id.toString(), stack.getCount(), Integer::sum);
            // The planks a log makes, by its name, as the 2x2 craft makes them (PortalRunCampaign.planksRecipe).
            if (!stack.isIn(net.minecraft.registry.tag.ItemTags.LOGS)) continue;
            String path = id.getPath().replace("stripped_", "");
            for (String suffix : java.util.List.of("_log", "_wood", "_stem", "_hyphae")) {
                if (!path.endsWith(suffix)) continue;
                var planks = Identifier.of(id.getNamespace(), path.substring(0, path.length() - suffix.length()) + "_planks");
                if (net.minecraft.registry.Registries.ITEM.containsId(planks)) planksOf.put(id.toString(), planks.toString());
            }
        }
        return Makings.of(slots, held, planksOf);
    }

    Optional<CraftPlan> planCraft2x2(String recipeName) {
        return planCraft(recipeName).filter(p -> !p.requiresWorkstation());
    }

    Optional<CraftPlan> planCraft(String recipeName) {
        return planCraft(recipeName, null);
    }

    Optional<CraftPlan> planCraft(String recipeName, BlockPos knownWorkstation) {
        return checkCraft(recipeName, knownWorkstation).plan();
    }

    /** A craft's plan, or why there is none: in the player's own words for the console (F-25c4dn). */
    record CraftCheck(Optional<CraftPlan> plan, String why) {
        static CraftCheck no(String why) { return new CraftCheck(Optional.empty(), why); }
    }

    /**
     * As {@link #planCraft(String, BlockPos)}, with why a craft cannot be planned (F-25c4dn). Its refusals were all logged as
     * "not the makings"; in E-40 iteration 27, 20 of 23 such lines on the four bodies of the crafting-table loop came with
     * the pack full, no room for the result.
     */
    CraftCheck checkCraft(String recipeName, BlockPos knownWorkstation) {
        requireThread();
        if (recipeName == null || recipeName.isBlank()) return CraftCheck.no("no recipe");
        if (player.currentScreenHandler != player.playerScreenHandler) return CraftCheck.no("a screen open");
        if (!player.playerScreenHandler.getCursorStack().isEmpty() || !player.playerScreenHandler.getCraftingInput().isEmpty()) {
            return CraftCheck.no("the crafting grid or cursor not empty");
        }
        var registryManager = player.getServerWorld().getRegistryManager();
        Optional<RecipeEntry<CraftingRecipe>> matchedEntry = craftingRecipe(recipeName);
        if (matchedEntry.isEmpty()) return CraftCheck.no("no such recipe");

        var recipeEntry = matchedEntry.get();
        var craftingRecipe = recipeEntry.value();

        final boolean requiresWorkstation;
        final BlockPos workstationPos;
        final int gridSize;

        if (craftingRecipe.fits(2, 2)) {
            requiresWorkstation = false;
            workstationPos = null;
            gridSize = 4;
        } else if (craftingRecipe.fits(3, 3)) {
            var world = player.getServerWorld();
            Optional<BlockPos> resolvedTable = Optional.empty();
            if (knownWorkstation != null && world.isChunkLoaded(knownWorkstation)
                    && world.getBlockState(knownWorkstation).isOf(Blocks.CRAFTING_TABLE)
                    && player.getEyePos().squaredDistanceTo(
                            knownWorkstation.getX() + 0.5, knownWorkstation.getY() + 0.5, knownWorkstation.getZ() + 0.5) <= 20.25) {
                resolvedTable = Optional.of(knownWorkstation);
            }
            if (resolvedTable.isEmpty()) {
                resolvedTable = findNearbyBlock(Blocks.CRAFTING_TABLE, 4.5);
            }
            if (resolvedTable.isEmpty()) return CraftCheck.no("no crafting table in reach");
            requiresWorkstation = true;
            workstationPos = resolvedTable.get();
            gridSize = 9;
        } else {
            return CraftCheck.no("no grid it fits");
        }

        Ingredient[] gridIngredients = new Ingredient[gridSize];
        for (int i = 0; i < gridSize; i++) gridIngredients[i] = Ingredient.EMPTY;

        if (craftingRecipe instanceof ShapedRecipe shaped) {
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            int gridWidth = requiresWorkstation ? 3 : 2;
            var ingredients = shaped.getIngredients();
            for (int r = 0; r < height; r++) {
                for (int c = 0; c < width; c++) {
                    gridIngredients[r * gridWidth + c] = ingredients.get(r * width + c);
                }
            }
        } else {
            var ingredients = craftingRecipe.getIngredients();
            if (ingredients.size() > gridSize) return CraftCheck.no("no grid it fits");
            for (int i = 0; i < ingredients.size(); i++) {
                gridIngredients[i] = ingredients.get(i);
            }
        }

        var inv = player.getInventory();
        int[] reservedCount = new int[36];
        int[] sourceSlots = new int[gridSize];
        for (int i = 0; i < gridSize; i++) sourceSlots[i] = -1;

        for (int gridSlot = 0; gridSlot < gridSize; gridSlot++) {
            Ingredient ing = gridIngredients[gridSlot];
            if (ing.isEmpty()) continue;
            int foundSlot = -1;
            for (int s = 0; s < 36; s++) {
                var stack = inv.getStack(s);
                if (!stack.isEmpty() && stack.getCount() > reservedCount[s] && ing.test(stack)) {
                    foundSlot = s;
                    break;
                }
            }
            if (foundSlot == -1) return CraftCheck.no("not the makings");
            reservedCount[foundSlot]++;
            sourceSlots[gridSlot] = foundSlot;
        }

        var expectedResult = craftingRecipe.getResult(registryManager).copy();
        if (expectedResult.isEmpty()) return CraftCheck.no("no result");

        int spaceAvailable = 0;
        for (int s = 0; s < 36; s++) {
            var stack = inv.getStack(s);
            int effectiveCount = stack.getCount() - reservedCount[s];
            if (effectiveCount <= 0) {
                spaceAvailable += expectedResult.getMaxCount();
            } else if (ItemStack.areItemsAndComponentsEqual(stack, expectedResult)) {
                spaceAvailable += (expectedResult.getMaxCount() - effectiveCount);
            }
        }
        if (spaceAvailable < expectedResult.getCount()) return CraftCheck.no("no room for the result");

        return new CraftCheck(Optional.of(new CraftPlan(recipeEntry, sourceSlots, expectedResult, requiresWorkstation, workstationPos)), "");
    }

    boolean craft2x2(ActionLease lease, CraftPlan plan) {
        return craft(lease, plan);
    }

    boolean craft(ActionLease lease, CraftPlan plan) {
        requireThread();
        if (plan == null) return false;
        if (!plan.requiresWorkstation()) {
            return craft2x2Internal(lease, plan);
        } else {
            return craft3x3Internal(lease, plan);
        }
    }

    private boolean craft2x2Internal(ActionLease lease, CraftPlan plan) {
        return execute(lease, Intent.CRAFT, null, () -> {
            var screen = player.playerScreenHandler;
            var craftingInput = screen.getCraftingInput();
            var inv = player.getInventory();

            if (screen != player.currentScreenHandler || !screen.getCursorStack().isEmpty() || !craftingInput.isEmpty()) {
                return;
            }

            for (int gridSlot = 0; gridSlot < 4; gridSlot++) {
                int sourceSlot = plan.sourceSlotForGrid(gridSlot);
                if (sourceSlot >= 0) {
                    var sourceStack = inv.getStack(sourceSlot);
                    if (sourceStack.isEmpty()) {
                        abortCraft2x2();
                        return;
                    }
                    var single = sourceStack.split(1);
                    craftingInput.setStack(gridSlot, single);
                }
            }
            screen.onContentChanged(craftingInput);

            var resultSlot = screen.getSlot(PlayerScreenHandler.CRAFTING_RESULT_ID);
            var resultStack = resultSlot.getStack();
            if (resultStack.isEmpty() || !ItemStack.areItemsAndComponentsEqual(resultStack, plan.expectedResult())
                    || resultStack.getCount() != plan.expectedResult().getCount()) {
                abortCraft2x2();
                return;
            }

            screen.onSlotClick(PlayerScreenHandler.CRAFTING_RESULT_ID, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, player);

            for (int gridSlot = 0; gridSlot < 4; gridSlot++) {
                var rem = craftingInput.getStack(gridSlot);
                if (!rem.isEmpty()) {
                    craftingInput.setStack(gridSlot, ItemStack.EMPTY);
                    inv.offerOrDrop(rem);
                }
            }
            screen.onContentChanged(craftingInput);
        });
    }

    private boolean craft3x3Internal(ActionLease lease, CraftPlan plan) {
        var world = player.getServerWorld();
        if (plan.workstationPos() == null || !world.isChunkLoaded(plan.workstationPos())
                || !world.getBlockState(plan.workstationPos()).isOf(Blocks.CRAFTING_TABLE)
                || player.getEyePos().squaredDistanceTo(plan.workstationPos().getX() + 0.5,
                        plan.workstationPos().getY() + 0.5, plan.workstationPos().getZ() + 0.5) > 20.25) {
            return false;
        }
        return execute(lease, Intent.CRAFT, plan.workstationPos(), () -> {
            var inv = player.getInventory();
            if (player.currentScreenHandler != player.playerScreenHandler
                    || !player.playerScreenHandler.getCursorStack().isEmpty()
                    || !player.playerScreenHandler.getCraftingInput().isEmpty()) {
                return;
            }
            var state = world.getBlockState(plan.workstationPos());
            var factory = state.createScreenHandlerFactory(world, plan.workstationPos());
            if (factory == null) return;
            player.openHandledScreen(factory);
            if (!(player.currentScreenHandler instanceof CraftingScreenHandler screen)) {
                player.closeHandledScreen();
                return;
            }
            if (!screen.canUse(player)) {
                player.closeHandledScreen();
                return;
            }

            var input = (RecipeInputInventory) screen.getSlot(1).inventory;
            for (int gridSlot = 0; gridSlot < 9; gridSlot++) {
                int sourceSlot = plan.sourceSlotForGrid(gridSlot);
                if (sourceSlot >= 0) {
                    var sourceStack = inv.getStack(sourceSlot);
                    if (sourceStack.isEmpty()) {
                        abortCraft3x3(screen);
                        return;
                    }
                    var single = sourceStack.split(1);
                    input.setStack(gridSlot, single);
                }
            }
            screen.onContentChanged(input);

            var resultSlot = screen.getSlot(CraftingScreenHandler.RESULT_ID);
            var resultStack = resultSlot.getStack();
            if (resultStack.isEmpty() || !ItemStack.areItemsAndComponentsEqual(resultStack, plan.expectedResult())
                    || resultStack.getCount() != plan.expectedResult().getCount()) {
                abortCraft3x3(screen);
                return;
            }

            screen.onSlotClick(CraftingScreenHandler.RESULT_ID, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, player);

            for (int gridSlot = 0; gridSlot < 9; gridSlot++) {
                var rem = input.getStack(gridSlot);
                if (!rem.isEmpty()) {
                    input.setStack(gridSlot, ItemStack.EMPTY);
                    inv.offerOrDrop(rem);
                }
            }
            player.closeHandledScreen();
        });
    }

    private void abortCraft2x2() {
        var screen = player.playerScreenHandler;
        var craftingInput = screen.getCraftingInput();
        var inv = player.getInventory();
        for (int i = 0; i < 4; i++) {
            var stack = craftingInput.getStack(i);
            if (!stack.isEmpty()) {
                craftingInput.setStack(i, ItemStack.EMPTY);
                inv.offerOrDrop(stack);
            }
        }
        screen.onContentChanged(craftingInput);
    }

    private void abortCraft3x3(CraftingScreenHandler screen) {
        var input = (RecipeInputInventory) screen.getSlot(1).inventory;
        var inv = player.getInventory();
        for (int i = 0; i < 9; i++) {
            var stack = input.getStack(i);
            if (!stack.isEmpty()) {
                input.setStack(i, ItemStack.EMPTY);
                inv.offerOrDrop(stack);
            }
        }
        player.closeHandledScreen();
    }

    /** When it last said its searches were cut short (F-22c162): at most once a minute a player. */
    private long cutShortSaid = Long.MIN_VALUE / 2;
    /** The tick its last such search was in. */
    private long cutShortAt = Long.MIN_VALUE / 2;
    /** Searches cut short with nothing found since the last line, by who asked. */
    private final java.util.TreeMap<String, Integer> cutShort = new java.util.TreeMap<>();
    static final int CUT_SHORT_EVERY = 1_200;
    private static final StackWalker WALKER = StackWalker.getInstance();

    /**
     * A search that stopped because the tick's scan budget ran out, with nothing found (F-22c162, a count, no change in what
     * it answers): its callers read the empty answer as nothing being there.
     */
    private void searchCutShort(double maxReach) {
        cutShort.merge(searchedBy(), 1, Integer::sum);
        long now = player.getServerWorld().getServer().getTicks();
        cutShortAt = now;
        if (now - cutShortSaid < CUT_SHORT_EVERY) return;
        KindredMod.LOGGER.info("{} F-22c162: block searches about it cut short by the tick's scan budget, nothing found, since last said: {}",
                player.getName().getString(), cutShortBy(cutShort));
        cutShortSaid = now;
        cutShort.clear();
    }

    /** The most first: "budgetedResourceScan 41, planSmelt < evaluate 3". */
    static String cutShortBy(Map<String, Integer> counts) {
        return counts.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .map(e -> e.getKey() + " " + e.getValue()).collect(java.util.stream.Collectors.joining(", "));
    }

    /** Who asked for the search under way: the method outside this class, and the plan of this class it came by, if any. */
    private static String searchedBy() {
        return WALKER.walk(frames -> {
            String by = "";
            for (var frame : (Iterable<StackWalker.StackFrame>) frames::iterator) {
                String method = frame.getMethodName();
                if (!frame.getClassName().equals(NativePlayerBody.class.getName())) return by + method;
                if (method.startsWith("plan") || method.startsWith("check")) by = method + " < ";
            }
            return by + "?";
        });
    }

    /** Whether a search of its ran out of the tick's budget this tick with nothing found: "nothing there" is not known (F-22c125). */
    boolean searchCutShortNow() {
        return cutShortAt == player.getServerWorld().getServer().getTicks();
    }

    Optional<BlockPos> findNearbyBlockMatching(double maxReach, Predicate<BlockState> matcher) {
        requireThread();
        if (!connected()) {
            return Optional.empty();
        }
        var world = player.getServerWorld();
        var eyePos = player.getEyePos();
        int r = (int) Math.ceil(maxReach);
        int ry = Math.min(r, 3);
        BlockPos center = BlockPos.ofFloored(eyePos);
        BlockPos best = null;
        double bestDistSq = maxReach * maxReach;

        long lastSectionKey = Long.MIN_VALUE;
        boolean lastSectionMayContain = false;

        // Nearest first: the scan budget is shared by the tick, and a sweep from the bottom layer up spent it on far
        // cells before reaching the table beside its feet, which it then placed again and again (M-01a's wheat fixture:
        // twelve tables set down round it, none found).
        for (int[] offset : offsets(r, ry)) {
            int y = center.getY() + offset[1];
            if (y < world.getBottomY() || y >= world.getTopY()) {
                continue;
            }
            int x = center.getX() + offset[0], z = center.getZ() + offset[2];
            double distSq = eyePos.squaredDistanceTo(x + 0.5, y + 0.5, z + 0.5);
            if (distSq > bestDistSq) {
                continue;
            }
            int sectionCoordY = y >> 4, chunkX = x >> 4, chunkZ = z >> 4;
            long sectionKey = packSectionKey(chunkX, sectionCoordY, chunkZ);
            if (sectionKey != lastSectionKey) {
                lastSectionKey = sectionKey;
                lastSectionMayContain = sectionMayContain(world, chunkX, chunkZ, sectionCoordY, matcher);
            }
            if (!lastSectionMayContain) {
                continue;
            }

            if (!blockScanBudget.tryConsumeScan()) {
                if (best == null) searchCutShort(maxReach);
                return Optional.ofNullable(best);
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (matcher.test(world.getBlockState(pos))) {
                bestDistSq = distSq;
                best = pos.toImmutable();
            }
        }
        return Optional.ofNullable(best);
    }

    /** The offsets within {@code r} across and {@code ry} up and down, nearest first; cached by size. */
    private static final java.util.Map<Long, java.util.List<int[]>> OFFSETS = new java.util.concurrent.ConcurrentHashMap<>();

    private static java.util.List<int[]> offsets(int r, int ry) {
        return OFFSETS.computeIfAbsent(((long) r << 32) | ry, key -> {
            var list = new java.util.ArrayList<int[]>();
            for (int dy = -ry; dy <= ry; dy++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) list.add(new int[] {dx, dy, dz});
            list.sort(java.util.Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1] + o[2] * o[2]));
            return java.util.List.copyOf(list);
        });
    }

    private static long packSectionKey(int chunkX, int sectionCoordY, int chunkZ) {
        return (((long) chunkX & 0x3FFFFFL) << 42)
                | (((long) sectionCoordY & 0xFFFFFL) << 20)
                | ((long) chunkZ & 0xFFFFFL);
    }

    private static boolean sectionMayContain(
            ServerWorld world,
            int chunkX,
            int chunkZ,
            int sectionCoordY,
            Predicate<BlockState> matcher) {
        WorldChunk chunk = world.getChunkManager().getWorldChunk(chunkX, chunkZ);
        if (chunk == null) {
            return false;
        }
        if (sectionCoordY < world.getBottomSectionCoord() || sectionCoordY >= world.getTopSectionCoord()) {
            return false;
        }
        ChunkSection section = chunk.getSection(chunk.sectionCoordToIndex(sectionCoordY));
        return !section.isEmpty() && section.hasAny(matcher);
    }

    Optional<BlockPos> findNearbyBlock(Block block, double maxReach) {
        return findNearbyBlockMatching(maxReach, state -> state.isOf(block));
    }

    Optional<BlockPos> findNearbyBed(double maxReach) {
        return findNearbyBlockMatching(maxReach, state -> state.isIn(BlockTags.BEDS));
    }

    Optional<BlockPos> findNearbyFarmland(double maxReach) {
        return findNearbyBlockMatching(maxReach, state -> state.isOf(Blocks.FARMLAND));
    }

    boolean canReceiveStack(ItemStack stack) {
        if (stack.isEmpty()) return true;
        var inv = player.getInventory();
        int needed = stack.getCount();
        for (int s = 0; s < 36; s++) {
            var existing = inv.getStack(s);
            if (existing.isEmpty()) {
                return true;
            } else if (ItemStack.areItemsAndComponentsEqual(existing, stack)) {
                int space = existing.getMaxCount() - existing.getCount();
                needed -= space;
                if (needed <= 0) return true;
            }
        }
        return false;
    }

    record SmeltPlan(BlockPos furnacePos, int fuelSourceSlot, int fuelCount,
                     int inputSourceSlot, int inputCount, boolean extractOutput, ItemStack expectedOutput) { }

    static boolean isSafeAutonomousFuel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (!AbstractFurnaceBlockEntity.canUseAsFuel(stack)) return false;
        Item item = stack.getItem();
        if (item instanceof MiningToolItem
                || item instanceof SwordItem
                || item instanceof AxeItem
                || item instanceof net.minecraft.item.BowItem
                || item instanceof net.minecraft.item.CrossbowItem
                || item instanceof net.minecraft.item.TridentItem
                || item instanceof net.minecraft.item.ShieldItem
                || item == Items.CRAFTING_TABLE
                || item == Items.CHEST
                || item == Items.TRAPPED_CHEST
                || item == Items.BARREL
                || item == Items.LECTERN
                || item == Items.FISHING_ROD
                || item == Items.CARROT_ON_A_STICK
                || item == Items.WARPED_FUNGUS_ON_A_STICK
                || stack.isIn(ItemTags.BEDS)
                || stack.isIn(ItemTags.BOATS)
                || stack.isIn(ItemTags.SIGNS)
                || stack.isIn(ItemTags.BANNERS)) {
            return false;
        }
        return true;
    }

    static int fuelPriorityScore(ItemStack stack) {
        Item item = stack.getItem();
        if (item == Items.COAL || item == Items.CHARCOAL) return 100;
        if (item == Items.COAL_BLOCK) return 90;
        if (item == Items.BLAZE_ROD) return 80;
        if (item == Items.BAMBOO) return 60;
        if (stack.isIn(ItemTags.PLANKS)) return 50;
        if (stack.isIn(ItemTags.LOGS_THAT_BURN)) return 20;
        // Sticks last: they make the pickaxes for the work below, and two planks smelt more than the four sticks they make.
        if (item == Items.STICK) return 10;
        return 30;
    }

    static int approximateFuelBurnTicks(Item item) {
        if (item == Items.COAL || item == Items.CHARCOAL) return 1600;
        if (item == Items.COAL_BLOCK) return 16000;
        if (item == Items.BLAZE_ROD) return 2400;
        if (item == Items.STICK || item == Items.BAMBOO) return 100;
        if (item == Items.LAVA_BUCKET) return 20000;
        return 300;
    }

    /** Items the whole of {@code fuel} smelts, at 200 ticks an item. */
    static int itemsSmelted(ItemStack fuel) {
        return fuel.getCount() * approximateFuelBurnTicks(fuel.getItem()) / 200;
    }

    /** As the fuel's slot of a load: none goes in, the fire still burning long enough for it by the caller's own reckoning (F-25c4ea2). Only into a lit furnace. */
    static final int NO_FUEL = -1;

    Optional<SmeltPlan> planSmelt(BlockPos targetPos, String action, Integer fuelSlotArg, Integer inputSlotArg, Integer countArg) {
        requireThread();
        var world = player.getServerWorld();
        BlockPos furnacePos;
        if (targetPos != null) {
            if (!world.isChunkLoaded(targetPos) || !world.getBlockState(targetPos).isOf(Blocks.FURNACE)
                    || player.getEyePos().squaredDistanceTo(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5) > 20.25) {
                return Optional.empty();
            }
            furnacePos = targetPos;
        } else {
            // One it sees before one it doesn't (E-75a); with none in sight the use says why.
            var found = Optional.ofNullable(PlayerRuntime.workstationInReach(world, player.getEyePos(), Blocks.FURNACE, 4.5, this::seesBlock))
                    .or(() -> findNearbyBlock(Blocks.FURNACE, 4.5));
            if (found.isEmpty()) return Optional.empty();
            furnacePos = found.get();
        }

        var entity = world.getBlockEntity(furnacePos);
        if (!(entity instanceof AbstractFurnaceBlockEntity furnace)) return Optional.empty();

        var currentInput = furnace.getStack(0);
        var currentFuel = furnace.getStack(1);
        var currentOutput = furnace.getStack(2);

        boolean extractMode = "extract".equalsIgnoreCase(action);
        boolean loadMode = "load".equalsIgnoreCase(action) || "insert".equalsIgnoreCase(action);
        boolean defaultMode = !extractMode && !loadMode;

        boolean willExtract = false;
        ItemStack expectedOut = ItemStack.EMPTY;
        if ((extractMode || defaultMode) && !currentOutput.isEmpty()) {
            if (canReceiveStack(currentOutput)) {
                willExtract = true;
                expectedOut = currentOutput.copy();
            }
        }

        if (extractMode) {
            if (!willExtract) return Optional.empty();
            return Optional.of(new SmeltPlan(furnacePos, -1, 0, -1, 0, true, expectedOut));
        }

        int chosenFuelSlot = -1;
        int fuelToInsert = 0;
        int chosenInputSlot = -1;
        int inputToInsert = 0;

        boolean noFuel = loadMode && fuelSlotArg != null && fuelSlotArg == NO_FUEL;
        if (noFuel && !world.getBlockState(furnacePos).get(net.minecraft.block.AbstractFurnaceBlock.LIT)) return Optional.empty();
        if (loadMode || defaultMode) {
            int fuelSpace = noFuel ? 0 : currentFuel.isEmpty() ? 64 : (currentFuel.getMaxCount() - currentFuel.getCount());
            if (fuelSpace > 0) {
                if (fuelSlotArg != null && fuelSlotArg >= 0 && fuelSlotArg < 36) {
                    var stack = player.getInventory().getStack(fuelSlotArg);
                    if (!stack.isEmpty() && AbstractFurnaceBlockEntity.canUseAsFuel(stack)
                            && (currentFuel.isEmpty() || ItemStack.areItemsAndComponentsEqual(currentFuel, stack))) {
                        chosenFuelSlot = fuelSlotArg;
                        fuelToInsert = Math.min(stack.getCount(), fuelSpace);
                    }
                } else {
                    int bestFuelScore = Integer.MIN_VALUE;
                    for (int s = 0; s < 36; s++) {
                        if (inputSlotArg != null && s == inputSlotArg) continue;
                        var stack = player.getInventory().getStack(s);
                        if (!stack.isEmpty() && isSafeAutonomousFuel(stack)
                                && (currentFuel.isEmpty() || ItemStack.areItemsAndComponentsEqual(currentFuel, stack))) {
                            int score = fuelPriorityScore(stack);
                            if (score > bestFuelScore) {
                                bestFuelScore = score;
                                chosenFuelSlot = s;
                            }
                        }
                    }
                    if (chosenFuelSlot >= 0) {
                        fuelToInsert = Math.min(player.getInventory().getStack(chosenFuelSlot).getCount(), fuelSpace);
                    }
                }
            }

            int inputSpace = currentInput.isEmpty() ? 64 : (currentInput.getMaxCount() - currentInput.getCount());
            if (inputSpace > 0) {
                if (inputSlotArg != null && inputSlotArg >= 0 && inputSlotArg < 36) {
                    var stack = player.getInventory().getStack(inputSlotArg);
                    if (!stack.isEmpty() && (currentInput.isEmpty() || ItemStack.areItemsAndComponentsEqual(currentInput, stack))) {
                        if (world.getRecipeManager().getFirstMatch(RecipeType.SMELTING, new SingleStackRecipeInput(stack), world).isPresent()) {
                            chosenInputSlot = inputSlotArg;
                            int maxAvail = countArg != null && countArg > 0 ? Math.min(countArg, stack.getCount()) : stack.getCount();
                            inputToInsert = Math.min(maxAvail, inputSpace);
                        }
                    }
                } else {
                    for (int s = 0; s < 36; s++) {
                        if (s == chosenFuelSlot) continue;
                        var stack = player.getInventory().getStack(s);
                        if (!stack.isEmpty() && (currentInput.isEmpty() || ItemStack.areItemsAndComponentsEqual(currentInput, stack))) {
                            if (world.getRecipeManager().getFirstMatch(RecipeType.SMELTING, new SingleStackRecipeInput(stack), world).isPresent()) {
                                chosenInputSlot = s;
                                int maxAvail = countArg != null && countArg > 0 ? Math.min(countArg, stack.getCount()) : stack.getCount();
                                inputToInsert = Math.min(maxAvail, inputSpace);
                                break;
                            }
                        }
                    }
                }
            }
        }

        // Ore matched to fuel: with too little fuel for the whole stack, load only what the fuel at hand (in the
        // furnace and in the inventory) can smelt, so the rest stays with the player rather than in a cold furnace.
        if (chosenInputSlot >= 0 && inputToInsert > 0 && !noFuel) {
            int fuelTicks = currentFuel.isEmpty() ? 0 : currentFuel.getCount() * approximateFuelBurnTicks(currentFuel.getItem());
            if (chosenFuelSlot >= 0) {
                var playerFuel = player.getInventory().getStack(chosenFuelSlot);
                fuelTicks += Math.min(playerFuel.getCount(), Math.max(0, fuelToInsert)) * approximateFuelBurnTicks(playerFuel.getItem());
            }
            // Fuel still burning in a lit furnace is not counted: better one more trip than ore left in a cold furnace.
            int smeltable = fuelTicks / 200 - currentInput.getCount();
            inputToInsert = Math.max(0, Math.min(inputToInsert, smeltable));
            if (inputToInsert == 0) chosenInputSlot = -1;
        }

        if (chosenFuelSlot >= 0 && fuelToInsert > 0) {
            var playerFuel = player.getInventory().getStack(chosenFuelSlot);
            int burnTicksPerUnit = approximateFuelBurnTicks(playerFuel.getItem());
            int totalInputItems = currentInput.getCount() + inputToInsert;
            int totalTicksNeeded = Math.max(200, totalInputItems * 200);
            int existingFuelTicks = currentFuel.getCount() * approximateFuelBurnTicks(currentFuel.isEmpty() ? playerFuel.getItem() : currentFuel.getItem());
            int neededTicks = Math.max(0, totalTicksNeeded - existingFuelTicks);
            int neededFuelUnits = neededTicks == 0
                    ? (currentFuel.isEmpty() ? 1 : 0)
                    : (int) Math.ceil((double) neededTicks / Math.max(1, burnTicksPerUnit));
            // A count is how many to smelt: the fuel is what those burn, as for any load. It was as many pieces as the
            // count, so six raw porkchops took six coal, where one smelts eight.
            int maxAvail = playerFuel.getCount();
            int fuelSpace = currentFuel.isEmpty() ? playerFuel.getMaxCount() : (currentFuel.getMaxCount() - currentFuel.getCount());
            int desiredUnits = Math.max(1, neededFuelUnits);
            fuelToInsert = Math.min(desiredUnits, Math.min(maxAvail, Math.max(0, fuelSpace)));
        }

        if (!willExtract && fuelToInsert <= 0 && inputToInsert <= 0) {
            return Optional.empty();
        }

        return Optional.of(new SmeltPlan(furnacePos, chosenFuelSlot, fuelToInsert, chosenInputSlot, inputToInsert, willExtract, expectedOut));
    }

    boolean smelt(ActionLease lease, SmeltPlan plan) {
        requireThread();
        if (plan == null) return false;
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(plan.furnacePos())
                || !world.getBlockState(plan.furnacePos()).isOf(Blocks.FURNACE)
                || player.getEyePos().squaredDistanceTo(plan.furnacePos().getX() + 0.5,
                        plan.furnacePos().getY() + 0.5, plan.furnacePos().getZ() + 0.5) > 20.25
            || !seesBlock(plan.furnacePos())) {
            return false;
        }
        return execute(lease, Intent.SMELT, plan.furnacePos(), () -> {
            var entity = world.getBlockEntity(plan.furnacePos());
            if (!(entity instanceof AbstractFurnaceBlockEntity furnace)) return;

            if (plan.extractOutput()) {
                ItemStack output = furnace.getStack(2);
                if (!output.isEmpty() && canReceiveStack(output)) {
                    ItemStack taken = furnace.removeStack(2);
                    EvalItemSources.enter(player);
                    player.getInventory().offerOrDrop(taken);
                    EvalItemSources.exit(player, "container.take:furnace");
                    furnace.dropExperienceForRecipesUsed(player);
                }
            }

            if (plan.inputCount() > 0 && plan.inputSourceSlot() >= 0 && plan.inputSourceSlot() < 36) {
                ItemStack source = player.getInventory().getStack(plan.inputSourceSlot());
                if (!source.isEmpty()) {
                    int toMove = Math.min(plan.inputCount(), source.getCount());
                    ItemStack split = source.split(toMove);
                    ItemStack current = furnace.getStack(0);
                    if (current.isEmpty()) {
                        furnace.setStack(0, split);
                    } else if (ItemStack.areItemsAndComponentsEqual(current, split)) {
                        current.increment(split.getCount());
                        furnace.setStack(0, current);
                    } else {
                        player.getInventory().offerOrDrop(split);
                    }
                }
            }

            if (plan.fuelCount() > 0 && plan.fuelSourceSlot() >= 0 && plan.fuelSourceSlot() < 36) {
                ItemStack source = player.getInventory().getStack(plan.fuelSourceSlot());
                if (!source.isEmpty() && AbstractFurnaceBlockEntity.canUseAsFuel(source)) {
                    int toMove = Math.min(plan.fuelCount(), source.getCount());
                    ItemStack split = source.split(toMove);
                    ItemStack current = furnace.getStack(1);
                    if (current.isEmpty()) {
                        furnace.setStack(1, split);
                    } else if (ItemStack.areItemsAndComponentsEqual(current, split)) {
                        current.increment(split.getCount());
                        furnace.setStack(1, current);
                    } else {
                        player.getInventory().offerOrDrop(split);
                    }
                }
            }

            furnace.markDirty();
        });
    }

    boolean placeBlock(ActionLease lease, int hotbarSlot, BlockPos target, Direction side) {
        return placeBlock(lease, hotbarSlot, target, side, null);
    }

    /**
     * Whether placing {@code stack} at {@code cell} puts the block in that cell, by vanilla's own rule: the cell's block may be
     * replaced by it ({@code BlockState.canReplace} with an {@code ItemPlacementContext}), not {@code isReplaceable()}. The
     * two differ for a sculk vein, which a block replaces though it is not replaceable: placed against its top, the block
     * went into the vein's cell while the placement looked for it one above, and the outcome was held as uncertain for the
     * rest of a run (E-40's iteration 30, seed 303, Echo; F-31g3).
     */
    static boolean takesBlock(ServerWorld world, ServerPlayerEntity player, BlockPos cell, Direction side, ItemStack stack) {
        var face = Vec3d.ofCenter(cell).add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5);
        var context = new net.minecraft.item.ItemPlacementContext(world, player, Hand.MAIN_HAND, stack, new BlockHitResult(face, side, cell, false));
        return world.getBlockState(cell).canReplace(context);
    }

    /**
     * A cell that is replaceable yet will not take this block (snow two or more layers deep, for a block): placed there,
     * vanilla puts nothing in it, so the placement is refused before it is tried, as it ended with no effect before.
     */
    static boolean refusesBlock(ServerWorld world, ServerPlayerEntity player, BlockPos cell, Direction side, ItemStack stack) {
        return world.getBlockState(cell).isReplaceable() && !takesBlock(world, player, cell, side, stack);
    }

    /**
     * A look for a placement (E-08b): the way the player faces and the point on the clicked face, which together give a
     * placed block its state (a stair's facing and half, a slab's half). Null keeps the face's middle and the current look.
     */
    record PlaceLook(float yaw, float pitch, Vec3d hit) { }

    boolean placeBlock(ActionLease lease, int hotbarSlot, BlockPos target, Direction side, PlaceLook aim) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8) return false;
        var stack = player.getInventory().getStack(hotbarSlot);
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) return false;

        Direction clickedSide = side != null ? side : Direction.UP;
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target)) return false;

        // Where the block goes, by vanilla's own rule (F-31g3): into the cell when the item may replace what is there
        // (air, water, a sculk vein), otherwise against it.
        if (refusesBlock(world, player, target, clickedSide, stack)) return false;
        final BlockPos placedPos;
        final BlockPos clickedPos;
        if (takesBlock(world, player, target, clickedSide, stack)) {
            placedPos = target;
            clickedPos = target.offset(clickedSide.getOpposite());
        } else {
            placedPos = target.offset(clickedSide);
            clickedPos = target;
        }

        if (!world.isChunkLoaded(placedPos) || !world.isChunkLoaded(clickedPos) || !world.isInBuildLimit(placedPos)) {
            return false;
        }
        if (!takesBlock(world, player, placedPos, clickedSide, stack)) return false;
        if (player.getEyePos().squaredDistanceTo(placedPos.getX() + 0.5, placedPos.getY() + 0.5, placedPos.getZ() + 0.5) > 25.0) {
            return false;
        }

        return execute(lease, Intent.PLACE, placedPos, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            var hitVec = aim != null ? aim.hit() : new Vec3d(clickedPos.getX() + 0.5 + clickedSide.getOffsetX() * 0.5,
                    clickedPos.getY() + 0.5 + clickedSide.getOffsetY() * 0.5,
                    clickedPos.getZ() + 0.5 + clickedSide.getOffsetZ() * 0.5);
            if (aim != null) look(aim.yaw(), aim.pitch());
            var hitResult = new BlockHitResult(hitVec, clickedSide, clickedPos, false);
            player.setSneaking(true);
            try {
                // The arm swings when the click is taken, as a client's does. The server is told CONSUME where a client
                // reckons SUCCESS. On the server a swing also begins the attack's charge again (E-75a).
                if (player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hitResult)
                        .isAccepted()) player.swingHand(Hand.MAIN_HAND);
            } finally {
                player.setSneaking(sneak);
            }
            ownEdit(placedPos);
            footing.placed(placedPos);
        });
    }

    boolean tillBlock(ActionLease lease, int hotbarSlot, BlockPos target) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8) return false;
        var stack = player.getInventory().getStack(hotbarSlot);
        if (stack.isEmpty() || !(stack.getItem() instanceof net.minecraft.item.HoeItem)) return false;

        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target)) return false;
        var state = world.getBlockState(target);
        if (!state.isOf(Blocks.DIRT) && !state.isOf(Blocks.GRASS_BLOCK) && !state.isOf(Blocks.DIRT_PATH) && !state.isOf(Blocks.COARSE_DIRT)) {
            return false;
        }
        if (!world.getBlockState(target.up()).isAir() && !world.getBlockState(target.up()).isReplaceable()) {
            return false;
        }
        if (player.getEyePos().squaredDistanceTo(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) > 25.0) {
            return false;
        }

        return execute(lease, Intent.TILL, target, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            var hitVec = new Vec3d(target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5);
            var hitResult = new BlockHitResult(hitVec, Direction.UP, target, false);
            // Vanilla hoe use converts the block and wears the tool; a refused use changes nothing.
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hitResult);
        });
    }

    boolean plantCrop(ActionLease lease, int hotbarSlot, BlockPos target) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8) return false;
        var stack = player.getInventory().getStack(hotbarSlot);
        if (stack.isEmpty()) return false;
        var item = stack.getItem();
        boolean isSeed = item == Items.WHEAT_SEEDS || item == Items.CARROT || item == Items.POTATO
                || item == Items.BEETROOT_SEEDS || item == Items.PUMPKIN_SEEDS || item == Items.MELON_SEEDS;
        if (!isSeed) return false;

        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target)) return false;
        var state = world.getBlockState(target);
        if (!state.isOf(Blocks.FARMLAND)) return false;
        BlockPos cropPos = target.up();
        if (!world.isChunkLoaded(cropPos) || (!world.getBlockState(cropPos).isAir() && !world.getBlockState(cropPos).isReplaceable())) {
            return false;
        }
        if (player.getEyePos().squaredDistanceTo(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) > 25.0) {
            return false;
        }

        return execute(lease, Intent.PLANT, cropPos, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            var hitVec = new Vec3d(target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5);
            var hitResult = new BlockHitResult(hitVec, Direction.UP, target, false);
            // Vanilla seed placement consumes exactly the seed it plants; a refused use changes nothing.
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hitResult);
        });
    }

    /**
     * Breaks one mature crop through the ordinary survival break path, so the block's own loot table decides
     * the drops (as item entities on the ground). Collection and any replanting are separate, observed steps.
     */
    boolean harvestCrop(ActionLease lease, int hotbarSlot, BlockPos target) {
        requireThread();
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target)) return false;
        var state = world.getBlockState(target);
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMature(state)) return false;
        if (player.getEyePos().squaredDistanceTo(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) > 25.0) {
            return false;
        }
        if (hotbarSlot >= 0 && hotbarSlot <= 8 && !selectHotbar(lease, hotbarSlot)) return false;
        faceBlock(target);
        return mine(lease, target);
    }

    /**
     * Sets the bed in {@code hotbarSlot} down on top of {@code floor} with its head toward {@code facing}, as a player
     * looking that way places one (E-39g): vanilla puts the foot on the clicked top and the head beyond it.
     */
    boolean placeBed(ActionLease lease, int hotbarSlot, BlockPos floor, Direction facing) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || facing.getAxis().isVertical()) return false;
        var stack = player.getInventory().getStack(hotbarSlot);
        if (!(stack.getItem() instanceof net.minecraft.item.BedItem)) return false;
        var world = player.getServerWorld();
        BlockPos foot = floor.up(), head = foot.offset(facing);
        if (!world.isChunkLoaded(head) || !world.getBlockState(foot).isReplaceable() || !world.getBlockState(head).isReplaceable()) return false;
        if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(foot)) > 25.0) return false;
        return execute(lease, Intent.PLACE, foot, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            float yaw = facing.asRotation();
            player.setYaw(yaw);
            player.setHeadYaw(yaw);
            var hit = new BlockHitResult(new Vec3d(floor.getX() + 0.5, floor.getY() + 1.0, floor.getZ() + 0.5), Direction.UP, floor, false);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        });
    }

    /**
     * Uses the bed at {@code target} as a player right-clicks it (E-39g): vanilla sets the respawn point there, by day
     * as by night, and lays the player down only at night, when it gets straight up again.
     */
    boolean useBed(ActionLease lease, BlockPos target) {
        requireThread();
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target) || !world.getBlockState(target).isIn(BlockTags.BEDS)) return false;
        if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(target)) > 25.0) return false;
        return execute(lease, Intent.SLEEP, target, () -> {
            var hit = new BlockHitResult(Vec3d.ofCenter(target).add(0, 0.06, 0), Direction.UP, target, false);
            player.setSneaking(false);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
            if (player.isSleeping()) player.wakeUp(false, true);
        });
    }

    boolean sleepInBed(ActionLease lease, BlockPos target) {
        requireThread();
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target)) return false;
        var state = world.getBlockState(target);
        if (!state.isIn(BlockTags.BEDS)) return false;
        if (state.get(BedBlock.OCCUPIED)) return false;
        if (player.getEyePos().squaredDistanceTo(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) > 25.0) {
            return false;
        }

        return execute(lease, Intent.SLEEP, target, () -> {
            try {
                player.trySleep(target);
            } catch (Exception ignored) { }
            player.setSpawnPoint(world.getRegistryKey(), target, player.getYaw(), false, true);
        });
    }

    boolean ignitePortal(ActionLease lease, int hotbarSlot, BlockPos target) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8) return false;
        var stack = player.getInventory().getStack(hotbarSlot);
        if (stack.isEmpty()) return false;
        var item = stack.getItem();
        boolean isFlintAndSteel = item == Items.FLINT_AND_STEEL;
        boolean isFireCharge = item == Items.FIRE_CHARGE;
        if (!isFlintAndSteel && !isFireCharge) return false;

        var world = player.getServerWorld();
        if (!world.isChunkLoaded(target)) return false;

        BlockPos interiorPos = target;
        if (world.getBlockState(target).isOf(Blocks.OBSIDIAN)) {
            interiorPos = target.up();
        }
        if (!world.isChunkLoaded(interiorPos)) return false;
        if (!world.getBlockState(interiorPos).isAir() && !world.getBlockState(interiorPos).isOf(Blocks.FIRE)) {
            return false;
        }

        if (player.getEyePos().squaredDistanceTo(interiorPos.getX() + 0.5, interiorPos.getY() + 0.5, interiorPos.getZ() + 0.5) > 25.0) {
            return false;
        }

        final BlockPos portalPos = interiorPos;
        final BlockPos frameBase = interiorPos.down();
        if (!world.getBlockState(frameBase).isSideSolidFullSquare(world, frameBase, Direction.UP)) return false;
        return execute(lease, Intent.IGNITE_PORTAL, portalPos, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            // Use the owned igniter on the frame's top face exactly as a player would. Vanilla places fire,
            // which lights a valid portal, and applies flint-and-steel wear or fire-charge consumption.
            var hit = new BlockHitResult(Vec3d.ofCenter(frameBase).add(0, 0.5, 0), Direction.UP, frameBase, false);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND, hit);
        });
    }

    boolean mine(ActionLease lease, BlockPos target) {
        requireThread();
        Objects.requireNonNull(target);
        if (!canMine(target)) return false;
        return execute(lease, Intent.MINE, target, () -> {
            abortMining();
            player.clearActiveItem();
            miningAttempt = Math.incrementExact(miningAttempt);
            miningTarget = target.toImmutable();
            miningState = player.getWorld().getBlockState(target);
            miningProgress = miningState.calcBlockBreakingDelta(player, player.getWorld(), target);
            player.interactionManager.processBlockBreakingAction(target, Action.START_DESTROY_BLOCK,
                    Direction.UP, player.getWorld().getTopY(), 0);
            player.swingHand(Hand.MAIN_HAND);
            if (player.getWorld().getBlockState(target) != miningState) abortMining();
        });
    }

    /**
     * Looks at {@code aim} and uses the item in {@code hotbarSlot} as a player would (vanilla raycasts along the
     * look direction). Used for buckets, whose fill or pour target is wherever that ray lands.
     */
    boolean useItemToward(ActionLease lease, int hotbarSlot, Vec3d aim, BlockPos target) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8) return false;
        return execute(lease, Intent.BUCKET, target, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            Vec3d delta = aim.subtract(player.getEyePos());
            double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
            player.setYaw((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
            player.setPitch((float) Math.toDegrees(-Math.atan2(delta.y, horizontal)));
            player.interactionManager.interactItem(player, player.getServerWorld(), player.getMainHandStack(), Hand.MAIN_HAND);
        });
    }

    /**
     * Throws the item in {@code hotbarSlot} the way a player does (an eye of ender, here): looks a little above the
     * horizon along {@code yaw} and uses it. Vanilla decides what it does; an eye with no stronghold to fly to is
     * kept, as for any player.
     */
    boolean throwHeld(ActionLease lease, int hotbarSlot, float yaw) {
        return throwHeld(lease, hotbarSlot, yaw, -15f);
    }

    /** As {@link #throwHeld(ActionLease, int, float)}, at {@code pitch}: a pearl thrown on the arc chosen for it (E-39f). */
    boolean throwHeld(ActionLease lease, int hotbarSlot, float yaw, float pitch) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || !Float.isFinite(yaw) || !Float.isFinite(pitch) || Math.abs(pitch) > 90) return false;
        return execute(lease, Intent.THROW, null, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            player.setYaw(yaw);
            player.setHeadYaw(yaw);
            player.setPitch(pitch);
            player.interactionManager.interactItem(player, player.getServerWorld(), player.getMainHandStack(), Hand.MAIN_HAND);
            player.clearActiveItem();
        });
    }

    /**
     * Puts the eye of ender in {@code hotbarSlot} into the End portal frame block at {@code frame}, as a player clicks
     * its top face within reach. Vanilla sets the eye, spends the item and opens the portal when the ring is full.
     */
    boolean fillFrame(ActionLease lease, int hotbarSlot, BlockPos frame) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8) return false;
        var world = player.getServerWorld();
        var state = world.getBlockState(frame);
        if (!state.isOf(net.minecraft.block.Blocks.END_PORTAL_FRAME) || state.get(net.minecraft.block.EndPortalFrameBlock.EYE)) return false;
        Vec3d top = new Vec3d(frame.getX() + 0.5, frame.getY() + 0.8125, frame.getZ() + 0.5);
        if (player.getEyePos().squaredDistanceTo(top) > 4.5 * 4.5) return false;
        return execute(lease, Intent.FRAME, frame, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            face(top);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND,
                    new BlockHitResult(top, Direction.UP, frame, false));
        });
    }

    /**
     * Feeds the animal the food in {@code hotbarSlot}, as a player's use click lands on it (M-01a): vanilla takes one of
     * the food and sets a grown animal ready to breed in love. Only within the reach the server allows a player's click.
     */
    boolean feed(ActionLease lease, int hotbarSlot, net.minecraft.entity.passive.AnimalEntity animal) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || animal == null || !animal.isAlive() || animal.getWorld() != player.getWorld()) return false;
        if (!player.canInteractWithEntity(animal, 0)) return false;
        Vec3d at = animal.getBoundingBox().getCenter();
        return execute(lease, Intent.FEED, null, () -> {
            if (player.getInventory().selectedSlot != hotbarSlot) {
                player.clearActiveItem();
                player.getInventory().selectedSlot = hotbarSlot;
            }
            face(at);
            player.interact(animal, Hand.MAIN_HAND);
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    /**
     * Shears the sheep with the shears in {@code hotbarSlot}, as a player's use click lands on it (E-45d): vanilla drops
     * one to three of its wool beside it and wears the shears by one. Only a grown sheep with its wool, within the reach
     * the server allows a player's click.
     */
    boolean shear(ActionLease lease, int hotbarSlot, net.minecraft.entity.passive.SheepEntity sheep) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || sheep == null || !sheep.isAlive() || sheep.getWorld() != player.getWorld()) return false;
        if (!player.getInventory().getStack(hotbarSlot).isOf(net.minecraft.item.Items.SHEARS) || !sheep.isShearable()) return false;
        if (!player.canInteractWithEntity(sheep, 0)) return false;
        Vec3d at = sheep.getBoundingBox().getCenter();
        return execute(lease, Intent.SHEAR, null, () -> {
            if (player.getInventory().selectedSlot != hotbarSlot) {
                player.clearActiveItem();
                player.getInventory().selectedSlot = hotbarSlot;
            }
            face(at);
            player.interact(sheep, Hand.MAIN_HAND);
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    /**
     * Takes up to {@code count} of {@code item} out of the container at {@code chest} into the inventory, stack by stack,
     * as a player shift-clicks them out of a chest it has open (E-08c). Only within reach; what does not fit stays.
     *
     * @return how many moved
     */
    int takeFromContainer(ActionLease lease, BlockPos chest, Item item, int count) {
        requireThread();
        var world = player.getServerWorld();
        if (count <= 0 || !world.isChunkLoaded(chest) || !(world.getBlockEntity(chest) instanceof Inventory container)) return 0;
        if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(chest)) > 4.5 * 4.5 || !seesBlock(chest)) return 0;
        int[] moved = {0};
        boolean done = execute(lease, Intent.TAKE, chest, () -> {
            for (int slot = 0; slot < container.size() && moved[0] < count; slot++) {
                ItemStack stack = container.getStack(slot);
                if (!stack.isOf(item)) continue;
                ItemStack part = stack.copyWithCount(Math.min(count - moved[0], stack.getCount()));
                int offered = part.getCount();
                EvalItemSources.enter(player);
                player.getInventory().insertStack(part);
                EvalItemSources.exit(player, "container.take");
                int took = offered - part.getCount();
                if (took <= 0) break;
                stack.decrement(took);
                container.setStack(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
                moved[0] += took;
            }
            container.markDirty();
        });
        return done ? moved[0] : 0;
    }

    /** What a container held as it was opened, and as it was shut, slot by slot: copies. */
    record Looted(List<ItemStack> opened, List<ItemStack> shut) { }

    /**
     * Opens the container at {@code chest}, or the chest minecart {@code cart}, with a use click, as a player does, which
     * fills it from its loot table if nobody has opened it before (E-42); shift-clicks out of it the slots {@code choose}
     * picks from what it sees in it, in that order; and shuts it. Only within a client's reach, and only with nothing else
     * open; null if it did not open (a block on a chest's lid, say).
     */
    Looted loot(ActionLease lease, BlockPos chest, UUID cart, java.util.function.Function<List<ItemStack>, List<Integer>> choose) {
        return useContainer(lease, chest, cart, choose, contents -> List.of());
    }

    /**
     * Opens the container at {@code chest}, or the chest minecart {@code cart}, with a use click, as {@link #loot} does;
     * shift-clicks out of it the container slots {@code out} picks, then into it the inventory slots (0 to 35)
     * {@code in} picks, as a player stores things in its own chest (E-43); and shuts it.
     */
    Looted useContainer(ActionLease lease, BlockPos chest, UUID cart, java.util.function.Function<List<ItemStack>, List<Integer>> out,
                        java.util.function.Function<List<ItemStack>, List<Integer>> in) {
        requireThread();
        var world = player.getServerWorld();
        if (player.currentScreenHandler != player.playerScreenHandler || !player.playerScreenHandler.getCursorStack().isEmpty()) return null;
        net.minecraft.entity.Entity vehicle = cart == null ? null : world.getEntity(cart);
        if (cart != null) {
            if (!(vehicle instanceof net.minecraft.entity.vehicle.StorageMinecartEntity) || !vehicle.isAlive()
                    || !player.canInteractWithEntity(vehicle, 0)) return null;
        } else if (!world.isChunkLoaded(chest) || !(world.getBlockEntity(chest) instanceof net.minecraft.inventory.Inventory)
                || player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(chest)) > 4.5 * 4.5) {
            return null;
        }
        Looted[] looted = {null};
        BlockPos at = vehicle != null ? vehicle.getBlockPos() : chest;
        boolean done = execute(lease, Intent.TAKE, at, () -> {
            if (vehicle != null) {
                face(vehicle.getBoundingBox().getCenter());
                player.interact(vehicle, Hand.MAIN_HAND);
            } else {
                Vec3d top = Vec3d.ofCenter(chest).add(0, 0.4, 0);
                face(top);
                player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND,
                        new BlockHitResult(top, Direction.UP, chest, false));
            }
            player.swingHand(Hand.MAIN_HAND);
            var handler = player.currentScreenHandler;
            if (handler == player.playerScreenHandler) return;
            // A container's own slots come first in its screen, the player's inventory after them.
            int size = handler.slots.size() - 36;
            var opened = new java.util.ArrayList<ItemStack>(size);
            for (int i = 0; i < size; i++) opened.add(handler.getSlot(i).getStack().copy());
            for (int index : out.apply(List.copyOf(opened))) {
                if (index >= 0 && index < size) handler.onSlotClick(index, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, player);
            }
            // The inventory follows the container's slots in its screen: the three rows above, then the hotbar.
            var held = new java.util.ArrayList<ItemStack>(36);
            for (int slot = 0; slot < 36; slot++) held.add(player.getInventory().getStack(slot).copy());
            for (int slot : in.apply(List.copyOf(held))) {
                if (slot < 0 || slot >= 36) continue;
                // A hunt's tracking compass is never put away (M-06k2): stored, it is not replaced.
                if (HuntCompass.handed(player.getInventory().getStack(slot))) continue;
                int index = slot < 9 ? size + 27 + slot : size + slot - 9;
                if (index < handler.slots.size()) handler.onSlotClick(index, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, player);
            }
            var shut = new java.util.ArrayList<ItemStack>(size);
            for (int i = 0; i < size; i++) shut.add(handler.getSlot(i).getStack().copy());
            player.closeHandledScreen();
            looted[0] = new Looted(List.copyOf(opened), List.copyOf(shut));
        });
        return done ? looted[0] : null;
    }

    /** A villager's offers as its trading screen showed them on opening, and how many times each was made, by its index, in order. */
    record Traded(List<net.minecraft.village.TradeOffer> offers, java.util.Map<Integer, Integer> made) { }

    /**
     * Trades with the villager {@code villager} as a player does (E-45b): opens its trading screen with a use click; for
     * each trade {@code choose} picks from the offers it sees (its index and how many times), selects it, as a client's
     * click on the offer does, which fills its slots from the inventory, and takes what it yields from the result slot
     * into the inventory, one trade at a time, stopping when the offer yields nothing more (out of stock, or not paid
     * for) or there is no room; and shuts it, which gives back what is left in its slots. Only a grown villager within a
     * client's reach, with nothing else open; null if its screen did not open (asleep, trading with someone, no offers).
     */
    Traded trade(ActionLease lease, UUID villager, java.util.function.Function<List<net.minecraft.village.TradeOffer>, List<int[]>> choose) {
        requireThread();
        var world = player.getServerWorld();
        if (player.currentScreenHandler != player.playerScreenHandler || !player.playerScreenHandler.getCursorStack().isEmpty()) return null;
        if (!(world.getEntity(villager) instanceof net.minecraft.entity.passive.VillagerEntity trader) || !trader.isAlive() || trader.isBaby()
                || !player.canInteractWithEntity(trader, 0)) return null;
        Traded[] traded = {null};
        boolean done = execute(lease, Intent.TRADE, trader.getBlockPos(), () -> {
            face(trader.getEyePos());
            player.interact(trader, Hand.MAIN_HAND);
            player.swingHand(Hand.MAIN_HAND);
            if (!(player.currentScreenHandler instanceof net.minecraft.screen.MerchantScreenHandler screen)) return;
            var offers = new java.util.ArrayList<net.minecraft.village.TradeOffer>();
            for (var offer : screen.getRecipes()) offers.add(offer.copy());
            var made = new java.util.LinkedHashMap<Integer, Integer>();
            for (int[] step : choose.apply(List.copyOf(offers))) {
                int index = step[0];
                if (index < 0 || index >= screen.getRecipes().size()) continue;
                for (int time = 0; time < step[1]; time++) {
                    screen.setRecipeIndex(index);
                    screen.switchTo(index);
                    ItemStack yields = screen.getSlot(2).getStack();
                    if (yields.isEmpty()) break;
                    int into = roomFor(screen, yields);
                    if (into < 0) break;
                    screen.onSlotClick(2, 0, net.minecraft.screen.slot.SlotActionType.PICKUP, player);
                    if (screen.getCursorStack().isEmpty()) break;
                    screen.onSlotClick(into, 0, net.minecraft.screen.slot.SlotActionType.PICKUP, player);
                    made.merge(index, 1, Integer::sum);
                    if (!screen.getCursorStack().isEmpty()) break;
                }
            }
            player.closeHandledScreen();
            traded[0] = new Traded(List.copyOf(offers), java.util.Collections.unmodifiableMap(made)); // In the order made.
        });
        return done ? traded[0] : null;
    }

    /** A slot of the trading screen's inventory (3 to 38) that takes all of {@code stack}: the same item with room, or empty. */
    private static int roomFor(net.minecraft.screen.MerchantScreenHandler screen, ItemStack stack) {
        int empty = -1;
        for (int i = 3; i < 39; i++) {
            ItemStack there = screen.getSlot(i).getStack();
            if (there.isEmpty()) {
                if (empty < 0) empty = i;
            } else if (ItemStack.areItemsAndComponentsEqual(there, stack) && there.getCount() + stack.getCount() <= there.getMaxCount()) {
                return i;
            }
        }
        return empty;
    }

    /** A table's offers for a piece as its screen showed them, the button pressed (-1 for none), the piece and the levels before and after. */
    record Enchanted(List<dev.kindred.core.Enchanting.Offer> offers, int button, ItemStack before, ItemStack after, int levelsBefore, int levelsAfter) { }

    /**
     * Enchants the piece in inventory slot {@code slot} (0 to 35) at the enchanting table at {@code table}, as a player
     * does (E-16a): opens it with a use click, clicks the piece into its first slot and the lapis from {@code lapisSlot}
     * into its second, reads the three offers its screen shows (the level each asks and the enchantment it hints at),
     * presses the button {@code choose} picks, which enchants the piece for that button's lapis and levels; puts the piece
     * and what lapis is left back where they were, and shuts it. Null when the table would not open or the piece is gone.
     */
    Enchanted enchant(ActionLease lease, BlockPos table, int slot, int lapisSlot,
                      java.util.function.Function<List<dev.kindred.core.Enchanting.Offer>, Integer> choose) {
        requireThread();
        var world = player.getServerWorld();
        if (player.currentScreenHandler != player.playerScreenHandler || !player.playerScreenHandler.getCursorStack().isEmpty()) return null;
        if (slot < 0 || slot >= 36 || lapisSlot < 0 || lapisSlot >= 36 || slot == lapisSlot || !world.isChunkLoaded(table)
                || !world.getBlockState(table).isOf(net.minecraft.block.Blocks.ENCHANTING_TABLE)
                || player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(table)) > 4.5 * 4.5) return null;
        ItemStack before = player.getInventory().getStack(slot).copy();
        if (before.isEmpty() || !player.getInventory().getStack(lapisSlot).isOf(net.minecraft.item.Items.LAPIS_LAZULI)) return null;
        int levels = player.experienceLevel;
        Enchanted[] enchanted = {null};
        boolean done = execute(lease, Intent.ENCHANT, table, () -> {
            Vec3d top = Vec3d.ofCenter(table).add(0, 0.3, 0);
            face(top);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND,
                    new BlockHitResult(top, Direction.UP, table, false));
            player.swingHand(Hand.MAIN_HAND);
            if (!(player.currentScreenHandler instanceof net.minecraft.screen.EnchantmentScreenHandler handler)) {
                if (player.currentScreenHandler != player.playerScreenHandler) player.closeHandledScreen();
                return;
            }
            // The table's two slots come first (the piece, the lapis), then the inventory: its three rows, then the hotbar.
            int piece = slot < 9 ? 2 + 27 + slot : 2 + slot - 9, lapis = lapisSlot < 9 ? 2 + 27 + lapisSlot : 2 + lapisSlot - 9;
            var click = net.minecraft.screen.slot.SlotActionType.PICKUP;
            handler.onSlotClick(piece, 0, click, player);
            handler.onSlotClick(0, 0, click, player);
            handler.onSlotClick(lapis, 0, click, player);
            handler.onSlotClick(1, 0, click, player);
            var registry = world.getRegistryManager().get(net.minecraft.registry.RegistryKeys.ENCHANTMENT).getIndexedEntries();
            var offers = new java.util.ArrayList<dev.kindred.core.Enchanting.Offer>();
            for (int button = 0; button < 3; button++) {
                int id = handler.enchantmentId[button];
                var hint = id < 0 ? null : registry.get(id);
                String key = hint == null ? null : hint.getKey().map(k -> k.getValue().toString()).orElse(null);
                offers.add(new dev.kindred.core.Enchanting.Offer(button, handler.enchantmentPower[button], key, handler.enchantmentLevel[button]));
            }
            Integer button = choose.apply(List.copyOf(offers));
            int pressed = button == null ? -1 : button;
            if (pressed >= 0 && !handler.onButtonClick(player, pressed)) pressed = -1;
            // Back where they were: the piece, then what lapis is left.
            handler.onSlotClick(0, 0, click, player);
            handler.onSlotClick(piece, 0, click, player);
            if (handler.getSlot(1).hasStack()) {
                handler.onSlotClick(1, 0, click, player);
                handler.onSlotClick(lapis, 0, click, player);
            }
            player.closeHandledScreen();
            enchanted[0] = new Enchanted(List.copyOf(offers), pressed, before, player.getInventory().getStack(slot).copy(), levels, player.experienceLevel);
        });
        return done ? enchanted[0] : null;
    }

    /**
     * Fills the glass bottle in hotbar slot {@code hotbarSlot} at the water at {@code water}, as a player's use click with
     * a bottle looking at water does (E-16b): one bottle becomes a water bottle. Only water within reach.
     */
    boolean fillBottle(ActionLease lease, int hotbarSlot, BlockPos water) {
        requireThread();
        var world = player.getServerWorld();
        if (hotbarSlot < 0 || hotbarSlot > 8 || !player.getInventory().getStack(hotbarSlot).isOf(net.minecraft.item.Items.GLASS_BOTTLE)) return false;
        if (!world.isChunkLoaded(water) || !world.getFluidState(water).isIn(net.minecraft.registry.tag.FluidTags.WATER)
                || !world.getFluidState(water).isStill()) return false;
        Vec3d surface = new Vec3d(water.getX() + 0.5, water.getY() + world.getFluidState(water).getHeight(world, water) - 0.05, water.getZ() + 0.5);
        if (player.getEyePos().squaredDistanceTo(surface) > 4.0 * 4.0) return false;
        return execute(lease, Intent.BREW, water, () -> {
            if (player.getInventory().selectedSlot != hotbarSlot) {
                player.clearActiveItem();
                player.getInventory().selectedSlot = hotbarSlot;
            }
            face(surface);
            player.interactionManager.interactItem(player, world, player.getMainHandStack(), Hand.MAIN_HAND);
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    /**
     * Uses the fishing rod in hotbar slot {@code hotbarSlot}, looking at {@code at}, as a player's use click does (E-05):
     * casts it there with no line out, reels it in with one.
     */
    boolean useRod(ActionLease lease, int hotbarSlot, Vec3d at) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || !player.getInventory().getStack(hotbarSlot).isOf(net.minecraft.item.Items.FISHING_ROD)) return false;
        var world = player.getServerWorld();
        return execute(lease, Intent.FISH, null, () -> {
            if (player.getInventory().selectedSlot != hotbarSlot) {
                player.clearActiveItem();
                player.getInventory().selectedSlot = hotbarSlot;
            }
            if (at != null) face(at);
            player.interactionManager.interactItem(player, world, player.getMainHandStack(), Hand.MAIN_HAND);
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    /** A brewing stand's five slots (three bottles, its ingredient, its fuel) before and after, and its brewing time after. */
    record Stand(List<ItemStack> before, List<ItemStack> after, int brewTime, int fuel) { }

    /**
     * Loads the brewing stand at {@code stand}, as a player does (E-16b): opens it with a use click; clicks the bottles
     * in the inventory slots {@code bottles} (0 to 35) one into each of its three bottle slots, one of the ingredient in
     * {@code ingredient} into its ingredient slot and, with {@code fuel} not -1, one blaze powder into its fuel slot, the
     * rest of each stack put back where it was; and shuts it. With {@code unload}, it instead takes what is in the three
     * bottle slots into the inventory. Null when the stand would not open.
     */
    Stand useStand(ActionLease lease, BlockPos stand, int[] bottles, int ingredient, int fuel, boolean unload) {
        requireThread();
        var world = player.getServerWorld();
        if (player.currentScreenHandler != player.playerScreenHandler || !player.playerScreenHandler.getCursorStack().isEmpty()) return null;
        if (!world.isChunkLoaded(stand) || !world.getBlockState(stand).isOf(net.minecraft.block.Blocks.BREWING_STAND)
                || player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(stand)) > 4.5 * 4.5) return null;
        Stand[] used = {null};
        boolean done = execute(lease, Intent.BREW, stand, () -> {
            Vec3d top = Vec3d.ofCenter(stand).add(0, 0.2, 0);
            face(top);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND,
                    new BlockHitResult(top, Direction.UP, stand, false));
            player.swingHand(Hand.MAIN_HAND);
            if (!(player.currentScreenHandler instanceof net.minecraft.screen.BrewingStandScreenHandler handler)) {
                if (player.currentScreenHandler != player.playerScreenHandler) player.closeHandledScreen();
                return;
            }
            var before = new java.util.ArrayList<ItemStack>(5);
            for (int i = 0; i < 5; i++) before.add(handler.getSlot(i).getStack().copy());
            // The stand's five slots come first, then the inventory: its three rows, then the hotbar.
            java.util.function.IntUnaryOperator index = s -> s < 9 ? 5 + 27 + s : 5 + s - 9;
            var click = net.minecraft.screen.slot.SlotActionType.PICKUP;
            if (unload) {
                for (int i = 0; i < 3; i++) if (handler.getSlot(i).hasStack()) handler.onSlotClick(i, 0, net.minecraft.screen.slot.SlotActionType.QUICK_MOVE, player);
            } else {
                for (int i = 0; i < Math.min(3, bottles.length); i++) {
                    if (handler.getSlot(i).hasStack()) continue;
                    handler.onSlotClick(index.applyAsInt(bottles[i]), 0, click, player);
                    handler.onSlotClick(i, 0, click, player);
                    if (!handler.getCursorStack().isEmpty()) handler.onSlotClick(index.applyAsInt(bottles[i]), 0, click, player);
                }
                for (int[] one : new int[][] {{ingredient, 3}, {fuel, 4}}) {
                    if (one[0] < 0 || handler.getSlot(one[1]).hasStack()) continue;
                    // The stack taken up, one of it put in with a right click, the rest put back.
                    handler.onSlotClick(index.applyAsInt(one[0]), 0, click, player);
                    handler.onSlotClick(one[1], 1, click, player);
                    if (!handler.getCursorStack().isEmpty()) handler.onSlotClick(index.applyAsInt(one[0]), 0, click, player);
                }
            }
            var after = new java.util.ArrayList<ItemStack>(5);
            for (int i = 0; i < 5; i++) after.add(handler.getSlot(i).getStack().copy());
            player.closeHandledScreen();
            int brewTime = 0, fuelLeft = 0;
            if (world.getBlockEntity(stand) instanceof net.minecraft.block.entity.BrewingStandBlockEntity entity) {
                var nbt = entity.createNbt(world.getRegistryManager());
                brewTime = nbt.getShort("BrewTime");
                fuelLeft = nbt.getByte("Fuel");
            }
            used[0] = new Stand(List.copyOf(before), List.copyOf(after), brewTime, fuelLeft);
        });
        return done ? used[0] : null;
    }

    /** A smithing table's upgrade: the piece before, and what came out into its slot after (empty when nothing did). */
    record Smithed(ItemStack before, ItemStack after) { }

    /**
     * Upgrades the piece in inventory slot {@code slot} (0 to 35) at the smithing table at {@code table}, as a player
     * does (E-16c): opens it with a use click; puts one upgrade template from {@code template}, the piece, and one of the
     * material in {@code material} into its three slots; takes what its result slot then shows back into the piece's
     * slot, which spends the template and the material; and shuts it, which gives back anything left in its slots. Null
     * when the table would not open or the piece is gone.
     */
    Smithed smith(ActionLease lease, BlockPos table, int template, int slot, int material) {
        requireThread();
        var world = player.getServerWorld();
        if (player.currentScreenHandler != player.playerScreenHandler || !player.playerScreenHandler.getCursorStack().isEmpty()) return null;
        if (slot < 0 || slot >= 36 || template < 0 || template >= 36 || material < 0 || material >= 36 || slot == template || slot == material
                || template == material || !world.isChunkLoaded(table) || !world.getBlockState(table).isOf(net.minecraft.block.Blocks.SMITHING_TABLE)
                || player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(table)) > 4.5 * 4.5) return null;
        ItemStack before = player.getInventory().getStack(slot).copy();
        if (before.isEmpty()) return null;
        Smithed[] smithed = {null};
        boolean done = execute(lease, Intent.SMITH, table, () -> {
            Vec3d top = Vec3d.ofCenter(table).add(0, 0.4, 0);
            face(top);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND,
                    new BlockHitResult(top, Direction.UP, table, false));
            player.swingHand(Hand.MAIN_HAND);
            if (!(player.currentScreenHandler instanceof net.minecraft.screen.SmithingScreenHandler handler)) {
                if (player.currentScreenHandler != player.playerScreenHandler) player.closeHandledScreen();
                return;
            }
            // Its four slots come first (the template, the piece, the material, the result), then the inventory.
            java.util.function.IntUnaryOperator index = s -> s < 9 ? 4 + 27 + s : 4 + s - 9;
            var click = net.minecraft.screen.slot.SlotActionType.PICKUP;
            int[][] puts = {{template, 0}, {slot, 1}, {material, 2}};
            for (int[] put : puts) {
                // The stack taken up, one of it put in with a right click, the rest put back.
                handler.onSlotClick(index.applyAsInt(put[0]), 0, click, player);
                handler.onSlotClick(put[1], 1, click, player);
                if (!handler.getCursorStack().isEmpty()) handler.onSlotClick(index.applyAsInt(put[0]), 0, click, player);
            }
            if (handler.getSlot(3).hasStack()) {
                handler.onSlotClick(3, 0, click, player);
                handler.onSlotClick(index.applyAsInt(slot), 0, click, player);
            }
            player.closeHandledScreen();
            smithed[0] = new Smithed(before, player.getInventory().getStack(slot).copy());
        });
        return done ? smithed[0] : null;
    }

    /** An anvil's rename: the piece before and after, the levels before and after, and what the anvil asked. */
    record Renamed(ItemStack before, ItemStack after, int levelsBefore, int levelsAfter, int cost) { }

    /**
     * Names the piece in inventory slot {@code slot} (0 to 35) {@code name} at the anvil at {@code anvil}, as a player
     * does (E-16d): opens it with a use click, clicks the piece into its first slot, types the name, takes the named
     * piece from the result and puts it back where it was, which costs the levels the anvil asks; and shuts it. Shut
     * with nothing taken, the anvil gives the piece back. Null when the anvil would not open or the piece is gone.
     */
    Renamed rename(ActionLease lease, BlockPos anvil, int slot, String name) {
        requireThread();
        var world = player.getServerWorld();
        if (player.currentScreenHandler != player.playerScreenHandler || !player.playerScreenHandler.getCursorStack().isEmpty()) return null;
        if (slot < 0 || slot >= 36 || !world.isChunkLoaded(anvil) || !world.getBlockState(anvil).isIn(net.minecraft.registry.tag.BlockTags.ANVIL)
                || player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(anvil)) > 4.5 * 4.5) return null;
        ItemStack before = player.getInventory().getStack(slot).copy();
        if (before.isEmpty()) return null;
        int levels = player.experienceLevel;
        Renamed[] renamed = {null};
        boolean done = execute(lease, Intent.RENAME, anvil, () -> {
            Vec3d top = Vec3d.ofCenter(anvil).add(0, 0.4, 0);
            face(top);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND,
                    new BlockHitResult(top, Direction.UP, anvil, false));
            player.swingHand(Hand.MAIN_HAND);
            if (!(player.currentScreenHandler instanceof net.minecraft.screen.AnvilScreenHandler handler)) {
                if (player.currentScreenHandler != player.playerScreenHandler) player.closeHandledScreen();
                return;
            }
            // The anvil's three slots come first (the piece, what goes with it, the result), then the inventory: its
            // three rows, then the hotbar.
            int index = slot < 9 ? 3 + 27 + slot : 3 + slot - 9;
            var click = net.minecraft.screen.slot.SlotActionType.PICKUP;
            handler.onSlotClick(index, 0, click, player);
            handler.onSlotClick(0, 0, click, player);
            handler.setNewItemName(name);
            int cost = handler.getLevelCost();
            if (handler.getSlot(2).hasStack() && cost > 0 && cost <= player.experienceLevel) {
                handler.onSlotClick(2, 0, click, player);
                handler.onSlotClick(index, 0, click, player);
            }
            player.closeHandledScreen();
            renamed[0] = new Renamed(before, player.getInventory().getStack(slot).copy(), levels, player.experienceLevel, cost);
        });
        return done ? renamed[0] : null;
    }

    /**
     * Opens or shuts the wooden door at {@code door} (either half) with a use click on its near side, as a player does on
     * its way through (M-01b).
     */
    boolean useDoor(ActionLease lease, BlockPos door) {
        requireThread();
        var world = player.getServerWorld();
        var state = world.getBlockState(door);
        if (!(state.getBlock() instanceof net.minecraft.block.DoorBlock block) || !block.getBlockSetType().canOpenByHand() || player.isSneaking()) return false;
        Vec3d centre = Vec3d.ofCenter(door);
        if (player.getEyePos().squaredDistanceTo(centre) > 4.5 * 4.5) return false;
        Vec3d eye = player.getEyePos();
        Direction side = Direction.getFacing(eye.x - centre.x, 0, eye.z - centre.z);
        Vec3d hit = centre.add(side.getOffsetX() * 0.4, 0, side.getOffsetZ() * 0.4);
        return execute(lease, Intent.DOOR, door, () -> {
            face(hit);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND,
                    new BlockHitResult(hit, side, door, false));
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    /**
     * Opens or shuts the fence gate at {@code gate} with a use click on its near side, as a player does (M-01a). Nothing
     * else is used: whatever the hand holds, a gate's own use comes first, and the player is never sneaking.
     */
    boolean useGate(ActionLease lease, BlockPos gate) {
        requireThread();
        var world = player.getServerWorld();
        var state = world.getBlockState(gate);
        if (!(state.getBlock() instanceof net.minecraft.block.FenceGateBlock) || player.isSneaking()) return false;
        Vec3d centre = Vec3d.ofCenter(gate);
        if (player.getEyePos().squaredDistanceTo(centre) > 4.5 * 4.5) return false;
        Vec3d eye = player.getEyePos();
        Direction side = Direction.getFacing(eye.x - centre.x, 0, eye.z - centre.z);
        Vec3d hit = centre.add(side.getOffsetX() * 0.5, 0, side.getOffsetZ() * 0.5);
        return execute(lease, Intent.GATE, gate, () -> {
            face(hit);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND,
                    new BlockHitResult(hit, side, gate, false));
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    /**
     * Draws the bow in {@code hotbarSlot} along {@code yaw} and {@code pitch}, as a player holds the use key (E-39b):
     * vanilla draws only with an arrow carried, and the draw strengthens for a second.
     */
    boolean drawBow(ActionLease lease, int hotbarSlot, float yaw, float pitch) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || !player.getInventory().getStack(hotbarSlot).isOf(net.minecraft.item.Items.BOW)) return false;
        return execute(lease, Intent.SHOOT, null, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            look(yaw, pitch);
            player.interactionManager.interactItem(player, player.getServerWorld(), player.getMainHandStack(), Hand.MAIN_HAND);
        });
    }

    /**
     * Turns the head to {@code yaw} and {@code pitch} where it stands, as a player moves its view while it waits (E-33a).
     * The caller eases the turn; this only sets it, under the task's lease.
     */
    boolean glance(ActionLease lease, float yaw, float pitch) {
        requireThread();
        if (!Float.isFinite(yaw) || !Float.isFinite(pitch)) throw new IllegalArgumentException("Invalid look");
        return execute(lease, Intent.LOOK, null, () -> {
            player.setYaw(yaw);
            player.setHeadYaw(yaw);
            player.setPitch(Math.clamp(pitch, -90f, 90f));
        });
    }

    /** Keeps the drawn bow on a target that moves: the aim follows it. */
    boolean aimBow(ActionLease lease, float yaw, float pitch) {
        requireThread();
        return execute(lease, Intent.SHOOT, null, () -> look(yaw, pitch));
    }

    /** Looses the drawn arrow along the aim, as a player lets go of the use key. */
    boolean looseBow(ActionLease lease) {
        requireThread();
        if (!player.isUsingItem() || !player.getActiveItem().isOf(net.minecraft.item.Items.BOW)) return false;
        return execute(lease, Intent.SHOOT, null, player::stopUsingItem);
    }

    private void look(float yaw, float pitch) {
        player.setYaw(yaw);
        player.setHeadYaw(yaw);
        player.setBodyYaw(yaw);
        player.setPitch(pitch);
    }

    /** The boat the body sits in, if it is in one. */
    Optional<BoatEntity> boat() {
        requireThread();
        return player.getVehicle() instanceof BoatEntity boat ? Optional.of(boat) : Optional.empty();
    }

    /**
     * Puts the boat in {@code hotbarSlot} on the water at {@code water}, as a player does: looking at the water's surface
     * and using the item, which places it where the look meets the water. Vanilla spends the item.
     */
    boolean launchBoat(ActionLease lease, int hotbarSlot, BlockPos water) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || player.hasVehicle()) return false;
        Vec3d surface = new Vec3d(water.getX() + 0.5, water.getY() + 0.9, water.getZ() + 0.5);
        if (player.getEyePos().distanceTo(surface) > 4.0) return false;
        return execute(lease, Intent.BOAT, water, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            face(surface);
            player.interactionManager.interactItem(player, player.getServerWorld(), player.getMainHandStack(), Hand.MAIN_HAND);
        });
    }

    /**
     * Puts the boat in {@code hotbarSlot} down on top of the block {@code ground}, as a player puts one down on land:
     * looking at the block's top and using the item (E-45e: just beside a villager, which the boat then takes up).
     */
    boolean placeBoat(ActionLease lease, int hotbarSlot, BlockPos ground) {
        return placeBoat(lease, hotbarSlot, ground, null);
    }

    /** As {@link #placeBoat(ActionLease, int, BlockPos)}, looking at {@code at} on the block's top (its middle if null): the boat goes where the look meets it. */
    boolean placeBoat(ActionLease lease, int hotbarSlot, BlockPos ground, Vec3d at) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || player.hasVehicle()) return false;
        Vec3d top = at != null ? at : new Vec3d(ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() + 0.5);
        if (!new net.minecraft.util.math.Box(ground).expand(1.0E-4).contains(top) || player.getEyePos().distanceTo(top) > 4.0) return false;
        return execute(lease, Intent.BOAT, ground, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            face(top);
            player.interactionManager.interactItem(player, player.getServerWorld(), player.getMainHandStack(), Hand.MAIN_HAND);
        });
    }

    /** Into {@code boat}, as a player clicks on one within reach. */
    boolean board(ActionLease lease, BoatEntity boat) {
        requireThread();
        // Reach as the server allows a player's click on an entity: to its box, within interaction range.
        if (boat == null || !boat.isAlive() || player.hasVehicle() || !player.canInteractWithEntity(boat, 0)) return false;
        boolean[] boarded = {false};
        boolean done = execute(lease, Intent.BOAT, boat.getBlockPos(), () -> {
            face(boat.getPos());
            boarded[0] = player.interact(boat, Hand.MAIN_HAND).isAccepted() && player.getVehicle() == boat;
        });
        return done && boarded[0];
    }

    /**
     * Onto {@code horse} with the empty hand in {@code emptySlot}, as a player's use click on one does (M-01a): vanilla
     * seats it. An untamed one bucks it off before long, a little tamer each time, until it bonds with it. Only within
     * the reach the server allows a player's click.
     */
    boolean mount(ActionLease lease, int emptySlot, net.minecraft.entity.passive.AbstractHorseEntity horse) {
        requireThread();
        if (emptySlot < 0 || emptySlot > 8 || horse == null || !horse.isAlive() || horse.isBaby() || player.hasVehicle()
                || !player.getInventory().getStack(emptySlot).isEmpty() || !player.canInteractWithEntity(horse, 0)) return false;
        boolean[] on = {false};
        boolean done = execute(lease, Intent.RIDE, horse.getBlockPos(), () -> {
            if (player.getInventory().selectedSlot != emptySlot) {
                player.clearActiveItem();
                player.getInventory().selectedSlot = emptySlot;
            }
            face(horse.getBoundingBox().getCenter());
            on[0] = player.interact(horse, Hand.MAIN_HAND).isAccepted() && player.getVehicle() == horse;
            player.swingHand(Hand.MAIN_HAND);
        });
        return done && on[0];
    }

    /**
     * Saddles {@code horse} with the saddle in {@code hotbarSlot}, as a player's use click with one does (M-01a): vanilla
     * takes the saddle onto a tamed horse that has none.
     */
    boolean saddle(ActionLease lease, int hotbarSlot, net.minecraft.entity.passive.AbstractHorseEntity horse) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || horse == null || !horse.isAlive() || player.hasVehicle()
                || !player.getInventory().getStack(hotbarSlot).isOf(net.minecraft.item.Items.SADDLE) || !player.canInteractWithEntity(horse, 0)) return false;
        return execute(lease, Intent.RIDE, horse.getBlockPos(), () -> {
            if (player.getInventory().selectedSlot != hotbarSlot) {
                player.clearActiveItem();
                player.getInventory().selectedSlot = hotbarSlot;
            }
            face(horse.getBoundingBox().getCenter());
            player.interact(horse, Hand.MAIN_HAND);
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    /** Off the horse it rides, as a player's sneak gets it off (M-01a). */
    boolean dismount(ActionLease lease) {
        requireThread();
        if (!(player.getVehicle() instanceof net.minecraft.entity.passive.AbstractHorseEntity horse)) return false;
        return execute(lease, Intent.RIDE, horse.getBlockPos(), () -> {
            forward = sideways = 0;
            jump = sprint = false;
            player.applyInput(0, 0);
            player.stopRiding();
        });
    }

    /** The paddles: forward and either way, held until changed or halted. Looks where the boat heads. */
    boolean row(ActionLease lease, boolean ahead, boolean left, boolean right) {
        requireThread();
        if (!(player.getVehicle() instanceof BoatEntity boat)) return false;
        return execute(lease, Intent.MOVE, null, () -> {
            rowForward = ahead;
            rowLeft = left;
            rowRight = right;
            boat.setInputs(left, right, ahead, false);
            player.setYaw(boat.getYaw());
            player.setHeadYaw(boat.getYaw());
            player.setPitch(10f);
        });
    }

    /**
     * Out of the boat, as a player sneaks to get out, looking along {@code yaw}: vanilla sets a rider down on the side
     * it faces when there is dry ground there, beside the boat on its next tick.
     */
    boolean leaveBoat(ActionLease lease, float yaw) {
        requireThread();
        if (!(player.getVehicle() instanceof BoatEntity boat) || !Float.isFinite(yaw)) return false;
        return execute(lease, Intent.BOAT, boat.getBlockPos(), () -> {
            rowForward = rowLeft = rowRight = false;
            boat.setInputs(false, false, false, false);
            player.setYaw(yaw);
            player.setHeadYaw(yaw);
            player.setSneaking(true);
        });
    }

    /**
     * Puts the minecart in {@code hotbarSlot} on the rail at {@code rail}, as a player does: looking at the rail and
     * using the item on it (E-45e). Vanilla spends the item and sets the cart on the rail.
     */
    boolean placeCart(ActionLease lease, int hotbarSlot, BlockPos rail) {
        requireThread();
        if (hotbarSlot < 0 || hotbarSlot > 8 || player.hasVehicle()) return false;
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(rail) || !world.getBlockState(rail).isIn(net.minecraft.registry.tag.BlockTags.RAILS)) return false;
        if (!(player.getInventory().getStack(hotbarSlot).getItem() instanceof net.minecraft.item.MinecartItem)) return false;
        Vec3d top = new Vec3d(rail.getX() + 0.5, rail.getY() + 0.1, rail.getZ() + 0.5);
        if (player.getEyePos().distanceTo(top) > 4.5) return false;
        return execute(lease, Intent.CART, rail, () -> {
            player.getInventory().selectedSlot = hotbarSlot;
            face(top);
            player.interactionManager.interactBlock(player, world, player.getMainHandStack(), Hand.MAIN_HAND,
                    new BlockHitResult(top, Direction.UP, rail, false));
        });
    }

    /** One hit on a minecart within reach, as a player breaks one to take it back; a rider in it is set down (E-45e). */
    boolean strikeCart(ActionLease lease, net.minecraft.entity.vehicle.AbstractMinecartEntity cart) {
        requireThread();
        if (cart == null || !cart.isAlive() || player.hasVehicle() || !player.canInteractWithEntity(cart, 0)) return false;
        return execute(lease, Intent.CART, cart.getBlockPos(), () -> {
            face(cart.getPos().add(0, 0.3, 0));
            player.attack(cart);
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    /** One hit on an empty boat within reach, as a player breaks one to take it back. */
    boolean strikeBoat(ActionLease lease, BoatEntity boat) {
        return strikeBoat(lease, boat, false);
    }

    /** As {@link #strikeBoat(ActionLease, BoatEntity)}, a boat that holds a mob too: broken, it sets the mob down where it sat. */
    boolean strikeBoat(ActionLease lease, BoatEntity boat, boolean ridden) {
        requireThread();
        if (boat == null || !boat.isAlive() || !ridden && boat.hasPassengers() || player.hasVehicle() || !player.canInteractWithEntity(boat, 0)) return false;
        return execute(lease, Intent.ATTACK, boat.getBlockPos(), () -> {
            face(boat.getPos().add(0, 0.3, 0));
            player.attack(boat);
            player.swingHand(Hand.MAIN_HAND);
        });
    }

    private void face(Vec3d at) {
        Vec3d eye = player.getEyePos();
        double dx = at.x - eye.x, dy = at.y - eye.y, dz = at.z - eye.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        player.setYaw(yaw);
        player.setHeadYaw(yaw);
        player.setPitch(pitch);
    }

    boolean miningEligible(BlockPos target) { requireThread(); return player.isAlive() && canMine(target); }

    /** Whether survival mining of {@code target} is still in progress (not aborted or finished). */
    boolean miningActive(BlockPos target) { requireThread(); return target.equals(miningTarget); }

    boolean applyChestMove(ActionLease lease, BlockPos chestPos, ChestOrganizationPolicy.ChestSlotMove move) {
        requireThread();
        if (move == null || chestPos == null) return false;
        var world = player.getServerWorld();
        if (!world.isChunkLoaded(chestPos)) return false;
        BlockEntity entity = world.getBlockEntity(chestPos);
        if (!(entity instanceof Inventory container) || !seesBlock(chestPos)) return false;
        int from = move.fromSlot();
        int to = move.toSlot();
        if (from < 0 || from >= container.size() || to < 0 || to >= container.size() || from == to) return false;
        return execute(lease, Intent.CHEST_ORGANIZE, chestPos, () -> {
            var src = container.getStack(from);
            var dst = container.getStack(to);
            if (move.kind() == ChestOrganizationPolicy.ChestSlotMove.Kind.MERGE_PARTIAL_STACK) {
                if (src.isEmpty() || dst.isEmpty() || !ItemStack.areItemsAndComponentsEqual(src, dst)) return;
                int space = dst.getMaxCount() - dst.getCount();
                int transfer = Math.min(space, src.getCount());
                if (transfer <= 0) return;
                dst.increment(transfer);
                src.decrement(transfer);
                container.setStack(to, dst);
                container.setStack(from, src.isEmpty() ? ItemStack.EMPTY : src);
            } else {
                container.setStack(from, dst);
                container.setStack(to, src);
            }
            container.markDirty();
            entity.markDirty();
        });
    }

    boolean tossTowardPlayer(ActionLease lease, int inventorySlot, int count, ServerPlayerEntity recipient) {
        requireThread();
        if (recipient == null || inventorySlot < 0 || inventorySlot >= 36 || count <= 0) return false;
        if (player.squaredDistanceTo(recipient) > 16.0) return false;
        var stack = player.getInventory().getStack(inventorySlot);
        if (stack.isEmpty() || stack.getCount() < count) return false;
        // A hunt's tracking compass is kept: set down, it is not replaced (M-06k2), and a person would know to keep it.
        if (HuntCompass.handed(stack)) return false;
        return execute(lease, Intent.TOSS, null, () -> {
            ItemStack live = player.getInventory().getStack(inventorySlot);
            if (live.isEmpty() || live.getCount() < count) return;
            ItemStack gift = live.split(count);
            // Thrown to land just past their feet, whichever way the player faces (E-22b). The stack was looked
            // up by its thrower, which a drop that keeps no owner never has: every toss flew where the player faced, two
            // blocks or so, and a delivery to an AI player failed whenever that was not at the receiver's feet. Never inside
            // the thrower's own reach either, where it would pick its gift straight back up: a hand-over walks up close.
            var item = player.dropItem(gift, false, false);
            if (item == null) return;
            double dx = recipient.getX() - player.getX(), dz = recipient.getZ() - player.getZ();
            double flat = Math.hypot(dx, dz);
            if (flat < 1.0E-3) return;
            double speed = Math.min(TOSS_MOST, Math.max(flat + TOSS_PAST, TOSS_CLEAR) / TOSS_CARRY);
            item.setVelocity(dx / flat * speed, TOSS_LIFT, dz / flat * speed);
            giftsLeft.tossed(item, count, recipient);
        });
    }

    /**
     * How far a tossed stack goes for each unit of speed, from eye height with {@link #TOSS_LIFT} up, its slide over stone
     * included: measured in the game (a stack thrown at 0.227 came to rest 3.0 blocks off). A toss to someone {@code d}
     * blocks off is thrown at {@code d / TOSS_CARRY}.
     */
    static final double TOSS_CARRY = 13.2;
    /**
     * How far past the receiver's feet a toss lands, and the least it travels: a player picks up what is within a block
     * of its body (about 1.4 blocks from its middle), so a stack 0.6 past the receiver is in their reach, and one 1.6
     * from the thrower out of its own. Past rather than short: a hand-over walks up close, and a stack short of the
     * receiver was in the thrower's reach as it stepped on (the team hand-over fixture, 2 of 2 runs so).
     */
    static final double TOSS_PAST = 0.6, TOSS_CLEAR = 1.6;
    /** The toss's upward speed, as a player's own throw. */
    static final double TOSS_LIFT = 0.2;
    /** The fastest toss: about four and a half blocks, a little beyond the four a toss reaches. */
    static final double TOSS_MOST = 0.35;

    /** Drops owned items at the player's feet the way a person presses Q; the items stay in the world. */
    boolean discard(ActionLease lease, int inventorySlot, int count) {
        requireThread();
        if (inventorySlot < 0 || inventorySlot >= 36 || count <= 0) return false;
        var stack = player.getInventory().getStack(inventorySlot);
        if (stack.isEmpty() || stack.getCount() < count) return false;
        if (HuntCompass.handed(stack)) return false; // Kept (M-06k2), as above.
        return execute(lease, Intent.TOSS, null, () -> {
            ItemStack live = player.getInventory().getStack(inventorySlot);
            if (live.isEmpty() || live.getCount() < count) return;
            // Throw it behind, away from the way the player is heading, so it is not walked straight back over.
            player.setYaw(player.getYaw() + 180);
            player.setPitch(0);
            player.dropItem(live.split(count), false, false);
        });
    }

    private boolean execute(ActionLease lease, Intent intent, BlockPos target, Runnable action) {
        requireThread();
        // In adventure (a build battle's vote) it may only walk: a place or a break begun in creative does not finish.
        if (player.interactionManager.getGameMode() == GameMode.ADVENTURE && intent != Intent.MOVE) return false;
        return current(lease) && gate.permits(lease, intent, target)
                && arbiter.executeIfCurrent(lease, () -> {
                    releaseEdgeHold(); // F-25c6n5c: the next skill acts; the crouch kept at the edge is its to keep or not.
                    action.run();
                });
    }

    private boolean current(ActionLease lease) {
        var mode = player.interactionManager.getGameMode();
        return lease != null && Objects.equals(controls, lease) && arbiter != null
                && arbiter.isCurrent(lease) && player.isAlive() && !player.isRemoved()
                && (mode == GameMode.SURVIVAL || mode == GameMode.CREATIVE && creativeAllowed || mode == GameMode.ADVENTURE && adventureAllowed);
    }

    /**
     * Whether the body may act in adventure mode: only while the runtime has it vote in a build battle (M-04), and then
     * only to walk the arena to each build ({@link #execute} refuses anything else in adventure).
     */
    void allowAdventure(boolean allowed) { requireThread(); adventureAllowed = allowed; }

    /**
     * Whether the body may act in creative: only while the runtime has it build in a build battle (M-04a), the one mode
     * where blocks are free. Otherwise controls work in survival alone.
     */
    void allowCreative(boolean allowed) { requireThread(); creativeAllowed = allowed; }

    /**
     * Why {@code target} cannot be mined from where it stands, for the refusal's message, or null when it can: out of
     * reach, not the player's to change, nothing there, unbreakable, or out of sight, then naming the block the eyes'
     * line to its middle meets first. On #148's CI (run 42843095037) a hideout's builder had a break refused "out of reach
     * or not visible" from every spot the plan gave it, and waited to the end of its ticks; which it was could not be told
     * (F-22c56's diagnostics).
     */
    String miningRefusal(BlockPos target) {
        requireThread();
        ServerWorld world = player.getServerWorld();
        if (!player.isAlive()) return "the player is dead";
        if (!world.isChunkLoaded(target)) return "its chunk is not loaded";
        if (!world.getWorldBorder().contains(target)) return "outside the world border";
        if (!player.canInteractWithBlockAt(target, 0)) {
            return String.format(java.util.Locale.ROOT, "out of reach, %.2f from the eyes", Math.sqrt(new net.minecraft.util.math.Box(target).squaredMagnitude(player.getEyePos())));
        }
        if (!world.canPlayerModifyAt(player, target)) return "not the player's to change there";
        BlockState state = world.getBlockState(target);
        if (state.isAir()) return "nothing there";
        if (state.getHardness(world, target) < 0) return "unbreakable";
        if (aimPoint(target) != null) return null;
        BlockHitResult hit = world.raycast(new RaycastContext(player.getEyePos(), Vec3d.ofCenter(target), RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE, player));
        return "out of sight from " + player.getBlockPos().toShortString() + ": the line to its middle meets "
                + (hit.getType() == HitResult.Type.BLOCK ? world.getBlockState(hit.getBlockPos()) + " at " + hit.getBlockPos().toShortString() : "nothing");
    }

    /**
     * The first block the eyes' line to {@code target}'s middle meets, or null when it meets {@code target} itself or nothing:
     * what stands in the way of seeing it, as {@link #miningRefusal} names it (F-25c4di1k).
     */
    BlockPos firstOnLine(BlockPos target) {
        requireThread();
        ServerWorld world = player.getServerWorld();
        if (!world.isChunkLoaded(target)) return null;
        BlockHitResult hit = world.raycast(new RaycastContext(player.getEyePos(), Vec3d.ofCenter(target), RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && !hit.getBlockPos().equals(target) ? hit.getBlockPos().toImmutable() : null;
    }

    /**
     * Whether the eyes see some part of a block it means to open or use: a furnace or a chest behind a wall is not used,
     * however close (E-75a).
     */
    boolean seesBlock(BlockPos target) {
        requireThread();
        return seen(player.getServerWorld(), player.getEyePos(), target, net.minecraft.block.ShapeContext.of(player));
    }

    /**
     * Whether some part of {@code target} is seen from {@code eyes}: points over its own shape, on the faces turned that
     * way, so that a chest's edge past a corner counts; a double chest by either of its halves, as one click opens both.
     */
    static boolean seen(ServerWorld world, Vec3d eyes, BlockPos target, net.minecraft.block.ShapeContext shapes) {
        if (!world.isChunkLoaded(target)) return false;
        if (seenAlone(world, eyes, target, shapes)) return true;
        BlockState state = world.getBlockState(target);
        if (!(state.getBlock() instanceof net.minecraft.block.ChestBlock)
                || state.get(net.minecraft.block.ChestBlock.CHEST_TYPE) == net.minecraft.block.enums.ChestType.SINGLE) return false;
        BlockPos other = target.offset(net.minecraft.block.ChestBlock.getFacing(state));
        return world.isChunkLoaded(other) && world.getBlockState(other).isOf(state.getBlock()) && seenAlone(world, eyes, other, shapes);
    }

    private static boolean seenAlone(ServerWorld world, Vec3d eyes, BlockPos target, net.minecraft.block.ShapeContext shapes) {
        var shape = world.getBlockState(target).getOutlineShape(world, target);
        if (shape.isEmpty()) return false;
        var box = shape.getBoundingBox().offset(target);
        Vec3d middle = box.getCenter();
        if (meets(world, eyes, middle, target, shapes)) return true;
        double[] half = {box.getLengthX() / 2, box.getLengthY() / 2, box.getLengthZ() / 2};
        for (Direction face : Direction.values()) {
            int axis = face.getAxis().ordinal();
            int out = face.getDirection().offset();
            double[] at = {middle.x, middle.y, middle.z};
            double[] from = {eyes.x, eyes.y, eyes.z};
            // Just inside the face, and only a face the eyes are in front of.
            if ((from[axis] - (at[axis] + out * half[axis])) * out <= 0) continue;
            at[axis] += out * (half[axis] - 0.01);
            int u = (axis + 1) % 3, v = (axis + 2) % 3;
            for (double a : new double[]{0, -0.8, 0.8}) for (double b : new double[]{0, -0.8, 0.8}) {
                double[] point = at.clone();
                point[u] += a * half[u];
                point[v] += b * half[v];
                if (meets(world, eyes, new Vec3d(point[0], point[1], point[2]), target, shapes)) return true;
            }
        }
        return false;
    }

    private static boolean meets(ServerWorld world, Vec3d eyes, Vec3d point, BlockPos target, net.minecraft.block.ShapeContext shapes) {
        var hit = world.raycast(new RaycastContext(eyes, point, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, shapes));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(target);
    }

    private boolean canMine(BlockPos target) {
        ServerWorld world = player.getServerWorld();
        if (!world.isChunkLoaded(target) || !world.getWorldBorder().contains(target)
                || !player.canInteractWithBlockAt(target, 0) || !world.canPlayerModifyAt(player, target)
                || world.getBlockState(target).isAir()
                || world.getBlockState(target).getHardness(world, target) < 0) return false;
        return aimPoint(target) != null;
    }

    /**
     * Where the eyes can see {@code target}: its centre, or else the middle of a face turned toward the player, as
     * a player aims at whatever part of a block shows. A block seen past a corner, its centre hidden behind a
     * neighbour, is still in view (live sky-island run 1 wrote off a whole outcrop it stood diagonally beside).
     */
    private Vec3d aimPoint(BlockPos target) {
        ServerWorld world = player.getServerWorld();
        Vec3d eye = player.getEyePos();
        Vec3d center = Vec3d.ofCenter(target);
        if (sees(world, eye, center, target)) return center;
        // A block lower than its cell (a rail, a carpet, a pressure plate): the middle of its own shape, which a look at
        // the cell's middle passes over (E-45e: a rail was never seen to be taken up).
        var shape = world.getBlockState(target).getOutlineShape(world, target);
        if (!shape.isEmpty()) {
            var box = shape.getBoundingBox();
            Vec3d middle = new Vec3d(target.getX() + (box.minX + box.maxX) / 2, target.getY() + (box.minY + box.maxY) / 2,
                    target.getZ() + (box.minZ + box.maxZ) / 2);
            if (sees(world, eye, middle, target)) return middle;
        }
        for (Direction face : Direction.values()) {
            Vec3d point = center.add(face.getOffsetX() * 0.45, face.getOffsetY() * 0.45, face.getOffsetZ() * 0.45);
            if (point.subtract(eye).dotProduct(Vec3d.of(face.getVector())) >= 0) continue; // Faces away from the eyes.
            if (sees(world, eye, point, target)) return point;
        }
        return null;
    }

    private boolean sees(ServerWorld world, Vec3d eye, Vec3d point, BlockPos target) {
        BlockHitResult hit = world.raycast(new RaycastContext(eye, point, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(target);
    }

    void faceBlock(BlockPos target) {
        requireThread();
        Vec3d eye = player.getEyePos();
        Vec3d aim = player.getServerWorld().isChunkLoaded(target) ? aimPoint(target) : null;
        Vec3d center = aim != null ? aim : Vec3d.ofCenter(target);
        Vec3d delta = center.subtract(eye);
        double horiz = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horiz));
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        player.setYaw(yaw);
        player.setPitch(pitch);
    }

    /** Runs immediately before native interactionManager.update and player physics/item use. */
    private void beforeTick() {
        requireThread();
        if (connected && connection != null && !connection.open) disconnect();
        if (arbiter != null) arbiter.tick();
        giftsLeft.tick();
        ticksRun++;
        turn();
        if (!current(controls)
                || ((forward != 0 || sideways != 0 || jump || sprint || rowForward || rowLeft || rowRight) && !gate.permits(controls, Intent.MOVE, null))
                || (player.isUsingItem() && !gate.permits(controls, Intent.EAT, null) && !gate.permits(controls, Intent.BLOCK, null)
                    && !gate.permits(controls, Intent.SHOOT, null))
                || (miningTarget != null && (!gate.permits(controls, Intent.MINE, miningTarget)
                    || !canMine(miningTarget) || player.getWorld().getBlockState(miningTarget) != miningState))) {
            if (controls != null && arbiter != null) {
                if (current(controls)) KindredMod.LOGGER.debug("{} controls revoked: move={} use={} mineGate={} canMine={} sameState={}",
                        identity.displayName(),
                        (forward != 0 || sideways != 0 || jump || sprint) && !gate.permits(controls, Intent.MOVE, null),
                        player.isUsingItem(), miningTarget != null && gate.permits(controls, Intent.MINE, miningTarget),
                        miningTarget != null && canMine(miningTarget),
                        miningTarget != null && player.getWorld().getBlockState(miningTarget) == miningState);
                arbiter.cancel(controls);
            }
            haltControls(true);
            controls = null;
        }
        if (edgeHold) {
            if (EdgeCrouchHold.stillHeld(player.isAlive(), player.isOnGround())) player.setSneaking(true);
            else releaseEdgeHold();
        }
        // As a client does: an item in use (a raised shield, food being eaten) slows walking to a fifth, and no sprint; a
        // held sneak slows it to three tenths (E-71a), and is set again each tick it is held.
        if (sneak) player.setSneaking(true);
        crouchOnHotFloor();
        boolean sneak = this.sneak || hotCrouch;
        float pace = player.isUsingItem() ? 0.2f : sneak ? 0.3f : 1.0f;
        player.applyInput(forward * pace, sideways * pace);
        if (diving && sneak && player.isTouchingWater()) player.setVelocity(player.getVelocity().add(0, -DIVE_PUSH, 0));
        player.setJumping(jump);
        player.setSprinting(sprint && !sneak && !player.isUsingItem() && player.getHungerManager().getFoodLevel() > 6);
        if (player.getVehicle() instanceof BoatEntity boat) boat.setInputs(rowLeft, rowRight, rowForward, false);
    }

    /** Crouching because its floor is magma with no cell beside it to step to (F-25c6n15). */
    private boolean hotCrouch;
    static final float HOT_RUN_HEALTH = 10;

    /**
     * On a hot floor with no cell beside it to step to it crouches, where magma does it no harm (F-25c6n15), until it is off it. It stands up to jump, and to walk off
     * an edge it is steered over: crouched, a player does not step down, and would stand at that edge for good.
     *
     * Not under fire: crouched it walks at three tenths, so the 16 blocks its way may be take about 12 seconds in the shooter's sight. Upright they take under four and cost it
     * some seven health. So with a shooter it sees, and more than {@value #HOT_RUN_HEALTH} health, it walks upright; with less the floor itself would kill it, and it crouches.
     */
    private void crouchOnHotFloor() {
        boolean crouch = !jump && player.isAlive() && player.isOnGround() && PlayerRuntime.hotFloorHeld(player) && !steeredOffAnEdge()
                && !((forward != 0 || sideways != 0) && player.getHealth() > HOT_RUN_HEALTH && PlayerRuntime.shooterSeen(player));
        if (crouch) player.setSneaking(true);
        else if (hotCrouch && !sneak && !edgeHold) player.setSneaking(false);
        hotCrouch = crouch;
    }

    /** Whether the way it is steered now goes over an edge that a crouch would keep it from, as vanilla's edge rule tries a step. */
    private boolean steeredOffAnEdge() {
        if (forward == 0 && sideways == 0) return false;
        double yaw = Math.toRadians(player.getYaw());
        double dx = -Math.sin(yaw) * forward + Math.cos(yaw) * sideways, dz = Math.cos(yaw) * forward + Math.sin(yaw) * sideways, length = Math.hypot(dx, dz);
        return length > 1e-6 && player.getWorld().isSpaceEmpty(player, player.getBoundingBox().offset(dx / length * EdgeCrouchHold.REACH, -player.getStepHeight(), dz / length * EdgeCrouchHold.REACH));
    }

    /** F-25c6n5c: lets go of a crouch kept at an edge. */
    private void releaseEdgeHold() {
        if (!edgeHold) return;
        edgeHold = false;
        if (!sneak) player.setSneaking(false);
    }

    /**
     * F-25c6n5c: whether its feet are at an open edge: a step of {@link EdgeCrouchHold#REACH} past its box's side, a step
     * high down, meets nothing to stand on in some horizontal direction, as vanilla's edge rule tries a step.
     */
    private boolean openEdge() {
        var box = player.getBoundingBox();
        double down = -player.getStepHeight();
        for (Direction d : Direction.Type.HORIZONTAL) {
            if (player.getWorld().isSpaceEmpty(player, box.offset(d.getOffsetX() * EdgeCrouchHold.REACH, down,
                    d.getOffsetZ() * EdgeCrouchHold.REACH))) return true;
        }
        return false;
    }

    private void afterTick() {
        if (miningTarget == null) return;
        BlockPos target = miningTarget;
        // Vanilla client-equivalent progress; the server interaction manager verifies the break/tool/drop.
        if (player.getWorld().getBlockState(target) != miningState) { abortMining(); return; }
        miningProgress += miningState.calcBlockBreakingDelta(player, player.getWorld(), target);
        // A client swings on every tick it digs (E-75a), which also keeps the attack's charge down while it does.
        player.swingHand(Hand.MAIN_HAND);
        if (miningProgress >= 1 && canMine(target)) {
            execute(controls, Intent.MINE, target, () -> player.interactionManager.processBlockBreakingAction(
                    target, Action.STOP_DESTROY_BLOCK, Direction.UP, player.getWorld().getTopY(), 0));
            abortMining();
        }
    }

    private void haltControls() { haltControls(false); }

    /**
     * Lets go of every input. With {@code mayHoldEdge} (a cancel, a revocation, a skill's stop, the next lease's start),
     * after the bridge's crouch walk at an open edge, the crouch alone is kept (F-25c6n5c): no input is applied under it.
     * A spawn, respawn, death, load or disconnect lets go of everything.
     */
    private void haltControls(boolean mayHoldEdge) {
        boolean steered = crouchSteered || edgeHold;
        // The edge is looked for only after the bridge's crouch walk, so no other halt pays for it.
        boolean hold = mayHoldEdge && steered && EdgeCrouchHold.keeps(steered, player.isAlive(), player.isOnGround(), openEdge());
        if (hold && !edgeHold) {
            KindredMod.LOGGER.info("{} F-25c6n5c: kept the crouch at an open edge as its bridge stopped, at {}",
                    identity.displayName(), player.getBlockPos().toShortString());
        }
        crouchSteered = false;
        forward = sideways = 0;
        jump = sprint = false;
        if (hold) {
            edgeHold = true;
            player.setSneaking(true);
        } else {
            if (sneak || edgeHold) player.setSneaking(false);
            edgeHold = false;
        }
        sneak = diving = false;
        rowForward = rowLeft = rowRight = false;
        if (player.getVehicle() instanceof BoatEntity boat) boat.setInputs(false, false, false, false);
        player.applyInput(0, 0);
        player.setJumping(false);
        player.setSprinting(false);
        player.clearActiveItem();
        abortMining();
    }

    private void abortMining() {
        if (miningTarget == null) return;
        BlockPos old = miningTarget;
        miningTarget = null;
        miningState = null;
        miningProgress = 0;
        player.interactionManager.processBlockBreakingAction(old, Action.ABORT_DESTROY_BLOCK,
                Direction.UP, player.getWorld().getTopY(), 0);
    }

    private void requireThread() {
        if (!player.server.isOnThread()) throw new IllegalStateException("Native body access requires the server thread");
    }

    // ----- E-71f's first step: what this body would hear (diagnostic only) -----

    /**
     * A sound-carrying packet the server sent this body's connection: which packet, the sound (or the world event's id),
     * its category, where it was played from, its volume and pitch, and the tick. Nothing acts on it.
     */
    record Heard(String packet, String sound, String category, double x, double y, double z, float volume, float pitch, long tick) { }

    /** The last {@link #HEARD_KEPT} heard while a fixture listens; null while nobody does (the default). */
    private java.util.ArrayDeque<Heard> heard;
    static final int HEARD_KEPT = 512;

    /** A fixture listens for what reaches this body's connection, from now on, or stops; off by default. Server thread. */
    void listenForTest(boolean on) {
        requireThread();
        heard = on ? new java.util.ArrayDeque<>() : null;
    }

    /**
     * E-71f: what it has heard and not yet thought about (kind, bearing from where it faced, a near/mid/far band), the
     * newest {@link dev.kindred.core.hearing.Earshot#CAPACITY}; filled as sounds reach its connection and by the
     * client's own rule for lava and water ({@link NativeAmbience}). Server thread only.
     */
    private final dev.kindred.core.hearing.Earshot earshot = new dev.kindred.core.hearing.Earshot();

    /** Everything heard since the last drain (the observation builder's), oldest first. Server thread. */
    List<dev.kindred.core.hearing.HeardSound> drainHeard() {
        requireThread();
        return earshot.drain();
    }

    /** Forgets what is heard and not yet drained (a stop). Server thread. */
    void clearHeard() {
        requireThread();
        earshot.clear();
    }

    /** A sound made by the client's own rule (lava, water), heard as any other. Server thread. */
    void hearAmbient(dev.kindred.core.hearing.HeardSound sound) {
        requireThread();
        earshot.offer(sound);
    }

    /** What it heard since a fixture started listening, oldest first. Server thread. */
    List<Heard> heardForTest() {
        requireThread();
        return heard == null ? List.of() : List.copyOf(heard);
    }

    private void heardPacket(Packet<?> packet) {
        if (packet instanceof net.minecraft.network.packet.s2c.play.BundleS2CPacket bundle) {
            for (var inner : bundle.getPackets()) heardPacket(inner);
            return;
        }
        long tick = player.server.getTicks();
        Heard h = switch (packet) {
            case net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket p -> new Heard("sound", soundId(p.getSound()), p.getCategory().getName(),
                    p.getX(), p.getY(), p.getZ(), p.getVolume(), p.getPitch(), tick);
            case net.minecraft.network.packet.s2c.play.PlaySoundFromEntityS2CPacket p -> {
                var from = player.getServerWorld().getEntityById(p.getEntityId());
                yield new Heard("sound from entity", soundId(p.getSound()), p.getCategory().getName(),
                        from == null ? Double.NaN : from.getX(), from == null ? Double.NaN : from.getY(), from == null ? Double.NaN : from.getZ(),
                        p.getVolume(), p.getPitch(), tick);
            }
            case net.minecraft.network.packet.s2c.play.WorldEventS2CPacket p -> new Heard("world event", String.valueOf(p.getEventId()),
                    p.isGlobal() ? "global" : "local", p.getPos().getX() + 0.5, p.getPos().getY() + 0.5, p.getPos().getZ() + 0.5, 0, 0, tick);
            case net.minecraft.network.packet.s2c.play.ExplosionS2CPacket p -> new Heard("explosion", soundId(p.getSoundEvent()), "explosion",
                    p.getX(), p.getY(), p.getZ(), p.getRadius(), 0, tick);
            default -> null;
        };
        if (h == null) return;
        // Into its earshot as kind, bearing and band only: the exact place is used here to bucket, and kept nowhere.
        if (!Double.isNaN(h.x())) {
            var kind = dev.kindred.core.hearing.Hearing.kindOf(h.packet(), h.sound(), h.category());
            if (kind.isPresent()) {
                earshot.offer(dev.kindred.core.hearing.Hearing.heard(kind.get(), h.x() - player.getX(), h.y() - player.getEyeY(),
                        h.z() - player.getZ(), player.getYaw(), tick));
            }
        }
        var queue = heard;
        if (queue == null) return;
        queue.addLast(h);
        while (queue.size() > HEARD_KEPT) queue.removeFirst();
    }

    private static String soundId(net.minecraft.registry.entry.RegistryEntry<net.minecraft.sound.SoundEvent> sound) {
        return sound.getKey().map(k -> k.getValue().toString()).orElseGet(() -> sound.value().getId().toString());
    }

    private final class NativePlayer extends ServerPlayerEntity implements PreparedNativePlayer {
        private Optional<NbtCompound> preparedState;
        NativePlayerBody body() { return NativePlayerBody.this; }
        @Override public void kindred$removedFromList() { removedFromList(); }
        private NativePlayer(ServerWorld world, GameProfile profile) {
            super(world.getServer(), world, profile, new SyncedClientOptions("en_us", 2,
                    net.minecraft.network.message.ChatVisibility.HIDDEN, false, 127,
                    net.minecraft.util.Arm.RIGHT, false, false));
            networkHandler = new SinkNetworkHandler(this);
        }

        /**
         * A pickup, as vanilla counts it in the player's stats: one console line with the item and how many were taken,
         * so an evaluation's console can tally what a player picked up (logging only; nothing reads it).
         */
        @Override public void increaseStat(net.minecraft.stat.Stat<?> stat, int amount) {
            super.increaseStat(stat, amount);
            if (amount > 0 && stat.getType() == net.minecraft.stat.Stats.PICKED_UP && stat.getValue() instanceof Item item) {
                KindredMod.LOGGER.info("{} picked up {} {}", getGameProfile().getName(), amount,
                        net.minecraft.registry.Registries.ITEM.getId(item));
            }
        }

        @Override public void tick() {
            if (this != player) return; // A dead entity replaced by respawn no longer drives the body.
            beforeTick();
            if (isRemoved()) return;
            // A client accepts a teleport once its new world has loaded. Until then vanilla holds the player in its
            // teleportation state: the portal cooldown counts down only out of it (ServerPlayerEntity.tickPortalCooldown),
            // and the player is invulnerable to all but a pearl in it (ServerPlayerEntity.isInvulnerableTo). With no client
            // it was accepted only at the join, so after its first teleport a body could never go through a portal again
            // and could never be hurt again (F-25b5). Accepted here, as a client would, a tick after it arrives.
            if (isInTeleportationState()) onTeleportationDone();
            super.tick();
            // Human physics/item/hunger ticks normally come from the network handler. There is no client.
            super.playerTick();
            // Movement packets keep a human's chunk tickets and tracking centred on them; follow the body here,
            // or the loaded area stays where it joined and the body freezes once it walks out of it.
            if (!isRemoved() && connected && server.getPlayerManager().getPlayer(getUuid()) == this) {
                getServerWorld().getChunkManager().updatePosition(this);
            }
            afterTick();
        }

        /**
         * Moved outside its own tick (a teleport by command, a fixture repositioning it, a push from another entity's
         * tick), the body's chunk tickets follow it at once. A world ticks an entity only where a chunk is simulated,
         * and a body moved into a chunk its tickets do not cover was never ticked again to move them: it froze where it
         * stood (M-05's rare idle start). A human's client re-centres them with its next movement packet.
         */
        @Override public void setPosition(double x, double y, double z) {
            super.setPosition(x, y, z);
            if (this == player && !isRemoved() && connected && getWatchedSection() != null
                    && !getWatchedSection().equals(net.minecraft.util.math.ChunkSectionPos.from(this))
                    && server.getPlayerManager().getPlayer(getUuid()) == this && getServerWorld().getPlayers().contains(this)) {
                getServerWorld().getChunkManager().updatePosition(this);
            }
        }

        @Override protected int getPermissionLevel() { return 0; }

        /**
         * A hit from another player is weighed by what it took, as the health and absorption it cost, after armour,
         * enchantments and a shield: vanilla's own reckoning, read rather than redone. A killing blow is no hit to answer.
         */
        @Override public boolean damage(net.minecraft.entity.damage.DamageSource source, float amount) {
            float before = getHealth() + getAbsorptionAmount();
            BlockPos on = isOnGround() ? PlayerRuntime.supportOf(this) : null; // Where it stood, for a log line alone (F-25c6n37).
            boolean shielded = on != null && blockedByShield(source);
            boolean took = super.damage(source, amount);
            if (on != null && this == player && (took || shielded)) footing.hit(this, on, source, Math.max(0, before - getHealth() - getAbsorptionAmount()));
            if (took && this == player) harmHook.harmed(source, Math.max(0, before - getHealth() - getAbsorptionAmount()));
            if (took && this == player && !isDead() && source.getAttacker() instanceof ServerPlayerEntity by && by != this) {
                hitHook.hit(by, Math.max(0, before - getHealth() - getAbsorptionAmount()));
            }
            return took;
        }

        /** Picked up, after vanilla's own pickup: something another player threw it is theirs to be credited with (E-49). */
        @Override public void triggerItemPickedUpByEntityCriteria(net.minecraft.entity.ItemEntity item) {
            super.triggerItemPickedUpByEntityCriteria(item);
            if (this == player && item.getOwner() instanceof ServerPlayerEntity from && from != this) giftHook.gift(from, item.getStack());
        }

        @Override public void onDeath(net.minecraft.entity.damage.DamageSource damageSource) {
            if (this == player) {
                haltControls();
                deathSource = damageSource;
                deathHook.run();
            }
            super.onDeath(damageSource);
        }

        @Override public ServerPlayerEntity kindred$respawned(ServerWorld world) {
            requireThread();
            if (!respawning || this != player) throw new IllegalStateException("A native body respawns only through its own body");
            NativePlayer next = new NativePlayer(world, getGameProfile());
            next.preparedState = Optional.empty();
            return next;
        }

        private void recordBreak(BlockPos position, BlockState previousState) {
            recordMiningBreak(position, previousState);
        }

        private boolean allowBreak(BlockPos position, BlockState state) {
            requireThread();
            return current(controls) && position.equals(miningTarget) && state == miningState
                    && gate.permits(controls, Intent.MINE, position) && canMine(position);
        }

        @Override protected void consumeItem() {
            // A long tick may cross the prepaid deadline after beforeTick checked it.
            if (current(controls) && gate.permits(controls, Intent.EAT, null)) {
                boolean food = getActiveItem().contains(DataComponentTypes.FOOD);
                super.consumeItem();
                if (food) foodUses++;
            } else clearActiveItem();
        }

        /** Cross-dimension portal usage qualified under E-15 when authorized. */
        @Override public boolean canUsePortals(boolean allowVehicles) { return portalTravelAuthorized; }

        /** Physics is advanced only by tick(), never a second time through a network handler. */
        @Override public void playerTick() { }

        @Override public Optional<NbtCompound> kindred$loadPreparedState() {
            requireThread();
            if (preparedState == null) throw new IllegalStateException("Native save was not prepared before connection");
            preparedLoadCalled = true;
            preparedState.ifPresent(state -> readNbt(state.copy()));
            return preparedState.map(NbtCompound::copy);
        }

        @Override public void writeCustomDataToNbt(NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            nbt.putUuid("KindredNativeIdentity", identity.id());
            nbt.putUuid("KindredWorldIdentity", identity.worldId());
            nbt.putBoolean("KindredNativeStopped", arbiter != null && arbiter.snapshot().stopLatched());
            if (saveReceipt != null) nbt.putUuid("KindredNativeSaveReceipt", saveReceipt);
        }

        @Override public Text getPlayerListName() { return Text.literal(identity.displayName()); }

        private void applyInput(float forward, float sideways) {
            this.forwardSpeed = forward;
            this.sidewaysSpeed = sideways;
        }

        @Override protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos pos) {
            // Human clients report this through movement packets; this body's collision physics supplies it.
            handleFall(0, heightDifference, 0, onGround);
        }
    }

    /** No socket, packet queue, external account or client-side action simulation. Tracking is F-25b. */
    private static final class SinkNetworkHandler extends ServerPlayNetworkHandler {
        private SinkNetworkHandler(ServerPlayerEntity player) {
            super(player.server, new ClientConnection(NetworkSide.SERVERBOUND), player,
                    ConnectedClientData.createDefault(player.getGameProfile(), false));
        }
        @Override public void send(Packet<?> packet, PacketCallbacks callbacks) { }
    }

    /**
     * Native players taken off the server from outside their bodies since start, for the day's cost line: a connection
     * the server closed (a kick, a duplicate login), or a removal from the player list by anything but the body itself.
     * The body's own leaving never counts. Each one is logged once, as it happens.
     */
    static final java.util.concurrent.atomic.AtomicLong DISCONNECTS = new java.util.concurrent.atomic.AtomicLong();

    /** The body taking itself off the player list: its own removal, not one to report. */
    private boolean removingOwn;

    /**
     * Its own leaving of the player list, logged once with why and the frames that called it (E-70a3): on train 19 a night
     * test's body left the list a moment after taking its bed up, while its runtime ran on, and the line E-70a's diagnostic
     * writes for any other removal was not there. Nothing else changes here.
     */
    private void removeOwn(String why) {
        KindredMod.LOGGER.info("{}: leaves the player list by its own body ({}), from {}", identity.displayName(), why, callers());
        removingOwn = true;
        try {
            player.server.getPlayerManager().remove(player);
        } finally {
            removingOwn = false;
        }
    }

    /**
     * Its player taken off the player list (E-70a's diagnostic): by anything but the body itself, the body is left held
     * and never ticks again, so nothing else would say so (on #319 a night test's player was gone at daybreak, its body
     * still held, nothing logged). Nothing changes here.
     */
    private void removedFromList() {
        if (removingOwn) return;
        DISCONNECTS.incrementAndGet();
        KindredMod.LOGGER.warn("{}: taken off the player list from outside its body, from {}; its body is still held and no longer ticks",
                identity.displayName(), callers());
    }

    /** The frames that called in, past the network's and the player list's own. */
    private static String callers() {
        return StackWalker.getInstance().walk(frames -> frames
                .filter(f -> !f.getClassName().startsWith("dev.kindred.fabric.NativePlayerBody") && !f.getMethodName().contains("kindred$")
                        && !f.getClassName().startsWith("net.minecraft.network.") && !f.getClassName().endsWith("ServerCommonNetworkHandler")
                        && !(f.getClassName().endsWith("PlayerManager") && f.getMethodName().equals("remove")))
                .limit(5)
                .map(f -> f.getClassName().substring(f.getClassName().lastIndexOf('.') + 1) + "." + f.getMethodName() + ":" + f.getLineNumber())
                .collect(java.util.stream.Collectors.joining(" < ")));
    }

    /**
     * A native connection closed under its body (E-70a's diagnostic): the body leaves the player list at its next tick,
     * and nothing else would say so (a night test's player was gone at daybreak, its body still held, nothing logged).
     * The reason as the server gave it, its translation key, and the frames that closed it. Nothing changes here.
     */
    private static void closedUnder(String who, DisconnectionInfo info) {
        DISCONNECTS.incrementAndGet();
        var reason = info.reason();
        String key = reason != null && reason.getContent() instanceof net.minecraft.text.TranslatableTextContent t ? t.getKey() : "";
        String from = callers();
        KindredMod.LOGGER.warn("{}: its native connection was closed under its body ({}{}), from {}; it leaves the player list at its next tick",
                who, reason == null ? "no reason" : reason.getString(), key.isEmpty() ? "" : ", " + key, from);
    }

    /** Never registered with ServerNetworkIo: world ticking owns the body and no packets accumulate. */
    private static final class NativeConnection extends ClientConnection {
        private boolean open = true;
        /** Who it carries, for the line logged if it is closed under the body. */
        private String who = "A native player";
        private PacketListener listener;
        /** E-71f's diagnostic: what reaches this connection, while a fixture listens; null otherwise. */
        private java.util.function.Consumer<Packet<?>> tap;
        private NativeConnection() { super(NetworkSide.SERVERBOUND); }
        @Override public <T extends PacketListener> void transitionInbound(NetworkState<T> state, T listener) { this.listener = listener; }
        @Override public void transitionOutbound(NetworkState<?> state) { }
        @Override public PacketListener getPacketListener() { return listener; }
        @Override public void send(Packet<?> packet, PacketCallbacks callbacks, boolean flush) {
            var listening = tap;
            if (listening != null) listening.accept(packet);
            if (callbacks != null) callbacks.onSuccess();
        }
        @Override public void tick() { }
        @Override public void flush() { }
        @Override public void tryDisableAutoRead() { }
        @Override public void handleDisconnection() { } // Body/world tick owns native removal.
        @Override public boolean isOpen() { return open; }
        @Override public boolean isLocal() { return true; }
        @Override public SocketAddress getAddress() { return new InetSocketAddress("127.0.0.1", 0); }
        @Override public String getAddressAsString(boolean logIps) { return "Kindred native player"; }
        @Override public void disconnect(DisconnectionInfo info) {
            if (open) closedUnder(who, info);
            open = false;
        }
    }
}
