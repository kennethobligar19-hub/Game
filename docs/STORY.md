# The story, step by step

Part 1 is the prologue (the Present, then the collapse into the Past). Part 2 is the puzzle house (`PUZZLES.md`). Part 3 is the endgame: the shadow chase, the hidden room, the boss (below).

# Part 1. The prologue: from the Present to the Past

The game starts in the **Present** house and, through the MC's collapse, moves into the **Past** (the memory of the same house, where the puzzles are).
Code: `src/game/story/Prologue.java` (the whole scene, its timings and its words), `story/Keepsake.java` (one childhood thing), `PresentLivingRoom.java` (the room).

## What happens
1. **The MC comes in at the front door.** He appears just inside it (`Prologue.START_X/Y`), facing into the room. "Home. After all these years, I came back."
2. **Only the living room.** Every door is locked: the four doorways are walls with a "Locked door" spot, and the front door "shut behind me". The Present has no other rooms.
3. **Three childhood things lie around the room** (placeholders, with a faint glint until looked at):
   | Thing | Where | Sprite |
   |---|---|---|
   | Teddy bear | floor, top left, near the bookshelf | `res/story/m_bear.png` |
   | Crayon drawing | on the rug, left of the sofa | `res/story/m_drawing.png` |
   | Toy car | floor, right of the sofa | `res/story/m_car.png` |
   E on one: the MC says a line, a note goes in the notebook, and the screen **slowly** darkens a little more (about 22 % per thing). They can be found in any order.
4. **After the third one**, the controls are taken away:
   - he stops and holds his head ("Ngh... my head..."). The walk changes to `res/story/mc_headache.png` (one hand on the head, eyes shut).
   - he walks, slowly, to **the old clock** (`Prologue.FALL_X/Y`), around the furniture (a BFS path: `Room.findPath`).
   - he **collapses** (`res/story/mc_fall.png`, row 0: hand on head, both hands and the knees go, kneeling, slumped, on the floor).
   - **blackout**: the screen fades to full black and stays black for a moment.
5. **The Past.** While the screen is black the game switches to the Past house. Same room, same spot. The screen **slowly lights up** (3 s) with him lying there, "...Where am I? It's home... but the way it used to be."
6. **He stands up** (`mc_fall.png`, row 1: lying, eyes open, slumped, kneeling with a hand on the head, rising, standing), and the player has the controls again. From here on it is the puzzle game (`PUZZLES.md`).

## Changing it
- **The three things** (name, sprite, place, what he says, the note): `Prologue.THINGS`. The room adds a spot for each one, and a small solid at the foot of the standing ones.
- **The lines** between things: `Prologue.AFTER`. Opening line: `Session` constructor. Locked door / front door: `Prologue.use`.
- **Timings and darkness**: the constants at the top of `Prologue` (`DARK_PER_THING`, `DARKEN_SPEED`, `HOLD_HEAD`, `FALL_FRAME`, `BLACKOUT_HOLD`, `WAKE_FADE`, `STAND_FRAME`, ...).
- **Where he collapses**: `Prologue.FALL_X/Y` (must be free floor in both living rooms; `PuzzleTest` checks it).
- **The sprites**: `python tools/make_story_art.py` builds all of `res/story/` from `res/player/mc.png`. The MC poses are the MC's own frames with pixels changed (`HAND_FRONT`, `HAND_LEFT`, `KNEEL_LEGS`, ...), so they keep his colours. The three things are small character maps in the room palette (`BEAR`, `DRAWING`, `CAR`). To use your own art instead, replace the PNGs (same sizes: the walk sheet 64x128, the fall sheet 32x32 frames).

## Drawing
- The Present is drawn plain; the dream effect (`NightmareFx`) only starts in the Past.
- The darkness is a black layer over the play area (not the bag), drawn by `GamePanel` from `Session.darkness()`.
- The childhood things are depth sorted with the player (a standing toy hides his feet when he is behind it; the flat drawing is always under him).
- The room line at the top is hidden while the scene plays.

`PuzzleTest` section 5 plays the whole prologue without a window and checks it (every thing reachable, a way to the clock from each, darkness grows, the switch happens once while black, he stands up where he fell).

# Part 3. The endgame (placeholders: the gameplay works; cutscenes and story come later)

## 1. The shadow appears
When the **3rd memory fragment** lands in the bag (`Session.updateFragments`), `story/Chase.java` takes the controls:
the lights flicker, a red-eyed shadow rises out of the floor next to him ("Something is behind me..."), lunges, and everything goes black.
He wakes in the Living Room, the shadow on the far side: "Run!". It waits `HEAD_START` (1 s), then hunts him.

