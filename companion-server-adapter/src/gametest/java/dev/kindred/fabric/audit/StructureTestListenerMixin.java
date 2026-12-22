package dev.kindred.fabric.audit;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.kindred.fabric.FixtureBounds;
import dev.kindred.fabric.GameTestMessages;
import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.WritableBookContentComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.test.GameTestState;
import org.spongepowered.asm.mixin.Mixin;

/** The test server's marks on a test, its beacon, glass and lectern, left out of {@link FixtureBounds} (F-22c75b). */
@Mixin(targets = "net.minecraft.test.StructureTestListener")
abstract class StructureTestListenerMixin {
    @WrapMethod(method = {"visualizeTest", "placeAboveBeacon"})
    private static void kindred$marking(GameTestState test, Block block, Operation<Void> original) {
        FixtureBounds.placing(true);
        try {
            original.call(test, block);
        } finally {
            FixtureBounds.placing(false);
        }
    }

    @WrapMethod(method = "createTestOutputLectern")
    private static void kindred$lectern(GameTestState test, String text, Operation<Void> original) {
        FixtureBounds.placing(true);
        try {
            original.call(test, text);
        } finally {
            FixtureBounds.placing(false);
        }
    }

    /**
     * A failed test's book, its one page within the 1024 characters a page can be saved with (F-22c154). Vanilla writes a
     * header ("&lt;class&gt;\n&lt;method&gt;\n(optional)\n-------------------\n") and then the failure's text on the same
     * page. A page over the limit failed the chunk's save, and that took the shard's server down, and every test after it.
     * The header is measured from vanilla's own book with no text, and the text is cut to the room left: once, here, for
     * every test, whether or not it cut its own message.
     */
    @WrapMethod(method = "createBookWithText")
    private static ItemStack kindred$fittedBook(String templatePath, boolean required, String text, Operation<ItemStack> original) {
        int header = pageLength(original.call(templatePath, required, ""));
        return original.call(templatePath, required, GameTestMessages.fit(text, WritableBookContentComponent.MAX_PAGE_LENGTH - header));
    }

    /** The length of a book's first page, or 0 for none. */
    private static int pageLength(ItemStack book) {
        WritableBookContentComponent content = book.get(DataComponentTypes.WRITABLE_BOOK_CONTENT);
        return content == null || content.pages().isEmpty() ? 0 : content.pages().get(0).raw().length();
    }
}
