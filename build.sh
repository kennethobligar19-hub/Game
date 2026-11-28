#!/bin/sh
# Rebuilds Tuktok.jar from source. Needs a JDK (11 or newer).
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir out
javac -d out $(find src -name '*.java')
jar cfe Tuktok.jar tuktok.Main -C out .
echo "Built Tuktok.jar. Run it with ./run.sh"
echo "Verify with: java -cp Tuktok.jar tuktok.SelfTest"
