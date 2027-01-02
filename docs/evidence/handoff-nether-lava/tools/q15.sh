S=/tmp/claude-0/s/972100221791/scratchpad; k=0
for N in f29e-on-31102026-sol-2245 e40c14-7e487ea-101-kindred-268172 e40c14-7e487ea-606-kindred-176897 e40c14-7e487ea-606-kindred-84922; do k=$((k+1)); $S/wrun.sh /home/user/$1 scene:$N mg15$2${k}_ 10; done; echo DONE > $S/mg15$2.done
