"""Paths are of the machine it ran on. F-25c6n25's trial of 28 December: kept moments of e40c21 into WORKTREE's gametests, MOMENT=PLAYS..."""
import sys,json,pathlib,shutil
S=pathlib.Path('/tmp/claude-0/s/532408999086/scratchpad'); w=S/sys.argv[1]; R=w/'companion-server-adapter/src/gametest/resources/data/kindred_gametest/gametest'
src={'Sol-101020':'606','Kindred-84920':'101','Kindred-77720':'101'}
(R/'trial21').mkdir(exist_ok=True); (R/'structure/trial21').mkdir(exist_ok=True); out=[]
for a in sys.argv[2:]:
    m,n=a.split('='); s=src[m]; d=S/f'gc/c21/{s}/{s}/replays/world/{m}'; low=m.lower()
    j=json.load(open(d/'replay.json')); j['ticks']=7200; json.dump(j,open(R/f'trial21/{low}.json','w'))
    shutil.copy(d/'replay.snbt',R/f'structure/trial21/{low}.snbt')
    for i in range(int(n)): out.append(f'''    @GameTest(templateName = "kindred_gametest:trial21/{low}", batchId = "trial{low.replace('-','')}{i}", tickLimit = 8000)
    public void {low.replace('-','')}x{i}(TestContext c) {{ play(c, "{low}", {i}); }}
''')
(w/'companion-server-adapter/src/gametest/java/dev/kindred/fabric/RepTmpGameTests.java').write_text('''package dev.kindred.fabric;
import com.google.gson.JsonObject;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Vec3d;
/** Throwaway: never committed. */
public final class RepTmpGameTests implements net.fabricmc.fabric.api.gametest.v1.FabricGameTest {
'''+'\n'.join(out)+'''
    private static void play(TestContext context, String which, int run) {
        JsonObject replay;
        try {
            var file = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred_gametest").flatMap(mod -> mod.findPath("data/kindred_gametest/gametest/trial21/" + which + ".json")).orElseThrow();
            replay = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file)).getAsJsonObject();
        } catch (java.io.IOException unreadable) { throw new IllegalStateException(unreadable); }
        Vec3d[] from = {null};
        int[] n = {0}, first = {-1};
        double[] v = {0, 999, -999};
        ReplayGameTests.play(context, replay, "trial21-" + which + "-" + run, run + 1, 7200, body -> from[0] = body.getPos(), body -> {
            if (from[0] == null) return null;
            int t = n[0]++;
            double across = Math.hypot(body.getX() - from[0].x, body.getZ() - from[0].z), up = body.getY() - from[0].y;
            v[0] = Math.max(v[0], across); v[1] = Math.min(v[1], up); v[2] = Math.max(v[2], up);
            if (across >= 12 && first[0] < 0) first[0] = t;
            boolean dead = body.isDead() || body.getHealth() <= 0;
            if (t % 200 == 0 || dead || t == 7190) KindredMod.LOGGER.info(String.format(java.util.Locale.ROOT, "TRIAL21 %s %d %s %s t %d across %.1f up %.1f farthest %.1f first12 %d low %.1f high %.1f health %.1f",
                    which, run, body.getName().getString(), dead ? "DEAD" : t == 7190 ? "END" : "at", t, across, up, v[0], first[0], v[1], v[2], body.getHealth()));
            return dead ? "died" : t >= 7190 ? "" : null;
        });
    }
}
''')
