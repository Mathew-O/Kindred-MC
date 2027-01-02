A='/home/user/pnt/companion-server-adapter/src/main/java/dev/kindred/fabric/'
def ed(f,R):
    s=open(A+f).read()
    for a,b in R:
        assert s.count(a)==1,(f,s.count(a),a[:90]); s=s.replace(a,b)
    open(A+f,'w').write(s)
ed('NativePlayerSkills.java',[('Set.of("x", "y", "z", "dir", "n", "slot"), Set.of("crouch"), Set.of("place"),','Set.of("x", "y", "z", "dir", "n", "slot"), Set.of("crouch", "open"), Set.of("place"),')])
s=open(A+'PlayerRuntime.java').read(); a='NativeBridgeAction.Crouch.of(arguments.get("crouch")));'; assert s.count(a)==1
open(A+'PlayerRuntime.java','w').write(s.replace(a,'NativeBridgeAction.Crouch.of(arguments.get("crouch"))).leaving(net.minecraft.util.math.Direction.byName(arguments.get("open")));'))
ed('PortalRunCampaign.java',[('''        BlockPos feet = route.steps().getFirst().from();
        return Optional.of(new Task("native_bridge", coords(feet, Map.of("dir", along.asString(), "n", String.valueOf(run), "slot", String.valueOf(slot))),
                label + ": bridge " + run));''','''        BlockPos feet = route.steps().getFirst().from();
        var args = new java.util.HashMap<>(Map.of("dir", along.asString(), "n", String.valueOf(run), "slot", String.valueOf(slot)));
        // Where the way turns off the run's last block, no side goes in it (F-25c6n37).
        if (route.steps().size() > run) {
            var next = route.steps().get(run);
            Direction turn = Direction.fromVector(Integer.signum(next.to().getX() - next.from().getX()), 0, Integer.signum(next.to().getZ() - next.from().getZ()));
            if (turn != null && turn.getAxis() != along.getAxis()) args.put("open", turn.asString());
        }
        return Optional.of(new Task("native_bridge", coords(feet, args), label + ": bridge " + run));''')])
