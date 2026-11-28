# Tuktok (KnockKnock)

A 2D top-down psychological horror / puzzle game in Java (Swing + Java2D). No external libraries and no asset
files: all sprites are drawn in code and all sound is synthesised at runtime. The only data files are the game's
text, in English and Tagalog (`src/tuktok/text/`), which are packed into the jar.

## Run it
Requires Java 11 or newer.

    java -jar Tuktok.jar          (or ./run.sh, or run.bat on Windows)

To rebuild from source (needs a JDK): `./build.sh` (or `build.bat`). The scripts compile with `--release 11`, so the
jar still runs on Java 11 even when built with a newer JDK, and they pack the text files into the jar.
To verify the logic headlessly: `java -cp Tuktok.jar tuktok.SelfTest`

## Controls
| Key | Action |
|---|---|
| Arrows / WASD | Move |
| Shift | Run (needed in the chase; loud in the storeroom) |
| E / Space / Enter | Interact, advance text, pick / swap in puzzles, knock in Papa's knock |
| Tab or J | Journal: Goal, Clues, Memories, Items tabs. Left/Right switch tabs; Up/Down (hold to repeat), PageUp/PageDown, Home/End or the mouse wheel scroll. Works inside puzzles too (opens on Clues) |
| H | Hint. Press again for a more direct hint (where to go, then what to look at, then what to do) |
| L | Listen: a knock answers from the direction of what you need next, and a ring marks where it came from |
| Esc | Pause (which has Options) / close a puzzle |
| M | Mute |
| F11 | Fullscreen on/off |
| F3 | Debug overlay: Trauma's A* path, the tiles it avoids, and the room graph with the BFS route |

Move, interact, run, journal, hint and listen can be rebound in Options > Controls. The arrow keys, Space, Enter, J and
Esc always keep working, so the game can never become unplayable.

Nothing sits at the top of the screen. When your goal changes, a tiny "Goal updated [Tab]" note fades in at the bottom-left corner for a few seconds; the full goal, a route hint and the hints you have asked for are always in the Journal (Tab).

The game autosaves after each puzzle and memory. "Continue" on the title screen shows a short "Previously..." recap, then resumes from the last save.

## The game
**Structure.** The game opens in the *present*: you, as an adult, return to your abandoned childhood house. The rooms are
cold, dusty and covered in sheets, with creaking floors, flickering lamps, whispers and far-off knocking. This
prologue doubles as the tutorial (move, run, examine, pick things up, open the journal). Turning over a cracked
family photograph in your old room triggers the trauma: the house dissolves into the *past*, the warm house from
when you lived there, and you are a child again. The main gameplay happens there. After the boss you return to the
present-day house, now sunlit, with the sheets pulled off, and you can walk through it before the ending.

Chapters (after the prologue): the forgotten bedroom (photo puzzle), whispers in the living room (clock + cassette), father's
office (journals, logbook, password, a distorted room, and an optional storeroom), the endless hallway (an order-sensitive
puzzle and Papa's knock), the chase through the house (A* pursuit, locked door, collapsing floor), memory reconstruction (put six
fragments in the order they happened), the non-violent boss fight, and the final choice.

**The official story, and what contradicts it.** Some optional things contradict what the police said: Mama's
voicemail on the old answering machine, a newspaper clipping printed hours *before* the knock, the precinct's receipt
for Papa's belongings (his rosary was "recovered from the deceased's right hand", the hand the newspaper says held a
gun), a radio news report, and Papa's payslip in the storeroom. They change how the endings read.

**Rooms remember.** Solved rooms look different when you come back: the rebuilt family photograph hangs in the
hallway, the crooked pictures straighten, the lamps come back on once the clock runs again, and each room is lit more
warmly as it is put right.

## Puzzles (randomised every new game)
Each new game rolls its own seed (saved with the game), so the details change between playthroughs:
- **Where things are hidden:** the photo pieces, cassette strips, clock hand and logbook pages are scattered among
  five or six hiding places each, and not every place holds something.
- **What the puzzles ask for:** the time on the clock (it is the time of the knock), the computer password (either
  the family date or the time of the knock) and the rhythm of Papa's knock change per game.
