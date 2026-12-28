package dev.kindred.fabric;

import dev.kindred.core.Actor;
import dev.kindred.core.survival.SurvivalGoal;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In plain terms: an AI player about to step through a portal into the Nether while hungry, with nothing to eat, gets
 * food first; with food in hand it eats and goes; well fed it goes at once; and with no food to be had it does not wait
 * at the portal for ever.
 *
 * Technical: F-25c6j. In E-40's consoles three of seven crossings to the Nether began at food 6 or less or saturation 0,
 * none was seen to eat after, and all three died within five minutes over there (e40c6 202 Sol at food 6, saturation 0,
 * slain by a hoglin 23 s after). STAGED as {@code NativeStrongholdGameTests}' crossing: a lit portal on a stone floor, the
 * stronghold goal, the kit stocked for the Nether but for its food; the player's food and saturation set, and, where the
 * case has them, rock round the portal's chamber with the player's own stair up to the surface and a cow loose up top; the
 * trip's own gathering given up before it begins (STAGED, as e40c6 202 Sol's had given up: "nothing more for the Nether
 * trip to be had here"), so the next thing is going through. A crossing is read where the player's world turns to the
 * Nether: its food, saturation and the food it holds then. A cow behind fences is no case of "in sight, out of reach":
 * the hunt's made way digs through them (F-25c6j4's evidence).
 */
public final class NativeHungryCrossingGameTests implements FabricGameTest {
    /** How long a case is watched for its crossing. */
    private static final int WATCH = 2400, WATCH_LONG = 4800;
    /** The ground: an open stone floor; sealed in obsidian; the portal in a chamber with its own stair up, no animal; the same with a cow loose up top. */
    private static final int OPEN = 0, SEALED = 2, SHAFT = 3, FORAGE = 4;

