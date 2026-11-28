# Tuktok (KnockKnock)

A 2D top-down psychological horror / puzzle game in Java (Swing + Java2D). No external libraries and no asset
files: all sprites are drawn in code and all sound is synthesised at runtime.

## Run it
Requires Java 11 or newer.

    java -jar Tuktok.jar          (or ./run.sh, or run.bat on Windows)

To rebuild from source (needs a JDK): `./build.sh` (or `build.bat`).
To verify the logic headlessly: `java -cp Tuktok.jar tuktok.SelfTest`

## Controls
| Key | Action |
|---|---|
| Arrows / WASD | Move |
| Shift | Run (needed in the chase) |
| E / Space / Enter | Interact, advance text, pick / swap in puzzles |
| Tab or J | Journal: Goal, Clues, Memories, Items tabs. Left/Right switch tabs; Up/Down (hold to repeat), PageUp/PageDown, Home/End or the mouse wheel scroll |
| Esc | Pause (which has Options) / close a puzzle |
| H | Hint (a nudge for the current goal) |
| M | Mute |
| F11 | Fullscreen on/off |

Nothing sits at the top of the screen. When your goal changes, a tiny "Goal updated [Tab]" note fades in at the bottom-left corner for a few seconds; the full goal and a route hint are always in the Journal (Tab), and H gives a hint.

The game autosaves after each puzzle and memory. "Continue" on the title screen resumes from the last save.

## The game
**Structure.** The game opens in the *present*: you, as an adult, return to your abandoned childhood house. The rooms are
cold, dusty and covered in sheets, with creaking floors, flickering lamps, whispers and far-off knocking. This
prologue doubles as the tutorial (move, run, examine, pick things up, open the journal). Turning over a cracked
family photograph in your old room triggers the trauma: the house dissolves into the *past*, the warm house from
when you lived there, and you are a child again. The main gameplay happens there. After the boss you return to the
present-day house for the ending.

Chapters (after the prologue): the forgotten bedroom (photo puzzle), whispers in the living room (clock + cassette), father's
office (journals, logbook, password, a distorted room), the endless hallway (an order-sensitive puzzle), the
chase through the house (A* pursuit, locked door, collapsing floor), memory reconstruction (sort six fragments
chronologically), the non-violent boss fight, and a final two-way choice.

## Puzzles (randomised every new game)
Each new game rolls its own seed (saved with the game), so the details change between playthroughs:
- **Where things are hidden:** the photo pieces, cassette strips, clock hand and logbook pages are scattered among
  five or six hiding places each, and not every place holds something.
- **What the puzzles ask for:** the time on the clock (it is the time of the knock) and the computer password
  (either the family date or the time of the knock) change per game.
- **Text puzzles show only the situation.** The journal entries, tape snippets and logbook pages carry no dates or
  numbers. How to order them is written in a document you find elsewhere: Papa's desk note (journals), Mama's pinned
  note in the living room (tape), and Papa's wall calendar in the office (logbook). The documents are also kept in
  the Journal's Clues tab.
- **The endless hallway** has five suspicious objects but Papa's saying names only three, in a random order.
- **The final puzzle is a jigsaw:** the six memories are interlocking pieces with shaped tabs and notches. Pieces only
  snap together (and glow) when their shapes fit, and the chain is complete when every joint fits.

## Options (title screen or pause menu)
Master, music, effects and ambience volume; text speed (slow, normal, fast, instant); screen shake on/off;
**reduce flashing** (removes strobing, lightning flashes, lamp flicker and rapid pulses, and dims screen flashes,
for players sensitive to flashing lights); fullscreen. Everything is saved to `~/.tuktok/settings.properties`.

## The chase
Besides running, two things in the chase need you to stand still, which is where you can be caught:
- the **key** in the pantry is stuck on a rusted hook: hold E for about 2.4 seconds to pry it loose;
- the **locked door** takes about 1.8 seconds of holding E to force.
While you stand still Trauma speeds up (it senses you), so time them: lose it first, or use a closet. Letting go of E
early drains your progress, and if Trauma reaches you the task is abandoned and you go back to the last checkpoint.

