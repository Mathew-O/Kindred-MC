import sys
A='companion-server-adapter/src/main/java/dev/kindred/fabric/'
p=A+'PlayerRuntime.java'; s=open(p).read()
def rep(a,b,n=1):
    global s
    assert s.count(a)==n,(s.count(a),a[:90]); s=s.replace(a,b)
# 1 bank search: climbable first
rep('''    private static java.util.Optional<BlockPos> lavaBankBeyond(ServerPlayerEntity player, BlockPos feetPos, java.util.function.Consumer<String> refused) {
        var world = player.getServerWorld();
''','''    private static java.util.Optional<BlockPos> lavaBankBeyond(ServerPlayerEntity player, BlockPos feetPos, java.util.function.Consumer<String> refused) {
        // In lava, one it can climb before any other (F-25c6n36): from lava one deep its hop ends 1.8 to 1.9 up, and at a bank two up beside it, taken for the nearest, it hopped until it was dead.
        if (player.getServerWorld().getFluidState(feetPos).isIn(FluidTags.LAVA)) {
            var climbed = lavaBankBeyond(player, feetPos, refused, bank -> climbsOutTo(player, feetPos, bank));
            if (climbed.isPresent()) return climbed;
        }
        return lavaBankBeyond(player, feetPos, refused, bank -> true);
    }

    /**
     * Whether it climbs out of the lava onto {@code bank} (F-25c6n36): its feet there at most one over the top cell of the lava it leaves, the last of it on the straight way there. The top of that lava, not
     * its own feet: it may be deep down.
     */
    static boolean climbsOutTo(ServerPlayerEntity player, BlockPos feetPos, BlockPos bank) {
        var world = player.getServerWorld();
        Vec3d from = player.getPos(), to = Vec3d.ofBottomCenter(bank);
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(to.x - from.x, to.z - from.z) / 0.25)), top = lavaTop(world, feetPos);
        for (int i = steps; i >= 0; i--) {
            double t = (double) i / steps;
            BlockPos column = BlockPos.ofFloored(from.x + (to.x - from.x) * t, feetPos.getY(), from.z + (to.z - from.z) * t);
            if (column.getX() == bank.getX() && column.getZ() == bank.getZ() || !world.getFluidState(column).isIn(FluidTags.LAVA)) continue;
            top = lavaTop(world, column);
            break;
        }
        return bank.getY() <= top + 1;
    }

    /** The highest cell of the lava that stands at {@code at}. */
    private static int lavaTop(net.minecraft.world.World world, BlockPos at) {
        BlockPos up = at;
        while (up.getY() < at.getY() + 16 && world.getFluidState(up.up()).isIn(FluidTags.LAVA)) up = up.up();
        return up.getY();
    }

    /** Blocks it sets into lava to climb out on (F-25c6n36): what it makes its ways of, and the Nether's own stone. None that burns. */
    private static final java.util.Set<net.minecraft.item.Item> LAVA_STEP = java.util.stream.Stream.concat(PortalRunCampaign.SEALING.stream(),
            java.util.stream.Stream.of(Items.BLACKSTONE, Items.BASALT, Items.SMOOTH_BASALT)).collect(java.util.stream.Collectors.toUnmodifiableSet());

    /** A block for a step out of lava: the cell it goes into and the hotbar slot it is in (F-25c6n36). */
    record LavaBlock(BlockPos cell, int slot) { }

    /**
     * In lava one deep, a block of its own to climb out on, as a person sets one (F-25c6n36): into the lava of the cell beside it, over a solid floor, the space over it open and its own body clear of it. The
     * nearest such cell; null with a bank beside it that it climbs, with no block for it in its hotbar, or in deeper lava, where there is nothing to set it on. Beside it and not under it: with no wall to push
     * against its swim ends 0.9 up, under the top of a block at its feet.
     */
    static LavaBlock lavaBlock(ServerPlayerEntity player, BlockPos feetPos) {
        var world = player.getServerWorld();
        if (!world.getFluidState(feetPos).isIn(FluidTags.LAVA) || world.getFluidState(feetPos.up()).isIn(FluidTags.LAVA)
                || !world.getBlockState(feetPos.down()).isSideSolidFullSquare(world, feetPos.down(), net.minecraft.util.math.Direction.UP)) return null;
        int slot = -1;
        for (int s = 0; s < 9 && slot < 0; s++) if (LAVA_STEP.contains(player.getInventory().getStack(s).getItem())) slot = s;
        if (slot < 0) return null;
        var navigator = new NativeNavigator(world);
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        for (var side : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
            BlockPos cell = feetPos.offset(side);
            for (BlockPos bank : new BlockPos[] {cell, cell.up()}) if (navigator.standable(bank) && world.getFluidState(bank).isEmpty() && world.getFluidState(bank.down()).isEmpty()) return null;
            if (!world.getFluidState(cell).isIn(FluidTags.LAVA) || !world.getBlockState(cell).isReplaceable()
                    || !world.getBlockState(cell.down()).isSideSolidFullSquare(world, cell.down(), net.minecraft.util.math.Direction.UP)
                    || !openOver(world, cell.up()) || !openOver(world, cell.up(2)) || !PortalRunCampaign.mayWork(player, cell)
                    || !world.getOtherEntities(null, new net.minecraft.util.math.Box(cell), e -> e.isAlive() && !e.isSpectator() && e.intersectionChecked).isEmpty()) continue;
            double off = Vec3d.ofBottomCenter(cell).squaredDistanceTo(player.getX(), cell.getY(), player.getZ());
            if (off < nearest) {
                nearest = off;
                best = cell;
            }
        }
        return best == null ? null : new LavaBlock(best.toImmutable(), slot);
    }

    private static boolean openOver(net.minecraft.world.World world, BlockPos cell) {
        var state = world.getBlockState(cell);
        return world.getFluidState(cell).isEmpty() && !state.isIn(BlockTags.FIRE) && state.getCollisionShape(world, cell).isEmpty();
    }

    /** The block it set into the lava, while it still stands there to be climbed (F-25c6n36). */
    private static BlockPos lavaBlockSet(Entry entry, ServerPlayerEntity player, BlockPos feetPos) {
        BlockPos cell = entry.lavaBlockCell;
        var world = player.getServerWorld();
        return cell != null && cell.getY() == feetPos.getY() && cell.getSquaredDistance(feetPos) <= 2 && world.getBlockState(cell).isSideSolidFullSquare(world, cell, net.minecraft.util.math.Direction.UP)
                && openOver(world, cell.up()) && openOver(world, cell.up(2)) ? cell : null;
    }

    /** The search past its own cell for a bank that {@code takes} allows. */
    private static java.util.Optional<BlockPos> lavaBankBeyond(ServerPlayerEntity player, BlockPos feetPos, java.util.function.Consumer<String> refused, java.util.function.Predicate<BlockPos> takes) {
        var world = player.getServerWorld();
''')
rep('''                        if (hit.getType() != net.minecraft.util.hit.HitResult.Type.MISS) continue;
                        if (distance < anyDistance) {''','''                        if (hit.getType() != net.minecraft.util.hit.HitResult.Type.MISS || !takes.test(feet)) continue;
                        if (distance < anyDistance) {''')
