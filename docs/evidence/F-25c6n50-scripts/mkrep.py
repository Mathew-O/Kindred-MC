import sys
w,out=sys.argv[1],[]
for spec in sys.argv[2:]:
    cls,m,tag,sky,n,lim,*tp=spec.split(',')
    for i in range(int(n)):
        out.append(f'''    @GameTest(templateName = {tp[0] if tp else "EMPTY_STRUCTURE"}, {"skyAccess = true, " if sky=="1" else ""}batchId = "rep{tag}{i:02d}", tickLimit = {lim})
    public void {tag.lower()}{i:02d}(net.minecraft.test.TestContext context) {{ KindredMod.LOGGER.info("REP {tag}{i:02d}"); {"" if m in ("far","longer") else "new "}{cls}{"" if m in ("far","longer") else "()"}.{m}(context); }}
''')
open(w+'/companion-server-adapter/src/gametest/java/dev/kindred/fabric/RepTmpGameTests.java','w').write('package dev.kindred.fabric;\n\nimport net.minecraft.test.GameTest;\n\n/** Throwaway: never committed. */\npublic final class RepTmpGameTests implements net.fabricmc.fabric.api.gametest.v1.FabricGameTest {\n'+'\n'.join(out)+'}\n')
