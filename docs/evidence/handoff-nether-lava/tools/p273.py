D='/home/user/pn46/companion-server-adapter/src/gametest/java/dev/kindred/fabric/'
A='''                .createAndAdd(() -> context.assertTrue(f.player().getServerWorld() == nether && f.player().isOnGround(), "In the Nether, standing: " + f.player().getPos()))
'''
W="""                // Its ground ticks before a mob is put on it, or the ask for the fight doesn't find it and the step puts down another (F-22c273).
                .createAndAdd(() -> context.assertTrue(nether.shouldTickEntity(o[0]), "Its ground ticks"))
"""
for f in('NativeFightHopGameTests.java','NativeOffTheDropGameTests.java'):
    s=open(D+f).read(); assert s.count(A)==1,f; open(D+f,'w').write(s.replace(A,A+W))