# 2 candidates
rep('''            if (candidates.isEmpty() && (player.isInLava() || world.getFluidState(feetPos).isIn(FluidTags.LAVA))) {
                var bank = lavaBank(''','''            // First, in lava one deep, a block of its own set beside it and climbed (F-25c6n36).
            BlockPos blockSet = candidates.isEmpty() ? lavaBlockSet(entry, player, feetPos) : null;
            LavaBlock block = candidates.isEmpty() && blockSet == null && mayEdit ? lavaBlock(player, feetPos) : null;
            if (block != null) {
                BlockPos cell = block.cell();
                UUID taskId = UUID.nameUUIDFromBytes(("lava_block:" + entry.data.id() + ":" + cell.asLong() + ":" + server.getTicks() / 40).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                var candidate = new dev.kindred.core.TaskPreferences.Candidate(taskId, dev.kindred.core.TaskPreferences.Priority.URGENT, 99.0,
                        dev.kindred.core.TaskPreferences.Affinities.none(), new dev.kindred.core.TaskPreferences.Eligibility(true, true, true, true));
                if (!entry.inspecting) {
                    entry.lavaBlockTaskId = taskId;
                    entry.lavaBlockCell = cell;
                    if (server.getTicks() - entry.lavaBlockToldAt > 100) KindredMod.LOGGER.info("F-25c6n36: {} in lava one deep at {}, {} health, no bank beside it: sets {} into it at {} to climb out on", entry.data.displayName(),
                            feetPos.toShortString(), String.format(java.util.Locale.ROOT, "%.1f", player.getHealth()), Registries.ITEM.getId(player.getInventory().getStack(block.slot()).getItem()).getPath(), cell.toShortString());
                    entry.lavaBlockToldAt = server.getTicks();
                }
                candidates.add(new NativeTaskCandidate(candidate, "native_place", Map.of("x", String.valueOf(cell.getX()), "y", String.valueOf(cell.getY()), "z", String.valueOf(cell.getZ()),
                        "side", "up", "slot", String.valueOf(block.slot()))));
            } else if (blockSet != null) {
                BlockPos on = blockSet.up();
                UUID taskId = UUID.nameUUIDFromBytes(("lava_escape:" + entry.data.id() + ":" + on.asLong()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                var candidate = new dev.kindred.core.TaskPreferences.Candidate(taskId, dev.kindred.core.TaskPreferences.Priority.URGENT, 99.0,
                        dev.kindred.core.TaskPreferences.Affinities.none(), new dev.kindred.core.TaskPreferences.Eligibility(true, true, true, true));
                candidates.add(new NativeTaskCandidate(candidate, "native_lava_escape", Map.of("x", String.valueOf(on.getX()), "y", String.valueOf(on.getY()), "z", String.valueOf(on.getZ()))));
            }
            if (candidates.isEmpty() && (player.isInLava() || world.getFluidState(feetPos).isIn(FluidTags.LAVA))) {
                var bank = lavaBank(''')
