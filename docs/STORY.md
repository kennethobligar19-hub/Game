# The story, step by step

Part 1 is the prologue (the Present, then the collapse into the Past). Part 2 is the puzzle house (`PUZZLES.md`). Part 3 is the endgame: the shadow chase, the hidden room, the boss (below).

# Part 1. The prologue: from the Present to the Past

The game starts in the **Present** house and, through the MC's collapse, moves into the **Past** (the memory of the same house, where the puzzles are).
Code: `src/game/story/Prologue.java` (the whole scene, its timings and its words), `story/Keepsake.java` (one childhood thing), `rooms/PresentLivingRoom.java` (the room).

## What happens
1. **The MC comes in at the front door.** He appears just inside it (`Prologue.START_X/Y`), facing into the room. "Home. After all these years, I came back."
2. **Only the living room.** Every door is locked: the four doorways are walls with a "Locked door" spot, and the front door "shut behind me". The Present has no other rooms.
3. **Three things that remind him of his father's death lie around the room** (placeholder words, with a faint glint until looked at). The same three come back in the boss fight, in this order:
   | Thing | Where | Sprite |
   |---|---|---|
   | Papa's photo (black ribbon) | floor, top left, near the bookshelf | `res/story/m_photo.png` |
   | Papa's slippers | floor, right of the sofa, "by the door" | `res/story/m_slippers.png` |
   | Newspaper clipping ("killed in a supposed encounter") | on the rug, left of the sofa | `res/story/m_clipping.png` |
   E on one: the MC says a line, a note goes in the notebook, and the screen **slowly** darkens a little more (about 22 % per thing). They can be found in any order.
4. **After the third one**, the controls are taken away:
   - he stops and holds his head ("Ngh... my head..."). The walk changes to `res/story/mc_headache.png` (one hand on the head, eyes shut).
   - he walks, slowly, to **the old clock** (`Prologue.FALL_X/Y`), around the furniture (a BFS path: `world/Room.findPath`).
   - he **collapses** (`res/story/mc_fall.png`, row 0: hand on head, both hands and the knees go, kneeling, slumped, on the floor).
   - **blackout**: the screen fades to full black and stays black for a moment.
5. **The Past.** While the screen is black the game switches to the Past house. Same room, same spot. The screen **slowly lights up** (3 s) with him lying there, "...Where am I? It's home... but the way it used to be."
6. **He stands up** (`mc_fall.png`, row 1: lying, eyes open, slumped, kneeling with a hand on the head, rising, standing), and the player has the controls again. From here on it is the puzzle game (`PUZZLES.md`).

## Changing it
- **The three things** (name, sprite, place, what he says, the note): `Prologue.THINGS`. The room adds a spot for each one, and a small solid at the foot of the standing ones.
- **The lines** between things: `Prologue.AFTER`. Opening line: `engine/Session` constructor. Locked door / front door: `Prologue.use`.
- **Timings and darkness**: the constants at the top of `Prologue` (`DARK_PER_THING`, `DARKEN_SPEED`, `HOLD_HEAD`, `FALL_FRAME`, `BLACKOUT_HOLD`, `WAKE_FADE`, `STAND_FRAME`, ...).
- **Where he collapses**: `Prologue.FALL_X/Y` (must be free floor in both living rooms; `test/PuzzleTest` checks it).
- **The sprites**: `java -cp out tools.MakeStoryArt` builds all of `res/story/` from `res/player/mc.png`. The MC poses are the MC's own frames with pixels changed (`HAND_FRONT`, `HAND_LEFT`, `KNEEL_LEGS`, ...), so they keep his colours. The three things are small character maps in the room palette (`PHOTO`, `SLIPPERS`, `CLIPPING`). To use your own art instead, replace the PNGs (same sizes: the walk sheet 64x128, the fall sheet 32x32 frames).

## Drawing
- The Present is drawn plain; the dream effect (`ui/NightmareFx`) only starts in the Past.
- The darkness is a black layer over the play area (not the bag), drawn by `engine/GamePanel` from `engine/Session.darkness()`.
- The childhood things are depth sorted with the player (a standing toy hides his feet when he is behind it; the flat drawing is always under him).
- The room line at the top is hidden while the scene plays.

`test/PuzzleTest` section 5 plays the whole prologue without a window and checks it (every thing reachable, a way to the clock from each, darkness grows, the switch happens once while black, he stands up where he fell).

