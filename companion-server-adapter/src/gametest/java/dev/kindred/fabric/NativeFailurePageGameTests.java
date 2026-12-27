package dev.kindred.fabric;

import dev.kindred.fabric.audit.StructureTestListenerAccess;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.WritableBookContentComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.test.TestFunction;
import net.minecraft.test.TestFunctions;

/**
 * A failed test's book, its one page within the 1024 characters a page can be saved with, for every registered test
 * (F-22c154). On #747's CI a failure's page came to 1046 characters ("is too long: 1046, expected range [0-1024]"); the
 * chunk with its lectern could not be saved, and in STRONGHOLD's run that took the shard's server down with every test
 * after it. Vanilla's own book is made here, through the mixin's cut, as a failure makes it.
 */
public final class NativeFailurePageGameTests implements FabricGameTest {
    private static final int PAGE = WritableBookContentComponent.MAX_PAGE_LENGTH;

    /** The longest registered test's book, unrequired (its header one line longer), for a 5,000-character failure. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "failurePage", tickLimit = 20)
    public void theLongestTestsFailureOfFiveThousandCharactersFitsItsPage(TestContext context) {
        String longest = TestFunctions.getTestFunctions().stream().map(TestFunction::templatePath)
                .max(java.util.Comparator.comparingInt(String::length)).orElseThrow();
        String text = "x".repeat(5000);
        for (boolean required : new boolean[] {true, false}) {
            String page = page(StructureTestListenerAccess.kindred$book(longest, required, text));
            context.assertTrue(page.length() <= PAGE, "The longest test's page (" + longest + ", required " + required + "): "
                    + page.length() + " characters, over " + PAGE);
            context.assertTrue(page.endsWith(" ... (cut, 5000 chars)"), "Its cut said so: …" + page.substring(Math.max(0, page.length() - 40)));
        }
        // A message cut by GameTestMessages.cap, as many tests' are, still over the page before this change (#747: 1046).
        String capped = GameTestMessages.cap(text);
        int length = page(StructureTestListenerAccess.kindred$book(longest, false, capped)).length();
        context.assertTrue(length <= PAGE, "A capped message's page: " + length + " characters, over " + PAGE);
        context.complete();
    }

    /** At the page's edge: a text that just fits is kept whole, and one a character over is cut to the edge exactly. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "failurePage", tickLimit = 20)
    public void aFailureThatJustFitsIsKeptWholeAndOneCharacterOverIsCutToTheEdge(TestContext context) {
        String path = "nativefailurepagegametests.afailurethatjustfitsiskeptwholeandonecharacteroveriscuttotheedge";
        int header = page(StructureTestListenerAccess.kindred$book(path, true, "")).length();
        String fits = "y".repeat(PAGE - header);
        String whole = page(StructureTestListenerAccess.kindred$book(path, true, fits));
        context.assertTrue(whole.length() == PAGE && whole.endsWith(fits), "Just fitting: " + whole.length() + " characters, kept whole "
                + whole.endsWith(fits));
        String over = page(StructureTestListenerAccess.kindred$book(path, true, fits + "y"));
        context.assertTrue(over.length() <= PAGE && over.endsWith(" chars)"), "One over: " + over.length() + " characters, its cut said "
                + over.endsWith(" chars)"));
        context.complete();
    }

    /**
     * A limit missed at one try fails every try after it, though it holds again (F-22c181): the runner tries a failed step again, and a
     * limit asserted plainly there passed for a player done long after it.
     */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "failurePage", tickLimit = 20)
    public void aLimitMissedAtOneTryFailsEveryTryAfterIt(TestContext context) {
        var limit = new KeptLimit();
        limit.holds(context, true, "never said");
        limit.still(context);
        for (Runnable late : new Runnable[] {() -> limit.holds(context, false, "first"), () -> limit.holds(context, false, "second"),
                () -> limit.holds(context, true, "third"), () -> limit.still(context)}) {
            String said = null;
            try {
                late.run();
            } catch (net.minecraft.test.GameTestException failure) {
                said = failure.getMessage();
            }
            context.assertTrue("first".equals(said), "Its first failure said again: " + said);
        }
        context.complete();
    }

    private static String page(ItemStack book) {
        WritableBookContentComponent content = book.get(DataComponentTypes.WRITABLE_BOOK_CONTENT);
        return content == null || content.pages().isEmpty() ? "" : content.pages().get(0).raw();
    }
}
