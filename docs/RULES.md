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
| `story/Objectives` | the objective table, the set of announced rooms and the phase are private; `engine/Session` calls `firstVisit()` and `phase()`, the notebook calls `pages()` and `tabbed()` |
| `ui/ObjectiveBanner` | the room, the question and the seconds left are private; `engine/Session` calls `show()`, `tick()` and `draw()` |
| `ui/NightmareFx` | timing and noise state private; `engine/GamePanel` only calls `tick()`, `setIntensity()` and `apply()` |
| `ui/Lantern` | the mask cache is private; `story/Chase` only calls `draw()` |
| `story/Chase`, `story/BossFight` | the round, the phase, the timers, the extra doors, the attack data and the shake / flash timers are private; `engine/Session` asks `shakeX()`, `flash()`, `blinkedOut()`, `mayStep()`, `chaseRound()` |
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
| `tools/Img` | the pixel array is private; `get`, `set`, `crop`, `paste`, `alphaComposite`, `flipH`, `flipV`, `rotateLeft`, `scale` |
| `tools/Canvas` | the letter grid is private; `shape`, `set`, `get`, `outline`, `image` |
| `tools/Palette` | the colour tables are private; `argb(letter)`, `room()`, `grade()` |
| `tools/PyRandom`, `tools/Json` | the generator state / the read position are private; `random`, `range`, `choice` / `Json.parse` |
| `tools/MakeLivedInArt.Finder` | the sprite folders and atlases of the art pack are private; the tool only asks `sprite(name)` |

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
| `tools/Img`, `tools/Canvas` | "crop / flip / scale" and "shape / outline": a tool never touches the pixels directly |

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
| `ArtTool` | `MakeStoryArt`, `MakePuzzleArt`, `MakeRemnantArt`, `MakeEndgameArt`, `MakeLivedInArt` (they share `ROOT`, `res()`, `joinLines()`) |
| Interfaces implemented | `entity/Entity` and `world/Room` implement `entity/Drawable`; the eight `ui/*View` classes implement `View`; `Hub` implements `Rotatable`; `Dial` implements `Tunable`; `ClueCase` implements `Openable`, `ClueFrame` implements `Readable`; `Dot` and `entity/Remnant` implement `Comparable` |

