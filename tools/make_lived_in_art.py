"""Past house art: the same rooms, but TIDY and LIVED IN, then colour-graded like a faded memory.
Usage (from the project folder, haunt/):
    python3 tools/make_lived_in_art.py <ref_dir> [present_res_dir]
  ref_dir          = folder holding the original art zip contents (Kitchen_assets, Fathers_Office_assets, ...)
  present_res_dir  = the Present room images (default res/present)
Steps: 1) erase ruin sprites (stains, cobwebs, broken/fallen things) by copying clean floor/wall over them
       2) swap ransacked furniture for its tidy sprite  3) redraw everything in layer order
       4) grade every palette colour (violet shadows, warm faded highlights) + dithered vignette.
Output: res/past/*.png (alpha only 0/255, only graded versions of the original 32 colours)."""
import sys, json, glob, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import occluders
from pathlib import Path
from PIL import Image

REF = Path(sys.argv[1]); PRES = Path(sys.argv[2] if len(sys.argv) > 2 else 'res/present')
ROOMS = {  # png, layout json, remove (names), swap {old: new}
 'living_room.png': ('Living_Room_320x192_files/Room_Layouts/Living_Room_layout_320x192.json',
    {'floor_stain_a','floor_stain_b','cobweb_corner','cup_broken','papers_floor_a','papers_floor_b','vase_broken',
     'frame_fallen','cushion_fallen','teacup_fallen','plate_broken'}, {}),
 'kitchen.png': ('Kitchen_assets/Room_Layouts/Kitchen_layout.json',
    {'floor_water_stain_01','floor_grime_01','pot_fallen','plate_broken','utensils_scatter','cup_broken','towel_kitchen','knife_block_gap'},
    {'cabinet_upper_broken': 'cabinet_upper_closed', 'counter_drawer_open': 'counter_mid'}),
 'fathers_office.png': ('Fathers_Office_assets/Room_Layouts/Fathers_Office_layout.json',
    {'floor_water_stain_01','floor_grime_01','chair_office_tipped','photos_scatter_a','photos_scatter_b','negatives_scatter',
     'folders_scatter','film_roll','canister_stack'},
    {'bookshelf_office_ransacked': 'bookshelf_office_a', 'desk_office_ransacked': 'desk_office', 'chair_office_turned': 'chair_office',
     'frame_landscape_broken': 'frame_landscape', 'filing_cabinet_drawer_open': 'filing_cabinet_2'}),
 'mc_bedroom.png': ('MC_Bedroom_assets/Room_Layouts/MC_Bedroom_layout.json',
    {'floor_water_stain_01','floor_grime_01','pillow_loose','blanket_fallen','box_cardboard_open','box_cardboard_small'},
    {'study_desk_ransacked': 'study_desk', 'chair_study_pushed': 'chair_study', 'wardrobe_open': 'wardrobe_closed',
     'bedside_table_open': 'bedside_table', 'plant_large_wilted': 'plant_large'}),
 'bathroom.png': ('Bathroom_144x112_assets/Room_Layouts/Bathroom_layout_144x112.json',
    {'water_puddle','floor_crack','floor_stain_a','cobweb_corner','towel_fallen'},
    {'mirror_bath_cracked': 'mirror_bath'}),
}
RANK = {'WALL': 0, 'FLOOR_DECAL': 1, 'WALL_DECAL': 2, 'OBJ_YSORT': 3, 'FLOOR_PROP': 4, 'OBJ_OVERLAY': 5}

# ---- sprite lookup: sprites/*.png first, then the sheet atlases
SPR = {}
for f in glob.glob(str(REF / '*' / '*' / 'sprites' / '*.png')):
    SPR.setdefault(os.path.basename(f)[:-4], f)
ATL = {}
for f in glob.glob(str(REF / '*' / '*' / 'atlas_*.json')):
    a = json.load(open(f)); sheet = os.path.join(os.path.dirname(f), a['sheet'])
    for n, s in a['sprites'].items(): ATL.setdefault(n, (sheet, s))
CUR = [None]   # folder of the room being built, so same-named sprites come from the right room
def sprite(name):
    if CUR[0]:
        hit = glob.glob(str(REF / CUR[0] / '*' / 'sprites' / (name + '.png')))
        if hit: return Image.open(hit[0]).convert('RGBA')
    if name in SPR: return Image.open(SPR[name]).convert('RGBA')
    if name in ATL:
        sheet, s = ATL[name]; fw = s.get('frame_w', s['w'])
        return Image.open(sheet).convert('RGBA').crop((s['x'], s['y'], s['x'] + fw, s['y'] + s.get('frame_h', s['h'])))
    return None

def inpaint(img, rect, mask, forbidden, W, H):
    x, y, w, h = rect; px = img.load(); wall = y + h <= 34
    best = None
    for dy in ([0] if wall else range(-96, 97, 16)):
        for dx in range(-96, 97, 16):
            if dx == 0 and dy == 0: continue
            sx, sy = x + dx, y + dy
            if sx < 8 or sy < (0 if wall else 36) or sx + w > W - 8 or sy + h > (H - 6): continue
            if wall and sy + h > 30: continue
            if any(sx < fx + fw and fx < sx + w and sy < fy + fh and fy < sy + h for fx, fy, fw, fh in forbidden): continue
            score = 0
            for ring in range(-1, w + 1):
                for (ry, rx) in ((-1, ring), (h, ring)):
                    tx, ty = x + rx, y + ry
                    if 0 <= tx < W and 0 <= ty < H:
                        a = px[tx, ty]; b = px[tx + dx, ty + dy]; score += sum(abs(a[i] - b[i]) for i in range(3))
            for ring in range(0, h):
                for rx in (-1, w):
                    tx, ty = x + rx, y + ring
                    if 0 <= tx < W and 0 <= ty < H:
                        a = px[tx, ty]; b = px[tx + dx, ty + dy]; score += sum(abs(a[i] - b[i]) for i in range(3))
            if best is None or score < best[0]: best = (score, dx, dy)
    if best is None: return
    _, dx, dy = best; m = mask.load(); src = img.copy().load()
    for j in range(h):
        for i in range(w):
            if m[i, j][3] > 0 and 0 <= x + i < W and 0 <= y + j < H:
                px[x + i, y + j] = src[x + i + dx, y + j + dy]

