#!/bin/bash
# corp.sh RUNDIR TAG N : run scenes 63513 and 60851 alone N times
S=/tmp/claude-0/s/972100221791/scratchpad
cd $1
for n in $(seq 1 $3); do
  KINDRED_CORPUS_ONLY=f29e-on-292680596-echo-63513,e40a20-79a9aad-505-kindred-60851 timeout 1500 ./gradlew --max-workers=2 :companion-server-adapter:runCorpus > $S/runs/$2$n.log 2>&1
  echo "exit $?" >> $S/runs/$2$n.log
  cp companion-server-adapter/build/corpus-results.xml $S/runs/$2$n.xml 2>/dev/null
  python3 -I $S/dc_main.py $S/runs/$2$n.xml > /dev/null 2>&1
  for p in R7f91529_1 R79383a5_1; do d=$(grep -a -m1 "(Kindred) $p died at" $S/runs/$2$n.log | sed 's/.*: \(R[0-9a-f_]* [^(]*\)(tick.*/\1/'); echo "$n $p ${d:-alive}"; done >> $S/$2.txt
done; echo DONE >> $S/$2.txt
