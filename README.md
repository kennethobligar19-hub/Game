# TUKTOK (Knock Knock): Fragments of the Forgotten

One game, two times of the same house:

0. **The start:** the title menu (Play / Quit; the proposal's key art redrawn in pixels: TUKTOK gouged into a dark door, the O a peephole with an eye), then a short scene after Play: only the siren's light flashing red and blue in the dark, the siren, and the MC remembering the night it came (the words in the middle of the screen).
1. **The Present** : the MC comes home after years away. Right after the opening scene one overlay lists all the controls; it stays until ENTER is pressed. (Run's small card pops up when the chase first lets you run.) Every door is locked; only the living room can be explored. Three things that remind the MC of their father's death lie around it (his photo with a black ribbon, his slippers by the door, a newspaper clipping: "killed in a supposed encounter"). Looking at them slowly darkens the screen, until the MC holds their head, collapses by the old clock and everything goes black. In the black, Papa's voice whispers: "Remember."
2. **The Past**: the screen lights up again in the same spot, but the house is as it was back then (a faded, dreamlike memory). The MC stands up, and the puzzle game begins. Three puzzles each give a memory fragment (a piece of glass).
3. **The endgame**: after the 3rd fragment an unnameable shadow with red eyes catches the MC, who has to run through a house whose doors lead to the wrong places. The last door ends the chase, and **that night** plays in the living room: a knock, Papa opens the front door, another shadow with a blue eye stands there, a shot, and Papa falls in his blood. The MC comes to in the **emptied living room**: only the table, the empty photo frame on it, the 4th fragment by the front door, every door locked. When the photo is whole, the front door opens on the boss: the giant shadow, in a tangled mix of every room, where the MC gives back the three things (photo, slippers, clipping) one by one. Then it shrinks into the MC's own shadow and **tells what Papa said** (the papers are in the safe) and what really happened; the scene after the shot plays (a gun put in Papa's hand, something pushed into the sofa, a phone call), and the MC wakes in the Present, remembering. **A key falls** in the living room; it opens Papa's office (the east door), where the **safe** opens with E and gives the **papers**. **A phone call** warns that they are watching and that the MC's mother will pay if the papers get out. Then the front door offers **two choices**: leave the truth behind (the **outside of the apartment**, where the mother is waiting) or let it out (a **newspaper** circled in red pen: the truth about the father as the headline, and below it the news that the mother is dead). Each ends back at the title menu.

**Before adding or changing anything read `docs/RULES.md`** (all code is Java, simplify the code, use the 5 pillars of OOP and DSA, and where every one of them is in the code).

## Docs
| File | What is in it |
|---|---|
| `docs/RULES.md` | the rules for every change + where every OOP pillar and DSA is in the code + the change log |
| `docs/GAME.md` | the whole game in order: the start and the tutorial, the prologue, the parents' remnants, the Past's puzzles, the bag, the shadows, the notebook and objectives, the chase, that night, the boss, the script and its story hooks, the way home and the endings |
| `docs/ART_AND_SOUND.md` | the pixel-art rules and the 32-colour palette, then the checklist of sounds, how `tools/MakeSounds` makes them and how `game/Sound` plays them |

## Run (needs a JDK)
Double-click `run.bat` (Windows). By hand, from this folder:
```
javac -d out src/game/*.java src/game/*/*.java src/game/*/*/*.java
java -cp out game.Main
java -Djava.awt.headless=true -cp out game.test.PuzzleTest    # no window: checks every puzzle, the prologue and the endgame
java -Djava.awt.headless=true -cp out game.test.ConsoleDemo   # no window: checks every door link of the Past house
```
Always run from this folder: the art is loaded from `res/` (pictures in `res/images/<area>/`, sounds in `res/sound/`, the script in `res/script/`). `out/` is made by the build and can be deleted at any time.

**Art tools** (also Java, `src/tools/`): `javac -d out src/tools/*.java`, then `java -cp out tools.MakeStoryArt` (or another `Make*Art`; `MakeEndgameArt` after the others; `MakeLivedInArt <ref_dir>` needs the original art pack, whose folder you pass in). `java -Djava.awt.headless=true -cp out tools.ToolsCheck` checks they still build the shipped art. `java -cp out tools.MakeSounds` makes the missing sounds (`--dry` lists them and their cost; see `docs/ART_AND_SOUND.md`).

**Controls:** arrows / WASD move, at the same speed along a diagonal (**Shift** sprints in the chase), **E / Space / Enter** use, **1-5** or click a bag slot to select, **Q** (next to WASD; **N** works too) open / close the notebook (the objectives are kept there, done steps ticked and crossed out, a finished room marked COMPLETE, and the clues found; the goal line on the side of the screen always shows the current one, its clue once the room is done, and a hint after 90 s without progress), **mouse over a bag slot** says what the item is and what it is for, **Left / Right** (or **Tab**) turn the notebook to another room's bookmark, **Up / Down** scroll it, **Esc** put away, **B** back, **T** route target.

**Save points:** the game saves itself (to `save.txt` next to the game) each time the story moves on: every step done in the Past, each chase round, the emptied living room, each boss phase, and waking in the Present. When a save exists the title menu shows **CONTINUE** (go on from the last save point), **NEW GAME** and **QUIT**. Delete `save.txt` to start clean.

**Test shortcuts** (off in a normal game: start it with `java -Ddebug=true -cp out game.Main`; the tests turn them on): **F9** the chase, **F10** the emptied living room, **F11** the boss, **F12** the Present just after waking (the key is about to fall).

## Files
```
Tuktok/
  README.md                 this file
  CLAUDE.md                 short working rules for Claude Code
  run.bat                   compile + play (Windows)
  .gitignore                out/, .history/
  docs/                     RULES, GAME, ART_AND_SOUND (see "Docs")
  src/
    game/                   the game (Java, Swing)
      Main.java             builds the Present world and the Past world, opens the window ("TUKTOK")
      Images.java           the one place that reads a picture from disk
      Sound.java            the one place that plays a sound (res/sound/; a missing file plays nothing)
      engine/               GamePanel.java draws the frame; GameFlow.java: title menu -> siren scene -> the game; Session.java runs the play (with ClueTracker, FragmentDelivery, HintTimer and GameFacts doing its small jobs, PastReplay replaying a saved Past); SaveGame.java is a save point (save.txt)
      entity/               what stands in a room: Entity (parent), Drawable, Player; Shadow (hunts the MC in the chase); Remnant (a faint memory of a parent in a Past room; it fades away when the MC comes near); Actor (Papa, the stranger and the mother in the scenes)
      world/                the house as a graph: Room, World, Door (+ ShadowDoor: a door smothered by a shadow), Hotspot, Direction
      rooms/                PresentLivingRoom, PresentFathersOffice (the Present); LivingRoom, Bathroom, Kitchen, FathersOffice, MCBedroom (the Past house); EmptyLivingRoom (the living room after that night); TangledRoom (the boss room)
      story/                Chase (the shadow chase; ChaseHouse the scrambled doors, FallingFurniture, Stamina, ChaseArt), ControlsCard (the controls overlay after the opening scene), Tutorial (the Run card in the chase), Objectives (the objective of each room, kept in the notebook, and its clue), Keepsake (a thing that reminds the MC of their father's death), Script (reads every line from res/script/script.txt)
        scenes/             SirenIntro (the siren scene after Play), Prologue (the Present and the collapse), ThatNight (the knock and the shot, and the scene after it), Aftermath (the key, the safe, the call), Ending (the two endings)
        boss/               BossFight (+ BossPhase: CameraPhase, FloorPhase, WindPhase, the three phases of the boss; Whisper, the parents' hints)
      puzzle/               the puzzle rules (no drawing); dots/ (the peg board), radio/ (the radio and the painting); a parent and its small subclasses share one file (e.g. Move.java holds RotateCW and RotateCCW)
      ui/                   TitleScreen (the menu), Input (the keys and mouse), Screen (the sizes), Icons (the item pictures)
        views/              the puzzle screens (View, and one per puzzle: MirrorView, WaterPuzzleView, SafeView, PegPuzzleView, RadioView, PaintingView, PaperView, PictureView), their backdrops (Backdrop), their message and dragged item (Note, HeldItem)
        hud/                what is drawn over the game: the bag (InventoryPanel) and the notebook (NotebookPanel), the labels beside it (Tag, with InUseTag and NotesTag inside it), the objective banner, the goal line (GoalLine), the dialogue box (DialogueBox), the front door's choice (ChoiceBox), the hearts and hit effects (Hurt)
        fx/                 the palette (Pal) and the drawing helpers (Fx), the effects (FragmentFx, NightmareFx, ShadowVeil, Lantern)
      test/                 PuzzleTest, ConsoleDemo (no window)
    tools/                  Java art generators (package tools)
      MakeStoryArt.java       -> res/images/story/
      MakePuzzleArt.java      -> res/images/items/, res/images/ui/
      MakeEndgameArt.java     -> res/images/endgame/ (run after the others: it cuts from their art)
      MakeTitleArt.java       -> res/images/title/ (the menu's door art)
      MakeEndingArt.java      -> res/images/ending/ (the apartment, outside)
      MakeLivedInArt.java     -> res/images/past/ (from res/images/present/ and the original art pack)
      MakeRemnantArt.java     -> res/images/npc/ (the parents' remnant poses, cut from their walk sheets)
      MakeSounds.java         -> res/sound/ (with the ElevenLabs API; needs ELEVENLABS_API_KEY; ElevenLabs.java talks to it)
      Occluders.java          the depth layers (used by MakeLivedInArt)
      ArtTool, Img, Canvas, Palette, PyRandom, Json   the shared parts (a tool, a picture, a sprite canvas, the colours, the seeded random numbers, a JSON reader)
      ToolsCheck.java         no-window test: rebuilds the art in a temp folder and checks it equals res/
  res/                      everything the game loads
    present/, past/         room art (+ _over depth layers: .png and .txt)
    player/mc.png           the MC walk sheet
    npc/                    the parents' walk sheets + the remnant poses cut from them
    story/                  headache walk, collapse / stand-up frames, the three things (photo, slippers, clipping)
    script/script.txt       every line the MC, Mama and Papa say (ID | Speaker | Line | When | Next); written by hand
    items/, ui/             puzzle items, mirror pictures, notebook
    endgame/                the shadow, the boss, the MC's own shadow, falling furniture, the emptied living room + tangled room art, photo pieces
    title/                  the menu: the door with TUKTOK gouged into it (+ a copy with the peephole's eye shut)
    ending/                 the apartment building at dusk (the first ending)
    sound/                  the sound effects (.wav, made by MakeSounds); music/ = the loops
```

**Sounds** are made with [ElevenLabs](https://elevenlabs.io) sound effects (the loops too). On the free plan they may not be used commercially and must be credited.

## Where the rest is written
- **The shadows over doors and the kitchen table:** `docs/GAME.md`, Part 2, "The shadows".
- **The parents' remnants:** `docs/GAME.md`, Part 1, "The parents in the Past".
- **The notebook and objectives:** `docs/GAME.md`, Part 2, "Notebook and objectives".
- **Depth sorting and where each structure is used:** `docs/RULES.md`, the DSA tables.

## Not done yet (on purpose)
All the gameplay is in, from the front door to the boss, and the story up to the two endings. Still **placeholders**: the three things, the photo in the frame, and every line (each new one is marked DRAFT in `res/script/script.txt`; see the story hooks in `docs/GAME.md`). Every sound in `docs/ART_AND_SOUND.md` is played (`game/Sound`) and made (`res/sound/`, by `tools/MakeSounds`). The story from the safe onward is the ending stretch: the rest (what comes after the choice) is still to come.
