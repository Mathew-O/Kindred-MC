import sys,re
root,only,undone=sys.argv[1],sys.argv[2]=='1',sys.argv[3]=='1'
p=root+'/companion-server-adapter/src/gametest/java/dev/kindred/fabric/NativeLavaSideWalkGameTests.java';s=open(p).read()
def r(a,b):
    global s; assert s.count(a)==1,(a,s.count(a)); s=s.replace(a,b)
r(" * And Interrupted: Lavafall's walk cut off as a fight cuts one off, once by its take-off, and asked again.\n"," * And Interrupted: Lavafall's walk cut off as a fight cuts one off, once by its take-off, and asked again. Its end counts only once the walk asked for again has begun: until it is\n * admitted the record told is still the one cut off (F-22c272).\n")
r("""        boolean[] logged = {false}, cut = {!name.equals("Interrupted")};
""","""        boolean[] logged = {false}, cut = {!name.equals("Interrupted")}, begun = {cut[0]};
        String[] cutOff = {""};
""")
r("""                        cut[0] = f.runtime.interruptForFixtures(f.id, "A hostile mob is attacking; fight back first");
""","""                        cutOff[0] = f.runtime.nativeTaskForTest(f.id)[0];
                        cut[0] = f.runtime.interruptForFixtures(f.id, "A hostile mob is attacking; fight back first");
""")
r("""                    if (waiting[0] > 0) waiting[0]--;
""","""                    if (!begun[0] && cut[0]) {
                        String record = f.runtime.nativeTaskForTest(f.id)[0];
                        begun[0] = !record.isEmpty() && !record.equals(cutOff[0]);
                    }
                    if (waiting[0] > 0) waiting[0]--;
""")
r("boolean ended = tick[0] > 5 && player.isOnGround()","boolean ended = tick[0] > 5 && begun[0] && player.isOnGround()")
if only:
    parts=s.split('    @GameTest(')
    s=parts[0]+''.join(('    @GameTest(' if 'batchId = "lavaSideInterrupted"' in q.split('\n')[0] else '    // THROWAWAY @GameTest(')+q for q in parts[1:])
open(p,'w').write(s)
if undone:
    p=root+'/companion-server-adapter/src/main/java/dev/kindred/fabric/NativeGoToSkill.java';s=open(p).read()
    r("if (settling || lining || harmBy(from, next, navigator)) return jumpByHarm","if (false && (settling || lining || harmBy(from, next, navigator))) return jumpByHarm")
    open(p,'w').write(s)