    /** Hungry with food held: it eats, then goes through, as on main. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingHeld", tickLimit = 3000)
    public void hungryWithFoodHeldItEatsThenGoesThrough(TestContext context) {
        run(context, "Provisioned", 6, 0f, 8, OPEN, WATCH, (crossed, food, held, holds, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(food > 6, "Ate before going through: food " + food + "; " + done);
            context.assertTrue(holds.isEmpty(), "No crossing held with food in hand: " + holds);
        });
    }

    /**
     * Sated: well fed, by day, with nothing to eat: held for food. Until F-25c4ea1 it asked the reverse, through at once, by F-25c6j1's rule, which held only the hungry. The
     * lead changed the rule: with an empty bag its bar falls under what heals it some minutes in, and the same change then sends it home. What the
     * case guarded, that a player let through goes at once and is never held, is Fedgate's.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingFed", tickLimit = 3000)
    public void wellFedWithNothingToEatItIsHeldForFood(TestContext context) {
        run(context, "Sated", 20, 5f, 0, OPEN, 600, (crossed, food, held, holds, done) -> {
            context.assertTrue(crossed < 0, "Not through to the Nether in 600 ticks: " + done);
            context.assertTrue(!holds.isEmpty(), "Its crossing held: " + done);
        });
    }

    /**
     * E-40u, log only: the line said as it goes through ends with its health, its armour, its pickaxes with the uses each has left, and where its shield is.
     * STAGED as the case above, wearing an iron chestplate and boots, one of its two pickaxes iron and the other worn to 31 uses, a shield in its off hand.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossingKitSaid", tickLimit = 3000)
    public void itsCrossingLineSaysItsArmourAndPickaxes(TestContext context) {
        run(context, "Outfitted", 20, 5f, 0, OPEN, WATCH, player -> {
            player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            player.equipStack(net.minecraft.entity.EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            player.getInventory().setStack(1, new ItemStack(Items.IRON_PICKAXE));
            player.getInventory().getStack(2).setDamage(100);
            player.equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        }, (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks: " + done);
            context.assertTrue(done.contains("(F-25c6j), health 20.0, armour 2 piece(s) 8 point(s), pickaxes iron 250, stone 31, shield in hand (E-40u)"),
                    "Its line says its kit: " + done);
        });
    }

    /**
     * Hungry, nothing to eat and none to be had (its chamber sealed in obsidian its stone pickaxes cannot dig): the hold
     * gives up and it goes through, rather than wait at the portal.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingNone", tickLimit = 3000)
    public void hungryWithNoFoodToBeHadItGivesUpAndGoesThrough(TestContext context) {
        run(context, "Starveling", 6, 0f, 0, SEALED, WATCH, (crossed, food, held, holds, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH + " ticks, the hold given up: " + done);
            // Through because the hold gave up, not carried into the portal before it was decided (F-25c6j1): on the
            // parked attempt a climb step carried it into the portal block and the in-portal wait took it across.
            context.assertTrue(holds.stream().anyMatch(line -> line.contains("crossing held: given up")), "Its hold given up before it went through: " + holds + "; " + done);
        });
    }

    /**
     * Forager (F-25c6j1). Hungry (food 6, saturation 0), nothing to eat, below ground by its portal in a chamber with its own
     * stair up to the surface; one cow loose on the open grass up top, no barrier between the stair's top and it, within 16
     * of the stair's top and out of sight from the chamber; the surface fenced round its edge only, on a rim of whole blocks (F-22c170), so the cow stays on it.
     * Criterion, fixed before any run (its commit is named in F-25c6j1's evidence): through to the Nether within
     * {@value #WATCH_LONG} ticks with food over 6, and its crossing held for food (a hold line). On main it goes through at
     * food 6, its own out-of-food hunt taking only an animal in sight.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryCrossingForager", tickLimit = 6000)
    public void hungryWithAnAnimalUpItsStairItEatsBeforeGoingThrough(TestContext context) {
        run(context, "Forager", 6, 0f, 0, FORAGE, WATCH_LONG, (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within " + WATCH_LONG + " ticks: " + done);
            context.assertTrue(food > 6, "Ate before going through: food " + food + "; " + done);
            context.assertTrue(!holds.isEmpty(), "Its crossing held for food: " + done);
        });
    }

    // F-25c4ea1's gate. Criteria, fixed before any counted run: on each, the code without it fails at least 7 of 10 and the change passes at least 19 of 20; Gatelimit
    // and Fedgate: the change at least 19 of 20, Fedgate the code without it at least 9 of 10.

    /**
     * Hungrygate (F-25c4ea1): by day, food 12, nothing to eat, on the open floor by its portal: over {@value #WATCH} ticks not through, or only by its hold's own rule ({@link #releasedByItsRule}). First staged at night, before any
     * counted run: there it digs in till morning with the change and without it, so nothing of the gate was asked.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryGateDay", tickLimit = 3000)
    public void byDayWithNothingToEatItIsNotLetThrough(TestContext context) {
        run(context, "Hungrygate", 12, 0f, 0, OPEN, WATCH, 1000, -1, player -> { }, (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed < 0 || releasedByItsRule(crossed, holds), "Not through to the Nether in " + WATCH + " ticks, or only once its hold gave up by its rule: " + done + "; " + holds.getLast());
            context.assertTrue(!holds.isEmpty(), "Its crossing held: " + done);
        });
    }

    /** Fullgate (F-25c4ea1): the same with its food bar full: some minutes in, the bar would send it home. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryGateFull", tickLimit = 3000)
    public void withAFullBarAndNothingToEatItIsNotLetThrough(TestContext context) {
        run(context, "Fullgate", 20, 5f, 0, OPEN, WATCH, 1000, -1, player -> { }, (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed < 0 || releasedByItsRule(crossed, holds), "Not through to the Nether in " + WATCH + " ticks, or only once its hold gave up by its rule: " + done + "; " + holds.getLast());
            context.assertTrue(!holds.isEmpty(), "Its crossing held: " + done);
        });
    }

    /**
     * CROSS (F-25c4ea2, part 2): about to go through with raw meat, a furnace and coal, it cooks the meat first. Its bag is 303 Echo's as it went through at tick
     * 176,272 of e40c16's first arm (four beef, a furnace, 16 coal, food 19); its plan sent it home for food 7.5 minutes later.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossingCooks", tickLimit = 4000)
    public void withRawMeatAFurnaceAndCoalItCooksBeforeItGoesThrough(TestContext context) {
        var own = new net.minecraft.server.network.ServerPlayerEntity[1];
        run(context, "Caterer", 19, 0f, 0, OPEN, 3000, 1000, -1, cookingKit(own, 16, new ItemStack(Items.BEEF, 4)), (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within 3000 ticks: " + done);
            context.assertTrue(done.contains("cooked beef (F-25c6j)") && !java.util.regex.Pattern.compile("\\d beef").matcher(done.substring(done.indexOf("food held"), done.indexOf("(F-25c6j)"))).find(),
                    "Its beef cooked: " + done);
            context.assertTrue(own[0].getInventory().count(Items.FURNACE) == 1, "Its furnace along: " + done);
        });
    }

    /** CROSS_KINDS: the same with Echo's bag at tick 251,552, one porkchop, three beef and two rabbit: all three kinds cooked. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossingCooksKinds", tickLimit = 4000)
    public void withThreeKindsOfRawMeatItCooksThemAllBeforeItGoesThrough(TestContext context) {
        var own = new net.minecraft.server.network.ServerPlayerEntity[1];
        run(context, "Buffeter", 19, 0f, 0, OPEN, 3000, 1000, -1, cookingKit(own, 16, new ItemStack(Items.PORKCHOP, 1), new ItemStack(Items.BEEF, 3), new ItemStack(Items.RABBIT, 2)),
                (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed >= 0, "Through to the Nether within 3000 ticks: " + done);
            String bag = done.substring(done.indexOf("food held"), done.indexOf("(F-25c6j)"));
            context.assertTrue(!java.util.regex.Pattern.compile("\\d (porkchop|beef|rabbit)").matcher(bag).find() && bag.contains("cooked"), "All its meat cooked: " + bag + "; " + done);
            context.assertTrue(own[0].getInventory().count(Items.FURNACE) == 1, "Its furnace along: " + done);
        });
    }

    /**
     * CROSS_COMES: CROSS, and a zombie set seven blocks off, behind the portal, once its furnace is lit. It lives and goes through with its beef cooked and its furnace along: with a mob
     * near or a blow just now nothing of the cooking was given at first, and the plan's next step was the portal.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossingCooksComes", tickLimit = 4000)
    public void aZombieComesAsItCooksForItsCrossingAndItGoesThroughWithAllOfIt(TestContext context) { cooksWithAMob(context, "Waylaid", false); }

    /** CROSS_SEEN: the same with the zombie in a ring of fence six blocks off in front of the portal: in sight all the time, never at the player. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossingCooksSeen", tickLimit = 4000)
    public void withAZombieInSightThatCannotComeItCooksAndGoesThroughWithAllOfIt(TestContext context) { cooksWithAMob(context, "Watched", true); }

    private static void cooksWithAMob(TestContext context, String name, boolean fenced) {
        var own = new net.minecraft.server.network.ServerPlayerEntity[1];
        var zombie = new net.minecraft.entity.mob.ZombieEntity[1];
        int[] seen = {0, 0};
        run(context, name, 19, 0f, 0, OPEN, 3000, 1000, -1, cookingKit(own, 16, new ItemStack(Items.BEEF, 4)), player -> {
            var world = context.getWorld();
            if (player.getServerWorld() != world) return;
            if (zombie[0] != null) {
                seen[0]++;
                if (zombie[0].isAlive() && player.canSee(zombie[0])) seen[1]++;
                return;
            }
            boolean burns = false;
            for (BlockPos c : BlockPos.iterate(player.getBlockPos().add(-6, -3, -6), player.getBlockPos().add(6, 3, 6))) {
                var state = world.getBlockState(c);
                burns |= state.isOf(Blocks.FURNACE) && state.get(net.minecraft.block.AbstractFurnaceBlock.LIT);
            }
            if (!burns) return;
            BlockPos at = context.getAbsolutePos(fenced ? new BlockPos(3, 2, 13) : new BlockPos(0, 2, 0)); // On the floor: the ground round it lies two lower.
            if (fenced) {
                BlockPos wall = context.getAbsolutePos(new BlockPos(0, 3, 8));
                FixtureGround.keep(context, wall.down(2), at.add(4, 1, 1));
                // The plot's wall of barriers opened at eye height, one high: seen through, not gone through.
                for (BlockPos c : BlockPos.iterate(wall, wall.add(7, 0, 0))) world.setBlockState(c, Blocks.AIR.getDefaultState());
                for (BlockPos c : BlockPos.iterate(at.add(-1, -1, -1), at.add(1, -1, 1))) world.setBlockState(c, Blocks.STONE.getDefaultState());
                for (BlockPos c : BlockPos.iterate(at.add(-1, 0, -1), at.add(1, 0, 1))) if (!c.equals(at)) world.setBlockState(c, Blocks.OAK_FENCE.getDefaultState());
            }
            zombie[0] = EntityType.ZOMBIE.create(world);
            zombie[0].refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            zombie[0].equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET)); // No burning by day.
            zombie[0].setPersistent();
            world.spawnEntity(zombie[0]);
        }, (crossed, food, held, holds, lowest, done) -> {
            KindredMod.LOGGER.info("COOKFIRST {}: its zombie {}, in sight in {} of {} ticks; {}", name, zombie[0] == null ? "never set" : zombie[0].isAlive() ? "alive" : "dead", seen[1], seen[0], done);
            context.assertTrue(crossed >= 0, "Through to the Nether within 3000 ticks: " + done);
            context.assertTrue(own[0].isAlive(), "Alive: " + done);
            context.assertTrue(zombie[0] != null && seen[1] >= (fenced ? 200 : 1), "Its zombie in sight, " + seen[1] + " of " + seen[0] + " ticks: " + done);
            context.assertTrue(done.contains("cooked beef (F-25c6j)") && !java.util.regex.Pattern.compile("\\d beef").matcher(done.substring(done.indexOf("food held"), done.indexOf("(F-25c6j)"))).find(),
                    "Its beef cooked: " + done);
            context.assertTrue(own[0].getInventory().count(Items.FURNACE) == 1, "Its furnace along: " + done);
        });
    }

    /** CROSS_NO_FUEL: the same as CROSS with nothing to burn: through within 600 ticks with its beef raw, as before. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "crossingNoFuel", tickLimit = 3000)
    public void withNothingToBurnItGoesThroughWithItsMeatRaw(TestContext context) {
        run(context, "Rawgoer", 20, 5f, 0, OPEN, WATCH, 1000, -1, cookingKit(new net.minecraft.server.network.ServerPlayerEntity[1], 0, new ItemStack(Items.BEEF, 4)), (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed >= 0 && crossed <= 600, "Through to the Nether within 600 ticks: " + done);
            context.assertTrue(done.contains("4 beef"), "Its beef as it was: " + done);
        });
    }

    /** The meat, a furnace and so much coal; no other fuel. */
    private static java.util.function.Consumer<net.minecraft.server.network.ServerPlayerEntity> cookingKit(net.minecraft.server.network.ServerPlayerEntity[] own, int coal, ItemStack... meat) {
        return player -> {
            own[0] = player;
            var inventory = player.getInventory();
            inventory.remove(net.minecraft.block.entity.AbstractFurnaceBlockEntity::canUseAsFuel, -1, player.playerScreenHandler.getCraftingInput());
            for (ItemStack stack : meat) inventory.insertStack(stack.copy());
            inventory.insertStack(new ItemStack(Items.FURNACE));
            if (coal > 0) inventory.insertStack(new ItemStack(Items.COAL, coal));
        };
    }

