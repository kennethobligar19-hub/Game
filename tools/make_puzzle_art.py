"""Puzzle art for the Past house (the second half of the game): the inventory / pickup sprites and the two mirror reflections.

Usage (from the project folder, haunt/):   python3 tools/make_puzzle_art.py          (needs Pillow)
Writes  res/items/*.png   i_<id>.png = 16x16 inventory icon (also the sprite on the floor when the item is the same size)
                          w_<id>.png = the smaller sprite that sits on furniture in a room
        res/ui/mirror_wrong.png   the shadow with red eyes (what the fog hides until the three things are placed)
        res/ui/mirror_truth.png   the MC's real sprite (shown part by part as the hair tie, ID and shoes are placed). Needs res/player/mc.png

Rules (same as STYLE_README.md / the room art): ONLY the original 32 palette colours, run through the same colour grade as
make_lived_in_art.py (so they match the Past rooms), alpha only 0 or 255, 1 px dark outline, light from the top-left,
1 art pixel = 1 game pixel (never scaled). Every sprite is drawn here from shapes + a few hand-placed pixels.
"""
import os, sys
from pathlib import Path
from PIL import Image

# ---- the 32 palette colours, graded exactly like make_lived_in_art.py -------------------------------------------
SH, HL = (30, 22, 52), (236, 208, 160)
def grade(c):
    r, g, b = c; L = (0.3 * r + 0.59 * g + 0.11 * b) / 255; t = L ** 0.85
    base = [SH[i] + (HL[i] - SH[i]) * t for i in range(3)]
    gray = L * 255; des = [gray + (v - gray) * 0.65 for v in (r, g, b)]
    out = [0.5 * base[i] + 0.5 * des[i] for i in range(3)]
    out[0] -= 6 * (1 - t); out[2] += 12 * (1 - t)
    return tuple(max(0, min(255, int(round(v)))) for v in out)

# one letter per palette colour (original hex)
LET = {'K': '140e0c', 'O': '281f1f', 'W': '2f2626', '3': '3b2417', '4': '5a3a26', '5': '7d553a', '6': '8a6a3a', 'G': 'c9a15a',
       'm': '483d3c', 'n': '5c4c4a', 'o': '675550', 'p': '7b665f', 'q': '867067', 'r': '917a70', 's': 'ac958b', 't': 'c0a69a',
       'u': 'd5b9aa', '1': '592f2f', '2': '4b2728', '7': '6b3a37', '8': '3f2022', 'v': '382d2d', 'w': '3f3534', 'x': '524543',
       'y': '715d56', 'z': '9c867c', 'A': '2b3a3d', 'B': '475a5c', 'C': '6d8283', 'D': '4a5a3c', 'E': '2f3a2b', 'F': '6b7a4f'}
RGB = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) for k, v in LET.items()}
GRADED = {k: grade(c) for k, c in RGB.items()}
OUT = 'O'

# The three mirror items are the MC's OWN things (the blue tie on the topknot, the ID on the chest, the black shoes), so they use the
# colours of the MC sprite (res/player/mc.png) instead of the room palette; the red eyes of the shadow are the only red in the game.
MC_RGB = {'H': 'cbdbfc', 'I': '639bff', 'J': '5b6ee1', 'L': '3f3f74',          # hair tie: highlight, band, shade, dark
          'M': '101025',                                                       # the MC's navy outline
          'P': 'b4b7be', 'Q': 'ffffff', 'S': '949eb5', 'R': '6c7c9e',          # ID card, its shine, shade, and the lanyard
          'T': '292e2d', 'U': '0b0e0d', 'V': '666164',                         # shoes: leather, dark outline, sole shine
          'e': 'dc1824', 'f': '8c0c18', 'g': '560a16',                         # red eyes: core, rim, glow
          'j': '0a0810', 'k': '1e162c'}                                        # the shadow: body, rim
GRADED.update({k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) for k, v in MC_RGB.items()})

