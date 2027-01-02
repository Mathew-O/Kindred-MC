#!/bin/bash
# ucomp.sh DIR OUT TESTS... : adapter unit tests in a slot
S=/tmp/claude-0/s/972100221791/scratchpad; d=$1 o=$2; shift 2
cd $d; a=""; for t in "$@"; do a="$a --tests *$t"; done
timeout 1500 ./gradlew --max-workers=2 :companion-server-adapter:compileGametestJava :companion-core:test :companion-server-adapter:test $a > $S/runs/$o.log 2>&1; echo "exit $?" >> $S/runs/$o.log