## The boss
Three phases, all non-violent, and every attack is telegraphed and can be avoided by moving:
- **Pink rings** (circles): leave them before they fire.
- **Dark lines** (beams): a full-width bar, or a narrow aimed shot from Trauma towards where you stand. Sidestep.
- **Rings with a gap**: an expanding ring with one way through, facing roughly towards you. Run through the gap.
- Trauma's top speed is well below a sprint, so it can always be outrun; walking cannot do it.
- Phase 1 survives a timer of mixed attacks; phase 2 asks you to HOLD E beside three memories while Trauma chases you
  (it recoils when it touches you, and is thrown back when you finish one); phase 3 is carrying three memory pieces to
  the slot while knocks bring rings from the centre.
- Composure refills between phases, so a mistake in one never dooms the next. Being overwhelmed restarts only the current phase.
- Everything in the room is scattered over the whole arena (balanced top to bottom) and reshuffled each phase.
- `tools/BossSim.java` plays the fight with a simulated player at three skill levels. In the final build it gave:
  sprinting and dodging 80% wins, walking-only 57%, ignoring attacks 0%.

## Music
The score is adaptive and generated in code. Eight layers (pad, bass, music box, dark music box, strings, ticking clock,
driving percussion, and a major-key "hope" layer) share one key, one tempo and one loop length, so they always fit
together. The game picks a mood and an intensity and the layers crossfade over about two seconds:
warm music box and pad in the remembered house that gets tenser as the story goes on; a glimpse of Trauma makes it
spike; ticking and dark strings in the endless hallway and hiding place; percussion and a driving bass in the chase
that grow as Trauma closes in; a stripped-down muffled mix while hiding; layered stems for each boss phase; and a
resolving C major in the ending. `music_preview.wav` is a two-minute walk through the moods; regenerate it with
`java -cp Tuktok.jar tuktok.core.MusicPreview music_preview.wav`. Volume sliders are in Options.

## Hiding in the chase
Three closets in the chase map. Press E at one to hide. If Trauma is close it has seen you go in and will come for
you. If it is far away it searches near the closet for a few seconds, then wanders off. Wait until the game says it is
gone before coming out (E); coming out while it is still nearby gets you caught. Each closet only works once.

