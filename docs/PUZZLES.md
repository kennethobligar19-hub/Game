# Puzzles and inventory (the Past house; the Present is only the prologue, see STORY.md)

Gameplay mechanics ported from Tuktok-Merged. No Tuktok art is used: every puzzle spot sits on an object already drawn in the room art.

## Controls
Arrows/WASD move, **E / Space / Enter** use what you are next to (a small marker shows it), **1-5** or a click on a slot selects an item (again = put away), click the notebook or press **Q** (or **N**) for notes (wheel / arrow keys scroll long notes), **Esc** puts the selected item away, **B** back, **T** route target. Clicking the kitchen table with the right item selected also works.

## The rule: nothing is automatic
(The one exception is the bathroom mirror, which is a drag-and-drop screen, see below.) Select the item first (its slot turns a little darker and "In use" shows beside it), then press E on the thing it is for. E with nothing selected only does the thing's plain action (open, look, take). A wrong item never works and is never used up. All rules live in `src/game/puzzle/Interactions.java`.

## Where things are
| Room | Object | Does |
|---|---|---|
| Kitchen | dish drawer | take the glass |
| Kitchen | sink | fill the selected glass |
| Kitchen | table | **covered by a shadow** until the bathroom's memory fragment is used on it; then pour the glass in: water puzzle (get 8 in the pitcher), take the key |
| Living Room | office door (east, top) | locked: select the key, press E, then walk in |
| Living Room | bathroom door (east, bottom) and kitchen door (west, bottom) | **covered by a shadow**: select the bedroom's memory fragment, press E (see "The shadows") |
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

**The number is how many you have, not which puzzle it came from.** The first fragment you receive is "Memory fragment 1 of 4", the second "2 of 4", and so on, in the order you solve the puzzles. The shadows (below) now fix that order: radio, then mirror, then vault, so in practice they come as 1, 2 and 3. Each puzzle keeps its own piece of the pane (its sprite), so the pieces still fit together later. The number is used everywhere: the animation's title, a row of 4 squares under it (one filled per fragment you have, counting the new one), the name in the bag, and the line when it lands ("Memory fragment 2 of 4 is in your bag. 2 more to find."). Code: `Fragments.nextNumber()` / `label` / `item` / `landed`, used by `engine/Session.updateFragments` and `ui/FragmentFx`.
The animation (`ui/FragmentFx`): 1.5 s after the solve, a burst of light and the fragment appears in the middle of the play area (the screen dims with a checker pattern), it hangs for about 1.4 s with sparkles, "Memory fragment N of 4", where it is from, and the row of squares, then arcs to the next free slot in the bag over about 0.9 s with a pixel trail, and lands with a checker flash. It plays over any screen, even a puzzle that is still open. The fragment is added to the bag (and a note written) when it lands. If two are earned together they play one after the other. **The MC stands still from the solve until the fragment has landed and its flash is over** (no walking, doors or E; the bag and the notebook still work): `Session.fragmentOnTheWay()` / `freezePlayer()`.
When the 3rd fragment lands, the shadow chase starts (`STORY.md`). The fragments are used in the photo frame (below). To change which puzzle gives which piece, edit `Fragments.newlyEarned`; the timings are constants at the top of `FragmentFx`; the glass pieces are cut from one 30x30 pane in `src/tools/MakePuzzleArt.java` (`panePieces`), and the 4th piece (`frag4`) fits with the other three.