    /** The hold's own rule: nothing gained in this many ticks of daylight, and it is given up. */
    private static final int NOTHING_GAINED = 1800;

    /**
     * Hungrygate's and Fullgate's other way to pass (changed by the lead on 23 December, after Hungrygate failed one of its first four: it had asked for never through in {@value #WATCH} ticks, set before
     * the rule that gives a hold up after 1,800 with nothing gained, and that rule had let the player through at 2,035). Through only once the hold has given up by that rule: not before tick 1,800, by the player's own place; its
     * give-up said before it is through, and at least 1,800 ticks after the last gain it named.
     */
    private static boolean releasedByItsRule(int crossed, List<String> holds) {
        if (crossed < NOTHING_GAINED) return false;
        int gained = 0;
        for (String line : holds) {
            var gain = java.util.regex.Pattern.compile("crossing held: gained, .*?, (\\d+) ticks in").matcher(line);
            if (gain.find()) gained = Integer.parseInt(gain.group(1));
            var over = java.util.regex.Pattern.compile("crossing held (\\d+) ticks, .*ended: let through hungry, nothing gained in " + NOTHING_GAINED).matcher(line);
            if (over.find()) return Integer.parseInt(over.group(1)) - gained >= NOTHING_GAINED;
        }
        return false;
    }

