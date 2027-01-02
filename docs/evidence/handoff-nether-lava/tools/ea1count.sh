#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad; C=NativeHungryCrossingGameTests,NativeHungryTripGameTests
while pgrep -f "^/bin/bash $S/runat.sh .*(stv_a[0-9]+)" >/dev/null; do sleep 3; done
cd /home/user/pea && git checkout -q -- . ; cd /home/user/pec && git checkout -q -- . && git checkout -q --detach 90cb9c073ad5fd68047035578034d68693aaa976
$S/wrun.sh /home/user/pea adapter:CrossingHoldTest,HungryTripTest,HoldGainsTest,PiglinOnwardStopTest ea5_u 1
grep -q 'exit 0' $S/ea5_u.txt || { echo "UNITS FAILED"; exit 1; }
$S/wrun.sh /home/user/pea $C ea5c_a 10 &
$S/wrun.sh /home/user/pec $C ea5c_b 10 &

wait
