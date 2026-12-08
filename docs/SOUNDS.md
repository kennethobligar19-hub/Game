# Sounds the game needs

There is **no sound in the game yet**. This is the checklist of what to make or find. Nothing here is in the code.

- **Folder:** put the files in `res/sound/` (music in `res/sound/music/`). The names below are suggestions: pick them once and keep them.
- **Format:** `.wav` plays with Java's built-in `javax.sound.sampled`, so no extra library is needed. Keep effects short and music as loops.
- **Mood:** the Present is almost silent and cold. The Past is warm, faded and dreamy. The endgame is low, heavy and tense.

Tick a box when the file is in the folder.

## Start here (about 20 sounds carry most of the game)
- [ ] `step_wood`, `door_open`, `door_locked`
- [ ] `item_pickup`, `bag_click`, `page_flip`
- [ ] `frag_burst`, `frag_fly`, `frag_land_1` to `frag_land_4`
- [ ] `radio_static`, `radio_music`, `safe_beep`
- [ ] `music_past`, `music_chase`, `music_boss`

## Music and ambience (loops)
| File | Where | What it sounds like |
|---|---|---|
| [ ] `music/present_room` | the Present (living room) | near silence: room tone, a distant clock tick, faint wind |
| [ ] `music/darkening` | looking at the 3 keepsakes | a heartbeat that gets louder and faster, a low muffled ringing |
| [ ] `music/past` | the five Past rooms | warm, faded, dreamy: soft music-box or piano and a gentle hum (one loop, or one per room) |
| [ ] `music/hidden_room` | hidden room | a cold hollow drone with a faint glass shimmer |
| [ ] `music/chase` | the chase | fast heavy pulse, a low breathing growl, rising tension |
| [ ] `music/boss` | the boss fight | a huge low distorted drone (3 calmer variants as each keepsake is given back) |
| [ ] `music/ending` | the shadow shrinks | slow, warm resolution, the drone fading out |

## Player and house
| File | Event |
|---|---|
| [ ] `step_wood`, `step_run`, `step_present` | footsteps (walking, running, the heavier Present) |
| [ ] `door_open`, `door_close` | a door opens or closes (wood creak, latch click) |
| [ ] `door_locked` | a locked door: a short rattle and a dull thunk |
| [ ] `shadow_whisper` | the shadow over a door or the kitchen table; louder when near |
| [ ] `shadow_lifted` | the shadow breaks up (crumbling, with a glass chime) |
| [ ] `remnant_fade` | a parent's remnant fades out (a breathy sigh, a chord that drifts away) |
| [ ] `prompt_tick` | the "press E" prompt shows (tiny and quiet, optional) |

## Bag, notebook and messages
| File | Event |
|---|---|
| [ ] `item_pickup` | pick up an item (a short pop or rustle) |
| [ ] `bag_click`, `bag_putaway` | select an item, put it away (soft click, then a lower click) |
| [ ] `bag_drag`, `bag_drop` | drag an item out of the bag, drop it on the mirror |
| [ ] `page_flip` | open, close or turn the notebook (paper rustle) |
| [ ] `notes_ping` | "Notes updated" |
| [ ] `objective_chime` | a new objective banner (low and soft) |
| [ ] `text_tick` | a message line appears (a faint typewriter tick, optional) |

## Puzzles
| File | Puzzle and event |
|---|---|
| [ ] `radio_static` | bedroom radio: static hiss while unsolved |
| [ ] `radio_dial` | a dial click per step |
| [ ] `radio_crackle` | a wrong dial |
| [ ] `radio_music` | solved: a *click*, then clean music |
| [ ] `mirror_wipe` | bathroom mirror: glass squeak when wiping |
| [ ] `mirror_place` | an item placed (hair tie, ID card, shoes) |
| [ ] `mirror_done` | the mirror is whole (a bright shimmer) |
| [ ] `water_pour`, `water_slosh`, `vessel_set` | kitchen water puzzle |
| [ ] `key_pickup` | the office key (a small jingle) |
| [ ] `safe_beep`, `safe_wrong`, `safe_unlock` | office safe: keypad beep per digit, a wrong buzz, a heavy unlock clunk |
| [ ] `peg_click`, `peg_reset` | vault pegs: a peg slides, a reset |
| [ ] `painting_open` | the vault solved: a mechanism click and the painting swings open |
| [ ] `paper_read` | a paper is read (rustle) |
| [ ] `frame_place` | photo frame: a glass piece placed |
| [ ] `frame_whole` | the photo is whole (a chime), then a low rumble as the boss door appears |

