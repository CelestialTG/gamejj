#!/usr/bin/env python3
"""Static pre-push check: bad/unused imports, dead FQNs, forbidden patterns.

Exit code 1 when a blocking problem is found. Used by docs/CUSTOMTAB-ANTI-REPEAT.md section C.
"""
import re
import sys
import pathlib

ROOT = pathlib.Path("src")
FORBIDDEN = {
    "MiniMessageTextRender": "removed API",
    "getPluginMeta": "not used in this project",
    "keepSpawnLoaded": "deprecated API",
    "shouldGenerateBedrock": "deprecated API",
}
problems = []

files = list(ROOT.rglob("*.java"))
known = set()
for f in files:
    text = f.read_text()
    m = re.search(r"package\s+([\w.]+);", text)
    pkg = m.group(1) if m else ""
    for typ in re.findall(r"(?:public\s+|final\s+|abstract\s+|sealed\s+)*(?:class|interface|enum|record)\s+(\w+)", text):
        known.add(pkg + "." + typ)
        # Nested types are importable as Outer.Inner; the registry must know them too, otherwise a
        # legal `import a.b.Outer.Inner;` is reported as a bad import.
        for nested in re.findall(r"(?:public\s+|private\s+|static\s+|final\s+)*(?:class|interface|enum|record)\s+(\w+)", text):
            if nested != typ:
                known.add(pkg + "." + typ + "." + nested)

for f in files:
    text = f.read_text()
    body = re.sub(r"^import .*$", "", text, flags=re.M)
    for m in re.finditer(r"^import\s+(com\.customtab[\w.]+);", text, re.M):
        if m.group(1) not in known:
            problems.append(f"{f}: bad import {m.group(1)}")
    for m in re.finditer(r"^import\s+([\w.]+)\.(\w+);", text, re.M):
        if not re.search(r"\b" + re.escape(m.group(2)) + r"\b", body):
            problems.append(f"{f}: unused import {m.group(1)}.{m.group(2)}")
    for name, why in FORBIDDEN.items():
        if name in text:
            problems.append(f"{f}: forbidden pattern {name} ({why})")

blocking = [p for p in problems if "unused import" not in p]
for p in problems:
    print(("ERROR " if p in blocking else "warn  ") + p)
print(f"{len(blocking)} blocking, {len(problems) - len(blocking)} warnings")
sys.exit(1 if blocking else 0)
