"""Puts the graduation cap into any TrueType font, on every letter of the English alphabet.

    python fonts/tools/add_cap.py MyFont.ttf "My Family with Cap" out/          in the colour of the text
    python fonts/tools/add_cap.py MyFont.ttf "My Family with Cap" out/ --blue   in blue

A font with several weights is cut to one weight first, as fonts/tools/build.py does it.

The cap is typed as a letter and the invisible character U+034F after it (docs/encoding.md). In the
font, letter and character together become one drawing that holds both. So the cap cannot slip away
from its letter, whatever a program knows of marks and anchors, and nothing has to be placed by hand:
the tool finds the top of each letter in its outline.
"""

import argparse
import copy
import math
import unicodedata
from pathlib import Path

import cap_shape
from fontTools.colorLib.builder import buildCOLR, buildCPAL
from fontTools.misc.bezierTools import cubicPointAtT, quadraticPointAtT
from fontTools.otlLib.builder import LigatureSubstBuilder
from fontTools.pens.basePen import BasePen
from fontTools.pens.cu2quPen import Cu2QuPen
from fontTools.pens.areaPen import AreaPen
from fontTools.pens.recordingPen import RecordingPen
from fontTools.pens.reverseContourPen import ReverseContourPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont, newTable
from fontTools.ttLib.reorderGlyphs import reorderGlyphs
from fontTools.ttLib.tables import otTables as ot
from fontTools.ttLib.tables._g_l_y_f import Glyph, GlyphComponent

CAP = 0x034F
# How the first version wrote the cap. The fonts still read it, the keyboard no longer writes it.
FIRST_VERSION_HAT = 0x0302
LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
# On this circle a mark is shown when it stands alone, for example on the keys of a keyboard.
CIRCLE = "\u25CC"
PALETTE = {"white": "#FFFFFF", "navy": "#062C86", "royal": "#0B55DA", "sky": "#1FA2FF"}
TEXT_COLOUR = 0xFFFF
# How far below its highest point a letter is looked at, to find the middle of its head.
HEAD = 0.055


class Points(BasePen):
    """The outline of a letter as many points, contour by contour."""

    def __init__(self, glyphs):
        super().__init__(glyphs)
        self.contours = []

    def _moveTo(self, point):
        self.contours.append([point])

    def _add(self, at):
        self.contours[-1] += [at(step / 24) for step in range(1, 25)]

    def _lineTo(self, end):
        a = self._getCurrentPoint()
        self._add(lambda t: (a[0] + (end[0] - a[0]) * t, a[1] + (end[1] - a[1]) * t))

    def _curveToOne(self, b, c, d):
        a = self._getCurrentPoint()
        self._add(lambda t: cubicPointAtT(a, b, c, d, t))

    def _qCurveToOne(self, b, c):
        a = self._getCurrentPoint()
        self._add(lambda t: quadraticPointAtT(a, b, c, t))


def head_of(glyphs, name, size):
    """The middle of the highest part of a letter, and its height. For i and j that is the dot."""
    pen = Points(glyphs)
    glyphs[name].draw(pen)
    top = max(y for contour in pen.contours for _, y in contour)
    dot = dot_of(pen.contours)
    if dot:
        across = [x for x, _ in dot]
    else:
        across = [x for contour in pen.contours for x, y in contour if y >= top - HEAD * size]
    return (min(across) + max(across)) / 2, top


def dot_of(contours):
    """The highest contour, when it stands alone above the others as the dot of an i does."""
    height = lambda contour: max(y for _, y in contour)
    highest = max(contours, key=height)
    foot = min(y for _, y in highest)
    others = [contour for contour in contours if contour is not highest]
    return highest if others and all(height(contour) <= foot for contour in others) else None


def quadratic(contours, clockwise=True):
    """TrueType draws with quadratic curves, and its outlines run clockwise and holes the other way."""
    out = []
    for contour in contours:
        area = AreaPen()
        draw(contour, area)
        drawing = RecordingPen()
        pen = Cu2QuPen(drawing, 0.4, all_quadratic=True)
        if (area.value < 0) != clockwise:
            pen = ReverseContourPen(pen)
        draw(contour, pen)
        out.append(drawing.value)
    return out


def draw(contour, pen):
    names = {"M": "moveTo", "L": "lineTo", "C": "curveTo"}
    for kind, *points in contour:
        getattr(pen, names[kind])(*points)
    pen.closePath()


