#!/bin/bash
# cm.sh DIR "subject" files... : commit named files with the trailers
d=$1; s=$2; shift 2; cd $d && git add -- "$@" && git -c user.name=Claude -c user.email=noreply@anthropic.com commit -q -m "$s" -m "Co-Authored-By: Claude <noreply@anthropic.com>
Claude-Session: https://claude.ai/code/session_01Jdb9QmKviiEECpFhWrYK7Y" && git log --oneline -1
