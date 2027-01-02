#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad
bash $S/wrun.sh /home/user/pn45b NativeLavaFootingGameTests l273i 40 &
( until [ -s $S/chain74.out ]; do sleep 5; done; python3 $S/p273.py || { echo PATCHFAIL > $S/chain75.out; exit 1; }
  bash $S/wrun.sh /home/user/pn46 NativeFightHopGameTests,NativeOffTheDropGameTests,NativeSoulStandGameTests l273g 10
  bash $S/wrun.sh /home/user/pn46 NativeLavaFootingGameTests l273h 40 ) &
wait; echo ALL >> $S/chain75.out
