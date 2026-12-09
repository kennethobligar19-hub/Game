# Haunted House

One game, two times of the same house:

1. **The Present** (the start): the MC comes home after years away. Every door is locked; only the living room can be explored. Three things that remind him of his father's death lie around it (his photo with a black ribbon, his slippers by the door, a newspaper clipping: "killed in a supposed encounter"). Looking at them slowly darkens the screen, until he holds his head, collapses by the old clock and everything goes black.
2. **The Past**: the screen lights up again in the same spot, but the house is as it was back then (a faded, dreamlike memory). He stands up, and the puzzle game begins. Three puzzles each give a memory fragment (a piece of glass).
3. **The endgame**: after the 3rd fragment an unnameable shadow with red eyes catches him, and he has to run through a house whose doors lead to the wrong places. The last door takes him to a hidden room with the 4th fragment and a photo frame. When the photo is whole, a door opens on the boss: the giant shadow, in a tangled mix of every room, where he gives back the three things (photo, slippers, clipping) one by one. When the last one is back, the shadow stops raging, slowly shrinks to his size and turns into his own shadow: the dark silhouette of his sprite.

**Before adding or changing anything read `docs/RULES.md`** (all code is Java, simplify the code, use the 5 pillars of OOP and DSA, and where every one of them is in the code).

## Docs
| File | What is in it |
|---|---|
| `docs/RULES.md` | the rules for every change + where every OOP pillar and DSA is in the code |
| `docs/STORY.md` | the prologue, the chase, the hidden room, the boss, the parents' remnants, the story hooks |
| `docs/PUZZLES.md` | the Past's puzzles, the bag, the shadows, the notebook and objectives |
| `docs/CODE.md` | rooms and doors, OOP pillars, DSA, the screen, depth sorting, the Past's look, the MC sprite |
| `docs/STYLE.md` | pixel-art rules |
| `docs/SOUNDS.md` | the checklist of sounds the game plays, how `tools/MakeSounds` makes them and how `game/Sound` plays them |
| `docs/layout/` | layout references: door links (`hub_connections.json`), schematic, collision debug pictures |

## Run (needs a JDK)
Double-click `run.bat` (Windows) or run `./run.sh` (Mac/Linux). By hand, from this folder:
```
javac -d out src/game/*.java src/game/*/*.java src/game/puzzle/*/*.java
java -cp out game.Main
java -Djava.awt.headless=true -cp out game.test.PuzzleTest    # no window: checks every puzzle, the prologue and the endgame
java -Djava.awt.headless=true -cp out game.test.ConsoleDemo   # no window: checks every door link of the Past house
```
Always run from this folder: the art is loaded from `res/`. `out/` is made by the build and can be deleted at any time.

**Art tools** (also Java, `src/tools/`): `javac -d out src/tools/*.java`, then `java -cp out tools.MakeStoryArt` (or another `Make*Art`; `MakeLivedInArt <ref_dir>` needs the original art pack, whose folder you pass in). `java -Djava.awt.headless=true -cp out tools.ToolsCheck` checks they still build the shipped art. `java -cp out tools.MakeSounds` makes the missing sounds (`--dry` lists them and their cost; see `docs/SOUNDS.md`).

**Controls:** arrows / WASD move (**Shift** sprints in the chase), **E / Space / Enter** use, **1-5** or click a bag slot to select, **Q** (next to WASD; **N** works too) open / close the notebook (the objectives are kept there, done steps ticked and crossed out, a finished room marked COMPLETE, and the clues found; the goal line on the side of the screen always shows the current one, its clue once the room is done, and a hint after 90 s without progress), **mouse over a bag slot** says what the item is and what it is for, **Left / Right** (or **Tab**) turn the notebook to another room's bookmark, **Up / Down** scroll it, **Esc** put away, **B** back, **T** route target.

**Test shortcuts** (only while `engine/Session.DEBUG_SKIP = true`; set it to `false` for a release): **F9** the chase, **F10** the hidden room, **F11** the boss.

