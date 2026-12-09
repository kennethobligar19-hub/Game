> **Notice:** the first story was replaced (what is left of it is in `old_story/`). Rows and change-log entries about the title menu, the Present, saves, the siren scene, the keepsakes and the old endings are history. The rules, and the rows about the engine, the puzzles, the new story, the chase and the boss, still apply.

# Rules for every change to the code (read this before adding anything)

Every time something is added or changed (a room, a puzzle, a character, an effect, a story step, a tool):

1. **All code is Java.** The game, the tests and the tools (the art generators in `src/tools/`) are all written in Java: no Python and no other language, and no script that needs one. A new tool is a class in `src/tools/` that `extends ArtTool`. If you meet code in another language, convert it to Java in the same change (and delete the old file once the Java one gives the same result).
2. **Simplify the code if possible.** Prefer the shorter, plainer way. One copy of anything (no copy-paste: share a constant or a method), `import` instead of long `java.util.X` names, small methods, short comments that say *why*. If a change lets old code get simpler, simplify it in the same change.
3. **Use the 5 pillars of OOP** in what you add: **Encapsulation** (private fields, ask through methods), **Abstraction** (an interface or abstract class says *what*, not *how*), **Inheritance** (a new kind of thing extends the class it is a kind of), **Polymorphism** (the same call, a different behaviour per class), **Composition** (a class HAS other objects).
4. **Use an aspect of data structures and algorithms (DSA)** in what you add: pick the structure that fits (list, map, set, queue, stack, priority queue, array table, graph) or the algorithm (BFS, sorting, a cache, bit encoding).
5. **Write it down.** Put a line like `INHERITANCE: ...` or `DSA: ...` in the class comment, and add the new place to the tables below. The tables must always list *every* use.
6. **Test it.** Run `game.test.PuzzleTest` and `game.test.ConsoleDemo` (`src/game/test/`, commands in the README), and `tools.ToolsCheck` when you touch a tool, and add a check when the thing can be checked without a window.

Checklist when you add something: *Is it Java? Is it simpler? Which pillars does it use, and where is that written? Which DSA does it use, and where is that written? Are the tables below updated?*

---

# Where the 5 pillars of OOP are (every one)

## 1. Encapsulation (private data, access through methods)
| Where | What is hidden |
|---|---|
| `story/Cutscene`, `story/Shot` | the shots still to play, the clock, the cast and the screen effects are private; `engine/Session` only asks what `story/Scene` offers |
| `story/LookAround` | which of the three things have been looked at, and how dark the room has got, are private |
| `world/Room.Look` | a room's three looks (Present, Past, memory), each a picture with its depth layer; outside code only calls `setPast`, `setMemory`, `faded` |
| `story/Story` | which memories have played and the pause before the next are private; `Session` calls `update()`, `waiting()` |
| `story/Stage` | holds the world, the player and the dialogue box for a scene; a scene reaches nothing else of `Session` |
| `entity/Entity` | `x, y, w, h` private; `getX/getY/getBounds`, `setPosition` is protected |
| `entity/Remnant` | sprite, fade state and sort line private; the room only calls `draw()` and `compareTo()` |
| `world/Room` | the lists (solids, doors, hotspots, props, occluders, temp solids, remnants) are private; callers ask `isBlocked`, `doorTouching`, `hotspotNear`; getters return copies |
| `world/World` | `rooms`, `history`, `current` private; `getHistory()` returns a copy; moves only through `travel`, `goBack`, `enterAt` |
| `world/Hotspot` | area, reach, sprite private; `near()`, `distanceTo()`, `contains()` |
| `world/Door` | target, spawn point, lock state private (`lockedWith`, `isLocked`, `oneWay`) |
| `world/ShadowDoor` | when the shadow was driven off is private; the room only calls `draw()`, the rules only ask `usesUpItem()` / `unlockedMessage()` |
| `ui/fx/ShadowVeil` | keeps no state: it is a pure function of the rectangle, the time and the fade, so nothing can be left half-drawn |
| `puzzle/Interactions` (table shadow) | `tableFreedAt` private; the scene asks `hasShadow`, `shadowed`, `shadowLiftedAt` |
| `story/Keepsake` | fixed once made; whether it was seen is kept by `Prologue` |
| `puzzle/Item` | every field is final (id, name, icon, description, clue); a fragment gets its number through `named()`, never by changing an item |
| `story/boss/Whisper` | the line, the turn and the timers are private; `story/boss/BossFight` calls `phase()`, `nudge()`, `tick()`, `draw()`; the test reads `BossFight.whisper()` |
| `story/Script` | the table of lines is private and read once; callers get immutable `Line` objects by ID (`line`, `text`, `beat`, `ids`) |
| `ui/hud/DialogueBox` | the line on screen, the lines still to come and the typing timers are private; `Session` calls `show()`, `clue()`, `tick()`, `skip()`, `draw()`; the tests read `text()`, `speaker()`, `typing()`, `idle()` |
| `engine/ClueTracker` | the set of items already clued is private (`Session` only calls `update`) |
| `story/Objectives` | the objective table, the set of announced rooms, the facts reached, the clues per room and the phase are private; `engine/Session` calls `firstVisit()`, `phase()`, `learn()`, `current()`, `hint()`, `clue()`, the notebook calls `pages()`, `tabbed()`, `done()`, `current()`, `hints()`, `finished()`, `clue()` |
| `ui/hud/ObjectiveBanner` | the room, the question and the seconds left are private; `engine/Session` calls `show()`, `tick()` and `draw()` |
| `ui/hud/GoalLine` | the lines shown, how long ago they changed and how far it has stepped aside are private; `engine/Session` calls `tick()` and `draw(g, main, sub, hint, him, left)`, and the chase, the boss and the objectives only say what the goal is (`goal()`, `current()`) |
| `ui/fx/NightmareFx` | timing and noise state private; `engine/GamePanel` only calls `tick()`, `setIntensity()` and `apply()` |
| `ui/fx/Lantern` | the mask cache is private; `story/Chase` only calls `draw()` |
| `story/Chase`, `story/boss/BossFight` | the round, the phase, the timers, the extra doors, the scrambled pairing, the shards, the drop spots, the stamina and the shadow's lunge state are private; `engine/Session` calls `steer()` and asks `playerSpeed()`, `sprinting()`, `shakeX()`, `flash()`, `blinkedOut()`, `mayStep()`, `chaseRound()` |
| `story/boss/CameraPhase`, `FloorPhase`, `WindPhase` | package-private classes; the frame and charge / the tile grid / the pieces, wind and sweep are private; `BossFight` only calls `reset()`, `update()`, the two draws and `dropped()`; the phases reach the fight only through package-private `hit()`, `hurt()`, `carryAll()`; tests read through `BossFight` (`cameraCharge()`, `tileFallen()`, `piecesHeld()`, `windX()` ...) |
| `ui/hud/Hurt` | the hearts, the safe time after a hit and the shake / flash timers are private; the scene calls `hit()`, `tick()`, `refill()`, the game panel asks `shakeX()`, `flash()`, `blinkedOut()` |
| `entity/Shadow` | the path, the speed and its left-over bank, the warning flag are private; `Chase` calls `chase()`, `dash()`, `setSpeed()`, `setWarning()`, `halt()` |
| `puzzle/Inventory` | items, notes, selection, scroll private; `add`, `has`, `select`, `ensureVisible` |
| `puzzle/Fragments` | `earned[]` private; `newlyEarned`, `nextNumber` |
| `puzzle/WaterPuzzle` | `level[]`, `started`, `solved` private; `pour()` is the only way to change it |
| `puzzle/dots/GameObject.Peg` | colour private; `getColor/setColor` |
| `puzzle/dots/Dot` | `y` and column private |
| `puzzle/dots/Board`, `GameObject.Hub` | pegs, hubs and rings private; `rotateClockwise/CounterClockwise`, `encode/decode` |
| `puzzle/dots/ClueCase` | the dots are private; `ordered()` hands out a copy, so looking never destroys the clue |
| `puzzle/radio/Radio` | `remaining`, `history`, `solved` private; the knob calls package-private `lockIn()` |
| `ui/Input` | the three key sets are private; `tappedKey`, `poll`, `clear` |
| `ui/hud/Tag.NotesTag` | the unread flag is private; `InventoryPanel` calls `mark()` (a new objective) and `clear()` (the book was opened) |
| `ui/hud/Tag.InUseTag` | keeps no state; the selected slot is worked out from the bag by a private method |
| `ui/hud/InventoryPanel` | the tag list, `notesTag`, the drag state and the bag scroll are private; `Session` only calls `notesUpdated()` |
| `ui/hud/NotebookPanel` | the open flag, the open bookmark, the scroll and the page layout are private; `InventoryPanel` calls `toggle()`, `click()`, `update()`, `render()` |
| `ui/views/Note`, `ui/views/HeldItem` | the message text and its timer / the dragged item and mouse position; the puzzle views only call `say`, `tick`, `text`, `draw` / `hold`, `release` |
| `ui/Icons`, `ui/views/Backdrop` | the image caches are private statics |
| `Images` | has no state and a private constructor; the only door to the disk for pictures: `load`, `loadOrBlank` |
| `Sound` | the file cache, the running loops, the music, the log and the sound thread are private; callers only name a sound: `play`, `loop` + `endFrame`, `music` (the tests read `recent()`, a copy) |
| `tools/Img` | the pixel array is private; `get`, `set`, `crop`, `paste`, `alphaComposite`, `flipH`, `flipV`, `rotateLeft`, `scale` |
| `tools/Canvas` | the letter grid is private; `shape`, `set`, `get`, `outline`, `image` |
| `tools/Palette` | the colour tables are private; `argb(letter)`, `room()`, `grade()` |
| `tools/PyRandom`, `tools/Json` | the generator state / the read position are private; `random`, `range`, `choice` / `Json.parse` |
| `tools/MakeLivedInArt.Finder` | the sprite folders and atlases of the art pack are private; the tool only asks `sprite(name)` |
| `tools/ElevenLabs` | the API key and the HTTP client are private; `MakeSounds` only asks `creditsLeft()` and `sound(prompt, seconds, loop)` |
| `ui/TitleScreen`, `story/scenes/SirenIntro`, `engine/GameFlow` | the menu's choice, clock and fade; the scene's clock; the stage, which only moves forward through `update()` (GamePanel asks `stage()` and draws) |
| `engine/SaveGame` | every field final; the file format (key = value lines) is known only to `load()` and `write()`; `Session` makes one with `savePoint()` and plays it forward with `restore()` |
| `story/Tutorial` | the Run card's timers are private; Session tells it the facts each frame in a small `Now` object (see section 32) |

## 2. Abstraction (say what, not how)
| Where | The abstraction |
|---|---|
| `story/WakeArt` | `story/Cutscene` asks for the fall sheet; which frames are drawn in code is only there |
| `story/NightArt` | `story/Cutscene` asks for the open front door, or the blood so far; their shapes are only there |
| `story/Figures` (`holding`) | a scene asks for someone holding the paper, the photo or the phone; which pixels that is, is only there |
| `story/Scene` (abstract) | a part of the story that has the game to itself: `update`, `done`, `next`, and what it looks and sounds like; `Session` never knows which one is on |
| `story/StoryScenes` | a scene is only a list of `Shot`s; how a shot is played is `Cutscene`'s business |
| `story/Figures` | "the child", "Trauma": a scene never knows how the picture is made |
| `entity/Drawable` (interface) | anything that can be drawn has `draw(Graphics2D)` |
| `entity/Entity` (abstract) | something with a position and size; never made directly |
| `world/Room` (abstract) | `setup()` and `describe()` are abstract; every room fills them in |
| `ui/hud/Tag` (abstract) | a label beside the tab: `text(inv)` says what, `centerY(inv)` says where; `draw()` is the one look |
| `ui/views/View` (interface) | a full-screen puzzle: `update`, `render`, `done` (+ default methods for the bag) |
| `puzzle/dots/Dot` (abstract) | `symbol()`, `colorName()` |
| `puzzle/dots/GameObject` (abstract) | a named thing on the peg board that can `describe()` itself |
| `puzzle/dots/Move` (abstract) | `apply(Board)`, `label()` |
| `puzzle/dots/GameObject.Rotatable`, `puzzle/dots/Openable` (interfaces) | "can be turned", "has a door that opens" |
| `puzzle/radio/Control` (abstract) | `operate(Radio, arg)` |
| `puzzle/radio/PaperItem` (abstract) | `render()`, `isLine()` |
| `puzzle/radio/Control.Tunable`, `puzzle/radio/Readable` (interfaces) | "can be tuned to a stop", "has lines to read" |
| `tools/ArtTool` (abstract) | `run(args)`: what a tool builds, not how |
| `story/boss/BossPhase` (abstract) | one phase of the boss fight: `reset()`, `update()`, `drawUnder()`, `drawOver()`, `dropped()`; `BossFight` never knows which phase it is running |
| `story/Objectives` | `learn(facts)` and `current(room)`: Session says what is true, the objectives say what to show; neither knows how the other works out its part |
| `engine/SaveGame` | "a save point": a stage, the steps done, the rooms announced; `GameFlow` never knows what a save holds, `Session.restore` never knows how it is stored |
| `tools/Img`, `tools/Canvas` | "crop / flip / scale" and "shape / outline": a tool never touches the pixels directly |
| `tools/ElevenLabs` | "a sound for this text, this long": `MakeSounds` never builds a request itself |
| `ui/hud/Hurt` | "the MC was hit": `hit()` takes a heart, shakes, flashes, plays the sound and makes the MC safe for a moment; the chase and the boss never do those steps themselves |
| `entity/Shadow` | "hunt the MC" (`chase`), "straight on until a wall" (`dash`), "stop" (`halt`): `Chase` never walks its path itself |
| `story/Script` | "the line called X": the file format (columns, comments, Next links) is known only to `Script`, so the writer edits text and the code only names IDs |
| `ui/hud/DialogueBox` | "show this line" / "show this beat": how it types, holds, fades and looks for each speaker lives in the box |
| `story/Tutorial.Step` | a card says what it shows (rows of key caps and words); `done()` says when it is over |