# ---- a tiny pixel canvas ---------------------------------------------------------------------------------------
class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = [[None] * w for _ in range(h)]      # letter or None
        self.part = [[0] * w for _ in range(h)]       # which part drew the pixel (for rim light)
        self.n = 0

    def inside(self, x, y): return 0 <= x < self.w and 0 <= y < self.h
    def get(self, x, y): return self.px[y][x] if self.inside(x, y) else None

    def shape(self, cells, base, hi=None, lo=None):
        """Fill a set of (x, y) cells as one part. Pixels on its top/left rim get `hi`, bottom/right rim get `lo`."""
        self.n += 1; cells = set(cells)
        for (x, y) in cells:
            c = base
            if hi and ((x, y - 1) not in cells or (x - 1, y) not in cells): c = hi
            if lo and ((x, y + 1) not in cells or (x + 1, y) not in cells) and not ((x, y - 1) not in cells or (x - 1, y) not in cells): c = lo
            if self.inside(x, y): self.px[y][x] = c; self.part[y][x] = self.n

    def set(self, x, y, c):
        if self.inside(x, y): self.px[y][x] = c

    def outline(self, c=OUT):
        add = []
        for y in range(self.h):
            for x in range(self.w):
                if self.px[y][x] is None and any(self.get(x + dx, y + dy) not in (None, c) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    add.append((x, y))
        for x, y in add: self.px[y][x] = c

    def image(self):
        im = Image.new('RGBA', (self.w, self.h), (0, 0, 0, 0)); p = im.load()
        for y in range(self.h):
            for x in range(self.w):
                if self.px[y][x]: p[x, y] = GRADED[self.px[y][x]] + (255,)
        return im

def rect(x, y, w, h): return {(i, j) for j in range(y, y + h) for i in range(x, x + w)}
def ell(cx, cy, rx, ry):
    return {(x, y) for y in range(int(cy - ry - 1), int(cy + ry + 2)) for x in range(int(cx - rx - 1), int(cx + rx + 2))
            if ((x + .5 - cx) / rx) ** 2 + ((y + .5 - cy) / ry) ** 2 <= 1.0}

def from_map(rows):
    c = Canvas(len(rows[0]), len(rows))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.': c.px[y][x] = ch
    return c

# ---- the items --------------------------------------------------------------------------------------------------
def hairtie_icon():
    """The blue tie from the MC's topknot, as an elastic loop."""
    c = Canvas(16, 16)
    ring = ell(8, 8.5, 6.0, 5.2) - ell(8, 8.5, 3.9, 3.1)
    c.shape(ring, 'I', 'H', 'J')                                                           # the band
    c.shape(rect(4, 10, 2, 2) | rect(10, 11, 3, 2), 'L')                                   # darker twist where it is wrapped
    c.set(4, 6, 'Q'); c.set(5, 5, 'H'); c.set(6, 4, 'H')                                   # shine
    c.outline('M'); return c

def hairtie_world():
    c = Canvas(8, 8)
    c.shape(ell(4, 4, 3.2, 2.9) - ell(4, 4, 1.4, 1.1), 'I', 'H', 'J'); c.set(2, 2, 'Q')
    c.outline('M'); return c

def id_icon():
    """The ID that hangs on the MC's chest, on its lanyard."""
    c = Canvas(16, 16)
    for (x, y) in ((4, 0), (5, 0), (5, 1), (6, 1), (6, 2), (7, 2), (11, 0), (10, 0), (10, 1), (9, 1), (9, 2), (8, 2)): c.set(x, y, 'R')   # the strap
    c.shape(rect(6, 3, 4, 2), 'S', 'P', 'R')                                               # the clip
    c.shape(rect(3, 5, 10, 10), 'P', 'Q', 'S')                                             # the card
    c.shape(rect(5, 7, 3, 4), 'R'); c.set(6, 8, 'P')                                       # the photo
    c.shape(rect(9, 7, 3, 1) | rect(9, 9, 3, 1) | rect(5, 12, 7, 1), 'R')                  # the lines of text
    c.outline('M'); return c

def id_world():
    """The ID lying on the sofa, its lanyard curled beside it."""
    c = Canvas(12, 8)
    c.shape(rect(1, 1, 7, 6), 'P', 'Q', 'S'); c.shape(rect(2, 2, 2, 3), 'R'); c.shape(rect(5, 3, 2, 1) | rect(5, 5, 2, 1), 'R')
    for (x, y) in ((8, 2), (9, 2), (10, 3), (10, 4), (9, 5), (8, 5)): c.set(x, y, 'R')     # the lanyard
    c.outline('M'); return c

SHOE = ["..UUUU......",
        ".UTTTTU.....",
        ".UTTTTTUUU..",
        ".UTVTTTTTTU.",
        ".UTTTTTTTTTU",
        ".UVVVVVVVVVU",
        "..UUUUUUUUU."]
def shoes_icon():
    """The MC's black shoes, a pair."""
    c = Canvas(16, 16)
    for (ox, oy) in ((3, 1), (1, 8)):                                                      # the back one, then the front one
        for y, row in enumerate(SHOE):
            for x, ch in enumerate(row):
                if ch != '.' and c.inside(ox + x, oy + y): c.px[oy + y][ox + x] = ch
    return c

def shoes_world():
    """A pair of shoes lying by the chair."""
    c = Canvas(12, 8)
    for (ox, oy) in ((0, 0), (6, 3)):
        for y, row in enumerate((".UUU..", "UTTTU.", "UTTTTU", "UVVVVU", ".UUUU.")):
            for x, ch in enumerate(row):
                if ch != '.' and c.inside(ox + x, oy + y): c.px[oy + y][ox + x] = ch
    return c

# the three kitchen vessels that sit on the table (same shapes as the water puzzle screen)
def pitcher():
    c = Canvas(11, 12)
    c.shape(rect(1, 4, 7, 8), 's', 'u', 'p'); c.shape(rect(2, 1, 5, 3), 's', 'u', 'p'); c.shape(rect(8, 5, 1, 5), 'p')
    c.shape(rect(2, 6, 1, 5), 'u')
    c.outline(); return c
def mug():
    c = Canvas(9, 8)
    c.shape(rect(1, 1, 6, 6), 's', 'u', 'p'); c.shape(rect(7, 2, 1, 4), 'p'); c.shape(rect(2, 3, 1, 3), 'u')
    c.outline(); return c
def pot():
    c = Canvas(13, 9)
    c.shape(rect(1, 2, 10, 6), 'o', 'q', 'm'); c.shape(rect(1, 2, 10, 1), 'r'); c.shape(rect(0, 3, 1, 2) | rect(11, 3, 1, 2), 'n')
    c.shape(rect(2, 4, 1, 3), 'q')
    c.outline(); return c

CUP = ["................",
       "................",
       "...OOOOOOOOOO...",
       "...OtssssssrO...",
       "...OusssssssO...",
       "...OusssssssO...",
       "...OusssssssO...",
       "...OusssssssO...",
       "...OusssssssO...",
       "....OusssssO....",
       "....OusssssO....",
       "....OusssssO....",
       "....OtyyyyyO....",
       "....OOOOOOOO....",
       "................",
       "................"]
CUP_W = ["................",
         "................",
         "...OOOOOOOOOO...",
         "...OtssssssrO...",
         "...OusssssssO...",
         "...OusssssssO...",
         "...OuuuuuuuuO...",
         "...OuCCCCCCCO...",
         "...OuCCCCCBBO...",
         "....OuCCCCBO....",
         "....OuCCCBBO....",
         "....OuCCCBBO....",
         "....OtBBBBBO....",
         "....OOOOOOOO....",
         "................",
         "................"]
NOTE = ["................",
        "....OOOOO.......",
        "...OuuuuuOOO....",
        "..OuutuuuuuuO...",
        "..OutuunnnuuO...",
        "..OuuuuuuuutO...",
        "...OuunnnnuuO...",
        "..OuutuuuuuuO...",
        "..OuuuunnnuuO...",
        "..OtuuuuuuutO...",
        "...OuunnuuuuO...",
        "..OuuuuuuutuO...",
        "...OtuuuuuuO....",
        "....OOOtuOO.....",
        "........OO......",
        "................"]
KEY = ["................",
       "................",
       "..OOOO..........",
       ".OGuuGOO........",
       "OGu..6GO........",
       "OGu..6GOOOOOOOO.",
       "OGGuG6GGuGGGGGGO",
       ".OGGGGOOO6666G6O",
       "..OOOO..OOOOOOO.",
       "......OO..OO.OO.",
       "......OG..OG.OG.",
       "......OO..OO.OO.",
       "................",
       "................",
       "................",
       "................"]

def key():
    c = Canvas(16, 16)
    c.shape(ell(4, 6, 3.6, 3.6) - ell(4, 6, 1.5, 1.5), 'G', 'u', '6')                      # the bow
    c.shape(rect(7, 5, 8, 2), 'G', 'u', '6')                                               # the shaft
    c.shape(rect(10, 7, 2, 3) | rect(13, 7, 2, 2), 'G', 'u', '6')                          # the teeth
    c.outline(); return c

# the notes button in the inventory tab: a spiral notebook (its own sprite; it is NOT the crumpled-paper icon)
def notebook(active=False):
    cover, chi, clo = ('G', 'u', '6') if active else ('5', '6', '4')
    c = Canvas(22, 19)
    c.shape(rect(4, 2, 17, 15), 'u', 't', 's')                                             # the pages, seen at the right and bottom edge
    c.shape(rect(3, 1, 16, 14), cover, chi, clo)                                           # the cover
    c.shape(rect(3, 1, 3, 14), clo if not active else '6', cover, clo)                     # the spine strip
    for y in (3, 7, 11):                                                                   # the spiral rings sticking out on the left
        c.shape(rect(0, y, 5, 1), 'z', 'u', 'p')
        c.set(5, y, 'O')
    c.shape(rect(9, 4, 8, 6), 'u', 't', 's')                                               # the label
    for x in range(10, 16): c.set(x, 6, 'n')
    for x in range(10, 14): c.set(x, 8, 'n')
    c.shape(rect(18, 1, 1, 14), 'm')                                                       # the elastic band
    c.shape(rect(13, 16, 2, 3), '7', '1', '2')                                             # the bookmark ribbon
    c.outline(); return c

# the memory fragments: pieces of one jagged pane of glass (4 pieces; the first three exist so far). Cut from a single 30x30 pane,
# so when the fourth is made the four fit together again.
def pane_pieces():
    jv = [0,0,1,1,2,2,1,0,-1,-1,-2,-2,-1,0,1,2,2,1,0,-1,-2,-1,0,1,1,0,-1,-1,0,0]      # how the vertical crack wanders
    jh = [0,-1,-1,0,1,2,2,1,0,-1,-2,-2,-1,0,1,1,2,2,1,0,-1,-1,0,1,2,1,0,0,-1,0]       # how the horizontal crack wanders
    cells = [set(), set(), set(), set()]
    for y in range(30):
        for x in range(30):
            if (x < 2 and y < 2 - x) or (x > 27 and y < x - 27) or (x < 2 and y > 27 + x - 1) or (x > 27 and y > 56 - x):   # chipped corners
                continue
            left = x < 15 + jv[y]; top = y < 15 + jh[x]
            cells[(0 if left else 1) + (0 if top else 2)].add((x, y))
    return cells

def fragment(k):
    cells = pane_pieces()[k]
    x0 = min(x for x, y in cells); y0 = min(y for x, y in cells)
    mine = {(x - x0 + 1, y - y0 + 1) for x, y in cells}
    c = Canvas(20, 20)
    c.shape(mine, 'C', 'u', 'B')
    for i in range(6):                                                                       # a glint across the glass
        for (gx, gy) in ((3 + i, 11 - i), (4 + i, 11 - i)):
            if (gx, gy) in mine and c.get(gx, gy) == 'C': c.set(gx, gy, 't' if gy == 11 - i and gx == 3 + i else 's')
    for (gx, gy) in ((12, 14), (13, 13), (11, 8), (7, 14), (14, 9)):
        if (gx, gy) in mine and c.get(gx, gy) == 'C': c.set(gx, gy, 'B')
    c.outline(); return c

ITEMS = {'frag1': lambda: fragment(0), 'frag2': lambda: fragment(1), 'frag3': lambda: fragment(2), 'frag4': lambda: fragment(3), 'notebook': notebook, 'notebook_hi': lambda: notebook(True),
         'i_hairtie': hairtie_icon, 'i_id': id_icon, 'i_shoes': shoes_icon, 'i_key': key,
         'i_cup': lambda: from_map(CUP), 'i_cup_water': lambda: from_map(CUP_W), 'i_note': lambda: from_map(NOTE),
         'w_hairtie': hairtie_world, 'w_id': id_world, 'w_shoes': shoes_world,
         'w_pitcher': pitcher, 'w_mug': mug, 'w_pot': pot}
OLD_FILES = ['i_bear', 'i_towel', 'w_towel']                                             # sprites of the earlier mirror items, removed

# ---- the mirror reflections (100 x 118, the glass of MirrorView) --------------------------------------------------
# The MC's real front sprite (frame 0 of res/player/mc.png, 16x32) is shown at 3x (48x96), centred on the glass. Its three parts are the
# three bands of the mirror: the head (rows 0-14), the body (rows 15-23) and the legs with the shoes (rows 24-31). Until a band is cleared
# it shows the SHADOW of the same figure (a flat dark silhouette) with red eyes; once the right thing is placed it shows the real sprite.
GW, GH = 100, 118
K3, FX, FY = 3, 26, 11                                  # scale of the sprite, and where its top-left corner sits on the glass
BAND_ROWS = (0, 15, 24, 32)                             # sprite rows where head / body / legs start (and the end)

def mc_front(root):
    return Image.open(root / 'res' / 'player' / 'mc.png').convert('RGBA').crop((0, 0, 16, 32)).resize((16 * K3, 32 * K3), Image.NEAREST)

def glass_background():
    """The empty glass: a cool grey-green with a diagonal glint and a darker rim, so the dark shadow reads against it."""
    c = Canvas(GW, GH)
    c.shape(rect(0, 0, GW, GH), 'B')
    for y in range(GH):
        for x in range(GW):
            if (x + y * 2) % 47 < 3 and x < 70 and y < 80: c.px[y][x] = 'C'                # a glint streak
            if x < 2 or y < 2 or x >= GW - 2 or y >= GH - 2 or (x + y) % 2 == 0 and (x < 5 or x >= GW - 5 or y >= GH - 4): c.px[y][x] = 'A'
    return c

def floor_shadow(im, tone):
    """A flat oval under the feet so the figure stands on the glass."""
    p = im.load(); col = GRADED[tone] + (255,)
    for (x, y) in ell(50, FY + 32 * K3 + 1, 17, 3):
        if (x + y) % 2 == 0 and 0 <= x < GW and 0 <= y < GH: p[x, y] = col

def truth_reflection(root):
    """The MC as they really are: the original sprite."""
    im = glass_background().image(); floor_shadow(im, 'A')
    im.alpha_composite(mc_front(root), (FX, FY)); return im

def wrong_reflection(root):
    """A shadow in the MC's shape, with red eyes."""
    im = glass_background().image(); floor_shadow(im, 'A')
    spr = mc_front(root); sp = spr.load(); w, h = spr.size
    sh = Image.new('RGBA', (w, h), (0, 0, 0, 0)); q = sh.load()
    def solid(x, y): return 0 <= x < w and 0 <= y < h and sp[x, y][3] > 0
    for y in range(h):
        for x in range(w):
            if not solid(x, y): continue
            rim = not solid(x - 1, y) or not solid(x, y - 1)
            q[x, y] = GRADED['k' if rim else 'j'] + (255,)                                  # flat shadow, a faint lit edge top-left
    ex = [(5 * K3, 10 * K3), (9 * K3, 10 * K3)]                                            # the two eyes of the sprite, at 3x
    for (x0, y0) in ex:
        for dy in range(-2, 6):                                                            # a glow: a checker of dark red around the eye
            for dx in range(-2, 8):
                gx, gy = x0 + dx, y0 + dy
                if (gx + gy) % 2 == 0 and q[gx, gy][3] > 0: q[gx, gy] = GRADED['g'] + (255,)
        for dy in range(0, 4):
            for dx in range(0, 6): q[x0 + dx, y0 + 1 + dy] = GRADED['f' if dy in (0, 3) or dx in (0, 5) else 'e'] + (255,)   # the eye: a red core in a darker rim
    im.alpha_composite(sh, (FX, FY)); return im

def main():
    root = Path(__file__).resolve().parent.parent
    (root / 'res' / 'items').mkdir(parents=True, exist_ok=True); (root / 'res' / 'ui').mkdir(parents=True, exist_ok=True)
    for name in OLD_FILES:
        f = root / 'res' / 'items' / (name + '.png')
        if f.exists(): f.unlink()
    for name, fn in ITEMS.items():
        fn().image().save(root / 'res' / 'items' / (name + '.png'))
    wrong_reflection(root).save(root / 'res' / 'ui' / 'mirror_wrong.png')
    truth_reflection(root).save(root / 'res' / 'ui' / 'mirror_truth.png')
    print('built', len(ITEMS), 'item sprites and 2 reflections')

if __name__ == '__main__':
    main()
