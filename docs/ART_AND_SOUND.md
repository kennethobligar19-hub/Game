> **Notice:** the first story was replaced. Rows about the title menu, the Present, the siren scene, the keepsakes, the photo frame and the old endings are history. The art rules, the puzzle sounds and the chase and boss sounds still apply; the new story's sounds are listed under "The story's sounds".

# Art and sound

The pixel-art rules every picture follows (the first half), and the checklist of sounds the game plays, how `tools/MakeSounds` makes them and how `game/Sound` plays them (the second half).

# Pixel art style reference (read this first)

**The original art pack (a zip of five rooms; it is not kept in this folder) is the single style reference for everything we make.** Match it; reuse its sprites before drawing new ones. `tools.MakeLivedInArt <ref_dir>` takes the path of the unpacked pack.

`tools.MakeMemoryArt` makes `res/images/memory/` (the rooms the memory cutscenes show) from `res/images/past/`: it gives every pixel back the colour it had before the Past's fade. Run it again whenever the Past rooms change.

## Zip contents (existing rooms)
| Room | Canvas (w x h) | Tiles | Doors |
|---|---|---|---|
| Living_Room (**hub**) | 320x192 | 20x12 | 2 west + 2 east (8x32), south exit, stairs-down trigger |
| Bathroom | 144x112 | 9x7 | 1 west (8x32 at 0,64) |
| Kitchen | 244x144 | - | 1 east (236,96) |
| Fathers_Office | 256x144 | - | 1 west (0,96) |
| MC_Bedroom | 192x158 | - | 1 east (184,96) |

Each room folder has `sprites/` (one PNG each), `sheet_*.png` + `atlas_*.json` (sprite sheets, 4 px gutter), `Room_Layouts/` (layout PNG + JSON, plus a tilegrid overlay), `tools/` (python generators), and notes.

## Style rules
- **Tile:** 16x16 px. Rooms are whole tiles. Sprites are multiples of 8 px (usually 16/32/48).
- **Palette:** one shared 32-colour palette, nothing outside it (`#140e0c #281f1f #2f2626 #3b2417 #5a3a26 #7d553a #8a6a3a #c9a15a #483d3c #5c4c4a #675550 #7b665f #867067 #917a70 #ac958b #c0a69a #d5b9aa #592f2f #4b2728 #6b3a37 #3f2022 #382d2d #3f3534 #524543 #715d56 #9c867c #2b3a3d #475a5c #6d8283 #4a5a3c #2f3a2b #6b7a4f`).
- **Alpha:** only 0 or 255 (no semi-transparency, no anti-aliasing). Nearest-neighbour scaling only.
- **Shading:** light from the top-left; 1 px dark outline; warm browns, desaturated, worn/ransacked mood.
- **View:** top-down 3/4. Back wall = top 2 tile rows, floor below, thin side walls (8 px) with poles.
- **Layer order:** WALL/FLOOR, FLOOR_DECAL, WALL_DECAL, OBJ_YSORT (by base y), FLOOR_PROP, OBJ_OVERLAY.
- **Reuse first:** props are shared across rooms (e.g. `frame_family`, `plant_small`, `cobweb_corner`, `floor_stain_a`, `chair_study`, `trunk_wood`, `bookshelf_office_a`).
- Every room ships a layout JSON with doorways, triggers, placements and collision rects; validate "0 pixels off-palette, 0 non 0/255 alpha" after generating.

## Accent exceptions (outside the palette on purpose)
Only these, so they stand out from everything else:
- the shadow's red eyes (`ui/fx/ShadowVeil.EYE`, and the shadow sprites' eye colours);
- the siren's light in the siren scene: `Pal.SIREN_RED` and `Pal.SIREN_BLUE` (`story/scenes/SirenIntro`);
- the stranger's blue eyes that night: `Pal.STRANGER_EYE` and `Pal.STRANGER_GLOW` (`story/Figures.STRANGER`, the shadow sheet's red eye colours swapped as it loads).
The proposal's pink accents are the palette's muted reds instead (`#6b3a37`, `#592f2f`): the drips on the title door, the rule under "(Knock Knock)", Papa's blood that night. The ending's apartment, seen from outside (`res/images/ending/apartment.png`), and the newspaper (drawn in code, `story/scenes/Ending`) use only palette colours (page `#ac958b`, panel `#d5b9aa`, ink `#281f1f`, rule `#7b665f`); the one exception is the red pen that circles the article, which uses the siren's red (`Pal.SIREN_RED`, already used by the siren scene).

