"""The rows of the test sheet: fonts of the system first, then every Kolah font.

    python tests/rows.py windows > rows.txt

One row is a line with four parts between tabs: the family, "Regular" or "Bold", the file (empty for
a font of the system) and "ink" or "blue".
"""

import json
import sys
from pathlib import Path

SYSTEM = {
    "windows": ["Segoe UI", "Arial", "Times New Roman", "Tahoma", "Verdana", "Consolas"],
    "apple": ["system", "Helvetica", "Arial", "Times New Roman", "Courier New"],
    "android": ["sans-serif", "serif", "monospace"],
    "web": ["system-ui", "sans-serif", "serif", "monospace", "Arial"],
}


def rows(system):
    fonts = Path(__file__).resolve().parent.parent / "fonts"
    out = [(name, "Regular", "", "ink") for name in SYSTEM[system]]
    for family in json.loads((fonts / "families.json").read_text(encoding="utf-8"))["families"]:
        for colour, ending in (("ink", ""), ("blue", " Blue")):
            for style in family["styles"]:
                name = family["name"] + ending
                out.append((name, style, f"{name.replace(' ', '')}-{style}.ttf", colour))
    return out


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8", newline="\n")
    print("\n".join("\t".join(row) for row in rows(sys.argv[1])))