- **Text puzzles show only the situation, and the clues need thinking.** The journal entries, tape snippets and
  logbook pages carry no dates or numbers. The documents that explain their order (Papa's desk note, Mama's pinned
  note, Papa's wall calendar) never list the order. They give a few relative statements instead ("the offer came
  after the stranger", "the call did not come first", "the copies came somewhere between the note and the call").
  The statements are generated per game, and exactly one order fits them (checked for 100 seeds in SelfTest).
- **The endless hallway** has five suspicious objects but Papa's saying names only three, in a random order.
- **Papa's knock:** the hiding-place closet only opens if you knock back Papa's rhythm. You hear it and see it as
  dots on a line, so it works without sound too. Only the gaps between knocks matter, and it gets more forgiving
  after a few misses.
- **The final puzzle is a jigsaw of the six memories.** All pieces have the same tab, and nothing glows until the whole
  order is right, so the answer has to be worked out. The clue is a page in Mama's handwriting folded in Papa's jacket
  (also generated relative statements). The memories' time labels ("Years before" ...) only appear in the Journal after
  the night is reconstructed. After 15 swaps, an assist marks memories that are already in place.

## Hints
H gives a hint ladder for the current goal: first where to go, then what to look at, then exactly what to do (the
last step names the answer for codes and orders). It starts again when the goal changes. If you stall for 90 seconds
the game offers the H key once.

## Options (title screen or pause menu)
Master, music, effects and ambience volume; text speed (slow, normal, fast, instant); **language** (English or
Tagalog); **sound captions**; screen shake on/off; **reduce flashing** (removes strobing, lightning flashes, lamp flicker
and rapid pulses, and dims screen flashes, for players sensitive to flashing lights); **boss attack patterns** (stripes
and "!" marks on attacks, so they never depend on colour alone); two assists; a **play timer**; **controls** (rebind
keys); fullscreen. The list scrolls and shows a one-line description of the selected option. Everything is saved to
`~/.tuktok/settings.properties`.

Assists (both default to 100%, the game as designed):
- **Boss speed** (100 / 85 / 70 / 55%): attacks come less often, warn for longer and rings expand more slowly, and
  Trauma moves more slowly. How long an attack stays dangerous is not stretched.
- **Hold-E time** (100 / 75 / 50 / 25%): how long the chase's key (2.4 s) and lock (1.8 s) take.

## Language
Every line of text lives in `src/tuktok/text/en.properties` and `tl.properties` (UTF-8, one `key = text` per line),
loaded by `tuktok.core.Text`. The code only uses stable keys, so the text can be proofread or translated without
touching Java. `{0}`, `{1}` are filled in by the game; `Name|text` makes Name the speaker. A line missing from the
Tagalog file falls back to English. **The Tagalog translation was machine-written and should be checked by a native
speaker.** Clues are saved as keys, so the Journal shows them in the current language; some room labels change after
returning to the title screen.

## The endings
At Papa's desk you choose what to do with the truth: reveal it, or keep it. A player who listened (at least three of
the four Echoes of Mama and Papa) and looked (at least three of the five optional truths above) is offered a third,
hidden choice: ask Mama what she wants and decide together. Every ending then varies with how you played: whether you
listened to the Echoes, whether you hid in a closet or only ran when the shadow came, and which truths you found. Each
ending has its own epilogue.

## The storeroom (optional, chapter 3)
Papa's storeroom opens off the hallway in chapter 3. Trauma walks a patrol between the shelves. Walk (running is loud),
keep out of its sight, hide in a closet if it comes for you, and bring back Papa's payslip; opening his box alerts it,
so then you run for the door. Being caught only puts you back at the door. It takes under a minute.
`tools/StealthSim.java` plays it with a scripted player: a careful walker escaped with the payslip from all 15 start
times; a careless sprinter was caught in 4 of 5.

## The chase
Besides running, two things in the chase need you to stand still, which is where you can be caught:
- the **key** in the pantry is stuck on a rusted hook: hold E for about 2.4 seconds to pry it loose;
- the **locked door** takes about 1.8 seconds of holding E to force.
While you stand still Trauma speeds up (it senses you), so time them: lose it first, or use a closet. Letting go of E
early drains your progress, and if Trauma reaches you the task is abandoned and you go back to the last checkpoint.
The Hold-E time assist shortens both.

## The boss
Three phases, all non-violent, and every attack is telegraphed and can be avoided by moving:
- **Pink rings** (circles): leave them before they fire.
- **Dark lines** (beams): a full-width bar, or a narrow aimed shot from Trauma towards where you stand. Sidestep.
- **Rings with a gap**: an expanding ring with one way through, facing roughly towards you. Run through the gap.
- Trauma's top speed is well below a sprint, so it can always be outrun; walking cannot do it.
- Phase 1 survives a timer of mixed attacks; phase 2 asks you to HOLD E beside three memories while Trauma chases you
  (it recoils when it touches you, and is thrown back when you finish one); phase 3 is carrying three memory pieces to
  the slot while knocks bring rings from the centre.
- Trauma talks during the fight without pausing it, and what it says follows the phase: denial, then bargaining,
  then pleading.