## Test tools
`tools/` has two extra programs. Compile and run them against the jar:

    javac -cp Tuktok.jar -d tools_out tools/*.java
    java -cp Tuktok.jar:tools_out BossSim 30      (use ; instead of : on Windows)
    java -cp Tuktok.jar:tools_out Fuzz 5          (random input in every room, expects zero errors)

## Robustness
- Dialogue longer than three lines is split into pages, so text never spills out of its box.
- The Journal is a scrollable document per tab, so long clues and memories can never overlap anything.
- Held keys are released when the window loses focus (no more walking off on their own).
- You can pause (Esc) and save-and-quit during the boss fight too.
- Starting scrambles of the arrange puzzles vary from game to game.
- A fuzz test throws random keystrokes and interactions at every room (update and drawing) and expects zero errors.

## Sound by area
Rain plays only in the present-day house, the title and the opening. The remembered house has just the music box
and the occasional whisper; the looping hall, hiding place and chase have no rain or music; the calm ending is nearly
silent. Creaks, far-off knocks and thunder are limited to the present-day house (knocks also in later memories).

## Atmosphere and gameplay extras
- **Echoes:** translucent memories of Mama and Papa drift through the remembered house. They flicker, and talk when you
  press E near them. Some of what they say is a hint for the puzzle in that room.
- **Trauma glimpses:** now and then a faint shape appears at the edge of a room, watches for a second, and is gone.
- **Sound:** a procedural, slightly out-of-tune music box plays only in the remembered house. The present-day house has
  only rain, a low drone, creaking boards, whispers and distant knocks.
- **Chase breath:** sprinting drains a breath bar; empty and you are forced to walk until it partly recovers.
- **Helpers:** faint twinkles mark things you can use when you are close, and the game offers the H hint key if you stall.

## Where the course concepts live

### OOP
| Concept | Where |
|---|---|
| Encapsulation | `GameState` (private collections, intent-named methods), `Room` (private tile grid), `Puzzle` (win/cancel state is private; subclasses call `win()`/`fail()`), immutable `Item` / `MemoryFragment` |
| Abstraction | abstract `Entity`, `Scene`, `Puzzle`, `Chapter`, `Hazard`; interfaces `Interactive` and `Context` (the story code only sees `Context`, never `PlayScene`) |
| Inheritance | `Entity > Actor > Player / Npc / Trauma`; `Entity > Prop > Inspectable / Searchable / Station / DoorWay / Barrier / AnimatedProp`; `Puzzle > ArrangePuzzle / ClockPuzzle / CodePuzzle`; `Hazard > CircleHazard / BeamHazard`; `Chapter > Ch1..Ch7`; `Scene > 7 scenes` |
| Polymorphism | one call, many behaviours: `Interactive.interact()` (door vs puzzle vs pickup), `Scene.update/render`, `Puzzle.step/body`, `Hazard.hits`, `Chapter.evaluate` |
| Composition (the commonly taught 5th) | `Room` owns entities, `PlayScene` owns a `DialogueBox`/`Player`/`Story`, `Game` owns the scene stack, `Actor` owns a `SpriteSet`, palette-swapped characters from one `CharacterFactory` |

### Data structures and algorithms (`tuktok/ds`, all hand-written)
| Structure / algorithm | Used for |
|---|---|
| `LinkedStack` | the scene stack (title, play, journal and pause overlays) |
| `CircularQueue` | dialogue lines, the hallway puzzle's expected order, toast messages, every BFS |
| `MinHeap` (priority queue) | A* open set |
| `Pathfinder.aStar` | Trauma hunting the player through the chase map |
| BFS (`Pathfinder.reachable`, `RoomGraph.route`) | HUD route hints between rooms; level validation in `SelfTest` |
| `RoomGraph` (adjacency list graph) | house layout |
| `MergeSort` | computes the correct order of puzzle pieces / the chronological order of memories |
| `BinarySearch` | marks pieces already in the right place (assist) |
| `Comparable` | memory fragments sort by when they happened, not when they were found |
| 2D arrays | tile map and the walkability grid for pathfinding |
| `HashMap` / `HashSet` / `LinkedHashMap` / `ArrayList` | story flags, inventory, sprite registry, entity lists |

## Sprites
Characters (adult and child versions) use a 4-frame walk cycle (step, passing pose with body bob, step, passing) in four directions, and
three characters share one palette-driven generator. Trauma is an 8-frame seamless loop. Everything is generated by `tuktok/gfx/SpriteFactory` and `CharacterFactory`. The `sprites/` folder contains all
of them as PNGs (4x scale) plus `sprite_sheet.png`; regenerate with
`java -cp Tuktok.jar tuktok.gfx.SpriteExporter sprites`.

## Project layout
    src/tuktok/Main.java            entry point
    core/    Game loop, Input, Audio, Scene, Fx helpers
    ds/      the data structures and algorithms
    gfx/     sprite generation and registry
    model/   GameState, items, memory fragments, saving
    world/   Entity, Room, Actor, Player, Trauma, props, interactables
    puzzle/  Puzzle + three puzzle types
    story/   Chapters, WorldBuilder (all rooms), cutscene scripts
    scene/   Title, Play, Boss, Cutscene, Memory flash, Journal, Pause, dialogue UI
    boss/    Hazard classes
    SelfTest.java                   headless verification (614 checks, including 12 full playthroughs with different random seeds)
