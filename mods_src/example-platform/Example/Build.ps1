$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot)
try{
 $env:RUSTUP_HOME="$pwd/build-tools/rustup"
 $env:CARGO_HOME="$pwd/build-tools/cargo"
 $env:PATH="$env:CARGO_HOME/bin;$env:PATH"
 $env:PATH="$pwd/build-tools/mingw64/bin;$(rustc --print sysroot)/lib/rustlib/x86_64-pc-windows-gnu/bin/self-contained;$env:PATH"
 $env:CARGO_TARGET_DIR="$pwd/launcher/target"
 & ./build-tools/js/node_modules/.bin/esbuild.cmd Example/launcher/src/ui/app.jsx --bundle --external:./components.js --format=esm --charset=utf8 --outfile=Example/launcher/src/ui/app.js
 $setupHash=(Get-FileHash Example/dist/GameSetup.exe -Algorithm SHA256).Hash.ToLowerInvariant()
 Set-Content -NoNewline -Encoding ascii Example/launcher/setup.sha256 $setupHash
 Set-Location Example/launcher
 $rc = Get-ChildItem "${env:ProgramFiles(x86)}/Windows Kits/10/bin/*/x64/rc.exe" | Sort-Object FullName -Descending | Select-Object -First 1
 if(!$rc){throw 'Windows SDK resource compiler is required'}
 & $rc.FullName /nologo /fo ../dist/launcher.res launcher.rc
 if($LASTEXITCODE){throw 'Resource compilation failed'}
 windres.exe -J res -O coff -i ../dist/launcher.res -o ../dist/launcher.o
 if($LASTEXITCODE){throw 'Windows resource conversion failed'}
 $env:EXAMPLE_RESOURCES=(Resolve-Path ../dist/launcher.o).Path
 cargo check --locked
 if($LASTEXITCODE){throw 'Check failed'}
 cargo build --release --locked
 if($LASTEXITCODE){throw 'Build failed'}
 Copy-Item ../../launcher/target/release/example-launcher.exe ../dist/Example.exe
 Copy-Item runtime/WebView2Loader.dll ../dist
 $env:EXAMPLE_BUILD=(Get-FileHash ../dist/Example.exe).Hash.Substring(0,20)
 rustc --edition 2024 -C opt-level=s -C strip=symbols -C "link-arg=$env:EXAMPLE_RESOURCES" tools/single.rs -o ../ExampleLaucnher.exe
 if($LASTEXITCODE){throw 'Single EXE failed'}
 Copy-Item ../ExampleLaucnher.exe ../Example.exe
}finally{Pop-Location}

