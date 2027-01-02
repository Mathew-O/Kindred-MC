S=/tmp/claude-0/s/972100221791/scratchpad; cd $1
python3 tools/corpus/import.py $S/gf/zruns/a16 $S/gf/zruns/b16 $S/gf/zruns/c17 --keep-structures --source scratch --only $(tr , ' ' < $S/zids.txt)
git status --short | wc -l
