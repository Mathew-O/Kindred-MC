#!/usr/bin/env python3
"""How much main code names nothing a client lacks. Usage: unchanged.py <repo> members.tsv"""
import re, sys
from pathlib import Path
from collections import defaultdict
repo = Path(sys.argv[1])
server = defaultdict(set)
for l in open(sys.argv[2]).read().splitlines():
    f, n, name, side, declared = l.split("\t")
    if side == "server": server[f].add(int(n))
TYPES = re.compile(r"\b(ServerPlayerEntity|ServerWorld|MinecraftServer|ServerCommandSource)\b")
for module in ["core", "scheduler", "persistence", "model", "server-adapter"]:
    total = touched = free_files = free_lines = files = mc = 0
    for p in sorted((repo / f"companion-{module}/src/main/java").rglob("*.java")):
        text = p.read_text().splitlines()
        hit = {i for i, l in enumerate(text, 1) if TYPES.search(l) and not l.startswith("import")} | server.get(p.name, set())
        files += 1; total += len(text); touched += len(hit)
        mc += any(l.startswith("import net.minecraft") for l in text) or "net.minecraft." in "\n".join(text)
        if not hit: free_files += 1; free_lines += len(text)
    print(f"{module}: {files} files, {total} lines, {mc} files use Minecraft; {touched} lines name a server type or member; "
          f"{free_files} files ({free_lines} lines) name none")
