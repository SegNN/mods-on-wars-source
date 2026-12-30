$ErrorActionPreference="Stop"
$lib="$env:APPDATA/Example/runtime/libraries"
$jdk=Split-Path (Get-ChildItem 'C:/Program Files/Java/*/bin/javac.exe'|Select-Object -Last 1).FullName
Push-Location $PSScriptRoot
try{
if(Test-Path ../launcher/vds-public-key.txt){Copy-Item ../launcher/vds-public-key.txt resources/example-release-key.txt -Force}
$all=Get-ChildItem $lib -Recurse -Filter *.jar
$mod="$env:APPDATA/Example/game/mods/flpsvo-1.0.2.jar"
if(!(Test-Path $mod)){throw "Missing $mod"}
$cp=$mod+";"+(($all|Where-Object Name -Like 'forge-*-client.jar').FullName)+ ";" + (($all|Where-Object Name -Like '*-srg.jar').FullName) + ";" + (($all|Where-Object Name -NotMatch 'slim.jar|extra.jar').FullName -join ';')
New-Item -ItemType Directory -Force classes|Out-Null
Set-Content -Encoding ascii javac.args ('-classpath "'+$cp.Replace('\','/')+'"')
& "$jdk/javac.exe" -encoding UTF-8 --release 17 -proc:none '@javac.args' -d classes (Get-ChildItem src/*.java).FullName
if($LASTEXITCODE){throw 'Compile error'}
& "$jdk/jar.exe" cfm example-skins.jar manifest.mf -C classes . -C resources .
if($LASTEXITCODE){throw 'Packaging error'}
}finally{Pop-Location}
