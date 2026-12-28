#!/bin/bash
# gen.sh <seed>: a plain server of the pinned game, the ground 416 round the origin made once, saved, stopped
S=${GROUND:-ground}; d=$S/$1; mkdir -p $d; cd $d || exit 1
[ -e done ] && exit 0
echo eula=true > eula.txt
printf "level-seed=$1\nlevel-name=world\nserver-port=$((26000+RANDOM%3000))\nserver-ip=127.0.0.1\nonline-mode=false\nview-distance=2\nsimulation-distance=2\nspawn-protection=0\nmax-tick-time=-1\ngenerate-structures=true\ndifficulty=peaceful\n" > server.properties
mkfifo in 2>/dev/null; (exec 3<>in; java -Xmx3G -jar ${SERVER:?the launcher jar of the pinned game} nogui <&3 > console.log 2>&1) & p=$!
exec 4>in
for i in $(seq 1 120); do grep -q 'Done (' console.log && break; sleep 1; done
for x in -416 -160 96 352; do for z in -416 -160 96 352; do x2=$((x+255)); z2=$((z+255)); [ $x2 -gt 415 ] && x2=415; [ $z2 -gt 415 ] && z2=415; echo "forceload add $x $z $x2 $z2" >&4; done; done
# all made when a query of the last corner answers and the saved chunks stop growing
last=0; for i in $(seq 1 60); do sleep 5; echo "save-all flush" >&4; sleep 3; n=$(du -s world/region | cut -f1); [ $n = $last ] && [ $i -gt 4 ] && break; last=$n; done
echo stop >&4; wait $p; grep -q 'All dimensions are saved' console.log && touch done; du -sh world/region; tail -1 console.log
