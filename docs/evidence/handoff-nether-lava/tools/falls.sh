#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad
for x in "ps6 fln" "ps4 flm"; do set -- $x; ( for k in a:e40c14-7e487ea-101-kindred-218482 b:e40c14-7e487ea-8675309-kindred-118624; do $S/wrun.sh /home/user/$1 scene:${k#*:} $2_${k%%:*}_ 10; done ) & done; wait
