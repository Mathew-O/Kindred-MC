"""F-22c280: failures per case from the count's artifacts. usage: read.py FOLDER, holding fx-<class>-<part>/<run>.xml."""
import collections
import pathlib
import sys
import xml.etree.ElementTree as ET

ran, failed, runs = collections.Counter(), collections.defaultdict(list), collections.Counter()
for file in sorted(pathlib.Path(sys.argv[1]).glob("fx-*/*.xml")):
    cls = file.parent.name.split("-")[1]
    runs[cls] += 1
    for case in ET.parse(file).getroot().iter("testcase"):
        key = cls, case.get("name").split(".")[-1]
        ran[key] += 1
        bad = case.find("failure") if case.find("failure") is not None else case.find("error")
        if bad is not None:
            failed[key].append((file.parent.name[-1] + "/" + file.stem, (bad.get("message") or bad.text or "")[:300]))
print("class runs", dict(runs))
for key in sorted(ran):
    print(len(failed[key]), "of", ran[key], *key)
    for where, what in failed[key]:
        print("   ", where, what)
