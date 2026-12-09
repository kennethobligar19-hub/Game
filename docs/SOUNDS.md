# Sounds the game needs

The game plays every sound below through `game/Sound` (see the end of this page), but the files are **not made yet**: until they are, the game is silent. This is the checklist of what to make. `tools/MakeSounds` makes every file below with the ElevenLabs sound-effects API (its table holds one prompt and length per file).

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
| [x] `music/hidden_room` | hidden room | a cold hollow drone with a faint glass shimmer |
| [x] `music/chase` | the chase | fast heavy pulse, a low breathing growl, rising tension |
| [x] `music/boss`, `music/boss_2`, `music/boss_3` | the boss fight | a huge low distorted drone (the 2 calmer ones, lower and quieter, as the 1st and the 2nd keepsake are given back; after the 3rd, `music/ending`) |
| [x] `music/ending` | the shadow shrinks | slow, warm resolution, the drone fading out |

## Player and house
| File | Event |
|---|---|
| [x] `step_wood`, `step_run`, `step_present` | footsteps (walking, running, the heavier Present) |
| [x] `door_open`, `door_close` | a door opens or closes (wood creak, latch click) |
| [x] `door_locked` | a locked door: a short rattle and a dull thunk |
| [x] `shadow_whisper` | the shadow over a door or the kitchen table: loops while he stands by it |
| [x] `shadow_lifted` | the shadow breaks up (crumbling, with a glass chime) |
| [x] `remnant_fade` | a parent's remnant fades out (a breathy sigh, a chord that drifts away); also a parent's whisper in the boss fight (`story/Whisper`) |
| [x] `prompt_tick` | the "press E" prompt shows (tiny and quiet, optional) |

## Bag, notebook and messages
| File | Event |
|---|---|
| [x] `item_pickup` | pick up an item (a short pop or rustle) |
| [x] `bag_click`, `bag_putaway` | select an item, put it away (soft click, then a lower click) |
| [x] `bag_drag`, `bag_drop` | drag an item out of the bag, drop it on the mirror |
| [x] `page_flip` | open, close or turn the notebook (paper rustle) |
| [x] `objective_chime` | a new objective banner (low and soft) |
| [x] `text_tick` | a message line appears (a faint typewriter tick, optional) |

## Puzzles
| File | Puzzle and event |
|---|---|
| [x] `radio_static` | bedroom radio: static hiss while unsolved |
| [x] `radio_dial` | a dial click per step |
| [x] `radio_crackle` | a wrong dial |
| [x] `radio_music` | solved: a *click*, then clean music |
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
Timings come from `ui/FragmentFx`: burst 0.6 s, hang to 2.0 s, fly to 2.9 s, landing flash to 3.3 s. The player is frozen the whole time.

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
| [x] `headache` | holding his head (a ringing, a sharp inhale, a groan) |
| [x] `step_stumble` | the slow uneven walk to the clock |
| [x] `collapse_thud` | the collapse, then silence |
| [x] `blackout_swell` | the blackout: a long low swell, then the Past's music fades in |
| [x] `stand_up` | cloth rustle and a breath |

## Endgame
| File | Moment |
|---|---|
| [x] `shadow_appear` | the shadow with red eyes appears (a slow deep growl, a sub-bass hit) |
| [x] `shadow_steps` | the shadow's footsteps, closer as it gets near |
| [x] `furniture_crash` | falling furniture in the chase (on the shadow, `boss_stagger` plays too: it is stunned) |
| [x] `door_wrong` | the chase's way on: the house is scrambled again (a sting) |
| [x] `door_slam` | the one-way door into the hidden room (a big slam, the music cuts out) |
| [x] `boss_windup`, `boss_hit`, `boss_debris` | wind-up, impact, debris scatter. The boss uses them as: the clipping phase's gust warning, the floor giving way under him, tiles falling (the chase uses `boss_windup` for the shadow's flicker) |
| [x] `boss_flash_charge`, `boss_flash` | the photo phase's camera: a rising whine as the viewfinder starts to charge on him, then a loud shutter and flash |
| [x] `boss_knock_1` to `boss_knock_3` | the slippers phase: a deep knock each time the floor cracks, lower each time, round and round |
| [x] `boss_paper` | the clipping phase: a papery rush as the wall of text sweeps across, and when a piece flutters out of his reach |
| [x] `player_hurt` | a hit: a dull thump and a short ring (the screen shakes and flashes white at the same time) |
| [x] `chase_heartbeat` | the chase: a heartbeat that loops while the shadow is near him (the screen darkens with it) |
| [x] `door_extra` | the chase: the 3rd shard is found and the way on opens somewhere (a heavy creak, different from `door_open`) |
| [ ] `shadow_lunge` | the chase: the shadow lunges at him after its flicker (`boss_windup` is the flicker; a fast dark whoosh and snarl) |
| [ ] `winded` | the chase: out of stamina, he gasps for breath |
| [x] `memory_pickup` | pick up a keepsake (a warm chime) |
| [x] `memory_give` | give one back (a swell) |
| [x] `boss_stagger` | the boss staggers |
| [x] `boss_shrink` | the roar fades into a soft exhale as it shrinks into his shadow |
| [x] `shadow_friend` | the calm tone when it becomes his own shadow |

## How the game plays them
`game/Sound` is the one place that plays a sound (like `Images` for pictures): `play(name)` for a one-shot, `loop(name)` every frame while a loop should sound, `music(name)` for the one music loop. A missing file plays nothing, so the game runs while the folder is still being filled. `engine/Session.updateSound` picks the music and the loops fresh every frame (the Present's room tone, the darkening after the first keepsake, silence in the blackout, the Past, the chase, the hidden room, the boss and its calmer loops, the ending; the radio's static, the whispers by a shadow, the fragment's shimmer, the heartbeat when the shadow is near). In the chase a light shard reuses the fragments' rising tinks (`frag_land_1` to `frag_land_3`, one per shard), every door plays `door_open`, walking plays `step_wood` and a sprint `step_run`. The one-shots are played where they happen (the puzzle screens, the bag, `story/Prologue`, `story/Chase`, `story/BossFight`, `ui/FragmentFx`). `notes_ping` was dropped: "Notes updated" only ever shows with a new objective, whose `objective_chime` plays then.
