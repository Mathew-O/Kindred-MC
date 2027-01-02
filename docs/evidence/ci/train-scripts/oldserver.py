# oldserver.py <file>: the server's tick count set 100,000 on before each case (fixtures made by start/createTimedTaskRunner)
import sys
p=sys.argv[1]; t=open(p).read(); a='context.createTimedTaskRunner()'; assert a in t
t=t.replace(a,'''old(context).createTimedTaskRunner()'''); k=t.rindex('}')
t=t[:k]+'''    private static TestContext old(TestContext context) {
        try {
            var h = net.minecraft.server.MinecraftServer.class.getDeclaredField("ticks"); h.setAccessible(true); var s = context.getWorld().getServer();
            if (h.getInt(s) < 100_000) h.setInt(s, h.getInt(s) + 100_000);
            KindredMod.LOGGER.info("OLDSERVER {}", h.getInt(s));
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        return context;
    }
}
'''
open(p,'w').write(t)
