S=/tmp/claude-0/s/972100221791/scratchpad
cd $1
timeout 7000 ./gradlew --max-workers=2 :companion-server-adapter:runCorpus > $S/runs/$2.log 2>&1; echo "exit $?" >> $S/runs/$2.log
cp companion-server-adapter/build/corpus-results.xml $S/runs/$2.xml
