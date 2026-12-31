"""Builds all Kolah fonts from the originals in fonts/sources.

    pip install -r fonts/tools/requirements.txt
    python fonts/tools/build.py

Every family comes in two colours: the cap in the colour of the text, and the cap in blue. For each
there is a file to install or to put into an application (fonts/ttf) and one for the web (fonts/web).
"""

import json
import os
from io import BytesIO
from pathlib import Path

from add_cap import add_cap, rename
from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.ttLib.tables.otBase import USE_HARFBUZZ_REPACKER
from fontTools.varLib import instancer

# A font holds the date on which it was made. With a fixed one, everybody makes exactly the same files.
os.environ.setdefault("SOURCE_DATE_EPOCH", "1798675200")

FONTS = Path(__file__).resolve().parent.parent
FAMILIES = json.loads((FONTS / "families.json").read_text(encoding="utf-8"))["families"]

# English and every other language in Latin letters, with their signs. A family can ask for more.
CHARACTERS = [(0x20, 0x24F), (0x2B0, 0x36F), (0x1E00, 0x1EFF), (0x2000, 0x206F), (0x2070, 0x20CF)]
CHARACTERS += [(0x2100, 0x215F), (0x2190, 0x2199), (0x2200, 0x2265), (0x25CA, 0x25CC), (0xFB00, 0xFB06)]
ARABIC = [(0x600, 0x6FF), (0x750, 0x77F), (0x8A0, 0x8FF), (0xFB50, 0xFDFF), (0xFE70, 0xFEFF)]


def one_weight(family, place):
    font = TTFont(FONTS / "sources" / place.get("file", family.get("source", "")))
    if "fvar" in font:
        axes = {axis.axisTag: place.get(axis.axisTag, axis.defaultValue) for axis in font["fvar"].axes}
        font = instancer.instantiateVariableFont(font, axes)
    return font


def smaller(font, ranges):
    options = subset.Options()
    options.layout_features = ["*"]
    options.name_IDs = ["*"]
    options.notdef_outline = True
    options.glyph_names = True
    options.recalc_bounds = True
    options.harfbuzz_repacker = False
    options.drop_tables += ["DSIG", "meta"]
    cutter = subset.Subsetter(options)
    cutter.populate(unicodes=[code for first, last in ranges for code in range(first, last + 1)])
    cutter.subset(font)
    return font


def build():
    made = []
    for family in FAMILIES:
        ranges = CHARACTERS + (ARABIC if family.get("arabic") else [])
        for style, place in family["styles"].items():
            plain = BytesIO()
            smaller(one_weight(family, place), ranges).save(plain)
            for blue in (False, True):
                font = TTFont(plain)
                # Packed in one way only, whether HarfBuzz is installed or not.
                font.cfg[USE_HARFBUZZ_REPACKER] = False
                name = family["name"] + (" Blue" if blue else "")
                grow = family.get("grow", 1.0) * (1.08 if "Bold" in style else 1.0)
                rename(add_cap(font, blue, grow), name, style, family["based_on"])
                file = f"{name.replace(' ', '')}-{style.replace(' ', '')}"
                for folder, ending, flavor in (("ttf", "ttf", None), ("web", "woff2", "woff2")):
                    out = FONTS / folder / f"{file}.{ending}"
                    out.parent.mkdir(parents=True, exist_ok=True)
                    font.flavor = flavor
                    font.save(out)
                made.append(f"{file}  {(FONTS / 'ttf' / f'{file}.ttf').stat().st_size:,} bytes")
    return made


if __name__ == "__main__":
    print("\n".join(build()))
