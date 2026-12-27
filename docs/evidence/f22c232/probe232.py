import sys
p=sys.argv[1]+'/companion-server-adapter/src/gametest/java/dev/kindred/fabric/FixtureBounds.java';s=open(p).read()
def r(a,b):
    global s
    assert s.count(a)==1,(a,s.count(a)); s=s.replace(a,b)
r('''        if (PLACING.get()[0] > 0) return;
        var test = CURRENT.get();
''','''        probe(world, pos, state);
        if (PLACING.get()[0] > 0) return;
        var test = CURRENT.get();
''')
r('''    public static void exit(GameTestState test, GameTestState outer) {
        CURRENT.set(outer);
''','''    // THROWAWAY PROBE (F-22c232): fluid cells of the overworld by the test that last wrote them, read three ticks after it ended.
    private static final java.util.HashMap<Long, String> WET = new java.util.HashMap<>();
    private static final java.util.ArrayDeque<Object[]> DUE = new java.util.ArrayDeque<>();
    private static String lastTest = "none";
    private static net.minecraft.server.world.ServerWorld home;
    private static void probe(net.minecraft.world.World world, BlockPos pos, BlockState state) {
        if (!(world instanceof net.minecraft.server.world.ServerWorld here) || world.getRegistryKey() != net.minecraft.world.World.OVERWORLD || !here.getServer().isOnThread()) return;
        home = here;
        var test = CURRENT.get();
        if (state.getFluidState().isEmpty()) WET.remove(pos.asLong());
        else WET.put(pos.asLong(), test != null ? test.getTemplatePath() : lastTest);
    }
    public static void probeTick(boolean all) {
        while (home != null && !DUE.isEmpty() && (all || (long) DUE.peek()[0] <= home.getServer().getTicks())) {
            var due = DUE.poll();
            var plot = (Box) due[2];
            int in = 0, out = 0; BlockPos first = null; BlockPos lo = null, hi = null;
            for (var it = WET.entrySet().iterator(); it.hasNext(); ) {
                var e = it.next();
                if (!e.getValue().equals(due[1])) continue;
                BlockPos p = BlockPos.fromLong(e.getKey());
                if (home.getFluidState(p).isEmpty()) continue;
                if (plot.contains(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5)) in++;
                else { out++; if (first == null) first = p; lo = lo == null ? p : BlockPos.min(lo, p); hi = hi == null ? p : BlockPos.max(hi, p); }
            }
            KindredMod.LOGGER.info("PROBE232 {} left {} fluid cells outside its plot, {} in it{}", due[1], out, in, first == null ? "" : "; from " + lo.toShortString() + " to " + hi.toShortString());
        }
    }

    public static void exit(GameTestState test, GameTestState outer) {
        CURRENT.set(outer);
        if (test.isCompleted() && home != null) { try { DUE.add(new Object[] {(long) home.getServer().getTicks() + 3, test.getTemplatePath(), test.getBoundingBox()}); } catch (RuntimeException unplaced) { } }
''')
r('''    public static GameTestState enter(GameTestState test) {
''','''    public static GameTestState enter(GameTestState test) {
        if (!test.isCompleted()) lastTest = test.getTemplatePath();
''')
i=s.index('    public static void install() {')+len('    public static void install() {')
s=s[:i]+'''
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> probeTick(false));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> probeTick(true));'''+s[i:]
open(p,'w').write(s)