def glyph_of(contours, scale):
    pen = TTGlyphPen(None)
    for contour in contours:
        for kind, points in contour:
            getattr(pen, kind)(*[(round(x * scale), round(y * scale)) for x, y in points])
    glyph = pen.glyph()
    # Some programs draw contours that overlap wrongly unless they are told.
    glyph.flags[0] |= 0x40
    return glyph


class Maker:
    def __init__(self, font):
        self.font = font
        self.size = font["head"].unitsPerEm
        self.order = list(font.getGlyphOrder())
        self.made = []

    def add(self, name, glyph, width=0, like=None):
        glyf = self.font["glyf"]
        self.order.append(name)
        glyf.glyphs[name] = glyph
        glyf.glyphOrder = self.order
        self.font.setGlyphOrder(self.order)
        glyph.recalcBounds(glyf)
        self.font["hmtx"].metrics[name] = (width, getattr(glyph, "xMin", 0) or 0)
        if "vmtx" in self.font:
            # Fonts of East Asia also know where a letter stands in a line that runs down.
            down = self.font["vmtx"].metrics
            advance, above = down[like] if like else (self.size, 0)
            higher = glyph.yMax - glyf[like].yMax if like else 0
            down[name] = (advance, above - higher)
        self.made.append(name)
        return name

    def together(self, name, parts, width):
        """One drawing made of others, each moved to its place."""
        glyph = Glyph()
        glyph.numberOfContours = -1
        glyph.components = []
        for part, x, y, keeps_width in parts:
            component = GlyphComponent()
            component.glyphName, component.x, component.y = part, round(x), round(y)
            component.flags = 0x0004 | 0x0400 | (0x0200 if keeps_width else 0)
            glyph.components.append(component)
        return self.add(name, glyph, width, parts[0][0])


def straighten(font):
    """Some fonts draw a letter a little beside its outline, which programs treat differently when
    it is a part of another drawing. Here the outline itself moves to where it is drawn."""
    glyf, metrics = font["glyf"], font["hmtx"].metrics
    shapes = {name: glyf[name] for name in font.getGlyphOrder()}
    beside = {
        name: metrics[name][1] - shape.xMin if shape.numberOfContours else 0
        for name, shape in shapes.items()
    }
    if not any(beside.values()):
        return
    for name, shape in shapes.items():
        if shape.isComposite():
            for part in shape.components:
                scale = getattr(part, "transform", ((1, 0), (0, 1)))
                move = beside[part.glyphName]
                part.x += beside[name] - round(scale[0][0] * move)
                part.y -= round(scale[0][1] * move)
        elif shape.numberOfContours:
            shape.coordinates.translate((beside[name], 0))
    for name, shape in shapes.items():
        if shape.numberOfContours:
            shape.recalcBounds(glyf)
            metrics[name] = (metrics[name][0], shape.xMin)


def empty_first(font):
    """Windows draws glyph number 1 in black below every letter with colours (DirectWrite, seen on
    Windows Server 2025). So an empty one must stand there, and the space is empty in every font."""
    order, space = list(font.getGlyphOrder()), number_of(font, 0x20)
    if order[1] != space:
        order.remove(space)
        order.insert(1, space)
        reorderGlyphs(font, order)


def add_circle(make, letters):
    """The circle of dots, as wide as the o, so that every mark sits on it as it sits on the o."""
    font, scale = make.font, make.size / 1000
    o = letters["o"]
    shape, width = font["glyf"][o], font["hmtx"].metrics[o][0]
    x, y = (shape.xMin + shape.xMax) / 2, (shape.yMin + shape.yMax) / 2
    dot = 27 * scale
    far = (shape.yMax - shape.yMin) / 2 - dot
    dots = [
        cap_shape.ellipse(x + far * math.sin(turn * math.pi / 6), y + far * math.cos(turn * math.pi / 6), dot, dot)
        for turn in range(12)
    ]
    name = make.add("uni25CC", glyph_of(quadratic(dots), 1), width)
    encode(font, ord(CIRCLE), name)
    if "GDEF" in font and font["GDEF"].table.GlyphClassDef:
        font["GDEF"].table.GlyphClassDef.classDefs[name] = 1
    for lookup in font["GPOS"].table.LookupList.Lookup if "GPOS" in font else []:
        for table in lookup.SubTable:
            table = getattr(table, "ExtSubTable", table)
            if type(table).__name__ == "MarkBasePos" and o in table.BaseCoverage.glyphs:
                record = table.BaseArray.BaseRecord[table.BaseCoverage.glyphs.index(o)]
                # A new drawing stands behind all others, and so does its place in this list.
                table.BaseCoverage.glyphs.append(name)
                table.BaseArray.BaseRecord.append(copy.deepcopy(record))
                table.BaseArray.BaseCount = len(table.BaseArray.BaseRecord)
    return name