## 3. Inheritance (is-a)
| Parent | Children |
|---|---|
| `story/Scene` | `story/Cutscene`, `story/LookAround`, `story/ChaseScene`, `story/boss/BossScene` |
| `entity/Entity` | `entity/Player`, `entity/Shadow`, `world/Door`, `entity/Remnant`, `entity/Actor` |
| `world/Door` | `world/ShadowDoor` (a door covered by a shadow that a memory fragment drives off) |
| `world/Room` | `rooms/LivingRoom`, `rooms/MCBedroom`, `rooms/Kitchen`, `rooms/Bathroom`, `rooms/FathersOffice`, `rooms/EmptyLivingRoom`, `rooms/TangledRoom` |
| `rooms/LivingRoom` | `rooms/PresentLivingRoom` (same walls and furniture, other art, locked doors) |
| `rooms/FathersOffice` | `rooms/PresentFathersOffice` (same walls and furniture, the Present art, one safe spot) |
| `ui/hud/Tag` | `ui/hud/Tag.InUseTag`, `ui/hud/Tag.NotesTag` (nested in `Tag.java`) |
| `Dot` | `BlueDot`, `OrangeDot` (nested in `Dot.java`) |
| `GameObject` | `Peg`, `Hub` (nested in `GameObject.java`) |
| `Move` | `RotateCW`, `RotateCCW` (nested in `Move.java`) |
| `Control` | `Dial`, `ConfirmKnob` (nested in `Control.java`) |
| `PaperItem` | `TickLine`, `Gap` (nested in `PaperItem.java`) |
| Swing | `GamePanel extends JPanel`, `ui/Input extends KeyAdapter` |
| `ArtTool` | `MakeStoryArt`, `MakePuzzleArt`, `MakeRemnantArt`, `MakeEndgameArt`, `MakeTitleArt`, `MakeLivedInArt`, `MakeMemoryArt`, `MakeSounds` (they share `ROOT`, `res()`, `joinLines()`) |
| `story/boss/BossPhase` | `story/boss/CameraPhase` (the photo), `story/boss/FloorPhase` (the slippers), `story/boss/WindPhase` (the clipping); they share the link to the fight and `near()` |
| Interfaces implemented | `entity/Entity` and `world/Room` implement `entity/Drawable`; the eight `ui/views/*View` classes implement `View`; `Hub` implements `Rotatable`; `Dial` implements `Tunable`; `ClueCase` implements `Openable`, `ClueFrame` implements `Readable`; `Dot` and `entity/Remnant` implement `Comparable` |

