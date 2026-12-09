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
He wakes in the Living Room, the shadow on the far side: "Run! ...and find the light.". It waits `HEAD_START` (1 s), then hunts him.

## 2. The chase ("the house is scrambled")
- No E, no bag, no notebook. **Arrows / WASD** walk (2 px a tick), **Shift** sprints (3 px a tick). Every door goes through `Chase.travel`.
- **3 rounds, about a minute each.** Each round starts in the Living Room, with the shadow on the far side.
- **The house is scrambled**: every door leads to a door of *another* room, and that door leads back (`Chase.scramble`: the 6 west doors are paired with the 6 east doors in a shuffled order, drawn again until every room can be reached). Every door works the same, and **directions stay true**: out through a west door he comes in through an east door, still facing west, as in a real house. The scramble is new each round but stays the same when he is caught, so what he has learned still counts.
- **Extra doors** (`Chase.EXTRA_DOORS`): while the chase is on, each side room has a second door on the wall opposite its own (bathroom east, kitchen west, office east, bedroom west), so no room is a dead end and the house has as many west doors as east doors. They go again when he reaches the hidden room.
- **Light shards** (`Chase.SHARDS`): 3 per round, in 3 rooms (an 8x8 glowing piece of glass, `res/endgame/shard.png`). Each has a **faint glow**: warm pixels in a dither around it that thin out to `HALO` (11 px) and breathe slowly (`HALO_STRENGTH`). It is drawn over the dark with the shard itself, so a shard can be seen outside his light, and it twinkles. He picks one up by walking over it. The marks top left show how many he has.
- **The goal line** (`ui/GoalLine`, top right, over the wall band so it never covers the floor): "Gather the light shards 1/3", then "Find the open door: Bathroom", or in round 3 "Find the new door in your room" (`Chase.goal()`). A new goal shows brightly with a gold mark for a few seconds, then settles to a faint line.
- **The dark closes in** (`ui/Lantern`): the room is dark except a pool of light around him. It **shrinks as the round goes on** (`LIGHT_DRAIN`, down to `LIGHT_MIN`), each shard gives some back (`SHARD_LIGHT`), and each round starts smaller (`LIGHT_MAX`: 95, 80, 68 px). The screen also gets darker the closer the shadow is (`NEAR_RANGE`, `NEAR_DARK`).
- **The way on**: after the 3rd shard, a door opens somewhere and the message says which room ("A door is open... in the Bathroom.").
  - Rounds 1 and 2: one door glows (`Chase.WAY_ON`: the bathroom's, then the kitchen's extra door). Through it: a blackout, the house is scrambled again, the next round.
  - Round 3: **a door that was never there** glows high on his bedroom's west wall (`Chase.ESCAPE_X/Y`, above the extra door); he has to find his bedroom through the scrambled doors. Through it: the hidden room.
- **The shadow** (`entity/Shadow.java`, a formless wobbling mass, not a copy of the MC) walks the shortest way to him (BFS, `world/Room.findPath`) and comes through any door after him (`FOLLOW_DELAY`: 1.6, 1.2, 0.8 s; if it is already on its way through a door when he takes another, it keeps the time it has left, so hopping back and forth does not hold it off). It searches its way again every 0.4 s, and sooner when its path is nearly used up, so it really closes in. It is **faster than a walk and slower than a sprint** (`SHADOW_SPEED`: 2.2, 2.4, 2.6 px a tick).
- **The sprint** costs stamina (the bar under the hearts; `STAMINA` 2.5 s, refilled at `REFILL` a second while he walks or stands). Empty: he is **winded** (a gasp, the bar blinks) and can only walk until 40% is back (`WIND_BACK`).
- **The lunge**: close (`LUNGE_RANGE` 56 px) and in line with him (same row or column), the shadow stops and flickers for `LUNGE_WARN` (0.4 s), then dashes straight ahead (`DASH_PX` 6 px a tick, up to `DASH_TIME` 0.5 s, stopped by walls). A dash outruns a walk in its line: step out of its line, or sprint. After a lunge it is dazed (`DAZE` 0.8 s); it lunges again after `LUNGE_COOL` (3, 2.5, 2 s).
- **Falling furniture** (`Chase.DROPS`: room, x, y, 0 = crate / 1 = chair): when he comes near a spot (`DROP_NEAR` 40 px), a shadow blinks on the floor, and `DROP_WARN` (1 s) later it lands. On the shadow: it is **stunned** for `STUN` (2 s) and the piece breaks, so lure it over the spot. On him: a heart, and the piece breaks. On bare floor: it stays and blocks the way. Each spot falls once a round. `test/PuzzleTest` checks that with every piece fallen, every door and shard of each room can still be reached.
- **3 hearts** (top left, `ui/Hurt`, the same as the boss fight): a touch, a lunge or furniture costs one, shakes the screen, flashes white, and gives 1.2 s of safety (he blinks); after a touch the shadow stands dazed for `HIT_DAZE` (1 s).
- **The house changes**: each round raises the dream effect (`ui/NightmareFx.setIntensity`: more sway, more glitches, a faint red tint).
- **No hearts left**: black, then **that round starts again**: its shards back, nothing fallen, all the hearts, the same scrambled doors, no intro.

