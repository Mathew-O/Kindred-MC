import sys
p='companion-server-adapter/src/main/java/dev/kindred/fabric/NativeFightAction.java'; s=open(p).read()
def r(a,b):
    global s
    assert s.count(a)==1,(s.count(a),a); s=s.replace(a,b)
if sys.argv[1]=='fix':
    r('''        if (moved && ready && (!jumping || falling)) {
''','''        // With the jump ruled out by the edge there is no fall to wait for: it strikes from the ground, stepping off or not.
        // Waiting on, a player with its back to lava and no step off it never swung at the mob on it (E-07e5).
        boolean grounded = jumping && !airborne && !behindSafe;
        if (moved && ready && (!jumping || falling || grounded)) {
''')
    r('''            decision = critical ? "strike, critical" : "strike";
            jumpedAt = -1;
''','''            decision = critical ? "strike, critical" : "strike";
            if (grounded) tellGrounded(player, target, stepping);
            jumpedAt = -1;
''')
    r('''    /**
     * Whether to jump for critical hits on {@code target}: not a creeper''','''    /** Says, at most once a second, that it strikes from the ground as an edge behind rules out the jump (E-07e5). */
    private void tellGrounded(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, boolean stepping) {
        long now = player.getServerWorld().getTime();
        if (now - groundedToldAt < 20) return;
        groundedToldAt = now;
        KindredMod.LOGGER.info("{} strikes {} from the ground, {}: an edge behind it rules out the jump (E-07e5)", player.getName().getString(),
                net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).getPath(), stepping ? "stepping off it" : "with no safe step off it");
    }

    /**
     * Whether to jump for critical hits on {@code target}: not a creeper''')
    r('''    private int ticks, unseen, hits, crits, unsafe, guardTicks;
''','''    /** When E-07e5's line was last said, the same. */
    private long groundedToldAt = Long.MIN_VALUE / 2;
    private int ticks, unseen, hits, crits, unsafe, guardTicks;
''')
else:
    r('''        record(player, target, visible, distance);
        if (!moved)''','''        watchIdle(player, target, visible, ready, distance);
        record(player, target, visible, distance);
        if (!moved)''')
    r('''    private void record(net.minecraft.server.network.ServerPlayerEntity player,''','''    /**
     * Log only (E-07e5): a mob that has the player as its target in strike reach for {@link #IDLE_TICKS} ticks in a row and no
     * swing made in them is said once a fight, with what the fight decided in each. In #844's CI a player stood 80 ticks among
     * magma cubes and never swung, and its log could not say why. The mob in reach need not be the one fought; the line tells
     * the two apart, and how many of the ticks its swing was ready and its target seen. Nothing the fight decides reads this.
     */
    private void watchIdle(net.minecraft.server.network.ServerPlayerEntity player, LivingEntity target, boolean visible, boolean ready, double distance) {
        if (idleTold) return;
        var near = player.getServerWorld().getEntitiesByClass(net.minecraft.entity.mob.MobEntity.class, player.getBoundingBox().expand(STRIKE_RANGE),
                mob -> mob.isAlive() && mob.getTarget() == player && player.distanceTo(mob) <= STRIKE_RANGE);
        if (hits != idleHits || near.isEmpty()) {
            idleHits = hits;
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

    private void record(net.minecraft.server.network.ServerPlayerEntity player,''')
    r('''    private int ticks, unseen, hits, crits, unsafe, guardTicks;
''','''    /** How long a mob is in reach with no swing made before the fight says so (log only, E-07e5). */
    private static final int IDLE_TICKS = 40;
    private boolean idleTold;
    private int idle, idleReady, idleSeen, idleHits;
    private final Map<String, Integer> idleDecisions = new java.util.TreeMap<>();
    private int ticks, unseen, hits, crits, unsafe, guardTicks;
''')
open(p,'w').write(s)
