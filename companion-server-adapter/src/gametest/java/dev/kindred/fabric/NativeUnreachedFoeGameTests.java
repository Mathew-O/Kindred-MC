package dev.kindred.fabric;

import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A foe fought to no effect, neither touching the other, is left alone for a while at any distance, and fought again when
 * it can be (F-25c4er).
 */
public final class NativeUnreachedFoeGameTests implements FabricGameTest {
    /** The time looked at once the first fight has ended by itself, and the most of it that may go in fights. */
    private static final int WINDOW = 1_000, FIGHTING_MOST = 400;

    /**
     * In plain terms: a creeper sits on a ledge on the far side of some lava. It cannot come over and the player cannot
     * get to it. The player tries to fight it once, then lets it be and gets on with its work.
     *
     * Technical: F-25c4er, from 8675309 in E-40's iteration 13: Sol at 69, -54, 88 fought one creeper 771 times in 198 game
     * minutes, each fight run out at 300 ticks with no hit either way, the creeper about 4.2 off on a one-block ledge two up
     * across two cells of lava. STAGED: that ground in an obsidian box, lit; the player with an iron sword, a stone pickaxe
     * and full health, logs, coal and iron ore on its own side; a creeper, its own AI on, set on the ledge. Once the first
     * fight has ended by itself, fails if more than {@link #FIGHTING_MOST} of the next {@link #WINDOW} ticks go in fights,
     * or no step of its work is done in them.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unreachedCreeper", tickLimit = 2_400)
    public void aCreeperAcrossLavaItCannotGetAtIsLetBeForItsWork(TestContext context) {
        backAtItsWork(context, "Ledge", "unreachedCreeper", -4);
    }

    /**
     * In plain terms: the same, with the creeper's ledge so near that the player's work takes it close by. It does not
     * start the same fight again; it steps away, and its work still gets done.
     *
     * Technical: F-25c4er, the lead's second point. STAGED as {@link #aCreeperAcrossLavaItCannotGetAtIsLetBeForItsWork}, the
     * ledge a cell nearer: 3.3 off from the lava's edge, past a sword's reach and just outside where a creeper lights.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unreachedCreeperNear", tickLimit = 2_400)
    public void withItsWorkBesideACreeperItCannotGetAtItStillWorks(TestContext context) {
        backAtItsWork(context, "Beside", "unreachedCreeperNear", -3);
    }

    private void backAtItsWork(TestContext context, String name, String batch, int ledge) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> lines = watch(context, batch, name);
        MobEntity[] foe = new MobEntity[1];
        int[] ticks = new int[2];
        int[] doneBefore = {-1}, doneAfter = new int[1];
        BlockPos[] p = new BlockPos[1];
        context.runAtEveryTick(() -> {
            if (doneBefore[0] < 0 || ticks[0] >= WINDOW) return;
            ticks[0]++;
            if (f.runtime.campaignForTest(f.id).peek().filter(t -> t.label().startsWith("Fight")).isPresent()) ticks[1]++;
        });
        var limit = new KeptLimit();
        staged(context, f, name, p, ledge, () -> foe[0] = onTheLedge(context, EntityType.CREEPER, p[0], ledge))
                .createAndAdd(() -> {
                    context.assertTrue(brokeOff(lines) > 0, "The first fight, ended by itself");
                    doneBefore[0] = work(f);
                })
                .createAndAdd(() -> {
                    context.assertTrue(ticks[0] >= WINDOW, "The time after it: " + ticks[0]);
                    int done = work(f) - doneBefore[0];
                    if (doneAfter[0]++ == 0) KindredMod.LOGGER.info("Unreached foe {}: {} of {} ticks in fights, {} step(s) of its work done, health {}, the foe {} off", name,
                            ticks[1], WINDOW, done, f.player().getHealth(), foe[0].isAlive() ? String.format("%.1f", f.player().distanceTo(foe[0])) : "dead,");
                    if (ticks[1] > FIGHTING_MOST) throw new net.minecraft.test.GameTestException(ticks[1] + " of " + WINDOW + " ticks in fights");
                    limit.holds(context, done >= 1, "No step of its work done");
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: the creeper it let be finds a way over. The player fights it then, at once.
     *
     * Technical: F-25c4er's control. STAGED as the first case; once a fight has ended by itself, the lava is turned to
     * stone with a step up to the ledge. Fails unless a fight with it starts after that, before the 600 ticks it would be
     * left alone for are up.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unreachedCreeperComes", tickLimit = 2_400)
    public void onceTheCreeperCanComeItIsFought(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Bridged";
        List<String> lines = watch(context, "unreachedCreeperComes", name);
        MobEntity[] foe = new MobEntity[1];
        BlockPos[] p = new BlockPos[1];
        long[] at = {-1};
        int[] fights = new int[1];
        var limit = new KeptLimit();
        staged(context, f, name, p, -4, () -> foe[0] = onTheLedge(context, EntityType.CREEPER, p[0], -4))
                .createAndAdd(() -> {
                    context.assertTrue(brokeOff(lines) > 0, "The first fight, ended by itself");
                    fights[0] = started(lines);
                    at[0] = context.getTick();
                    for (int x = -4; x <= 4; x++) for (int z = -4; z <= -2; z++) context.getWorld().setBlockState(p[0].add(x, -1, z), Blocks.STONE.getDefaultState());
                    context.getWorld().setBlockState(p[0].add(0, 0, -3), Blocks.STONE.getDefaultState());
                })
                .createAndAdd(() -> {
                    long since = context.getTick() - at[0];
                    limit.holds(context, since <= 550 || started(lines) != fights[0], "Not fought in " + since + " ticks, "
                            + (foe[0].isAlive() ? "the creeper " + f.player().distanceTo(foe[0]) + " off" : "the creeper gone"));
                    context.assertTrue(started(lines) > fights[0], "Fought again");
                    KindredMod.LOGGER.info("Unreached foe {}: fought again {} ticks after its way over, health {}", name, since, f.player().getHealth());
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: a skeleton on the same ledge shoots the player. That one is never let be.
     *
     * Technical: F-25c4er's second control: a foe whose arrows land is a fight like any other, however often it runs out.
     * STAGED as the first case, its ledge a cell farther off and the box a cell longer for it, with a skeleton in a helmet rooted to the ledge and the player's health put back up as it falls
     * under 14, in iron armour. Fails if the skeleton is left alone in the {@link #WINDOW} ticks after it first hurts it, or
     * dies before they are up (nothing shown). The ledge was moved for F-25c6i33: where it stood, the skeleton was past the 2.8 by the feet a fight struck within, but in the
     * player's hop 2.8 from its eyes, and a blow reaches 3; so the player killed it from the bank. From that same place it is 3.8 now.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unreachedSkeleton", tickLimit = 2_400)
    public void aSkeletonAcrossLavaThatHurtsItIsNeverLetBe(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Shotat";
        List<String> lines = watch(context, "unreachedSkeleton", name);
        MobEntity[] foe = new MobEntity[1];
        BlockPos[] p = new BlockPos[1];
        int[] hits = new int[1];
        long[] first = {-1};
        context.runAtEveryTick(() -> {
            if (foe[0] == null || f.player() == null) return;
            if (f.player().getAttacker() == foe[0] && f.player().hurtTime == f.player().maxHurtTime && f.player().hurtTime > 0) {
                hits[0]++;
                if (first[0] < 0) first[0] = context.getTick();
            }
            if (f.player().isAlive() && f.player().getHealth() < 14) f.player().setHealth(20);
        });
        staged(context, f, name, p, -5, () -> {
            foe[0] = onTheLedge(context, EntityType.SKELETON, p[0], -5);
            foe[0].equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            foe[0].equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            // It strafes as it shoots, off a one-block ledge into the lava (the first run): rooted to it.
            foe[0].getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0);
            foe[0].getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE).setBaseValue(1);
            f.player().equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            f.player().equipStack(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        })
                .createAndAdd(() -> {
                    String left = lines.stream().filter(l -> l.contains("F-25c4er") && l.contains("leaves the skeleton alone for")).findFirst().orElse(null);
                    if (left != null && hits[0] > 0) throw new net.minecraft.test.GameTestException("Left alone after " + hits[0] + " hits: " + left);
                    if (!foe[0].isAlive()) throw new net.minecraft.test.GameTestException("The skeleton died after " + hits[0] + " hits: nothing shown");
                    context.assertTrue(first[0] >= 0 && context.getTick() - first[0] >= WINDOW, "The time after its first hit, " + hits[0] + " hits");
                    KindredMod.LOGGER.info("Unreached foe {}: {} hits by the skeleton, {} fight(s) ended by themselves, never left alone", name, hits[0], brokeOff(lines));
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /**
     * In plain terms: a zombie the player was fighting is lost from sight close by, then comes out again. The player strikes
     * it before it is struck.
     *
     * Technical: F-25c4er's third control, the lead's. STAGED: the box with no lava; a zombie, its AI off, in a niche four
     * east; as the fight with it starts the niche is closed, so the fight ends with it lost from sight and no hit either way;
     * a second later the niche is opened and its AI is on. Fails if the zombie's blow lands before the player's does.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "unreachedZombie", tickLimit = 2_400)
    public void aZombieLostCloseByThatComesBackIsStruckFirst(TestContext context) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        String name = "Corner";
        List<String> lines = watch(context, "unreachedZombie", name);
        MobEntity[] foe = new MobEntity[1];
        BlockPos[] p = new BlockPos[1];
        long[] at = {-1, -1};
        String[] first = new String[1];
        context.runAtEveryTick(() -> {
            if (foe[0] == null || f.player() == null) return;
            if (at[0] < 0 && started(lines) > 0) {
                at[0] = context.getTick();
                for (int y = 0; y <= 1; y++) context.getWorld().setBlockState(p[0].add(3, y, 0), Blocks.OBSIDIAN.getDefaultState());
            }
            if (first[0] != null) return;
            if (foe[0].getAttacker() == f.player()) first[0] = "the player";
            else if (f.player().getAttacker() == foe[0]) first[0] = "the zombie";
        });
        staged(context, f, name, p, 0, () -> {
            for (int y = 0; y <= 2; y++) for (int z = -1; z <= 1; z++) {
                if (z != 0 || y == 2) context.getWorld().setBlockState(p[0].add(4, y, z), Blocks.OBSIDIAN.getDefaultState());
            }
            foe[0] = EntityType.ZOMBIE.create(context.getWorld());
            foe[0].refreshPositionAndAngles(p[0].getX() + 4.5, p[0].getY(), p[0].getZ() + 0.5, 90, 0);
            ((net.minecraft.entity.mob.ZombieEntity) foe[0]).setBaby(false);
            foe[0].setAiDisabled(true);
            foe[0].setPersistent();
            foe[0].setTarget(f.player());
            context.getWorld().spawnEntity(foe[0]);
        })
                .createAndAdd(() -> {
                    if (first[0] != null) throw new net.minecraft.test.GameTestException("Struck before it was lost from sight, by " + first[0] + ": nothing shown");
                    context.assertTrue(brokeOff(lines) > 0, "The first fight, ended by itself");
                    at[1] = context.getTick();
                })
                .createAndAdd(() -> context.assertTrue(context.getTick() - at[1] >= 20, "A second later"))
                .createAndAdd(() -> {
                    for (int y = 0; y <= 1; y++) context.getWorld().setBlockState(p[0].add(3, y, 0), Blocks.AIR.getDefaultState());
                    foe[0].setAiDisabled(false);
                    foe[0].setTarget(f.player());
                })
                .createAndAdd(() -> {
                    context.assertTrue(first[0] != null, "A blow either way");
                    if (!first[0].equals("the player")) throw new net.minecraft.test.GameTestException("Struck first by the zombie");
                    KindredMod.LOGGER.info("Unreached foe {}: the player struck first, {} ticks after it came out", name, context.getTick() - at[1] - 20);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .createAndAdd(() -> FixtureGround.restore(context))
                .completeIfSuccessful();
    }

    /** Steps of its work done so far: every one that is not a fight, a retreat or cover. */
    private static int work(NativePaidSkillsGameTests.Fixture f) {
        return (int) f.runtime.campaignForTest(f.id).completedForTest().stream()
                .filter(l -> !PortalRunCampaign.combatTask(new PortalRunCampaign.Task("", java.util.Map.of(), l)) && !l.startsWith("Hole up")).count();
    }