## 3. The hidden room (`rooms/MemoryRoom.java`)
- The door he came through **crumbles away** behind him: there is no way back.
- On the floor: the **4th memory fragment** ("A piece of glass... the last one."). It flies to the bag like the others: "Memory fragment 4 of 4".
- On the table: a **photo frame** with no glass. E opens the picture puzzle (`PUZZLES.md`, "The photo frame").
- When the 4 pieces are in, the photo shows (placeholder: a tall figure and a child in front of the house), and **a door appears** in the east wall.

## 4. The boss (`rooms/TangledRoom.java`, `story/BossFight.java`)
- **The room**: every room of the house at once, torn and jumbled (`src/tools/MakeEndgameArt.java`).
- **The giant shadow** (the same formless mass, giant, writhing in 4 frames) drifts left and right at the top. The door behind him is gone.
- **Bring back the memories**: Papa's photo, then his slippers, then the newspaper clipping. With the memory over his head (it makes him a little slower), E in the glowing spot in front of the shadow gives it back. It reels, he remembers, and the next phase begins.
- **Each phase plays differently** (each is its own class, a `story/BossPhase`; there are no shared attacks):
  - **Phase 1, the photo: the camera looks for him** (`story/CameraPhase`, stealth). A viewfinder (corner brackets, a dotted edge) drifts toward him at 80 px a second (he walks 120, carrying 90). While he is in it a gold bar fills (`CHARGE`, 1 s, `boss_flash_charge`); full, the camera flashes (`boss_flash`) and he loses a heart. Out of it the bar drains. **Dark patches** on the floor (`DARK_PATCHES`) hide him: the frame cannot charge and only searches around where it last saw him. The photo lies at `BossFight.SPOTS[0]` (E picks it up): sneak from patch to patch, there and back.
  - **Phase 2, the slippers: the floor falls away** (`story/FloorPhase`). The floor is a grid of 16x16 tiles. Every 2.2 s the boss knocks (`boss_knock_1` to `3`): the 3x3 tiles around him and 5 more anywhere crack (they blink 0.9 s), then fall (`boss_debris`). A hole closes again after 6 s. Standing on a falling tile or stepping into a hole costs a heart (`boss_hit`), and he is put back on the nearest solid tile. **Glowing slipper footprints** (`SAFE_PATH`) mark tiles that never crack, from where he lands, past the slippers (`SPOTS[1]`, E), and along the row in front of the boss. Only the next 5 prints glow past the furthest one he reached. The path is long and safe; cutting across is quicker.
  - **Phase 3, the clipping: torn up in the wind** (`story/WindPhase`). The clipping is in **4 pieces** drifting around their homes (`PIECE_HOMES`), far apart. He walks over them **in order** (the next one has a gold edge, and the dots on each are its number); any other piece flutters away (`boss_paper`). Every 3.2 s, in turn: a **gust** (arrows at the edge it comes from, 0.8 s, `boss_windup`, then it pushes him and the pieces for 1.5 s), or **the paper sweep** (a wall of text crosses the room with one gap, shown first). A hit drops the last piece he picked up. With all 4 he carries the clipping back.
