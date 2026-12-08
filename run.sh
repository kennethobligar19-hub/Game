#!/bin/sh
# needs a JDK (javac). Run from this folder.
cd "$(dirname "$0")" && mkdir -p out && javac -d out src/game/*.java src/game/*/*.java src/game/puzzle/*/*.java && java -cp out game.Main