def relay_bath_floor(img):
    """The bathroom floor has stains/cracks baked in: lay the clean checker (light/dark tiles) over it.
    Parity (which tile is light) is found by majority vote over the existing tiles."""
    tiles = [sprite('floor_tile_light'), sprite('floor_tile_dark')]; px = img.load()
    votes = [0, 0]
    for row in range(2, 7):
        for col in range(1, 8):
            d = [sum(abs(px[col*16+i, row*16+j][k] - t.getpixel((i, j))[k]) for i in range(16) for j in range(16) for k in range(3)) for t in tiles]
            light = d[0] < d[1]; votes[(col + row + (0 if light else 1)) % 2] += 1
    p = 0 if votes[0] >= votes[1] else 1
    for row in range(2, 7):
        for col in range(1, 8):
            img.paste(tiles[(col + row + p) % 2], (col * 16, row * 16))

def tidy_room(png, layout, remove, swap):
    img = Image.open(PRES / png).convert('RGBA'); W, H = img.size
    CUR[0] = layout.split('/')[0]
    if png == 'bathroom.png': relay_bath_floor(img)
    plc = json.load(open(REF / layout))['placements']
    items = []
    for q in plc:
        n = q['sprite'].split(' ')[0]
        if q['layer'] == 'WALL/FLOOR' or n.startswith('door') or '(trigger' in q['sprite'] or 'doorway' in n: continue
        s = sprite(n)
        if s is None and n == 'plant_large_wilted': s = Image.new('RGBA', (16, 32), (255, 255, 255, 255))
        if s is None: continue
        if q.get('flip_x'): s = s.transpose(Image.FLIP_LEFT_RIGHT)
        items.append(dict(n=n, layer=q['layer'], x=q['x'], y=q['y'], img=s))
    boxes = [(i['x'], i['y'], i['img'].width, i['img'].height) for i in items]
    # 1) erase
    for it in items:
        if it['n'] in remove or it['n'] in swap:
            others = [b for b, o in zip(boxes, items) if o is not it]
            inpaint(img, (it['x'], it['y'], it['img'].width, it['img'].height), it['img'], others, W, H)
    if png == 'bathroom.png': relay_bath_floor(img)
    # 2) swap
    kept = []
    for it in items:
        if it['n'] in remove: continue
        if it['n'] in swap:
            s = sprite(swap[it['n']]); assert s.size == it['img'].size, (it['n'], s.size, it['img'].size)
            it = dict(it, n=swap[it['n']], img=s)
        kept.append(it)
    # 3) redraw in layer order
    kept.sort(key=lambda i: (RANK.get(i['layer'], 3), i['y'] + i['img'].height if i['layer'] == 'OBJ_YSORT' else 0))
    for it in kept: img.alpha_composite(it['img'], (it['x'], it['y']))
    return img, kept

# ---- colour grade: every palette colour is graded once, so the result stays a closed palette
SH, HL = (30, 22, 52), (236, 208, 160)
def grade(c, k=1.0):
    r, g, b = c[:3]; L = (0.3 * r + 0.59 * g + 0.11 * b) / 255; t = L ** 0.85
    base = [SH[i] + (HL[i] - SH[i]) * t for i in range(3)]
    gray = L * 255; des = [gray + (v - gray) * 0.65 for v in (r, g, b)]
    out = [0.5 * base[i] + 0.5 * des[i] for i in range(3)]
    out[0] -= 6 * (1 - t); out[2] += 12 * (1 - t)
    return tuple(max(0, min(255, int(round(v * k)))) for v in out)
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
def finish(img):
    W, H = img.size; px = img.load(); out = Image.new('RGBA', (W, H)); o = out.load(); cache = {}
    for y in range(H):
        for x in range(W):
            c = px[x, y]
            if c[3] < 128: o[x, y] = (0, 0, 0, 0); continue
            dx, dy = (x - W / 2) / (W / 2), (y - H / 2) / (H / 2)
            v = max(0.0, (dx * dx + dy * dy) - 0.45) * 0.75            # 0 centre .. ~0.55 corners
            dark = v * 16 > BAYER[y % 4][x % 4]
            key = (c[:3], dark)
            if key not in cache: cache[key] = grade(c, 0.62 if dark else 1.0) + (255,)
            o[x, y] = cache[key]
    return out

if __name__ == '__main__':
    Path('res/past').mkdir(parents=True, exist_ok=True)
    for png, (lay, rem, swp) in ROOMS.items():
        im, kept = tidy_room(png, lay, rem, swp); fin = finish(im); fin.save(Path('res/past') / png)
        occluders.write(fin, kept, 'res/past', png[:-4]); print('built', png)
