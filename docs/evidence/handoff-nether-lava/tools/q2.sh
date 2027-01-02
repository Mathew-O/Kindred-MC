S=/tmp/claude-0/s/972100221791/scratchpad
for i in 1 2 3 4 5 6 7 8 9 10; do $S/wrun.sh /home/user/pec NativeRodsHomeGameTests wrb2_${i}_ 1; cp /home/user/pec/companion-server-adapter/build/gametest-results.xml $S/runs/wrb2_$i.xml; done
rm -rf /home/user/pec/companion-server-adapter/build
$S/wrun.sh /home/user/pi16 NativePortalCampaignGameTests qcc 3
cd /home/user/pi16 && python3 $S/cvprobe.py quiet > $S/qcv.strip && $S/wrun.sh /home/user/pi16 NativePortalCampaignGameTests qcv 40
echo DONE > $S/q2.done
