"""Art for the end of the game: the shadow chase, the hidden room, the picture in the frame and the boss room.

Usage (from the project folder, haunt/):   python tools/make_endgame_art.py          (needs Pillow)
Needs res/player/mc.png and the Past room art in res/past/ (with their _over depth layers).
Writes res/endgame/
    shadow.png            the chasing shadow: the MC's walk sheet as a flat silhouette with red eyes (same layout as mc.png)
    boss.png              the giant shadow (the MC's front frame at 3x, red eyes)
    hand.png              a shadow hand rising from the floor
    crate.png, chair.png  furniture that falls / is thrown
    door_west.png, door_east.png   a door in a side wall (cut from the Past living room)
    memory_room.png (+ _over.png/.txt)   the hidden room, 160x112, with the table and the photo frame
    tangled.png (+ _over.png/.txt)       the boss room, 320x192: pieces of every room, mixed up
    piece1..4.png         the four pieces of the pane at 3x (90x90 each, in their place in the frame)
    picture.png           the picture behind the glass (PLACEHOLDER), 90x90

Rules as everywhere (docs/STYLE_README.md): only palette colours graded like the Past (the MC's own colours and the red eyes are
the one exception, as in the mirror), alpha 0 or 255, 1 art pixel = 1 game pixel (the pieces and the boss are drawn at 3x, like the
mirror reflection).
"""
import os, sys, random
from pathlib import Path
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_puzzle_art as mp          # the graded palette (mp.GRADED), the pixel Canvas and the pane pieces

ROOT = Path(__file__).resolve().parent.parent
PAST = ROOT / 'res' / 'past'
OUT = ROOT / 'res' / 'endgame'
G = mp.GRADED                         # letter -> graded RGB


def rgba(letter): return G[letter] + (255,)


def past(name): return Image.open(PAST / name).convert('RGBA')


def occluders(stem):
    """The standing objects of a Past room: (x, y, w, h, base) lines of <stem>_over.txt, and the _over.png they are cut from."""
    rows = [tuple(int(v) for v in line.split()) for line in open(PAST / (stem + '_over.txt')) if line.strip()]
    return rows, past(stem + '_over.png')


def from_map(rows, colours):
    im = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0)); p = im.load()
    for y, line in enumerate(rows):
        for x, ch in enumerate(line):
            if ch != '.': p[x, y] = colours[ch]
    return im


# ---------------------------------------------------------------------------------------------------- the shadow
EYE_WHITES = {(0xac, 0xac, 0xac), (0xff, 0xff, 0xff)}       # the eye whites and shine of mc.png become red


def silhouette(im, eyes=True):
    """A flat dark copy of a sprite: dark body, a faint rim top-left, red where the eyes were."""
    w, h = im.size; s = im.load()
    out = Image.new('RGBA', (w, h), (0, 0, 0, 0)); o = out.load()
    def solid(x, y): return 0 <= x < w and 0 <= y < h and s[x, y][3] > 0
    for y in range(h):
        for x in range(w):
            if not solid(x, y): continue
            if eyes and s[x, y][:3] in EYE_WHITES: o[x, y] = rgba('e')
            else: o[x, y] = rgba('k' if not solid(x - 1, y) or not solid(x, y - 1) else 'j')
    return out


def shadow_sheet():
    mc = Image.open(ROOT / 'res' / 'player' / 'mc.png').convert('RGBA')
    sheet = silhouette(mc)
    back = silhouette(mc.crop((0, 96, 64, 128)), eyes=False)   # row 3 faces away: no eyes
    sheet.paste(back, (0, 96))
    return sheet


def boss():
    mc = Image.open(ROOT / 'res' / 'player' / 'mc.png').convert('RGBA').crop((0, 0, 16, 32))
    big = silhouette(mc).resize((48, 96), Image.NEAREST)
    p = big.load()
    eyes = [(x, y) for y in range(96) for x in range(48) if p[x, y][:3] == G['e']]
    for (x, y) in eyes:                                        # a dark red glow around the eyes, on a checker
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                X, Y = x + dx, y + dy
                if 0 <= X < 48 and 0 <= Y < 96 and p[X, Y][3] and p[X, Y][:3] != G['e'] and (X + Y) % 2 == 0: p[X, Y] = rgba('g')
    return big


