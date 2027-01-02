#!/usr/bin/env python3
"""Draws places from sites.tsv for reading by hand. Usage: sample.py sites.tsv seed [count]"""
import random, sys
rows = open(sys.argv[1]).read().splitlines()[1:]
for r in random.Random(int(sys.argv[2])).sample(rows, int(sys.argv[3]) if len(sys.argv) > 3 else 30):
    print(r)