# way out of lava knows it
rep('''        return cell != null ? "a step " + cell : in ? lavaBank(player, feet).map(bank -> "the dry ground at " + bank.toShortString()).orElse(null) : null;''',
'''        if (cell != null) return "a step " + cell;
        var block = lavaBlock(player, feet);
        if (block != null) return "a block of its own at " + block.cell().toShortString();
        return in ? lavaBank(player, feet).map(bank -> "the dry ground at " + bank.toShortString()).orElse(null) : null;''')
# interrupt exemption
rep('''        // Nor a meal while alight and nothing more: the fire burns on through a step aside, and the meal outlasts it (F-25c6n5).
        boolean eatingAlight''','''        // Nor the block it sets into the lava to climb out on (F-25c6n36).
        boolean settingInLava = entry.lavaBlockTaskId != null && entry.lavaBlockTaskId.equals(entry.currentTaskId) && "native_place".equals(entry.skillId);
        // Nor a meal while alight and nothing more: the fire burns on through a step aside, and the meal outlasts it (F-25c6n5).
        boolean eatingAlight''')
rep('''!coveringAlight && !onAlight && !diggingOut && !offHotFloor
                || creeperThreat''','''!coveringAlight && !onAlight && !diggingOut && !offHotFloor && !settingInLava
                || creeperThreat''')
rep('''        private UUID hotFloorTaskId;
''','''        private UUID hotFloorTaskId;
        /** The block being set into the lava to climb out on: its task, its cell, and when that was last told (F-25c6n36). */
        private UUID lavaBlockTaskId;
        private BlockPos lavaBlockCell;
        private long lavaBlockToldAt = Long.MIN_VALUE / 2;
''')
open(p,'w').write(s)
p=A+'NativePlayerSkills.java'; s=open(p).read()
rep('''            // Move with sprint to clear hazard rapidly
            if (!body.move(lease.get(), distance < 0.5 ? 0.4f : 1.0f, 0, false, true, yaw)) {''','''            // In lava on soul sand it wades a block in 50 to 75 ticks, 20 health: it swims, the jump held (F-25c6n36).
            boolean swims = player.isInLava() && (player.getServerWorld().getBlockState(player.getBlockPos()).isOf(Blocks.SOUL_SAND)
                    || player.getServerWorld().getBlockState(player.getBlockPos().down()).isOf(Blocks.SOUL_SAND));
            // Move with sprint to clear hazard rapidly
            if (!body.move(lease.get(), distance < 0.5 && !swims ? 0.4f : 1.0f, 0, swims, true, yaw)) {''')
open(p,'w').write(s)
