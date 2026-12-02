#!/bin/sh
# needs a JDK (javac). Run from this folder.
cd "$(dirname "$0")" && mkdir -p out && javac -d out src/game/*.java src/game/ui/*.java src/game/puzzle/*.java src/game/puzzle/dots/*.java src/game/puzzle/radio/*.java src/game/story/*.java && java -cp out game.Main
