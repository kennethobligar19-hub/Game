# TUKTOK (Knock Knock): Fragments of the Forgotten

A pixel-art story and puzzle game in Java (Swing). The MC wakes on the floor of an old house that feels familiar, solves its puzzles, and gets back the memories of a father whose life was reduced to one accusation.

## Run
`run.bat` builds everything into `out/` and starts the game (Windows); `play.bat` starts it at once (run `run.bat` once after any change). Or:
```
javac -d out @out\sources.txt      (run.bat writes that list)
java -cp out game.Main
```
Run from this folder: the art is loaded from `res/`.

**Testing jumps:** `java -Ddebug=true -cp out game.Main`, then **F9** the chase, **F10** the final encounter, **F11** the final memory, **F12** the ending.

Tests (no window): `java -Djava.awt.headless=true -cp out game.test.PuzzleTest`, `... game.test.ConsoleDemo`, `java -cp out tools.ToolsCheck`.

## The story, in order
1. **Introduction:** knocks in the dark, three flashes of memory, a gunshot. The MC wakes on the living room floor.
2. **Radio** (bedroom): a lullaby, and someone humming along.
3. **Mirror** (bathroom): Tatay ties the child's hair, then the phone rings.
4. **The key** (kitchen water puzzle): Nanay and Tatay argue.
5. **Nodes** (Tatay's office): the hidden document, and Trauma, who asks the MC to stop.
6. **The chase:** the house scrambles; three rounds. Hold **Shift** to sprint.
7. **The final encounter:** three stages, then "Reach out".
8. **The night**, the **ending**, and the title card. ENTER starts again.

Every line of dialogue is in `res/script/script.txt`: edit it there and restart the game.

## Controls
Arrows / WASD move, **E / Space / Enter** use or go on, **1-5** or click a bag slot to select, **Q** (or **N**) open the notebook, **Left / Right / Tab** turn its pages, **Up / Down** scroll, **Esc** put away, **B** back, **Shift** sprint in the chase.

## Sounds
Every sound is a file in `res/sound/`, made by `tools/MakeSounds` from a one-line description there.
```
java -cp out tools.MakeSounds --dry                (lists them and the cost; calls nothing)
java -cp out tools.MakeSounds                      (makes the missing ones; needs ELEVENLABS_API_KEY; spends credits)
java -cp out tools.MakeSounds --again music/past   (makes one again, e.g. after changing its description; spends credits)
java -cp out tools.MakeSounds --free               (the pitch copies only; costs nothing)
```

## Files
```
src/game/       Main, Images, Sound; engine/ (Session, GamePanel, ClueTracker, FragmentDelivery), entity/ (Player, Shadow, Actor, Remnant),
                world/ (Room, World, Door, ShadowDoor, Hotspot), rooms/ (the five rooms and the tangled one), puzzle/ (rules, no drawing),
                story/ (Story, Scene, Cutscene, StoryScenes, Chase, boss/, Script, Objectives), ui/ (Input, Screen, views/, hud/, fx/), test/
src/tools/      Java art and sound generators: MakePuzzleArt, MakeLivedInArt, MakeMemoryArt, MakeRemnantArt, MakeEndgameArt, MakeSounds, ToolsCheck
res/            images/ (past, present, memory, player, npc, items, ui, story, endgame), script/script.txt, sound/ (+ music/)
docs/           GAME.md, RULES.md, ART_AND_SOUND.md
old_story/      what is left of the first story
```
The sounds are made with ElevenLabs; on the free plan they may not be used commercially and ElevenLabs must be credited.