def number_of(font, character):
    return font.getBestCmap().get(character)


def encode(font, character, name):
    for table in font["cmap"].tables:
        if table.isUnicode() and table.format != 14:
            table.cmap[character] = name


def like(font, copies):
    """The copies keep the distance to their neighbours that their letters have."""
    if "GDEF" in font and font["GDEF"].table.GlyphClassDef:
        classes = font["GDEF"].table.GlyphClassDef.classDefs
        for letter, copy_name in copies.items():
            classes[copy_name] = 1
    if "GPOS" not in font:
        return
    order = font.getReverseGlyphMap(rebuild=True)
    for lookup in font["GPOS"].table.LookupList.Lookup:
        for table in lookup.SubTable:
            table = getattr(table, "ExtSubTable", table)
            if type(table).__name__ != "PairPos":
                continue
            first = dict(zip(table.Coverage.glyphs, table.PairSet if table.Format == 1 else [None] * len(table.Coverage.glyphs)))
            for letter, copy_name in copies.items():
                if letter in first:
                    first[copy_name] = copy.deepcopy(first[letter])
            names = sorted(first, key=order.__getitem__)
            table.Coverage.glyphs = names
            if table.Format == 1:
                table.PairSet = [first[name] for name in names]
                table.PairSetCount = len(names)
                for pairs in table.PairSet:
                    extra = []
                    for record in pairs.PairValueRecord:
                        if record.SecondGlyph in copies:
                            twin = copy.deepcopy(record)
                            twin.SecondGlyph = copies[record.SecondGlyph]
                            extra.append(twin)
                    pairs.PairValueRecord = sorted(
                        pairs.PairValueRecord + extra, key=lambda record: order[record.SecondGlyph]
                    )
                    pairs.PairValueCount = len(pairs.PairValueRecord)
            else:
                for classes in (table.ClassDef1.classDefs, table.ClassDef2.classDefs):
                    for letter, copy_name in copies.items():
                        if letter in classes:
                            classes[copy_name] = classes[letter]


def first_lookup(font, lookup):
    """The cap comes before every other rule, so that "fi" does not become one drawing without it."""
    if "GSUB" not in font:
        font["GSUB"] = newTable("GSUB")
        table = font["GSUB"].table = ot.GSUB()
        table.Version = 0x00010000
        table.ScriptList, table.FeatureList, table.LookupList = ot.ScriptList(), ot.FeatureList(), ot.LookupList()
        table.ScriptList.ScriptRecord, table.FeatureList.FeatureRecord, table.LookupList.Lookup = [], [], []
    table = font["GSUB"].table
    if not table.LookupList:
        table.LookupList = ot.LookupList()
        table.LookupList.Lookup = []

    def move(thing, seen=set()):
        """Every rule moves on by one, also where another rule calls it by its number."""
        for item in thing if isinstance(thing, list) else [thing]:
            if isinstance(item, ot.SubstLookupRecord):
                item.LookupListIndex += 1
            elif hasattr(item, "__dict__"):
                for value in list(vars(item).values()):
                    if isinstance(value, list) or hasattr(value, "__dict__"):
                        move(value)

    move(table.LookupList.Lookup)
    table.LookupList.Lookup.insert(0, lookup)
    table.LookupList.LookupCount = len(table.LookupList.Lookup)
    records = table.FeatureList.FeatureRecord
    for record in records:
        record.Feature.LookupListIndex = [index + 1 for index in record.Feature.LookupListIndex]

    scripts = {record.ScriptTag: record.Script for record in table.ScriptList.ScriptRecord}
    for tag in ("DFLT", "latn"):
        if tag not in scripts:
            record = ot.ScriptRecord()
            record.ScriptTag, record.Script = tag, ot.Script()
            record.Script.DefaultLangSys, record.Script.LangSysRecord = None, []
            table.ScriptList.ScriptRecord.append(record)
            scripts[tag] = record.Script
    table.ScriptList.ScriptRecord.sort(key=lambda record: record.ScriptTag)
    table.ScriptList.ScriptCount = len(table.ScriptList.ScriptRecord)

    # A feature of our own, "ccmp", which every program applies and nobody can switch off.
    record = ot.FeatureRecord()
    record.FeatureTag, record.Feature = "ccmp", ot.Feature()
    record.Feature.FeatureParams, record.Feature.LookupListIndex, record.Feature.LookupCount = None, [0], 1
    records.append(record)
    mine = len(records) - 1
    for script in scripts.values():
        if script.DefaultLangSys is None:
            system = script.DefaultLangSys = ot.DefaultLangSys()
            system.LookupOrder, system.ReqFeatureIndex, system.FeatureIndex = None, 0xFFFF, []
        for system in [script.DefaultLangSys] + [entry.LangSys for entry in script.LangSysRecord]:
            existing = [index for index in system.FeatureIndex if records[index].FeatureTag == "ccmp"]
            if existing:
                for index in existing:
                    feature = records[index].Feature
                    if 0 not in feature.LookupListIndex:
                        feature.LookupListIndex = [0] + feature.LookupListIndex
                        feature.LookupCount = len(feature.LookupListIndex)
            else:
                system.FeatureIndex = sorted(system.FeatureIndex + [mine])
                system.FeatureCount = len(system.FeatureIndex)
    sort_features(table)


