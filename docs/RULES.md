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
| `entity/Entity` | `x, y, w, h` private; `getX/getY/getBounds`, `setPosition` is protected |
| `entity/Remnant` | sprite, fade state and sort line private; the room only calls `draw()` and `compareTo()` |
| `world/Room` | the lists (solids, doors, hotspots, props, occluders, temp solids, remnants) are private; callers ask `isBlocked`, `doorTouching`, `hotspotNear`; getters return copies |
| `world/World` | `rooms`, `history`, `current` private; `getHistory()` returns a copy; moves only through `travel`, `goBack`, `enterAt` |
| `world/Hotspot` | area, reach, sprite private; `near()`, `distanceTo()`, `contains()` |
| `world/Door` | target, spawn point, lock state private (`lockedWith`, `isLocked`, `oneWay`) |
| `world/ShadowDoor` | when the shadow was driven off is private; the room only calls `draw()`, the rules only ask `usesUpItem()` / `unlockedMessage()` |
| `ui/ShadowVeil` | keeps no state: it is a pure function of the rectangle, the time and the fade, so nothing can be left half-drawn |
| `puzzle/Interactions` (table shadow) | `tableFreedAt` private; the scene asks `hasShadow`, `shadowed`, `shadowLiftedAt` |
| `story/Keepsake` | fixed once made; whether it was seen is kept by `Prologue` |
| `puzzle/Item` | every field is final (id, name, icon, description, clue); a fragment gets its number through `named()`, never by changing an item |
| `story/Whisper` | the line, the turn and the timers are private; `story/BossFight` calls `phase()`, `nudge()`, `tick()`, `draw()`; the test reads `BossFight.whisper()` |
| `engine/Session` (clues) | the set of items already clued and the queue of clues waiting are private (`updateClues`, `skipClues`) |
| `story/Objectives` | the objective table, the set of announced rooms, the facts reached, the clues per room and the phase are private; `engine/Session` calls `firstVisit()`, `phase()`, `learn()`, `current()`, `hint()`, `clue()`, the notebook calls `pages()`, `tabbed()`, `done()`, `current()`, `hints()`, `finished()`, `clue()` |
| `ui/ObjectiveBanner` | the room, the question and the seconds left are private; `engine/Session` calls `show()`, `tick()` and `draw()` |
| `ui/GoalLine` | the lines shown, how long ago they changed and how far it has stepped aside are private; `engine/Session` calls `tick()` and `draw(g, main, sub, hint, him, left)`, and the chase, the boss and the objectives only say what the goal is (`goal()`, `current()`) |
| `ui/NightmareFx` | timing and noise state private; `engine/GamePanel` only calls `tick()`, `setIntensity()` and `apply()` |
| `ui/Lantern` | the mask cache is private; `story/Chase` only calls `draw()` |
| `story/Chase`, `story/BossFight` | the round, the phase, the timers, the extra doors, the scrambled pairing, the shards, the drop spots, the stamina and the shadow's lunge state are private; `engine/Session` calls `steer()` and asks `playerSpeed()`, `sprinting()`, `shakeX()`, `flash()`, `blinkedOut()`, `mayStep()`, `chaseRound()` |
| `story/CameraPhase`, `FloorPhase`, `WindPhase` | package-private classes; the frame and charge / the tile grid / the pieces, wind and sweep are private; `BossFight` only calls `reset()`, `update()`, the two draws and `dropped()`; the phases reach the fight only through package-private `hit()`, `hurt()`, `carryAll()`; tests read through `BossFight` (`cameraCharge()`, `tileFallen()`, `piecesHeld()`, `windX()` ...) |
| `ui/Hurt` | the hearts, the safe time after a hit and the shake / flash timers are private; the scene calls `hit()`, `tick()`, `refill()`, the game panel asks `shakeX()`, `flash()`, `blinkedOut()` |
| `entity/Shadow` | the path, the speed and its left-over bank, the warning flag are private; `Chase` calls `chase()`, `dash()`, `setSpeed()`, `setWarning()`, `halt()` |
| `puzzle/Inventory` | items, notes, selection, scroll private; `add`, `has`, `select`, `ensureVisible` |
| `puzzle/Fragments` | `earned[]` private; `newlyEarned`, `nextNumber` |
| `puzzle/WaterPuzzle` | `level[]`, `started`, `solved` private; `pour()` is the only way to change it |
| `puzzle/dots/Peg` | colour private; `getColor/setColor` |
| `puzzle/dots/Dot` | `y` and column private |
| `puzzle/dots/Board`, `Hub` | pegs, hubs and rings private; `rotateClockwise/CounterClockwise`, `encode/decode` |
| `puzzle/dots/ClueCase` | the dots are private; `ordered()` hands out a copy, so looking never destroys the clue |
| `puzzle/radio/Radio` | `remaining`, `history`, `solved` private; the knob calls package-private `lockIn()` |
| `ui/Input` | the three key sets are private; `tappedKey`, `poll`, `clear` |
| `ui/NotesTag` | the unread flag is private; `InventoryPanel` calls `mark()` (a new objective) and `clear()` (the book was opened) |
| `ui/InUseTag` | keeps no state; the selected slot is worked out from the bag by a private method |
| `ui/InventoryPanel` | the tag list, `notesTag`, the drag state and the bag scroll are private; `Session` only calls `notesUpdated()` |
| `ui/NotebookPanel` | the open flag, the open bookmark, the scroll and the page layout are private; `InventoryPanel` calls `toggle()`, `click()`, `update()`, `render()` |
| `ui/Note`, `ui/HeldItem` | the message text and its timer / the dragged item and mouse position; the puzzle views only call `say`, `tick`, `text`, `draw` / `hold`, `release` |
| `ui/Icons`, `ui/Backdrop` | the image caches are private statics |
| `Images` | has no state and a private constructor; the only door to the disk for pictures: `load`, `loadOrBlank` |
| `Sound` | the file cache, the running loops, the music, the log and the sound thread are private; callers only name a sound: `play`, `loop` + `endFrame`, `music` (the tests read `recent()`, a copy) |
| `tools/Img` | the pixel array is private; `get`, `set`, `crop`, `paste`, `alphaComposite`, `flipH`, `flipV`, `rotateLeft`, `scale` |
| `tools/Canvas` | the letter grid is private; `shape`, `set`, `get`, `outline`, `image` |
| `tools/Palette` | the colour tables are private; `argb(letter)`, `room()`, `grade()` |
| `tools/PyRandom`, `tools/Json` | the generator state / the read position are private; `random`, `range`, `choice` / `Json.parse` |
| `tools/MakeLivedInArt.Finder` | the sprite folders and atlases of the art pack are private; the tool only asks `sprite(name)` |
| `tools/ElevenLabs` | the API key and the HTTP client are private; `MakeSounds` only asks `creditsLeft()` and `sound(prompt, seconds, loop)` |

