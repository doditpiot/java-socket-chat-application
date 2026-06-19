#!/usr/bin/env bash
set -euo pipefail

# Compile the Java chat application into out/classes.
mkdir -p out/classes
find src/main/java -name "*.java" > sources.txt
javac -encoding UTF-8 -d out/classes @sources.txt
rm sources.txt

echo "Build completed successfully."
