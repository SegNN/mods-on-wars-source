#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out="$PWD/target/linux-x86_64"
app="$out/ExampleLaucnher.AppDir"
mkdir -p "$app/usr/bin"
cp "$out/ExampleLaucnher/ExampleLaucnher" "$out/ExampleLaucnher/GameSetup" "$app/usr/bin/"
cp linux/README.ru.md "$app/README.ru.md"
cp "$out/ExampleLaucnher/icon.png" "$app/example-launcher.png"
cat > "$app/AppRun" <<'EOF'
#!/bin/sh
here=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
exec "$here/usr/bin/ExampleLaucnher" "$@"
EOF
cat > "$app/example-launcher.desktop" <<'EOF'
[Desktop Entry]
Type=Application
Name=ExampleLaucnher
Exec=ExampleLaucnher
Icon=example-launcher
Categories=Game;
Terminal=false
EOF
chmod 755 "$app/AppRun" "$app/usr/bin/ExampleLaucnher" "$app/usr/bin/GameSetup"
tool="$out/appimagetool-x86_64.AppImage"
# APPIMAGETOOL_SHA256 must identify the reviewed build tool, never a game artifact.
APPIMAGETOOL_SHA256=${APPIMAGETOOL_SHA256:-e8c1169c4af66c3184d7ee110713d4be04befe671fa358e2c1591ee840553b03}
if ! test -f "$tool"; then
  curl -fL --retry 3 https://github.com/AppImage/appimagetool/releases/download/continuous/appimagetool-x86_64.AppImage -o "$tool"
fi
echo "$APPIMAGETOOL_SHA256  $tool" | sha256sum --check
chmod 755 "$tool"
ARCH=x86_64 "$tool" --appimage-extract-and-run "$app" "$out/ExampleLaucnher-x86_64.AppImage"
sha256sum "$out/ExampleLaucnher-x86_64.AppImage" | tee "$out/appimage.sha256"
