# Haunted House

One game, two times of the same house:

1. **The Present** (the start): the MC comes home after years away. Every door is locked; only the living room can be explored. Three things from his childhood lie around it. Looking at them slowly darkens the screen, until he holds his head, collapses by the old clock and everything goes black.
2. **The Past**: the screen lights up again in the same spot, but the house is as it was back then (a faded, dreamlike memory). He stands up, and the puzzle game begins. Three puzzles each give a memory fragment (a piece of glass).
3. **The endgame**: after the 3rd fragment a shadow with red eyes catches him, and he has to run through a house whose doors lead to the wrong places. The last door takes him to a hidden room with the 4th fragment and a photo frame. When the photo is whole, a door opens on the boss: the giant shadow, in a tangled mix of every room, where he gives back his childhood memories one by one.

Details: `docs/STORY.md` (the prologue, the chase, the hidden room, the boss), `docs/PUZZLES.md` (the Past's puzzles), `docs/CODE.md` (rooms, OOP pillars, DSA), `docs/STYLE_README.md` (pixel-art rules).

## Run (needs a JDK)
Double-click `run.bat` (Windows) or run `./run.sh` (Mac/Linux). By hand, from this folder:
```
javac -d out src/game/*.java src/game/ui/*.java src/game/puzzle/*.java src/game/puzzle/dots/*.java src/game/puzzle/radio/*.java src/game/story/*.java
java -cp out game.Main
java -Djava.awt.headless=true -cp out game.PuzzleTest    # no window: checks every puzzle, the prologue and the endgame
java -Djava.awt.headless=true -cp out game.ConsoleDemo   # no window: checks every door link of the Past house
```
Controls: arrows / WASD move, **E / Space / Enter** use, **1-5** or click a bag slot to select, **Esc** put away, **B** back, **T** route target.
Test shortcuts (only while `Session.DEBUG_SKIP = true`; set it to `false` for a release): **F9** the chase, **F10** the hidden room, **F11** the boss.

## Files
```
haunt/
  README.md                 this file
  run.bat, run.sh           compile + play
  docs/
    STORY.md                the story step by step: prologue, chase, hidden room, boss (+ the story hooks)
    PUZZLES.md              the puzzles and the bag (the Past)
    CODE.md                 rooms, doors, OOP pillars, DSA
    STYLE_README.md         pixel-art style rules
  src/game/                 the game (Java, Swing)
    Main.java               builds the Present world and the Past world, opens the window
    GamePanel.java          draws the frame; Session.java runs the play
    PresentLivingRoom.java  the Present's only room
    LivingRoom.java, Bathroom.java, Kitchen.java, FathersOffice.java, MCBedroom.java   the Past house
    MemoryRoom.java         the hidden room (4th fragment, photo frame); TangledRoom.java  the boss room
    Shadow.java             the shadow that hunts him in the chase
    story/                  Prologue, Keepsake (a childhood thing), Chase (the shadow chase), BossFight
    puzzle/                 the puzzle rules (no drawing)
    ui/                     the bag, the puzzle screens, effects
  res/                      everything the game loads
    present/                Present room art (+ _over depth layers)
    past/                   Past room art (+ _over depth layers)
    player/mc.png           the MC walk sheet
    story/                  headache walk, collapse / stand-up frames, the three childhood things
    items/, ui/             puzzle items, mirror pictures, notebook
    endgame/                the shadow, the boss, falling furniture, hidden room + tangled room art, photo pieces
  tools/                    Python (Pillow) art generators
    make_story_art.py       -> res/story/
    make_puzzle_art.py      -> res/items/, res/ui/
    make_endgame_art.py     -> res/endgame/ (run after the others: it cuts from their art)
    make_lived_in_art.py    -> res/past/ (from res/present/ and the original art pack)
    occluders.py            the depth layers (used by make_lived_in_art.py)
  assets/Hub_Layout/        layout references: door links, schematic, collision debug pictures
```
`out/` is made by the build and can be deleted at any time.

## Fixed screen
The window is always **960 x 576** (the Living Room, 320x192, at 3x) plus the bag on the right. Smaller rooms are centred with black around them.

## Depth sorting
The player is drawn between the furniture layers: when the player stands behind a chair, desk, bookshelf, plant, etc., the object is drawn over the player. Each room has `res/<time>/<room>_over.png` (the standing objects cut out of the art) and `_over.txt` (lines of `x y w h baseY`), drawn by `Room.drawFront()`.

## The Past's look
Same floor plan, doors and collision as the Present, but tidy and lived in, colour-graded like a faded memory (`tools/make_lived_in_art.py`). Gentle dream effects in `src/game/NightmareFx.java` (edge dimming, a 1 px sway, faint mist, a rare small glitch); the knobs are the constants at its top.

## The MC sprite
`res/player/mc.png` (64x128): 4 columns x 4 rows of 16x32 frames. Rows: down, left, right, up; columns are the walk cycle. Drawn at 1:1 with the feet on the 10x10 collision box. The prologue swaps it for `res/story/mc_headache.png` (same layout) and shows single 32x32 frames from `res/story/mc_fall.png` for the collapse and the stand-up (`Player.setHeadache`, `Player.setPose`).

## Not done yet (on purpose)
All the gameplay is in, from the front door to the boss. Still **placeholders**: the childhood things, the photo, the shadow and boss sprites, and every line (see the story hooks in `docs/STORY.md`). Still to come: the cutscenes and the story, sound, and the ending.