    /** Gatelimit (F-25c4ea1): by day, its light held STAGED to 200 short of the whole day: let through within 1,200 ticks, and not back within the {@value #STAYS} after. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryGateLimit", tickLimit = 4000)
    public void afterAWholeDayHeldItIsLetThroughAndStays(TestContext context) {
        run(context, "Gatelimit", 12, 0f, 0, OPEN, WATCH, 1000, 200, player -> { }, (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed >= 0 && crossed <= 1200, "Let through within 1200 ticks: " + done);
            context.assertTrue(holds.stream().anyMatch(line -> line.contains("ended: let through")), "By its hold's end: " + holds + "; " + done);
            context.assertTrue(!done.contains("back at"), "Not back within " + STAYS + " ticks: " + done);
        });
    }

    /** Fedgate (F-25c4ea1): at food 12 with bread: through within 600 ticks, never held; what Sated guarded: a player let through goes at once. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryGateFed", tickLimit = 3000)
    public void withBreadItIsLetThroughAtOnce(TestContext context) {
        run(context, "Fedgate", 12, 0f, 8, OPEN, WATCH, 1000, -1, player -> { }, (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(crossed >= 0 && crossed <= 600, "Through to the Nether within 600 ticks: " + done);
            context.assertTrue(holds.isEmpty(), "No crossing held with food in hand: " + holds);
        });
    }

    // F-25c4ea1's two mends, a hold's end and its meal. Criteria, fixed before any counted run: Secondlife and Morsel, main fails at least 7 of 10 and the change passes 40 of 40;
    // Morselhurt is a guard, main at least 9 of 10 and the change 40 of 40.

    /** How soon it is through with its morsel: what Fedgate gives a player with bread. */
    private static final int MORSEL_WITHIN = 600;