## 4. Polymorphism (same call, different behaviour)
| Call | Where it is overridden | Where it is called |
|---|---|---|
| `world/Room.setup()`, `describe()` | every room class (`rooms/PresentLivingRoom` overrides `rooms/LivingRoom.setup()`) | `world/World.addRoom`, `engine/GamePanel` |
| `entity/Drawable.draw()` | `entity/Player` (sprite sheet), `world/Door` (draws nothing: the door is in the art), `world/ShadowDoor` (paints the shadow over the doorway, dissolving once it is free), `entity/Shadow`, `entity/Remnant` (see-through sprite), `world/Room` (art), `rooms/MemoryRoom` (adds the crumbling door) | `engine/GamePanel.paintComponent` draws every room through the one `room.draw(g)`, and `world/Room.draw` draws each of its doors through the one `door.draw(g)` |
| `world/Door.label()`, `usesUpItem()`, `unlockedMessage()`, `wrongItemMessage()` | `world/ShadowDoor` ("Shadowed door", the fragment is kept, the glass flares, "the shadow doesn't flinch"; the kitchen table's shadow reuses the same two lines) | `puzzle/Interactions.door`, `engine/Session.prompt`: they only ask the door, never which kind it is |
| `Move.apply()` | `RotateCW`, `RotateCCW` | `puzzle/dots/Solver`, `PegPuzzle` |
| `Dot.symbol()`, `colorName()` | `BlueDot`, `OrangeDot` | `ClueCase` |
| `GameObject.describe()` | `Peg`, `Hub` | `Board` |
| `Control.operate()` | `Dial`, `ConfirmKnob` | `Radio.use` |
| `PaperItem.render()` | `TickLine`, `Gap` | `ClueFrame.lines` |
| `Tag.text()`, `centerY()` | `InUseTag` (follows the selected slot), `NotesTag` (the notebook) | `Tag.draw()`, called by `InventoryPanel.render` on every tag in its list |
| `View.update()`, `render()` | `MirrorView`, `PegPuzzleView`, `WaterPuzzleView`, `SafeView`, `PictureView`, `PaperView`, `PaintingView`, `RadioView` | `engine/Session` (it only knows `View`) |
| `Comparable.compareTo()` | `Dot` (by height), `entity/Remnant` (by sort line) | `PriorityQueue` in `ClueCase`, `Collections.sort` in `world/Room` |
| `ArtTool.run()` | every `Make*Art` tool | each tool's `main`, and `ToolsCheck` (it runs them all through the one call) |
| `Supplier<Canvas>` table | `MakePuzzleArt.ITEMS`: one maker per sprite | `MakePuzzleArt.run` calls each one the same way |
| `Result` (picture, depth layer, lines) | `MakeEndgameArt.memoryRoom`, `tangled` | one loop in `MakeEndgameArt.run` writes both |

## 5. Composition (has-a)
| Whole | Has |
|---|---|
| `world/World` | `world/Room`s (a map) and the history stack |
| `world/Room` | `world/Door`s, `world/Hotspot`s, wall `Rectangle`s (listed as `int[][]` tables, added with `addSolids`), props, depth-layer pieces, `entity/Remnant`s |
| `engine/Session` | a `world/World` (Present) and a `world/World` (Past), a `entity/Player`, an `Inventory`, every puzzle, the prologue, the chase, the boss fight, an `ui/ObjectiveBanner` |
| `engine/GamePanel` | a `engine/Session`, an `Input`, a `ui/NightmareFx` |
| `ui/InventoryPanel` | a `List<Tag>` (`InUseTag`, `NotesTag`), a `NotebookPanel`, and the bag it draws |
| `ui/NotebookPanel` | the `Objectives` it shows and the page `Row`s it lays out (objective, heading, question) |
| `ui/MirrorView`, `ui/PictureView` | a `Note` (message) and a `HeldItem` (the dragged thing); the four other puzzle views HAVE a `Note` |
| `Inventory` | `Item`s and notes |
| `puzzle/dots/Board` | 16 `Peg`s and 3 `Hub`s; each `Hub` has a ring of 6 `Peg`s |
| `puzzle/dots/ClueCase` | `Dot`s |
| `puzzle/radio/Radio` | a `Dial`, a map of `Control`s, two queues of stops |
| `puzzle/radio/ClueFrame` | `PaperItem`s |
| `story/Prologue` | `Keepsake`s (`THINGS`) |
| `story/Objectives` | `Objective`s (a short title and the bookmark's questions per room); `engine/Session` has an `Objectives` |
| `tools/Canvas` | a letter grid, made into an `Img` by `image()` |
| `tools/Occluders.Item` | a sprite `Img` and its place in the room |
| `tools/MakeLivedInArt` | `RoomSpec`s (layout, sprites to remove, sprites to swap) and a `Finder` for the art pack |
| `tools/MakeEndgameArt` | `PastRoom`s (art, rectangles, depth layer) and `Result`s |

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
| `story/Objectives` | `LinkedHashMap` room id -> objective (keeps the bookmarks' order), `HashSet` of rooms already announced | the room's title is shown the first time only; `pages()` gives the notebook's bookmarks (Past) or the one current objective (Present, endgame) |
| `story/Prologue` | `Keepsake[]` table, `List<int[]>` path from `world/Room.findPath` | the three childhood things, the walk to the clock |
| `story/Chase` | `String[]` tables (`GLOW`, `COME_OUT`), `int[][][] DROPS`, per-round arrays (`FOLLOW_DELAY`, `SHADOW_PACE`, `LIGHT_RADIUS`), the `Object[][] LOOPS` table, a `List<Door>` of the extra doors | which door glows each round, where furniture falls, how hard each round is, the extra doors; **BFS** through `entity/Shadow` |
| `ui/Lantern` | `HashMap<Integer, BufferedImage>` (radius and darkness -> mask picture) | the pool of light is built once, then only stamped |
| `story/BossFight` | `int[][] SPOTS`, `PATTERN`, `double[]` per-phase tables, `double[] knockGap` | where the memories lie, the attack order (one attack of its own per memory), speed per phase, the gaps of the three knocks |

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

## Tests
| Where | Used for |
|---|---|
| `tools/ToolsCheck` | rebuilds the art of the four tools in a temp folder and checks every picture and `_over.txt` equals the one in `res/` |
| `test/PuzzleTest` (one small method per section: `reachableChecks`, `shadowDoorChecks`, `chainChecks`, `mirrorChecks`, `endgameChecks`, ...) | section 10: the tags (In use follows the selected slot, hides when scrolled out of view; Notes updated shows after an update and goes when the book is opened). Section 9: every room has an objective, given once, one note each; BFS over the floor (every thing reachable), BFS over pours, `HashSet` / `HashMap` / `Deque` checks of every puzzle, the prologue, the chase and the boss |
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
