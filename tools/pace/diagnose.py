"""Diagnostic-only experiment. All four runs are planned, not retries."""
import json, os, pathlib, shutil, subprocess, sys, time, xml.etree.ElementTree as ET

seed=int(sys.argv[1])
order=(5,2,2,5) if seed % 2 else (2,5,5,2)
root=pathlib.Path("companion-server-adapter/build")
out=pathlib.Path("pace-diagnostic")
out.mkdir()
for i, ms in enumerate(order):
    label=f"{i+1}-{ms}ms"
    game=root/"gametest"
    if game.exists(): shutil.rmtree(game)
    report=root/"gametest-results.xml"
    if report.exists(): report.unlink()
    game.mkdir(parents=True)
    (game/"server.properties").write_text(f"level-seed={seed}\n")
    start=time.monotonic()
    with (out/(label+".log")).open("wb") as log:
        result=subprocess.run(["bash","./gradlew","--no-daemon",f"-Dkindred.paceSeed={seed}",*(["-PbaselinePacing"] if ms==5 else []),":companion-server-adapter:runGametest"],stdout=log,stderr=subprocess.STDOUT)
    if report.exists():
        shutil.copyfile(report,out/(label+".xml"))
        cases=list(ET.parse(report).getroot().iter("testcase"))
        print(label, "exit",result.returncode,"elapsed",round(time.monotonic()-start,2), "cases",[(c.get("name"),[t.tag for t in c]) for c in cases],flush=True)
        if len(cases)!=3 or len({c.get("name") for c in cases})!=3: raise SystemExit("Wrong inventory")
    else:
        raise SystemExit(f"{label} missing report, exit {result.returncode}")
