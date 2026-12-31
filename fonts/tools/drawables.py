"""Draws the cap for the keys and the icon of the app from the same geometry as in the fonts.

    python fonts/tools/drawables.py
"""

from pathlib import Path

import cap_shape
from add_cap import PALETTE, draw, head_of
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "app/src/main/res/drawable"
WHITE, TEXT = "#FFFFFF", "@android:color/white"


def number(value):
    return f"{value:.2f}".rstrip("0").rstrip(".")


def data(contours, place):
    """`place` turns the picture upside down, because in fonts y goes up."""
    pen = SVGPathPen(None, ntos=number)
    for contour in contours:
        draw(contour, TransformPen(pen, place))
    return pen.getCommands()


def path(colour, commands, holes=False):
    fill = '\n        android:fillType="evenOdd"' if holes else ""
    return f'''    <path
        android:fillColor="{colour}"{fill}
        android:pathData="{commands}" />
'''


def ink(place, colour):
    solid, holes = cap_shape.INK
    board, *rest = solid
    # The wave is a hole in the board. The other parts touch each other, so each has a path of its own.
    return path(colour, data([board, *holes], place), holes=True) + "".join(
        path(colour, data([contour], place)) for contour in rest
    )


def colours(place):
    return "".join(path(PALETTE[colour], data(contours, place)) for _, colour, contours in cap_shape.LAYERS)


def write(name, width, height, box, paths):
    (OUT / name).write_text(
        f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Made by fonts/tools/drawables.py from the geometry of the fonts. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{width}dp"
    android:height="{height}dp"
    android:viewportWidth="{box[0]}"
    android:viewportHeight="{box[1]}">
{paths}</vector>
''',
        encoding="utf-8",
    )


def main():
    key = (1, 0, 0, -1, 345, 370)
    write("ic_cap.xml", 52, 27, (690, 358), ink(key, TEXT))
    write("ic_cap_blue.xml", 52, 27, (690, 358), colours(key))

    font = TTFont(ROOT / "fonts/ttf/KolahSans-Bold.ttf")
    glyphs, size = font.getGlyphSet(), font["head"].unitsPerEm
    middle, top = head_of(glyphs, "i", size)
    # The letter with its cap fills the part of the icon that every phone shows.
    scale, grow = 62 / (top + 370 * 1.15), 1.15
    foot = 54 + 31
    letter = SVGPathPen(None, ntos=number)
    glyphs["i"].draw(TransformPen(letter, (scale, 0, 0, -scale, 54 - middle * scale, foot)))
    cap = (scale * grow, 0, 0, -scale * grow, 54, foot - top * scale)
    write("icon_cap.xml", 108, 108, (108, 108), path(WHITE, letter.getCommands()) + colours(cap))
    write("icon_cap_plain.xml", 108, 108, (108, 108), path(WHITE, letter.getCommands()) + ink(cap, WHITE))


if __name__ == "__main__":
    main()