## The shadows (the Past house only)
The Present has none: its doors are all just walls. In the Past, three things that used to be open are **smothered by a shadow**: a dark mass with red eyes (`ui/ShadowVeil`) that is a wall until it is driven off. Each is lifted the same way: **select the right memory fragment in the bag (it shows "In use"), then press E on it.**
| Covered | Where | Lifted by the fragment from | Code |
|---|---|---|---|
| Bathroom door | Living Room, east, bottom | the **bedroom** (the radio) | `world/ShadowDoor` |
| Kitchen door | Living Room, west, bottom | the **bedroom** (the radio), the same piece | `world/ShadowDoor` |
| Kitchen puzzle (the table and its vessels) | Kitchen | the **bathroom** (the mirror) | `puzzle/Interactions` (`TABLE_KEY`) |
| Office door | Living Room, east, top | not a shadow: the office key, as before | `world/Door` |
The bedroom door is never covered, so the chain starts there: **bedroom** (radio -> fragment) -> opens the **bathroom** and the **kitchen** -> **bathroom** (mirror -> fragment) -> lifts the shadow from the **kitchen table** -> water puzzle -> key -> **office** (vault -> fragment).
- E with nothing selected says which room's piece the shadow fears (door: "from the bedroom"; table: "from the bathroom"). Another item, or the wrong fragment, does nothing ("The shadow doesn't flinch.") and is never used up. While the table is covered, the glass of water cannot be poured.
- The right fragment **is not used up** (the photo frame in the hidden room needs all four). The shadow breaks up pixel by pixel over about 1.6 s and is gone for good.
- The prompt reads "Shadowed door" / "Shadowed kitchen table" (a key door still reads "Locked door").
- Nothing deadlocks: the mirror needs the hair tie (bedroom), the ID (living room) and the shoes (kitchen), and the kitchen opens with the radio's piece, before the mirror is solved. `test/PuzzleTest` section 2a' checks it.
- Code: `rooms/LivingRoom.setup()` makes the two `ShadowDoor`s; `puzzle/Interactions.door()` and `Interactions.use("vessels")` apply the rules; `world/Room.draw` draws every door (a covered one paints its shadow); `engine/Session.drawWorldOverlay` draws the table's shadow over its props (`ShadowVeil.over`). The F9-F11 test shortcuts unlock the doors.

## The photo frame (the hidden room)
A frame on the table with its glass missing (`puzzle/PicturePuzzle`, screen `ui/PictureView`). The four places of the glass are outlined with dots.
**Drag** a fragment from the bag onto the frame (as on the mirror), or select it (click, 1-5) and click a place. A piece only goes into **its own** place; anywhere else it stays in the bag ("It doesn't fit there."), and only glass is taken.
When all 4 are in, the photo behind the glass slowly comes through (2 s, a dither), and when the screen is closed a door appears in the room's east wall: the way to the boss.
Art: `res/endgame/piece1..4.png` (each piece already in its place, 90x90) and `picture.png` (the placeholder photo), from `src/tools/MakeEndgameArt.java`.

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
Move an item: change its `world/Hotspot.pickup(...)` line in `rooms/MCBedroom`, `rooms/LivingRoom` or `rooms/Kitchen`. Keep all three out of the office, which is locked until after the mirror (see "The shadows"); `test/PuzzleTest` section 2a' checks it (area, sprite, sprite x/y). Which part each item belongs to is `MirrorPuzzle.ITEM`; where the three parts begin on the glass is `BAND_TOP` in `ui/MirrorView` (head = sprite rows 0-14, body 15-23, legs 24-31, at 3x).
How the bag hands items to a screen: a `View` can say `takesBagDrops()`; `InventoryPanel` then starts a drag, and `engine/Session` gives the screen `bagHold(item, x, y)` every frame and `bagDrop(item, x, y)` when the button is let go.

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
- All of it is generated by `src/tools/MakePuzzleArt.java` (Java): `java -cp out tools.MakePuzzleArt` (from the project folder, after `javac -d out src/tools/*.java`). Edit the shapes there to change a sprite.
- The steam on the mirror is dithered with the room vignette's 4x4 pattern (no semi-transparent pixels). Puzzle screens use `Pal.c(0xRRGGBB)` (nearest palette colour), so any new colour stays inside the palette.
- Colour no longer carries meaning, because the graded palette is nearly grey: the dots puzzle uses light gold vs dark teal, and the painting's crossed-out tick is bold, not red.