## 2. Abstraction (say what, not how)
| Where | The abstraction |
|---|---|
| `entity/Drawable` (interface) | anything that can be drawn has `draw(Graphics2D)` |
| `entity/Entity` (abstract) | something with a position and size; never made directly |
| `world/Room` (abstract) | `setup()` and `describe()` are abstract; every room fills them in |
| `ui/Tag` (abstract) | a label beside the tab: `text(inv)` says what, `centerY(inv)` says where; `draw()` is the one look |
| `ui/View` (interface) | a full-screen puzzle: `update`, `render`, `done` (+ default methods for the bag) |
| `puzzle/dots/Dot` (abstract) | `symbol()`, `colorName()` |
| `puzzle/dots/GameObject` (abstract) | a named thing on the peg board that can `describe()` itself |
| `puzzle/dots/Move` (abstract) | `apply(Board)`, `label()` |
| `puzzle/dots/Rotatable`, `puzzle/dots/Openable` (interfaces) | "can be turned", "has a door that opens" |
| `puzzle/radio/Control` (abstract) | `operate(Radio, arg)` |
| `puzzle/radio/PaperItem` (abstract) | `render()`, `isLine()` |
| `puzzle/radio/Tunable`, `puzzle/radio/Readable` (interfaces) | "can be tuned to a stop", "has lines to read" |
| `tools/ArtTool` (abstract) | `run(args)`: what a tool builds, not how |
| `story/BossPhase` (abstract) | one phase of the boss fight: `reset()`, `update()`, `drawUnder()`, `drawOver()`, `dropped()`; `BossFight` never knows which phase it is running |
| `story/Objectives` | `learn(facts)` and `current(room)`: Session says what is true, the objectives say what to show; neither knows how the other works out its part |
| `tools/Img`, `tools/Canvas` | "crop / flip / scale" and "shape / outline": a tool never touches the pixels directly |
| `tools/ElevenLabs` | "a sound for this text, this long": `MakeSounds` never builds a request itself |
| `ui/Hurt` | "he was hit": `hit()` takes a heart, shakes, flashes, plays the sound and makes him safe for a moment; the chase and the boss never do those steps themselves |
| `entity/Shadow` | "hunt him" (`chase`), "straight on until a wall" (`dash`), "stop" (`halt`): `Chase` never walks its path itself |

## 3. Inheritance (is-a)
| Parent | Children |
|---|---|
| `entity/Entity` | `entity/Player`, `entity/Shadow`, `world/Door`, `entity/Remnant` |
| `world/Door` | `world/ShadowDoor` (a door covered by a shadow that a memory fragment drives off) |
| `world/Room` | `rooms/LivingRoom`, `rooms/MCBedroom`, `rooms/Kitchen`, `rooms/Bathroom`, `rooms/FathersOffice`, `rooms/MemoryRoom`, `rooms/TangledRoom` |
| `rooms/LivingRoom` | `rooms/PresentLivingRoom` (same walls and furniture, other art, locked doors) |
| `ui/Tag` | `ui/InUseTag`, `ui/NotesTag` |
| `Dot` | `BlueDot`, `OrangeDot` |
| `GameObject` | `Peg`, `Hub` |
| `Move` | `RotateCW`, `RotateCCW` |
| `Control` | `Dial`, `ConfirmKnob` |
| `PaperItem` | `TickLine`, `Gap` |
| Swing | `GamePanel extends JPanel`, `ui/Input extends KeyAdapter` |
| `ArtTool` | `MakeStoryArt`, `MakePuzzleArt`, `MakeRemnantArt`, `MakeEndgameArt`, `MakeLivedInArt`, `MakeSounds` (they share `ROOT`, `res()`, `joinLines()`) |
| `story/BossPhase` | `story/CameraPhase` (the photo), `story/FloorPhase` (the slippers), `story/WindPhase` (the clipping); they share the link to the fight and `near()` |
| Interfaces implemented | `entity/Entity` and `world/Room` implement `entity/Drawable`; the eight `ui/*View` classes implement `View`; `Hub` implements `Rotatable`; `Dial` implements `Tunable`; `ClueCase` implements `Openable`, `ClueFrame` implements `Readable`; `Dot` and `entity/Remnant` implement `Comparable` |