- Composure refills between phases, so a mistake in one never dooms the next. Being overwhelmed restarts only the current phase.
- Everything in the room is scattered over the whole arena (balanced top to bottom) and reshuffled each phase.
- `tools/BossSim.java` plays the fight with a simulated player at three skill levels. At the default speed it gives
  sprinting and dodging 80% wins, walking-only 57%, ignoring attacks 0% (the same as before these changes). With the
  boss-speed assist at 70%: 97% and 93%; at 55%: 100% and 100%. Ignoring attacks still loses.

## Music and sound
The score is adaptive and generated in code. Eight layers (pad, bass, music box, dark music box, strings, ticking clock,
driving percussion, and a major-key "hope" layer) share one key, one tempo and one loop length, so they always fit
together. The game picks a mood and an intensity and the layers crossfade over about two seconds:
warm music box and pad in the remembered house that gets tenser as the story goes on; a glimpse of Trauma makes it
spike; ticking and dark strings in the endless hallway, hiding place and the storeroom patrol; percussion and a driving bass in the chase
that grow as Trauma closes in; a stripped-down muffled mix while hiding; layered stems for each boss phase; and a
resolving C major in the ending. `music_preview.wav` is a two-minute walk through the moods; regenerate it with
`java -cp Tuktok.jar tuktok.core.MusicPreview music_preview.wav`. Volume sliders are in Options.

Sound effects are stereo and can come from a direction: far knocks, whispers and the listen-key knock are panned
towards where they happen. Before a distant knock the music, rain and drone fall almost silent for a moment.
The street is alive outside: a tricycle putters past, neighbours talk over the fence, and in the morning of the ending
a taho vendor calls. With **sound captions** on, every meaningful sound is captioned at the top of the screen, with its
direction ("[three knocks, far away, to the left]").

## Sound by area
Rain plays only in the present-day house, the title and the opening. The remembered house has the music box, the
occasional whisper and sounds from the street; the looping hall, hiding place, storeroom and chase have no rain or music; the calm ending
has the morning street. Creaks, far-off knocks and thunder are limited to the present-day house (knocks also in later memories).

## Hiding in the chase
Three closets in the chase map. Press E at one to hide. If Trauma is close it has seen you go in and will come for
you. If it is far away it searches near the closet for a few seconds, then wanders off. Wait until the game says it is
gone before coming out (E); coming out while it is still nearby gets you caught. Each closet only works once.

## Replay (after finishing once)
- **Chapter select** starts a new game at any chapter, the boss or the final choice, with everything before it done.
- **Memories** is a gallery of the six memory paintings, in the order they happened.
- The title shows the **endings found** (of three) and the **best time** of a full playthrough.
- The **play timer** (Options) shows the time played; the final time appears at the end of the credits.

## Content and local texture
A content notice comes before every new game (the story concerns a police "buy-bust" killing). The house is a Filipino
family home: Mama's Santo Niño altar with Papa's wooden rosary, the radio, the answering machine, a tricycle in the
street, the neighbours, a taho vendor in the morning.

