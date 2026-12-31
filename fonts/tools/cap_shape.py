"""The graduation cap as geometry: a board, the skullcap below it, a wave across the board, a tassel.

(0, 0) is the middle of the top edge of what the cap sits on, y goes up, and 1000 units are the size
of the text. A contour is a list of ("M", p), ("L", p) and ("C", a, b, p).
"""

import math

# White between the cap and the letter, so that the dot of the i stays a dot in one colour as well.
SEAT = 42
# The board is a flat diamond, seen a little from above.
HALF_WIDTH, HALF_HEIGHT, MIDDLE = 318, 112, 232
# The skullcap: half its width, where its sides end, and the lowest point of its curve.
BAND, BAND_SIDE, BAND_FOOT = 168, SEAT + 44, SEAT
# White between the board and the skullcap, and around the whole cap in colour.
GAP, HALO = 20, 20
TASSEL_AT, TASSEL_FOOT = 0.86, SEAT + 2
WAVE_HEIGHT, WAVE_THICKNESS = 25, 19

CIRCLE = 0.5523


def rounded(points, radii):
    """A closed polygon with round corners."""
    out = []
    for i, corner in enumerate(points):
        before, after, radius = points[i - 1], points[(i + 1) % len(points)], radii[i]
        start = "L" if out else "M"
        if radius <= 0:
            out.append((start, corner))
            continue
        a = (before[0] - corner[0], before[1] - corner[1])
        b = (after[0] - corner[0], after[1] - corner[1])
        la, lb = math.hypot(*a), math.hypot(*b)
        a, b = (a[0] / la, a[1] / la), (b[0] / lb, b[1] / lb)
        angle = math.acos(max(-1, min(1, a[0] * b[0] + a[1] * b[1])))
        cut = radius / math.tan(angle / 2)
        pull = 4 / 3 * math.tan((math.pi - angle) / 4) * radius
        at = lambda way, length: (corner[0] + way[0] * length, corner[1] + way[1] * length)
        out += [(start, at(a, cut)), ("C", at(a, cut - pull), at(b, cut - pull), at(b, cut))]
    return out


def ellipse(x, y, a, b):
    k = CIRCLE
    return [
        ("M", (x - a, y)),
        ("C", (x - a, y + b * k), (x - a * k, y + b), (x, y + b)),
        ("C", (x + a * k, y + b), (x + a, y + b * k), (x + a, y)),
        ("C", (x + a, y - b * k), (x + a * k, y - b), (x, y - b)),
        ("C", (x - a * k, y - b), (x - a, y - b * k), (x - a, y)),
    ]


def curve(f, xs):
    """The graph of a function through these places, as cubic curves with its true slopes."""
    slope = lambda x: (f(x + 0.01) - f(x - 0.01)) / 0.02
    out = []
    for x0, x1 in zip(xs, xs[1:]):
        third = (x1 - x0) / 3
        out.append(
            (
                "C",
                (x0 + third, f(x0) + slope(x0) * third),
                (x1 - third, f(x1) - slope(x1) * third),
                (x1, f(x1)),
            )
        )
    return out


def steps(start, end, count):
    return [start + (end - start) * i / count for i in range(count + 1)]


def edge(x, grow=0.0):
    """Half the height of the board at x. `grow` moves every edge outwards."""
    return HALF_HEIGHT * (1 - abs(x) / HALF_WIDTH) + grow * math.hypot(1, HALF_HEIGHT / HALF_WIDTH)


def board(grow=0.0):
    height = edge(0, grow)
    width = height * HALF_WIDTH / HALF_HEIGHT
    side, top = 13 + grow, 24 + grow
    return rounded(
        [(-width, MIDDLE), (0, MIDDLE + height), (width, MIDDLE), (0, MIDDLE - height)],
        [side, top, side, top],
    )


