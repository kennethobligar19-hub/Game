# Puzzles and inventory (the Past house; the Present is only the prologue, see STORY.md)

Gameplay mechanics ported from Tuktok-Merged. No Tuktok art is used: every puzzle spot sits on an object already drawn in the room art.

## Controls
Arrows/WASD move, **E / Space / Enter** use what you are next to (a small marker shows it), **1-5** or a click on a slot selects an item (again = put away), click the notebook for notes (wheel / arrow keys scroll long notes), **Esc** puts the selected item away, **B** back, **T** route target. Clicking the kitchen table with the right item selected also works.

## The rule: nothing is automatic
(The one exception is the bathroom mirror, which is a drag-and-drop screen, see below.) Select the item first, then press E on the thing it is for. E with nothing selected only does the thing's plain action (open, look, take). A wrong item never works and is never used up. All rules live in `src/game/puzzle/Interactions.java`.

## Where things are
| Room | Object | Does |
|---|---|---|
| Kitchen | dish drawer | take the glass |
| Kitchen | sink | fill the selected glass |
| Kitchen | table | pour the glass in: water puzzle (get 8 in the pitcher), take the key |
| Living Room | office door (east, top) | locked: select the key, press E, then walk in |
| Office | grey filing cabinet | crumpled paper with the safe code |
| Office | keypad cabinet (right) | safe; opens to the clue case |
| Office | wall picture | dots puzzle (match the clue case) |
| Bedroom | painting | clue: eight lines of ticks, one red X each |
| Bedroom | radio (floor) | lock in the stops in the painting's order |
| Bathroom | mirror (stand at the sink) | **start here.** The first E on the fogged mirror shows a shadow with red eyes and makes its three items (your hair tie, ID and shoes) appear around the house (they are not in the bathroom). After that, E opens the mirror and you **drag each item out of your bag** onto its part of the glass |
| MC Bedroom | bed (blanket) | the blue hair tie. Only there after the mirror has been used |
| Living Room | sofa | the ID. Only there after the mirror has been used |
| Kitchen | chair on the right of the table | the shoes. Only there after the mirror has been used |

Rewards: the water puzzle gives the office key. The **mirror, the radio and the dots puzzle (the vault) each give a memory fragment** (below).

## Memory fragments
Pieces of one pane of glass, 4 in all. The first 3 are earned by the three main puzzles other than the kitchen one; the 4th lies on the floor of the hidden room (after the shadow chase, `STORY.md`):
| Piece of glass | From | When |
|---|---|---|
| mirror | bathroom mirror | the hair tie, ID and shoes are all on the glass |
| radio | bedroom radio | all eight stops locked in |
| vault | vault behind the office picture | dots puzzle solved |
| hidden room | the floor of the hidden room | picked up (E) |

