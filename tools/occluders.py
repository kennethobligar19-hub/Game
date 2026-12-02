"""Depth sorting helper. For each room we cut every standing object (OBJ_YSORT / OBJ_OVERLAY sprites) out of the FINISHED room
picture into <room>_over.png, and list them in <room>_over.txt as lines 'x y w h baseY'.
In game, an object is drawn again OVER the player whenever the player's feet are above (behind) the object's base line."""
from PIL import Image

def write(final_img, items, res_dir, stem):
    """final_img: the finished room picture. items: dicts with n, layer, x, y, img (RGBA sprite)."""
    W, H = final_img.size; src = final_img.load()
    over = Image.new('RGBA', (W, H), (0, 0, 0, 0)); o = over.load(); lines = []
    for it in items:
        if it['layer'] not in ('OBJ_YSORT', 'OBJ_OVERLAY'): continue
        s = it['img']; m = s.load(); x0, y0 = it['x'], it['y']; hit = False
        for j in range(s.height):
            for i in range(s.width):
                X, Y = x0 + i, y0 + j
                if m[i, j][3] > 0 and 0 <= X < W and 0 <= Y < H:
                    o[X, Y] = src[X, Y]; hit = True
        if hit:
            base = 9999 if it['layer'] == 'OBJ_OVERLAY' else y0 + s.height
            lines.append(f"{x0} {y0} {s.width} {s.height} {base}")
    over.save(f"{res_dir}/{stem}_over.png")
    open(f"{res_dir}/{stem}_over.txt", 'w').write("\n".join(lines) + "\n")
