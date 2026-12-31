#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
arch=$(uname -m)
case "$arch" in arm64) rustarch=aarch64;; x86_64) rustarch=x86_64;; *) exit 2;; esac
export MACOSX_DEPLOYMENT_TARGET=12.0
out="$PWD/target/mac-$rustarch"
mkdir -p "$out"
app="$out/ExampleLaucnher.app"
mkdir -p "$app/Contents/MacOS" "$app/Contents/Resources"
python3 -m venv "$out/venv"
py="$out/venv/bin/python"
"$py" -m pip install minecraft-launcher-lib==8.0 pyinstaller==6.22.3 pillow
"$py" -m PyInstaller --clean --noconfirm --onefile --name GameSetup --collect-data minecraft_launcher_lib --copy-metadata minecraft-launcher-lib --workpath "$out/work" --specpath "$out" --distpath "$app/Contents/MacOS" tools/prepare_game.py
export CARGO_TARGET_DIR="$PWD/target"
cargo build --locked --release
cp target/release/example-launcher "$app/Contents/MacOS/ExampleLaucnher"
cp macos/Info.plist "$app/Contents/"
"$py" -c 'from PIL import Image; import sys; Image.open("ExampleLaucnher.ico").convert("RGBA").resize((1024,1024),Image.Resampling.NEAREST).save(sys.argv[1])' "$app/Contents/Resources/Example.icns"
codesign --force --deep --sign - "$app"
codesign --verify --deep --strict "$app"
shasum -a 256 "$app/Contents/MacOS/ExampleLaucnher" | cut -d ' ' -f1 > "$out/macos-$rustarch.sha256"
ditto -c -k --sequesterRsrc --keepParent "$app" "$out/ExampleLaucnher-$rustarch.zip"
unzip -tq "$out/ExampleLaucnher-$rustarch.zip"