## The title art
`tools/MakeTitleArt` -> `res/images/title/`: `backdrop.png` (352x192), the proposal's key art redrawn in pixels: dark vertical planks (value-noise grain dithered to a six-colour wood ramp, lit in the middle of the right side), TUKTOK gouged in with tapering strokes (dark grooves, a shadowed top-left wall, a lit bottom-right one, a light rim), the O a brass peephole with rivets and an eye, red drips, three claw marks; and `backdrop_blink.png` with the eye shut. Only the original 32 colours.

## Scene rule
**Rooms are separate scenes. Only the current room is on screen.** Crossing a door is a scene change, never a combined map.

## Doors
- The zip already has door sprites: `Living_Room/sprites/door_side_left.png` (west wall) and `door_side_right.png` (east wall), 10x32, cropped to the 8 px wall slot. Do not redraw them.
- Rooms connect by door direction: leaving a room's **east** door arrives at the next room's **west** door (and vice versa).
- Hub: Living_Room has four doors: west 1 -> MC_Bedroom, west 2 -> Kitchen, east 1 -> Fathers_Office, east 2 -> Bathroom. The bathroom door swings **into the bathroom**.
- The Java links are in each room's `setup()`.

# Sounds the game needs

The game plays every sound below through `game/Sound` (see the end of this page), and every file is made (`res/sound/`). This is the checklist of what the game needs; a missing file plays nothing. `tools/MakeSounds` makes every file below with the ElevenLabs sound-effects API (its table holds one prompt and length per file).

