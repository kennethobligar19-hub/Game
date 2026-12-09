# The game: story and puzzles, step by step

Part 0 is the start (the title menu, the siren scene, the controls). Part 1 is the prologue (the Present, then the collapse into the Past). Part 2 is the puzzle house (the Past's puzzles, the bag, the shadows, the notebook and objectives). Part 3 is the endgame: the shadow chase, that night, the emptied living room, the boss, the script and its hooks, and the way home.

# Part 0. The start: the title menu, the siren scene, the controls
Code: `engine/GameFlow.java` (the order: menu -> siren scene -> the game), `ui/TitleScreen.java`, `story/scenes/SirenIntro.java`, `story/ControlsCard.java`, `story/Tutorial.java` (the Run card), `engine/SaveGame.java` (save points and Continue).

1. **The title menu** (`ui/TitleScreen`), laid out like the first slide of the team's proposal, its key art redrawn in the game's pixel style (`res/images/title/`, made by `tools/MakeTitleArt`):
   - with a save point (`save.txt`, written by the game itself at each story milestone: each step in the Past, each chase round, the emptied living room, each boss phase, waking in the Present) the choices are **CONTINUE**, **NEW GAME**, **QUIT**; Continue skips the siren scene and rebuilds the game at the save point, its first line "Continued from the last save point."; without one they are **PLAY**, **QUIT**;
   - the picture: a close-up of a dark plank door with "TUKTOK" gouged into it, the O a brass peephole with an eye looking out, red drips running down from the letters (the deck's pink, as the palette's muted reds), three claw marks at the top right;
   - over its left side, a dark title panel: TUKTOK, "(Knock Knock)", a short red rule, FRAGMENTS OF THE FORGOTTEN, the tagline, and the choices;
   - a dark band at the bottom with the keys (W/S choose, E select). No names or credits are shown.
   - **Play** or **Quit** (W/S or the arrows, E / Space / Enter or a click; the mouse over a choice selects it). Every 10 s three deep knocks sound and the picture shakes; the eye in the peephole blinks now and then. The music is `music/hidden_room`.
2. **The siren scene** (`story/scenes/SirenIntro`), after Play: the dark, with only the siren's LIGHT flashing red and blue over it (the siren itself is never shown), the `siren` loop, and the MC's lines `INTRO_1` -> `_2` -> `_3` in the middle of the screen with no box, outlined in dark so they read over the light (`DialogueBox.middle()`). E or a click finishes a line / goes on; **Esc** skips the whole scene. It fades to black and the game starts in the Present with "Home. After all these years, I came back." (`PRO_OPEN`).
3. **The controls** (`story/ControlsCard`): there is no tutorial in the Present. Right after the opening scene (the siren scene and the opening line "Home. After all these years..."), one overlay covers the play area and lists every control (W A S D / arrows walk; E, Space or a click look, use, open; 1-5 or a click hold an item; Esc put it away; Q the notebook; Tab its pages; Shift run). The game waits behind it, and **only ENTER closes it** (not E, Esc or a click); the press that closes it does nothing else. It shows once per new game: Continue, and the F9-F12 test jumps, skip it.
   **Run in the chase:** its small card (**Shift**: run, `story/Tutorial`) still pops up once, the first time the chase lets you run.

# Part 1. The prologue: from the Present to the Past

The game starts in the **Present** house and, through the MC's collapse, moves into the **Past** (the memory of the same house, where the puzzles are).
Code: `src/game/story/scenes/Prologue.java` (the whole scene, its timings and its words), `story/Keepsake.java` (one childhood thing), `rooms/PresentLivingRoom.java` (the room).

## What happens
1. **The MC comes in at the front door.** The MC appears just inside it (`Prologue.START_X/Y`), facing into the room. "Home. After all these years, I came back."
2. **Only the living room.** Every door is locked: the four doorways are walls with a "Locked door" spot, and the front door "shut behind me". The Present has no other rooms.
3. **Three things that remind the MC of their father's death lie around the room** (placeholder words, with a faint glint until looked at). The same three come back in the boss fight, in this order:
   | Thing | Where | Sprite |
   |---|---|---|
   | Papa's photo (black ribbon) | floor, top left, near the bookshelf | `res/images/story/m_photo.png` |
   | Papa's slippers | floor, right of the sofa, "by the door" | `res/images/story/m_slippers.png` |
   | Newspaper clipping ("killed in a supposed encounter") | on the rug, left of the sofa | `res/images/story/m_clipping.png` |
   E on one: the MC says a line, a note goes in the notebook, and the screen **slowly** darkens a little more (about 22 % per thing). They can be found in any order.
4. **After the third one**, the controls are taken away:
   - The MC stops and holds their head ("Ngh... my head..."). The walk changes to `res/images/story/mc_headache.png` (one hand on the head, eyes shut).
   - The MC walks, slowly, to **the old clock** (`Prologue.FALL_X/Y`), around the furniture (a BFS path: `world/Room.findPath`).
   - The MC **collapses** (`res/images/story/mc_fall.png`, row 0: hand on head, both hands and the knees go, kneeling, slumped, on the floor).
   - **blackout**: the screen fades to full black. In the black, **Papa's voice whispers** (`PRO_WHISPER_1` -> `_3`: "Anak...", "Remember.", "Remember the night of the knock... and what you saw."): faint, flickering words in the middle of the screen, typed slowly with no tick and a breath (`remnant_fade`) as it starts. E or a click goes through it. Then it stays black a moment.
5. **The Past.** While the screen is black the game switches to the Past house. Same room, same spot. The screen **slowly lights up** (3 s) with the MC lying there, "...Where am I? It's home... but the way it used to be."
6. **The MC stands up** (`mc_fall.png`, row 1: lying, eyes open, slumped, kneeling with a hand on the head, rising, standing), and the player has the controls again. From here on it is the puzzle game (Part 2).

## Changing it
- **The three things** (name, sprite, place, the note): `Prologue.THINGS`; what the MC says on looking at each is `KEEP_*` in `res/script/script.txt`. The room adds a spot for each one, and a small solid at the foot of the standing ones.
- **The lines** (the opening, between things, the locked doors, the headache, waking): `PRO_*` in `res/script/script.txt` (see "The script and the dialogue box" below).
- **Timings and darkness**: the constants at the top of `Prologue` (`DARK_PER_THING`, `DARKEN_SPEED`, `HOLD_HEAD`, `FALL_FRAME`, `BLACKOUT_HOLD`, `WAKE_FADE`, `STAND_FRAME`, ...).
- **Where the MC collapses**: `Prologue.FALL_X/Y` (must be free floor in both living rooms; `test/PuzzleTest` checks it).
- **The sprites**: `java -cp out tools.MakeStoryArt` builds all of `res/images/story/` from `res/images/player/mc.png`. The MC poses are the MC's own frames with pixels changed (`HAND_FRONT`, `HAND_LEFT`, `KNEEL_LEGS`, ...), so they keep the MC's colours. The three things are small character maps in the room palette (`PHOTO`, `SLIPPERS`, `CLIPPING`). To use your own art instead, replace the PNGs (same sizes: the walk sheet 64x128, the fall sheet 32x32 frames).

## Drawing
- The Present is drawn plain; the dream effect (`ui/fx/NightmareFx`) only starts in the Past.
- The darkness is a black layer over the play area (not the bag), drawn by `engine/GamePanel` from `engine/Session.darkness()`.
- The childhood things are depth sorted with the player (a standing toy hides the MC's feet when the MC is behind it; the flat drawing is always under the MC).
- The room line at the top is hidden while the scene plays.

`test/PuzzleTest` section 5 plays the whole prologue without a window and checks it (every thing reachable, a way to the clock from each, darkness grows, the switch happens once while black, the MC stands up where the MC fell).

## The parents in the Past (remnants)
Every room of the Past has the faint memory of the parents, drawn slightly transparent and perfectly steady (`entity/Remnant.ALPHA`, 0.55; no flicker, no animation). They are not solid and have no E. They are only seen (no lines yet); the place for story is a `// STORY:` hook on a hotspot if you want the MC to react to one. The Present has none.

**They vanish**: when the MC walks up to one (within `Remnant.NOTICE`, 28 px) that parent fades out slowly (`Remnant.FADE_SECONDS`, 4 s) and never comes back; when the 3rd memory fragment lands, every parent still left in the house fades away too (`Session` calls `World.dismissRemnants()`), so the chase, the emptied living room and the boss have none.

| Room | Who | What |
|---|---|---|
| MC Bedroom | both | asleep in the bed, heads on the pillow, eyes closed |
| Kitchen | mother | at the stove, her back to us, standing still |
| Kitchen | father | sitting on the chair behind the table (the table hides his lap) |
| Living Room | both | side by side on the sofa, facing the TV (heads and shoulders above the sofa back) |
| Bathroom | mother | in the bathtub, head and shoulders above the water |
| Father's Office | father | at his desk, in the chair, his back to us |

Code: each room's `setup()` calls `addRemnant(new Remnant(sprite, x, y, sortBase))`; `engine/GamePanel` calls `room.drawRemnants(g, feetY, false)` right after `room.draw(g)` (parents behind the MC) and `room.drawRemnants(g, feetY, true)` after `room.drawFront(...)` (parents in front of the MC: so the bed or the chair, redrawn over the MC, never covers a parent who lies or sits on it). `sortBase` is the depth line: standing furniture whose base is below it is drawn over the remnant (the table over the father's lap), so pick it above the furniture's base to sit in front of it and below to sit behind it. Art: `res/images/npc/father_walk.png` and `mother_walk.png` are the walk sheets as given; `java -cp out tools.MakeRemnantArt` cuts the poses from them (the sleeping and bath poses get closed eyes).

# Part 2. The Past: puzzles and inventory (the Present is only the prologue, Part 1)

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
Pieces of one pane of glass, 4 in all. The first 3 are earned by the three main puzzles other than the kitchen one; the 4th lies by the front door of the emptied living room (after the shadow chase and that night, Part 3):
| Piece of glass | From | When |
|---|---|---|
| mirror | bathroom mirror | the hair tie, ID and shoes are all on the glass |
| radio | bedroom radio | all eight stops locked in |
| vault | vault behind the office picture | dots puzzle solved |
| the emptied living room | the floor by the front door | picked up (E) |

**The number is how many you have, not which puzzle it came from.** The first fragment you receive is "Memory fragment 1 of 4", the second "2 of 4", and so on, in the order you solve the puzzles. The shadows (below) now fix that order: radio, then mirror, then vault, so in practice they come as 1, 2 and 3. Each puzzle keeps its own piece of the pane (its sprite), so the pieces still fit together later. The number is used everywhere: the animation's title, a row of 4 squares under it (one filled per fragment you have, counting the new one), the name in the bag, and the line when it lands ("Memory fragment 2 of 4 is in your bag. 2 more to find."). Code: `Fragments.nextNumber()` / `label` / `item` / `landed`, used by `engine/Session.updateFragments` and `ui/fx/FragmentFx`.
The animation (`ui/fx/FragmentFx`): 1.5 s after the solve, a burst of light and the fragment appears in the middle of the play area (the screen dims with a checker pattern), it hangs for about 1.4 s with sparkles, "Memory fragment N of 4", where it is from, and the row of squares, then arcs to the next free slot in the bag over about 0.9 s with a pixel trail, and lands with a checker flash. It plays over any screen, even a puzzle that is still open. The fragment is added to the bag (and a note written) when it lands. If two are earned together they play one after the other. **The MC stands still from the solve until the fragment has landed and its flash is over** (no walking, doors or E; the bag and the notebook still work): `Session.fragmentOnTheWay()` / `freezePlayer()`.
When the 3rd fragment lands, the shadow chase starts (Part 3). The fragments are used in the photo frame (below). To change which puzzle gives which piece, edit `Fragments.newlyEarned`; the timings are constants at the top of `FragmentFx`; the glass pieces are cut from one 30x30 pane in `src/tools/MakePuzzleArt.java` (`panePieces`), and the 4th piece (`frag4`) fits with the other three.

## The shadows (the Past house only)
The Present has none: its doors are all just walls. In the Past, three things that used to be open are **smothered by a shadow**: a dark mass with red eyes (`ui/fx/ShadowVeil`) that is a wall until it is driven off. Each is lifted the same way: **select the right memory fragment in the bag (it shows "In use"), then press E on it.**
| Covered | Where | Lifted by the fragment from | Code |
|---|---|---|---|
| Bathroom door | Living Room, east, bottom | the **bedroom** (the radio) | `world/ShadowDoor` |
| Kitchen door | Living Room, west, bottom | the **bedroom** (the radio), the same piece | `world/ShadowDoor` |
| Kitchen puzzle (the table and its vessels) | Kitchen | the **bathroom** (the mirror) | `puzzle/Interactions` (`TABLE_KEY`) |
| Office door | Living Room, east, top | not a shadow: the office key, as before | `world/Door` |
The bedroom door is never covered, so the chain starts there: **bedroom** (radio -> fragment) -> opens the **bathroom** and the **kitchen** -> **bathroom** (mirror -> fragment) -> lifts the shadow from the **kitchen table** -> water puzzle -> key -> **office** (vault -> fragment).
- E with nothing selected says which room's piece the shadow fears (door: "from the bedroom"; table: "from the bathroom"). Another item, or the wrong fragment, does nothing ("The shadow doesn't flinch.") and is never used up. While the table is covered, the glass of water cannot be poured.
- The right fragment **is not used up** (the photo frame in the emptied living room needs all four). The shadow breaks up pixel by pixel over about 1.6 s and is gone for good.
- The prompt reads "Shadowed door" / "Shadowed kitchen table" (a key door still reads "Locked door").
- Nothing deadlocks: the mirror needs the hair tie (bedroom), the ID (living room) and the shoes (kitchen), and the kitchen opens with the radio's piece, before the mirror is solved. `test/PuzzleTest` section 2a' checks it.
- Code: `rooms/LivingRoom.setup()` makes the two `ShadowDoor`s; `puzzle/Interactions.door()` and `Interactions.use("vessels")` apply the rules; `world/Room.draw` draws every door (a covered one paints its shadow); `engine/Session.drawWorldOverlay` draws the table's shadow over its props (`ShadowVeil.over`). The F9-F11 test shortcuts unlock the doors.

## The photo frame (the emptied living room)
A frame on the table with its glass missing (`puzzle/PicturePuzzle`, screen `ui/views/PictureView`). The four places of the glass are outlined with dots.
**Drag** a fragment from the bag onto the frame (as on the mirror), or select it (click, 1-5) and click a place. A piece only goes into **its own** place; anywhere else it stays in the bag ("It doesn't fit there."), and only glass is taken.
When all 4 are in, the photo behind the glass slowly comes through (2 s, a dither), and when the screen is closed the front door opens: the way to the boss.
Art: `res/images/endgame/piece1..4.png` (each piece already in its place, 90x90) and `picture.png` (the placeholder photo), from `src/tools/MakeEndgameArt.java`.

## The mirror chain (drag from the bag)
The mirror shows a **shadow of the MC with red eyes** (a flat dark silhouette of the MC's front sprite). Three things of the MC are missing from it, and each one reveals the **real MC sprite** (frame 0 of `res/images/player/mc.png`, shown at 3x) for one part of the glass:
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
Move an item: change its `world/Hotspot.pickup(...)` line in `rooms/MCBedroom`, `rooms/LivingRoom` or `rooms/Kitchen`. Keep all three out of the office, which is locked until after the mirror (see "The shadows"); `test/PuzzleTest` section 2a' checks it (area, sprite, sprite x/y). Which part each item belongs to is `MirrorPuzzle.ITEM`; where the three parts begin on the glass is `BAND_TOP` in `ui/views/MirrorView` (head = sprite rows 0-14, body 15-23, legs 24-31, at 3x).
How the bag hands items to a screen: a `View` can say `takesBagDrops()`; `InventoryPanel` then starts a drag, and `engine/Session` gives the screen `bagHold(item, x, y)` every frame and `bagDrop(item, x, y)` when the button is let go.

## Puzzle backgrounds (what you see where the puzzle is)
Each puzzle screen has a backdrop that matches the room it is in, drawn by `ui/views/Backdrop.java` from the room art's own materials and palette, with the same dithered edge darkening as the rooms (no transparency). Each is drawn once and blitted at 1:1.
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
Everything the puzzles draw now follows the room art: only the 32 palette colours, graded exactly like the Past rooms (`ui/fx/Pal.java`), 1 px dark outline, light from the top-left, alpha only 0/255, and every sprite at 1:1 (1 art pixel = 1 game pixel, never stretched).
- `res/images/items/` : `i_*.png` 16x16 inventory icons (glass, glass of water, paper, hair tie, ID, shoes, key) and `w_*.png` small sprites that sit on furniture. Loaded by `ui/Icons.java`.
- `res/images/ui/` : the two mirror reflections, each 100x118 with the glass drawn in: `mirror_wrong.png` is the shadow of the MC with red eyes, `mirror_truth.png` is the MC's real sprite at 3x (both built from `res/images/player/mc.png`, so the tool needs it).
- The hair tie, ID and shoes (and the shadow's red eyes) are the one exception to the room palette: the three items are the MC's own things, so they use the colours of the MC sprite so they match what the mirror reveals. Alpha is still only 0/255 and everything is drawn at 1:1 (the reflection sprite is the only thing at 3x).
- All of it is generated by `src/tools/MakePuzzleArt.java` (Java): `java -cp out tools.MakePuzzleArt` (from the project folder, after `javac -d out src/tools/*.java`). Edit the shapes there to change a sprite.
- The steam on the mirror is dithered with the room vignette's 4x4 pattern (no semi-transparent pixels). Puzzle screens use `Pal.c(0xRRGGBB)` (nearest palette colour), so any new colour stays inside the palette.
- Colour no longer carries meaning, because the graded palette is nearly grey: the dots puzzle uses light gold vs dark teal, and the painting's crossed-out tick is bold, not red.

## Notebook and objectives
- The notes button is its own sprite, a spiral notebook (`res/images/items/notebook.png`, gold cover `notebook_hi.png` on hover / while open), made in `src/tools/MakePuzzleArt.java`. It is not the crumpled-paper icon.
- The notes card wraps every note to its width and clips to its text area; when the text is longer than the card it scrolls (mouse wheel, Up/Down or W/S, or click the scroll bar). Esc, Q, N or the notebook closes it. The text has no drop shadow (`ui/fx/Fx.plain`). While it is open it takes the keys, not the puzzle underneath.
- **The banner:** the **first time** the MC comes into a room, a **"NEW OBJECTIVE" banner** slides in from the left edge of the play area (`ui/hud/ObjectiveBanner`): a dark box with a gold edge and diamond, the room's name, a gold rule, the short question under it, and a thin gold bar that runs down for about 7 s (counted only while it can be seen), then it slides back out. Only after that does the objective appear in the notebook. It is never announced twice for a room, and not during the chase. Timings and size are the banner's constants; `engine/Session.announceRoom()` and `drawObjective()` show it.
- **Steps that move on:** each room's objective is a list of steps (`Objectives.Step`), each finished by one `Objectives.Fact`. `engine/Session.facts()` works out every frame which facts are true from the puzzles themselves, and `Objectives.learn()` keeps them: facts only add up, so pouring the glass out never takes back "you found the glass". The room's **current step** is the first one not done (steps can be done out of order). The steps (STORY: placeholder words):

  | Room | Steps (done when) |
  |---|---|
  | Living Room | "Shadow clings to two doors. Look around the house." (both shadowed doors free); "One door is still locked." (the office door open) |
  | Kitchen | "Something dark has settled over the table." (table free); "What here could carry water?" (glass); "Fill it." (water in it or poured); "The pitcher on the table needs water." (water puzzle); "Take what the pitcher gave." (key taken) |
  | Bathroom | "Something is wrong with the mirror." (looked); "Find what the mirror showed you, around the house." (the hair tie, ID and shoes found); "Give the mirror back what it showed." (mirror solved) |
  | MC's Bedroom | "Find out what the radio is for." (radio solved) |
  | Father's Office | "Something in this room is locked." (safe open); "Is anything on the walls worth a closer look?" (dots puzzle) |
  | Living Room (after that night) | "The photo frame is missing something." (the photo whole) |

- **The goal line** (`ui/hud/GoalLine`, a narrow quest tracker on the **side** of the view, never across the top: the left side in the Past, a column about 130 px wide; in the smaller rooms it sits over the wall band and the black border, and in the living room, where it reaches the top of the floor, it fades almost away while it would cover the MC): the **title** on a dark band that starts at the screen edge and fades out in a dither, with a thin gold bar at the edge: **"Memory fragments 1/4"**; under it a hollow gold diamond and the **objective** in gold, smaller: the room's current step ("Kitchen: Fill it."), or, once the room is done, **the clue found there** ("Clue: ..."; "all done here" if it has none). The title wraps to two lines at most and the objective to four (a longer one ends in "..."). Once it settles it stays at 90 % so it is always easy to read. It is bright for a few seconds after anything changes, then settles. It waits while the "NEW OBJECTIVE" banner is up, and hides behind a puzzle screen or the notebook. In the chase and the boss fight it moves to the right side (their hearts are top left) and shows only their own goal as the title (`Chase.goal()`, `BossFight.goal()`); the bag's tags and item names are hidden there.
- **Clues** (`puzzle/Item.clue`, given by `engine/Session.updateClues`): the first time an item with a clue comes into the bag, a short riddle about where to go next shows in gold ("Clue: Where we sat together, two doors are choked with shadow..."), for 6 s. It **waits** until the line on screen has been read (a FIFO queue), so "Memory fragment 1 of 4 is in your bag." is never wiped out. The room it was found in keeps it (`Objectives.clue`): the notebook page shows it under **CLUE**, and the goal line shows it once the room is done. **A clue counts only until what it points to is done** (`Session.CLUE_ENDS`: the glass until it is full, the key until the office is open, a fragment until its shadow is gone, ...); after that the goal line says "all done here" and the notebook crosses it out, and a clue already out of date when its item arrives is never shown. A waiting clue is **dropped** if its item is used up or its goal is done before its turn comes (fill the glass and pour it at once: no "Water for the table" afterwards), and it never shows over a puzzle screen. Each clue is given once, and the same words only once (the hair tie, ID and shoes share one). The vault's fragment has none (the chase starts as it lands), and the test shortcuts skip them.

  | Item | Clue points to |
  |---|---|
  | empty glass / glass of water | the sink / the pitcher on the table |
  | crumpled paper | the locked safe in the office |
  | hair tie, ID, shoes | back to the mirror |
  | office key | the locked office door (living room, east wall) |
  | radio's fragment | the two shadowed doors in the living room |
  | mirror's fragment | the shadow over the kitchen table |
  | 4th fragment | the photo frame without glass |
- **Item descriptions** (`puzzle/Item.desc`): only the mouse over a bag slot shows a card beside the slot: the name, then what it is and what it is for. **Each fragment's says which shadow fears it** (the radio's: the living room's two lower doors; the mirror's: the kitchen table), since they are all named "Memory fragment N of 4". The card is drawn by `ui/hud/InventoryPanel.drawInfo`; it replaces the name at the top right while it shows.
- **A hint when stuck:** after `Session.STUCK_AFTER` (90 s) of free play with no progress (no new fact and no fragment), the second line shows one of the room's hints in gold, pulsing, with "(Q: notebook)", for `HINT_SHOW` (10 s). The hints take turns (the current step's own first, then the room's questions), and any progress ends a hint at once. It never gives an answer, only the notebook's hints.
- **The page:** the room's name, and at the right how many steps are done ("2/5"), or a ticked **COMPLETE** once all are. Then the steps already done (a bold tick, crossed out), then the current step in a highlighted box with a diamond (a tick and "All done here." once the room is done; later steps are never shown), then **CLUE** (the clue found in the room, if any) and, while the room is not done, **HINTS** with one marked line per hint (the current step's own first). A room that is done has a tick on its bookmark. What the notebook shows depends on the phase (`story/Objectives.Phase`):
  - **Present** (the prologue): no bookmarks, just the current objective of the living room. It is gone once the MC wakes up in the Past.
  - **Past** (the puzzle house): **one bookmark per room** (Living, Kitch., Bath, Bed, Office). A room's bookmark appears when its banner has popped up; the book opens on the room the MC is in; **Left / Right** (or A / D, or **Tab**) or a click on a bookmark turns to another; **Up / Down** (or W / S, or the wheel) scroll.
  - **Endgame** (from the moment the chase begins): the room bookmarks are removed. Only the current objective is shown (the emptied living room, then the tangled house; each new one replaces the last).
- **The words:** a mix of short statements and questions ("Find out what the radio is for.", "Is the answer in this room?"). They only point, they never say what to do, and they never name a puzzle, item, clue or reward the player has not found yet. They are in `story/Objectives.java` (`TABLE`); `ui/hud/InventoryPanel` draws the notebook (`InventoryPanel.renderNotes`).
- **The tags:** when a new objective goes into the notebook, **"Notes updated"** shows beside the book until it is opened (`ui/hud/Tag.NotesTag`). The selected bag slot is a little darker and **"In use"** shows beside it (`ui/hud/Tag.InUseTag`; both are `ui/hud/Tag`s drawn by `ui/hud/InventoryPanel`).

## Water
Water is dark blue-grey from the palette (`0x2b3a3d`), with a light surface line, so it stands out from the light glass. It is clipped to each vessel's inside, so its bottom and sides follow the curved vessels. The pot is light pewter so the water shows in it too.

## Code
`engine/Session` (play loop), `world/Hotspot` (a usable spot, added per room with `addHotspot`), `puzzle/` (logic, no drawing), `ui/` (inventory tab and puzzle screens). `world/Door.lockedWith(itemId, msg)` locks a door; set `rooms/LivingRoom.LOCK_OFFICE = false` to leave the office open.
Run `java -Djava.awt.headless=true -cp out game.test.PuzzleTest` to check every spot is reachable and the whole chain is solvable.

## The Present office and its safe (after waking)
The Present office (`rooms/PresentFathersOffice`) is the Past office's room with the Present art. Its safe is not a puzzle: once the key from the living room opens the door, E on the safe (`papa_safe`) opens it (the MC knows the code from the Past) and takes the papers. See Part 3, "The way home".

# Part 3. The endgame (placeholders: the gameplay works; cutscenes and story come later)

## 1. The shadow appears
When the **3rd memory fragment** lands in the bag (`engine/Session.updateFragments`), `story/Chase.java` takes the controls:
the lights flicker, an unnameable shadow with red eyes rises out of the floor next to the MC ("Something is behind me..."), lunges, and everything goes black.
The MC wakes in the Living Room, the shadow on the far side: "Run! ...and find the light.". It waits `HEAD_START` (1 s), then hunts the MC.

## 2. The chase ("the house is scrambled")
- No E, no bag, no notebook. **Arrows / WASD** walk (1.75 px a tick, the same along a diagonal), **Shift** sprints (3 px a tick). Every door goes through `Chase.travel`.
- **3 rounds, about a minute each.** Each round starts in the Living Room, with the shadow on the far side.
- **The house is scrambled**: every door leads to a door of *another* room, and that door leads back (`Chase.scramble`: the 6 west doors are paired with the 6 east doors in a shuffled order, drawn again until every room can be reached). Every door works the same, and **directions stay true**: out through a west door the MC comes in through an east door, still facing west, as in a real house. The scramble is new each round but stays the same when the MC is caught, so what the MC has learned still counts.
- **Extra doors** (`Chase.EXTRA_DOORS`): while the chase is on, each side room has a second door on the wall opposite its own (bathroom east, kitchen west, office east, bedroom west), so no room is a dead end and the house has as many west doors as east doors. They go again when the MC reaches the hidden room.
- **Light shards** (`Chase.SHARDS`): 3 per round, in 3 rooms (an 8x8 glowing piece of glass, `res/images/endgame/shard.png`). Each has a **faint glow**: warm pixels in a dither around it that thin out to `HALO` (11 px) and breathe slowly (`HALO_STRENGTH`). It is drawn over the dark with the shard itself, so a shard can be seen outside the MC's light, and it twinkles. The MC picks one up by walking over it. The marks top left show how many the MC has.
- **The goal line** (`ui/hud/GoalLine`, top right, over the wall band so it never covers the floor): "Gather the light shards 1/3", then "Find the open door: Bathroom", or in round 3 "Find the new door in your room" (`Chase.goal()`). A new goal shows brightly with a gold mark for a few seconds, then settles to a faint line.
- **The dark closes in** (`ui/fx/Lantern`): the room is dark except a pool of light around the MC. It **shrinks as the round goes on** (`LIGHT_DRAIN`, down to `LIGHT_MIN`), each shard gives some back (`SHARD_LIGHT`), and each round starts smaller (`LIGHT_MAX`: 95, 80, 68 px). The screen also gets darker the closer the shadow is (`NEAR_RANGE`, `NEAR_DARK`).
- **The way on**: after the 3rd shard, a door opens somewhere and the message says which room ("A door is open... in the Bathroom.").
  - Rounds 1 and 2: one door glows (`Chase.WAY_ON`: the bathroom's, then the kitchen's extra door). Through it: a blackout, the house is scrambled again, the next round.
  - Round 3: **a door that was never there** glows high on the MC's bedroom's west wall (`Chase.ESCAPE_X/Y`, above the extra door); the MC has to find the MC's bedroom through the scrambled doors. Through it: the chase is over, and that night plays (section 3).
- **The shadow** (`entity/Shadow.java`, a formless wobbling mass, not a copy of the MC) walks the shortest way to the MC (BFS, `world/Room.findPath`) and comes through any door after the MC (`FOLLOW_DELAY`: 1.6, 1.2, 0.8 s; if it is already on its way through a door when the MC takes another, it keeps the time it has left, so hopping back and forth does not hold it off). It searches its way again every 0.4 s, and sooner when its path is nearly used up, so it really closes in. It is **faster than a walk and slower than a sprint** (`SHADOW_SPEED`: 1.925, 2.1, 2.275 px a tick).
- **The sprint** costs stamina (the bar under the hearts; `STAMINA` 2.5 s, refilled at `REFILL` a second while the MC walks or stands). Empty: the MC is **winded** (a gasp, the bar blinks) and can only walk until 40% is back (`WIND_BACK`).
- **The lunge**: close (`LUNGE_RANGE` 56 px) and in line with the MC (same row or column), the shadow stops and flickers for `LUNGE_WARN` (0.4 s), then dashes straight ahead (`DASH_PX` 6 px a tick, up to `DASH_TIME` 0.5 s, stopped by walls). A dash outruns a walk in its line: step out of its line, or sprint. After a lunge it is dazed (`DAZE` 0.8 s); it lunges again after `LUNGE_COOL` (3, 2.5, 2 s).
- **Falling furniture** (`Chase.DROPS`: room, x, y, 0 = crate / 1 = chair): when the MC comes near a spot (`DROP_NEAR` 40 px), a shadow blinks on the floor, and `DROP_WARN` (1 s) later it lands. On the shadow: it is **stunned** for `STUN` (2 s) and the piece breaks, so lure it over the spot. On the MC: a heart, and the piece breaks. On bare floor: it stays and blocks the way. Each spot falls once a round. `test/PuzzleTest` checks that with every piece fallen, every door and shard of each room can still be reached.
- **3 hearts** (top left, `ui/hud/Hurt`, the same as the boss fight): a touch, a lunge or furniture costs one, shakes the screen, flashes white, and gives 1.2 s of safety (the MC blinks); after a touch the shadow stands dazed for `HIT_DAZE` (1 s).
- **The house changes**: each round raises the dream effect (`ui/fx/NightmareFx.setIntensity`: more sway, more glitches, a faint red tint).
- **No hearts left**: black, then **that round starts again**: its shards back, nothing fallen, all the hearts, the same scrambled doors, no intro.

## 3. That night (`story/scenes/ThatNight.java`), and the emptied living room (`rooms/EmptyLivingRoom.java`)
- **The knock** (right after the chase), in the Past living room. The MC is not in the scene. Papa sits on the sofa ("This room... it's that night."). A knock at the front door (`front_knock`); Papa gets up ("Stay there, anak. I'll see who it is.") and walks to the door, opens it (`door_open`) and steps aside. A shadow that is not the MC's rises in the doorway: the chase's shadow with **blue eyes** (`Pal.STRANGER_EYE`), and turns one eye on him. A **gunshot** (`gunshot`, a white flash, a shake): Papa falls where he stands (`collapse_thud`) and his **blood** spreads on the floor (a dithered pool in the palette's reds). Then black.
- **The emptied living room**: the MC comes to by the table ("Everything's gone. Only the table... and the frame."). Everything else is gone (`res/images/endgame/empty_living.png`, cut from the Past living room by `tools/MakeEndgameArt`). The four doorways are **locked** ("Locked. Every door is shut."); so is the front door ("It won't open... not yet.").
- By the front door: the **4th memory fragment** ("A piece of glass... the last one."). It flies to the bag like the others: "Memory fragment 4 of 4".
- On the table: the **photo frame** with no glass. E opens the picture puzzle (Part 2, "The photo frame"). When the 4 pieces are in, the photo shows, and **the front door opens** (cold light falls in): one way, to the boss.
- Actors: `entity/Actor` (Papa's walk sheet, `res/images/npc/father_walk.png`; the stranger's is `res/images/endgame/shadow.png` with its eye colours swapped). Timings: `FADE`, `BLEED`, `AFTER_SHOT`, `SHOT_FADE`, `BLACK_HOLD`, `SIREN_HOLD` in `ThatNight`.

## 4. The boss (`rooms/TangledRoom.java`, `story/boss/BossFight.java`)
- **The room**: every room of the house at once, torn and jumbled (`src/tools/MakeEndgameArt.java`).
- **The giant shadow** (the same formless mass, giant, writhing in 4 frames) drifts left and right at the top. The door behind the MC is gone.
- **Bring back the memories**: Papa's photo, then his slippers, then the newspaper clipping. With the memory over the MC's head (it makes the MC a little slower), E in the glowing spot in front of the shadow gives it back. It reels, the MC remembers, and the next phase begins.
- **Each phase plays differently** (each is its own class, a `story/boss/BossPhase`; there are no shared attacks):
  - **Phase 1, the photo: the camera looks for the MC** (`story/boss/CameraPhase`, stealth). A viewfinder (corner brackets, a dotted edge) drifts toward the MC at 70 px a second (the MC walks about 109, carrying about 82). While the MC is in it a gold bar fills (`CHARGE`, 1 s, `boss_flash_charge`); full, the camera flashes (`boss_flash`) and the MC loses a heart. Out of it the bar drains. **Dark patches** on the floor (`DARK_PATCHES`) hide the MC: the frame cannot charge and only searches around where it last saw the MC, and after `LOSE_AFTER` (1.5 s) hidden it gives up and wanders back to the top of the room. The photo lies at `BossFight.SPOTS[0]` (E picks it up): sneak from patch to patch, there and back.
  - **Phase 2, the slippers: the floor falls away** (`story/boss/FloorPhase`). The floor is a grid of 16x16 tiles. Every 2.2 s the boss knocks (`boss_knock_1` to `3`): the 3x3 tiles around the MC and 5 more anywhere crack (they blink 0.9 s), then fall (`boss_debris`). A hole closes again after 6 s. Standing on a falling tile or stepping into a hole costs a heart (`boss_hit`), and the MC is put back on the nearest solid tile. **Glowing slipper footprints** (`SAFE_PATH`) mark tiles that never crack, from where the MC lands, past the slippers (`SPOTS[1]`, E), and along the row in front of the boss. Only the next 5 prints glow past the furthest one the MC reached. The path is long and safe; cutting across is quicker.
  - **Phase 3, the clipping: torn up in the wind** (`story/boss/WindPhase`). The clipping is in **4 pieces** drifting around their homes (`PIECE_HOMES`), far apart. The MC walks over them **in order** (the next one has a gold edge, and the dots on each are its number); any other piece flutters away (`boss_paper`). Every 3.2 s, in turn: a **gust** (arrows at the edge it comes from, 0.8 s, `boss_windup`, then it pushes the MC and the pieces for 1.5 s), or **the paper sweep** (a wall of text crosses the room with one gap, shown first). A hit drops the last piece the MC picked up. With all 4 the MC carries the clipping back.
- **Touching the boss's feet** hurts in every phase.
- **The parents whisper** (`story/boss/Whisper`): the MC's mother or father whispers a hint for the phase the MC is in, faintly across the top of the room under the banner, for 5 s ("Mama: \"Anak... stay in the dark. It cannot see you there.\""). The first comes 1.5 s after a phase starts (or starts again), the next after a hit (but not within 8 s of the last), or after 20 s of quiet. Each phase has three lines that take turns: the photo (the dark patches, the gold frame, shadow to shadow), the slippers (the footprints, the knock, the blinking floor), the clipping (the gold edge, the arrows, the gap in the paper). The sound is `remnant_fade`, the sigh of the parents' remnants.
- **The goal line** (top right, the same `ui/hud/GoalLine` as the chase, from `BossFight.goal()`): "Bring back the photo", "Follow the slippers' prints", "Gather the torn clipping 2/4", and "Give it back to the shadow" while the MC carries one.
- **3 hearts** (top left). A hit costs one, drops what the MC carries (it goes back to its place), shakes the screen, flashes white, and gives 1.2 s of safety (the MC blinks). **Carrying a memory makes the MC a little slower** (one tick in four is a rest, `CARRY_REST`). 0 hearts: black, and **that phase starts again**: the memories already given back stay given back.
- **The ending**: after the third memory the shadow stops attacking, calms, then slowly shrinks (about 7 s) to the size of the MC while the mass turns, pixel by pixel in a dither, into the MC's own shadow: the flat dark silhouette of the sprite (`res/images/endgame/mc_shadow.png`). Standing where the boss stood, **it speaks** (`SHADOW_1` -> `_5`): what Papa said before he went to the door (the papers are in the safe) and what really happened (no encounter: he opened the door and they shot him, then made it look like one). Then **after the shot** (`ThatNight.playAfter`): Papa lies by the door in his blood; the stranger puts a gun in his hand (`gun_set`), pushes something into the sofa (`sofa_stuff`, never shown), and makes a call (`phone_dial`; `NIGHT_CALL`, its tab says "???"). Black and the sirens (`siren`), and the MC **wakes in the Present** on the living-room floor, stands up ("...Papa. I remember. All of it." "It was never an encounter. And his papers... the safe in his office.") and can walk again; the goal line says "Papa's papers are in the safe in his office." The story goes on from there later. Timings: `SHRINK_WAIT`, `SHRINK_TIME`, `REST` in `BossFight`; drawn by `BossFight.drawShrink`.
- Tuning: `HEARTS`, `CARRY_REST` in `BossFight`; `CREEP`, `CHARGE`, `DRAIN`, `DARK_PATCHES` in `CameraPhase`; `KNOCK_EVERY`, `CRACK`, `HOLE`, `SCATTER`, `SAFE_PATH` in `FloorPhase`; `EVENT_GAP`, `GUST_*`, `WIND`, `SWEEP_*`, `PIECE_HOMES` in `WindPhase`.

## Testing the endgame quickly
While the game is started with `-Ddebug=true` (`engine/Session.DEBUG_SKIP`): **F9** starts the chase, **F10** goes to the emptied living room, **F11** to the boss fight (the fragments are put in the bag for you), **F12** to the Present just after waking (for the key, the safe, the call and the endings). Set it to `false` for a real release.
`test/PuzzleTest` sections 6, 7 and 8 play all of it without a window.

## The script and the dialogue box
Every line the MC, Mama and Papa say is in **`res/script/script.txt`**, one per row, so the story is written in one place. The code only asks for a line by its ID (`story/Script`), and changing the words needs no code change. Every line there is still a placeholder.

```
ID           | Speaker | Line                                                  | When (a note for the writer) | Next
INTRO_2      | MC      | They told us Papa died in an encounter. That was all. | (the siren scene)             | INTRO_3
WHISPER_1_1  | Mama    | Anak... stay in the dark. It cannot see you there.    | phase 1                       |
```

- **Speaker:** `MC`, `Mama` or `Papa`. The MC is gender neutral: their lines are thoughts, never with a name, a face or a voice, and never "he" or "she" for the MC.
- **When** is only a note; the code decides when a line comes.
- **Next** chains lines into a beat: they play one after the other (the siren scene is `INTRO_1` -> `_2` -> `_3`).
- `{n}` and `{room}` are filled in by the game (the chase's shard count and the room the way on opened in).
- To add a line: add a row, then ask for it in the code with `Script.line("ID")` (one line) or `Script.beat("ID")` (it and its Next lines). A missing ID shows as `[ID]` on screen, and `test/PuzzleTest` section 14 fails until it is in the file.
- Not in the script (game text, not speech): puzzle messages (`puzzle/Interactions`), item names, descriptions and clues (`puzzle/Items`, `Fragments`), objectives, and "Memory fragment n of 4 is in your bag.".

**The dialogue box** (`ui/hud/DialogueBox`) shows every line at the bottom of the play area, above the E prompt. The words type out (40 letters a second, a soft `text_tick`), stay long enough to read (1.6 s plus 0.035 s a letter), fade, and the next line of the beat starts.

| Kind | Look |
|---|---|
| the MC's thought | no name, no quotes; pale words on a dark box with a thin rule on top |
| Mama or Papa | a small gold name tab over the box; the words in quotes |
| a game message | white words on a dark box |
| a clue | gold words, held 6 s |
| the siren scene's words (`DialogueBox.middle()`) | no box: pale words outlined in dark (`Fx.outlined`), in the middle of the screen |
| a whisper (`DialogueBox.whisper()`, the voice after the blackout) | no box, no name: faint flickering words in the middle of the black screen, typed slower, no tick |

In a scene (the siren scene, the opening line, the prologue's collapse and the whisper, the chase's blackouts, the boss's intro and ending), where the player cannot move, E or a click finishes the typing and a second press goes on to the next line; a small gold arrow blinks after the words. In free play lines leave on their own, so E still uses things. The boss whispers keep their own faint line near the top (`story/boss/Whisper`), with their words from the script.

## Story hooks (where the cutscenes and the real words go)
| Beat | Where in the code | Script IDs |
|---|---|---|
| the siren scene after Play | `story/scenes/SirenIntro` | `INTRO_1` -> `_2` -> `_3` |
| the opening | `engine/Session` constructor | `PRO_OPEN` |
| a locked door / the front door (Present) | `Prologue.use` | `PRO_LOCKED`, `PRO_ENTRANCE` |
| looking at the three keepsakes | `Prologue.THINGS` | `KEEP_PHOTO`, `KEEP_SLIPPERS`, `KEEP_CLIPPING` |
| between keepsakes, the headache, waking in the Past | `Prologue.AFTER`, `explore`, `blackout` | `PRO_AFTER_1`, `PRO_AFTER_2`, `PRO_HEADACHE`, `PRO_WAKE` |
| the whisper in the black after the collapse | `Prologue.blackout` | `PRO_WHISPER_1` -> `_2` -> `_3` |
| the shadow appears | `Chase.update` (DIM) | `CHASE_APPEAR` |
| the next round | `Chase.update` (SHUFFLE) | `CHASE_ROUND_2`, `CHASE_ROUND_3` |
| furniture on the shadow | `Chase.land` | `CHASE_STUN` |
| caught (the round starts over) | `Chase.update` (CAUGHT) | `CHASE_CAUGHT` |
| that night: the knock | `ThatNight.playKnock`, `update` (K_*) | `KNOCK_1`, `KNOCK_PAPA` |
| coming to in the emptied living room | `ThatNight.update` (K_ROOM) | `ROOM_EMPTY` |
| the 4th fragment | `engine/Session.use` (frag4_spot) | `FRAG4` |
| the photo is whole | `PicturePuzzle.DONE_TEXT` | `PHOTO_WHOLE` |
| the door to the boss | `engine/Session.updateView` | `BOSS_DOOR` |
| the boss appears | `BossFight.start` | `BOSS_APPEAR` |
| a memory goes back (x3) | `BossFight.GIVE_LINES` | `BOSS_GIVE_1`, `_2`, `_3` |
| out of hearts / the phase again | `BossFight.hit`, `update` (FAIL) | `BOSS_HURT`, `BOSS_FAIL` |
| it shrinks into the MC's shadow | `BossFight.update` (DISSOLVE) | `BOSS_SHRINK_1`, `BOSS_SHRINK_2` |
| the parents' whispers (3 per phase) | `story/boss/Whisper` | `WHISPER_<phase>_<turn>` |
| the shadow speaks | `BossFight.update` (DISSOLVE -> END), `engine/Session.updateBoss` | `SHADOW_1` -> `_5` |
| after the shot: the call | `ThatNight.update` (A_CALL) | `NIGHT_CALL` (speaker `Stranger`) |
| waking in the Present | `ThatNight.update` (A_STAND) | `WAKE_1` -> `_2` |
| the key falls, and is picked up | `Aftermath.update` (DROP), `Session.use` (presentkey_spot) | `KEY_1`, `KEY_2` |
| the safe: Papa's papers | `Session.use` (papa_safe), `Aftermath.onDocument` | `DOC_1` |
| the call: the warning | `Aftermath.update` (C_RING, C_TALK, C_END) | `CALL_0` -> `CALL_4` (speaker `Stranger`), `CALL_END` |
| the apartment ending (outside the building) | `Ending.apartment` | `APT_1` -> `_3` (speaker `Mama`) |
| the newspaper ending | `Ending.drawNewspaper` | the words are DRAFT constants in `Ending` (`HEADLINE`, `SUBHEAD`, `STORY`, `ITEM_HEAD`, `ITEM_LINE`) |
| an item's description and clue (not in the script) | `puzzle/Items`, `Fragments.ITEMS` | - |

The plan for the cutscene pass: turn `Prologue`'s steps-and-timer pattern into a small scene runner (say, wait, walk to, pose, fade, show a picture) and put a scene at each hook.

## 5. The way home (`story/scenes/Aftermath.java`, `ui/hud/ChoiceBox.java`, `story/scenes/Ending.java`)
After the MC wakes in the Present (the dream effect is off; footsteps are the Present's), the MC walks free and the goal says "Papa's papers are in the safe in his office."
- **The key.** About 1.5 s after the last wake line a key falls in the living room (`key_drop`, `KEY_1`) and lies on the floor left of the sofa. E picks it up (`KEY_2`). Its own item (`Items.PRESENT_KEY`, id `presentkey`). The east doorway, shut until now, becomes a real door (`PresentLivingRoom.openOfficeDoor`) that takes the key (select it, then E). The other three doorways stay locked.
- **The office** (`rooms/PresentFathersOffice`, the Present art, `res/images/present/fathers_office.png`): the safe (`papa_safe`). E opens it at once (the MC remembers the code 3719 from the Past) and takes **Papa's papers** (`Items.DOCUMENT`, `DOC_1`).
- **The call.** The MC stands still (E skips lines): the phone rings (`phone_ring`), the MC answers (`CALL_0`), and the voice (`Stranger`, shown as "???", the one that shot Papa) says: they are watching, and if the papers reach anyone the MC's **mother** will pay for it (`CALL_1` -> `CALL_4`). The line clicks dead (`door_close`); `CALL_END` ("...Mama."). Free walk again; the goal says "Leave the house. The front door."
- **The choice.** E on the front door (before the call it only says it is locked) opens a small box (`ui/hud/ChoiceBox`; W/S, E, mouse; Esc steps back; the game stands still): **Leave the truth behind.** / **Let the truth out.**
- **Ending 1, leave the truth behind**: the **outside** of the apartment building at dusk (`res/images/ending/apartment.png`, `tools/MakeEndingArt`): brick, lit windows, the door with two steps, a street lamp. The mother (`res/images/npc/mother_walk.png`) waits at the foot of the steps, watching the door, then turns to the MC (who is not shown) and says three lines (`APT_*`). Fade out.
- **Ending 2, let the truth out**: a newspaper clipping circled in red pen (drawn in code, `Ending`): a black banner with the headline (**only the truth about the father**), a subhead, the photo (`res/images/endgame/picture.png`, a placeholder), a typewriter column, grey columns of small print around it; the red pen draws its loop round the article. **Below the circle, smaller**, comes in (a dither) the news that the mother is dead. Fade out.
- Both return to **the title menu** (`engine/GameFlow`, stage ENDING), and Play builds a **new game** (`Main.newSession`: both houses are made again). The save point is kept, so **CONTINUE** goes back to just after waking and the other ending can be tried.
- Tuning: `GAP`, `FALL`, `RING` in `Aftermath`; `FADE_IN`, `TURN_AT`, `TALK_AT`, `HEAD_AT`, `CIRCLE_AT`, `ITEM_AT`, `NEWS_END` in `Ending`.