ed('NativeBridgeAction.java',[
(''' * <p>
 * Every block is its own durable''',''' * <p>
 * Over lava or a drop it wouldn't live through in the Nether, a run of {@link #SIDES_FROM} or more has sides (F-25c6n37): a block one up on each side of every block of it, set from the block before, which has
 * its own. A ghast's shot from the side threw a crouched player off a bare bridge twenty times in twenty and off one with sides never. Each is clicked on the front of the side before it, seen as the player
 * hangs over the edge; the first stand on the ground beside the start. One that can't be set is left out, and the bridge goes on without it.
 * <p>
 * Every block is its own durable'''),
('''    private static final double HANG = 0.3;
''','''    private static final double HANG = 0.3;
    /** The shortest open way that gets sides, the blocks left over beside its floor and them, and the ticks between two clicks (F-25c6n37). */
    static final int SIDES_FROM = 4, SPARE = 16, CLICK_TICKS = 4;
    /** Ticks a side is waited for before it is left out: its record late, or its face not in sight. */
    private static final int SIDE_WAIT = 12;
    /** What sides are made of: what holds against a fireball first. */
    private static final List<Item> SIDE_BLOCKS = List.of(net.minecraft.item.Items.COBBLESTONE, net.minecraft.item.Items.COBBLED_DEEPSLATE, net.minecraft.item.Items.BLACKSTONE,
            net.minecraft.item.Items.STONE, net.minecraft.item.Items.ANDESITE, net.minecraft.item.Items.DIORITE, net.minecraft.item.Items.GRANITE, net.minecraft.item.Items.TUFF,
            net.minecraft.item.Items.BASALT, net.minecraft.item.Items.NETHERRACK);
'''),
('''        final int index;
        ActionAdmission admission;''','''        final int index;
        /** A side's item and its slot, and the block and face it is clicked on; null for a block of the floor (F-25c6n37). */
        BlockItem item;
        int from = -1;
        BlockPos against;
        Direction face;
        ActionAdmission admission;'''),
('''    private Step result;
    private boolean halted, unknown;''','''    /** Whether this run has sides, the slot and block they are of, the ones to set next, and the side of the last block left open (F-25c6n37). */
    private boolean sided;
    private int sideSlot = -1;
    private BlockItem sideItem;
    private final java.util.ArrayDeque<Placement> sides = new java.util.ArrayDeque<>();
    private int sidesFor = -1, sideTicks, sidesSet, sidesLeft;
    private long clickedAt = Long.MIN_VALUE / 2;
    private Direction leave;
    private String bare;
    private Step result;
    private boolean halted, unknown;'''),
('''    /** The claim a bridge block holds on its cell''','''    /** The way goes on to {@code side} from the run's last block: no side there (F-25c6n37). */
    NativeBridgeAction leaving(Direction side) {
        leave = side;
        return this;
    }

    /** The claim a bridge block holds on its cell'''),
('''            begun = true;
        }
        if (!valid())''','''            begun = true;
            sided = hasSides(player);
            if (sided) planSides(0);
        }
        if (!valid())'''),
('''        float yaw = dir.getOpposite().asRotation();
        if (placed == count) {''','''        float yaw = dir.getOpposite().asRotation();
        if (sidesFor >= 0) {
            Step set = setSide(player, placed, now, yaw);
            if (set != null) return set;
        }
        if (placed == count) {'''),
('''                placedCells.add(current.cell);
                current = null;
''','''                placedCells.add(current.cell);
                current = null;
                clickedAt = now;
                // Its sides from here, before it steps onto it (F-25c6n37).
                if (sided && planSides(placedCells.size())) return steer(0, true, yaw);
'''),
('''        var p = new Placement(cell, i);
        p.claim = claims''','''        return record(new Placement(cell, i), resource);
    }

    /** {@code p} claimed and its record begun, or null with {@link #lastRefusal} set. */
    private Placement record(Placement p, String resource) {
        BlockPos cell = p.cell;
        p.claim = claims'''),
('''"; block=" + i + " of " + count''','''(p.item == null ? "; block=" : "; side=") + p.index + " of " + count'''),
('''        int blocks = player.getInventory().getStack(slot).isOf(blockItem) ? player.getInventory().getStack(slot).getCount() : 0;
        long owed = all.stream().filter(p -> !p.settled).count();''','''        int blocks = player.getInventory().getStack(slot).isOf(blockItem) ? player.getInventory().getStack(slot).getCount() : 0;
        long owed = all.stream().filter(p -> !p.settled && (p.item == null || p.from == slot)).count();'''),
('''        if (done && conserved(before, after, 1)) {
            p.admission.verify(after.description() + "; block=" + resource''','''        if (done && conserved(before, after, 1, blockItem)) {
            p.admission.verify(after.description() + "; block=" + resource'''),
('''        if (!done && conserved(before, after, 0) && open(world, p.cell)) {''','''        if (!done && conserved(before, after, 0, blockItem) && open(world, p.cell)) {'''),
('''    private boolean conserved(InventoryEvidence before, InventoryEvidence after, int spent) {''','''    private static boolean conserved(InventoryEvidence before, InventoryEvidence after, int spent, Item blockItem) {'''),
('''        boolean owed = all.stream().anyMatch(p -> !p.settled);''','''        boolean owed = all.stream().anyMatch(p -> !p.settled && p.item == null);'''),
('''            if (!NativeEdits.decide(player, current, EditPolicy.Kind.PLACE, p.cell, resource, policy.get()).allowed()) return false;''','''            if (!NativeEdits.decide(player, current, EditPolicy.Kind.PLACE, p.cell, p.item == null ? resource : Registries.BLOCK.getId(p.item.getBlock()).toString(), policy.get()).allowed()) return false;'''),
('''        out.put("crouch", crouch.name().toLowerCase());''','''        out.put("crouch", crouch.name().toLowerCase());
        if (sidesSet + sidesLeft > 0) out.put("sides", sidesSet + " set, " + sidesLeft + " left out");'''),
('''    private Step end(Step outcome) {
        body.stopInputs();
''','''    private Step end(Step outcome) {
        body.stopInputs();
        if (sidesSet + sidesLeft > 0) KindredMod.LOGGER.info("F-25c6n37: {} bridged {} of {} with sides from {}: {} set, {} left out, {} ticks{}", body.entity().getName().getString(), placedCells.size(), count,
                start.toShortString(), sidesSet, sidesLeft, ticks, bare == null ? "" : "; bare from there on: " + bare);
'''),
('''    /** An arrow in flight toward it, near''','''    /**
     * Whether the run gets sides (F-25c6n37): in the Nether, {@link #SIDES_FROM} or more of its blocks over lava or a drop it wouldn't live through, or going on from a bridge of its own that has them; no mob on foot
     * after it near; and blocks for all of it, the floor and both sides, with {@link #SPARE} over. Too few and it has none from the start, not sides that stop halfway.
     */
    private boolean hasSides(net.minecraft.server.network.ServerPlayerEntity player) {
        var world = player.getServerWorld();
        if (!world.getDimension().ultrawarm()) return false;
        boolean goesOn = body.footing.has(start.down()) && besideStart(true) == 2;
        int deadly = 0;
        for (int i = 1; i <= count; i++) if (deadlyUnder(player, i)) deadly++;
        if (deadly < SIDES_FROM && !(goesOn && deadly > 0) || onFootAfterIt(player)) return false;
        int sidesWanted = 2 * count + 2, all = 0;
        for (int s = 0; s < 36; s++) if (SIDE_BLOCKS.contains(player.getInventory().getStack(s).getItem()) || player.getInventory().getStack(s).isOf(blockItem)) all += player.getInventory().getStack(s).getCount();
        if (all < count + sidesWanted + SPARE) return told("too few blocks, " + all + " for " + (count + sidesWanted + SPARE));
        for (Item item : SIDE_BLOCKS) {
            for (int s = 0; s < 9 && sideSlot < 0; s++) {
                var stack = player.getInventory().getStack(s);
                if (stack.isOf(item) && stack.getCount() >= sidesWanted + (s == slot ? count : 0)) sideSlot = s;
            }
            if (sideSlot >= 0) break;
        }
        if (sideSlot < 0) return told("no slot of its hotbar has blocks enough for sides");
        sideItem = (BlockItem) player.getInventory().getStack(sideSlot).getItem();
        if (besideStart(false) == 0) return told("nothing to set the first side on or against");
        return true;
    }

    private boolean told(String why) {
        KindredMod.LOGGER.info("F-25c6n37: {} bridges {} from {} without sides: {}", body.entity().getName().getString(), count, start.toShortString(), why);
        return false;
    }

    /** How many of the two cells beside the start have a full block already, or, not {@code standing}, ground to set one on. */
    private int besideStart(boolean standing) {
        var world = body.entity().getServerWorld();
        int have = 0;
        for (Direction side : new Direction[] {dir.rotateYClockwise(), dir.rotateYCounterclockwise()}) {
            BlockPos at = start.offset(side);
            if (NativeStairAction.solid(world, at) || !standing && open(world, at) && NativeStairAction.solid(world, at.down())) have++;
        }
        return have;
    }

    private static boolean onFootAfterIt(net.minecraft.server.network.ServerPlayerEntity player) {
        return !Threats.in(player.getServerWorld(), player.getBoundingBox().expand(NEAR_MOB), mob -> mob.isAlive() && mob.getTarget() == player && Threats.melee(mob)
                && mob.squaredDistanceTo(player) <= NEAR_MOB * NEAR_MOB).isEmpty();
    }

    /** Lava under the {@code i}th cell, or a drop it wouldn't live through, as {@link #danger} sees them. */
    private boolean deadlyUnder(net.minecraft.server.network.ServerPlayerEntity player, int i) {
        var world = player.getServerWorld();
        BlockPos column = cell(i);
        for (int down = 0; down <= SIGHT_DOWN; down++) {
            BlockPos at = column.down(down);
            if (!world.isChunkLoaded(at) || at.getY() < world.getBottomY()) return true;
            if (world.getFluidState(at).isIn(FluidTags.LAVA)) return true;
            if (!world.getBlockState(at).getCollisionShape(world, at).isEmpty()) return Math.max(0, start.getY() - (at.getY() + 1) - 3) >= player.getHealth() - 1;
        }
        return true;
    }

    /** The sides of the {@code i}th block readied, 0 the start's own; false with none to set. */
    private boolean planSides(int i) {
        sides.clear();
        var player = body.entity();
        var world = player.getServerWorld();
        if (i > 0 && onFootAfterIt(player)) {
            sided = false;
            bare = "a mob on foot after it";
            return false;
        }
        String resource = Registries.BLOCK.getId(sideItem.getBlock()).toString();
        for (Direction side : new Direction[] {dir.rotateYClockwise(), dir.rotateYCounterclockwise()}) {
            if (i == count && side == leave) continue;
            BlockPos cell = start.offset(dir, i).offset(side), before = i == 0 ? cell.down() : cell.offset(dir.getOpposite());
            if (NativeStairAction.solid(world, cell)) continue;
            boolean held = player.getInventory().getStack(sideSlot).isOf(sideItem) && player.getInventory().getStack(sideSlot).getCount() > (sideSlot == slot ? count - i : 0) + sides.size();
            if (!held || !open(world, cell) || !NativeStairAction.solid(world, before) || !NativeEdits.decide(player, setup.get(), EditPolicy.Kind.PLACE, cell, resource, policy.get()).allowed()) {
                sidesLeft++;
                continue;
            }
            var p = new Placement(cell, i);
            p.item = sideItem;
            p.from = sideSlot;
            p.against = before.toImmutable();
            p.face = i == 0 ? Direction.UP : dir;
            if (record(p, resource) == null) {
                sidesLeft++;
                continue;
            }
            sides.add(p);
        }
        sidesFor = sides.isEmpty() ? -1 : i;
        sideTicks = 0;
        return sidesFor >= 0;
    }

    /** One tick of setting them, still and crouched at the edge; null once they are set or left out. */
    private Step setSide(net.minecraft.server.network.ServerPlayerEntity player, int placed, long now, float yaw) {
        Placement p = sides.peek();
        if (p == null) {
            sidesFor = -1;
            return null;
        }
        if (p.admission.phase() == ActionAdmission.Phase.BLOCKED) {
            unknown = true;
            return end(stopped("unverified", "Durable bridge acknowledgement is uncertain; reconcile", true));
        }
        if (++sideTicks > SIDE_WAIT) return leaveOut(p, placed, now, yaw);
        if (p.admission.phase() != ActionAdmission.Phase.READY || now - clickedAt < CLICK_TICKS || !player.isOnGround()) return steer(0, true, yaw);
        Vec3d point = Vec3d.ofCenter(p.against).add(p.face.getOffsetX() * 0.5, p.face.getOffsetY() * 0.5, p.face.getOffsetZ() * 0.5), eye = player.getEyePos();
        var hit = player.getServerWorld().raycast(new RaycastContext(eye, point.add(point.subtract(eye).normalize().multiply(0.1)), RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(p.against) || hit.getSide() != p.face) return steer(0, true, yaw);
        if (p.admission.take().isEmpty()) return leaveOut(p, placed, now, yaw);
        Vec3d to = point.subtract(eye);
        float turn = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), down = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalLength()));
        var world = player.getServerWorld();
        var before = InventoryEvidence.capture(body);
        boolean done = body.placeBlock(lease.get(), p.from, p.face == Direction.UP ? p.cell : p.cell, p.face, new NativePlayerBody.PlaceLook(turn, down, hit.getPos())) && world.getBlockState(p.cell).isOf(p.item.getBlock());
        var after = InventoryEvidence.capture(body);
        clickedAt = now;
        if (done && conserved(before, after, 1, p.item)) {
            p.settled = true;
            p.admission.verify(after.description() + "; side at " + p.cell.toShortString(), "Native bridge side verified");
            sidesSet++;
            sides.remove();
            sideTicks = 0;
            return steer(0, true, yaw);
        }
        p.settled = true;
        if (!done && conserved(before, after, 0, p.item) && open(world, p.cell)) {
            p.admission.noEffect(before.description() + "; nothing owned lost", "The side could not be set");
            sidesLeft++;
            sides.remove();
            sideTicks = 0;
            return steer(0, true, yaw);
        }
        unknown = true;
        p.admission.uncertain("Bridge side effect cannot be verified; reconcile");
        return end(stopped("unverified", "Bridge side effect cannot be verified; reconcile", true));
    }

    /** The side given up: its cell let go, the bridge goes on. */
    private Step leaveOut(Placement p, int placed, long now, float yaw) {
        p.settled = true;
        if (p.claim != null) {
            claims.release(p.claim);
            p.claim = null;
        }
        sidesLeft++;
        sides.remove();
        sideTicks = 0;
        return steer(0, true, yaw);
    }

    /** An arrow in flight toward it, near'''),
])
s=open(A+'OwnFootingHits.java').read(); a='    /** A hit, hurt or not'; assert s.count(a)==1
open(A+'OwnFootingHits.java','w').write(s.replace(a,'''    /** Whether {@code at} is one of the last blocks it set. */
    boolean has(BlockPos at) { return set.contains(at); }

'''+a).replace("Log only, read by no rule. The","Its lines are read by no rule. The"))
