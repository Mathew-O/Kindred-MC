import sys,re,json
R=sys.argv[1]+'/companion-server-adapter/src/gametest/';G=R+'java/dev/kindred/fabric/'
def edit(f,prs):
    s=open(G+f).read()
    for a,b in prs:
        assert s.count(a)==1,(f,a[:70],s.count(a)); s=s.replace(a,b)
    open(G+f,'w').write(s)
# where 707's ground was laid last; the wood trip's origin from it as in run 52117154146: 54 east and 49 south of its corner
edit('NativeLastPlaceGameTests.java',[("    private static void lay(TestContext context, BlockPos shift) {\n","    static BlockPos lastLow; // THROWAWAY (F-22c232)\n    private static void lay(TestContext context, BlockPos shift) {\n        lastLow = new BlockPos(X0, Y0, Z0).add(shift);\n")])
edit('NativeWoodTripGameTests.java',[("BlockPos o = origin[0] = context.getAbsolutePos(new BlockPos(40, 6, 40)).add(4000, 100, 0).toImmutable();",
 "BlockPos own = context.getAbsolutePos(new BlockPos(40, 6, 40)).add(4000, 100, 0), low = NativeLastPlaceGameTests.lastLow;\n                    BlockPos o = origin[0] = (low == null ? own : new BlockPos(low.getX() + 54, own.getY(), low.getZ() + 49)).toImmutable(); // THROWAWAY\n                    int wet = 0; for (BlockPos w : BlockPos.iterate(o.add(-WIDE - 9, -DEPTH, -WIDE - 9), o.add(20, HILL + 8, WIDE + 9))) if (!context.getWorld().getFluidState(w).isEmpty()) wet++;\n                    KindredMod.LOGGER.info(\"PAIR232 {} laid at {}, wet cells round it before: {}\", name, o.toShortString(), wet);")])
open(G+'NativePairGameTests.java','w').write('''package dev.kindred.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.CustomTestProvider;
import net.minecraft.test.TestFunction;

/** THROWAWAY (F-22c232): 707's portal, then the near miss beside it, ten times over. */
public final class NativePairGameTests implements FabricGameTest {
    @CustomTestProvider
    public java.util.Collection<TestFunction> pairs() {
        var out = new java.util.ArrayList<TestFunction>();
        for (int i = 0; i < 10; i++) {
            String n = String.format("%02d", i);
            out.add(new TestFunction("pair" + n + "a", "pair" + n + "a", EMPTY_STRUCTURE, LIMIT_A, 0, true, new NativeLastPlaceGameTests()::whereItCircledOver707sPortalItDigsDownToIt));
            out.add(new TestFunction("pair" + n + "b", "pair" + n + "b", FixtureGround.FIELD, 9000, 0, true, new NativeWoodTripGameTests()::aNearMissDoesNotSendItToTreesFarOff));
        }
        return out;
    }
}
'''.replace('LIMIT_A','9000'))
m=R+'resources/fabric.mod.json';j=json.load(open(m));j['entrypoints']['fabric-gametest'].append('dev.kindred.fabric.NativePairGameTests');json.dump(j,open(m,'w'),indent=2)