def sort_features(table):
    """The list of features is kept in the order of its names, as the format asks."""
    records = table.FeatureList.FeatureRecord
    order = sorted(range(len(records)), key=lambda index: records[index].FeatureTag)
    place = {old: new for new, old in enumerate(order)}
    table.FeatureList.FeatureRecord = [records[index] for index in order]
    table.FeatureList.FeatureCount = len(records)
    for script in table.ScriptList.ScriptRecord:
        for system in [script.Script.DefaultLangSys] + [entry.LangSys for entry in script.Script.LangSysRecord]:
            if system is None:
                continue
            system.FeatureIndex = sorted(place[index] for index in system.FeatureIndex)
            system.FeatureCount = len(system.FeatureIndex)
            if system.ReqFeatureIndex != 0xFFFF:
                system.ReqFeatureIndex = place[system.ReqFeatureIndex]


def add_cap(font, blue=False, grow=1.0):
    """Adds the cap to a font with one weight. `grow` makes it larger, for bold letters."""
    if "glyf" not in font:
        raise ValueError("Only fonts with TrueType outlines (.ttf) can take the cap")
    straighten(font)
    if blue:
        empty_first(font)
    make = Maker(font)
    size, scale = make.size, make.size / 1000 * grow
    glyphs, widths = font.getGlyphSet(), font["hmtx"].metrics
    letters = {letter: number_of(font, ord(letter)) for letter in LETTERS + CIRCLE}
    if not letters[CIRCLE]:
        letters[CIRCLE] = add_circle(make, letters)
        glyphs = font.getGlyphSet()
    heads = {letter: head_of(glyphs, name, size) for letter, name in letters.items() if name}

    solid, holes = cap_shape.INK
    ink = make.add("kolah", glyph_of(quadratic(solid) + quadratic(holes, clockwise=False), scale))
    layers = []
    if blue:
        layers = [
            (make.add(f"kolah.{name}", glyph_of(quadratic(contours), scale)), colour)
            for name, colour, contours in cap_shape.LAYERS
        ]

    joiner = number_of(font, CAP)
    if not joiner:
        nothing = Glyph()
        nothing.numberOfContours = 0
        nothing.yMax = 0
        joiner = make.add("uni034F", nothing)
        encode(font, CAP, joiner)
    font["hmtx"].metrics[joiner] = (0, 0)

    ligatures, copies, colours = LigatureSubstBuilder(font, None), {}, {}
    hat = number_of(font, FIRST_VERSION_HAT)
    for letter, (x, y) in heads.items():
        name = letters[letter]
        width = widths[name][0]
        with_cap = make.together(f"{name}.kolah", [(name, 0, 0, True), (ink, x, y, False)], width)
        copies[name] = with_cap
        ligatures.ligatures[(name, joiner)] = with_cap
        if hat:
            ligatures.ligatures[(name, hat, joiner)] = with_cap
        joined = unicodedata.normalize("NFC", letter + chr(FIRST_VERSION_HAT))
        if len(joined) == 1 and number_of(font, ord(joined)):
            ligatures.ligatures[(number_of(font, ord(joined)), joiner)] = with_cap
        if blue:
            colours[with_cap] = [(name, TEXT_COLOUR)] + [
                (make.together(f"{part}.{name}", [(part, x, y, False)], width), list(PALETTE).index(colour))
                for part, colour in layers
            ]
    if blue:
        font["COLR"] = buildCOLR(colours, version=0, glyphMap=font.getReverseGlyphMap(rebuild=True))
        font["CPAL"] = buildCPAL(
            [[tuple(int(code[at : at + 2], 16) / 255 for at in (1, 3, 5)) + (1.0,) for code in PALETTE.values()]]
        )
    font.getReverseGlyphMap(rebuild=True)
    first_lookup(font, ligatures.build())
    like(font, copies)

    # The line grows just enough that nothing cuts the cap off.
    highest = max(font["glyf"][name].yMax for name in make.made if hasattr(font["glyf"][name], "yMax"))
    room = highest + round(size * 0.012)
    heights, metrics = font["hhea"], font["OS/2"]
    heights.ascent = max(heights.ascent, room)
    metrics.sTypoAscender = max(metrics.sTypoAscender, room)
    metrics.usWinAscent = max(metrics.usWinAscent, room)
    return font


