#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/tests
javac --release 17 -encoding UTF-8 -d build/tests src/FocusPlan.java tests/FocusPlanTest.java
java -cp build/tests io.github.margantcovka.tvlauncher.projectos.focus.FocusPlanTest
python3 -B -m unittest discover -s tests -p 'test_*.py'
