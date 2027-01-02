#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad
[ -n "$(ls $S/$3.txt $S/runs/$3[0-9]*.log 2>/dev/null)" ] && { echo "tag $3 used already" >&2; exit 2; }
# Not a Gradle build beside three servers: 23 Dec 00:21, one was killed for memory (dgc20). Compile with fewer running.
# Never "gradlew --stop": it stops the daemons driving every running count (23 Dec 00:21, wcb1, mcl1 and cna1 lost).
# wrun.sh RUNDIR CLASSES TAG N ; at most three test servers at once (18:00: four ran the machine out of memory)
for n in $(seq 1 $4); do
  # 26 Dec 14:09: test worlds of 9 and 7 GB filled the disk and voided three counts' last plays. A world over 2 GB goes before the next play.
  W=$1/companion-server-adapter/build/gametest/world; [ -d $W ] && [ $(du -sm $W | cut -f1) -gt 2000 ] && rm -rf $W
  [ $(df -m --output=avail /home | tail -1) -lt 2500 ] && { echo "STOPPED before $n: disk under 2.5 GB" >> $S/$3.txt; exit 3; }
  exec 9>$S/slot.lock; flock 9
  while [ $(pgrep -fc "^/bin/bash $S/runat.sh ") -ge 3 ]; do sleep 2; done
  RUNDIR=$1 $S/runat.sh $2 $3$n 9>&- &
  sleep 1; flock -u 9; wait $!
  echo "$n $(grep -a 'required tests' $S/runs/$3$n.log | sed 's/.*(Minecraft) //') $(tail -1 $S/runs/$3$n.log)" >> $S/$3.txt
done; echo DONE >> $S/$3.txt