## Notebook and objectives
- The notes button is its own sprite, a spiral notebook (`res/items/notebook.png`, gold cover `notebook_hi.png` on hover / while open), made in `src/tools/MakePuzzleArt.java`. It is not the crumpled-paper icon.
- The notes card wraps every note to its width and clips to its text area; when the text is longer than the card it scrolls (mouse wheel, Up/Down or W/S, or click the scroll bar). Esc, Q, N or the notebook closes it. The text has no drop shadow (`ui/Fx.plain`). While it is open it takes the keys, not the puzzle underneath.
- **The banner:** the **first time** he comes into a room, a **"NEW OBJECTIVE" banner** slides in from the left edge of the play area (`ui/ObjectiveBanner`): a dark box with a gold edge and diamond, the room's name, a gold rule, the short question under it, and a thin gold bar that runs down for about 7 s (counted only while it can be seen), then it slides back out. Only after that does the objective appear in the notebook. It is never announced twice for a room, and not during the chase. Timings and size are the banner's constants; `engine/Session.announceRoom()` and `drawObjective()` show it.
- **Steps that move on:** each room's objective is a list of steps (`Objectives.Step`), each finished by one `Objectives.Fact`. `engine/Session.facts()` works out every frame which facts are true from the puzzles themselves, and `Objectives.learn()` keeps them: facts only add up, so pouring the glass out never takes back "you found the glass". The room's **current step** is the first one not done (steps can be done out of order). The steps (STORY: placeholder words):

  | Room | Steps (done when) |
  |---|---|
  | Living Room | "Shadow clings to two doors. Look around the house." (both shadowed doors free); "One door is still locked." (the office door open) |
  | Kitchen | "Something dark has settled over the table." (table free); "What here could carry water?" (glass); "Fill it." (water in it or poured); "The pitcher on the table needs water." (water puzzle); "Take what the pitcher gave." (key taken) |
  | Bathroom | "Something is wrong with the mirror." (looked); "Find what the mirror showed you, around the house." (the hair tie, ID and shoes found); "Give the mirror back what it showed." (mirror solved) |
  | MC's Bedroom | "Find out what the radio is for." (radio solved) |
  | Father's Office | "Something in this room is locked." (safe open); "Is anything on the walls worth a closer look?" (dots puzzle) |
  | Hidden Room | "The photo frame is missing something." (the photo whole) |

- **The goal line** (`ui/GoalLine`, a narrow quest tracker on the **side** of the view, never across the top: the left side in the Past, a column about 130 px wide; in the smaller rooms it sits over the wall band and the black border, and in the living room, where it reaches the top of the floor, it fades almost away while it would cover him): the **title** on a dark band that starts at the screen edge and fades out in a dither, with a thin gold bar at the edge: **"Memory fragments 1/4"**; under it a hollow gold diamond and the **objective** in gold, smaller: the room's current step ("Kitchen: Fill it."), or, once the room is done, **the clue found there** ("Clue: ..."; "all done here" if it has none). The title wraps to two lines at most and the objective to four (a longer one ends in "..."). Once it settles it stays at 90 % so it is always easy to read. It is bright for a few seconds after anything changes, then settles. It waits while the "NEW OBJECTIVE" banner is up, and hides behind a puzzle screen or the notebook. In the chase and the boss fight it moves to the right side (their hearts are top left) and shows only their own goal as the title (`Chase.goal()`, `BossFight.goal()`); the bag's tags and item names are hidden there.
- **Clues** (`puzzle/Item.clue`, given by `engine/Session.updateClues`): the first time an item with a clue comes into the bag, a short riddle about where to go next shows in gold ("Clue: Where we sat together, two doors are choked with shadow..."), for 6 s. It **waits** until the line on screen has been read (a FIFO queue), so "Memory fragment 1 of 4 is in your bag." is never wiped out. The room it was found in keeps it (`Objectives.clue`): the notebook page shows it under **CLUE**, and the goal line shows it once the room is done. **A clue counts only until what it points to is done** (`Session.CLUE_ENDS`: the glass until it is full, the key until the office is open, a fragment until its shadow is gone, ...); after that the goal line says "all done here" and the notebook crosses it out, and a clue already out of date when its item arrives is never shown. Each clue is given once, and the same words only once (the hair tie, ID and shoes share one). The vault's fragment has none (the chase starts as it lands), and the test shortcuts skip them.

  | Item | Clue points to |
  |---|---|
  | empty glass / glass of water | the sink / the pitcher on the table |
  | crumpled paper | the locked safe in the office |
  | hair tie, ID, shoes | back to the mirror |
  | office key | the locked office door (living room, east wall) |
  | radio's fragment | the two shadowed doors in the living room |
  | mirror's fragment | the shadow over the kitchen table |
  | 4th fragment | the photo frame without glass |