## The parents in the Past (remnants)
Every room of the Past has the faint memory of the parents, drawn slightly transparent and perfectly steady (`entity/Remnant.ALPHA`, 0.55; no flicker, no animation). They are not solid and have no E. They are only seen (no lines yet); the place for story is a `// STORY:` hook on a hotspot if you want the MC to react to one. The Present has none.

**They vanish**: when the MC walks up to one (within `Remnant.NOTICE`, 28 px) that parent fades out slowly (`Remnant.FADE_SECONDS`, 4 s) and never comes back; when the 3rd memory fragment lands, every parent still left in the house fades away too (`Session` calls `World.dismissRemnants()`), so the chase, the hidden room and the boss have none.

| Room | Who | What |
|---|---|---|
| MC Bedroom | both | asleep in the bed, heads on the pillow, eyes closed |
| Kitchen | mother | at the stove, her back to us, standing still |
| Kitchen | father | sitting on the chair behind the table (the table hides his lap) |
| Living Room | both | side by side on the sofa, facing the TV (heads and shoulders above the sofa back) |
| Bathroom | mother | in the bathtub, head and shoulders above the water |
| Father's Office | father | at his desk, in the chair, his back to us |

Code: each room's `setup()` calls `addRemnant(new Remnant(sprite, x, y, sortBase))`; `engine/GamePanel` calls `room.drawRemnants(g, feetY, false)` right after `room.draw(g)` (parents behind the MC) and `room.drawRemnants(g, feetY, true)` after `room.drawFront(...)` (parents in front of him: so the bed or the chair, redrawn over the MC, never covers a parent who lies or sits on it). `sortBase` is the depth line: standing furniture whose base is below it is drawn over the remnant (the table over the father's lap), so pick it above the furniture's base to sit in front of it and below to sit behind it. Art: `res/npc/father_walk.png` and `mother_walk.png` are the walk sheets as given; `java -cp out tools.MakeRemnantArt` cuts the poses from them (the sleeping and bath poses get closed eyes).

# Part 3. The endgame (placeholders: the gameplay works; cutscenes and story come later)

## 1. The shadow appears
When the **3rd memory fragment** lands in the bag (`engine/Session.updateFragments`), `story/Chase.java` takes the controls:
the lights flicker, an unnameable shadow with red eyes rises out of the floor next to him ("Something is behind me..."), lunges, and everything goes black.
He wakes in the Living Room, the shadow on the far side: "Run!". It waits `HEAD_START` (1 s), then hunts him.

## 2. The chase ("the house shuffles")
- Walking only: no E, no bag, no notebook. Every door goes through `Chase.travel`, which decides where it really leads.
- **3 rounds.** In each, one Living Room door glows (`Chase.GLOW`: bathroom, office, bedroom).
  - Rounds 1 and 2: the glowing door brings him back into the Living Room, out of another door (`Chase.COME_OUT`). The house has shuffled.
  - A **wrong door** leads into its room as usual, but its way out drops him at a random Living Room door.
  - Round 3: the glowing door leads to his bedroom, where **a door that was never there** glows on the west wall (`Chase.ESCAPE_X/Y`).
- **The shadow** (`entity/Shadow.java`, a formless wobbling mass, not a copy of the MC) walks the shortest way to him (BFS, `world/Room.findPath`) and comes through any door after him. **Each round is harder** (`Chase.FOLLOW_DELAY`, `SHADOW_PACE`, `LIGHT_RADIUS`): it walks at 1.5, 1.6 and 1.7 px a tick (he does 2) and comes through the door 1.6, 1.2 and 0.8 s after him.
- **The dark closes in** (`ui/Lantern`): from the moment he runs, the room is dark except a pool of light around him, smaller each round (95, 75, 58 px). The glowing door is drawn again over the dark, so the way on is always visible. The screen also gets darker the closer the shadow is (`NEAR_RANGE`, `NEAR_DARK`).
- **The house changes**: each round raises the dream effect (`ui/NightmareFx.setIntensity`: more sway, more glitches, a faint red tint).
- **Extra doors** (`Chase.LOOPS`): from round 2 the kitchen gets a door to the bedroom and the office a door to the kitchen, so a wrong door is not a dead end.
- **Falling furniture**: each round, things fall in the Living Room (`Chase.DROPS`: x, y, 0 = crate / 1 = chair; two in round 1, three in rounds 2 and 3, placed to narrow the way to the glowing door). A blinking shadow on the floor first, then it lands and blocks the way. `test/PuzzleTest` checks the glowing door can still be reached from every door.
- **Caught**: black, then **that round starts again** (a checkpoint: round 1 in the Living Room; round 2 or 3 where he came into it, with the shadow coming through the door after him). Nothing fallen, no intro.