    /**
     * Secondlife (F-25c4ea1): its hold given up (its light held STAGED to 20 short of the whole day), it dies in the Overworld before it is through (STAGED: killed, its bag emptied first), and its next life is put back at the portal with
     * the trip's kit, a shield and an iron chestplate, and nothing to eat. It is held again: not through in the 800 ticks after. As 20261030 Sol, 245018, which came back and went through at food 6.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungrySecondLife", tickLimit = 3000)
    public void aHoldGivenUpInOneLifeIsAskedAgainInTheNext(TestContext context) {
        int[] died = {-1}, again = {-1}, before = {0};
        run(context, "Secondlife", 12, 0f, 0, OPEN, 1200, 1000, 20, player -> { }, (f, player, tick, holds) -> {
            if (died[0] < 0 && holds.stream().anyMatch(line -> line.contains("ended: let through"))) {
                died[0] = tick;
                player.getInventory().clear();
                player.kill();
            } else if (died[0] >= 0 && again[0] < 0 && tick > died[0] + 1 && player.isAlive() && player.getServerWorld().getRegistryKey() == World.OVERWORLD) {
                again[0] = tick;
                before[0] = holds.size();
                BlockPos stand = context.getAbsolutePos(new BlockPos(3, 2, 7));
                player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                player.getInventory().clear();
                NativeStrongholdGameTests.stockedForTheNether(player);
                player.getInventory().setStack(3, ItemStack.EMPTY);
                // After a death the trip waits for these two (F-25c4gt), so it has them.
                player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                player.equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                player.setHealth(20);
                player.getHungerManager().setFoodLevel(12);
                player.getHungerManager().setSaturationLevel(0);
            }
            // STAGED for its first second, as at its first life's beginning: a new life begins its gathering afresh.
            if (again[0] >= 0 && tick <= again[0] + 20)
                f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player, "STAGED: the trip's gathering given up");
        }, (crossed, food, held, holds, lowest, done) -> {
            String lives = "died at " + died[0] + ", back at its portal at " + again[0] + "; " + done;
            context.assertTrue(again[0] >= 0 && again[0] <= 400, "Its second life begun by tick 400: " + lives);
            context.assertTrue(crossed < 0, "Not through in its second life by tick 1200: " + lives);
            context.assertTrue(holds.size() > before[0], "Held again in its second life: " + lives);
        });
    }

    /**
     * Morsel (F-25c4ea1): held for food at a bar of 17, unhurt, one raw mutton comes to it (STAGED, laid at its feet, as 202 Sol's one at 214227): through within {@value #MORSEL_WITHIN} ticks of it, the mutton in its bag. Without the
     * change it eats it, is at 19 with nothing, and is held on.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryMorsel", tickLimit = 3000)
    public void nearFullItKeepsWhatItCaughtAndGoesThroughWithIt(TestContext context) {
        int[] laid = {-1};
        run(context, "Morsel", 17, 3f, 0, OPEN, 1000, 1000, -1, player -> { }, (f, player, tick, holds) -> morsel(player, tick, holds, laid, 20), (crossed, food, held, holds, lowest, done) -> {
            context.assertTrue(laid[0] >= 0, "The mutton laid: " + done);
            context.assertTrue(crossed >= 0 && crossed <= laid[0] + MORSEL_WITHIN, "Through within " + MORSEL_WITHIN + " ticks of the mutton at " + laid[0] + ": " + done);
            context.assertTrue(held == 1, "With the mutton in its bag: " + done);
        });
    }

    /** Morselhurt (F-25c4ea1), a guard: the same at 12 health: it eats it within {@value #MORSEL_WITHIN} ticks. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "hungryMorselHurt", tickLimit = 3000)
    public void hurtItEatsWhatItCaughtInItsHold(TestContext context) {
        int[] laid = {-1}, ate = {-1};
        run(context, "Morselhurt", 17, 0f, 0, OPEN, 1000, 1000, -1, player -> { }, (f, player, tick, holds) -> {
            morsel(player, tick, holds, laid, 12);
            if (laid[0] >= 0 && ate[0] < 0 && player.getHungerManager().getFoodLevel() > 17) ate[0] = tick;
        }, (crossed, food, held, holds, lowest, done) ->
            context.assertTrue(laid[0] >= 0 && ate[0] >= 0 && ate[0] <= laid[0] + MORSEL_WITHIN, "Eaten within " + MORSEL_WITHIN + " ticks of the mutton at " + laid[0] + ", at " + ate[0] + ": " + done));
    }

    /** STAGED: 60 ticks in, its hold on, its bar put to 17 and its health to {@code health}, one raw mutton at its feet. */
    private static void morsel(net.minecraft.server.network.ServerPlayerEntity player, int tick, List<String> holds, int[] laid, float health) {
        if (laid[0] >= 0 || tick < 60 || holds.isEmpty() || !player.isOnGround() || player.getServerWorld().getRegistryKey() != World.OVERWORLD) return;
        laid[0] = tick;
        player.getHungerManager().setFoodLevel(17);
        player.setHealth(health);
        var meat = new net.minecraft.entity.ItemEntity(player.getServerWorld(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.MUTTON), 0, 0, 0);
        player.getServerWorld().spawnEntity(meat);
    }