## Test tools
`tools/` has three extra programs. Compile and run them against the jar:

    javac -cp Tuktok.jar -d tools_out tools/*.java
    java -cp Tuktok.jar:tools_out BossSim 30      (use ; instead of : on Windows)
    java -cp Tuktok.jar:tools_out Fuzz 5          (random input in every room, expects zero errors)
    java -cp Tuktok.jar:tools_out StealthSim      (the storeroom encounter, careful and careless)

BossSim takes `-DbossSpeed=0.7` to try the assist. Fuzz writes to the save folder; run it with
`-Duser.home=<some folder>` to keep your own save safe.

## Robustness
- Dialogue longer than three lines is split into pages, so text never spills out of its box; long notices wrap.
- The Journal is a scrollable document per tab, so long clues and memories can never overlap anything.
- Held keys are released when the window loses focus (no more walking off on their own).
- You can pause (Esc) and save-and-quit during the boss fight too.
- Starting scrambles of the arrange puzzles vary from game to game.
- A fuzz test throws random keystrokes and interactions at every room (update and drawing) and expects zero errors.
- Saves from earlier versions still load: missing values (play time, the new flags) start empty, and older clue
  sentences are shown as they were saved. A chapter 4 save now asks for Papa's knock at the closet.

## Atmosphere and gameplay extras
- **Echoes:** translucent memories of Mama and Papa drift through the remembered house. They flicker, and talk when you
  press E near them. Some of what they say is a hint for the puzzle in that room; listening to them changes the ending.
- **Trauma glimpses:** now and then a faint shape appears at the edge of a room, watches for a second, and is gone.
- **Sound:** a procedural, slightly out-of-tune music box plays only in the remembered house. The present-day house has
  only rain, a low drone, creaking boards, whispers and distant knocks.
- **Chase breath:** sprinting drains a breath bar; empty and you are forced to walk until it partly recovers.
- **Helpers:** faint twinkles mark things you can use when you are close, the listen key points the way, and the game offers the H hint key if you stall.

## Where the course concepts live

### OOP
| Concept | Where |
|---|---|
| Encapsulation | `GameState` (private collections, intent-named methods), `Room` (private tile grid and light rules), `Puzzle` (win/cancel state is private; subclasses call `win()`/`fail()`), immutable `Item` / `MemoryFragment`, `Trauma.path()` is a read-only view |
| Abstraction | abstract `Entity`, `Scene`, `Puzzle`, `Chapter`, `Hazard`; interfaces `Interactive` and `Context` (the story code only sees `Context`, never `PlayScene`) |
| Inheritance | `Entity > Actor > Player / Npc / Trauma`; `Entity > Prop > Inspectable / Searchable / Station / DoorWay / Barrier / AnimatedProp / HideSpot`; `Puzzle > ArrangePuzzle / ClockPuzzle / CodePuzzle / JigsawPuzzle / RhythmPuzzle`; `Hazard > CircleHazard / BeamHazard / AimedBeamHazard / RingHazard`; `Chapter > Ch0..Ch7`; `Scene > 12 scenes` |
| Polymorphism | one call, many behaviours: `Interactive.interact()` (door vs puzzle vs pickup), `Prop.isGoal()` (a station is a goal until solved, a hiding place while it holds something), `Scene.update/render`, `Puzzle.step/body`, `Hazard.hits`, `Chapter.evaluate/hints` |
| Composition (the commonly taught 5th) | `Room` owns entities, `PlayScene` owns a `DialogueBox`/`Player`/`Story`, `Game` owns the scene stack, `Actor` owns a `SpriteSet`, palette-swapped characters from one `CharacterFactory` |

### Data structures and algorithms (`tuktok/ds`, all hand-written)
| Structure / algorithm | Used for |
|---|---|
| `LinkedStack` | the scene stack (title, play, journal, pause, options, controls overlays) |
| `CircularQueue` | dialogue lines, the hallway puzzle's expected order, toast messages, every BFS |
| `MinHeap` (priority queue) | A* open set |
| `Pathfinder.aStar` | Trauma hunting the player in the chase, the storeroom patrol, the boss; drawn live by the F3 overlay |
| BFS (`Pathfinder.reachable`, `RoomGraph.route`) | route hints and the listen key (which door leads towards the goal); level validation and item reachability (100 seeds) in `SelfTest` |
| `RoomGraph` (adjacency list graph) | house layout, drawn by the F3 overlay |
| `MergeSort` | computes the correct order of puzzle pieces / the chronological order of memories (also for the hint ladder and the gallery) |
| `BinarySearch` | where each piece belongs: assist marks in the arrange puzzles and the jigsaw, and the jigsaw's win check |
| Backtracking search (`story/Facts`) | tries every order of the events to prove a clue document allows exactly one (generation and SelfTest) |
| `Comparable` | memory fragments sort by when they happened, not when they were found |
| 2D arrays | tile map and the walkability grid for pathfinding |
| `HashMap` / `HashSet` / `LinkedHashMap` / `ArrayList` / `Properties` | story flags, inventory, sprite registry, entity lists, text and settings files |

## Sprites
Characters (adult and child versions) use a 4-frame walk cycle (step, passing pose with body bob, step, passing) in four directions, and
three characters share one palette-driven generator. Trauma is an 8-frame seamless loop. Everything is generated by `tuktok/gfx/SpriteFactory` and `CharacterFactory`. The `sprites/` folder contains all
of them as PNGs (4x scale) plus `sprite_sheet.png`; regenerate with
`java -cp Tuktok.jar tuktok.gfx.SpriteExporter sprites`.

## Project layout
    src/tuktok/Main.java            entry point
    core/    Game loop, Input, Keys (rebinding), Audio, Captions, Text, Settings, Scene, Fx helpers
    ds/      the data structures and algorithms
    gfx/     sprite generation and registry
    model/   GameState, items, memory fragments, saving, Progress (endings and best time)
    world/   Entity, Room, Actor, Player, Trauma, props, interactables
    puzzle/  Puzzle + five puzzle types
    story/   Chapters, WorldBuilder (all rooms), cutscene scripts, PuzzleKit + Facts (generated clues), Clues, Endings, ChapterStart
    scene/   Title, Play, Boss, Cutscene, Memory flash, Journal, Pause, Options, Controls, Recap, Chapter select, Memories, dialogue UI
    boss/    Hazard classes
    text/    en.properties and tl.properties: every line of text
    SelfTest.java                   headless verification (712 checks, including 12 full playthroughs with different random seeds)
