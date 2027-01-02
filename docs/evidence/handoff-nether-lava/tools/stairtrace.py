# Uncounted trace, never committed: each ground tick of the staircase, what the old check and the new one answer, the records' phases, the clock.
import sys
p=sys.argv[1]+'/companion-server-adapter/src/main/java/dev/kindred/fabric/NativeStairAction.java'
s=open(p).read()
a="    private Step ground() {\n        var player = body.entity();\n"
assert s.count(a)==1
s=s.replace(a,a+"        traceGround(player);\n")
b="    /** Standing still on the step while its records are readied: a step's width is all there is. */\n"
assert s.count(b)==1
s=s.replace(b,'''    private void traceGround(net.minecraft.server.network.ServerPlayerEntity player) {
        var use = placing == null ? ahead : placing;
        String phases = use == null ? "none" : use.stream().map(q -> q.settled ? "settled" : String.valueOf(q.admission == null ? null : q.admission.phase())).toList().toString();
        double y = player.getY(), up = player.isOnGround() ? y + 0.2 : y;
        int cell = feet == null ? Integer.MIN_VALUE : feet.getY();
        KindredMod.LOGGER.info("STAIRTRACE {} t{} ms{} step {} ground {} y {} old {} new {} vh2 {} records {}", player.getName().getString(), player.getServerWorld().getTime(),
                System.nanoTime() / 1_000_000, step, player.isOnGround(), y, (int) Math.floor(y) == cell, (int) Math.floor(up) == cell,
                player.getVelocity().horizontalLengthSquared(), phases);
    }

'''+b)
open(p,'w').write(s)
