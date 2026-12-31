"""Judges every test sheet in a folder and writes the results beside them.

    python tests/judge.py out/windows
"""

import json
import subprocess
import sys
from pathlib import Path

LOOK = Path(__file__).with_name("look.py")
folder = Path(sys.argv[1])
found = []
for sheet in sorted(folder.glob("*.png")):
    if sheet.stem.endswith("-screen"):
        continue
    browser = sheet.with_suffix(".txt").exists() and "Mozilla" in sheet.with_suffix(".txt").read_text(encoding="utf-8", errors="replace")
    rows = folder / ("web-rows.txt" if browser else "rows.txt")
    result = sheet.with_suffix(".json")
    subprocess.run([sys.executable, LOOK, sheet, rows, sheet.stem, result], check=False)
    if result.exists():
        found.append(json.loads(result.read_text(encoding="utf-8")))
(folder / "results.json").write_text(json.dumps(found, indent=1), encoding="utf-8")
good = found and all(font["good"] for sheet in found for font in sheet["fonts"])
sys.exit(0 if good else 1)
