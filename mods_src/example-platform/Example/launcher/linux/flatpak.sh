#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out="$PWD/target/linux-x86_64"
build="$out/flatpak-build"
repo="$out/flatpak-repo"
app_id=io.example.Launcher
runtime=51
test "$(uname -m)" = x86_64
test -x "$out/ExampleLaucnher/ExampleLaucnher"
test -x "$out/ExampleLaucnher/GameSetup"
test ! -e "$build/metadata"
flatpak --user remote-add --if-not-exists flathub https://dl.flathub.org/repo/flathub.flatpakrepo
flatpak --user install -y --noninteractive flathub "org.gnome.Platform//$runtime"
# This package uses the already compiled Linux binaries; no SDK compilation is needed.
flatpak build-init --arch=x86_64 "$build" "$app_id" org.gnome.Platform org.gnome.Platform "$runtime"
install -Dm755 "$out/ExampleLaucnher/ExampleLaucnher" "$build/files/bin/ExampleLaucnher"
install -Dm755 "$out/ExampleLaucnher/GameSetup" "$build/files/bin/GameSetup"
install -Dm755 "$(command -v secret-tool)" "$build/files/bin/secret-tool"
install -Dm644 "$out/ExampleLaucnher/icon.png" "$build/files/share/icons/hicolor/256x256/apps/$app_id.png"
install -Dm644 linux/README.ru.md "$build/files/share/doc/$app_id/README.ru.md"
mkdir -p "$build/files/share/applications"
cat > "$build/files/share/applications/$app_id.desktop" <<EOF
[Desktop Entry]
Type=Application
Name=ExampleLaucnher
Exec=ExampleLaucnher
Icon=$app_id
Categories=Game;
Terminal=false
EOF
flatpak build-finish "$build" --command=ExampleLaucnher \
  --share=network --share=ipc --socket=wayland --socket=fallback-x11 \
  --socket=pulseaudio --device=dri --filesystem=xdg-download:ro \
  --talk-name=org.freedesktop.secrets
flatpak build-export --arch=x86_64 "$repo" "$build" stable
flatpak build-bundle --arch=x86_64 --runtime-repo=https://dl.flathub.org/repo/flathub.flatpakrepo \
  "$repo" "$out/ExampleLaucnher-x86_64.flatpak" "$app_id" stable
(cd "$out"; sha256sum ExampleLaucnher-x86_64.flatpak > flatpak.sha256)
cat "$out/flatpak.sha256"
