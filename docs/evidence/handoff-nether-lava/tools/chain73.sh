#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad; T=companion-server-adapter/src/gametest/java/dev/kindred/fabric/NativeLavaFootingGameTests.java
( bash $S/wrun.sh /home/user/pn46 NativeLavaFootingGameTests,NativeSoulStandGameTests l273a 20; bash $S/wrun.sh /home/user/pn46 NativeByItsToesGameTests,NativeSoulStandGameTests l273c 10 ) &
( until grep -qs 'DONE\|STOPPED' $S/swd.txt; do sleep 4; done; cd /home/user/pn46t && python3 - <<'P'
p='companion-server-adapter/src/gametest/java/dev/kindred/fabric/NativeLavaFootingGameTests.java';s=open(p).read()
import subprocess
new=open('/home/user/pn46/'+p).read()
i=s.index('    static String WHO = "";'); j=s.index('    private static void set(ServerWorld world')
w=s[i:j]; k=s.index('                    WHO = name;'); l=s.index('\n',k)+1; line=s[k:l]
new=new.replace('    private static void set(ServerWorld world',w+'    private static void set(ServerWorld world',1).replace('                    int r = costs ? 17 : 9;',line+'                    int r = costs ? 17 : 9;',1)
open(p,'w').write(new)
P
bash $S/wrun.sh /home/user/pn46t NativeLavaFootingGameTests,NativeSoulStandGameTests l273b 20 ) &
wait; echo ALL > $S/chain73.out