- **Item descriptions** (`puzzle/Item.desc`): only the mouse over a bag slot shows a card beside the slot: the name, then what it is and what it is for. **Each fragment's says which shadow fears it** (the radio's: the living room's two lower doors; the mirror's: the kitchen table), since they are all named "Memory fragment N of 4". The card is drawn by `ui/InventoryPanel.drawInfo`; it replaces the name at the top right while it shows.
- **A hint when stuck:** after `Session.STUCK_AFTER` (90 s) of free play with no progress (no new fact and no fragment), the second line shows one of the room's hints in gold, pulsing, with "(Q: notebook)", for `HINT_SHOW` (10 s). The hints take turns (the current step's own first, then the room's questions), and any progress ends a hint at once. It never gives an answer, only the notebook's hints.
- **The page:** the room's name, and at the right how many steps are done ("2/5"), or a ticked **COMPLETE** once all are. Then the steps already done (a bold tick, crossed out), then the current step in a highlighted box with a diamond (a tick and "All done here." once the room is done; later steps are never shown), then **CLUE** (the clue found in the room, if any) and, while the room is not done, **HINTS** with one marked line per hint (the current step's own first). A room that is done has a tick on its bookmark. What the notebook shows depends on the phase (`story/Objectives.Phase`):
  - **Present** (the prologue): no bookmarks, just the current objective of the living room. It is gone once he wakes up in the Past.
  - **Past** (the puzzle house): **one bookmark per room** (Living, Kitch., Bath, Bed, Office). A room's bookmark appears when its banner has popped up; the book opens on the room he is in; **Left / Right** (or A / D, or **Tab**) or a click on a bookmark turns to another; **Up / Down** (or W / S, or the wheel) scroll.
  - **Endgame** (from the moment the chase begins): the room bookmarks are removed. Only the current objective is shown (the hidden room, then the tangled house; each new one replaces the last).
- **The words:** a mix of short statements and questions ("Find out what the radio is for.", "Is the answer in this room?"). They only point, they never say what to do, and they never name a puzzle, item, clue or reward the player has not found yet. They are in `story/Objectives.java` (`TABLE`); `ui/InventoryPanel` draws the notebook (`InventoryPanel.renderNotes`).
- **The tags:** when a new objective goes into the notebook, **"Notes updated"** shows beside the book until it is opened (`ui/NotesTag`). The selected bag slot is a little darker and **"In use"** shows beside it (`ui/InUseTag`; both are `ui/Tag`s drawn by `ui/InventoryPanel`).

## Water
Water is dark blue-grey from the palette (`0x2b3a3d`), with a light surface line, so it stands out from the light glass. It is clipped to each vessel's inside, so its bottom and sides follow the curved vessels. The pot is light pewter so the water shows in it too.

## Code
`engine/Session` (play loop), `world/Hotspot` (a usable spot, added per room with `addHotspot`), `puzzle/` (logic, no drawing), `ui/` (inventory tab and puzzle screens). `world/Door.lockedWith(itemId, msg)` locks a door; set `rooms/LivingRoom.LOCK_OFFICE = false` to leave the office open.
Run `java -Djava.awt.headless=true -cp out game.test.PuzzleTest` to check every spot is reachable and the whole chain is solvable.
