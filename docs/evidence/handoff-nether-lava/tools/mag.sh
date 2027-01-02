#!/bin/bash
S=/tmp/claude-0/s/972100221791/scratchpad
until grep -q DONE $S/hfc_c.txt 2>/dev/null && grep -q DONE $S/sso_c.txt 2>/dev/null; do sleep 10; done
for x in "ps6 mgn" "ps4 mgm"; do set -- $x; ( for k in a:e40c14-7e487ea-101-kindred-268172 b:e40c14-7e487ea-101-kindred-218482; do $S/wrun.sh /home/user/$1 scene:${k#*:} $2_${k%%:*}_ 10; done ) & done; wait