## 2. The chase ("the house shuffles")
- Walking only: no E, no bag, no notebook. Every door goes through `Chase.travel`, which decides where it really leads.
- **3 rounds.** In each, one Living Room door glows (`Chase.GLOW`: bathroom, office, bedroom).
  - Rounds 1 and 2: the glowing door brings him back into the Living Room, out of another door (`Chase.COME_OUT`). The house has shuffled.
  - A **wrong door** leads into its room as usual, but its way out drops him at a random Living Room door.
  - Round 3: the glowing door leads to his bedroom, where **a door that was never there** glows on the west wall (`Chase.ESCAPE_X/Y`).
- **The shadow** (`Shadow.java`) walks the shortest way to him (BFS, `Room.findPath`) at 1.5 px a tick (he does 2), and comes through any door `FOLLOW_DELAY` (1.6 s) after him.
- **Falling furniture**: each round, two things fall in the Living Room (`Chase.DROPS`: x, y, 0 = crate / 1 = chair). A blinking shadow on the floor first, then it lands and blocks the way. `PuzzleTest` checks the glowing door can still be reached from every door.
- **Caught**: black, then the **whole chase starts over** (round 1, nothing fallen, no intro).

## 3. The hidden room (`MemoryRoom.java`)
- The door he came through **crumbles away** behind him: there is no way back.
- On the floor: the **4th memory fragment** ("A piece of glass... the last one."). It flies to the bag like the others: "Memory fragment 4 of 4".
- On the table: a **photo frame** with no glass. E opens the picture puzzle (`PUZZLES.md`, "The photo frame").
- When the 4 pieces are in, the photo shows (placeholder: a tall figure and a child in front of the house), and **a door appears** in the east wall.

## 4. The boss (`TangledRoom.java`, `story/BossFight.java`)
- **The room**: every room of the house at once, torn and jumbled (`tools/make_endgame_art.py`).
- **The giant shadow** drifts left and right at the top. The door behind him is gone.
- **Bring back the memories**: the teddy bear, then the drawing, then the toy car lie somewhere in the room (`BossFight.SPOTS`). E picks one up (he carries it over his head); E again in the glowing spot in front of the shadow gives it back. It reels, he remembers, and the next phase is faster.
- **Its attacks** (each one warns first): **hands** come up from the floor where a dark circle blinks, **a chair is thrown** along a flashing line at his height, and in phase 3 **a wall of darkness sweeps** across the room with one gap.
- **3 hearts** (top left). A hit costs one, drops what he carries (it goes back to its place), and gives 1.2 s of safety. 0 hearts: black, and **the whole fight starts over**.
- After the third memory the shadow dissolves: "To be continued...".
- Tuning: `ATTACK_GAP`, `SPEED`, `PATTERN`, `HEARTS` at the top of `BossFight`.

## Testing the endgame quickly
While `Session.DEBUG_SKIP = true`: **F9** starts the chase, **F10** goes to the hidden room, **F11** to the boss fight (the fragments are put in the bag for you). Set it to `false` for a real release.
`PuzzleTest` sections 6, 7 and 8 play all of it without a window.

## Story hooks (where the cutscenes and the real words go)
Every one is marked `// STORY:` in the code; the words now are placeholders.
| Beat | Where | Placeholder line |
|---|---|---|
| the shadow appears | `Chase.update` (DIM) | "Something is behind me..." |
| he wakes in the Living Room | `Chase.update` (BLACK) | "Run!" |
| caught | `Chase.run` / `Chase.update` (CAUGHT) | "No-!" / "Again... run!" |
| into the hidden room | `Chase.travel` | "The door... it's gone behind me." |
| the 4th fragment | `Session.use` (frag4_spot) | "A piece of glass... the last one." |
| the photo is whole | `PicturePuzzle.DONE_TEXT` | (the photo's line) |
| the door to the boss | `Session.update` | "A door... where there was only wall." |
| the boss appears | `BossFight.start` | "So this is where you've been hiding." |
| a memory goes back (x3) | `BossFight.GIVE_LINES` | the bear / the drawing / the car |
| he lost the fight | `BossFight.update` (FAIL) | "Not yet. Again." |
| the end | `BossFight.update` (DISSOLVE), `Session.drawOverlay` | "To be continued..." |

The plan for the cutscene pass: turn `Prologue`'s steps-and-timer pattern into a small scene runner (say, wait, walk to, pose, fade, show a picture) and put a scene at each hook.
