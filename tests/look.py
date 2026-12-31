"""Judges a test sheet: which fonts have drawn the cap, and has anything else changed?

    python tests/look.py out/sheet.png rows.txt "Windows, DirectWrite" out/result.json

Every system draws the same sheet with its own means. A row is 120 pixels high and belongs to one
font. On the left, 40 pixels from the edge, stands MOJiLM. On the right, 400 pixels further, stands
the same with the cap on the i. The letters are 64 pixels large and stand 88 pixels below the top.

    cap     there is a cap of the right size, and right below it the dot of the i as it was
    plain   the character has left no trace: people read MOJiLM
    other   something else, which must not happen: an empty box, a caret, letters that have moved
"""

import json
import sys

from PIL import Image, ImageChops, ImageFilter

ROW, COLUMN, SIZE = 120, 400, 64


def changed(before, after):
    """Where something new stands. The edge of a letter may be smoothed in another way, by less than
    one pixel, as browsers do for letters with colours."""
    before, after = before.convert("L"), after.convert("L")
    darker = ImageChops.subtract(before.filter(ImageFilter.MinFilter(3)), after)
    lighter = ImageChops.subtract(after, before.filter(ImageFilter.MaxFilter(3)))
    return ImageChops.lighter(darker, lighter).point(lambda value: 255 if value > 40 else 0).getbbox()


def shapes(cell):
    """Everything that hangs together in a picture, from left to right: left, top, width, height."""
    cell = cell.convert("L")
    wide, tall = cell.size
    ink = {(x, y) for y in range(tall) for x in range(wide) if cell.getpixel((x, y)) < 150}
    found = []
    while ink:
        edge = [ink.pop()]
        left = right = edge[0][0]
        top = bottom = edge[0][1]
        while edge:
            x, y = edge.pop()
            left, right, top, bottom = min(left, x), max(right, x), min(top, y), max(bottom, y)
            for near in ((x + a, y + b) for a in (-1, 0, 1) for b in (-1, 0, 1)):
                if near in ink:
                    ink.remove(near)
                    edge.append(near)
        found.append((left, top, right - left + 1, bottom - top + 1))
    return sorted(found)


def moved(without, with_cap):
    """Some programs set the letters a little closer when a text has a mark, in fonts of their own too.
    Answers how far they moved and where something new stands, or None when a letter is not the same."""
    before, after = shapes(without), shapes(with_cap)
    far = 0
    for x, y, wide, tall in before:
        twin = [one for one in after if abs(one[0] - x) < SIZE * 0.13 and all(abs(p - q) <= 2 for p, q in zip(one[1:], (y, wide, tall)))]
        if not twin:
            return None
        nearest = min(twin, key=lambda one: abs(one[0] - x))
        after.remove(nearest)
        far = max(far, abs(nearest[0] - x))
    if not after:
        return far, None
    left, top = min(one[0] for one in after), min(one[1] for one in after)
    return far, (left, top, max(one[0] + one[2] for one in after), max(one[1] + one[3] for one in after))


def borrowed(without, with_cap):
    """A program may take a letter beside the character out of another font. That changes the look of
    the letter, but nothing is added to it."""
    before, after = shapes(without), shapes(with_cap)
    return len(before) == len(after) and min(one[1] for one in after) >= min(one[1] for one in before) - 1


def judge(sheet, row, ours=True):
    top = row * ROW
    without = sheet.crop((0, top, COLUMN, top + ROW))
    with_cap = sheet.crop((COLUMN, top, 2 * COLUMN, top + ROW))
    dark = lambda x, y: min(without.getpixel((x, y))) < 140
    if not any(dark(x, y) for x in range(COLUMN) for y in range(0, ROW, 2)):
        return {"result": "other", "why": "nothing is written here"}
    box = changed(without, with_cap)
    if not box:
        return {"result": "plain", "every_pixel_the_same": not ImageChops.difference(without, with_cap).getbbox()}
    far = 0
    if box[3] - box[1] > 0.42 * SIZE or box[2] - box[0] > 0.78 * SIZE:
        letters = moved(without, with_cap)
        if letters:
            far, box = letters
            without = with_cap
            if not box:
                return {"result": "plain", "letters_moved_by_pixels": far}
        elif not ours and borrowed(without, with_cap):
            return {"result": "plain", "note": "one letter comes from another font"}
    left, high, right, low = box
    wide, tall, middle = (right - left) / SIZE, (low - high) / SIZE, (left + right) // 2
    found = {"letters_moved_by_pixels": far} if far else {}
    found |= {"box": box, "wide": round(wide, 3), "tall": round(tall, 3)}
    if not (0.54 < wide < 0.78 and 0.24 < tall < 0.42):
        return {"result": "other", "why": "it has not the size of the cap", **found}
    below = [(x, y) for x in range(middle - 4, middle + 5) for y in range(low, min(low + 8, ROW))]
    if not any(dark(x, y) for x, y in below):
        return {"result": "other", "why": "the dot of the i is not below it", **found}
    pixels = [with_cap.getpixel((x, y)) for x in range(left, right) for y in range(high, low)]
    blue = sum(1 for r, g, b in pixels if b > r + 60) / len(pixels)
    return {"result": "cap", "colour": "blue" if blue > 0.2 else "ink", **found}


def main():
    picture, list_of_rows, name, out = sys.argv[1:5]
    sheet = Image.open(picture)
    if sheet.mode == "RGBA":
        ground = Image.new("RGB", sheet.size, "white")
        ground.paste(sheet, mask=sheet.getchannel("A"))
        sheet = ground
    sheet = sheet.convert("RGB")
    rows = [line.split("\t") for line in open(list_of_rows, encoding="utf-8").read().splitlines() if line]
    results = []
    for at, (family, style, file, colour) in enumerate(rows):
        found = judge(sheet, at, bool(file))
        found["expected"] = "cap" if file else "plain"
        found["good"] = found["result"] == found["expected"]
        results.append({"font": family, "style": style, "colour_of_font": colour, **found})
    json.dump({"where": name, "fonts": results}, open(out, "w", encoding="utf-8"), indent=1)
    ours = [one for one in results if one["expected"] == "cap"]
    blue = [one for one in ours if one["colour_of_font"] == "blue"]
    print(
        f"{name}: the cap in {sum(one['good'] for one in ours)} of {len(ours)} Kolah fonts, "
        f"in blue in {sum(one.get('colour') == 'blue' for one in blue)} of {len(blue)} blue ones; "
        + ", ".join(
            f"{one['font']}: {one['result']}" + (f" ({one['note']})" if "note" in one else "")
            for one in results
            if one["expected"] == "plain"
        )
    )
    for one in results:
        if not one["good"]:
            print("  ", one["font"], one["style"], one["result"], one.get("why", ""), one.get("box", ""))
    sys.exit(0 if all(one["good"] for one in results) else 1)


if __name__ == "__main__":
    main()