    /** What a case stages as it goes, asked each tick of its watch. */
    interface Stage {
        void tick(NativePaidSkillsGameTests.Fixture f, net.minecraft.server.network.ServerPlayerEntity player, int tick, List<String> holds);
    }

    /** How long it is watched over there once let through hungry. */
    private static final int STAYS = 1000;

    /** How far round its plot a portal is looked for: past what a player sees from its start. */
    private static final int STRAY_WITHIN = 48;

    /**
     * Any portal standing round the plot before the case lights its own, taken away until it ends (F-22c171). Provisioned
     * once saw one at the edge of the plot of the case before it, ahead of its own, and spent its watch on the way to it.
     * Where each stood and on what is logged, since how it came there is not known. Its own is lit after this, and one
     * test runs at a time here, so no live test's portal is touched.
     */
    private static void strayPortalsTakenAway(TestContext context, String name) {
        var world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 3));
        world.getPointOfInterestStorage().getInSquare(t -> t.matchesKey(net.minecraft.world.poi.PointOfInterestTypes.NETHER_PORTAL), at, STRAY_WITHIN,
                net.minecraft.world.poi.PointOfInterestStorage.OccupationStatus.ANY).forEach(poi -> {
            BlockPos cell = poi.getPos();
            KindredMod.LOGGER.info("STRAY {} portal at {} before its own is lit: {} there, {} under it, {} from its plot's middle, world tick {} (F-22c171)", name,
                    cell.toShortString(), world.getBlockState(cell).getBlock(), world.getBlockState(cell.down()).getBlock(),
                    cell.subtract(at).toShortString(), world.getTime());
        });
        int taken = FixtureGround.otherPortalsCleared(context, world, at, STRAY_WITHIN);
        KindredMod.LOGGER.info("STRAY {} {} taken away (F-22c171)", name, taken);
    }

    interface Check {
        void check(int crossed, int food, int held, List<String> holds, String done);
    }

    /** As {@link Check}, with the lowest its feet went, over the plot's floor, while its hold was on and not given up. */
    interface DepthCheck {
        void check(int crossed, int food, int held, List<String> holds, int lowest, String done);
    }

    private static void run(TestContext context, String name, int food, float saturation, int bread, int ground, int watch, Check check) {
        run(context, name, food, saturation, bread, ground, watch, (crossed, atFood, held, holds, lowest, done) -> check.check(crossed, atFood, held, holds, done));
    }

    private static void run(TestContext context, String name, int food, float saturation, int bread, int ground, int watch, DepthCheck check) {
        run(context, name, food, saturation, bread, ground, watch, 1000, -1, player -> { }, check);
    }

    /** As above, {@code kit} given over the trip's own before its goal starts. */
    private static void run(TestContext context, String name, int food, float saturation, int bread, int ground, int watch,
                            java.util.function.Consumer<net.minecraft.server.network.ServerPlayerEntity> kit, DepthCheck check) {
        run(context, name, food, saturation, bread, ground, watch, 1000, -1, kit, check);
    }

    private static void run(TestContext context, String name, int food, float saturation, int bread, int ground, int watch, long time, int lightLeft,
                            java.util.function.Consumer<net.minecraft.server.network.ServerPlayerEntity> kit, DepthCheck check) {
        run(context, name, food, saturation, bread, ground, watch, time, lightLeft, kit, (f, player, tick, holds) -> { }, player -> { }, check);
    }

    private static void run(TestContext context, String name, int food, float saturation, int bread, int ground, int watch, long time, int lightLeft,
                            java.util.function.Consumer<net.minecraft.server.network.ServerPlayerEntity> kit, Stage stage, DepthCheck check) {
        run(context, name, food, saturation, bread, ground, watch, time, lightLeft, kit, stage, player -> { }, check);
    }

    private static void run(TestContext context, String name, int food, float saturation, int bread, int ground, int watch, long time, int lightLeft,
                            java.util.function.Consumer<net.minecraft.server.network.ServerPlayerEntity> kit,
                            java.util.function.Consumer<net.minecraft.server.network.ServerPlayerEntity> each, DepthCheck check) {
        run(context, name, food, saturation, bread, ground, watch, time, lightLeft, kit, (f, player, tick, holds) -> { }, each, check);
    }

    /** As above at {@code time} of day, {@code stage} and {@code each} run every tick; with {@code lightLeft} 0 or more, that much light left of its hold once it is on (STAGED), and watched {@link #STAYS} ticks more once through. */
    private static void run(TestContext context, String name, int food, float saturation, int bread, int ground, int watch, long time, int lightLeft,
                            java.util.function.Consumer<net.minecraft.server.network.ServerPlayerEntity> kit, Stage stage,
                            java.util.function.Consumer<net.minecraft.server.network.ServerPlayerEntity> each, DepthCheck check) {
        var f = new NativePaidSkillsGameTests.Fixture(context, writer -> writer, true);
        List<String> holds = new CopyOnWriteArrayList<>(), steps = new CopyOnWriteArrayList<>();
        var appender = new AbstractAppender("hungryCrossing" + name, null, null, true, Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent event) {
                String line = event.getMessage().getFormattedMessage();
                if (line.startsWith(name + " crossing held")) holds.add(line);
                if (line.startsWith(name + " steps through the portal")) steps.add(line);
            }
        };
        var logContext = (org.apache.logging.log4j.core.LoggerContext) LogManager.getContext(false);
        var root = logContext.getConfiguration().getRootLogger();
        appender.start();
        root.addAppender(appender, null, null);
        logContext.updateLoggers();
        FixtureGround.whenDone(context, () -> { root.removeAppender(appender.getName()); logContext.updateLoggers(); appender.stop(); });
        int[] ticks = {0}, crossed = {-1}, atFood = {-1}, atHeld = {-1}, back = {-1}, lowest = {Integer.MAX_VALUE};
        boolean[] logged = {false}, lit = {false};
        StringBuilder trail = new StringBuilder();
        String[] last = {""};
        context.createTimedTaskRunner()
                .createAndAdd(() -> context.assertTrue(f.runtime.isReady(), "Ready"))
                .createAndAdd(() -> f.runtime.createNative(f.source, name))
                .createAndAdd(() -> f.established(context))
                .createAndAdd(() -> context.assertTrue(f.player().isOnGround(), "Standing"))
                .createAndAdd(() -> {
                    var world = context.getWorld();
                    if (ground != OPEN) {
                        // The rock round its chamber: stone under a grass surface at Y 12, or obsidian, sealed.
                        int far = ground == SHAFT || ground == FORAGE ? 21 : 10;
                        FixtureGround.keep(context, context.getAbsolutePos(new BlockPos(-3, 0, -3)), context.getAbsolutePos(new BlockPos(far, 16, 14)));
                        var rock = (ground == SEALED ? Blocks.OBSIDIAN : Blocks.STONE).getDefaultState();
                        for (int x = -2; x <= far - 1; x++) for (int z = -2; z <= 13; z++) {
                            for (int y = 1; y <= 11; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), rock);
                            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 12, z)), (ground == SEALED ? Blocks.OBSIDIAN : Blocks.GRASS_BLOCK).getDefaultState());
                            for (int y = 13; y <= 16; y++) world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                        }
                    }
                    strayPortalsTakenAway(context, name);
                    NativeStrongholdGameTests.litPortal(context);
                    // The chamber's roof: litPortal opens Y 2 to 7 over the floor; the rock above it closes it in.
                    world.setTimeOfDay(time);
                    if (ground == SHAFT || ground == FORAGE) {
                        // Its own stair from the chamber up to the surface, along z 7 eastward, three high (as its climb out
                        // leaves one), its top at (19, 13, 7) on the grass.
                        for (int k = 0; k <= 11; k++) for (int y = 2 + k; y <= 4 + k; y++) {
                            world.setBlockState(context.getAbsolutePos(new BlockPos(8 + k, y, 7)), Blocks.AIR.getDefaultState());
                        }
                        if (ground == FORAGE) {
                            // The surface's edge fenced round (x -2 to 20, z -2 to 13), only so the cow stays on it; the cow
                            // loose on the grass at (8, 13, 2): about 12 from the stair's top, nothing between. The fence on
                            // a rim of whole blocks (F-22c170): the beef of a cow killed against a fence on the grass lay in
                            // the fence's own cell, where no walk goes, and the player went through hungry.
                            for (int x = -2; x <= 20; x++) for (int z = -2; z <= 13; z++) {
                                if (x == -2 || x == 20 || z == -2 || z == 13) {
                                    world.setBlockState(context.getAbsolutePos(new BlockPos(x, 13, z)), Blocks.STONE.getDefaultState());
                                    world.setBlockState(context.getAbsolutePos(new BlockPos(x, 14, z)), Blocks.OAK_FENCE.getDefaultState());
                                }
                            }
                            context.spawnEntity(EntityType.COW, new BlockPos(8, 13, 2)).setPersistent();
                        }
                    }
                    var player = f.player();
                    BlockPos stand = context.getAbsolutePos(ground == SHAFT ? new BlockPos(19, 13, 7) : new BlockPos(3, 2, 7));
                    player.refreshPositionAndAngles(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180, 0);
                    player.getInventory().clear();
                    NativeStrongholdGameTests.stockedForTheNether(player);
                    // The trip's food as the case has it: none, or a few bread.
                    player.getInventory().setStack(3, bread > 0 ? new ItemStack(Items.BREAD, bread) : ItemStack.EMPTY);
                    kit.accept(player);
                    player.setHealth(20);
                    player.getHungerManager().setFoodLevel(food);
                    player.getHungerManager().setSaturationLevel(saturation);
                    context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.STRONGHOLD) == 1, "Goal accepted");
                    // STAGED: the trip's own gathering given up before it began, as e40c6 202 Sol's was ("nothing more for the
                    // Nether trip to be had here; goes on without ... 12 food"), so the next thing is going through.
                    f.runtime.campaignForTest(f.id).followUps().end(dev.kindred.core.guide.Objective.NETHER_TRIP, player,
                            "STAGED: the trip's gathering given up");
                })
                .createAndAdd(() -> {
                    var player = f.player();
                    context.getWorld().setTimeOfDay(time);
                    ticks[0]++;
                    stage.tick(f, player, ticks[0], holds);
                    each.accept(player);
                    String progress = f.runtime.panelBots(Actor.console()).getFirst().goalProgress();
                    if (!progress.equals(last[0]) && trail.length() < 900) {
                        last[0] = progress;
                        trail.append(" @").append(ticks[0]).append(' ').append(progress).append(" (food ").append(player.getHungerManager().getFoodLevel()).append(");");
                    }
                    // Its depth while its hold is on (F-25c6j4): held, not given up, and still as hungry as the hold asks (food 6
                    // or less: fed, the hold is over and it goes to its portal); over the plot's floor, the plot's own Y.
                    if (!holds.isEmpty() && holds.stream().noneMatch(line -> line.contains("crossing held: given up"))
                            && player.getHungerManager().getFoodLevel() <= 6
                            && player.getServerWorld().getRegistryKey() == World.OVERWORLD) {
                        lowest[0] = Math.min(lowest[0], player.getBlockY() - context.getAbsolutePos(BlockPos.ORIGIN).getY());
                    }
                    var hold = f.runtime.campaignForTest(f.id).stronghold().crossingHoldForFixtures();
                    if (lightLeft >= 0 && !lit[0] && hold.held()) {
                        hold.litForFixtures(CrossingHold.LIGHT - lightLeft);
                        lit[0] = true;
                    }
                    if (crossed[0] >= 0 && back[0] < 0 && player.getServerWorld().getRegistryKey() == World.OVERWORLD) back[0] = ticks[0];
                    if (crossed[0] < 0 && player.getServerWorld().getRegistryKey() == World.NETHER) {
                        crossed[0] = ticks[0];
                        atFood[0] = player.getHungerManager().getFoodLevel();
                        String held = PortalRunCampaign.foodHeld(player);
                        atHeld[0] = held.equals("none") ? 0 : held.split(",").length;
                    }
                    context.assertTrue((crossed[0] >= 0 && (lightLeft < 0 || back[0] >= 0 || ticks[0] >= crossed[0] + STAYS)) || crossed[0] < 0 && ticks[0] >= watch, "Watching for the crossing: " + ticks[0]);
                })
                .createAndAdd(() -> {
                    String done = "crossed at " + crossed[0] + (back[0] < 0 ? "" : ", back at " + back[0]) + ", food " + atFood[0] + ", " + atHeld[0] + " food kind(s) held; " + holds.size()
                            + " hold line(s) " + (holds.isEmpty() ? "" : holds.getFirst()) + "; lowest while held " + lowest[0] + "; step lines " + steps + "; its steps:" + trail;
                    if (!logged[0]) {
                        logged[0] = true;
                        KindredMod.LOGGER.info("{}: {}", name, done);
                    }
                    check.check(crossed[0], atFood[0], atHeld[0], holds, lowest[0], done);
                    f.runtime.stop();
                })
                .createAndAdd(() -> context.assertTrue(f.runtime.shutdownComplete(), "Cleanup"))
                .completeIfSuccessful();
    }
}