    private static int brokeOff(List<String> lines) {
        return (int) lines.stream().filter(l -> l.contains(" fight ends BLOCKED (")).count();
    }

    private static int started(List<String> lines) {
        return (int) lines.stream().filter(l -> l.contains(" fight starts with ")).count();
    }

    private static net.minecraft.test.TimedTaskRunner staged(TestContext context, NativePaidSkillsGameTests.Fixture f, String name, BlockPos[] p,
                                                             int ledge, Runnable foe) {
        return context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    context.getWorld().setTimeOfDay(6000);
                    p[0] = f.player().getBlockPos().toImmutable();
                    arena(context, p[0], ledge);
                    var player = f.player();
                    player.refreshPositionAndAngles(p[0].getX() + 0.5, p[0].getY(), p[0].getZ() + 0.5, 180, 0);
                    var inventory = player.getInventory();
                    inventory.clear();
                    inventory.setStack(0, new ItemStack(Items.IRON_SWORD));
                    inventory.setStack(1, new ItemStack(Items.STONE_PICKAXE));
                    inventory.setStack(2, new ItemStack(Items.COBBLESTONE, 16));
                    inventory.setStack(3, new ItemStack(Items.BREAD, 8));
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(20);
                    foe.run();
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");
                });
    }

    private static MobEntity onTheLedge(TestContext context, EntityType<? extends MobEntity> type, BlockPos p, int ledge) {
        var world = context.getWorld();
        MobEntity mob = type.create(world);
        mob.refreshPositionAndAngles(p.getX() + 0.5, p.getY() + 2, p.getZ() + ledge + 0.5, 0, 0);
        mob.setPersistent();
        world.spawnEntity(mob);
        return mob;
    }

    /**
     * An obsidian box round {@code p}, nine across inside, or as far north as the ledge needs, and five high: a pool of lava in its floor from two cells north
     * to the wall, one block standing two high out of it at {@code ledge} (no pool with 0), and work on the south side: logs, coal
     * and iron ore.
     */
    private static void arena(TestContext context, BlockPos p, int ledge) {
        var world = context.getWorld();
        int north = Math.min(-5, ledge - 1);
        FixtureGround.keep(context, p.add(-5, -2, north), p.add(5, 5, 5));
        for (BlockPos at : BlockPos.iterate(p.add(-5, -2, north), p.add(5, 5, 5))) {
            int x = at.getX() - p.getX(), y = at.getY() - p.getY(), z = at.getZ() - p.getZ();
            boolean shell = Math.abs(x) == 5 || z == north || z == 5 || y == 5 || y == -2;
            world.setBlockState(at, shell ? Blocks.OBSIDIAN.getDefaultState() : y == -1
                    ? (ledge != 0 && z <= -2 ? Blocks.LAVA : Blocks.STONE).getDefaultState() : Blocks.AIR.getDefaultState(), 2);
        }
        for (int y = -1; ledge != 0 && y <= 1; y++) world.setBlockState(p.add(0, y, ledge), Blocks.STONE.getDefaultState());
        for (int x : new int[] {-4, 4}) for (int z : new int[] {0, 4}) world.setBlockState(p.add(x, 0, z), Blocks.TORCH.getDefaultState());
        for (int y = 0; y <= 2; y++) {
            world.setBlockState(p.add(-2, y, 3), Blocks.OAK_LOG.getDefaultState());
            world.setBlockState(p.add(0, y, 4), Blocks.COAL_ORE.getDefaultState());
            world.setBlockState(p.add(2, y, 3), Blocks.IRON_ORE.getDefaultState());
        }
    }

    /** This player's own lines, from now to the test's end. */
    private static List<String> watch(TestContext context, String batch, String name) {
        List<String> lines = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("unreached-" + batch, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.contains(name)) lines.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        return lines;
    }
}