HAND = [  # 12x16: a shadow hand reaching up out of the floor
    '..k..k..k...',
    '..kj.kj.kj..',
    '..jj.jj.jj..',
    'k.jj.jj.jj..',
    'kjjj.jj.jj..',
    '.jjjkjjkjj..',
    '.jjjjjjjjj..',
    '.jjjjjjjjjk.',
    '..jjjjjjjjj.',
    '..jjjjjjjj..',
    '...jjjjjj...',
    '...jjjjjj...',
    '...jjjjjj...',
    '..jjjjjjjj..',
    '.jjjjjjjjjj.',
    'jjjjjjjjjjjj',
]

CRATE = [  # 16x16 wooden crate, light from the top-left
    'OOOOOOOOOOOOOOOO',
    'O66666666666665O',
    'O6GG6666666G655O',
    'O6G66666666G655O',
    'O66O5555555O655O',
    'O65O6666666O555O',
    'O65O6666666O555O',
    'O65OOOOOOOOO555O',
    'O65O6666666O555O',
    'O65O6666666O555O',
    'O65O6666666O555O',
    'O66O5555555O655O',
    'O6G66666666G655O',
    'O65555555555554O',
    'O44444444444444O',
    'OOOOOOOOOOOOOOOO',
]


# ---------------------------------------------------------------------------------------------------- the hidden room
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def vignette(im, strength=1.0, dark='O', start=0.62):
    """Dithered darkening towards the edges (no semi-transparent pixels), like the room art."""
    w, h = im.size; p = im.load()
    for y in range(h):
        for x in range(w):
            dx = abs(x - w / 2) / (w / 2); dy = abs(y - h / 2) / (h / 2)
            d = max(dx, dy)
            v = max(0.0, (d - start) / (1 - start)) * strength
            if v * 16 > BAYER[y % 4][x % 4] + 0.5: p[x, y] = rgba(dark)


def memory_room():
    W, H = 160, 112
    im = Image.new('RGBA', (W, H), rgba('K'))
    # floor: planks cut from the Past living room, repeated
    floor = past('living_room.png').crop((200, 52, 232, 84))
    for y in range(32, H, 32):
        for x in range(0, W, 32): im.paste(floor, (x, y))
    # back wall: wallpaper with small diamonds, a moulding on top and a wooden wainscot at the bottom
    p = im.load()
    for y in range(0, 32):
        for x in range(W):
            if y < 2: c = 'O'
            elif y < 3: c = '4'
            elif y < 22: c = 'q' if (x % 8 == 4 and y % 8 == 6) or (x % 8 in (3, 5) and y % 8 == 7) or (x % 8 == 4 and y % 8 == 0) else 'p'
            elif y == 22: c = 'O'
            elif y == 23: c = '6'
            elif y < 31: c = '5' if x % 16 not in (0, 15) else '4'
            else: c = 'O'
            p[x, y] = rgba(c)
    # thin side walls and the bottom edge
    for y in range(32, H):
        for x in list(range(0, 4)) + list(range(W - 4, W)): p[x, y] = rgba('O' if x in (3, W - 4) else 'W')
    for y in range(H - 4, H):
        for x in range(W): p[x, y] = rgba('W' if y > H - 4 else 'O')
    # the table (the Past living room's low table) and the photo frame standing on it, empty: its glass is missing
    _, lover = occluders('living_room')
    table = lover.crop((136, 100, 184, 132))
    TX, TY = 56, 40
    im.alpha_composite(table, (TX, TY))
    frame = from_map([
        'OOOOOOOOO',
        'OG66666GO',
        'O6OOOOO5O',
        'O6OAAAO5O',
        'O6OAAAO5O',
        'O6OAAAO5O',
        'O6OAAAO5O',
        'O6OOOOO5O',
        'OG55555GO',
        'OOOOOOOOO',
        '..O...O..',
    ], {k: rgba(k) for k in 'OG65A'})
    FXp, FYp = TX + 20, TY - 6
    im.alpha_composite(frame, (FXp, FYp))
    vignette(im, 0.8, start=0.72)
    # depth layer: the table with the frame
    over = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    box = (TX, TY - 6, TX + 48, TY + 32)
    over.paste(im.crop(box), box[:2])
    return im, over, ['%d %d %d %d %d' % (TX, TY - 6, 48, 38, TY + 32)]


# ---------------------------------------------------------------------------------------------------- the boss room
PALETTE = sorted(set(G[k] for k in mp.LET))                    # the graded room colours


def nearest(c):
    return min(PALETTE, key=lambda q: (q[0] - c[0]) ** 2 + (q[1] - c[1]) ** 2 + (q[2] - c[2]) ** 2)


