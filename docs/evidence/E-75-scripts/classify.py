#!/usr/bin/env python3
"""Sorts the call list from Calls.java by what an ordinary client would have.

Usage: classify.py calls.tsv overrides.tsv sites.tsv
Classes: sent, derived, server-only, unknown, action (something a client sends),
server-write (a change of server state that no client packet asks for directly).
"""
import re, sys
from collections import Counter

RULES = {}
def rule(cls, why, names):
    for n in names.split():
        RULES[n] = (cls, why)

# Sent: the server tells the client.
rule("sent", "block in a loaded chunk", "getBlockState getFluidState getBlock isOf isIn isAir isReplaceable getSection hasAny isStill isMature hasBlockEntity getAxis")
rule("sent", "position of self or of a tracked entity", "getPos getBlockPos getX getY getZ getBlockX getBlockY getBlockZ getEyePos getEyeY getYaw getPitch getHeadYaw getVelocity getBoundingBox supportingBlockPos getHorizontalFacing getRotationVec getRotationVector getStandingEyeHeight getWidth getChunkPos")
rule("sent", "entity state the server tracks to clients", "isAlive isDead isRemoved getHealth getMaxHealth getAbsorptionAmount getAir getMaxAir isOnFire isSleeping isSneaking isUsingItem isBlocking isFallFlying isInvisible isBaby isSheared isSaddled isTame isTamed isLeashed isIgnited getFuseSpeed getClientFuseTime getOwnerUuid getOwner getSleepingPosition getType getUuid getName getId getGameProfile getBodyParts getPhaseManager getRadius isSpectator isDisconnected getArmor getAttributeValue getAttributeInstance hasStatusEffect getStatusEffects getEquippedStack getMainHandStack getOffHandStack getArmorItems isHolding hasPassengers hasVehicle getVehicle getFirstPassenger getControllingPassenger")
rule("sent", "own inventory, hunger or screen", "getInventory getHungerManager currentScreenHandler playerScreenHandler getSlot slots getCursorStack experienceLevel selectedSlot abilities getAbilities")
rule("sent", "item stack data", "getCount getItem getDamage getMaxDamage getMaxCount getComponents getComponentChanges getEnchantments getEnchantmentEntries hasEnchantments isDamageable getMaterial")
rule("sent", "time, weather, border, biome, recipes, permissions", "getTime getTimeOfDay isNight isDay isRaining isThundering getWorldBorder getBiome getDimension getRegistryKey getBottomY getSeaLevel getTopSectionCoord getBottomSectionCoord getRecipeManager getRegistryManager hasPermissionLevel getPlayers getPlayerList getPlayer")
rule("sent", "sky and block light", "isSkyVisible getLightLevel")
# Derived: worked out from what is sent.
rule("derived", "worked out from blocks", "raycast canSee getCollisionShape getOutlineShape isSideSolidFullSquare isOpaqueFullCube isOpaque isFullCube blocksMovement getHardness isToolRequired isSuitableFor calcBlockBreakingDelta getMiningSpeedMultiplier getTopY getTopPosition isSpaceEmpty isInBuildLimit isChunkLoaded getChunk getWorldChunk canFallThrough")
rule("derived", "client computes it for its own body", "isOnGround isTouchingWater isSubmergedInWater isInLava isInsideWall isClimbing fallDistance horizontalCollision getAttackCooldownProgress getAttackCooldownProgressPerTick canConsume canInteractWithBlockAt canInteractWithEntity getPreferredEquipmentSlot getItemUseTime")
rule("derived", "follows from damage packets", "getAttacker getRecentDamageSource getLastAttackedTime getLastAttackTime getDamageTracker getDamageSources hurtTime maxHurtTime deathTime getRemovalReason")
rule("derived", "its own clock or own memory", "getTicks age getSpawnPointPosition getSpawnPointDimension distanceTo squaredDistanceTo")
rule("derived", "client can run this search itself", "getNavigation findPathTo fits matches test getMatchingStacks getIngredients canUseAsFuel")
rule("derived", "only if it saw the item fall", "getItemAge")
# Server-only: no client is told.
rule("server-only", "block entity data read as NBT", "createNbt")
rule("server-only", "a mob's chosen target", "getTarget getAttacking")
rule("server-only", "hidden entity timers", "getBreedingAge isInLove getFireTicks pickupDelay cannotPickup hasPortalCooldown getPortalCooldown")
rule("server-only", "world generation or server rules", "getSeed getGeneratorOptions getLootTable getPointOfInterestStorage getSpawnRadius canPlayerModifyAt isPvpEnabled")
rule("server-only", "fight, brain or mob internals", "getEnderDragonFight getBrain getOptionalRegisteredMemory")
rule("server-only", "server health", "getTickTimes getAverageNanosPerTick")
# Unknown: the name alone does not settle it.
rule("sent", "that a block entity is there (contents are counted at the read)", "getBlockEntity")
rule("unknown", "entity by id: sent only inside tracking range", "getEntity getEntityById getByUuid getPlayerByUuid getAliveEnderDragons")
rule("unknown", "other dimension or another player's world", "getOverworld getWorlds")
rule("unknown", "ender chest: contents only while open", "getEnderChestInventory")
rule("unknown", "own statistics: sent only on request", "getStatHandler getAdvancementTracker")
rule("sent", "entities near it (inside tracking range)", "getEntitiesByClass getOtherEntities collectEntitiesByType")
# Actions a client can send.
rule("action", "client sends this", "getLookControl startMovingTo attack swingHand interact interactBlock interactItem processBlockBreakingAction onSlotClick respawnPlayer setSneaking setSprinting setJumping jump setYaw setPitch setHeadYaw setForwardSpeed setSidewaysSpeed setInputs closeHandledScreen stopRiding startRiding trySleep wakeUp sendMessage dropSelectedItem consumeItem clearActiveItem")
# Server writes: no single client packet does this.
rule("server-write", "changes server state directly", "setStack removeStack offerOrDrop insertStack increment decrement split equipStack setCursorStack setBlockState breakBlock spawnEntity teleport updatePosition setPosition setVelocity setSpawnPoint changeGameMode discard addTicket setAttached markDirty addEnchantment setHealth playerTick travel move setCanPickUpLoot setPersistent openHandledScreen")

