import re,sys
p='companion-server-adapter/src/gametest/java/dev/kindred/fabric/NativePortalCampaignGameTests.java'; t=open(p).read(); noisy=sys.argv[1]=='noisy'
name='goalExploresACaveAndMinesIronItCouldNotSeeAtFirst'
def f(m): return m[0] if m[2]==name else '    public void '+m[2]+'('
t,n=re.subn(r'(    @GameTest\([^\n]*\)\n(?:    @[^\n]*\n)*)    public void (\w+)\(',f,t); print(n,t.count('@GameTest('))
if noisy:
    i=t.index('public void '+name); a='context.assertTrue(f.runtime.startGoal(f.source, f.id, SurvivalGoal.NETHER_PORTAL) == 1, "Goal accepted");'; k=t.index(a,i)
    t=t[:k]+'''var w = context.getWorld(); var z = net.minecraft.entity.EntityType.ZOMBIE.create(w);
                    var c = f.player().getBlockPos(); z.refreshPositionAndAngles(c.getX() + 12.5, c.getY(), c.getZ() + 0.5, 0, 0);
                    z.setAiDisabled(true); z.setPersistent(); z.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); w.spawnEntity(z);
                    int[] left = {60}; context.runAtEveryTick(() -> { if (--left[0] == 0) z.discard(); });
                    '''+t[k:]
open(p,'w').write(t)
