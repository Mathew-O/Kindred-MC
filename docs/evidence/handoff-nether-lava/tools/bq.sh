S=/tmp/claude-0/s/972100221791/scratchpad
$S/wrun.sh /home/user/ps2 NativeFireEdgeGameTests fm 10
cd /home/user/ps2 && git checkout -- . && git checkout -q --detach 1741aaa50 && [ "$(git rev-parse --short=9 HEAD)" = 1741aaa50 ] && $S/wrun.sh /home/user/ps2 NativePortalDoorstepGameTests,NativeClosedShelterGameTests nbb 10