## 4. Polymorphism (same call, different behaviour)
| Call | Where it is overridden | Where it is called |
|---|---|---|
| `Scene.update()`, `next()`, `music()`, `darkness()`, `drawThings()`, `drawScreen()` ... | `Cutscene`, `LookAround`, `ChaseScene`, `BossScene` | `engine/Session` and `engine/GamePanel`, through the one `Scene` |
| `world/Room.setup()`, `describe()` | every room class (`rooms/PresentLivingRoom` overrides `rooms/LivingRoom.setup()`) | `world/World.addRoom`, `engine/GamePanel` |
| `entity/Drawable.draw()` | `entity/Player` (sprite sheet), `world/Door` (draws nothing: the door is in the art), `world/ShadowDoor` (paints the shadow over the doorway, dissolving once it is free), `entity/Shadow`, `entity/Remnant` (see-through sprite), `world/Room` (art), `rooms/EmptyLivingRoom` (adds the light through the open front door), `entity/Actor` (walk sheet, a still pose, or lying down) | `engine/GamePanel.paintComponent` draws every room through the one `room.draw(g)`, and `world/Room.draw` draws each of its doors through the one `door.draw(g)` |
| `world/Door.label()`, `usesUpItem()`, `unlockedMessage()`, `wrongItemMessage()`, `unlockSound()`, `whispers()` | `world/ShadowDoor` ("Shadowed door", the fragment is kept, the glass flares, "the shadow doesn't flinch", it crumbles away with `shadow_lifted`, a shadow whispers over it while it is shut; the kitchen table's shadow reuses the same two lines) | `puzzle/Interactions.door`, `engine/Session.prompt`, `engine/Session.updateSound`: they only ask the door, never which kind it is |
| `entity/Player.step(dx, dy, room)` / `step(dx, dy, room, speed)` (**overloading**) | one name, two forms: walking (1.75 px) or the chase's sprint (3 px); a blocked step tries a shorter one | `engine/Session.walk` |
| `story/boss/BossPhase.reset()`, `update()`, `drawUnder()`, `drawOver()`, `dropped()` | `CameraPhase` (the viewfinder hunts the MC, dark patches hide the MC), `FloorPhase` (tiles crack and fall, the slipper path holds), `WindPhase` (pieces in order, gusts, the paper sweep; a hit gives back one piece) | `story/boss/BossFight.update` and `draw`, through `phases[phase]` |
| `Move.apply()` | `RotateCW`, `RotateCCW` | `puzzle/dots/Solver`, `PegPuzzle` |
| `Dot.symbol()`, `colorName()` | `BlueDot`, `OrangeDot` | `ClueCase` |
| `GameObject.describe()` | `Peg`, `Hub` | `Board` |
| `Control.operate()` | `Dial`, `ConfirmKnob` | `Radio.use` |
| `PaperItem.render()` | `TickLine`, `Gap` | `ClueFrame.lines` |
| `Tag.text()`, `centerY()` | `InUseTag` (follows the selected slot), `NotesTag` (the notebook) | `Tag.draw()`, called by `InventoryPanel.render` on every tag in its list |
| `View.update()`, `render()` | `MirrorView`, `PegPuzzleView`, `WaterPuzzleView`, `SafeView`, `PictureView`, `PaperView`, `PaintingView`, `RadioView` | `engine/Session` (it only knows `View`) |
| `Comparable.compareTo()` | `Dot` (by height), `entity/Remnant` (by sort line) | `PriorityQueue` in `ClueCase`, `Collections.sort` in `world/Room` |
| `ArtTool.run()` | every `Make*Art` tool and `MakeSounds` | each tool's `main`, and `ToolsCheck` (it runs the five art tools through the one call) |
| `item(name)` switch | `MakePuzzleArt.item`: one maker per sprite name | `MakePuzzleArt.run` calls it the same way for every name in `ITEM_NAMES` |
| `Result` (picture, depth layer, lines) | `MakeEndgameArt.emptyLivingRoom`, `tangled` | one loop in `MakeEndgameArt.run` writes both |

## 5. Composition (has-a)
| Whole | Has |
|---|---|
| `engine/Session` (the story) | a `story/Story`, the one `story/Scene` on now and the `story/Stage` it acts on |
| `story/Cutscene` | a queue of `Shot`s, the `entity/Actor`s on stage and, when asked, a `ui/hud/ChoiceBox` |
| `story/LookAround` | three `Thing`s (a sprite, where it is, its line and its sound) |
| `story/ChaseScene`, `story/boss/BossScene` | a `Chase` / a `BossFight` (the rules; the scene connects them to the keys and the screen) |
| `world/World` | `world/Room`s (a map) and the history stack |
| `world/Room` | `world/Door`s, `world/Hotspot`s, wall `Rectangle`s (listed as `int[][]` tables, added with `addSolids`), props, `entity/Remnant`s and up to three `Look`s (a picture with its depth-layer pieces) |
| `engine/Session` | a `world/World` (Present) and a `world/World` (Past), a `entity/Player`, an `Inventory`, every puzzle, the prologue, the chase, the boss fight, an `ui/hud/ObjectiveBanner`, a `ui/hud/GoalLine`, a `story/Tutorial` |
| `engine/Session` (small jobs) | a `engine/PastReplay` (Continue in the Past), a `engine/ClueTracker`, a `engine/FragmentDelivery` (which HAS the `Fragments` book and the flying `FragmentFx`), a `engine/HintTimer`; `engine/GameFacts` is a static helper it asks |
| `engine/GamePanel` | a `engine/GameFlow`, an `Input`, a `ui/fx/NightmareFx` |
| `engine/GameFlow` | the `ui/TitleScreen`, the `story/scenes/SirenIntro`, then the `engine/Session` (made only when the scene ends) |
| `engine/GameFlow` (saves) | the last `engine/SaveGame` written for the game it plays (Continue starts from the one on disk) |
| `story/scenes/SirenIntro` | a `ui/hud/DialogueBox` (its three lines) |
| `story/scenes/ThatNight` | two `entity/Actor`s (Papa, the stranger) and a `ui/hud/Hurt` (the shot's flash and shake: the same one as the chase and the boss) |
| `story/scenes/Aftermath` | nothing: the Present's last stretch (the key, the safe, the call) as stages and a clock; Session HAS one |
| `story/scenes/Ending` | a `ui/hud/DialogueBox` (the mother's lines) and an `entity/Actor` (the mother); GameFlow HAS one at the end |
| `engine/Session` (the choice) | an optional `ui/hud/ChoiceBox` (open at the front door) |
| `story/scenes/Prologue` | a whisper `ui/hud/DialogueBox` (`DialogueBox.whisper()`: the same typing and timing, another look) |
| `story/Chase` | a `entity/Shadow`, a `ui/hud/Hurt` (hearts, shake, flash) and the list of extra `world/Door`s |
| `story/boss/BossFight` | a `ui/hud/Hurt` (the same hearts, shake and flash as the chase: one copy), its three `BossPhase`s (`CameraPhase`, `FloorPhase`, `WindPhase`) and a `story/boss/Whisper` (the parents' hints) |
| `ui/hud/InventoryPanel` | a `List<Tag>` (`InUseTag`, `NotesTag`), a `NotebookPanel`, and the bag it draws |
| `ui/hud/NotebookPanel` | the `Objectives` it shows and the page `Row`s it lays out (step done, current step, heading, clue, hint) |
| `ui/views/MirrorView`, `ui/views/PictureView` | a `Note` (message) and a `HeldItem` (the dragged thing); the four other puzzle views HAVE a `Note` |
| `Inventory` | `Item`s and notes |
| `puzzle/dots/Board` | 16 `Peg`s and 3 `Hub`s; each `Hub` has a ring of 6 `Peg`s |
| `puzzle/dots/ClueCase` | `Dot`s |
| `puzzle/radio/Radio` | a `Dial`, a map of `Control`s, two queues of stops |
| `puzzle/radio/ClueFrame` | `PaperItem`s |
| `story/scenes/Prologue` | `Keepsake`s (`THINGS`) |
| `story/Objectives` | `Objective`s (per room: its `Step`s in order and the bookmark's questions); each `Step` has its text, the `Fact` that finishes it and its hints; `engine/Session` has an `Objectives` |
| `tools/Canvas` | a letter grid, made into an `Img` by `image()` |
| `tools/Occluders.Item` | a sprite `Img` and its place in the room |
| `tools/MakeLivedInArt` | `RoomSpec`s (layout, sprites to remove, sprites to swap) and a `Finder` for the art pack |
| `tools/MakeEndgameArt` | `PastRoom`s (art, rectangles, depth layer) and `Result`s |
| `tools/MakeSounds` | an `ElevenLabs` client, the `Sound` table and the `Variant` table |
| `engine/Session` (lines) | a `ui/hud/DialogueBox` (every line on screen); `Prologue`, `Chase` and `BossFight` hand it `Script.Line`s |

---

# Where the data structures and algorithms (DSA) are (every one)

## Graph, stack, queue, BFS (the house and the walking)
| Where | Structure / algorithm | Used for |
|---|---|---|
| `world/World.rooms` | `LinkedHashMap<String, Room>` | find a room by id, keep the order they were added |
| `world/World` + `world/Room.doors` | **graph**: rooms are nodes, doors are edges | which room connects to which |
| `world/World.history` | **stack** (`ArrayDeque`, push / pop) | the **B** (back) key |
| `world/World.findRoute` | **queue + BFS** (`LinkedList` queue, `HashMap` of parents) | shortest route between two rooms (the **T** route target in the HUD) |
| `world/Room.findPath` | **BFS** over the floor (`ArrayDeque` queue, `HashMap` came-from, `LinkedList` path) | the MC's walk to the clock (`Prologue`), the shadow hunting the MC (`entity/Shadow`, every 24 ticks) |
| `engine/Session.targetIndex` | index modulo the room count | cycle the route target with **T** |

## Lists, sorting, caches (the room and the screen)
| Where | Structure / algorithm | Used for |
|---|---|---|
| `world/Room.solids`, `doors`, `hotspots`, `props`, `tempSolids` | `ArrayList` (linear scan) | collision, doors, "what can I use here" (`hotspotNear` picks the nearest) |
| `world/Room.occluders` | `ArrayList` sorted with a `Comparator` (by base line) | **painter's algorithm**: furniture is drawn back to front, so it hides the player correctly (`drawFront`) |
| `world/Room.remnants` | `ArrayList` sorted by `Comparable` (`Collections.sort`) | the parents are drawn back to front, then the furniture in front of each (`drawRemnants`, split in two passes around the player: painter's algorithm) |
| `entity/Remnant.CACHE`, `ui/Icons.CACHE`, `ui/views/Backdrop.CACHE` | `HashMap<String, BufferedImage>` | load each picture once |
| `ui/Input` | three `HashSet<Integer>` (held, pending, tapped keys) | key state without duplicates |
| `Sound.CACHE` | `HashMap<String, Data>`, a missing file kept as `MISSING` | each sound read from disk once, and a missing one never looked for again |
| `Sound.take()` | `Map` sound -> its takes; a random step of 1 to n-1 from the last one, **modulo** n | footsteps vary and never play the same file twice running |
| `Sound.LOOPS` / `WANTED` | `Map` of running loops vs. a `Set` of loops asked for this frame (a **set difference** in `endFrame`) | a loop sounds exactly while its reason lasts (the radio screen is open, the MC stands by a shadow, the fragment hangs, the shadow is near) |
| `Sound.LOG`, `Sound.LAST` | bounded `ArrayDeque` (drop the oldest), `HashMap` name -> last time | the requests for the tests; the same sound twice in one moment plays once |
| `Sound.MIX`, `Sound.mix()` | `Map` name -> dB; one pass over the samples with a peak scan, a linear **crossfade** at a loop's wrap | the music and the radio at even levels, loops that wrap without a click |
| `Sound.PLAYER` | a single-thread **work queue** (`ExecutorService`) | a one-shot's line is opened off the game's thread |
| `ui/fx/FragmentFx.trail` | `ArrayDeque` used as a sliding window (add first, drop last, max 16) | the pixel trail behind a flying fragment |
| `engine/FragmentDelivery.queue` | `ArrayDeque` as a **FIFO queue** | fragments earned together play one after the other |
| `ui/fx/Fx.BAYER` | 4x4 `int[][]` matrix | **ordered dithering** (fog, photo, fade, nightmare effect, the siren's light, the control cards' band, the shadows over a door and over the kitchen table in `ui/fx/ShadowVeil`, and their dissolve): one shared copy |
| `ui/fx/Pal` | `int[][]` colour table | the shared palette |

## The puzzles
| Where | Structure / algorithm | Used for |
|---|---|---|
| `puzzle/Inventory.items` | `ArrayList` with a capacity (10) and a scroll window (5 visible) | the bag |
| `ui/hud/Tag.InUseTag` | **sliding window**: selected index minus the first visible index is the slot, valid only in 0..4 | "In use" sits level with the selected slot and hides when it is scrolled out of view |
| `ui/hud/InventoryPanel.tags` | immutable `List<Tag>`, one loop | every tag beside the tab is drawn the same way (`In use`, `Notes updated`) |
| `ui/hud/Tag.NotesTag` | one boolean **dirty flag** (set by an event, cleared by the reader) | "Notes updated" shows from a new objective until the book is opened |
| `story/Chase.halo` | per pixel, the distance to the shard sets a level that is compared with the 4x4 **Bayer matrix** (`ui/fx/Fx.BAYER`): an ordered-dither glow with no transparency | the faint glow around each light shard |
| `ui/hud/GoalLine` | one timer since the goal last changed (bright, then a linear fade to faint); the bands fade out through the 4x4 **Bayer matrix** (ordered dither); greedy word wrap into a narrow side column (title 2 lines, objective 4); an eased value for stepping aside over the MC; a rectangle test against the MC's sprite | the goal line in the corner, laid out like a quest tracker |
| `engine/ClueTracker` | a `HashSet` of item ids already clued (each once), a `Map` item -> the fact that retires its clue (`ENDS`) | each new item's clue noted once for the notebook, never pointing at something done |
| `ui/hud/InventoryPanel` (card) | a linear scan of the 5 visible slots for the one under the mouse (the card shows only while it hovers) | the item's description card |
| `engine/HintTimer` | one countdown of free play with no progress, one for how long the hint shows, and a turn counter (modulo the room's hints) | the hint when stuck |
| `ui/hud/ObjectiveBanner` | a countdown timer drives an **easing curve** (time left -> slide position and fade), and the same timer draws the shrinking time bar | the "NEW OBJECTIVE" banner slides in, waits and slides out |
| `puzzle/Fragments` | `boolean[] earned`, `Item[]`, `String[]` tables | which of the 4 glass pieces were earned (the number is how many, not which) |
| `puzzle/WaterPuzzle` | `int[]` state, **BFS** with `ArrayDeque` + `HashSet` of states (`reachable`, `solvable`, `deadEnds`) | proves the 8-in-the-pitcher puzzle can be solved and never gets stuck |
| `puzzle/WaterPuzzle.solution` | **BFS** with an `ArrayDeque`, a `HashMap` of each state's parent and the pour that made it, walked back into a `LinkedList` | the shortest pours: a loaded save point replays them, the tests use them |
| `puzzle/dots/Board` | **bitmask** `encode()` / `decode()` (16 pegs in one int) | a whole board is one number |
| `puzzle/dots/Solver` | **BFS** over bitmask states: `Queue`, `HashMap` parent state, `HashMap` parent move, `Deque` as a stack to rebuild the moves in order | the shortest solution of the peg board |
| `puzzle/dots/ClueCase` | **`PriorityQueue`** (min-heap by height), `TreeMap` rows, `LinkedHashMap` colour counts | dots always come out top to bottom, grouped by row |
| `puzzle/radio/Radio` | `Queue` (stops still needed), `Deque` as a **stack** (stops locked in), `LinkedHashMap` controls | the 8-stop sequence; a wrong stop refills the queue |
| `puzzle/radio/ClueFrame` | `List` + `TreeMap` frequency | the painting's ticks decoded into the secret order |
| `puzzle/MirrorPuzzle`, `Items`, `Interactions` | `String[]` tables, ids, a switch on the hotspot id | which item goes on which part of the mirror, and every rule of use |

## The story
| Where | Structure / algorithm | Used for |
|---|---|---|
| `story/WakeArt` | grids of letters with a colour lookup table, a pixel-exact quarter turn | the MC's body on the floor, and the head turned face up |
| `story/NightArt` | an ellipse tested pixel by pixel, its edge cut by the 4x4 Bayer matrix (ordered dithering) | the blood spreading on the floor |
| `story/LookAround` | a fixed **array** searched in order for a thing in reach; a grid of letters with a colour lookup table | which thing E looks at; the old radio's picture |
| `story/Cutscene` | `Shot`s in a **FIFO queue** (`ArrayDeque`); the actors drawn **sorted by their feet**, the room's depth layer redrawn over each |
| `story/Story` | an array of "already played" flags checked in story order, and a countdown |
| `story/Figures` | **nearest-neighbour sampling** to make the child from the MC's sheet |
| `test/StoryChecks` | **depth-first** walk of the sources; two `Set`s compared (line IDs asked for vs. in the script) |
| `story/Objectives` | `LinkedHashMap` room id -> objective (keeps the bookmarks' order), `HashSet` of rooms already announced, `HashMap` room id -> the last clue found there, an **`EnumSet<Fact>` that only grows** (facts once reached stay), per room an ordered `Step[]` scanned for the first step not done | the room's objective is shown the first time only; `pages()` gives the notebook's bookmarks (Past) or the one current objective (Present, endgame); `current()` is the step to show |
| `engine/SaveGame` | the stages are an **ordered enum** (later = further on); the steps an `EnumSet` (a bit set) and `isAheadOf` a **subset test**; the rooms a `TreeSet` (sorted, so the file is always written the same way); the file is a `Properties` map | save only when the game got further; a broken file is no save |
| `engine/PastReplay` (via `Session.restore`) | the steps replayed **in a fixed order** (the order the house allows them), each through the same rule the player uses | a loaded game whose bag, doors and puzzles agree |
| `story/scenes/Prologue` | `Keepsake[]` table, `List<int[]>` path from `world/Room.findPath` | the three childhood things, the walk to the clock |
| `story/Chase` | the scrambled house: a `List<Door>` of every door and an `int[] pair` (a **random matching of the west doors to the east doors**, the east list `Collections.shuffle`d then paired with the west list, so directions stay true, drawn again until **BFS** over the rooms reaches all five); tables `EXTRA_DOORS`, `WAY_ON`, `Object[][][] SHARDS`, `Object[][] DROPS` (+ `int[]` / `double[]` state per spot); per-round arrays (`FOLLOW_DELAY`, `SHADOW_SPEED`, `LUNGE_COOL`, `LIGHT_MAX`); the shadow's lunge is a small **state machine** (`enum Hunt`: hunt, warn, dash, dazed) | where every door leads (learnable within a round, new each round), where the shards lie and furniture falls, how hard each round is; **BFS** through `entity/Shadow` |
| `entity/Shadow` | a left-over **bank** (accumulator) of px | a speed that is not a whole number of 2 px path steps (1.925, 2.1, 2.275 px a tick) |
| `entity/Player` | a **bank** (accumulator) of px per axis; a diagonal scales each axis by 1/sqrt(2) | a walk of 1.75 px a tick, the same speed in all eight directions |
| `ui/fx/Lantern` | `HashMap<Integer, BufferedImage>` (radius and darkness -> mask picture) | the pool of light is built once, then only stamped |
| `story/boss/BossFight` | `int[][] SPOTS`, a `BossPhase[]` indexed by the phase | where the photo and the slippers lie; the phase of the moment is one array look-up |
| `story/boss/CameraPhase` | `int[][] DARK_PATCHES` (rectangles, a point-in-rectangle test) | where the MC can hide from the viewfinder |
| `story/boss/FloorPhase` | a **2D grid** (`double[][]` crack and hole timers, a `boolean[][]` of the safe tiles built from the `SAFE_PATH` list); a knock is a 3x3 **neighbourhood walk**; putting the MC back is a **linear scan** for the nearest solid tile | the floor that falls away, the slipper path |
| `story/boss/WindPhase` | parallel `double[]` arrays for the pieces, taken **in order by one index** (`held`): the pieces below it are held, the next is `held` itself | the torn clipping; a hit gives back the last piece (`held--`) |
| `story/boss/Whisper` | a list of lists (phase -> its `WHISPER_` lines from `story/Script`), a turn index taken modulo the phase's lines, three timers (until the next, since the last = the cool-down, how long it still shows) | the parents' hints in the boss fight |
| `story/Script` | `LinkedHashMap` ID -> `Line` (file order kept); a beat walks the **Next links like a linked list**, with a `HashSet` of IDs seen so a loop in the file ends it; IDs by prefix, **sorted** | one file for every line; the opening beat; the whispers of a phase |
| `ui/hud/DialogueBox` | a FIFO `ArrayDeque` of the beat's lines still to come; the words **wrapped once** per line and typed by a letter count (a tick every 3 letters) | lines that type out, hold, fade and follow each other |
| `story/Tutorial` | a small state machine for the one-time Run card (waiting, showing, done-tick, sliding out), two timers | the Present's control cards, Run in the chase |
| `story/scenes/SirenIntro` | a timeline (fade in, lines, hold, fade out) run by one clock; the strobe from the clock **modulo** the cycle; the light is **ordered dithering** with the Bayer matrix | the siren's light |
| `story/scenes/ThatNight` | a timeline (each step a clock and timed beats, `Fx.crossed`); the actors drawn **sorted by their feet** (a `Comparator`), the room's depth layer redrawn over each; the blood an ellipse with an **ordered-dither** edge | that night's two scenes |
| `story/scenes/Aftermath` | a timeline (stages + a clock, `Fx.crossed` for sounds); the key's fall is a quadratic ease (`1 - f*f`) | the key, the call |
| `ui/hud/ChoiceBox` | a fixed array of options with a **wrapping index** (modulo); the mouse hit-test uses the rows the drawing uses | the front door's choice |
| `story/scenes/Ending` | a timeline (one clock); the newspaper's item comes in by **ordered dithering** (Bayer matrix) over a picture drawn once | the two endings |
| `tools/MakeEndingArt` | ordered dithering for the lamp's light, the window and the dark corners; no random numbers | the apartment |
| `entity/Actor` | a **breadth-first path** from `Room.findPath`, kept as a list and taken one step every other tick; lying down is a quarter-turn rotation (exact pixels); a colour swap over the sheet | Papa and the stranger |
| `ui/TitleScreen` | a fixed array of choices with a **wrapping index** (modulo); the knocks are a timeline within a 10 s round (clock modulo) | the menu |

## The art tools (`src/tools/`)
| Where | Structure / algorithm | Used for |
|---|---|---|
| `Img` | flat `int[]` (ARGB), index maps | crop, paste, flips, a quarter turn and nearest-neighbour scaling without blending (no new colours) |
| `Canvas` | `HashSet<P>` cells (union, difference, "is this cell in?"), `char[][]` grid | shapes (rectangles, ellipses), light from the top-left, the 1 px outline |
| `Palette` | `LinkedHashMap` letter -> colour, `TreeSet` (sorted, no duplicates), the 4x4 Bayer matrix | the 32 colours, the Past grade, the sorted palette for "nearest colour", ordered dithering |
| `PyRandom` | `int[624]` Mersenne Twister state, rejection sampling | the boss room's random strips and blocks (seed 404), the same numbers as before |
| `Json` | recursive descent, `LinkedHashMap` / `ArrayList` | reading the layout and atlas files of the art pack |
| `MakePuzzleArt` | a `String[]` of sprite names and one `switch` from name to maker, `int[]` crack tables, `HashSet` pieces | every item sprite, the four pieces of the pane |
| `MakeStoryArt` | `List<String>` frames, `Map` letter <-> colour (and back), `subList` slices | the headache walk (`headacheSheet`), the fall (`fallSheet`), the three childhood things (`thingsArt`) |
| `MakeRemnantArt` | `Map` row name -> row, an alpha threshold, a `Lids` table (which rows close the eyes) | the parents' poses cut from the walk sheets |
| `MakeEndgameArt` | `List` of `FloorBlock` candidates, `PyRandom`, `List` sorted palette + min search, `HashMap` colour cache | the boss room, the emptied living room, the shadow and the boss |
| `MakeTitleArt` | a **value-noise** field (a hashed lattice, smoothly interpolated) quantized to a colour ramp with the 4x4 Bayer matrix; a `boolean[][]` mask stamped by a tapering brush along each stroke, shaded by **neighbour tests** (which side of a groove a pixel is on) | the door with TUKTOK gouged into it |
| `MakeLivedInArt` | `HashSet` / `HashMap` (remove, swap), stable sort by (layer, base line) = **painter's algorithm**, brute-force best-patch search, `HashMap` colour cache | tidying the rooms, the depth layers, the graded vignette |
| `MakeMemoryArt` | a `HashMap` from each graded colour to the colour it came from (the grade run backwards) | the memory rooms in the Present's colours |
| `Occluders` | `List` of lines, base line as the sort key | the `_over.png` / `_over.txt` depth layers |
| `MakeSounds` | ordered `List` of `Sound` objects (most important first), a **greedy budget** check before every call, kept as running totals (`Budget`: the larger of the estimate and what the account shows, which can lag but never runs ahead), **linear-interpolation resampling** | the sounds of `docs/ART_AND_SOUND.md` within the credit budget; the pitch variants (fragment landings, knocks, calmer boss loops) for free |

## Tests
| Where | Used for |
|---|---|
| `tools/ToolsCheck` | rebuilds the art of the five tools in a temp folder and checks every picture and `_over.txt` equals the one in `res/`; checks the pitch shift of `MakeSounds` (`resampleCheck`), and that every sound name the game asks for is one `MakeSounds` makes and the other way round (`soundNameCheck`) |
| `test/PuzzleTest` (one small method per section: `reachableChecks`, `shadowDoorChecks`, `chainChecks`, `mirrorChecks`, `endgameChecks`, `soundChecks`, `helpChecks`, ...) | section 15: the start (the menu wraps, quits, knocks every 10 s, fades before Play, the door art on the right under a dark panel, and it shows no text but its own fixed strings; the siren scene's lines in order over the siren loop, the words in the middle, only the light seen (red, then blue, never both), Esc skips; the whole flow: Play does not skip the first siren line, the game starts typing "Home..."; the control cards in order and only when due, none in the Past, Run only in the chase and once; the whisper in the black before the Past, and E through it). Section 14: the script (it loads, no ID twice, every Next exists, no loop, only MC / Mama / Papa speak, every ID the code names is in the file, each boss phase has whispers, {n} filled in) and the dialogue box (it types with a tick, E finishes then goes on, a beat plays to the end, a parent's gold name tab and no name for the MC, the box sits above the E prompt, the game opens with its line). Section 13: the help (every item described, the fragments name their shadow, a clue waits for the line before it and is kept by its room, the parents' whispers and their cool-down). Section 11: the sounds, through `Sound`'s log (a missing file, loops that end with their reason, the music, a fragment's four sounds, footsteps, doors, the boss). Section 10: the tags (In use follows the selected slot, hides when scrolled out of view; Notes updated shows after an update and goes when the book is opened). Section 9: every room has an objective, given once, one note each; BFS over the floor (every thing reachable), BFS over pours, `HashSet` / `HashMap` / `Deque` checks of every puzzle, the prologue, the chase and the boss |
| `test/PuzzleTest` section 19 (`saveChecks`, saves go to a temp file through the `save.file` property) | every prefix of the Past's chain loaded gives a game whose own facts are exactly that prefix; the bag after the whole chain; the room and spot come back (a spot in a wall does not); each endgame stage loads and saves itself as the same stage; the file round-trips; a broken or missing file is no save; Continue/New game only with a save; Continue skips the siren scene; a new game saves itself; the Present is never saved; the player's own `save.txt` is never touched |
| `test/ConsoleDemo` | graph + stack + BFS: every door link, the route between rooms, the back stack |

---

# Change log, checked against the rules (oldest first)

## 1. The parents' remnants

| Rule | How `entity/Remnant` (and `world/Room.drawRemnants`) follows it |
|---|---|
| Simplify | one small class for every remnant (no animation, no flicker: they stand still); the transparency is one constant (`entity/Remnant.ALPHA`); the position and size come from `entity/Entity`, so there is no duplicate x/y code; each room adds a remnant in one line |
| Encapsulation | sprite, fade state, sort line private |
| Abstraction | it is a `entity/Drawable` through `entity/Entity`: the room draws it without knowing what it is |
| Inheritance | `Remnant extends Entity` |
| Polymorphism | `draw()` overridden (steady see-through sprite that fades only when it vanishes) |
| Composition | a `world/Room` has `entity/Remnant`s |
| DSA | `Comparable` + `Collections.sort` (painter's algorithm, back to front); `HashMap` cache of the sprites; a time stamp for the fade |

---

## 2. The art tools in Java

The six Python (Pillow) scripts in `src/tools/` became Java classes; every picture they make is the same as before (`ToolsCheck`).

| Rule | How `tools/` follows it |
|---|---|
| Java | no Python is left in the project; the tools are classes that `extends ArtTool` |
| Simplify | one copy of the palette, the grade, the Bayer matrix, `Canvas` and the file helpers (the Python had two copies of the grade and of the palette); unused bookkeeping of the old `Canvas` (`part`, `n`) and the unused band table were dropped |
| Encapsulation | `Img`, `Canvas`, `Palette`, `PyRandom`, `Json`, `Finder` keep their data private |
| Abstraction | `ArtTool.run()`; a tool says "crop / flip / shape / outline" and never touches the pixels |
| Inheritance | `ArtTool` -> the five `Make*Art` tools |
| Polymorphism | `run()` overridden per tool; the `item(name)` switch; one `Result` loop |
| Composition | `Canvas` has a letter grid, `Occluders.Item` has an `Img`, `MakeLivedInArt` has `RoomSpec`s and a `Finder` |
| DSA | see "The art tools" above |
| Test | `java -Djava.awt.headless=true -cp out tools.ToolsCheck` (`MakeLivedInArt` needs the original art pack, so it is not part of the check) |

---

## 3. The parents vanish

| Rule | How it follows it |
|---|---|
| Simplify | the fade is one time stamp in `entity/Remnant` (`vanish()` sets it once, `approach()` and `Room.dismissRemnants()` just call `vanish()`); no flags or timers elsewhere |
| Encapsulation | the fade state (`fadeStart`) is private; callers only use `vanish()`, `approach(Rectangle)`, `isGone()` |
| Abstraction | a `Room` says *what* ("update / dismiss the remnants"), the `Remnant` decides *how* it fades; `World.dismissRemnants()` asks every room |
| Composition | `World` has `Room`s, a `Room` has `Remnant`s: the 3rd fragment goes World -> Room -> Remnant |
| DSA | `List.removeIf` drops the gone ones; the fade is a linear interpolation of the alpha from a time stamp (time based, so rooms that are not on screen fade too); the approach test is the distance between two rectangles |
| Test | `test/PuzzleTest` section 2b (far = stays, near = gone after 4 s, `World.dismissRemnants()` empties every room) |

---

## 4. Father-death objects, the formless shadow, the shrink into the MC's shadow

| Rule | How it follows it |
|---|---|
| Java | the art stays in `tools/MakeStoryArt` and `tools/MakeEndgameArt`; `ToolsCheck` rebuilds all 56 pictures and they match `res/` |
| Simplify | the chaser, the boss and the MC's shadow share one `mass(...)` method; one method (`BossFight.drawShrink`) draws the shrink and the final resting shadow (p = 1); the Present things and the boss memories are the same `Prologue.THINGS` table |
| Encapsulation | ball tables and field levels are private to `MakeEndgameArt`; `BossFight` keeps `restX` and `endLines` private |
| Abstraction | `Ball` and `Eye` classes say what the mass is made of; `Shadow` and `BossFight` only load a sheet |
| Composition | `BossFight` has a boss sheet and the MC's shadow picture; the mass has `Ball`s and `Eye`s |
| DSA | metaball field (summed smooth falloff per lump) for a formless shape, wobble from sin/cos of the frame phase; the shrink samples two pictures (nearest neighbour) and picks per pixel with the 4x4 Bayer matrix (ordered dithering); smoothstep eases the size |
| Test | `test/PuzzleTest` section 8: after the 3rd memory it is beaten but still shrinking 2 s later, and ends within 12 s |

---

## 5. "In use" and "Notes updated"

The selected slot is a little darker (it was white), "In use" shows beside it, and "Notes updated" shows beside the notebook from a new objective until the book is opened.

| Rule | How it follows it |
|---|---|
| Java | all Java (`ui/hud/Tag`, `ui/InUseTag`, `ui/NotesTag`) |
| Simplify | one `Tag.draw()` draws both labels (one box, one gold edge, one text call); the name of the selected item just moves down 16 px while "Notes updated" is showing; no new timers (the flag is cleared by opening the book) |
| Encapsulation | `NotesTag.unread` private (`mark()`, `clear()`); `InUseTag` has no state; `Session` only calls `InventoryPanel.notesUpdated()` |
| Abstraction | `Tag`: `text()` says what, `centerY()` says where; `draw()` says how, once |
| Inheritance | `InUseTag extends Tag`, `NotesTag extends Tag` |
| Polymorphism | `InventoryPanel.render` calls `draw()` on each `Tag` in its list: the same call, a different text and place per class |
| Composition | `InventoryPanel` HAS a `List<Tag>` (and keeps its `NotesTag` to call `mark()` / `clear()`) and a `NotebookPanel` |
| DSA | sliding window over the bag (`InUseTag.slot`), a list of tags drawn in one loop, a dirty flag (`NotesTag`) |
| Test | `test/PuzzleTest` section 10 (no window) |


---

## 6. Simplification pass (no behaviour change)

Goal: short, plain code that is easy to read. The game plays the same and `res/` is byte-identical.

| Rule | How it follows it |
|---|---|
| Java | all Java |
| Simplify | long methods split into short named ones (`Session.update`, `Prologue.update`, `Chase.travel`, `Interactions.use`, `InventoryPanel`, the views, `PuzzleTest.main`, the art tools); repeated code moved to one place (`Images`, `Fx.glint` / `checker` / `darkAlpha` / `escHint`, `Direction.row()`, `Room.addSolids`, `Note`, `HeldItem`); magic numbers named; dead code and unused accessors removed; room walls are `int[][]` tables |
| Encapsulation | `Images` is the one place that reads a picture; `NotebookPanel`, `Note` and `HeldItem` keep their own state private |
| Abstraction | `View` stays an interface; `Viewable` renamed `Openable` (dots) and `Readable` (radio) |
| Inheritance | unchanged |
| Polymorphism | unchanged |
| Composition | `InventoryPanel` HAS a `NotebookPanel`; the puzzle views HAVE a `Note` (Mirror and Picture also a `HeldItem`) |
| DSA | unchanged: every structure in this file is still used (`ClueCase.rows`, `ClueFrame.frequency`, `Session.targetIndex` kept on purpose) |
| Test | `PuzzleTest` (229 checks), `ConsoleDemo`, `ToolsCheck` (56 files, 0 different), `res/` diffed against a copy |
| Not touched | `MakeLivedInArt` (no check covers it), `PyRandom` math, `Palette.grade`, Bayer and hash constants |

---

## 7. The MC waits for the fragment

While a fragment is waiting to fly, flying, or showing its landing flash, the MC cannot walk, use a door or press E (the bag and the notebook still work). It ends when the animation is over.

| Rule | How it follows it |
|---|---|
| Java | all Java (`engine/Session`) |
| Simplify | one test `fragmentOnTheWay()` (queue not empty, or a fragment animation still playing) and one `freezePlayer()` that stands the MC idle and clears the "press E" prompts; one early return in `update` |
| Encapsulation | both methods are private to `Session` |
| Test | `test/PuzzleTest.fragmentLockChecks` (section 4b): holds the left key while a fragment waits and flies, the MC does not move; once the flash is over, the MC walks again. `PuzzleTest` now has 229 checks |

---

## 8. A better chase and boss fight

No restart from zero any more, a chase that gets harder, a room that goes dark around the MC, and boss attacks that belong to each memory.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/Chase`, `story/boss/BossFight`, `entity/Shadow`, `ui/fx/Lantern`, `ui/fx/NightmareFx`, `engine/GamePanel`, `engine/Session`) |
| Simplify | per-round values are small arrays indexed by one `level()`; every boss attack is one `PATTERN` entry, one `case`, one draw method; `restart(p, w, round)` and `restartPhase(p)` are the only restart paths |
| Encapsulation | `ui/fx/Lantern` keeps its cache private; the boss keeps its shake, flash and carry state private and gives `Session` only small questions |
| Abstraction | `Session` and `GamePanel` ask "how much shake / flash / light", not how it is made |
| Inheritance | `Shadow` is still an `Entity`; unchanged |
| Polymorphism | unchanged (rooms and entities are still drawn through `Room` and `Drawable`) |
| Composition | `Chase` HAS a `Shadow` and a list of extra `Door`s; `GamePanel` has the `NightmareFx` and now sets its intensity |
| DSA | BFS for the shadow (unchanged, paced per round), a `HashMap` cache for the lantern masks, the `LOOPS` and `PATTERN` tables |
| Test | `test/PuzzleTest` sections 6 and 8: the checkpoints (round 2 and 3, the boss phase), the extra doors can be reached and land on free floor, the lantern is light near the MC and dark far away, a higher pace is faster, carrying slows the MC, a hit shakes / flashes / blinks, and every phase's attacks run and draw for 40 s |

---

## 9. The sounds, made with ElevenLabs

`tools/MakeSounds` asks the ElevenLabs sound-effects API for every sound of `docs/ART_AND_SOUND.md` and writes them as `.wav` in `res/sound/`, inside a credit budget (the free plan's 10,000 a month).

| Rule | How it follows it |
|---|---|
| Java | all Java (`tools/MakeSounds`, `tools/ElevenLabs`); `java.net.http` and `javax.sound.sampled`, no library |
| Simplify | one table row per sound; two small factories (`sfx`, `loop`); the variants are a second table, not more API calls; a file that is there is skipped, so a run never pays twice |
| Encapsulation | `ElevenLabs` keeps the key and the HTTP client private; a "too many requests" answer (429, not charged) is waited out inside `send()` (the server's `Retry-After`, else 10 s doubling to 120 s, 8 times) so the run carries on instead of stopping |
| Abstraction | `ElevenLabs.sound(prompt, seconds, loop)` says what, not how |
| Inheritance | `MakeSounds extends ArtTool` |
| Polymorphism | `run()` overridden, like every tool |
| Composition | `MakeSounds` HAS an `ElevenLabs` client and the `Sound` / `Variant` tables |
| DSA | ordered table (most important first), greedy budget with the measured cost per second, linear-interpolation resampling |
| Test | `tools.ToolsCheck` checks the resampling (`resampleCheck`) and the budget against a balance that shows each charge one call late (`budgetCheck`); the API needs a key and the network, so it is not run there (like `MakeLivedInArt`). `java -cp out tools.MakeSounds --dry` lists every sound and its cost without calling anything |

---

## 10. The sounds are played

`game/Sound` plays the files of `res/sound/` (made by `tools/MakeSounds`) at every event of `docs/ART_AND_SOUND.md`. A missing file plays nothing, so the game is the same while the folder is empty; without a screen (the tests) no audio line is opened, the requests are only logged.

| Rule | How it follows it |
|---|---|
| Java | all Java, `javax.sound.sampled` only (no library) |
| Simplify | one small class like `Images` (`play`, `loop`, `music`); the music and the loops are worked out fresh every frame in one method (`Session.updateSound`, called first so no early return skips it), so nothing has to remember to stop them; the rules only *choose* a sound (`Interactions.Result.withSound`), the scene plays it; one helper for "a timer just passed this moment" (`ui/fx/Fx.crossed`) and one for footsteps (`Session.walk`, `Player.footDown`); two names nothing would play (`notes_ping`, `music/boss_4`) were dropped from `MakeSounds` |
| Encapsulation | `Sound` keeps its cache, loops, music, log and thread private |
| Polymorphism | `world/Door.unlockSound()` and `whispers()`, overridden by `world/ShadowDoor`: `Session` never asks which kind of door it is |
| DSA | `HashMap` cache, a set difference of the loops asked for and running, a bounded `ArrayDeque` log, a single-thread work queue; small `..._SOUNDS` tables (`FragmentFx`, `BossFight`, `Prologue`) and `Session.BOSS_MUSIC` |
| Test | `PuzzleTest` section 11 (through the log); `ToolsCheck.soundNameCheck` (every name in the game is made by `MakeSounds`, and every name made is played); by hand, a probe with test tones in a temporary folder (`-Dsound.root=...`, never in `res/sound/`, which `MakeSounds` would then skip): a clip opens, a missing file gives none, 120 footsteps in a row still free their lines, `play()` takes about 0.25 ms |

---

## 11. A harder chase: a scrambled house, shards, sprint, lunges, traps, hearts

The old chase could be won by walking away (the shadow was slower) toward a door that always glowed. Now each of the 3 rounds (about a minute each):
the house is **scrambled** (every door leads to a door of another room and back; the same for every door, new each round, kept when the MC is caught),
The MC looks for **3 light shards** while the MC's light shrinks (each shard gives some back; the 3rd opens the way on: a glowing door, or in round 3 the door that was never there),
the shadow is faster than a walk and slower than a **sprint** (Shift, with stamina; empty = winded), it **lunges** when the MC is close and in line (it flickers first: step aside),
**furniture** falls where the MC walks (on the shadow: stunned; on the MC: a heart; else it blocks), and the MC has **3 hearts** (no hearts: the round starts over).

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/Chase`, `entity/Shadow`, `entity/Player`, `ui/hud/Hurt`, `engine/Session`, `tools/MakeEndgameArt`, `tools/MakeSounds`) |
| Simplify | every door goes through one rule (`Chase.travel`: look up the pair); `GLOW`, `COME_OUT` and `LOOPS` are gone; the boss fight's hearts, shake, flash and blink moved into one class (`ui/hud/Hurt`) that the chase uses too, so there is one copy; the shadow's `setPace` (rest 1 tick in N) became a plain speed in px a tick |
| Encapsulation | `Chase` keeps the pairing, shards, drops, stamina and lunge state private; `Hurt` keeps the hearts and timers; `Shadow` keeps its path and speed bank |
| Abstraction | `Hurt.hit()` says "the MC was hit" (heart, shake, flash, sound, safe time); `Shadow.dash()` says "straight on until a wall" |
| Inheritance | `Shadow` and `Player` are still `Entity`s |
| Polymorphism | overloading: `Player.step(dx, dy, room)` and `step(dx, dy, room, speed)`; walking keeps its 2 px grid, a sprint step that is blocked tries a shorter one |
| Composition | `Chase` HAS a `Shadow`, a `Hurt` and the extra doors; `BossFight` HAS a `Hurt` |
| DSA | a random **matching of west doors to east doors** (`int[] pair`; out through a west door, in through an east one), redrawn until **BFS** over the rooms reaches all five; an `enum` state machine for the lunge; a px **bank** for a speed between whole steps; the shadow searches its path (BFS) again sooner when the old one is nearly used up (else a fast shadow stood waiting about 40 px behind a walking MC); per-round tables; the lantern radius in 4 px steps so its `HashMap` mask cache stays small |
| Test | `PuzzleTest` section 6: the shadow outruns a walk and loses to a sprint, and closes in on a walking MC; hopping between doors does not hold it off; 12 doors; every round's scramble is fair (`scrambled`); with every piece of furniture fallen each door lands on free floor and reaches every door and shard of its room; a door and its pair lead to each other; the light shrinks and a shard gives some back; stamina, winded, back again; a lunge missed (dazed) and taken (a heart); furniture on bare floor, on the shadow, on the MC; caught = the round again with the same doors; the three rounds, the lantern, the escape door, the extra doors gone. The new art is checked by `ToolsCheck` (`shard.png`), the two new sounds (`shadow_lunge`, `winded`) by `soundNameCheck` |

---
## 12. The boss fight: three phases, each its own
Each memory now has its own way to be won. There are no shared attacks: the hands and the thrown chair are gone.
- **The photo:** a camera viewfinder hunts the MC, and dark patches hide the MC (stealth).
- **The slippers:** the floor cracks and falls around the MC, and glowing slipper footprints show the tiles that hold.
- **The clipping:** it is torn into 4 pieces. The MC takes them in order while gusts push the MC and the paper wall sweeps the room.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/boss/BossFight`, `story/boss/BossPhase`, `CameraPhase`, `FloorPhase`, `WindPhase`, `tools/MakeEndgameArt`, `test/PuzzleTest`) |
| Simplify | `BossFight` lost the attack machinery: `HANDS`, `THROW`, `FLASH`, `KNOCK`, `PATTERN`, `ATTACK_GAP`, `SPEED`, the hand and chair drawing. Each phase keeps only what it needs. `hand.png` was used by nothing any more, so it is gone from `MakeEndgameArt` and `res/images/endgame/`. No new sounds: every boss sound has a place in a phase (`ToolsCheck.soundNameCheck`) |
| Encapsulation | the phases are package-private classes with private state. They reach the fight only through package-private `hit()`, `hurt()` and `carryAll()`. Tests read through `BossFight`'s small getters |
| Abstraction | `BossPhase` says what a phase does (`reset`, `update`, `drawUnder`, `drawOver`, `dropped`); `BossFight` keeps what they share (the steps, the hearts, the hand-in, the boss, the ending) |
| Inheritance | `CameraPhase`, `FloorPhase` and `WindPhase` are `BossPhase`s |
| Polymorphism | `BossFight` updates and draws `phases[phase]` without knowing which it is. `dropped()` is overridden only where a hit means more than "the memory goes back" (`WindPhase`: one piece blows home) |
| Composition | `BossFight` HAS a `Hurt` and its three `BossPhase`s |
| DSA | phase 1: a list of rectangles with a point-in-rectangle test. Phase 2: a 2D grid of crack and hole timers, a 3x3 neighbourhood walk per knock, a linear scan for the nearest solid tile, and the safe tiles as a `boolean[][]` built from an ordered path list. Phase 3: parallel arrays taken in order by one index, and a px bank for the wind's push |
| Test | `PuzzleTest` section 8: the patches, the slipper path (it starts where the MC lands, is one walk of free tiles, passes the slippers and reaches the boss wherever it drifts) and the piece homes are reachable. Phase 1: the open floor is flashed, a patch is never charged. Phase 2: off the path the floor falls under the MC (a heart, put back on solid floor), on it nothing does, and holes close. Phase 3: a gust pushes the MC, pieces only in order, all 4 = carrying. The whole fight is won, a loss restarts the phase, and every phase runs and draws for 40 s. Section 11: the boss's sounds (camera charge and flash). The art is checked by `ToolsCheck` |

---
## 13. The shards glow, and a goal line for gathering
In the chase each light shard has a faint glow that shows through the dark. While the MC gathers things (the chase's shards, the boss's memories and the clipping's pieces), one short line in the top right says what to gather and how many the MC has.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/Chase`, `story/boss/BossFight`, `story/boss/WindPhase`, `ui/hud/GoalLine`, `engine/Session`, `test/PuzzleTest`) |
| Simplify | one `GoalLine` draws the goal for both scenes; the chase and the boss only return a `String` from `goal()`. The glow reuses `Fx.BAYER` and the palette's gold, and the old twinkle stays |
| Encapsulation | `GoalLine` keeps its text and timer private; `Chase` keeps the name of the way on's room private (`wayRoom`) |
| Abstraction | `goal()` says what the MC has to do, not how it is drawn; `GoalLine.draw(g, goal)` says where and how |
| Composition | `engine/Session` HAS a `GoalLine` |
| DSA | the glow is an ordered dither: distance -> level -> compared with the Bayer matrix. The goal line uses one timer (bright, then a linear fade) |
| Test | `PuzzleTest` section 6: the goal counts the shards 0/3 to 2/3, then names the room of the open door. Section 8: the boss's goals, and the clipping counts its pieces. The goal line draws only in the top right corner, over the wall |

---
## 14. The objective is always on screen, moves on with progress, and hints when the MC is stuck
Before this, a room's objective showed once as a 7 s banner and then lived only in the notebook, and it never changed as the MC made progress. Now:
- **Steps:** each room's objective is a list of steps finished by facts of the game, and they tick off as the MC goes.
- **The goal line:** it always shows the main goal (the memory fragments so far) and the room's current step.
- **Hints:** after 90 s with no progress, the goal line shows one of the room's hints.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/Objectives`, `engine/Session`, `ui/hud/GoalLine`, `ui/hud/NotebookPanel`, `puzzle/Interactions`, `test/PuzzleTest`) |
| Simplify | one `GoalLine` serves the whole game (the Past, the chase, the boss). The facts are read from the puzzles that already exist (`Session.facts()`), so there is no second copy of the game's state. The notebook draws the same steps the goal line shows. `Interactions.tableFree()` became public instead of adding another flag |
| Encapsulation | `Objectives` keeps the facts reached private and hands out only steps. `GoalLine` keeps its lines, age and step-aside state. The stuck timers are private to `Session` |
| Abstraction | `learn(facts)` / `current(room)`: Session says what is true, the objectives say what to show |
| Composition | `Objective` HAS `Step`s; `Session` HAS an `Objectives` and a `GoalLine` |
| DSA | an `EnumSet<Fact>` that only grows; an ordered array of steps scanned for the first not done; a countdown of free play with no progress, a hint timer and a turn counter (modulo the hints); a rectangle test of the lines against the MC's sprite |
| Test | `PuzzleTest` section 12: every step has words and every fact finishes one. A step done out of order is ticked but the first unfinished one stays current. Learning twice is no progress, and a fact that turns false keeps its step. Hints start with the current step's own. Every fact = every room done. In a real game the goal line waits for the banner, shows 0/4 and the room's step, and moves on when the doors are freed. 90 s without progress shows a hint, and progress ends it. The longest text fits the view and covers no walkable floor in any room, left or right. It fades to 20% over the MC |

---
## 15. Help for the player: clues, item descriptions, a clearer notebook, the parents' whispers, a quest-tracker goal line
From the playtest notes:
- **Clues:** each item from a puzzle gives a riddle about where to go next.
- **Shadows:** each fragment says which shadow it drives off.
- **Notebook:** it now shows plainly whether a task is done.
- **Descriptions:** each item says what it is.
- **Whispers:** in the boss fight, the MC's mother or father whispers hints.
- **Goal line:** it is laid out like a game's quest tracker, as a narrow column on the side of the view (a title on a band that fades out, then a diamond and the objective), never across the top.
- **Small objects the MC can walk through:** left as they are, as the notes allow.

| Rule | How it follows it |
|---|---|
| Java | all Java (`puzzle/Item`, `Items`, `Fragments`, `story/Objectives`, `story/boss/Whisper`, `story/boss/BossFight`, `engine/Session`, `ui/hud/GoalLine`, `ui/hud/InventoryPanel`, `ui/hud/NotebookPanel`, `test/PuzzleTest`) |
| Simplify | the description and the clue live on the `Item` itself, so there is no second table to keep in step; `Fragments.item()` became one call (`named()`); the notebook's CLUE and HINTS share one `section()` method; the whisper reuses an existing sound (`remnant_fade`), so `MakeSounds` needs nothing new; the fights hide the bag's tags with the flag the panel already had (`showName`) |
| Encapsulation | `Item`'s fields are final; `Whisper` keeps its line and timers private; `Session` keeps the clued set and the clue queue; `Objectives` keeps the clues per room |
| Abstraction | the goal line still only takes two strings; `BossFight` says "a phase began" / "the MC was hit" and `Whisper` decides when to speak |
| Composition | `BossFight` HAS a `Whisper`; `Item` has its description and clue |
| DSA | a `HashSet` of clued items, a `HashSet` of clue words already said, and a FIFO `ArrayDeque` of clues waiting; a `HashMap` room -> clue with the fact that retires it (a `Map` item -> fact, `Session.CLUE_ENDS`), so a clue never points at something already done; a `String[][]` of whispers with a turn index modulo its row and a cool-down timer; the goal line's bands fade out through the Bayer matrix; a linear scan for the slot under the mouse |
| Test | `PuzzleTest` section 13: every item (11) has a description and its card fits, and shows only while the mouse is over its slot; the radio's fragment names the doors and the mirror's the kitchen table; in a real game a new item's clue waits for "Memory fragment 2 of 4 is in your bag.", shows once (the same words not again for the hair tie), the finished room's goal line shows it, and a clue whose door is already open is never shown ("all done here", crossed out in the notebook); a clue retires when its fact is reached; the notebook draws a finished room; a long objective is cut to two lines; each phase opens with its own whisper, a hit inside the cool-down brings none and a later hit brings the next line. Section 12: the goal line is a side column (at most about 130 x 47 px) that covers no floor in the smaller rooms and steps aside in the living room; the fights' title on the right covers no floor anywhere |

## 16. The mix, the radio, and no voice for the MC
From the playtest: the radio's tuning sounded off, the background music was uneven, and the MC's groan at the start gave them a gender (the MC is gender neutral).
- **The MC's voice:** the groan was cut out of `headache` (only the ringing is left), and the `headache` and `winded` prompts in `MakeSounds` now ask for no voice.
- **The radio:** `radio_dial` was three clicks for one notch, now one; `radio_music` had 1.5 s of hiss before the music, now none; the static was 30 dB under the crackle, now they sit close.
- **The mix:** `Sound` evens out the levels as it loads a file (`MIX`, in dB, with a ceiling) and blends every loop where it wraps, so the music no longer clicks once a loop.

| Rule | How it follows it |
|---|---|
| Java | all Java (`Sound`, `tools/MakeSounds`, `test/PuzzleTest`); the cuts were made with `javax.sound.sampled` |
| Simplify | one table of levels in the one class that plays sound, applied once per file as it is cached; no new class, no second copy of any file |
| Encapsulation | `MIX`, `SEAM` and `CEILING` are private to `Sound`; `mix()` is public only so the test can check it, and it never writes to disk |
| Abstraction | callers still only name a sound; how loud it is lives in `Sound` |
| DSA | a `Map` name -> dB; one pass over the samples (gain, then a peak scan and a scale to the ceiling); a linear crossfade of the first and last 15 ms of a loop |
| Test | `PuzzleTest` section 11 (`mixChecks`): +20 dB is 10 times louder, -6 dB halves, turning up stops at the ceiling, a loop's wrap no longer jumps, a one-shot with no level is left untouched |

## 17. The script file and the dialogue box
Every line the MC, Mama and Papa say now lives in one file, `res/script/script.txt` (`ID | Speaker | Line | When | Next`), read by `story/Script`; the code names only IDs. A new opening beat (three lines, drafted from the storyline, still placeholders) replaces the single "Home..." line. Every line on screen goes through `ui/hud/DialogueBox`: it types the words out with a soft tick, holds and fades them, plays a beat line after line, and draws the MC's thoughts (no name, the MC is gender neutral), the parents (a gold name tab), game messages and clues each in their own way. In scenes, E or a click finishes the typing and goes on; the opening itself is a scene (the MC stands still and the objective banner waits until it is read), so an E on the front door at the start can no longer cut it short. The file is in its own folder (`res/script/`), since `res/images/story/` is written only by the art tools.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/Script`, `ui/hud/DialogueBox`, `engine/Session`, `story/scenes/Prologue`, `story/Keepsake`, `story/Chase`, `story/boss/BossFight`, `story/boss/Whisper`, `puzzle/PicturePuzzle`, `test/PuzzleTest`); the script is a plain text file |
| Simplify | one copy of every line (the whispers' `String[][]`, the boss's `GIVE_LINES` words, the prologue's lines and the chase's are gone from the code); the box replaces the toast's three fields and its drawing block; clues reuse the box (`clue()`); the whispers keep their own place on screen but read the same file |
| Encapsulation | `Script`'s table and `DialogueBox`'s line, queue and timers are private; `Line` is an immutable class |
| Abstraction | callers say "the line called X" or "show this beat"; the format and the look are each in one class |
| Composition | `Session` HAS a `DialogueBox`; `Keepsake` has its `Script.Line` |
| DSA | a `LinkedHashMap` ID -> line; the Next links walked like a linked list with a `HashSet` against loops; IDs by prefix, sorted; a FIFO `ArrayDeque` of the beat's lines; text wrapped once and typed by a letter count |
| Test | `PuzzleTest` section 14 (see the Tests table); section 13 now reads the box (`text()`) instead of the old toast field, and the boss helper `giveBack` reads the `Line`'s words |

## 18. The title menu, the siren scene, the tutorial, the whisper
The game now starts on a **title menu** (`ui/TitleScreen`) laid out like the first slide of the team's proposal (a dark title panel, the picture, a band at the bottom), with no names on it, its key art redrawn in the game's pixel style by `tools/MakeTitleArt`: a dark plank door with TUKTOK gouged into it, the O a brass peephole with an eye, red drips and claw marks. **Play** opens a short **siren scene** (`story/scenes/SirenIntro`): only the siren's light flashing red and blue over the dark (the siren is never shown), the `siren` loop and three MC lines in the middle of the screen with no box, outlined in dark (`DialogueBox.middle()`, `Fx.outlined`) (`INTRO_*`; the old three-line opening moved here, and the game itself now opens with "Home..." alone). `engine/GameFlow` puts them in order and makes the `Session` only when the scene ends; the taps of a stage change are dropped (`Input.dropTaps`). **The Present is the tutorial** (`story/Tutorial`): one card at a time shows a control and goes once it is used; Run is not taught there but pops up the first time the chase lets you run. **After the collapse, Papa whispers in the black** (`PRO_WHISPER_*`: "Remember.") through a whisper-style `DialogueBox`. The siren's red and blue are the second accent outside the palette (`Pal.SIREN_*`, next to the shadow's red eyes). The `siren` sound is made with `MakeSounds` (with the chase's `shadow_lunge` and `winded`, 412 credits), and `Sound.MIX` turns the siren up 5 dB and `winded` up 14.

| Rule | How it follows it |
|---|---|
| Java | all Java (`ui/TitleScreen`, `story/scenes/SirenIntro`, `story/Tutorial`, `engine/GameFlow`, `tools/MakeTitleArt`, and changes to `GamePanel`, `Session`, `Prologue`, `DialogueBox`, `Input`, `Pal`, `GoalLine`, `MakeSounds`, `ToolsCheck`, `PuzzleTest`); the new lines are rows of `res/script/script.txt` |
| Simplify | the whisper is the same `DialogueBox` (one typewriter, one timing) in another style, not a second one; the cards' band is `GoalLine.fillBand` (made public), not a copy; the blinks are whole `_blink` pictures, so no coordinates are shared between the tool and the game |
| Encapsulation | the menu's choice and clock, the scene's clock, the flow's stage and the tutorial's progress are private; Session hands the tutorial an immutable `Now` record |
| Abstraction | `Tutorial.Step` says what a card shows, `done()` when it is over; `GameFlow.update` says "the next stage", not how each one works |
| Inheritance | `MakeTitleArt extends ArtTool` |
| Polymorphism | `ArtTool.run()`: `ToolsCheck` runs `MakeTitleArt` through the same call as the others |
| Composition | `GamePanel` HAS a `GameFlow`, which HAS the menu, the scene and later the `Session`; `SirenIntro` and `Prologue` each HAVE a `DialogueBox`; `Session` HAS a `Tutorial` |
| DSA | the menu's wrapping index; timelines (clock modulo a round or a cycle); the tutorial's ordered steps with done-checks; Bayer dithering (the door's wood, the siren's light); value noise; the gouges' `boolean[][]` mask with neighbour tests |
| Test | `PuzzleTest` section 15 (see the Tests table); section 14 now checks the one-line opening, the `INTRO_*` beat and the whisper beat; `ToolsCheck` rebuilds `res/images/title/` (58 files in all) and knows the `siren` name |

## 19. Less text in the chase; that night; the emptied living room; the ending
**The chase says little now**: the lines that repeated the HUD or the goal line are gone ("Run!", the shard count, where the way on is, "No-!"), each line left is said once a game (`Chase.sayOnce`) but "Again..." after a death, and the goal line flashes only for a new goal, not for the same one back after a blackout (`GoalLine.draw`). **After the chase, that night** (`story/scenes/ThatNight`): a knock, Papa opens the front door, a shadow with blue eyes, a shot; Papa falls and his blood spreads; the MC is not in the scene. The MC comes to in **the emptied living room** (`rooms/EmptyLivingRoom`, replacing the hidden room `MemoryRoom`): only the table and the frame, every door locked, the 4th fragment by the front door; the whole photo opens the front door to the boss. **After the boss, no "To be continued"**: the MC's shadow speaks (`SHADOW_*`: Papa's papers are in the safe; it was no encounter), the scene after the shot plays (the gun in Papa's hand, something in the sofa, the call), and the MC wakes in the Present, free to walk, the goal pointing at the safe. Two new speakers, `Shadow` and `Stranger` (tab "???"). Five new sounds, made with `MakeSounds` (372 credits); `Sound.MIX` turns the quiet takes up.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/scenes/ThatNight`, `entity/Actor`, `rooms/EmptyLivingRoom`, and changes to `Chase`, `GoalLine`, `BossFight`, `Session`, `Prologue`, `Script`, `DialogueBox`, `Interactions`, `Room`, `Pal`, `MakeEndgameArt`, `MakeSounds`, `PuzzleTest`) |
| Simplify | one class plays both scenes of that night (they share the actors, the open door, the blood); the stranger is the chase's shadow sheet with its eye colours swapped, not new art; the emptied room is cut from the Past living room by the tool that already cut the old hidden room; the hidden room and its art are deleted, not kept beside it; the wake reuses the Prologue's stand-up frames |
| Encapsulation | the scenes' steps, clock and actors are private: Session asks `playing()`, `darkness()`, `takeLines()`, `takeGoToEmpty()`, `takeGoToPresent()`; the emptied room's front door is private (`openFrontDoor`, `frontDoorOpen`) |
| Abstraction | an `Actor` takes orders (`walkTo`, `sit`, `lieDown`, `face`); how it walks and draws is hidden |
| Inheritance | `Actor extends Entity`; `EmptyLivingRoom extends Room` |
| Polymorphism | `EmptyLivingRoom.draw()` adds the light through the open door; `Actor.draw()` is the `Drawable` call |
| Composition | `Session` HAS a `ThatNight`, which HAS two `Actor`s and a `Hurt` |
| DSA | a set of lines said (each once); timelines; BFS paths for the actors; a sort by feet for drawing; Bayer dithering (the blood's edge, the light at the door) |
| Test | `PuzzleTest` section 7 (the knock, the MC unseen, the emptied room's locked doors, the front door opening) and section 16 (the chase's lines, the goal line, the blue eyes, the blood, the shadow's words, after the shot, waking in the Present, no "To be continued"); `ToolsCheck` rebuilds `res/images/endgame/` (58 files in all) and knows the 5 new sound names |

## 20. Every line gets its time; no stale clue; the water puzzle's arrows
**No line is cut off any more.** The box's own time for a line (typed, then held: `DialogueBox.secondsFor`, the one formula the box itself uses) is now what the scenes with their own clocks wait for: the keepsakes' lines in the Present (`Prologue`, which waited a fixed 3.4 s while they need 4.7 to 5.2 s), the boss's end (the last memory's line was cut at 1.2 s by "It's... getting smaller."; `BossFight.readUntil` now chains each line after the one before), and the parents' whispers (a long one stays up longer than 5 s). **A waiting clue is dropped** when its item is used up or its goal is done before its turn (`Session.stillPoints`), and never shows over a puzzle screen. **The water puzzle's arrows** are easy to see: the goal arrow and the 8 in the darkest ink, thicker; the arrow over the chosen vessel gold with a dark edge, like the cursor.

| Rule | How it follows it |
|---|---|
| Java | all Java (`DialogueBox`, `Prologue`, `BossFight`, `Whisper`, `Session`, `WaterPuzzleView`, `PuzzleTest`) |
| Simplify | one formula for how long a line needs (`DialogueBox.secondsFor`, which the box's own `total()` calls too), used by every scene that times lines itself; no new waiting machinery in the box |
| Encapsulation | the box's timing stays private; scenes ask only `secondsFor(line)` |
| DSA | the clue FIFO now holds the items and is filtered (an `Iterator` loop that removes) when a clue stops pointing anywhere before it is read |
| Test | `PuzzleTest` section 17: the keepsakes wait for their lines, no line of the boss's end cuts off the one before it (checked to fail on the old timing), the longest whisper stays up long enough, a clue whose item was used up is never shown |

## 21. The Present after waking: the key, the safe, the call, two endings
After the MC wakes, the Present house can be explored a little: **a key falls** (`story/scenes/Aftermath`), it opens the office (`rooms/PresentFathersOffice`, the Present art), the **safe** opens with E and gives the **papers**, **a phone call** warns about the MC's mother, then the front door offers **a choice** (`ui/hud/ChoiceBox`): leave the truth behind (**the outside of the apartment**, the mother waiting: `story/scenes/Ending`, `tools/MakeEndingArt`) or let it out (**a newspaper circled in red pen**: the father's truth as the headline, the mother's death below). Each returns to the title; **Play builds a new game** (`Main.newSession`; `GameFlow` stage ENDING; `GamePanel` takes a supplier). The Present now counts as "in the Present" for the look and the footsteps (`Session.inPresent`), while the tutorial and the objectives stay tied to the start (`prologue.inPresent`). F12 jumps to just after the wake.

| Rule | How it follows it |
|---|---|
| Java | all Java (`Aftermath`, `Ending`, `ChoiceBox`, `PresentFathersOffice`, `MakeEndingArt`, and changes to `Session`, `GameFlow`, `GamePanel`, `Main`, `FathersOffice`, `PresentLivingRoom`, `Room`, `Items`, `MakePuzzleArt`, `MakeSounds`, `ToolsCheck`, `PuzzleTest`) |
| Simplify | the Present office is the Past office's walls and furniture again (`addWallsAndFurniture`), not a copy; the office door is the `Door` and key flow that already exists; the choice copies the title menu's pattern in a small class instead of changing the title screen; the newspaper is drawn in code with palette colours and the existing placeholder photo (no new picture file); the mother is the existing walk sheet in an `Actor` |
| Encapsulation | `Aftermath`'s stages and clock are private (Session asks `playing()`, `keyLanded()`, `goal()`, `takeLines()`, `takeDropped()`); the choice and the ending are private to Session (`ending()` is read by GameFlow) |
| Abstraction | Session says "the key fell" / "the papers were taken", not how the call is timed |
| Inheritance | `PresentFathersOffice extends FathersOffice`; `MakeEndingArt extends ArtTool` |
| Polymorphism | `ArtTool.run()`: `ToolsCheck` runs `MakeEndingArt` through the same call; `PresentFathersOffice.setup()` / `describe()` |
| Composition | `Session` HAS an `Aftermath` and (while open) a `ChoiceBox`; `GameFlow` HAS an `Ending` at the end |
| DSA | see the DSA table: staged timeline, wrapping index, ordered dithering |
| Test | `PuzzleTest` section 18 (the key falls and is picked up, the office door takes it, the safe gives the papers, the call's lines and sounds in order with the MC standing still, the front door's choice, both endings, the apartment's lines, the newspaper's banner first, then the red pen, then the mother's item below the circle, back to the title with no game kept); `ToolsCheck` rebuilds `res/images/ending/` and `i_papers` (60 files in all) and knows the 2 new sound names |

## 22. A slower walk, the same speed on a diagonal
The MC walks 1.75 px a tick (was 2), and a diagonal is no longer faster than straight on (it was 2 px on both axes, about 2.8 px a tick): each axis gets `speed / sqrt(2)`. The sprint stays 3 px a tick and is evened out on diagonals the same way.

| Rule | How it follows it |
|---|---|
| Java | all Java (`entity/Player`, and the speed type in `Session.walk`, `Chase.playerSpeed`, `PuzzleTest`) |
| Simplify | one `slide` for walking and sprinting (the old one had a special case to keep the walk on a 2 px grid); `SPEED` stays the one constant for the walk |
| Encapsulation | the two banks are private to `Player`; callers still only call `step` |
| Polymorphism | the `step` overloads are unchanged, the speed is now a `double` |
| DSA | an accumulator per axis (as `entity/Shadow` has): the fraction of a pixel is kept to the next tick, and dropped when the key is let go or a wall stops the MC |
| Test | `PuzzleTest` (chase section): 40 ticks straight and 40 ticks diagonal cover the same distance (within 2 px), less than the old 2 px a tick |

## 23. The small puzzle classes live with their parent
The tiny subclasses, enums and interfaces of the two small puzzles and of the bag's tags moved into their parent's file as `static` nested classes, under the same names (`Move.RotateCW`, `Tag.InUseTag`, ...). 16 files fewer, no behaviour change: `dots/` is 8 files (was 17), `radio/` 5 (was 10), and `ui/` lost `InUseTag.java` and `NotesTag.java`. `Openable` and `Readable` keep their own files: Java does not let a class implement an interface nested in itself ("cyclic inheritance").

| Rule | How it follows it |
|---|---|
| Java | all Java (`dots/Dot` + `Column`, `BlueDot`, `OrangeDot`; `dots/Move` + `RotateCW`, `RotateCCW`; `dots/GameObject` + `Peg`, `Hub`, `PegColor`, `Rotatable`; `radio/PaperItem` + `TickLine`, `Gap`; `radio/Control` + `Dial`, `ConfirmKnob`, `Tunable`; `ui/hud/Tag` + `InUseTag`, `NotesTag`); call sites only gained an `import` |
| Simplify | one family per file: a parent and its 3-10 line children are read together instead of in 4-5 tabs |
| Encapsulation, Abstraction, Inheritance, Polymorphism, Composition | unchanged: every child still `extends` its parent and overrides the same methods, every field is still private; only where the code is written moved |
| DSA | unchanged |
| Test | `PuzzleTest` (the peg board's Solver, the clue case, the radio, the painting, both tags), `ConsoleDemo`, `ToolsCheck`, after a clean `out/` |

## 24. The ui and story folders split by what they are
`ui/` (30 files) and `story/` (16 files) mixed very different things. They are now sub-packages, so each folder holds one kind of class:

| Folder | Holds |
|---|---|
| `ui/` | what every screen uses: `TitleScreen`, `Input`, `Screen`, `Icons` |
| `ui/views/` | the puzzle screens (`View` and its 8 classes) with `Backdrop`, `Note`, `HeldItem` (package-private: only the views use them) |
| `ui/hud/` | what is drawn over the game: `InventoryPanel` (+ the package-private `NotebookPanel`), `Tag`, `GoalLine`, `ObjectiveBanner`, `DialogueBox`, `ChoiceBox`, `Hurt` |
| `ui/fx/` | the palette and the effects: `Pal`, `Fx`, `FragmentFx`, `NightmareFx`, `ShadowVeil`, `Lantern` |
| `story/` | what runs through the whole game: `Chase`, `Tutorial`, `Objectives`, `Keepsake`, `Script` |
| `story/scenes/` | the scenes in order: `SirenIntro`, `Prologue`, `ThatNight`, `Aftermath`, `Ending` |
| `story/boss/` | `BossFight` and its package-private `BossPhase`, `CameraPhase`, `FloorPhase`, `WindPhase`, `Whisper` |

The build command is now `javac -d out src/game/*.java src/game/*/*.java src/game/*/*/*.java` (`run.bat` finds every file by itself).

| Rule | How it follows it |
|---|---|
| Java | all Java; only `package` and `import` lines changed (no code) |
| Simplify | one kind of class per folder; package-private classes moved with the only classes that use them, so nothing had to become public |
| Encapsulation | unchanged: the package-private helpers (`Note`, `HeldItem`, `NotebookPanel`, the boss phases, `Whisper`) stay hidden in their new package |
| Abstraction, Inheritance, Polymorphism, Composition, DSA | unchanged |
| Test | `PuzzleTest`, `ConsoleDemo`, `ToolsCheck`, after a clean `out/` |

## 25. Save points and Continue
The game saves itself, so a player who quits can go on later. A save point is made only at a calm moment (no puzzle screen, scene, choice or flying fragment) and written only when the game got further than the last one:

| Save point | Made when |
|---|---|
| `PAST` | in the Past, each new step done (a fact of `story/Objectives`) or new room announced; it keeps the room and spot the MC is in |
| `CHASE_1`..`CHASE_3` | each chase round is running |
| `EMPTY_ROOM` | the chase is over (with the photo whole, the door to the boss is open) |
| `BOSS_1`..`BOSS_3` | each phase of the boss fight |
| `HOME` | the MC has woken in the Present (the save is kept after an ending, so Continue can try the other one) |

The title menu shows **CONTINUE, NEW GAME, QUIT** when there is a save (`save.txt`, ignored by git), else **PLAY, QUIT**. Continue makes a new game and plays it forward to the save point through the same rules the player uses (`Session.restore`: the radio is tuned, the fragment used on the doors, the water poured along `WaterPuzzle.solution()` ...), so the bag, the doors and the puzzles always agree. The siren scene is skipped and the first line says "Continued from the last save point." The Present before the collapse is never saved (it is short).

| Rule | How it follows it |
|---|---|
| Java | all Java (`engine/SaveGame` new; `Session.savePoint/restore`, `GameFlow`, `TitleScreen`, `Chase.resume`, `BossFight.startAt`, `Objectives.reached()/announced()`, `WaterPuzzle.solution` changed) |
| Simplify | no copy of the puzzles' insides is stored: only the steps done, replayed through the public rules; `Session.jump` (the debug keys) now shares the same small steps (`toEndgame`, `photoWhole`, `enterBoss`, `wakeHome`) as the restore; the test's own water BFS was replaced by `WaterPuzzle.solution()` |
| Encapsulation | `SaveGame`'s fields are final and its file format private to `load()`/`write()`; `Objectives` hands out copies of its sets |
| Abstraction | `GameFlow` only asks `savePoint()`, `isAheadOf()`, `write()`; it never knows what a save holds |
| Inheritance, Polymorphism | unchanged |
| Composition | `GameFlow` has the last `SaveGame` it wrote |
| DSA | ordered enum of stages; `EnumSet` of facts with a subset test (`isAheadOf`); `TreeSet` of rooms; `Properties` map for the file; BFS with a parent map for the water pours |
| Test | `PuzzleTest` section 19 (`saveChecks`), `ConsoleDemo`, `ToolsCheck`, after a clean `out/` |

## 26. `Session` split: clues, fragments, hints and facts have their own classes
`engine/Session` had grown to 880 lines. Four small jobs now live in package-private classes it HAS (it is down to about 785 lines; the save points, the drawing and the sound are the next seams).

| Pillar / part | Where |
|---|---|
| Java | all Java (`engine/ClueTracker`, `engine/FragmentDelivery`, `engine/HintTimer`, `engine/GameFacts`, `engine/Session`, `test/PuzzleTest`) |
| Encapsulation | `ClueTracker` (what was clued and what waits), `FragmentDelivery` (queue, wait, flight) and `HintTimer` (two countdowns and the turn counter) keep their state private; `Session` asks `update()`, `onTheWay()`, `showing()` |
| Abstraction | `GameFacts.of(...)` hands `Session` a plain `EnumSet<Fact>`; `FragmentDelivery.update()` says only "piece N has landed" |
| Composition | `Session` HAS a `ClueTracker`, a `FragmentDelivery` and a `HintTimer` |
| DSA | unchanged (the same `HashSet`, FIFO `ArrayDeque`, `Map` and `EnumSet` as before, now listed under their new classes above) |
| Simplify | `Session` no longer holds the clue map, the 12 fragment/clue fields or the 25-line `facts()`; `facts()` and `fragmentOnTheWay()` stay as one-line delegates because `PuzzleTest` calls them |
| Fix | the hints now really take turns: `HintTimer` moves to the next hint once one has been shown (before, the counter never changed, so the first hint of a room was shown every time) |
| Test | `PuzzleTest` reads the fragment queue through `Session.delivery` (helper `fragQueue`); all checks pass |

**Part 2: Continue in the Past.** The replay of a saved Past (the radio tuned, the doors opened, the mirror, the water, the safe, in the order the house allows) moved from `Session.restorePast` to `engine/PastReplay` (`replay()` then `place()`); `Session` is down to about 750 lines. It keeps `savePoint()` and the stage jumps (`toEndgame`, `wakeHome`, `photoWhole`, `enterBoss`), which change too much of its own state to leave. Pillars: **Composition** (`Session` HAS a `PastReplay`, which shares the puzzles), **Abstraction** (`Session` says "replay this save"; only `PastReplay` knows the order), **DSA** (the facts are an `EnumSet` tested in a fixed order). Test: the existing Continue checks in `PuzzleTest` (a saved Past is replayed to the same bag, doors and puzzles) pass unchanged.

**Part 3: less repeated code.** `Session.takeControls()` replaces four copies of "forget the open screen, deselect the item, close the notebook" (chase, that night, the Present's call, the boss's end). `PuzzleTest` has three small helpers: `fld(class, name)` and `mth(class, name, params...)` (reach a private field or method) and `key(down, vk)` (a key event); they replace about 45 four-part reflection and `new KeyEvent(...)` lines, and the long `java.lang.reflect.` and `java.awt.event.` names are imports now. Simplify (rule 2) only: no behaviour changed; `PuzzleTest` still passes every check.

## 27. `PuzzleTest` split by area
`test/PuzzleTest` (2110 lines) is now a 150-line runner (`main`, `check`, the `fld`/`mth`/`key` helpers, the temp save file) that calls twelve check classes in `src/game/test/`, one per area: `PastHouseChecks`, `SoundChecks`, `EndgameChecks` (chase, emptied room, boss), `StartChecks`, `ScriptChecks`, `NightChecks`, `SaveChecks`, `HomeChecks`, `TextChecks`, `HelpChecks`, `GoalChecks`, `PrologueChecks`. Each is a final class of static methods with a private constructor, and they share helpers through `import static`. The largest is `EndgameChecks` (about 570 lines).

| Pillar / part | Where |
|---|---|
| Java | all Java (`test/PuzzleTest` and the twelve `*Checks` classes) |
| Abstraction | `PuzzleTest.main` says which areas run and in what order; each class knows only its own area |
| Encapsulation | each check class has a private constructor; its helpers are package-private statics |
| Simplify | no check was changed: 415 checks before and 415 after, all passing |
| Test | `java -Djava.awt.headless=true -cp out game.test.PuzzleTest` runs them all, as before |

## 28. `Chase` split by job
`story/Chase` (710 lines) keeps the story of the chase (the steps, the shadow's hunt and lunge, the shards, the rounds, the HUD) and is now about 535 lines. Four jobs moved into package-private classes it HAS:

| Class | Job | Pillar / DSA |
|---|---|---|
| `story/ChaseHouse` | the extra doors, the list of every door and the scrambled pairing (`scramble`, `fair`) | **Encapsulation** (door lists and `pair[]` private); **DSA**: a random matching (shuffled list, `int[] pair`) redrawn until a **BFS** over the rooms reaches all of them |
| `story/FallingFurniture` | the spots that fall, blink and land; the crash, the blocking, the drawing | **Abstraction** + **Polymorphism**: it tells `Chase` what it hit through the `Impact` interface (`onShadow`, `onPlayer`), and `Chase` passes its own; **DSA**: two parallel arrays, a small state machine per spot |
| `story/Stamina` | the sprint bar: drains, refills, winded until 40% is back | **Encapsulation**; **DSA**: one countdown with a hysteresis |
| `story/ChaseArt` | the stateless pixel drawings: the shard's halo, the way on's frame, the HUD shard mark | **Abstraction**; **DSA**: the halo compares a distance level with the 4x4 **Bayer** matrix |

`Chase` keeps `ROOMS`, `EXTRA_DOORS`, `DROPS` and `foot()` as one-line aliases, so the tests and `Session` read the same names. Simplify: no behaviour changed. Test: `PuzzleTest` still passes all 415 checks.

## 29. Art tools: the little duplication that there was
The art tools already share `ArtTool` (paths), `Img` (pixels), `Canvas` (letter maps and shapes) and `Palette`; most of their size is the pixel data itself (sprite maps, colour tables), which cannot be shared. A scan found three small repeats, now one copy each:
- `Img.fillRect(x, y, w, h, argb)` (clipped) replaces `MakeEndingArt.rect` and `MakeEndgameArt.fill`'s own loops.
- `Palette.original(letter)` replaces the two copies of "letter to original room colour" (`MakeEndingArt.c`, `MakeTitleArt.col`) and their `Palette.room()` maps.
- `MakeEndgameArt.fromMap` is `Canvas.fromMap(rows).image()` (it was a second copy of it).
Test: `tools.ToolsCheck` rebuilds every picture and compares it with the shipped art: 60 files, 0 different, so the art is byte for byte the same. Left alone on purpose: the three different dither tests (`MakeEndingArt.bayer`, and the `v * 16 > BAYER` forms in `MakeEndgameArt` and `MakeLivedInArt`), which compare in different directions and would change the art if merged.

## 30. `res/` split by type
`res/` held pictures, sounds and the script at one level. Now: **`res/images/<area>/`** for every picture (`endgame`, `ending`, `items`, `npc`, `past`, `player`, `present`, `story`, `title`, `ui`), **`res/sound/`** and **`res/script/`** unchanged. Every `res/<area>/` path in the game, the tests, the art tools (`res("res", "images", ...)`), `Room` (it prefixes `res/images/` to the picture names rooms give) and these docs was rewritten. Nothing was changed in the art: `tools.ToolsCheck` rebuilds all 60 pictures and finds 0 different; `PuzzleTest` passes all 415 checks; the same set of files exists before and after (checked against a copy taken first, `Tuktok_backup_before_res_split` next to the project folder, which you can delete once you are happy).

## 31. Plain Java syntax (no lambdas, streams, records, arrow-switches or anonymous classes)
The code is written in the simplest everyday Java, so it reads top to bottom with no tricks. Nothing about what the game does changed; the classes, inheritance, interfaces, queues, BFS and the other OOP and DSA uses listed above are all still there.

| Was | Is now |
|---|---|
| `record` types (`Script.Line`, `Objectives.Clue`, `Sound.Data`, `Canvas.P`, the art tools' small tables) | small `static final class`es with a constructor and accessors (`Canvas.P` also has `equals`/`hashCode` so it still works as a set member) |
| `switch` with `->` arrows | ordinary `switch` with `case X:` and `break`/`return`, or an `if`/`else` chain |
| streams (`.stream().map(..).toList()`, `Files.walk`, `anyMatch`...) | `for` loops; folder walking is `FileList.listFiles`/`walkFiles` (plain `File.listFiles` and recursion) |
| lambdas and method references (`h -> usable(..)`, `Main::newSession`, `computeIfAbsent`, `removeIf`, `Comparator.comparingInt`) | named inner classes (`Chase.DropHits`, `GamePanel.Tick`, `Sound.OneShot`, `Main.NewGames`), `get`/`put` on the cache, `Iterator` or backwards `for` loops that remove, and small insertion sorts (stable, so ties keep their order) |
| anonymous classes (`new MouseAdapter() {..}`, `new Impact() {..}`) | named inner classes (`Input.Mouse`, `GamePanel.FocusOnClick`, `GamePanel.DropKeysOnBlur`) |
| `Input.toVirtual` (a function) | `Input.scale` (a number: window pixels per game pixel) |
| `Room.hotspotNear(rect, predicate)` | `Room.hotspotsNear(rect)` (nearest first); `Session` takes the first one it can use |
| `FallingFurniture.update(.., impact, BooleanSupplier)` | the `Impact` interface now also has `roundRuns()` |
| tests: lambdas for `idle`, `keepAway`, `GameFlow` suppliers | plain helpers: `idle`/`idleUntilSaved`, `keepAway(.., NEVER/WHEN_WINDED/WHEN_RESTED)`, `PuzzleTest.FixedSession`/`FreshSessions`, `pressKey` |

Still used on purpose: `Supplier<Session>` as the type of `GameFlow`'s "new game" (implemented by the named class `Main.NewGames`), the interfaces the Java library asks for (`ActionListener`, `ThreadFactory`, `LineListener`, `Runnable`, `Comparable`), and reflection inside the test helpers (`fld`, `mth`) so the tests can look at private state.

Checked with: `javac -Xlint:all` (0 warnings), `PuzzleTest` (415 checks, ALL OK), `ToolsCheck` (60 art files, 0 different) and `ConsoleDemo`.

## 32. The Present has no tutorial: one controls overlay instead
The Present's tutorial (a card at a time for Walk, Look, Notebook, Pages and Bag) is gone. Right after the opening scene a single overlay lists every control, and only ENTER closes it.

| Pillar | Where |
|---|---|
| Java | `story/ControlsCard` (new); `story/Tutorial` shrunk to the Run card; `engine/Session` (`controls`, `controlsUp()`); tests `StartChecks`, `SaveChecks`, `NightChecks.skipOpening` |
| Encapsulation | `ControlsCard` keeps whether it is up private; `update(Input)` is the only way to close it, and only on `CLOSE_KEY` (ENTER) |
| Abstraction | the lines of the overlay are `Tutorial.Row`s (key caps and words), drawn with the same helpers as the Run card |
| Composition | `Session` HAS a `ControlsCard` and a `Tutorial` |
| DSA | a fixed ordered list of rows drawn top to bottom; one boolean; in `Session.update` it is an early return, so the game is frozen behind it (and the closing press does nothing else) |

It is shown when the opening scene ends in the Present; `Session.toEndgame` (every F9-F12 jump and every Continue) ends the opening first, so those never show it.

## 33. The siren's two lights are balanced
In the siren scene the blue light looked dimmer than the red one (the same dots, but blue is a darker colour to the eye). `SirenIntro.BLUE_BOOST` (1.14) throws the blue light a little stronger, so the lit pixels of the two halves of the flash add up to the same brightness (measured in linear luminance over the whole frame: red 716, blue 718). Timing, size and place of the two flashes were already equal and are unchanged. Java only: `story/scenes/SirenIntro` (`light` takes a `strength`).

## 34. No bag in the opening scene; the bag holds 6
- **Opening scene:** while the opening line plays at the start (`Session.openingPlays()`), the tab on the right is drawn empty (`InventoryPanel.renderHidden`): no bag, no book, no tags. It shows from the moment the controls overlay comes up. Later cutscenes keep it.
- **Six places:** `Inventory.CAPACITY` went from 10 to 6 (five slots are still in view, `VISIBLE`, and the bag scrolls by one). The scroll bar and arrows follow from the two numbers. `GoalChecks.tagChecks` scrolls by one instead of two.

## 35. Chase and boss retuned for the walk of 1.75
The walk went from 2 to 1.75 px a tick, which made the shadow relatively faster (1.26 / 1.37 / 1.49 times a walk instead of 1.1 / 1.2 / 1.3) and let the carrying MC keep pace with the camera's frame. The old ratios are restored: `Chase.SHADOW_SPEED` is now {1.925, 2.1, 2.275} and `CameraPhase.CREEP` is 70 (the MC walks about 109 px/s, carrying 82). The sprint (3) is unchanged, so it now beats the shadow by a larger margin. The wind, the floor and the sweep need no change. Java only: `story/Chase`, `story/boss/CameraPhase`, comments in `FloorPhase`, and the numbers in `EndgameChecks`.

## 36. The camera frame can be lost
In the boss's photo phase the frame used to search around where it last saw the MC for as long as the MC stayed in a dark patch, so it was very hard to shake. Now, after `CameraPhase.LOSE_AFTER` (1.5 s) hidden, it gives up and wanders around the top of the room (`HOME_X/HOME_Y`); it sees the MC again the moment the MC steps out of the patch. Java only: `story/boss/CameraPhase` (a `hiddenT` timer and a third target in the same chase-or-search choice).

## 37. The glass stays behind in the Past
Back in the Present after the boss, no memory glass is left in the bag and no fragment animation is pending: `Session.wakeHome` removes all four fragments and clears the delivery. (The goal line and the notebook already show nothing about fragments in the Present.) Java only: `engine/Session`, and one new check in `HomeChecks`.

## 38. Waking in the Present: where the MC passed out
After the boss and that night, the MC wakes in the Present exactly where the MC passed out at the start (in front of the old clock, `Prologue.FALL_X/Y`). `ThatNight.WAKE_X/Y` now simply are those two numbers, so the two places can never drift apart (before, the wake spot was by the front door). Java only: `story/scenes/ThatNight`, one check in `HomeChecks`.


## 39. Every cutscene seen from above; no clue pop-ups
The close-up drawings (the introduction's three flashes, the mirror, the paper, the photo, the phone) are now acted out in the rooms by the little characters. The night Tatay died plays like the first story's knock scene again: the open door, the blue-eyed shadow, the shot, the blood. A new item's clue no longer pops up at the bottom of the screen; the notebook and the goal line still have it.

| Pillar | Where |
|---|---|
| Java | `story/NightArt` (new); `StoryScenes`, `Cutscene`, `Shot` (`fall`, `openDoor`, `shutDoor`), `Figures` (`holding`, `STRANGER`), `Pictures`, `engine/ClueTracker`, `ui/hud/DialogueBox`; tests `HelpChecks`, `TextChecks` |
| Simplify | one way of showing the story (rooms and characters) instead of a separate drawing for each moment: `FlashArt`, `MirrorArt` and `PhoneArt` moved to `old_story/code/`; `ClueTracker` is one set and one map |
| Encapsulation | `Cutscene` keeps whether the door is open and who has fallen private; a scene only says `openDoor()` or `fall(someone)` |
| Abstraction | `Cutscene` asks `NightArt` for an open door or the blood so far; a scene asks `Figures` for someone holding a thing |
| DSA | the pool of blood is an ellipse tested pixel by pixel with an ordered-dither edge |
| Test | `PuzzleTest`: no "Clue:" line ever appears in the box; every story line still comes in the script's order |


## 40. Standing still to read; one attack before the chase
While the answer to something the MC used is on screen, the MC stays put: E or a click finishes the line, then closes it. The chase no longer opens with its own flicker, rising shadow and lunge, which repeated the end of the office memory: it stays black for a moment, then round 1 fades in with "Why are you following me?!".

| Pillar | Where |
|---|---|
| Java | `engine/Session`, `story/LookAround`, `story/Chase`, `entity/Shadow`; tests `TextChecks`, `StoryChecks` |
| Simplify | three steps of the chase's state machine are gone, with `Shadow.lunge`, `Shadow.setRise` and the search for a spot to rise from |
| Encapsulation | `Session` keeps `talking` private; `Chase` is black from its first frame, so no scene has to arrange that |
| Test | `PuzzleTest`: the walking keys do nothing while a line is up; the screen stays black from the office into the chase |
