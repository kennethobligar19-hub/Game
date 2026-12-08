# Pixel Art Style Reference (read this first)

**The original art pack (a zip of five rooms; it is not kept in this folder) is the single style reference for everything we make.** Match it; reuse its sprites before drawing new ones. `tools.MakeLivedInArt <ref_dir>` takes the path of the unpacked pack.

## Zip contents (existing rooms)
| Room | Canvas (w x h) | Tiles | Doors |
|---|---|---|---|
| Living_Room (**hub**) | 320x192 | 20x12 | 2 west + 2 east (8x32), south exit, stairs-down trigger |
| Bathroom | 144x112 | 9x7 | 1 west (8x32 at 0,64) |
| Kitchen | 244x144 | - | 1 east (236,96) |
| Fathers_Office | 256x144 | - | 1 west (0,96) |
| MC_Bedroom | 192x158 | - | 1 east (184,96) |

Each room folder has `sprites/` (one PNG each), `sheet_*.png` + `atlas_*.json` (sprite sheets, 4 px gutter), `Room_Layouts/` (layout PNG + JSON, plus a tilegrid overlay), `tools/` (python generators), and notes.

## Style rules
- **Tile:** 16x16 px. Rooms are whole tiles. Sprites are multiples of 8 px (usually 16/32/48).
- **Palette:** one shared 32-colour palette, nothing outside it (`#140e0c #281f1f #2f2626 #3b2417 #5a3a26 #7d553a #8a6a3a #c9a15a #483d3c #5c4c4a #675550 #7b665f #867067 #917a70 #ac958b #c0a69a #d5b9aa #592f2f #4b2728 #6b3a37 #3f2022 #382d2d #3f3534 #524543 #715d56 #9c867c #2b3a3d #475a5c #6d8283 #4a5a3c #2f3a2b #6b7a4f`).
- **Alpha:** only 0 or 255 (no semi-transparency, no anti-aliasing). Nearest-neighbour scaling only.
- **Shading:** light from the top-left; 1 px dark outline; warm browns, desaturated, worn/ransacked mood.
- **View:** top-down 3/4. Back wall = top 2 tile rows, floor below, thin side walls (8 px) with poles.
- **Layer order:** WALL/FLOOR, FLOOR_DECAL, WALL_DECAL, OBJ_YSORT (by base y), FLOOR_PROP, OBJ_OVERLAY.
- **Reuse first:** props are shared across rooms (e.g. `frame_family`, `plant_small`, `cobweb_corner`, `floor_stain_a`, `chair_study`, `trunk_wood`, `bookshelf_office_a`).
- Every room ships a layout JSON with doorways, triggers, placements and collision rects; validate "0 pixels off-palette, 0 non 0/255 alpha" after generating.

## Scene rule
**Rooms are separate scenes. Only the current room is on screen.** Crossing a door is a scene change, never a combined map.

## Doors
- The zip already has door sprites: `Living_Room/sprites/door_side_left.png` (west wall) and `door_side_right.png` (east wall), 10x32, cropped to the 8 px wall slot. Do not redraw them.
- Rooms connect by door direction: leaving a room's **east** door arrives at the next room's **west** door (and vice versa).
- Hub: Living_Room has four doors: west 1 -> MC_Bedroom, west 2 -> Kitchen, east 1 -> Fathers_Office, east 2 -> Bathroom. The bathroom door swings **into the bathroom**.
- Links live in `docs/layout/hub_connections.json`; the Java links are in each room's `setup()`.