- **Touching the boss's feet** hurts in every phase.
- **The parents whisper** (`story/Whisper`): his mother or his father whispers a hint for the phase he is in, faintly across the top of the room under the banner, for 5 s ("Mama: \"Anak... stay in the dark. It cannot see you there.\""). The first comes 1.5 s after a phase starts (or starts again), the next after a hit (but not within 8 s of the last), or after 20 s of quiet. Each phase has three lines that take turns: the photo (the dark patches, the gold frame, shadow to shadow), the slippers (the footprints, the knock, the blinking floor), the clipping (the gold edge, the arrows, the gap in the paper). The sound is `remnant_fade`, the sigh of the parents' remnants.
- **The goal line** (top right, the same `ui/GoalLine` as the chase, from `BossFight.goal()`): "Bring back the photo", "Follow the slippers' prints", "Gather the torn clipping 2/4", and "Give it back to the shadow" while he carries one.
- **3 hearts** (top left). A hit costs one, drops what he carries (it goes back to its place), shakes the screen, flashes white, and gives 1.2 s of safety (he blinks). **Carrying a memory makes him a little slower** (one tick in four is a rest, `CARRY_REST`). 0 hearts: black, and **that phase starts again**: the memories already given back stay given back.
- **The ending**: after the third memory the shadow stops attacking, calms, then slowly shrinks (about 7 s) to the size of the MC while the mass turns, pixel by pixel in a dither, into his own shadow: the flat dark silhouette of his sprite (`res/endgame/mc_shadow.png`). It stays standing where the boss stood, then "To be continued...". Timings: `SHRINK_WAIT`, `SHRINK_TIME`, `REST` in `BossFight`; drawn by `BossFight.drawShrink`.
- Tuning: `HEARTS`, `CARRY_REST` in `BossFight`; `CREEP`, `CHARGE`, `DRAIN`, `DARK_PATCHES` in `CameraPhase`; `KNOCK_EVERY`, `CRACK`, `HOLE`, `SCATTER`, `SAFE_PATH` in `FloorPhase`; `EVENT_GAP`, `GUST_*`, `WIND`, `SWEEP_*`, `PIECE_HOMES` in `WindPhase`.

## Testing the endgame quickly
While `engine/Session.DEBUG_SKIP = true`: **F9** starts the chase, **F10** goes to the hidden room, **F11** to the boss fight (the fragments are put in the bag for you). Set it to `false` for a real release.
`test/PuzzleTest` sections 6, 7 and 8 play all of it without a window.

## Story hooks (where the cutscenes and the real words go)
Every one is marked `// STORY:` in the code; the words now are placeholders.
| Beat | Where | Placeholder line |
|---|---|---|
| the shadow appears | `Chase.update` (DIM) | "Something is behind me..." |
| he wakes in the Living Room | `Chase.update` (BLACK) | "Run! ...and find the light." |
| a shard | `Chase.pickShards` | "1 of 3. More light..." |
| the way on opens | `Chase.openWay` | "A door is open... in the Bathroom." / "Something opened... in my room. A door that was never there." |
| the next round | `Chase.update` (SHUFFLE) | "The doors... they've moved." / "Everything moved again. My room... I need to get there." |
| furniture on the shadow | `Chase.land` | "It's stunned... go!" |
| caught | `Chase.hitPlayer` / `Chase.update` (CAUGHT) | "No-!" / "Again... run!" |
| into the hidden room | `Chase.enterHiddenRoom` | "The door... it's gone behind me." |
| the 4th fragment | `engine/Session.use` (frag4_spot) | "A piece of glass... the last one." |
| the photo is whole | `PicturePuzzle.DONE_TEXT` | (the photo's line) |
| the door to the boss | `engine/Session.update` | "A door... where there was only wall." |
| the boss appears | `BossFight.start` | "So this is where you've been hiding." |
| a memory goes back (x3) | `BossFight.GIVE_LINES` | the photo / the slippers / the clipping |
| it shrinks into his shadow | `BossFight.update` (DISSOLVE) | "It's... getting smaller." / "That shape... it's me." |
| he lost the fight | `BossFight.update` (FAIL) | "Not yet. Again." |
| the parents' whispers (3 per phase) | `Whisper.LINES` | "Anak... stay in the dark. It cannot see you there." |
| an item's description and clue | `puzzle/Items`, `Fragments.ITEMS` | "Glass from the bedroom radio. The shadow on the living room's two lower doors fears it..." |
| the end | `BossFight.update` (DISSOLVE), `engine/Session.drawOverlay` | "To be continued..." |

The plan for the cutscene pass: turn `Prologue`'s steps-and-timer pattern into a small scene runner (say, wait, walk to, pose, fade, show a picture) and put a scene at each hook.
