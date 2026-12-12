#!/bin/sh
# Yadro (Android'siz) mantiqini JDK bilan sinash.
set -e
D="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$(mktemp -d)"
javac -encoding UTF-8 -Xlint:all -d "$OUT" "$D"/app/src/main/java/uz/tarix/core/*.java "$D"/core-tests/CoreTests.java
java -cp "$OUT" CoreTests