## 4. Polymorphism (same call, different behaviour)
| Call | Where it is overridden | Where it is called |
|---|---|---|
| `world/Room.setup()`, `describe()` | every room class (`rooms/PresentLivingRoom` overrides `rooms/LivingRoom.setup()`) | `world/World.addRoom`, `engine/GamePanel` |
| `entity/Drawable.draw()` | `entity/Player` (sprite sheet), `world/Door` (draws nothing: the door is in the art), `world/ShadowDoor` (paints the shadow over the doorway, dissolving once it is free), `entity/Shadow`, `entity/Remnant` (see-through sprite), `world/Room` (art), `rooms/MemoryRoom` (adds the crumbling door) | `engine/GamePanel.paintComponent` draws every room through the one `room.draw(g)`, and `world/Room.draw` draws each of its doors through the one `door.draw(g)` |
| `world/Door.label()`, `usesUpItem()`, `unlockedMessage()`, `wrongItemMessage()`, `unlockSound()`, `whispers()` | `world/ShadowDoor` ("Shadowed door", the fragment is kept, the glass flares, "the shadow doesn't flinch", it crumbles away with `shadow_lifted`, a shadow whispers over it while it is shut; the kitchen table's shadow reuses the same two lines) | `puzzle/Interactions.door`, `engine/Session.prompt`, `engine/Session.updateSound`: they only ask the door, never which kind it is |
| `entity/Player.step(dx, dy, room)` / `step(dx, dy, room, speed)` (**overloading**) | one name, two forms: walking (2 px) or the chase's sprint (3 px, a blocked step tries a shorter one) | `engine/Session.walk` |
| `story/BossPhase.reset()`, `update()`, `drawUnder()`, `drawOver()`, `dropped()` | `CameraPhase` (the viewfinder hunts him, dark patches hide him), `FloorPhase` (tiles crack and fall, the slipper path holds), `WindPhase` (pieces in order, gusts, the paper sweep; a hit gives back one piece) | `story/BossFight.update` and `draw`, through `phases[phase]` |
| `Move.apply()` | `RotateCW`, `RotateCCW` | `puzzle/dots/Solver`, `PegPuzzle` |
| `Dot.symbol()`, `colorName()` | `BlueDot`, `OrangeDot` | `ClueCase` |
| `GameObject.describe()` | `Peg`, `Hub` | `Board` |
| `Control.operate()` | `Dial`, `ConfirmKnob` | `Radio.use` |
| `PaperItem.render()` | `TickLine`, `Gap` | `ClueFrame.lines` |
| `Tag.text()`, `centerY()` | `InUseTag` (follows the selected slot), `NotesTag` (the notebook) | `Tag.draw()`, called by `InventoryPanel.render` on every tag in its list |
| `View.update()`, `render()` | `MirrorView`, `PegPuzzleView`, `WaterPuzzleView`, `SafeView`, `PictureView`, `PaperView`, `PaintingView`, `RadioView` | `engine/Session` (it only knows `View`) |
| `Comparable.compareTo()` | `Dot` (by height), `entity/Remnant` (by sort line) | `PriorityQueue` in `ClueCase`, `Collections.sort` in `world/Room` |
| `ArtTool.run()` | every `Make*Art` tool and `MakeSounds` | each tool's `main`, and `ToolsCheck` (it runs the four art tools through the one call) |
| `Supplier<Canvas>` table | `MakePuzzleArt.ITEMS`: one maker per sprite | `MakePuzzleArt.run` calls each one the same way |
| `Result` (picture, depth layer, lines) | `MakeEndgameArt.memoryRoom`, `tangled` | one loop in `MakeEndgameArt.run` writes both |

## 5. Composition (has-a)
| Whole | Has |
|---|---|
| `world/World` | `world/Room`s (a map) and the history stack |
| `world/Room` | `world/Door`s, `world/Hotspot`s, wall `Rectangle`s (listed as `int[][]` tables, added with `addSolids`), props, depth-layer pieces, `entity/Remnant`s |
| `engine/Session` | a `world/World` (Present) and a `world/World` (Past), a `entity/Player`, an `Inventory`, every puzzle, the prologue, the chase, the boss fight, an `ui/ObjectiveBanner`, a `ui/GoalLine` |
| `engine/GamePanel` | a `engine/Session`, an `Input`, a `ui/NightmareFx` |
| `story/Chase` | a `entity/Shadow`, a `ui/Hurt` (hearts, shake, flash) and the list of extra `world/Door`s |
| `story/BossFight` | a `ui/Hurt` (the same hearts, shake and flash as the chase: one copy), its three `BossPhase`s (`CameraPhase`, `FloorPhase`, `WindPhase`) and a `story/Whisper` (the parents' hints) |
| `ui/InventoryPanel` | a `List<Tag>` (`InUseTag`, `NotesTag`), a `NotebookPanel`, and the bag it draws |
| `ui/NotebookPanel` | the `Objectives` it shows and the page `Row`s it lays out (step done, current step, heading, clue, hint) |
| `ui/MirrorView`, `ui/PictureView` | a `Note` (message) and a `HeldItem` (the dragged thing); the four other puzzle views HAVE a `Note` |
| `Inventory` | `Item`s and notes |
| `puzzle/dots/Board` | 16 `Peg`s and 3 `Hub`s; each `Hub` has a ring of 6 `Peg`s |
| `puzzle/dots/ClueCase` | `Dot`s |
| `puzzle/radio/Radio` | a `Dial`, a map of `Control`s, two queues of stops |
| `puzzle/radio/ClueFrame` | `PaperItem`s |
| `story/Prologue` | `Keepsake`s (`THINGS`) |
| `story/Objectives` | `Objective`s (per room: its `Step`s in order and the bookmark's questions); each `Step` has its text, the `Fact` that finishes it and its hints; `engine/Session` has an `Objectives` |
| `tools/Canvas` | a letter grid, made into an `Img` by `image()` |
| `tools/Occluders.Item` | a sprite `Img` and its place in the room |
| `tools/MakeLivedInArt` | `RoomSpec`s (layout, sprites to remove, sprites to swap) and a `Finder` for the art pack |
| `tools/MakeEndgameArt` | `PastRoom`s (art, rectangles, depth layer) and `Result`s |
| `tools/MakeSounds` | an `ElevenLabs` client, the `Sound` table and the `Variant` table |

---

# Where the data structures and algorithms (DSA) are (every one)

## Graph, stack, queue, BFS (the house and the walking)
| Where | Structure / algorithm | Used for |
|---|---|---|
| `world/World.rooms` | `LinkedHashMap<String, Room>` | find a room by id, keep the order they were added |
| `world/World` + `world/Room.doors` | **graph**: rooms are nodes, doors are edges | which room connects to which |
| `world/World.history` | **stack** (`ArrayDeque`, push / pop) | the **B** (back) key |
| `world/World.findRoute` | **queue + BFS** (`LinkedList` queue, `HashMap` of parents) | shortest route between two rooms (the **T** route target in the HUD) |
| `world/Room.findPath` | **BFS** over the floor (`ArrayDeque` queue, `HashMap` came-from, `LinkedList` path) | the MC's walk to the clock (`Prologue`), the shadow hunting him (`entity/Shadow`, every 24 ticks) |
| `engine/Session.targetIndex` | index modulo the room count | cycle the route target with **T** |

## Lists, sorting, caches (the room and the screen)
| Where | Structure / algorithm | Used for |
|---|---|---|
| `world/Room.solids`, `doors`, `hotspots`, `props`, `tempSolids` | `ArrayList` (linear scan) | collision, doors, "what can I use here" (`hotspotNear` picks the nearest) |
| `world/Room.occluders` | `ArrayList` sorted with a `Comparator` (by base line) | **painter's algorithm**: furniture is drawn back to front, so it hides the player correctly (`drawFront`) |
| `world/Room.remnants` | `ArrayList` sorted by `Comparable` (`Collections.sort`) | the parents are drawn back to front, then the furniture in front of each (`drawRemnants`, split in two passes around the player: painter's algorithm) |
| `entity/Remnant.CACHE`, `ui/Icons.CACHE`, `ui/Backdrop.CACHE` | `HashMap<String, BufferedImage>` | load each picture once |
| `ui/Input` | three `HashSet<Integer>` (held, pending, tapped keys) | key state without duplicates |
| `Sound.CACHE` | `HashMap<String, Data>`, a missing file kept as `MISSING` | each sound read from disk once, and a missing one never looked for again |
| `Sound.LOOPS` / `WANTED` | `Map` of running loops vs. a `Set` of loops asked for this frame (a **set difference** in `endFrame`) | a loop sounds exactly while its reason lasts (the radio screen is open, he stands by a shadow, the fragment hangs, the shadow is near) |
| `Sound.LOG`, `Sound.LAST` | bounded `ArrayDeque` (drop the oldest), `HashMap` name -> last time | the requests for the tests; the same sound twice in one moment plays once |
| `Sound.PLAYER` | a single-thread **work queue** (`ExecutorService`) | a one-shot's line is opened off the game's thread |
| `ui/FragmentFx.trail` | `ArrayDeque` used as a sliding window (add first, drop last, max 16) | the pixel trail behind a flying fragment |
| `engine/Session.fragQueue` | `ArrayDeque` as a **FIFO queue** | fragments earned together play one after the other |
| `ui/Fx.BAYER` | 4x4 `int[][]` matrix | **ordered dithering** (fog, photo, fade, nightmare effect, the shadows over a door and over the kitchen table in `ui/ShadowVeil`, and their dissolve): one shared copy |
| `ui/Pal` | `int[][]` colour table | the shared palette |

## The puzzles
| Where | Structure / algorithm | Used for |
|---|---|---|
| `puzzle/Inventory.items` | `ArrayList` with a capacity (10) and a scroll window (5 visible) | the bag |
| `ui/InUseTag` | **sliding window**: selected index minus the first visible index is the slot, valid only in 0..4 | "In use" sits level with the selected slot and hides when it is scrolled out of view |
| `ui/InventoryPanel.tags` | immutable `List<Tag>`, one loop | every tag beside the tab is drawn the same way (`In use`, `Notes updated`) |
| `ui/NotesTag` | one boolean **dirty flag** (set by an event, cleared by the reader) | "Notes updated" shows from a new objective until the book is opened |
| `story/Chase.halo` | per pixel, the distance to the shard sets a level that is compared with the 4x4 **Bayer matrix** (`ui/Fx.BAYER`): an ordered-dither glow with no transparency | the faint glow around each light shard |
| `ui/GoalLine` | one timer since the goal last changed (bright, then a linear fade to faint); the bands fade out through the 4x4 **Bayer matrix** (ordered dither); greedy word wrap into a narrow side column (title 2 lines, objective 4); an eased value for stepping aside over him; a rectangle test against his sprite | the goal line in the corner, laid out like a quest tracker |
| `engine/Session` (clues) | a `HashSet` of item ids already clued and one of clue words already said (each once), a **FIFO queue** (`ArrayDeque`) of clues waiting for the line on screen to end, a `Map` item -> the fact that retires its clue (`CLUE_ENDS`) | the clue after each new item, never wiping out the line before it, never pointing at something done |
| `ui/InventoryPanel` (card) | a linear scan of the 5 visible slots for the one under the mouse (the card shows only while it hovers) | the item's description card |
| `engine/Session` (stuck) | one countdown of free play with no progress, one for how long the hint shows, and a turn counter (modulo the room's hints) | the hint when stuck |
| `ui/ObjectiveBanner` | a countdown timer drives an **easing curve** (time left -> slide position and fade), and the same timer draws the shrinking time bar | the "NEW OBJECTIVE" banner slides in, waits and slides out |
| `puzzle/Fragments` | `boolean[] earned`, `Item[]`, `String[]` tables | which of the 4 glass pieces were earned (the number is how many, not which) |
| `puzzle/WaterPuzzle` | `int[]` state, **BFS** with `ArrayDeque` + `HashSet` of states (`reachable`, `solvable`, `deadEnds`) | proves the 8-in-the-pitcher puzzle can be solved and never gets stuck |
| `puzzle/dots/Board` | **bitmask** `encode()` / `decode()` (16 pegs in one int) | a whole board is one number |
| `puzzle/dots/Solver` | **BFS** over bitmask states: `Queue`, `HashMap` parent state, `HashMap` parent move, `Deque` as a stack to rebuild the moves in order | the shortest solution of the peg board |
| `puzzle/dots/ClueCase` | **`PriorityQueue`** (min-heap by height), `TreeMap` rows, `LinkedHashMap` colour counts | dots always come out top to bottom, grouped by row |
| `puzzle/radio/Radio` | `Queue` (stops still needed), `Deque` as a **stack** (stops locked in), `LinkedHashMap` controls | the 8-stop sequence; a wrong stop refills the queue |
| `puzzle/radio/ClueFrame` | `List` + `TreeMap` frequency | the painting's ticks decoded into the secret order |
| `puzzle/MirrorPuzzle`, `Items`, `Interactions` | `String[]` tables, ids, a switch on the hotspot id | which item goes on which part of the mirror, and every rule of use |

## The story
| Where | Structure / algorithm | Used for |
|---|---|---|
| `story/Objectives` | `LinkedHashMap` room id -> objective (keeps the bookmarks' order), `HashSet` of rooms already announced, `HashMap` room id -> the last clue found there, an **`EnumSet<Fact>` that only grows** (facts once reached stay), per room an ordered `Step[]` scanned for the first step not done | the room's objective is shown the first time only; `pages()` gives the notebook's bookmarks (Past) or the one current objective (Present, endgame); `current()` is the step to show |
| `story/Prologue` | `Keepsake[]` table, `List<int[]>` path from `world/Room.findPath` | the three childhood things, the walk to the clock |
| `story/Chase` | the scrambled house: a `List<Door>` of every door and an `int[] pair` (a **random matching of the west doors to the east doors**, the east list `Collections.shuffle`d then paired with the west list, so directions stay true, drawn again until **BFS** over the rooms reaches all five); tables `EXTRA_DOORS`, `WAY_ON`, `Object[][][] SHARDS`, `Object[][] DROPS` (+ `int[]` / `double[]` state per spot); per-round arrays (`FOLLOW_DELAY`, `SHADOW_SPEED`, `LUNGE_COOL`, `LIGHT_MAX`); the shadow's lunge is a small **state machine** (`enum Hunt`: hunt, warn, dash, dazed) | where every door leads (learnable within a round, new each round), where the shards lie and furniture falls, how hard each round is; **BFS** through `entity/Shadow` |
| `entity/Shadow` | a left-over **bank** (accumulator) of px | a speed that is not a whole number of 2 px path steps (2.2, 2.4, 2.6 px a tick) |
| `ui/Lantern` | `HashMap<Integer, BufferedImage>` (radius and darkness -> mask picture) | the pool of light is built once, then only stamped |
| `story/BossFight` | `int[][] SPOTS`, a `BossPhase[]` indexed by the phase | where the photo and the slippers lie; the phase of the moment is one array look-up |
| `story/CameraPhase` | `int[][] DARK_PATCHES` (rectangles, a point-in-rectangle test) | where he can hide from the viewfinder |
| `story/FloorPhase` | a **2D grid** (`double[][]` crack and hole timers, a `boolean[][]` of the safe tiles built from the `SAFE_PATH` list); a knock is a 3x3 **neighbourhood walk**; putting him back is a **linear scan** for the nearest solid tile | the floor that falls away, the slipper path |
| `story/WindPhase` | parallel `double[]` arrays for the pieces, taken **in order by one index** (`held`): the pieces below it are held, the next is `held` itself | the torn clipping; a hit gives back the last piece (`held--`) |
| `story/Whisper` | a `String[][]` table (phase -> "who|words" lines), a turn index taken modulo the phase's lines, three timers (until the next, since the last = the cool-down, how long it still shows) | the parents' hints in the boss fight |

## The art tools (`src/tools/`)
| Where | Structure / algorithm | Used for |
|---|---|---|
| `Img` | flat `int[]` (ARGB), index maps | crop, paste, flips, a quarter turn and nearest-neighbour scaling without blending (no new colours) |
| `Canvas` | `HashSet<P>` cells (union, difference, "is this cell in?"), `char[][]` grid | shapes (rectangles, ellipses), light from the top-left, the 1 px outline |
| `Palette` | `LinkedHashMap` letter -> colour, `TreeSet` (sorted, no duplicates), the 4x4 Bayer matrix | the 32 colours, the Past grade, the sorted palette for "nearest colour", ordered dithering |
| `PyRandom` | `int[624]` Mersenne Twister state, rejection sampling | the boss room's random strips and blocks (seed 404), the same numbers as before |
| `Json` | recursive descent, `LinkedHashMap` / `ArrayList` | reading the layout and atlas files of the art pack |
| `MakePuzzleArt` | `LinkedHashMap<String, Supplier<Canvas>>`, `int[]` crack tables, `HashSet` pieces | every item sprite, the four pieces of the pane |
| `MakeStoryArt` | `List<String>` frames, `Map` letter <-> colour (and back), `subList` slices | the headache walk (`headacheSheet`), the fall (`fallSheet`), the three childhood things (`thingsArt`) |
| `MakeRemnantArt` | `Map` row name -> row, an alpha threshold, a `Lids` record table (which rows close the eyes) | the parents' poses cut from the walk sheets |
| `MakeEndgameArt` | `List` of `FloorBlock` candidates, `PyRandom`, `List` sorted palette + min search, `HashMap` colour cache | the boss room, the hidden room, the shadow and the boss |
| `MakeLivedInArt` | `HashSet` / `HashMap` (remove, swap), stable sort by (layer, base line) = **painter's algorithm**, brute-force best-patch search, `HashMap` colour cache | tidying the rooms, the depth layers, the graded vignette |
| `Occluders` | `List` of lines, base line as the sort key | the `_over.png` / `_over.txt` depth layers |
| `MakeSounds` | ordered `List` of `Sound` records (most important first), a **greedy budget** check before every call, kept as running totals (`Budget`: the larger of the estimate and what the account shows, which can lag but never runs ahead), **linear-interpolation resampling** | the sounds of `docs/SOUNDS.md` within the credit budget; the pitch variants (fragment landings, knocks, calmer boss loops) for free |

## Tests
| Where | Used for |
|---|---|
| `tools/ToolsCheck` | rebuilds the art of the four tools in a temp folder and checks every picture and `_over.txt` equals the one in `res/`; checks the pitch shift of `MakeSounds` (`resampleCheck`), and that every sound name the game asks for is one `MakeSounds` makes and the other way round (`soundNameCheck`) |
| `test/PuzzleTest` (one small method per section: `reachableChecks`, `shadowDoorChecks`, `chainChecks`, `mirrorChecks`, `endgameChecks`, `soundChecks`, `helpChecks`, ...) | section 13: the help (every item described, the fragments name their shadow, a clue waits for the line before it and is kept by its room, the parents' whispers and their cool-down). Section 11: the sounds, through `Sound`'s log (a missing file, loops that end with their reason, the music, a fragment's four sounds, footsteps, doors, the boss). Section 10: the tags (In use follows the selected slot, hides when scrolled out of view; Notes updated shows after an update and goes when the book is opened). Section 9: every room has an objective, given once, one note each; BFS over the floor (every thing reachable), BFS over pours, `HashSet` / `HashMap` / `Deque` checks of every puzzle, the prologue, the chase and the boss |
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
| Polymorphism | `run()` overridden per tool; `Supplier<Canvas>` table; one `Result` loop |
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

## 4. Father-death objects, the formless shadow, the shrink into his shadow

| Rule | How it follows it |
|---|---|
| Java | the art stays in `tools/MakeStoryArt` and `tools/MakeEndgameArt`; `ToolsCheck` rebuilds all 56 pictures and they match `res/` |
| Simplify | the chaser, the boss and the MC's shadow share one `mass(...)` method; one method (`BossFight.drawShrink`) draws the shrink and the final resting shadow (p = 1); the Present things and the boss memories are the same `Prologue.THINGS` table |
| Encapsulation | ball tables and field levels are private to `MakeEndgameArt`; `BossFight` keeps `restX` and `endLines` private |
| Abstraction | `Ball` and `Eye` records say what the mass is made of; `Shadow` and `BossFight` only load a sheet |
| Composition | `BossFight` has a boss sheet and the MC's shadow picture; the mass has `Ball`s and `Eye`s |
| DSA | metaball field (summed smooth falloff per lump) for a formless shape, wobble from sin/cos of the frame phase; the shrink samples two pictures (nearest neighbour) and picks per pixel with the 4x4 Bayer matrix (ordered dithering); smoothstep eases the size |
| Test | `test/PuzzleTest` section 8: after the 3rd memory it is beaten but still shrinking 2 s later, and ends within 12 s |

---

## 5. "In use" and "Notes updated"

The selected slot is a little darker (it was white), "In use" shows beside it, and "Notes updated" shows beside the notebook from a new objective until the book is opened.

| Rule | How it follows it |
|---|---|
| Java | all Java (`ui/Tag`, `ui/InUseTag`, `ui/NotesTag`) |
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

While a fragment is waiting to fly, flying, or showing its landing flash, he cannot walk, use a door or press E (the bag and the notebook still work). It ends when the animation is over.

| Rule | How it follows it |
|---|---|
| Java | all Java (`engine/Session`) |
| Simplify | one test `fragmentOnTheWay()` (queue not empty, or a fragment animation still playing) and one `freezePlayer()` that stands him idle and clears the "press E" prompts; one early return in `update` |
| Encapsulation | both methods are private to `Session` |
| Test | `test/PuzzleTest.fragmentLockChecks` (section 4b): holds the left key while a fragment waits and flies, the MC does not move; once the flash is over, he walks again. `PuzzleTest` now has 229 checks |

---

## 8. A better chase and boss fight

No restart from zero any more, a chase that gets harder, a room that goes dark around him, and boss attacks that belong to each memory.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/Chase`, `story/BossFight`, `entity/Shadow`, `ui/Lantern`, `ui/NightmareFx`, `engine/GamePanel`, `engine/Session`) |
| Simplify | per-round values are small arrays indexed by one `level()`; every boss attack is one `PATTERN` entry, one `case`, one draw method; `restart(p, w, round)` and `restartPhase(p)` are the only restart paths |
| Encapsulation | `ui/Lantern` keeps its cache private; the boss keeps its shake, flash and carry state private and gives `Session` only small questions |
| Abstraction | `Session` and `GamePanel` ask "how much shake / flash / light", not how it is made |
| Inheritance | `Shadow` is still an `Entity`; unchanged |
| Polymorphism | unchanged (rooms and entities are still drawn through `Room` and `Drawable`) |
| Composition | `Chase` HAS a `Shadow` and a list of extra `Door`s; `GamePanel` has the `NightmareFx` and now sets its intensity |
| DSA | BFS for the shadow (unchanged, paced per round), a `HashMap` cache for the lantern masks, the `LOOPS` and `PATTERN` tables |
| Test | `test/PuzzleTest` sections 6 and 8: the checkpoints (round 2 and 3, the boss phase), the extra doors can be reached and land on free floor, the lantern is light near him and dark far away, a higher pace is faster, carrying slows him, a hit shakes / flashes / blinks, and every phase's attacks run and draw for 40 s |

---

## 9. The sounds, made with ElevenLabs

`tools/MakeSounds` asks the ElevenLabs sound-effects API for every sound of `docs/SOUNDS.md` and writes them as `.wav` in `res/sound/`, inside a credit budget (the free plan's 10,000 a month).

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

`game/Sound` plays the files of `res/sound/` (made by `tools/MakeSounds`) at every event of `docs/SOUNDS.md`. A missing file plays nothing, so the game is the same while the folder is empty; without a screen (the tests) no audio line is opened, the requests are only logged.

| Rule | How it follows it |
|---|---|
| Java | all Java, `javax.sound.sampled` only (no library) |
| Simplify | one small class like `Images` (`play`, `loop`, `music`); the music and the loops are worked out fresh every frame in one method (`Session.updateSound`, called first so no early return skips it), so nothing has to remember to stop them; the rules only *choose* a sound (`Interactions.Result.withSound`), the scene plays it; one helper for "a timer just passed this moment" (`ui/Fx.crossed`) and one for footsteps (`Session.walk`, `Player.footDown`); two names nothing would play (`notes_ping`, `music/boss_4`) were dropped from `MakeSounds` |
| Encapsulation | `Sound` keeps its cache, loops, music, log and thread private |
| Polymorphism | `world/Door.unlockSound()` and `whispers()`, overridden by `world/ShadowDoor`: `Session` never asks which kind of door it is |
| DSA | `HashMap` cache, a set difference of the loops asked for and running, a bounded `ArrayDeque` log, a single-thread work queue; small `..._SOUNDS` tables (`FragmentFx`, `BossFight`, `Prologue`) and `Session.BOSS_MUSIC` |
| Test | `PuzzleTest` section 11 (through the log); `ToolsCheck.soundNameCheck` (every name in the game is made by `MakeSounds`, and every name made is played); by hand, a probe with test tones in a temporary folder (`-Dsound.root=...`, never in `res/sound/`, which `MakeSounds` would then skip): a clip opens, a missing file gives none, 120 footsteps in a row still free their lines, `play()` takes about 0.25 ms |

---

## 11. A harder chase: a scrambled house, shards, sprint, lunges, traps, hearts

The old chase could be won by walking away (the shadow was slower) toward a door that always glowed. Now each of the 3 rounds (about a minute each):
the house is **scrambled** (every door leads to a door of another room and back; the same for every door, new each round, kept when he is caught),
he looks for **3 light shards** while his light shrinks (each shard gives some back; the 3rd opens the way on: a glowing door, or in round 3 the door that was never there),
the shadow is faster than a walk and slower than a **sprint** (Shift, with stamina; empty = winded), it **lunges** when he is close and in line (it flickers first: step aside),
**furniture** falls where he walks (on the shadow: stunned; on him: a heart; else it blocks), and he has **3 hearts** (no hearts: the round starts over).

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/Chase`, `entity/Shadow`, `entity/Player`, `ui/Hurt`, `engine/Session`, `tools/MakeEndgameArt`, `tools/MakeSounds`) |
| Simplify | every door goes through one rule (`Chase.travel`: look up the pair); `GLOW`, `COME_OUT` and `LOOPS` are gone; the boss fight's hearts, shake, flash and blink moved into one class (`ui/Hurt`) that the chase uses too, so there is one copy; the shadow's `setPace` (rest 1 tick in N) became a plain speed in px a tick |
| Encapsulation | `Chase` keeps the pairing, shards, drops, stamina and lunge state private; `Hurt` keeps the hearts and timers; `Shadow` keeps its path and speed bank |
| Abstraction | `Hurt.hit()` says "he was hit" (heart, shake, flash, sound, safe time); `Shadow.dash()` says "straight on until a wall" |
| Inheritance | `Shadow` and `Player` are still `Entity`s |
| Polymorphism | overloading: `Player.step(dx, dy, room)` and `step(dx, dy, room, speed)`; walking keeps its 2 px grid, a sprint step that is blocked tries a shorter one |
| Composition | `Chase` HAS a `Shadow`, a `Hurt` and the extra doors; `BossFight` HAS a `Hurt` |
| DSA | a random **matching of west doors to east doors** (`int[] pair`; out through a west door, in through an east one), redrawn until **BFS** over the rooms reaches all five; an `enum` state machine for the lunge; a px **bank** for a speed between whole steps; the shadow searches its path (BFS) again sooner when the old one is nearly used up (else a fast shadow stood waiting about 40 px behind a walking MC); per-round tables; the lantern radius in 4 px steps so its `HashMap` mask cache stays small |
| Test | `PuzzleTest` section 6: the shadow outruns a walk and loses to a sprint, and closes in on a walking MC; hopping between doors does not hold it off; 12 doors; every round's scramble is fair (`scrambled`); with every piece of furniture fallen each door lands on free floor and reaches every door and shard of its room; a door and its pair lead to each other; the light shrinks and a shard gives some back; stamina, winded, back again; a lunge missed (dazed) and taken (a heart); furniture on bare floor, on the shadow, on him; caught = the round again with the same doors; the three rounds, the lantern, the escape door, the extra doors gone. The new art is checked by `ToolsCheck` (`shard.png`), the two new sounds (`shadow_lunge`, `winded`) by `soundNameCheck` |

---
## 12. The boss fight: three phases, each its own
Each memory now has its own way to be won. There are no shared attacks: the hands and the thrown chair are gone.
- **The photo:** a camera viewfinder hunts him, and dark patches hide him (stealth).
- **The slippers:** the floor cracks and falls around him, and glowing slipper footprints show the tiles that hold.
- **The clipping:** it is torn into 4 pieces. He takes them in order while gusts push him and the paper wall sweeps the room.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/BossFight`, `story/BossPhase`, `CameraPhase`, `FloorPhase`, `WindPhase`, `tools/MakeEndgameArt`, `test/PuzzleTest`) |
| Simplify | `BossFight` lost the attack machinery: `HANDS`, `THROW`, `FLASH`, `KNOCK`, `PATTERN`, `ATTACK_GAP`, `SPEED`, the hand and chair drawing. Each phase keeps only what it needs. `hand.png` was used by nothing any more, so it is gone from `MakeEndgameArt` and `res/endgame/`. No new sounds: every boss sound has a place in a phase (`ToolsCheck.soundNameCheck`) |
| Encapsulation | the phases are package-private classes with private state. They reach the fight only through package-private `hit()`, `hurt()` and `carryAll()`. Tests read through `BossFight`'s small getters |
| Abstraction | `BossPhase` says what a phase does (`reset`, `update`, `drawUnder`, `drawOver`, `dropped`); `BossFight` keeps what they share (the steps, the hearts, the hand-in, the boss, the ending) |
| Inheritance | `CameraPhase`, `FloorPhase` and `WindPhase` are `BossPhase`s |
| Polymorphism | `BossFight` updates and draws `phases[phase]` without knowing which it is. `dropped()` is overridden only where a hit means more than "the memory goes back" (`WindPhase`: one piece blows home) |
| Composition | `BossFight` HAS a `Hurt` and its three `BossPhase`s |
| DSA | phase 1: a list of rectangles with a point-in-rectangle test. Phase 2: a 2D grid of crack and hole timers, a 3x3 neighbourhood walk per knock, a linear scan for the nearest solid tile, and the safe tiles as a `boolean[][]` built from an ordered path list. Phase 3: parallel arrays taken in order by one index, and a px bank for the wind's push |
| Test | `PuzzleTest` section 8: the patches, the slipper path (it starts where he lands, is one walk of free tiles, passes the slippers and reaches the boss wherever it drifts) and the piece homes are reachable. Phase 1: the open floor is flashed, a patch is never charged. Phase 2: off the path the floor falls under him (a heart, put back on solid floor), on it nothing does, and holes close. Phase 3: a gust pushes him, pieces only in order, all 4 = carrying. The whole fight is won, a loss restarts the phase, and every phase runs and draws for 40 s. Section 11: the boss's sounds (camera charge and flash). The art is checked by `ToolsCheck` |

---
## 13. The shards glow, and a goal line for gathering
In the chase each light shard has a faint glow that shows through the dark. While he gathers things (the chase's shards, the boss's memories and the clipping's pieces), one short line in the top right says what to gather and how many he has.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/Chase`, `story/BossFight`, `story/WindPhase`, `ui/GoalLine`, `engine/Session`, `test/PuzzleTest`) |
| Simplify | one `GoalLine` draws the goal for both scenes; the chase and the boss only return a `String` from `goal()`. The glow reuses `Fx.BAYER` and the palette's gold, and the old twinkle stays |
| Encapsulation | `GoalLine` keeps its text and timer private; `Chase` keeps the name of the way on's room private (`wayRoom`) |
| Abstraction | `goal()` says what he has to do, not how it is drawn; `GoalLine.draw(g, goal)` says where and how |
| Composition | `engine/Session` HAS a `GoalLine` |
| DSA | the glow is an ordered dither: distance -> level -> compared with the Bayer matrix. The goal line uses one timer (bright, then a linear fade) |
| Test | `PuzzleTest` section 6: the goal counts the shards 0/3 to 2/3, then names the room of the open door. Section 8: the boss's goals, and the clipping counts its pieces. The goal line draws only in the top right corner, over the wall |

---
## 14. The objective is always on screen, moves on with progress, and hints when he is stuck
Before this, a room's objective showed once as a 7 s banner and then lived only in the notebook, and it never changed as he made progress. Now:
- **Steps:** each room's objective is a list of steps finished by facts of the game, and they tick off as he goes.
- **The goal line:** it always shows the main goal (the memory fragments so far) and the room's current step.
- **Hints:** after 90 s with no progress, the goal line shows one of the room's hints.

| Rule | How it follows it |
|---|---|
| Java | all Java (`story/Objectives`, `engine/Session`, `ui/GoalLine`, `ui/NotebookPanel`, `puzzle/Interactions`, `test/PuzzleTest`) |
| Simplify | one `GoalLine` serves the whole game (the Past, the chase, the boss). The facts are read from the puzzles that already exist (`Session.facts()`), so there is no second copy of the game's state. The notebook draws the same steps the goal line shows. `Interactions.tableFree()` became public instead of adding another flag |
| Encapsulation | `Objectives` keeps the facts reached private and hands out only steps. `GoalLine` keeps its lines, age and step-aside state. The stuck timers are private to `Session` |
| Abstraction | `learn(facts)` / `current(room)`: Session says what is true, the objectives say what to show |
| Composition | `Objective` HAS `Step`s; `Session` HAS an `Objectives` and a `GoalLine` |
| DSA | an `EnumSet<Fact>` that only grows; an ordered array of steps scanned for the first not done; a countdown of free play with no progress, a hint timer and a turn counter (modulo the hints); a rectangle test of the lines against his sprite |
| Test | `PuzzleTest` section 12: every step has words and every fact finishes one. A step done out of order is ticked but the first unfinished one stays current. Learning twice is no progress, and a fact that turns false keeps its step. Hints start with the current step's own. Every fact = every room done. In a real game the goal line waits for the banner, shows 0/4 and the room's step, and moves on when the doors are freed. 90 s without progress shows a hint, and progress ends it. The longest text fits the view and covers no walkable floor in any room, left or right. It fades to 20% over him |

---
## 15. Help for the player: clues, item descriptions, a clearer notebook, the parents' whispers, a quest-tracker goal line
From the playtest notes:
- **Clues:** each item from a puzzle gives a riddle about where to go next.
- **Shadows:** each fragment says which shadow it drives off.
- **Notebook:** it now shows plainly whether a task is done.
- **Descriptions:** each item says what it is.
- **Whispers:** in the boss fight, the MC's mother or father whispers hints.
- **Goal line:** it is laid out like a game's quest tracker, as a narrow column on the side of the view (a title on a band that fades out, then a diamond and the objective), never across the top.
- **Small objects he can walk through:** left as they are, as the notes allow.

| Rule | How it follows it |
|---|---|
| Java | all Java (`puzzle/Item`, `Items`, `Fragments`, `story/Objectives`, `story/Whisper`, `story/BossFight`, `engine/Session`, `ui/GoalLine`, `ui/InventoryPanel`, `ui/NotebookPanel`, `test/PuzzleTest`) |
| Simplify | the description and the clue live on the `Item` itself, so there is no second table to keep in step; `Fragments.item()` became one call (`named()`); the notebook's CLUE and HINTS share one `section()` method; the whisper reuses an existing sound (`remnant_fade`), so `MakeSounds` needs nothing new; the fights hide the bag's tags with the flag the panel already had (`showName`) |
| Encapsulation | `Item`'s fields are final; `Whisper` keeps its line and timers private; `Session` keeps the clued set and the clue queue; `Objectives` keeps the clues per room |
| Abstraction | the goal line still only takes two strings; `BossFight` says "a phase began" / "he was hit" and `Whisper` decides when to speak |
| Composition | `BossFight` HAS a `Whisper`; `Item` has its description and clue |
| DSA | a `HashSet` of clued items, a `HashSet` of clue words already said, and a FIFO `ArrayDeque` of clues waiting; a `HashMap` room -> clue with the fact that retires it (a `Map` item -> fact, `Session.CLUE_ENDS`), so a clue never points at something already done; a `String[][]` of whispers with a turn index modulo its row and a cool-down timer; the goal line's bands fade out through the Bayer matrix; a linear scan for the slot under the mouse |
| Test | `PuzzleTest` section 13: every item (11) has a description and its card fits, and shows only while the mouse is over its slot; the radio's fragment names the doors and the mirror's the kitchen table; in a real game a new item's clue waits for "Memory fragment 2 of 4 is in your bag.", shows once (the same words not again for the hair tie), the finished room's goal line shows it, and a clue whose door is already open is never shown ("all done here", crossed out in the notebook); a clue retires when its fact is reached; the notebook draws a finished room; a long objective is cut to two lines; each phase opens with its own whisper, a hit inside the cool-down brings none and a later hit brings the next line. Section 12: the goal line is a side column (at most about 130 x 47 px) that covers no floor in the smaller rooms and steps aside in the living room; the fights' title on the right covers no floor anywhere |