def band(grow=0.0):
    """Its upper edge follows the board at a distance, its foot is round like the edge of a cap."""
    half, side, foot, soft = BAND + grow, BAND_SIDE - grow * 0.8, BAND_FOOT - grow, 16 + grow * 0.6
    under = lambda x: MIDDLE - edge(x, GAP - grow)
    round_foot = lambda x: foot + (side - foot) * (x / half) ** 2
    turn = half - soft
    y, rise = round_foot(turn), 2 * (side - foot) * turn / half**2
    pull = soft * CIRCLE
    return [
        ("M", (-half, under(half))),
        ("L", (0, under(0))),
        ("L", (half, under(half))),
        ("L", (half, side + soft)),
        ("C", (half, side + soft - pull), (turn + pull, y + rise * pull), (turn, y)),
        *curve(round_foot, [turn, 0, -turn]),
        ("C", (-turn - pull, y + rise * pull), (-half, side + soft - pull), (-half, side + soft)),
    ]


def tip():
    """How far the round corners of the board reach to the side."""
    (_, start), (_, a, b, end) = board()[:2]
    return -(start[0] + 3 * a[0] + 3 * b[0] + end[0]) / 8


def wave(x):
    """The line on which the water meets the board. It runs from one corner exactly to the other."""
    u = x / tip()
    return MIDDLE + WAVE_HEIGHT * math.sin(math.pi * 1.45 * u + 0.18) * (1 - u * u)


def halves(start, a, b, end):
    """A cubic curve cut in the middle."""
    mid = lambda p, q: ((p[0] + q[0]) / 2, (p[1] + q[1]) / 2)
    ab, bc, cd = mid(start, a), mid(a, b), mid(b, end)
    abc, bcd = mid(ab, bc), mid(bc, cd)
    centre = mid(abc, bcd)
    return ("C", ab, abc, centre), ("C", bcd, cd, end)


def water():
    """The part of the board below the wave: along the wave to the right, and back over the foot."""
    outline, end = board(), tip()
    (_, left_start), (_, *left) = outline[0:2]
    (_, right_start), (_, *right) = outline[4:6]
    (_, foot_start), foot = outline[6:8]
    lower_left, _ = halves(left_start, *left)
    _, lower_right = halves(right_start, *right)
    return [
        ("M", (-end, MIDDLE)),
        *curve(wave, steps(-end, end, 8)),
        lower_right,
        ("L", foot_start),
        foot,
        ("L", left_start),
        ("C", lower_left[1], lower_left[2], (-end, MIDDLE)),
    ]


def crest(thickness=WAVE_THICKNESS, reach=1.0):
    """The white line of the wave, pointed at both ends."""
    end = tip() * reach
    half = lambda x: thickness / 2 * (1 - (min(abs(x), end) / end) ** 2.4)
    xs = steps(-end, end, 10)
    upper = curve(lambda x: wave(x) + half(x), xs)
    lower = curve(lambda x: wave(x) - half(x), xs[::-1])
    return [("M", (-end, wave(-end)))] + upper + lower


def tassel(grow=0.0, top=None):
    """A cord from the corner of the board, a knot, and the threads that open below it."""
    x = HALF_WIDTH * TASSEL_AT
    top = MIDDLE if top is None else top
    knot = TASSEL_FOOT + (MIDDLE - TASSEL_FOOT) * 0.5
    cord, narrow, wide = 9 + grow, 13 + grow, 27 + grow
    return [
        rounded([(x - cord, top + grow), (x + cord, top + grow), (x + cord, knot), (x - cord, knot)], [4, 4, 0, 0]),
        ellipse(x, knot, 18 + grow, 18 + grow),
        rounded(
            [(x - narrow, knot - 4), (x + narrow, knot - 4), (x + wide, TASSEL_FOOT - grow), (x - wide, TASSEL_FOOT - grow)],
            [2, 2, 7, 7],
        ),
    ]


# In colour, from the ground up. A name is a glyph, its colour stands in the palette of `add_cap.py`.
LAYERS = [
    ("halo", "white", [board(HALO), band(HALO), *tassel(HALO)]),
    ("band", "navy", [band()]),
    ("board", "royal", [board()]),
    ("water", "sky", [water()]),
    ("light", "white", [crest(), *tassel(7)]),
    ("tassel", "sky", tassel()),
]

# In the colour of the text: the same cap, with the wave cut out of the board.
INK = ([board(), band(), *tassel()], [crest(22, 0.9)])
