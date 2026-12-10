# TUKTOK (Knock Knock): Fragments of the Forgotten

A pixel-art story and puzzle game in Java (Swing). The MC wakes in an armchair in an old house that feels familiar, solves its puzzles, and gets back the memories of a father whose life was reduced to one accusation.

## Run
Double-click **`Tuktok.jar`**. Keep it next to the `res/` folder: the art and sounds are loaded from there. You need Java 25 or newer.

To run from the code instead (Windows): `run.bat` builds the game into `out/` and starts it; `play.bat` starts it at once (run `run.bat` once after any change). After changing the code, `make-jar.bat` builds the jar again.

## Menu, pause and saving
The game opens on the main menu: **New game**, **Load game**, **Quit**.

Press **Esc** or **P** while playing to pause (not during cutscenes): **Resume**, **Save game**, **Load game**, **Main menu**, **Quit game**. (If the notebook or a puzzle is open, or you are holding an item, Esc closes that first; P always pauses.)

There are **three save slots**. In the house a save keeps your room, your bag and your puzzles as you left them. In the chase, the glass puzzle or the final encounter, loading starts that part again (the final encounter from the stage you were on). The saves are kept in the `save/` folder next to the game.

## The story, in order
1. **Introduction:** the MC passes out in an armchair: three knocks, blurred memories and a gunshot, then wakes in the same chair, in the past.
2. **Radio** (bedroom): Tatay humming a lullaby. The memory breaks like a mirror and leaves a riddle.
3. **Mirror** (bathroom): seen in the glass, Tatay ties the child's hair, a message arrives and Tatay leaves. The mirror leaves a riddle.
4. **The key** (kitchen water puzzle): Nanay and Tatay argue.
5. **Nodes** (Tatay's office): solving it brings a memory. Tatay hides a document in a secret desk compartment and fades away; when the MC opens the drawer, the third memory fragment comes out. Then a shadow pours out and swallows the screen, and Trauma, heard in an endless dark, asks the MC to stop. A riddle says what to do in the chase.
6. **The chase:** the house scrambles; three rounds. Hold **Shift** to sprint.
7. **The final encounter:** three stages, then "Reach out". A whisper near the top of the screen says what to do and warns of danger.
8. **The glass:** drag the four fragments into the frame (or use **A / D** and **E**).
9. **The night**, then the **ending**: find the document in Tatay's office and photograph it. After the title card, ENTER returns to the main menu.

Every line of dialogue is in `res/script/script.txt`: edit it there and restart the game.

## Controls
Arrows / WASD move, **E / Space / Enter** use or go on, **1-5** or click a bag slot to select, **Q** (or **N**) open the notebook, **Left / Right / Tab** turn its pages, **Up / Down** scroll, **Esc** put away or pause, **P** pause, **B** back, **Shift** sprint in the chase, **F11** full screen on or off (also in **Settings**; the window can be maximized too, and the picture grows to fill it).

## Files
```
Tuktok.jar      the game
res/            images/, script/script.txt, sound/ (+ music/)
src/game/       the code. Only Main is at the top; the rest is in:
  engine/       the game loop and what happens while playing
  save/         the save slots
  story/        the story; cutscene/, moments/ (the parts you play), chase/, boss/, art/
  puzzle/, items/    the puzzle rules, and what you carry
  world/, rooms/, entity/    the house and who is in it
  ui/           input and screen; menu/, hud/, views/ (puzzle screens), fx/ (effects)
  media/        loads pictures and plays sounds
```
The sounds are made with ElevenLabs; on the free plan they may not be used commercially and ElevenLabs must be credited.
