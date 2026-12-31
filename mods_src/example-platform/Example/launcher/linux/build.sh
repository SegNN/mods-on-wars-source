#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
arch=$(uname -m)
test "$arch" = x86_64
out="$PWD/target/linux-x86_64"
mkdir -p "$out/ExampleLaucnher"
python3 -m venv "$out/venv"
py="$out/venv/bin/python"
"$py" -m pip install minecraft-launcher-lib==8.0 pyinstaller==6.22.3 pillow
"$py" -m PyInstaller --clean --noconfirm --onefile --name GameSetup --collect-data minecraft_launcher_lib --copy-metadata minecraft-launcher-lib --workpath "$out/work" --specpath "$out" --distpath "$out/ExampleLaucnher" tools/prepare_game.py
npx --yes esbuild@0.25.12 src/ui/app.jsx --bundle --target=safari15 --format=iife --charset=utf8 --outfile=src/ui/app.js
sed -i 's/type="module" src="\/app.js"/defer src="\/app.js"/' src/ui/index.html
cargo build --locked --release -j2
cp target/release/example-launcher "$out/ExampleLaucnher/ExampleLaucnher"
cp linux/README.ru.md linux/install-desktop.sh "$out/ExampleLaucnher/"
"$py" -c 'from PIL import Image; import sys; Image.open("ExampleLaucnher.ico").convert("RGBA").resize((256,256),Image.Resampling.NEAREST).save(sys.argv[1])' "$out/ExampleLaucnher/icon.png"
chmod 755 "$out/ExampleLaucnher/install-desktop.sh" "$out/ExampleLaucnher/ExampleLaucnher" "$out/ExampleLaucnher/GameSetup"
sha256sum "$out/ExampleLaucnher/ExampleLaucnher" | cut -d ' ' -f1 > "$out/linux-x86_64.sha256"
tar -C "$out" -czf "$out/ExampleLaucnher-linux-x86_64.tar.gz" ExampleLaucnher
tar -tzf "$out/ExampleLaucnher-linux-x86_64.tar.gz"

bash linux/appimage.sh
