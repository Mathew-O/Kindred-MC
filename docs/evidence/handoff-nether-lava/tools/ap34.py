p='companion-server-adapter/src/main/java/dev/kindred/fabric/PlayerRuntime.java'
s=open(p).read()
def sub(a,b):
    global s
    assert s.count(a)==1,(a[:70],s.count(a)); s=s.replace(a,b)
sub("""        boolean flame = PortalRunCampaign.combatTask(t) && entry.nativeBody != null && flameAtFeetOnly(entry.nativeBody.entity()) && retreatDirection(entry.nativeBody.entity()) != null;
""","""        boolean flame = PortalRunCampaign.combatTask(t) && entry.nativeBody != null && flameAtFeetOnly(entry.nativeBody.entity()) && retreatDirection(entry.nativeBody.entity()) != null;
        // In lava, or over it, with a way out: the same, the way out first (F-25c6n34). In e40c16's twenty games seven players were given their fight and had it cut 8 to 16 times in a spell, a step from dry ground,
        // until they were dead; none lived through a spell of lava with a fight in it.
        String out = PortalRunCampaign.combatTask(t) && entry.nativeBody != null ? wayOutOfLava(entry.nativeBody.entity()) : null;
        if (out != null && record) tellLavaFirst(entry, t.label(), out);
""")
sub("flame ? 90.0 : urgent ? 99.0 : 70.0,","flame || out != null ? 90.0 : urgent ? 99.0 : 70.0,")
sub("""    /**
     * Why a trip through a portal waits for the group (M-01e), or none:""","""    /**
     * In lava, or with lava for its floor, the way out there is as its hazard step offers it: the cell beside it, or in lava the nearest dry ground; null with neither, or by no lava
     * (F-25c6n34).
     */
    static String wayOutOfLava(ServerPlayerEntity player) {
        if (player == null) return null;
        BlockPos feet = player.getBlockPos();
        boolean in = player.isInLava() || player.getServerWorld().getFluidState(feet).isIn(FluidTags.LAVA);
        if (!in && !player.getServerWorld().getBlockState(supportOf(player)).isOf(Blocks.LAVA)) return null;
        String cell = retreatDirection(player);
        return cell != null ? "a step " + cell : in ? lavaBank(player, feet).map(bank -> "the dry ground at " + bank.toShortString()).orElse(null) : null;
    }

    /** Said as a fight first gives way to the way out of lava, once a spell: no more until it has not done so for two seconds (F-25c6n34). */
    private void tellLavaFirst(Entry entry, String fight, String out) {
        long now = server.getTicks();
        if (now - entry.lavaFirstAt > 40) KindredMod.LOGGER.info("F-25c6n34: {} in lava or over it at {}, {} health: out of it first, {}, then \\"{}\\"", entry.data.displayName(),
                entry.nativeBody.entity().getBlockPos().toShortString(), String.format(java.util.Locale.ROOT, "%.1f", entry.nativeBody.entity().getHealth()), out, fight);
        entry.lavaFirstAt = now;
    }

    /**
     * Why a trip through a portal waits for the group (M-01e), or none:""")
sub("""        if (aggression != null) return new java.util.ArrayList<>(aggression);
""","""        // But in lava, or over it, with a way out: out of it first (F-25c6n34); its answer to them was cut for the hazard each tick as any fight.
        String outOfLava = aggression != null && !aggression.isEmpty() ? wayOutOfLava(player) : null;
        if (outOfLava != null && !entry.inspecting) tellLavaFirst(entry, "its answer to who struck it", outOfLava);
        if (aggression != null && outOfLava == null) return new java.util.ArrayList<>(aggression);
""")
i=s.index("private long flameCutToldAt = "); j=s.index("\n",i)+1
decl=s[s.rindex("\n",0,i)+1:j]; print("decl:",decl)
ind=decl[:len(decl)-len(decl.lstrip())]
s=s[:j]+ind+"/** When a fight last gave way to the way out of lava (F-25c6n34). */\n"+ind+"private long lavaFirstAt = Long.MIN_VALUE / 2;\n"+s[j:]
open(p,'w').write(s)