# Names too common to mean anything unless the receiver is a game type.
GAME_ONLY = set("getX getY getZ getPos getBlockPos getName getUuid getType getId getRadius test matches fits move split increment decrement getSlot slots getCount getItem isOf isIn age getOwner getSection getDamage getTime getDimension getBiome getTarget interact attack discard getPlayers sendMessage jump setPosition contains getHeight getWidth getCurrent".split())
SELF_TYPES = {"NativePlayer", "CompanionEntity"}
VALUE_TYPES = {"BlockPos", "Vec3d", "Box", "Vec3i", "ChunkPos", "BlockBox", "Mutable", "Text", "MutableText", "Identifier", "Direction", "GlobalPos",
               "Point", "Position", "BlockPoint", "Blocks", "Items", "Registries", "RegistryKeys", "NbtCompound", "NbtList", "DrawContext", "Rule", "Random"}
ENTITY_TEXT = re.compile(r"(?i)(player|body|entity|mob|foe|target|drop|creeper|enderman|piglin|crystal|dragon|animal|boat|cart|horse|villager|sheep|blaze|cube|hunter|shooter|attacker|owner|speaker|human|other|listener|stack|held|armor|state|world|level|\bit\b|\be\b|\bm\b)")
OTHER_PLAYER = re.compile(r"(?i)^(other|owner|speaker|human|listener|target|them|anyone|online|opponent|runner|hunter|builder|leader|person|teammate|peer|invited|seen|now|by|to|victim|giver|receiver|asker|viewer|mate|friend|partner)(\b|\()")

# Files that are not the player's own choices.
SETUP = re.compile(r"^(EvalBootstrap|EvalItemSources|ArenaSnapshots|DeathReplays|TurnFaultStage|PlaceSnapshotHook|TaskStartHook|PreparedNativePlayer|SeedRunner)\.java$")
LOGGING = re.compile(r"^(ExperienceTap|RunObserver|EncounterLog|PiglinFightLog|TickPauseLog|RecordGauge|ChronicleKeeper|ViewRecorder|WatchServer)\.java$")
SERVER = re.compile(r"^(Auction\w*|Market\w*|Faction\w*|MatchPresenter|TerritoryGuard|ServerCustomsKeeper|Kindred\w*|PlayerCommands|PlayerSaves|NativePlayerSaves|RosterGameProfiles|DurableFiles|\w+Store|\w+Mixin|\w+Accessor|\w+Invoker|PlacedChests|HuntCompass)\.java$")
# PlayerRuntime also hosts matches, builder mode, menus, commands and body admission.
HOST = re.compile(r"(?i)(match|duel|manhunt|speedrun|race|hunts?$|hunter|gearingHunter|build ?battle|voters?$|^vote|voting|builder|arena|plot|auction|market|faction(view|key|name|shub)|panelbots|"
                  r"limit(cap|offline|timezone|window)|worldmode|freeswitch|removal|^import|nativeconnection|createnative|detachnative|respawnnative|spawn(free|initial)|"
                  r"^findspawn|eligiblespawn|nativespawn|playerjoined|restorehold|compasses|tellrules|tells?operator|combatmodel|setcombatadvice|setdemonstrating|demonstrations|"
                  r"^(<init>|create|suspend)$)")
REPORT = re.compile(r"(?i)(command|hud|status|report|describe|announce|render|suggest|help)")

MOB_BODY = re.compile(r"^(CompanionEntity|FocusBehavior|FollowBehavior|MovementSkills|ChoreSkills)\.java$")

