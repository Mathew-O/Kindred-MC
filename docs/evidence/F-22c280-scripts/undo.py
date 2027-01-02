"""F-22c280: the rule each repaired case guards, undone in the game's code. Throwaway: never committed to a branch that merges. usage: undo.py [CLASS]"""
import sys
A = "companion-server-adapter/src/main/java/dev/kindred/fabric/"
RULES = {
    "FrameAgain": (A + "KeptFrames.java", [("static final int STEPS = 24;", "static final int STEPS = 240;")]),
    "ShutIn": (A + "PortalRunCampaign.java", [("met = toolless && meets(player);", "met = false;"),
                                                   ("    private Optional<Task> defend(NativePlayerBody body) {\n", "    private Optional<Task> defend(NativePlayerBody body) {\n        if (shutInWait.leaving(cell(body.entity().getBlockPos()))) return Optional.empty();\n")]),
    "HoglinBlazeCover": (A + "PortalRunCampaign.java", [("                if (!kept.isEmpty()) {\n                    hogSealCells.addAll(kept);", "                if (!kept.isEmpty()) {\n")]),
    "KnownWay": (A + "KnownWayDown.java", [("if (!noWay(why) || !walk.cut()) return;", "if (why == null || !why.isEmpty()) return;"),
                                           ("if (!walk.goesOn(last - along, campaign.lastTick()))", "if (false)")]),
}
for name in sys.argv[1:] or RULES:
    path, edits = RULES[name]
    text = open(path).read()
    for old, new in edits:
        assert text.count(old) == 1, (name, text.count(old), old)
        text = text.replace(old, new)
    open(path, "w").write(text)
    print(name, "undone in", path)