def darker(im, f=0.72):
    """Every pixel moved to the graded palette colour nearest to a darker, colder copy of it (so the palette stays closed)."""
    p = im.load(); cache = {}
    for y in range(im.height):
        for x in range(im.width):
            c = p[x, y]
            if c[3] == 0: continue
            if c[:3] not in cache: cache[c[:3]] = nearest((c[0] * f, c[1] * f * 0.95, c[2] * f * 1.08))
            p[x, y] = cache[c[:3]] + (255,)


ROOMS = ['living_room', 'kitchen', 'fathers_office', 'mc_bedroom', 'bathroom']

# the furniture dropped into the boss room: (room, the object's x, y in that room's _over.txt, where it goes, flipped?)
# Keep in step with TangledRoom.java only through tangled_over.txt: the room makes a solid at the foot of every object listed there.
FURNITURE = [
    ('mc_bedroom', 32, 32, (30, 60), False),       # the bed
    ('living_room', 136, 140, (226, 134), True),   # the sofa
    ('living_room', 196, 92, (250, 60), True),     # an armchair
    ('fathers_office', 118, 50, (206, 96), True),  # the office chair
    ('bathroom', 104, 90, (84, 120), False),       # a bathroom stool
    ('mc_bedroom', 104, 112, (110, 150), True),    # the bedroom plant
    ('living_room', 8, 0, (60, 120), True),        # a bookshelf, fallen into the middle of the floor
]


def tangled():
    rnd = random.Random(404)
    W, H = 320, 192
    im = Image.new('RGBA', (W, H), rgba('K'))
    arts = {r: past(r + '.png') for r in ROOMS}
    occ = {r: occluders(r) for r in ROOMS}
    # the wall band: 32 px wide strips of the five back walls, side by side, in a random order
    for x in range(0, W, 32):
        r = rnd.choice(ROOMS); a = arts[r]
        sx = rnd.randrange(8, a.width - 40) // 8 * 8
        im.paste(a.crop((sx, 0, sx + 32, 32)), (x, 0))
    # the floor: 32x32 blocks of the five floors (only where nothing stands), mixed up, some turned over
    cand = []
    for r in ROOMS:
        a = arts[r]; rects = occ[r][0]
        for y in range(40, a.height - 44, 8):
            for x in range(12, a.width - 44, 8):
                if all(x + 32 <= ox or ox + ow <= x or y + 32 <= oy or oy + oh <= y for (ox, oy, ow, oh, _) in rects): cand.append((r, x, y))
    for y in range(32, H, 32):
        for x in range(0, W, 32):
            r, sx, sy = rnd.choice(cand)
            block = arts[r].crop((sx, sy, sx + 32, sy + 32))
            if rnd.random() < 0.35: block = block.transpose(Image.FLIP_LEFT_RIGHT)
            if rnd.random() < 0.2: block = block.transpose(Image.FLIP_TOP_BOTTOM)
            im.paste(block, (x, y))
    # tears: a few rows slide sideways
    for _ in range(9):
        y0 = rnd.randrange(32, H - 8); hgt = rnd.randrange(2, 6); sh = rnd.choice([-1, 1]) * rnd.randrange(4, 13)
        band = im.crop((0, y0, W, y0 + hgt))
        im.paste(band, (sh, y0)); im.paste(band, (sh - W if sh > 0 else sh + W, y0))
    # side walls and the bottom edge
    p = im.load()
    for y in range(32, H):
        for x in list(range(0, 4)) + list(range(W - 4, W)): p[x, y] = rgba('O')
    for y in range(H - 4, H):
        for x in range(W): p[x, y] = rgba('O')
    # the furniture, then the whole room darker and colder, with a strong dithered vignette
    over = Image.new('RGBA', (W, H), (0, 0, 0, 0)); lines = []
    placed = []
    for (r, ox, oy, (tx, ty), flip) in FURNITURE:
        rects, ov = occ[r]
        x, y, w, h, base = next(o for o in rects if o[0] == ox and o[1] == oy)
        piece = ov.crop((x, y, x + w, y + h))
        if flip: piece = piece.transpose(Image.FLIP_LEFT_RIGHT)
        im.alpha_composite(piece, (tx, ty)); placed.append((piece, tx, ty))
        lines.append('%d %d %d %d %d' % (tx, ty, w, h, ty + h))
    darker(im)
    vignette(im, 1.0, 'K', start=0.74)
    for (piece, tx, ty) in placed:                      # the depth layer is cut from the finished picture
        mask = piece.load()
        for j in range(piece.height):
            for i in range(piece.width):
                if mask[i, j][3] and 0 <= tx + i < W and 0 <= ty + j < H: over.putpixel((tx + i, ty + j), im.getpixel((tx + i, ty + j)))
    return im, over, lines