## 3. The hidden room (`rooms/MemoryRoom.java`)
- The door he came through **crumbles away** behind him: there is no way back.
- On the floor: the **4th memory fragment** ("A piece of glass... the last one."). It flies to the bag like the others: "Memory fragment 4 of 4".
- On the table: a **photo frame** with no glass. E opens the picture puzzle (`PUZZLES.md`, "The photo frame").
- When the 4 pieces are in, the photo shows (placeholder: a tall figure and a child in front of the house), and **a door appears** in the east wall.

## 4. The boss (`rooms/TangledRoom.java`, `story/BossFight.java`)
- **The room**: every room of the house at once, torn and jumbled (`src/tools/MakeEndgameArt.java`).
- **The giant shadow** (the same formless mass, giant, writhing in 4 frames) drifts left and right at the top. The door behind him is gone.
- **Bring back the memories**: Papa's photo, then his slippers, then the newspaper clipping lie somewhere in the room (`BossFight.SPOTS`). E picks one up (he carries it over his head); E again in the glowing spot in front of the shadow gives it back. It reels, he remembers, and the next phase is faster.
- **Its attacks** (each one warns first): **hands** come up from the floor where a dark circle blinks, **a chair is thrown** along a flashing line at his height, and each memory brings one of its own:
  - phase 1 (the photo): **a camera flash**. A dotted square blinks on the floor; when the room flashes white, anyone outside it is hit (`FLASH_WARN`, `FLASH_SAFE`).
  - phase 2 (the slippers): **three knocks**. Three waves roll down from the boss, 0.8 s apart, each with a gap marked by dotted lines (`KNOCK_*`).
  - phase 3 (the clipping): **a wall of paper** (lines of text) sweeps across the room with one gap.
- **3 hearts** (top left). A hit costs one, drops what he carries (it goes back to its place), shakes the screen, flashes white, and gives 1.2 s of safety (he blinks). **Carrying a memory makes him a little slower** (one tick in four is a rest, `CARRY_REST`). 0 hearts: black, and **that phase starts again**: the memories already given back stay given back.
- **The ending**: after the third memory the shadow stops attacking, calms, then slowly shrinks (about 7 s) to the size of the MC while the mass turns, pixel by pixel in a dither, into his own shadow: the flat dark silhouette of his sprite (`res/endgame/mc_shadow.png`). It stays standing where the boss stood, then "To be continued...". Timings: `SHRINK_WAIT`, `SHRINK_TIME`, `REST` in `BossFight`; drawn by `BossFight.drawShrink`.
- Tuning: `ATTACK_GAP`, `SPEED`, `PATTERN`, `HEARTS` at the top of `BossFight`.

## Testing the endgame quickly
While `engine/Session.DEBUG_SKIP = true`: **F9** starts the chase, **F10** goes to the hidden room, **F11** to the boss fight (the fragments are put in the bag for you). Set it to `false` for a real release.
`test/PuzzleTest` sections 6, 7 and 8 play all of it without a window.

## Story hooks (where the cutscenes and the real words go)
Every one is marked `// STORY:` in the code; the words now are placeholders.
| Beat | Where | Placeholder line |
|---|---|---|
| the shadow appears | `Chase.update` (DIM) | "Something is behind me..." |
| he wakes in the Living Room | `Chase.update` (BLACK) | "Run!" |
| caught | `Chase.run` / `Chase.update` (CAUGHT) | "No-!" / "Again... run!" |
| into the hidden room | `Chase.travel` | "The door... it's gone behind me." |
| the 4th fragment | `engine/Session.use` (frag4_spot) | "A piece of glass... the last one." |
| the photo is whole | `PicturePuzzle.DONE_TEXT` | (the photo's line) |
| the door to the boss | `engine/Session.update` | "A door... where there was only wall." |
| the boss appears | `BossFight.start` | "So this is where you've been hiding." |
| a memory goes back (x3) | `BossFight.GIVE_LINES` | the photo / the slippers / the clipping |
| it shrinks into his shadow | `BossFight.update` (DISSOLVE) | "It's... getting smaller." / "That shape... it's me." |
| he lost the fight | `BossFight.update` (FAIL) | "Not yet. Again." |
| the end | `BossFight.update` (DISSOLVE), `engine/Session.drawOverlay` | "To be continued..." |

The plan for the cutscene pass: turn `Prologue`'s steps-and-timer pattern into a small scene runner (say, wait, walk to, pose, fade, show a picture) and put a scene at each hook.