**The number is how many you have, not which puzzle it came from.** The first fragment you receive is "Memory fragment 1 of 4", the second "2 of 4", and so on, in the order you solve the puzzles (solve the radio first and the radio's piece is 1 of 4). Each puzzle keeps its own piece of the pane (its sprite), so the pieces still fit together later. The number is used everywhere: the animation's title, a row of 4 squares under it (one filled per fragment you have, counting the new one), the name in the bag, the note in the notebook, and the line when it lands ("Memory fragment 2 of 4 is in your bag. 2 more to find."). Code: `Fragments.nextNumber()` / `label` / `item` / `note` / `landed`, used by `Session.updateFragments` and `ui/FragmentFx`.
The animation (`ui/FragmentFx`): 1.5 s after the solve, a burst of light and the fragment appears in the middle of the play area (the screen dims with a checker pattern), it hangs for about 1.4 s with sparkles, "Memory fragment N of 4", where it is from, and the row of squares, then arcs to the next free slot in the bag over about 0.9 s with a pixel trail, and lands with a checker flash. It plays over any screen, even a puzzle that is still open. The fragment is added to the bag (and a note written) when it lands. If two are earned together they play one after the other.
When the 3rd fragment lands, the shadow chase starts (`STORY.md`). The fragments are used in the photo frame (below). To change which puzzle gives which piece, edit `Fragments.newlyEarned`; the timings are constants at the top of `FragmentFx`; the glass pieces are cut from one 30x30 pane in `tools/make_puzzle_art.py` (`pane_pieces`), and the 4th piece (`frag4`) fits with the other three.

## The photo frame (the hidden room)
A frame on the table with its glass missing (`puzzle/PicturePuzzle`, screen `ui/PictureView`). The four places of the glass are outlined with dots.
**Drag** a fragment from the bag onto the frame (as on the mirror), or select it (click, 1-5) and click a place. A piece only goes into **its own** place; anywhere else it stays in the bag ("It doesn't fit there."), and only glass is taken.
When all 4 are in, the photo behind the glass slowly comes through (2 s, a dither), and when the screen is closed a door appears in the room's east wall: the way to the boss.
Art: `res/endgame/piece1..4.png` (each piece already in its place, 90x90) and `picture.png` (the placeholder photo), from `tools/make_endgame_art.py`.

## The mirror chain (drag from the bag)
The mirror shows a **shadow of the MC with red eyes** (a flat dark silhouette of the MC's front sprite). Three things of the MC are missing from it, and each one reveals the **real MC sprite** (frame 0 of `res/player/mc.png`, shown at 3x) for one part of the glass:
| Part of the glass | Needs | Where it lies |
|---|---|---|
| Head (hair, face) | the **blue hair tie** (the tie on the MC's topknot) | MC Bedroom, on the bed |
| Body (shirt, strap, hands) | the **ID** (the one on the MC's chest) | Living Room, on the sofa |
| Legs (trousers, shoes) | the **shoes** | Kitchen, by the chair |
1. E on the bathroom mirror, nothing needed: the steam screen opens, a note is added, and the hair tie, ID and shoes appear around the house (`Interactions.mirrorSeen`). Before that, their spots do nothing and are not offered.
2. Each item lies in its own room (a small sprite with a faint glint). E with nothing selected picks it up; it then disappears from the room and is in the **bag**.
3. Back at the mirror press E once: the screen opens with **no boxes or tray**. Open the bag on the right and **drag** an item out of its slot onto the glass (press on the slot, move, let go over the glass). The item follows the mouse and its slot empties while you hold it; the part of the glass under the mouse is outlined with dots.
   - The right thing on the right part reveals the real sprite of that part for good, is used up, and adds a memory to the notes (`Interactions.placeOnMirror`). The red eyes are in the head, so they disappear when the hair tie goes on.
   - The wrong part, or letting go away from the glass, changes nothing: the thing goes back to its slot in the bag.
   - Without dragging: select the item in the bag (click, or keys 1-5), then click the glass, or move the cursor with the arrows and press E. Esc puts the selection away, a second Esc leaves.
   - A plain click on a bag slot still selects it, as everywhere else; only a drag (more than about 4 px with the button held) carries the item.
4. When all three parts are revealed the mirror shows the whole MC and the mirror's memory fragment is given (see above).
Move an item: change its `Hotspot.pickup(...)` line in `MCBedroom`, `LivingRoom` or `Kitchen` (area, sprite, sprite x/y). Which part each item belongs to is `MirrorPuzzle.ITEM`; where the three parts begin on the glass is `BAND_TOP` in `ui/MirrorView` (head = sprite rows 0-14, body 15-23, legs 24-31, at 3x).
How the bag hands items to a screen: a `View` can say `takesBagDrops()`; `InventoryPanel` then starts a drag, and `Session` gives the screen `bagHold(item, x, y)` every frame and `bagDrop(item, x, y)` when the button is let go.

## Puzzle backgrounds (what you see where the puzzle is)
Each puzzle screen has a backdrop that matches the room it is in, drawn by `ui/Backdrop.java` from the room art's own materials and palette, with the same dithered edge darkening as the rooms (no transparency). Each is drawn once and blitted at 1:1.
| Puzzle | Where | Backdrop |
|---|---|---|
| Water | Kitchen table | seen standing at the table facing the far wall: upper cabinets and white tiles, the far counter with base cabinets, the checker floor, then the wooden table top in front |
| Safe, clue case, dots puzzle | Father's Office | dark wood panelling, crown moulding and chair rail, bookshelves full of books on both sides, a framed picture, plank floor |
| Radio | Bedroom floor | seen from above and in front, since the radio stands on the floor: a strip of wallpaper far off, plank floor, and the diamond rug the radio sits on, with its shadow |
| Painting | Bedroom | the same wallpaper with the bedroom's night window (moon and cross bars) |
| Mirror | Bathroom | small wall tiles, the bathroom's window, a darker tile band and the sink cabinet below |
| Crumpled paper | Office desk | wooden desk top with a green leather blotter and a pen |
Each backdrop follows the way the player faces the thing: wall things (mirror, painting, safe, picture) are face-on to the wall, the kitchen table looks across the room, the radio looks down at the floor, the paper looks down at the desk.
To change one, edit its method in `Backdrop.java` (`kitchen`, `office`, `bedroom`, `radioFloor`, `bathroom`, `desk`).

## Art of the puzzle assets
Everything the puzzles draw now follows the room art: only the 32 palette colours, graded exactly like the Past rooms (`ui/Pal.java`), 1 px dark outline, light from the top-left, alpha only 0/255, and every sprite at 1:1 (1 art pixel = 1 game pixel, never stretched).
- `res/items/` : `i_*.png` 16x16 inventory icons (glass, glass of water, paper, hair tie, ID, shoes, key) and `w_*.png` small sprites that sit on furniture. Loaded by `ui/Icons.java`.
- `res/ui/` : the two mirror reflections, each 100x118 with the glass drawn in: `mirror_wrong.png` is the shadow of the MC with red eyes, `mirror_truth.png` is the MC's real sprite at 3x (both built from `res/player/mc.png`, so the tool needs it).
- The hair tie, ID and shoes (and the shadow's red eyes) are the one exception to the room palette: the three items are the MC's own things, so they use the colours of the MC sprite so they match what the mirror reveals. Alpha is still only 0/255 and everything is drawn at 1:1 (the reflection sprite is the only thing at 3x).
- All of it is generated by `tools/make_puzzle_art.py` (Pillow): `python tools/make_puzzle_art.py` (from the project folder). Edit the shapes there to change a sprite.
- The steam on the mirror is dithered with the room vignette's 4x4 pattern (no semi-transparent pixels). Puzzle screens use `Pal.c(0xRRGGBB)` (nearest palette colour), so any new colour stays inside the palette.
- Colour no longer carries meaning, because the graded palette is nearly grey: the dots puzzle uses light gold vs dark teal, and the painting's crossed-out tick is bold, not red.

## Notes book and water
- The notes button is its own sprite, a spiral notebook (`res/items/notebook.png`, gold cover `notebook_hi.png` on hover / while open), made in `tools/make_puzzle_art.py`. It is not the crumpled-paper icon.
- The notes card wraps every note to its width and clips to its text area; when the notes are longer than the card they scroll (mouse wheel, Up/Down or W/S, or click the scroll bar). Esc or the notebook closes it. While it is open it takes the keys, not the puzzle underneath.
- Water is dark blue-grey from the palette (`0x2b3a3d`), with a light surface line, so it stands out from the light glass. It is clipped to each vessel's inside, so its bottom and sides follow the curved vessels. The pot is now light pewter so the water shows in it too.

## Code
`Session` (play loop), `Hotspot` (a usable spot, added per room with `addHotspot`), `puzzle/` (logic, no drawing), `ui/` (inventory tab and puzzle screens). `Door.lockedWith(itemId, msg)` locks a door; set `LivingRoom.LOCK_OFFICE = false` to leave the office open.
Run `java -Djava.awt.headless=true -cp out game.PuzzleTest` to check every spot is reachable and the whole chain is solvable.
