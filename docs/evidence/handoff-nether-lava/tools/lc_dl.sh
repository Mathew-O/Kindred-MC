#!/bin/bash
# download corpus-run artifacts of a gate run into lavacen/<id>/run-N/
id=$1; d=lavacen/$id; mkdir -p $d
gh api "repos/Mathew-O/Kindred-MC/actions/runs/$id/artifacts?per_page=100" --jq '.artifacts[] | select(.name|startswith("corpus-run-")) | select(.expired|not) | [.id,.name]|@tsv' | while read aid name; do
  n=$(echo $name | cut -d- -f3); [ -d $d/run-$n ] && continue
  mkdir -p $d/run-$n; gh api repos/Mathew-O/Kindred-MC/actions/artifacts/$aid/zip > $d/run-$n.zip && (cd $d/run-$n && unzip -qo ../run-$n.zip) && rm $d/run-$n.zip
done
