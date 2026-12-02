"""Story art for the Present -> Past link (the prologue).

Usage (from the project folder, haunt/):   python tools/make_story_art.py          (needs Pillow)
Writes  res/story/mc_headache.png   the MC walking while holding his head. Same layout as res/player/mc.png
                                    (4 columns x 4 rows of 16x32 frames; rows: down, left, right, up)
        res/story/mc_fall.png       32x32 frames. Row 0 = collapsing (5 frames), row 1 = standing up (6 frames)
        res/story/m_bear.png, m_drawing.png, m_car.png    the three childhood things in the Present living room (PLACEHOLDERS)

The MC frames are cut from res/player/mc.png and changed pixel by pixel, so they keep the MC's own colours and outline.
The three childhood things use the original 32-colour room palette (not graded: they lie in the Present house).
Alpha is only 0 or 255, every sprite is drawn at 1:1.
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / 'res' / 'story'

# ---- the MC sprite's own colours, one letter each ---------------------------------------------------------------
MC = {'a': '000000', 'b': '070712', 'c': '0b0e0d', 'd': '02022a', 'e': '121312', 'f': '141716', 'g': '131120', 'h': '101025',
      'i': '131325', 'j': '0a0a38', 'k': '17173b', 'l': '242525', 'm': '1f1b3c', 'n': '222034', 'o': '242233', 'p': '292e2d',
      'q': '252241', 'r': '26204d', 's': '45283c', 't': '3b3b3b', 'u': '3f3f74', 'v': '614358', 'w': '666164', 'x': '867882',
      'y': '6c7c9e', 'z': '94887d', 'A': '5b6ee1', 'B': 'a7998d', 'C': '949eb5', 'D': 'b5a698', 'E': '639bff', 'F': '9badb7',
      'G': 'acacac', 'H': '5fcde4', 'I': 'b4b7be', 'J': 'cbdbfc', 'K': 'ffffff'}
MC_RGB = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) for k, v in MC.items()}
MC_LET = {rgb: k for k, rgb in MC_RGB.items()}

# ---- the room palette (the original 32 colours) for the childhood things ----------------------------------------
ROOM = {'K': '140e0c', 'O': '281f1f', 'W': '2f2626', '3': '3b2417', '4': '5a3a26', '5': '7d553a', '6': '8a6a3a', 'G': 'c9a15a',
        'm': '483d3c', 'n': '5c4c4a', 'o': '675550', 'p': '7b665f', 'q': '867067', 'r': '917a70', 's': 'ac958b', 't': 'c0a69a',
        'u': 'd5b9aa', '1': '592f2f', '2': '4b2728', '7': '6b3a37', '8': '3f2022', 'v': '382d2d', 'w': '3f3534', 'x': '524543',
        'y': '715d56', 'z': '9c867c', 'A': '2b3a3d', 'B': '475a5c', 'C': '6d8283', 'D': '4a5a3c', 'E': '2f3a2b', 'F': '6b7a4f'}
ROOM_RGB = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) for k, v in ROOM.items()}


# ---- a frame is a list of strings, one letter per pixel ('.' = empty) -------------------------------------------
def read_frame(sheet, col, row, w=16, h=32):
    p = sheet.load(); rows = []
    for y in range(h):
        line = ''
        for x in range(w):
            c = p[col * w + x, row * h + y]
            line += MC_LET[c[:3]] if c[3] else '.'
        rows.append(line)
    return rows


def blank(w, h): return ['.' * w for _ in range(h)]


def patch(frame, x, y, lines):
    """Write `lines` into the frame at (x, y). A space leaves the pixel as it was; '.' clears it."""
    out = list(frame)
    for j, line in enumerate(lines):
        row = list(out[y + j])
        for i, ch in enumerate(line):
            if ch != ' ' and 0 <= x + i < len(row): row[x + i] = ch
        out[y + j] = ''.join(row)
    return out


def paste(dest, src, x, y):
    """Copy every non-empty pixel of `src` onto `dest` at (x, y)."""
    out = list(dest)
    for j, line in enumerate(src):
        if not 0 <= y + j < len(out): continue
        row = list(out[y + j])
        for i, ch in enumerate(line):
            if ch != '.' and 0 <= x + i < len(row): row[x + i] = ch
        out[y + j] = ''.join(row)
    return out


def mirror(frame): return [line[::-1] for line in frame]


def to_image(frame, colours):
    im = Image.new('RGBA', (len(frame[0]), len(frame)), (0, 0, 0, 0)); p = im.load()
    for y, line in enumerate(frame):
        for x, ch in enumerate(line):
            if ch != '.': p[x, y] = colours[ch] + (255,)
    return im


# ---- the hand on the head ---------------------------------------------------------------------------------------
# FRONT and BACK: the MC's right arm (on the viewer's left) is lifted; the hand presses on the side of the head.
# The hanging forearm (x 1..3, rows 19..23) is cleared and the same hand is drawn again at the temple.
CLEAR_LEFT_ARM = [(0, 19, '....'), (0, 20, '....'), (0, 21, '....'), (0, 22, '....'), (0, 23, '....')]
HAND_FRONT = [  # x 0..4, rows 7..16
    ' ss  ',
    'sDDs ',
    'sDDDs',
    'sBDxs',
    '.sBs ',
    '.sDs ',
    '.sxs ',
    '.jqj ',
    '..jq ',
    '  jq ',
]
# LEFT: facing left, the near hand covers the forehead and the eyes; its forearm runs down to the shoulder.
CLEAR_LEFT_NEAR = [(7, 19, '  iii.'), (7, 20, 'iiii.'), (7, 21, 'iiii'), (7, 22, 'iiii'), (7, 23, 'iii.')]
HAND_LEFT = [  # x 2..9, rows 6..17
    ' ss     ',
    'sDDs    ',
    'sDDDs   ',
    'sBDDxs  ',
    '.sBxDs  ',
    '  ssDs  ',
    '   sDs  ',
    '   sxs  ',
    '   jqqj ',
    '    jqj ',
    '     jj ',
    '        ',
]
# the second hand, for the frames where both hands grip the head (front view only)
HAND_FRONT_R = [line[::-1] for line in HAND_FRONT]


def closed_eyes(frame, top):
    """Front view: the eyes shut tight (the pupils and the white shine become skin). `top` = how far the head was moved down."""
    return patch(frame, 0, 10 + top, ['    xD    Dx    ', '     D    D     '])


def headache_front(f): # one hand on the head, eyes squeezed shut
    for (x, y, s) in CLEAR_LEFT_ARM: f = patch(f, x, y, [s])
    return closed_eyes(patch(f, 0, 7, HAND_FRONT), 0)


def headache_back(f):
    for (x, y, s) in CLEAR_LEFT_ARM: f = patch(f, x, y, [s])
    return patch(f, 0, 7, HAND_FRONT)


def headache_left(f):
    for (x, y, s) in CLEAR_LEFT_NEAR: f = patch(f, x, y, [s])
    return patch(f, 2, 6, HAND_LEFT)


def both_hands(f):
    f = patch(f, 11, 19, ['....', '....', '....', '....', '....'])
    return patch(f, 11, 7, HAND_FRONT_R)


def walk_row(frames, upper):
    """The headache walk: the stiff, edited upper body (rows 0..24) on the legs of each walk frame (rows 25..31)."""
    return [upper[:25] + f[25:] for f in frames]


# ---- collapsing and standing up (front view, 32x32, feet on the bottom row, centred) ------------------------------
KNEEL_LEGS = [
    '....clppppll....',
    '...cplccccplc...',
    '..clpc....cplc..',
    '..cccc....cccc..',
]


def on_canvas(fr, dx=8):
    """A 16 px wide figure on a 32x32 canvas, its feet on the bottom row."""
    c = blank(32, 32)
    return paste(c, fr, dx, 32 - len(fr))


def kneel(upper):
    """Kneeling: the upper body (rows 0..23) on bent legs, so the whole figure is 28 px tall."""
    return on_canvas(upper[:24] + KNEEL_LEGS)


def crouch(f, lean=0):
    """Knees giving way: the same figure 3 px shorter (three leg rows dropped), leaning `lean` px to the side."""
    return on_canvas(f[:25] + f[28:], 8 + lean)


def bowed(upper, eyes_shut):
    """The head drops forward over the chest, the arms hang: the moment before the fall (or just after waking)."""
    head, body = upper[:15], upper[15:24]
    if eyes_shut: head = closed_eyes(head + blank(16, 1), 0)[:15]
    fr = blank(16, 26)
    fr = paste(fr, body, 0, 17)          # the body sits 2 px lower than usual ...
    fr = paste(fr, head, 0, 6)           # ... and the head 4 px lower still, sunk over the collar
    return on_canvas(fr[2:] + KNEEL_LEGS)


def lying(f):
    """Lying on the floor: the standing sprite turned a quarter, head to the left (32 wide, 16 tall)."""
    im = to_image(f, MC_RGB).transpose(Image.ROTATE_90)
    rows = []
    p = im.load()
    for y in range(im.height):
        rows.append(''.join(MC_LET[p[x, y][:3]] if p[x, y][3] else '.' for x in range(im.width)))
    c = blank(32, 32)
    return paste(c, rows, 0, 32 - len(rows) - 1)


# ---- the three childhood things (PLACEHOLDERS) -------------------------------------------------------------------
BEAR = [  # 12x13: a worn teddy bear sitting on the floor, one button eye
    '.KK......KK.',
    'K55K....K55K',
    'K5G5KKKK5G5K',
    '.K55555555K.',
    'K5555555555K',
    'K55K5555t55K',
    'K555GGGG555K',
    '.K55GKKG55K.',
    '.KK55GG55KK.',
    'K55K5555K55K',
    'K55K5GG5K55K',
    'K555KKKK555K',
    '.KKK....KKK.',
]
DRAWING = [  # 16x12: a crayon drawing on a sheet of paper: a tall figure holding hands with a small one, and a sun
    'KKKKKKKKKKKKKKKK',
    'KuuuuuuuuuuuuGuK',
    'Kuu11uuuuuuuGGGK',
    'Kuu11uuuuuuuuGuK',
    'Kuuu1uuuuuuuuuuK',
    'Ku11111uuBBuuuuK',
    'Kuuu1uu1uBBuuuuK',
    'Kuuu1uuuBBBBuuuK',
    'Kuu1u1uuuBBuuuuK',
    'Ku1uuu1uBuuBuuuK',
    'KFFFFFFFFFFFFFFK',
    'KKKKKKKKKKKKKKKK',
]
CAR = [  # 12x8: a small wind-up toy car
    '...KKKKK....',
    '..K7uuB7K...',
    '.KK7777777K.',
    'K7777777777K',
    'K1G11111G11K',
    'KK1111111KKK',
    '.KAAK..KAAK.',
    '..KK....KK..',
]


def sheet(frames_rows, fw, fh):
    cols = max(len(r) for r in frames_rows)
    im = Image.new('RGBA', (cols * fw, len(frames_rows) * fh), (0, 0, 0, 0))
    for j, row in enumerate(frames_rows):
        for i, fr in enumerate(row): im.alpha_composite(to_image(fr, MC_RGB), (i * fw, j * fh))
    return im


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    mc = Image.open(ROOT / 'res' / 'player' / 'mc.png').convert('RGBA')
    rows = [[read_frame(mc, c, r) for c in range(4)] for r in range(4)]

    # 1) the headache walk: down, left, right (= left mirrored), up
    down = walk_row(rows[0], headache_front(rows[0][0]))
    left = walk_row(rows[1], headache_left(rows[1][1]))
    right = [mirror(f) for f in left]
    up = walk_row(rows[3], headache_back(rows[3][0]))
    sheet([down, left, right, up], 16, 32).save(OUT / 'mc_headache.png')

    # 2) collapsing and standing up (front view)
    stand = rows[0][0]
    one_hand = headache_front(stand)
    two_hands = both_hands(one_hand)
    shut = closed_eyes(stand, 0)
    collapse = [on_canvas(one_hand), crouch(two_hands, -1), kneel(two_hands), bowed(stand, True), lying(shut)]
    stand_up = [lying(shut), lying(stand), bowed(stand, False), kneel(one_hand), crouch(one_hand), on_canvas(one_hand)]
    sheet([collapse, stand_up], 32, 32).save(OUT / 'mc_fall.png')

    # 3) the childhood things
    to_image(BEAR, ROOM_RGB).save(OUT / 'm_bear.png')
    to_image(DRAWING, ROOM_RGB).save(OUT / 'm_drawing.png')
    to_image(CAR, ROOM_RGB).save(OUT / 'm_car.png')
    print('wrote', ', '.join(sorted(p.name for p in OUT.glob('*.png'))))


if __name__ == '__main__':
    main()
