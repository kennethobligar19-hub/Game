# Haunted House (Java, Swing) — code lives in `src/game/`

Pixel-art style reference: `STYLE_README.md` (the zip, unpacked in `reference/`). Rooms are separate scenes; only the current room is drawn.
There are two Worlds: the **Present** (only `PresentLivingRoom`) and the **Past** (the five rooms below). `Session` holds the one the player is in;
the prologue (`story/Prologue`) switches from the Present to the Past. See `STORY.md`.

## Run (needs a JDK)
Double-click `run.bat` (or `./run.sh`), or from the project folder:
```
javac -d out src/game/*.java src/game/ui/*.java src/game/puzzle/*.java src/game/puzzle/dots/*.java src/game/puzzle/radio/*.java src/game/story/*.java
java -cp out game.Main                                  # play
java -Djava.awt.headless=true -cp out game.ConsoleDemo  # no window: checks every door of the Past house, shows stack + BFS
java -Djava.awt.headless=true -cp out game.PuzzleTest   # no window: checks every puzzle and the prologue
```
Run from the project folder (art is loaded from `res/`).
Controls: arrows/WASD move, **B** = back (stack), **T** = change the route target shown on screen (BFS).

## Rooms of the Past house (Living Room is the hub)
| Room | Class | Size | Its door | Connects to |
|---|---|---|---|---|
| Living Room | `LivingRoom` | 320x192 | west 1, west 2, east 1, east 2 | all four rooms |
| MC Bedroom | `MCBedroom` | 192x158 | east | Living west 1 |
| Kitchen | `Kitchen` | 244x144 | east | Living west 2 |
| Father's Office | `FathersOffice` | 256x144 | west | Living east 1 |
| Bathroom | `Bathroom` | 144x112 | west | Living east 2 (door swings into the bathroom) |
| Hidden room | `MemoryRoom` | 160x112 | none on the map | reached only from the chase (a one-way door); the boss door appears later |
| Tangled house | `TangledRoom` | 320x192 | none | the boss room, through the hidden room's one-way door |

A **one-way door** (`Door.oneWay()`) has no way back: going through it calls `World.enterAt`, which also clears the back (B) history. Doors can also be added and removed while playing (`Room.addDoorNow` / `removeDoor`), and furniture can fall and block the way (`Room.addTempSolid` / `clearTempSolids`).

Door direction rule: leaving an **east** door arrives at the next room's **west** door, and vice versa. Every link is checked by `ConsoleDemo` (door has a way back, arrival spot is free, door is reachable).
Rooms never connect to each other directly, so MC Bedroom -> Kitchen goes through the hub (BFS shows `[MC_Bedroom, Living_Room, Kitchen]`).

## The 5 pillars (4 classic + composition)
| Pillar | Where |
|---|---|
| Encapsulation | `Entity` private x/y/w/h; `Room` private lists; `World` private rooms/history |
| Abstraction | `Drawable` interface; abstract `Entity` and `Room` |
| Inheritance | `Player`, `Door`, `Shadow` extend `Entity`; all the rooms extend `Room`; `PresentLivingRoom` extends `LivingRoom` |
| Polymorphism | `draw()`, `describe()`, `setup()` overridden per class; rooms drawn via `Room` |
| Composition | `World` has Rooms; `Room` has Doors and wall rectangles; `GamePanel` has World + Player |

## DSA
| Structure | Where | Used for |
|---|---|---|
| Graph | `World` + `Room.doors` (rooms = nodes, doors = edges) | which room connects to which |
| LinkedHashMap | `World.rooms` | find a room by id, keep a stable order |
| Stack (`ArrayDeque`) | `World.history` | back button (B) |
| Queue + BFS | `World.findRoute` | shortest route between rooms (HUD, T) |
| Queue + BFS | `Room.findPath` | the MC's walk to the clock in the prologue; the shadow hunting him in the chase |
| ArrayList / HashSet | solids, doors / held keys | collision scan, input |

## Add a room
1. Make `NewRoom extends Room` with its walls and one `Door` back to `Living_Room`.
2. Add a `Door` to `LivingRoom.setup()` pointing at it, then `world.addRoom(new NewRoom())` in `Main`.
(`assets/Hub_Layout/tools/stage8_other_rooms.py` generated the three newer room classes and their art from `reference/`; collision debug images are in `assets/Hub_Layout/`.)
