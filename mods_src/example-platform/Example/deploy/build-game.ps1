$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot
$work=Join-Path $root '../analysis'
$python=Join-Path $work 'mcenv/Scripts/python.exe'
if(!(Test-Path $python)){ python -m venv "$work/mcenv" }
& $python -m pip install --disable-pip-version-check minecraft-launcher-lib==8.0 pyinstaller==6.22.3
if($LASTEXITCODE){throw 'Dependency error'}
& $python -m PyInstaller --noconfirm --onefile --name GameSetup --collect-data minecraft_launcher_lib --copy-metadata minecraft-launcher-lib --workpath "$work/pybuild" --specpath "$work" --distpath "$root/dist" "$root/launcher/tools/prepare_game.py"
if($LASTEXITCODE){throw 'GameSetup failed'}
& "$root/Build.ps1"
