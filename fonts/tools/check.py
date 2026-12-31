"""Checks every letter in every Kolah font with HarfBuzz, which also shapes the text of Android,
Chrome, Firefox and LibreOffice.

    pip install -r fonts/tools/requirements.txt uharfbuzz
    python fonts/tools/check.py
"""

import sys
import unicodedata
from pathlib import Path

import uharfbuzz
from add_cap import CIRCLE, LETTERS, Points, dot_of
from fontTools.ttLib import TTFont

FONTS = Path(__file__).resolve().parent.parent
CAP = "\u034F"


class Shaper:
    def __init__(self, path):
        self.font = TTFont(path)
        self.order = self.font.getGlyphOrder()
        self.shaper = uharfbuzz.Font(uharfbuzz.Face(uharfbuzz.Blob(path.read_bytes())))
        self.glyphs = self.font.getGlyphSet()

    def shape(self, text):
        buffer = uharfbuzz.Buffer()
        buffer.add_str(text)
        buffer.guess_segment_properties()
        uharfbuzz.shape(self.shaper, buffer)
        names = [self.order[info.codepoint] for info in buffer.glyph_infos]
        return names, [place.x_advance for place in buffer.glyph_positions]

    def contours(self, name):
        pen = Points(self.glyphs)
        self.glyphs[name].draw(pen)
        return pen.contours


def problems_of(path):
    face = Shaper(path)
    font, size = face.font, face.font["head"].unitsPerEm
    line = font["hhea"].ascent
    blue = "COLR" in font
    found = []
    say = lambda letter, what: found.append(f"{path.stem} {letter}: {what}")
    if blue and face.contours(font.getGlyphOrder()[1]):
        say("glyph 1", "Windows would draw it below every cap")
    for letter in LETTERS + CIRCLE:
        (plain,), (width,) = face.shape(letter)
        names, widths = face.shape(letter + CAP)
        if len(names) != 1 or not names[0].endswith(".kolah"):
            say(letter, f"no cap: {names}")
            continue
        if widths[0] != width:
            say(letter, "the cap changes the width of the letter")
        letters, both = face.contours(plain), face.contours(names[0])
        if both[: len(letters)] != letters:
            say(letter, "the letter itself has changed")
        cap = both[len(letters) :]
        head = dot_of(letters)
        top = max(y for contour in letters for _, y in contour)
        near = head or [(x, y) for contour in letters for x, y in contour if y >= top - 0.055 * size]
        middle = (min(x for x, _ in near) + max(x for x, _ in near)) / 2
        board = cap[0]
        across = (min(x for x, _ in board) + max(x for x, _ in board)) / 2
        lowest = min(y for contour in cap for _, y in contour)
        highest = max(y for contour in cap for _, y in contour)
        if abs(across - middle) > 0.006 * size:
            say(letter, f"the cap stands {across - middle:.0f} beside the middle")
        if not 0.03 * size < lowest - top < 0.06 * size:
            say(letter, f"the distance to the letter is {lowest - top:.0f}")
        if highest > line:
            say(letter, "the cap is higher than the line")
        if letter in "ij" and not head:
            say(letter, "the letter has no dot")
        if blue:
            layers = font["COLR"].ColorLayers.get(names[0], [])
            if len(layers) != 7 or layers[0].name != plain or layers[0].colorID != 0xFFFF:
                say(letter, "the colours are not complete")

    word = "".join(f"MOJ{letter}LM fi{letter}n " for letter in LETTERS)
    capped = "".join(f"MOJ{letter}{CAP}LM fi{letter}{CAP}n " for letter in LETTERS)
    if sum(face.shape(word)[1]) != sum(face.shape(capped)[1]) and "Code" not in path.stem:
        # "fi" may be one drawing without a cap between its letters, so words are compared one by one.
        for letter in LETTERS:
            a, b = f"MOJ{letter}LM", f"MOJ{letter}{CAP}LM"
            if sum(face.shape(a)[1]) != sum(face.shape(b)[1]):
                say(letter, "the neighbours have moved")
    for old in ("i\u0302\u034F", "\u00EE\u034F"):
        if face.shape(old)[0] != face.shape("i" + CAP)[0]:
            say("i", f"text of the first version is not read: {unicodedata.normalize('NFD', old)!a}")
    for other in ("i", "\u00EE", "7" + CAP, " " + CAP):
        if any(name.endswith(".kolah") for name in face.shape(other)[0]):
            say(other, "a cap that nobody typed")
    return found


def main():
    paths = sorted((FONTS / "ttf").glob("*.ttf"))
    found = [problem for path in paths for problem in problems_of(path)]
    print("\n".join(found))
    print(f"HarfBuzz {uharfbuzz.version_string()}: {len(paths)} fonts, {len(paths) * len(LETTERS + CIRCLE)} letters, {len(found)} problems")
    sys.exit(1 if found or not paths else 0)


if __name__ == "__main__":
    main()
