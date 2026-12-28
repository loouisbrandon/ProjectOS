#!/bin/zsh
set -eu
export PATH="/opt/homebrew/bin:$HOME/Library/Android/sdk/platform-tools:$PATH"
cd "$HOME/Projetos/ProjectOS"
python3 -B tools/focus/recall.py --apply
