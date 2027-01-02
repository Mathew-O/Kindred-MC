package dev.kindred.fabric;

import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * In plain terms: the mod's starting point. As the game loads it, this registers what the mod adds (the older
 * mob-style body, the control panel, skins and commands) and ties the AI players' runtime to the server: it
 * starts and stops with the server, hears chat, and is told when blocks are broken, players die and players
 * leave. It keeps the server's customs, learned only from people who opted in for themselves.
 */
public final class KindredMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Kindred");
    public static final EntityType<CompanionEntity> COMPANION = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of("kindred", "companion"),
            FabricEntityTypeBuilder.create(SpawnGroup.CREATURE, CompanionEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.95f)).trackRangeChunks(8)
                    .disableSummon().build());
    private static PlayerRuntime runtime;
    /** An unattended evaluation run, when {@code KINDRED_EVAL} asks for one (F-26): read here and nowhere else. */
    private static EvalBootstrap eval;
    /** Whether this server plays an evaluation game ({@code KINDRED_EVAL}), where a fault is left to go red (F-31m). */
    static boolean evaluating() { return eval != null; }

    /** What records the players' experience (F-26e), only with {@code KINDRED_EXPERIENCE=on}; null otherwise. */
    private static ExperienceTap experience;
    /** Whether deaths are kept as replays (F-27): {@code KINDRED_REPLAYS=on|off}, on by default under an evaluation run. */
    private static boolean replays;
    /** Whether the players draw their own lessons from their deaths (E-46): {@code KINDRED_LESSONS=off} turns them off. */
    private static boolean lessons;
    /** Whether the players keep and use an atlas of the world (F-30): {@code KINDRED_ATLAS=off} turns it off. */
    private static boolean atlas;
    /**
     * Whether the players hear lava and water by the client's own rule (E-71f): off unless {@code KINDRED_HEARING_AMBIENCE=on},
     * read once at start. Nothing reads what it hears yet, and it costs about 0.1 ms a tick a player when on.
     */
    private static boolean hearingAmbience;
    /** Whether a stuck player asks the strategist for a way out (F-29): {@code KINDRED_RESCUE=off} turns it off. */
    private static boolean rescue;
    /**
     * Whether the strategist is asked for advice (its stance and its questions): {@code KINDRED_ADVICE=off} turns it off, so
     * a server can have the voice and no stance consultations, a separate switch with a separate budget.
     */
    private static boolean advice;
    /** The watch page (E-48), when {@code KINDRED_WATCH_PORT} and {@code KINDRED_WATCH_TOKEN} are set: off otherwise. */
    private static WatchServer watch;
    /** The server's customs (E-47), learned only from those who opted in for themselves: kept while the server runs. */
    private static ServerCustomsKeeper customs;

    static PlayerRuntime runtime() { return runtime; }

    static ServerCustomsKeeper customs() { return customs; }

    /** Sets everything up once, as the mod is loaded. */
    @Override
    public void onInitialize() {
        FluidShapes.keep(); // First of all, so that nothing can ask before it (F-22c226).
        PlacedChests.init(); // The mark a chest it placed itself bears (F-25c6i10a), registered before any world is read.
        PolymerEntityUtils.registerType(COMPANION);
        FabricDefaultAttributeRegistry.register(COMPANION, MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48));
        KindredPanelPayloads.register();
        KindredPanelService.register();
        KindredSkinPayloads.register();
        KindredSkins.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
{
            PlayerCommands.register(dispatcher);
            FactionCommands.register(dispatcher); // Factions mode (M-06c).
        });
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((world, player, position, state, blockEntity) ->
                NativePlayerBody.allowBreak(world, player, position, state));
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((world, player, position, state, blockEntity) ->
                NativePlayerBody.observedBreak(world, player, position, state));
        // An ore broken by a person who opted in teaches the players the depth this server mines it at (E-47).
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((world, player, position, state, blockEntity) -> {
            if (customs != null && player instanceof net.minecraft.server.network.ServerPlayerEntity person) customs.broke(world, person, position, state);
        });
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, parameters) -> {
            PlayerRuntime receivingRuntime = runtime;
            var senderId = sender.getUuid();
            String content = message.getSignedContent();
            sender.getServer().execute(() -> {
                if (receivingRuntime != null && runtime == receivingRuntime) receivingRuntime.chat(senderId, content);
            });
        });
        // A server stall of seconds logged with what ran in it (F-22c101, a diagnostic).
        TickPauseLog.register();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.START_SERVER_TICK.register(TickPauseLog::tickStarted);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.START_SERVER_TICK.register(server -> {
            // Work handed back from other threads first, every runtime's, as each tick starts (F-26a).
            PlayerRuntime rt = runtime;
            if (!PlayerRuntime.turnCatchArmed()) {
                PlayerRuntime.runHandedBack(server);
                if (rt != null) rt.onServerTick(server);
                return;
            }
            // On a real server a fault in the shared work is told and play goes on; in a game test or an evaluation game it
            // goes up as before (F-31m).
            try {
                PlayerRuntime.runHandedBack(server);
                if (rt != null) rt.onServerTick(server);
            } catch (RuntimeException fault) {
                if (rt != null) rt.sharedTickFault(fault);
                else LOGGER.error("TURN FAULT: the shared tick failed with no runtime; play goes on", fault);
            }
        });
        eval = EvalBootstrap.fromEnvironment().orElse(null);
        String replaysAsked = System.getenv("KINDRED_REPLAYS");
        replays = replaysAsked != null ? replaysAsked.equalsIgnoreCase("on") : eval != null;
        lessons = !"off".equalsIgnoreCase(String.valueOf(System.getenv("KINDRED_LESSONS")).trim());
        atlas = !"off".equalsIgnoreCase(String.valueOf(System.getenv("KINDRED_ATLAS")).trim());
        rescue = !"off".equalsIgnoreCase(String.valueOf(System.getenv("KINDRED_RESCUE")).trim());
        advice = !"off".equalsIgnoreCase(String.valueOf(System.getenv("KINDRED_ADVICE")).trim());
        hearingAmbience = "on".equalsIgnoreCase(String.valueOf(System.getenv("KINDRED_HEARING_AMBIENCE")).trim());
        if (eval != null) {
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> eval.tick(server, runtime));
        }
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (customs != null) customs.tick(server.getTicks());
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(TickPauseLog::tickEnded);
        // F-38: core asks the server's own tags what things are, once they are bound and after each reload.
        ServerLifecycleEvents.SERVER_STARTED.register(KindredCapabilities::refresh);
        // Compiled before a player needs it, off the server's thread (F-25c6k16).
        ServerLifecycleEvents.SERVER_STARTED.register(server -> java.util.concurrent.CompletableFuture.runAsync(dev.kindred.core.route.WayBack::warm));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) KindredCapabilities.refresh(server);
        });
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            runtime = new PlayerRuntime(server);
            runtime.start();
            customs = ServerCustomsKeeper.open(server.getSavePath(net.minecraft.util.WorldSavePath.ROOT).resolve("kindred"));
            runtime.customs(customs.customs());
            if (!lessons) {
                runtime.lessons(false);
                LOGGER.info("The players' own lessons from their deaths are off (KINDRED_LESSONS=off)");
            }
            if (!atlas) {
                runtime.atlas(false);
                LOGGER.info("The players' atlas of the world is off (KINDRED_ATLAS=off)");
            }
            if (!rescue) {
                runtime.rescue(false);
                LOGGER.info("Rescue plans are off (KINDRED_RESCUE=off)");
            }
            if (!advice) {
                runtime.advice(false);
                LOGGER.info("The strategist's advice is off (KINDRED_ADVICE=off): no stance and no questions are asked of it; the voice, if on, still speaks");
            }
            if (hearingAmbience) {
                runtime.hearingAmbience(true);
                LOGGER.info("The players hear lava and water by the client's own rule (KINDRED_HEARING_AMBIENCE=on)");
            }
            if (System.getenv("KINDRED_WATCH_PORT") != null) {
                try {
                    watch = WatchServer.fromEnvironment(server::isOnThread).orElse(null);
                } catch (LinkageError missing) {
                    LOGGER.warn("The watch page needs the JDK's jdk.httpserver module, which this Java lacks; it is off");
                }
                if (watch != null) runtime.watch(watch);
            }
            if ("on".equalsIgnoreCase(String.valueOf(System.getenv("KINDRED_EXPERIENCE")).trim())) {
                experience = ExperienceTap.ofServer(server, eval == null ? null : eval.scenario());
                runtime.recordExperience(experience);
                LOGGER.info("The players' fights and recoveries are recorded under experience/ (KINDRED_EXPERIENCE=on)");
            }
            if (replays) {
                var run = server.getRunDirectory();
                runtime.captureReplays(new DeathReplays(run.resolve("kindred").resolve("replays").resolve(server.getSaveProperties().getLevelName()),
                        run.resolve("logs").resolve("latest.log")));
                LOGGER.info("Deaths are kept as replays under kindred/replays/");
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof CompanionEntity companion && runtime != null) runtime.loaded(companion);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof CompanionEntity companion && runtime != null) runtime.unloaded(companion);
        });
        // A player's fall ends a duel it was in (M-00a) and is written to the World Record (F-31); a native player's own death is
        // handled by its runtime as well.
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof net.minecraft.server.network.ServerPlayerEntity fallen && runtime != null) runtime.playerDied(fallen, source);
        });
        // A build battle's plots are their builders' alone while it runs (M-04a).
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) ->
                !(player instanceof net.minecraft.server.network.ServerPlayerEntity builder) || runtime == null || runtime.mayEditAt(builder, pos));
        // A faction's land and the safe zones (M-06d): only its members break, place or use anything there, people and AI
        // players alike; doors, buttons, chests and levers included, and a double chest's other half.
        // Each refusal of a real attempt here is also written for the land's faction (F-34c2), within its limits.
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> {
            if (!(player instanceof net.minecraft.server.network.ServerPlayerEntity someone) || TerritoryGuard.mayChange(someone, pos)) return true;
            TerritoryGuard.refused(someone, world, pos, "break");
            return false;
        });
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!(player instanceof net.minecraft.server.network.ServerPlayerEntity someone)) return net.minecraft.util.ActionResult.PASS;
            var at = hit.getBlockPos();
            var beside = at.offset(hit.getSide());
            boolean here = TerritoryGuard.mayChange(someone, at);
            if (here && TerritoryGuard.mayChange(someone, beside)) return net.minecraft.util.ActionResult.PASS;
            // Written only for the block acted on (Session A's review): the place beside when placing, the block itself when
            // using. Opening one's own door whose face looks into another's chunk is refused as before, and writes nothing.
            boolean placing = someone.getStackInHand(hand).getItem() instanceof net.minecraft.item.BlockItem;
            var acted = placing ? beside : at;
            if (!(placing ? TerritoryGuard.mayChange(someone, beside) : here)) TerritoryGuard.refused(someone, world, acted, placing ? "place" : "use");
            return net.minecraft.util.ActionResult.FAIL;
        });
        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (!(player instanceof net.minecraft.server.network.ServerPlayerEntity someone) || TerritoryGuard.mayChange(someone, pos)) return net.minecraft.util.ActionResult.PASS;
            TerritoryGuard.refused(someone, world, pos, "break");
            return net.minecraft.util.ActionResult.FAIL;
        });
        // In a faction world, a hit from one player on another lands only between enemy factions' members, never in a safe
        // zone (M-06f, D7): melee, arrows and anything else a player's hit is, the attacker told why.
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof net.minecraft.server.network.ServerPlayerEntity target)
                    || !(source.getAttacker() instanceof net.minecraft.server.network.ServerPlayerEntity attacker) || attacker == target) return true;
            boolean matchAllows = runtime != null && runtime.isReady() && runtime.mayAttackForMatch(attacker.getUuid(), target.getUuid());
            return TerritoryGuard.strikeRefusal(attacker, target, matchAllows) == null;
        });
        // Frames, stands, paintings and storage carts on a faction's land are its own too.
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!(player instanceof net.minecraft.server.network.ServerPlayerEntity someone) || !TerritoryGuard.blockLike(entity)
                    || TerritoryGuard.mayChange(someone, entity.getBlockPos())) return net.minecraft.util.ActionResult.PASS;
            TerritoryGuard.refused(someone, world, entity.getBlockPos(), "use");
            return net.minecraft.util.ActionResult.FAIL;
        });
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!(player instanceof net.minecraft.server.network.ServerPlayerEntity someone) || !TerritoryGuard.blockLike(entity)
                    || TerritoryGuard.mayChange(someone, entity.getBlockPos())) return net.minecraft.util.ActionResult.PASS;
            TerritoryGuard.refused(someone, world, entity.getBlockPos(), "break");
            return net.minecraft.util.ActionResult.FAIL;
        });
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!(player instanceof net.minecraft.server.network.ServerPlayerEntity builder) || runtime == null) return net.minecraft.util.ActionResult.PASS;
            boolean placing = !player.getStackInHand(hand).isEmpty() && player.getStackInHand(hand).getItem() instanceof net.minecraft.item.BlockItem;
            return !placing || runtime.mayPlace(builder, hit.getBlockPos(), hit.getBlockPos().offset(hit.getSide()))
                    ? net.minecraft.util.ActionResult.PASS : net.minecraft.util.ActionResult.FAIL;
        });
        // Leaving the game forfeits a duel, or calls it off before its start (M-00a).
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            java.util.UUID left = handler.player.getUuid();
            if (server.isOnThread()) {
                if (runtime != null) runtime.playerLeft(left);
            } else {
                server.execute(() -> { if (runtime != null) runtime.playerLeft(left); });
            }
        });
        // A strike at a player refused by the match both are in (M-00, M-02b): its lobby, countdown or head start, the
        // same side, or a mode with no striking; the same for humans and AI players. Outside matches the server decides.
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (runtime == null || world.isClient() || !(player instanceof net.minecraft.server.network.ServerPlayerEntity attacker)
                    || !(entity instanceof net.minecraft.server.network.ServerPlayerEntity target)) return net.minecraft.util.ActionResult.PASS;
            return runtime.isReady() && runtime.matchForbidsStrike(attacker.getUuid(), target.getUuid())
                    ? net.minecraft.util.ActionResult.FAIL : net.minecraft.util.ActionResult.PASS;
        });
        // A player joining is told the world's mode and its rules (M-00).
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var joined = handler.player;
            server.execute(() -> { if (runtime != null && !joined.isDisconnected()) runtime.playerJoined(joined); });
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (eval != null) eval.stopping(server);
            if (runtime != null) runtime.stop();
            if (experience != null) {
                experience.close();
                experience = null;
            }
            PortalRunCampaign.sayHeldPlanChecks();
        });
        ServerLifecycleEvents.SERVER_STARTING.register(server -> StaleUnloads.started());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            StaleUnloads.stopped();
            if (watch != null) {
                watch.close();
                watch = null;
            }
            if (runtime != null) runtime.finishShutdown();
            runtime = null;
            KindredCapabilities.clear();
            PlayerSaves.drain();
            if (customs != null) {
                customs.close();
                customs = null;
            }
        });
    }
}