## Fragments
Timings come from `ui/FragmentFx`: burst 0.6 s, hang to 2.0 s, fly to 2.9 s, landing flash to 3.3 s. The player is frozen the whole time.

| File | Moment |
|---|---|
| [ ] `frag_crack` | the puzzle gives in (the 1.5 s wait): a soft crack and tension |
| [ ] `frag_burst` | the burst of light: a bright glass shing |
| [ ] `frag_shimmer` | the hang with sparkles: a quiet airy loop |
| [ ] `frag_fly` | the arc to the bag: a rising whoosh with a tinkling trail |
| [ ] `frag_land_1` to `frag_land_4` | it lands in the slot: one clean glass tink, higher for each fragment |
| [ ] `frag3_drone` | after the 3rd lands: a dark low drone as the chase starts |

## Prologue
| File | Moment |
|---|---|
| [ ] `keepsake_photo`, `keepsake_slippers`, `keepsake_clipping` | looking at each one (a short cold tone; a rustle for the clipping) |
| [ ] `headache` | holding his head (a ringing, a sharp inhale, a groan) |
| [ ] `step_stumble` | the slow uneven walk to the clock |
| [ ] `collapse_thud` | the collapse, then silence |
| [ ] `blackout_swell` | the blackout: a long low swell, then the Past's music fades in |
| [ ] `stand_up` | cloth rustle and a breath |

## Endgame
| File | Moment |
|---|---|
| [ ] `shadow_appear` | the shadow with red eyes appears (a slow deep growl, a sub-bass hit) |
| [ ] `shadow_steps` | the shadow's footsteps, closer as it gets near |
| [ ] `furniture_crash` | falling furniture in the chase |
| [ ] `door_wrong` | a door that leads to the wrong place (a sting) |
| [ ] `door_slam` | the one-way door into the hidden room (a big slam, the music cuts out) |
| [ ] `boss_windup`, `boss_hit`, `boss_debris` | a boss attack: wind-up, impact, debris scatter |
| [ ] `boss_flash_charge`, `boss_flash` | the photo phase's camera flash: a rising whine while the safe square blinks, then a loud shutter and flash |
| [ ] `boss_knock` (x3) | the slippers phase: a deep knock for each of the three waves, lower each time |
| [ ] `boss_paper` | the clipping phase: a papery rush as the wall of text sweeps across |
| [ ] `player_hurt` | a hit: a dull thump and a short ring (the screen shakes and flashes white at the same time) |
| [ ] `chase_heartbeat` | the chase: a heartbeat that gets louder and faster as the shadow gets near (the screen darkens with it) |
| [ ] `door_extra` | the extra doors of rounds 2 and 3 in the kitchen and the office (a heavy creak, different from `door_open`) |
| [ ] `memory_pickup` | pick up a keepsake (a warm chime) |
| [ ] `memory_give` | give one back (a swell) |
| [ ] `boss_stagger` | the boss staggers |
| [ ] `boss_shrink` | the roar fades into a soft exhale as it shrinks into his shadow |
| [ ] `shadow_friend` | the calm tone when it becomes his own shadow |

## When the code is added
A small `Sound` class (one place that plays a file, like `Images` does for pictures) with `play(name)` and `loop(name)`. A missing file should do nothing, so the game still runs while the folder is being filled. When it is added, update `docs/RULES.md` (encapsulation row) and the file tree in `README.md`.
