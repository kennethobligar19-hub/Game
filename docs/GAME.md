# TUKTOK: the game as it is now

## How a game runs
`Main.newGame()` builds the five rooms and calls `Session.tellStory()`. While a `story/Scene` is running it has the game to itself; between scenes the player explores. A `Session` without `tellStory()` is the puzzle house alone (most tests use that). There is no title menu and no save.

## Rooms and doors
Living room (the hub), kitchen, bathroom, Tatay's office, the MC's bedroom, and the tangled house of the final encounter. The office door is locked until the key is found. Two doors and the kitchen table are covered by shadows (`ShadowDoor`, `ShadowVeil`) that a memory fragment lifts. Each room has three looks:

| Look | When | Art |
|---|---|---|
| Present: messy, full colour | coming home and looking around; the ending from Tatay's desk on | `res/images/present/` |
| Past: tidy, faded, with the dream atmosphere (`NightmareFx`) | from waking up until the desk: all the playing | `res/images/past/` (`Room.setPast`) |
| Memory: the past's tidy room in the present's colours, no dream atmosphere | the memory cutscenes: the radio, the mirror, the argument, the office, the last night | `res/images/memory/` (`Room.setMemory`) |

## The story and what starts each part
| Part | Starts when | Code |
|---|---|---|
| Introduction: the MC comes home through the front door | a new game | `StoryScenes.intro` |
| Looking around: the player walks the living room and looks at three things, each tied to a later part: Tatay's photo (the ending), the old radio (fragment 1) and a child's hair tie (fragment 2). The room darkens with each | the MC has come in | `story/LookAround`, lines `LOOK_*` |
| The headache: the MC stumbles to the old clock and collapses; the knocks, three flashes of memory (the child going to Tatay, Tatay coming to the child, someone in the open front door), the shot; the MC wakes on the floor | the third thing has been read | `StoryScenes.headache` |
| Fragment 1: the lullaby | the radio is solved; the glass flies afterwards | `StoryScenes.radio` |
| Fragment 2: the mirror | the mirror is solved; the glass flies afterwards | `StoryScenes.mirror` |
| The argument | the office key is taken | `StoryScenes.argument` |
| Fragment 3: the document, Trauma, the choice | the node puzzle's glass has landed | `StoryScenes.office` |
| The chase | after Trauma lunges | `ChaseScene` (rules in `Chase`) |
| The final encounter | through the door that was never there | `boss/BossScene` (rules in `BossFight`) |
| Reach out; fragment 4 | Trauma has shrunk | `StoryScenes.reveal` |
| The night: the knock, Tatay opens the front door, a shadow with blue eyes rises in it, the shot; Tatay falls | after the reveal | `StoryScenes.finalMemory` |
| The ending and the title card | after the night; ENTER starts again | `StoryScenes.ending` |

`story/Story` watches the puzzles; each scene names the one that follows it (`Scene.next`). Either answer to Trauma leads to the chase.

## Changing the story
- **Words:** `res/script/script.txt` (`ID | Speaker | Line | When | Next`). Speakers: MC (a thought), Me, Child, Tatay, Nanay, Trauma.
- **What is seen and heard:** `story/StoryScenes`. A scene is a list of `Shot`s, for example `new Shot(2.0).pose(me, Figures.holding(Figures.MC, Figures.PHOTO)).sound("paper_read").line("DESK_2")`.
- **How it looks:** every cutscene is seen from above, in the rooms, acted by the little characters (`story/Figures`). The only full screens are black, the blur, the title and THE END (`story/Pictures`). The MC lying on the floor is in `story/WakeArt`; the open door and the blood of that night are in `story/NightArt`.

## Puzzles and fragments
The radio, the mirror and the node puzzle each give a memory fragment; the fourth comes from inside Trauma (`Fragments`, `TOTAL = 4`). The radio's fragment lifts the shadow doors, the mirror's lifts the kitchen table shadow. The kitchen water puzzle gives the office key. Smaller steps: the glass of water, the painting, the safe, the papers.

## Help for the player
The bag (`InventoryPanel`), the notebook with a page per room (`Objectives`, `NotebookPanel`), the goal line (`GoalLine`), hints after 90 s of no progress, a clue with some items, kept in the notebook without popping up (`ClueTracker`).

The MC and the child are gender neutral.