## Files
```
Tuktok/
  README.md                 this file
  run.bat, run.sh           compile + play
  .gitignore                out/, .history/
  docs/                     RULES, STORY, PUZZLES, CODE, STYLE, SOUNDS (see "Docs"); layout/ = layout references
  src/
    game/                   the game (Java, Swing)
      Main.java             builds the Present world and the Past world, opens the window
      Images.java           the one place that reads a picture from disk
      Sound.java            the one place that plays a sound (res/sound/; a missing file plays nothing)
      engine/               GamePanel.java draws the frame; Session.java runs the play
      entity/               what stands in a room: Entity (parent), Drawable, Player; Shadow (hunts him in the chase); Remnant (a faint memory of a parent in a Past room; it fades away when he comes near)
      world/                the house as a graph: Room, World, Door (+ ShadowDoor: a door smothered by a shadow), Hotspot, Direction
      rooms/                PresentLivingRoom (the Present's only room); LivingRoom, Bathroom, Kitchen, FathersOffice, MCBedroom (the Past house); MemoryRoom (the hidden room); TangledRoom (the boss room)
      story/                Objectives (the objective of each room, kept in the notebook, and its clue), Prologue, Keepsake (a thing that reminds him of his father's death), Chase, BossFight (+ BossPhase: CameraPhase, FloorPhase, WindPhase, the three phases of the boss; Whisper, the parents' hints)
      puzzle/               the puzzle rules (no drawing); dots/ (the peg board), radio/ (the radio and the painting)
      ui/                   the bag (InventoryPanel) and the notebook (NotebookPanel), the labels beside it (Tag, InUseTag, NotesTag), the objective banner, the puzzle screens (+ Note, HeldItem: their message and dragged item), effects (Fx, FragmentFx, NightmareFx, ShadowVeil, Lantern), the hearts and hit effects of the chase and the boss (Hurt), the goal line in the corner (GoalLine)
      test/                 PuzzleTest, ConsoleDemo (no window)
    tools/                  Java art generators (package tools)
      MakeStoryArt.java       -> res/story/
      MakePuzzleArt.java      -> res/items/, res/ui/
      MakeEndgameArt.java     -> res/endgame/ (run after the others: it cuts from their art)
      MakeLivedInArt.java     -> res/past/ (from res/present/ and the original art pack)
      MakeRemnantArt.java     -> res/npc/ (the parents' remnant poses, cut from their walk sheets)
      MakeSounds.java         -> res/sound/ (with the ElevenLabs API; needs ELEVENLABS_API_KEY; ElevenLabs.java talks to it)
      Occluders.java          the depth layers (used by MakeLivedInArt)
      ArtTool, Img, Canvas, Palette, PyRandom, Json   the shared parts (a tool, a picture, a sprite canvas, the colours, the seeded random numbers, a JSON reader)
      ToolsCheck.java         no-window test: rebuilds the art in a temp folder and checks it equals res/
  res/                      everything the game loads
    present/, past/         room art (+ _over depth layers: .png and .txt)
    player/mc.png           the MC walk sheet
    npc/                    the parents' walk sheets + the remnant poses cut from them
    story/                  headache walk, collapse / stand-up frames, the three things (photo, slippers, clipping)
    items/, ui/             puzzle items, mirror pictures, notebook
    endgame/                the shadow, the boss, the MC's own shadow, falling furniture, hidden room + tangled room art, photo pieces
    sound/                  the sound effects (.wav, made by MakeSounds); music/ = the loops
```

**Sounds** are made with [ElevenLabs](https://elevenlabs.io) sound effects (the loops too). On the free plan they may not be used commercially and must be credited.

## Where the rest is written
- **Screen size, depth sorting, the Past's look, the MC sprite:** `docs/CODE.md`, "The screen and the look".
- **The shadows over doors and the kitchen table:** `docs/PUZZLES.md`, "The shadows".
- **The parents' remnants:** `docs/STORY.md`, "The parents in the Past".
- **The notebook and objectives:** `docs/PUZZLES.md`, "Notebook and objectives".

## Not done yet (on purpose)
All the gameplay is in, from the front door to the boss. Still **placeholders**: the three things, the photo in the frame, and every line (see the story hooks in `docs/STORY.md`). Every sound in `docs/SOUNDS.md` is played (`game/Sound`) and made (`res/sound/`, by `tools/MakeSounds`), except the chase's two newest, `shadow_lunge` and `winded` (run `MakeSounds` again to make them). Still to come: the cutscenes and the story, and the ending.
