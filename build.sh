#!/bin/sh
# Rebuilds Tuktok.jar from source. Needs a JDK (11 or newer). The jar runs on Java 11 or newer.
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir out
javac --release 11 -encoding UTF-8 -d out $(find src -name '*.java')
# the game's text (English and Tagalog) is packed into the jar next to the classes
jar cfe Tuktok.jar tuktok.Main -C out . -C src tuktok/text
echo "Built Tuktok.jar. Run it with ./run.sh"
echo "Verify with: java -cp Tuktok.jar tuktok.SelfTest"
