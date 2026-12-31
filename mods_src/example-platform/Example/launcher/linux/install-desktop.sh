#!/usr/bin/env bash
set -euo pipefail
app=$(cd "$(dirname "$0")" && pwd)/ExampleLaucnher
icon=$(dirname "$app")/icon.png
test -x "$app"
test -f "$icon"
folder="${XDG_DATA_HOME:-$HOME/.local/share}/applications"
mkdir -p "$folder"
escape(){ printf '%s' "$1" | sed 's/\\/\\\\/g;s/"/\\"/g;s/\$/\\$/g;s/`/\\`/g'; }
printf '[Desktop Entry]\nType=Application\nName=ExampleLaucnher\nExec="%s"\nIcon=%s\nTerminal=false\nCategories=Game;\n' "$(escape "$app")" "$icon" > "$folder/example-launcher.desktop"
printf 'Ярлык ExampleLaucnher добавлен в меню приложений.\n'