def use_of(path, method, logflag):
    name = path.rsplit("/", 1)[-1]
    if MOB_BODY.match(name): return "mob-body"
    if "/client/" in path or "/mixin/" in path: return "server-feature"
    if SETUP.match(name) or method.endswith("ForTest"): return "setup"
    if logflag == "cmd": return "server-feature"
    if LOGGING.match(name) or logflag == "log": return "log"
    if SERVER.match(name) or REPORT.search(method): return "server-feature"
    if name == "PlayerRuntime.java" and HOST.search(method): return "server-feature"
    return "decision"

def classify(kind, owner, rtype, recv, name):
    if kind == "field" and name == "random": return None
    if owner == "ours" and rtype not in SELF_TYPES: return None
    if name == "getEntity" and recv in ("source", "context"): return None
    if rtype in VALUE_TYPES: return None
    if name in ("getStack", "isEmpty", "size"):
        # An inventory read: whose it is decides.
        if re.search(r"(Furnace|Chest|Hopper|Barrel)\w*(Entity)?$|^Inventory$", rtype) or re.search(r"(?i)\b(chest|furnace|barrel|container|storage|hopper)\b", recv):
            return ("unknown", "container contents: sent only while its screen is open")
        if "getInventory" in recv or "playerScreenHandler" in recv: return ("sent", "own inventory")
        if name == "getStack" and (rtype in ("ItemEntity", "ItemStack") or re.search(r"(?i)drop|item|entity", recv)):
            return ("sent", "dropped item's stack")
        if name == "getStack" and re.search(r"(?i)inventory|slot|screen|handler|input|grid", recv + rtype): return ("sent", "slot of an open screen or own inventory")
        if rtype == "ItemStack": return ("sent", "item stack data")
        return None if name != "getStack" else ("unknown", "stack from an unnamed holder")
    # Only the player list's getPlayer is a read; other getPlayer calls hand over a command's sender.
    if name == "getPlayer" and "getPlayerManager" not in recv: return None
    if name == "broadcast" and "getPlayerManager" in recv: return ("action", "client sends this")
    # A mob's or an arrow's owner is sent; who threw a dropped item is not.
    if name == "getOwner" and (rtype == "ItemEntity" or re.match(r"(?i)(drop|item)\b", recv)): return ("server-only", "who threw a dropped item")
    hit = RULES.get(name)
    if not hit: return None
    if name in GAME_ONLY and owner != "game" and rtype not in SELF_TYPES:
        if rtype != "-" or not ENTITY_TEXT.search(recv): return None
    # Another player: a client is told less about them than about itself.
    if OTHER_PLAYER.match(recv) and rtype in ("ServerPlayerEntity", "PlayerEntity", "-"):
        if name in ("getInventory", "getHungerManager", "getSpawnPointPosition", "getSpawnPointDimension", "getEnderChestInventory"):
            return ("server-only", "another player's inventory, hunger or bed")
        if name in ("getPos", "getBlockPos", "getX", "getY", "getZ", "getBlockX", "getBlockY", "getBlockZ", "getEyePos", "distanceTo", "squaredDistanceTo", "getHealth", "getBoundingBox"):
            return ("unknown", "another player: sent only inside tracking range")
    return hit

def main(calls, overrides, out):
    fixed = {}
    for line in open(overrides):
        if line.strip() and not line.startswith("#"):
            f, n, name, cls, use, why = line.rstrip("\n").split("\t")
            fixed[(f, n, name)] = (cls, use, why)
    rows, used = [], set()
    for line in open(calls):
        path, ln, method, kind, owner, rtype, recv, name, logflag = line.rstrip("\n").split("\t")
        if "/src/main/" not in path: continue
        got = classify(kind, owner, rtype, recv, name)
        file = path.rsplit("/", 1)[-1]
        key = (file, ln, name)
        if key in fixed:
            cls, use, why = fixed[key]
            used.add(key)
            if use == "-": use = use_of(path, method, logflag)
            if cls == "none": continue
        elif got:
            (cls, why), use = got, use_of(path, method, logflag)
        else:
            continue
        rows.append((file, int(ln), method, name, recv, cls, use, why))
    rows.sort()
    with open(out, "w") as f:
        f.write("file\tline\tmethod\tname\treceiver\tclass\tuse\twhy\n")
        for r in rows: f.write("\t".join(map(str, r)) + "\n")
    stale = set(fixed) - used
    if stale: print("overrides that matched nothing:", stale, file=sys.stderr)
    t = Counter((r[5], r[6]) for r in rows)
    uses = ["decision", "log", "setup", "server-feature", "mob-body"]
    print("class".ljust(13), *(u.rjust(14) for u in uses), "total".rjust(8))
    for c in ["sent", "derived", "server-only", "unknown", "action", "server-write"]:
        print(c.ljust(13), *(str(t[c, u]).rjust(14) for u in uses), str(sum(t[c, u] for u in uses)).rjust(8))
    print("all".ljust(13), *(str(sum(v for (c, u2), v in t.items() if u2 == u)).rjust(14) for u in uses), str(len(rows)).rjust(8))

main(*sys.argv[1:4])