def rename(font, family, style, based_on, version="2.000"):
    """A name of its own, so that nobody takes it for the original. The licence stays the same."""
    names = font["name"]
    keep = {place: names.getDebugName(place) for place in (0, 13, 14)}
    names.names = []
    plain = family.replace(" ", "")
    say = lambda place, text: text and names.setName(text, place, 3, 1, 0x409)
    say(0, f"{keep[0] or based_on}. The graduation cap: Copyright 2026 The Kolah Keyboard Project.")
    say(1, family)
    say(2, style)
    say(3, f"{version};KOLA;{plain}-{style.replace(' ', '')}")
    say(4, f"{family} {style}")
    say(5, f"Version {version}")
    say(6, f"{plain}-{style.replace(' ', '')}")
    say(10, f"{based_on} with a graduation cap: a letter followed by U+034F.")
    say(13, keep[13])
    say(14, keep[14])
    metrics, bold, italic = font["OS/2"], "Bold" in style, "Italic" in style
    metrics.achVendID = "KOLA"
    metrics.usWeightClass = 700 if bold else 400
    metrics.fsSelection = (metrics.fsSelection & ~0x61) | (0x20 if bold else 0) | (0x01 if italic else 0)
    if not bold and not italic:
        metrics.fsSelection |= 0x40
    font["head"].macStyle = (1 if bold else 0) | (2 if italic else 0)
    font["head"].fontRevision = float(version)
    for table in ("DSIG", "STAT", "avar", "MVAR", "HVAR"):
        if table in font:
            del font[table]
    # The names of the drawings stay in the file, for whoever looks into it.
    post = font["post"]
    if post.formatType != 2.0:
        post.formatType, post.extraNames, post.mapping = 2.0, [], {}


def main():
    ask = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ask.add_argument("font", help="a TrueType font with one weight (.ttf)")
    ask.add_argument("family", help="the name of the new font; most licences ask for another name")
    ask.add_argument("folder", type=Path)
    ask.add_argument("--blue", action="store_true", help="the cap in blue instead of the colour of the text")
    given = ask.parse_args()
    font = TTFont(given.font)
    if "fvar" in font:
        ask.error("This font has several weights in one file. Choose one first: fonttools varLib.instancer")
    style = font["name"].getDebugName(2) or "Regular"
    based_on = font["name"].getDebugName(1) or Path(given.font).stem
    rename(add_cap(font, given.blue, 1.08 if "Bold" in style else 1.0), given.family, style, based_on)
    given.folder.mkdir(parents=True, exist_ok=True)
    out = given.folder / f"{given.family.replace(' ', '')}-{style.replace(' ', '')}.ttf"
    font.save(out)
    print(out)


if __name__ == "__main__":
    main()