- **Make them:** `javac -d out src/tools/*.java`, then `java -cp out tools.MakeSounds --dry` lists every sound and its cost without calling anything. Set the key with `$env:ELEVENLABS_API_KEY = "..."` in the same terminal, then run `java -cp out tools.MakeSounds` (or `... MakeSounds 8000` for a smaller budget). It stops before going over the budget (default 10,000 credits, the free plan's month) and never past what the account has left. A file already there is skipped: delete one to make it again.
- **Cost:** about 178 s of audio, about 7,120 credits at 40 credits a second, which leaves room to redo a few (the chase's `shadow_lunge` and `winded`, added later, are 92 of them). The fragment landings 2 to 4, the knocks 2 and 3 and the two calmer boss loops are made from the others by changing the pitch, for free.
- **Folder:** the files are in `res/sound/` (music in `res/sound/music/`). Keep the names: the code asks for them (`tools.ToolsCheck` checks that every name the game uses is one `MakeSounds` makes, and the other way round).
- **Format:** `.wav` (asked for at 22,050 Hz; each file is saved as ElevenLabs sent it, and its header says its real rate), which plays with Java's built-in `javax.sound.sampled`, so no extra library is needed. Effects are short and music is loops.
- **Licence:** on the free plan the sounds may not be used commercially and ElevenLabs must be credited (see the README).
- **Mood:** the Present is almost silent and cold. The Past is warm, faded and dreamy. The endgame is low, heavy and tense.

Tick a box when the file is in the folder.

## Start here (about 20 sounds carry most of the game)
- [x] `step_wood`, `door_open`, `door_locked`
- [x] `item_pickup`, `bag_click`, `page_flip`
- [x] `frag_burst`, `frag_fly`, `frag_land_1` to `frag_land_4`
- [x] `radio_static`, `radio_music`, `safe_beep`
- [x] `music/past`, `music/chase`, `music/boss`

## Music and ambience (loops)
| File | Where | What it sounds like |
|---|---|---|
| [x] `music/present_room` | the Present (living room) | near silence: room tone, a distant clock tick, faint wind |
| [x] `music/darkening` | looking at the 3 keepsakes | a heartbeat that gets louder and faster, a low muffled ringing |
| [x] `music/past` | the five Past rooms | warm, faded, dreamy: soft music-box or piano and a gentle hum (one loop, or one per room) |
| [x] `music/hidden_room` | the emptied living room (and the title menu) | a cold hollow drone with a faint glass shimmer |
| [x] `music/chase` | the chase | fast heavy pulse, a low breathing growl, rising tension |
| [x] `music/boss`, `music/boss_2`, `music/boss_3` | the boss fight | a huge low distorted drone (the 2 calmer ones, lower and quieter, as the 1st and the 2nd keepsake are given back; after the 3rd, `music/ending`) |
| [x] `music/ending` | the shadow shrinks | slow, warm resolution, the drone fading out |
| [x] `siren` | the siren scene after Play (`story/scenes/SirenIntro`) | a police siren wailing at night, heard from inside a house down the street: slow rise and fall, distant, light echo, no voices |

The title menu has no sound of its own: it plays `music/hidden_room`, three `boss_knock_1` / `_2` / `_3` every 10 s, `prompt_tick` when the choice moves and `door_open` on Play.

## Player and house
| File | Event |
|---|---|
| [x] `step_wood`, `step_run`, `step_present` | footsteps (walking, running, the heavier Present) |
| [x] `door_open`, `door_close` | a door opens or closes (wood creak, latch click) |
| [x] `door_locked` | a locked door: a short rattle and a dull thunk |
| [x] `shadow_whisper` | the shadow over a door or the kitchen table: loops while the MC stands by it |
| [x] `shadow_lifted` | the shadow breaks up (crumbling, with a glass chime) |
| [x] `remnant_fade` | a parent's remnant fades out (a breathy sigh, a chord that drifts away); also a parent's whisper in the boss fight (`story/boss/Whisper`) |
| [x] `prompt_tick` | the "press E" prompt shows (tiny and quiet, optional) |

## Bag, notebook and messages
| File | Event |
|---|---|
| [x] `item_pickup` | pick up an item (a short pop or rustle) |
| [x] `bag_click`, `bag_putaway` | select an item, put it away (soft click, then a lower click) |
| [x] `bag_drag`, `bag_drop` | drag an item out of the bag, drop it on the mirror |
| [x] `page_flip` | open, close or turn the notebook (paper rustle) |
| [x] `objective_chime` | a new objective banner (low and soft) |
| [x] `text_tick` | a line types out in the dialogue box: a faint typewriter tick every 3 letters, at 0.35 volume (cut by hand to the first of the take's two clicks, 0.085 s, so the ticks never pile up) |

## Puzzles
| File | Puzzle and event |
|---|---|
| [x] `radio_static` | bedroom radio: static hiss while unsolved |
| [x] `radio_dial` | a dial click per step (cut by hand to the first of the take's three clicks, 0.09 s, so one notch sounds like one notch) |
| [x] `radio_crackle` | a wrong dial |
| [x] `radio_music` | solved: clean music (the take's 1.5 s of hiss and click before the music was cut by hand, so it plays the moment the static stops) |
| [x] `mirror_wipe` | bathroom mirror: glass squeak when wiping |
| [x] `mirror_place` | an item placed (hair tie, ID card, shoes) |
| [x] `mirror_done` | the mirror is whole (a bright shimmer) |
| [x] `water_pour`, `water_slosh`, `vessel_set` | kitchen water puzzle |
| [x] `key_pickup` | the office key (a small jingle) |
| [x] `safe_beep`, `safe_wrong`, `safe_unlock` | office safe: keypad beep per digit, a wrong buzz, a heavy unlock clunk |
| [x] `peg_click`, `peg_reset` | vault pegs: a peg slides, a reset |
| [x] `painting_open` | the vault solved: a mechanism click and the painting swings open |
| [x] `paper_read` | a paper is read (rustle) |
| [x] `frame_place` | photo frame: a glass piece placed |
| [x] `frame_whole` | the photo is whole (a chime), then a low rumble as the boss door appears |

## Fragments
Timings come from `ui/fx/FragmentFx`: burst 0.6 s, hang to 2.0 s, fly to 2.9 s, landing flash to 3.3 s. The player is frozen the whole time.

| File | Moment |
|---|---|
| [x] `frag_crack` | the puzzle gives in (the 1.5 s wait): a soft crack and tension |
| [x] `frag_burst` | the burst of light: a bright glass shing |
| [x] `frag_shimmer` | the hang with sparkles: a quiet airy loop |
| [x] `frag_fly` | the arc to the bag: a rising whoosh with a tinkling trail |
| [x] `frag_land_1` to `frag_land_4` | it lands in the slot: one clean glass tink, higher for each fragment |
| [x] `frag3_drone` | after the 3rd lands: a dark low drone as the chase starts |

## Prologue
| File | Moment |
|---|---|
| [x] `keepsake_photo`, `keepsake_slippers`, `keepsake_clipping` | looking at each one (a short cold tone; a rustle for the clipping) |
| [x] `headache` | holding their head: a high ringing in the ears that fades (no voice: the MC is gender neutral; the groan of the first take was cut out) |
| [x] `step_stumble` | the slow uneven walk to the clock |
| [x] `collapse_thud` | the collapse, then silence |
| [x] `blackout_swell` | the blackout after the fall: a long low swell, before the knocks and the flashes |
| [x] `stand_up` | cloth rustle and a breath |

## Endgame
| File | Moment |
|---|---|
| [x] `shadow_appear` | the shadow with red eyes appears (a slow deep growl, a sub-bass hit) |
| [x] `shadow_steps` | the shadow's footsteps, closer as it gets near |
| [x] `furniture_crash` | falling furniture in the chase (on the shadow, `boss_stagger` plays too: it is stunned) |
| [x] `door_wrong` | the chase's way on: the house is scrambled again (a sting) |
| [x] `door_slam` | the door that was never there: the chase ends (a big slam, the music cuts out) |
| [x] `boss_windup`, `boss_hit`, `boss_debris` | wind-up, impact, debris scatter. The boss uses them as: the clipping phase's gust warning, the floor giving way under the MC, tiles falling (the chase uses `boss_windup` for the shadow's flicker) |
| [x] `boss_flash_charge`, `boss_flash` | the photo phase's camera: a rising whine as the viewfinder starts to charge on the MC, then a loud shutter and flash |
| [x] `boss_knock_1` to `boss_knock_3` | the slippers phase: a deep knock each time the floor cracks, lower each time, round and round |
| [x] `boss_paper` | the clipping phase: a papery rush as the wall of text sweeps across, and when a piece flutters out of the MC's reach |
| [x] `player_hurt` | a hit: a dull thump and a short ring (the screen shakes and flashes white at the same time) |
| [x] `chase_heartbeat` | the chase: a heartbeat that loops while the shadow is near the MC (the screen darkens with it) |
| [x] `door_extra` | the chase: the 3rd shard is found and the way on opens somewhere (a heavy creak, different from `door_open`) |
| [x] `shadow_lunge` | the chase: the shadow lunges at the MC after its flicker (`boss_windup` is the flicker; a fast dark whoosh and snarl) |
| [x] `winded` | the chase: out of stamina, ragged breathing (no voice: the MC is gender neutral) |
| [x] `front_knock` | that night: three firm knocks on the front door (`StoryScenes.finalMemory`) |
| [x] `gunshot` | that night: the shot at the front door |
| [x] `gun_set` | after the shot: the stranger puts the gun in Papa's hand |
| [x] `sofa_stuff` | after the shot: something pushed into the sofa cushions |
| [x] `phone_dial` | after the shot: the stranger's call on an old rotary phone |
| [x] `phone_ring` | the Present: the phone rings in the office, twice, after the papers are taken (`story/scenes/Aftermath`) |
| [x] `key_drop` | the Present: a small key falls on the living-room floor (`story/scenes/Aftermath`) |
| [x] `memory_pickup` | pick up a keepsake (a warm chime) |
| [x] `memory_give` | give one back (a swell) |
| [x] `boss_stagger` | the boss staggers |
| [x] `boss_shrink` | the roar fades into a soft exhale as it shrinks into the MC's shadow |
| [x] `shadow_friend` | the calm tone when it becomes the MC's own shadow |

## The story's sounds
Footsteps have three takes each (`step_wood`, `_2`, `_3` and `step_run`, `_2`, `_3`; the extra ones are free pitch copies): `Sound.take` picks one at random, never the same twice running.

The three things at the start (`story/LookAround`) reuse sounds: `paper_read` for the photo, `radio_static` for the radio, `remnant_fade` for the hair tie. The article typed on the phone at the end is `prompt_tick`, once for each tap.

| File | Moment |
|---|---|
| [x] `ear_ringing` | the introduction, before and after the shot |
| [x] `breath_uneven` | the MC in the dark; Trauma, shrunk (gender neutral) |
| [x] `name_call` | a familiar voice calling from far off, no real words |
| [x] `lullaby` | the radio's memory |
| [x] `memory_glitch` | a memory breaking up |
| [x] `static_screech` | Trauma lunges; the MC reaches out |
| [x] `child_crying` | the child (gender neutral) |
| [x] `particles_rise` | the child turns to light |

## How the game plays them
`game/Sound` is the one place that plays a sound (like `Images` for pictures): `play(name)` for a one-shot, `loop(name)` every frame while a loop should sound, `music(name)` for the one music loop. A missing file plays nothing, so the game runs while the folder is still being filled. `engine/Session.updateSound` picks the music and the loops fresh every frame (the Present's room tone, the darkening after the first keepsake, silence in the blackout, the Past, the chase, silence in that night's scenes, the emptied living room, the boss and its calmer loops, the ending, the Present againing; the radio's static, the whispers by a shadow, the fragment's shimmer, the heartbeat when the shadow is near). In the chase a light shard reuses the fragments' rising tinks (`frag_land_1` to `frag_land_3`, one per shard), every door plays `door_open`, walking plays `step_wood` and a sprint `step_run`. The one-shots are played where they happen (the puzzle screens, the bag, `story/scenes/Prologue`, `story/Chase`, `story/boss/BossFight`, `ui/fx/FragmentFx`). `notes_ping` was dropped: "Notes updated" only ever shows with a new objective, whose `objective_chime` plays then.

## The mix
The takes came back at very different levels (the music loops from -14 to -55 dB RMS; the radio's crackle 30 dB louder than its static), and some loops jumped where they wrap, which clicks once a loop. `Sound` evens them out as it loads each file, in memory only (nothing on disk changes, so a new take needs no extra step):
- `Sound.MIX` turns a file up or down by a number of dB: the Present's room tone +14 (it was barely audible), the Past +5, the emptied living room and the ending +6, the boss loops -6 (they were the loudest thing in the game), the radio's static +12, its crackle -11, its dial and music +6, the siren +5 (it is the only sound in its scene), `winded` +14 (the take came out about 20 dB under the other effects), and that night's `gunshot` +14, `sofa_stuff` +14, `phone_dial` +8, `front_knock` +6 (quiet takes; a shot must be the loudest thing in the scene). Turning up never goes past about -1 dB peak.
- Every loop (the music and `loop()` sounds) has its last 15 ms blended into its first, so it wraps without a click.

Hand cuts (the prompts now ask for the cut version, but check a new take): `text_tick` (see its row), `headache` (the first take ended in a male groan; the MC is gender neutral, so only the ringing is kept), `radio_dial` and `radio_music` (see their rows above).