# ---------------------------------------------------------------------------------------------------- the pane and the picture
def piece(k):
    """Piece k of the pane in its own place on a 30x30 sheet, glass coloured like the fragment sprites, then at 3x."""
    cells = mp.pane_pieces()[k]
    c = mp.Canvas(30, 30)
    c.shape(cells, 'C', 'u', 'B')
    for i in range(10):                                          # a glint across the glass
        for (gx, gy) in ((6 + i, 20 - i), (7 + i, 20 - i)):
            if (gx, gy) in cells and c.get(gx, gy) == 'C': c.set(gx, gy, 's')
    return c.image().resize((90, 90), Image.NEAREST)


PHOTO = [  # 30x30 PLACEHOLDER: a faded photo of a grown-up holding a small child's hand, in front of the house
    'tttttttttttttttttttttttttttttt',
    'tuuuuuuuuuuuuuuuuuuuuuuuuuuuut',
    'tuuuuuuuuuuuuuuuuuuuuGGGuuuuut',
    'tuuuuuuuuuuuuuuuuuuuGGGGGuuuut',
    'tuuuuuu55555555uuuuuuGGGuuuuut',
    'tuuuuu5555555555uuuuuuuuuuuuut',
    'tuuuu555555555555uuuuuuuuuuuut',
    'tuuuu4ttt4tt4ttt4uuuuuuuuuuuut',
    'tuuuu4tAt4tt4tAt4uuuxxuuuuuuut',
    'tuuuu4ttt4tt4ttt4uuxsuxuuuuuut',
    'tuuuu44444OO44444uuxssxuuuuuut',
    'tuuuu4ttt4OO4ttt4uuuxxuuuuuuut',
    'tuuuu4ttt4OO4ttt4uuyyyyuuuuuut',
    'tuuuu44444OO44444uyyyyyyuuuuut',
    'tsssssssssssssssssyyyyyyysssst',
    'tssssssssssssssssyyyyyyyyyssst',
    'tsssssssssssssssssyyyyyysmmsst',
    'tssssssssssssssssssyyyyymsumst',
    'tssssssssssssssssssyyyyymuumst',
    'tssssssssssssssssssyyyyyyAAAst',
    'tsssssssssssssssssyyyyyyyAAAst',
    'tssssssssssssssssssmmsmmsAAAst',
    'tssssssssssssssssssmmsmmsmsmst',
    'tssssssssssssssssssmmsmmsmsmst',
    'tssssssssssssssssssmmsmmsmsmst',
    'tsssssssssssssssssOOOsOOOOOOst',
    'tsssssssssssssssssssssssssssst',
    'tsssssssssssssssssssssssssssst',
    'tsssssssssssssssssssssssssssst',
    'tttttttttttttttttttttttttttttt',
]


def picture():
    im = from_map(PHOTO, {k: rgba(k) for k in set(''.join(PHOTO))})
    cells = set().union(*mp.pane_pieces())                     # only where there is glass (the chipped corners stay empty)
    p = im.load()
    for y in range(30):
        for x in range(30):
            if (x, y) not in cells: p[x, y] = (0, 0, 0, 0)
    return im.resize((90, 90), Image.NEAREST)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    shadow_sheet().save(OUT / 'shadow.png')
    boss().save(OUT / 'boss.png')
    from_map(HAND, {'j': rgba('j'), 'k': rgba('k')}).save(OUT / 'hand.png')
    from_map(CRATE, {k: rgba(k) for k in 'O456G'}).save(OUT / 'crate.png')
    _, kover = occluders('kitchen')
    kover.crop((82, 86, 98, 118)).save(OUT / 'chair.png')
    lr = past('living_room.png')
    lr.crop((0, 48, 8, 80)).save(OUT / 'door_west.png')
    lr.crop((312, 48, 320, 80)).save(OUT / 'door_east.png')
    for name, fn in (('memory_room', memory_room), ('tangled', tangled)):
        im, over, lines = fn()
        im.save(OUT / (name + '.png')); over.save(OUT / (name + '_over.png'))
        open(OUT / (name + '_over.txt'), 'w').write('\n'.join(lines) + '\n')
    for k in range(4): piece(k).save(OUT / ('piece%d.png' % (k + 1)))
    picture().save(OUT / 'picture.png')
    print('wrote', ', '.join(sorted(p.name for p in OUT.glob('*.png'))))


if __name__ == '__main__':
    main()
