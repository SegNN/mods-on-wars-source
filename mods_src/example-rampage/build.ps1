param([string]$GameRoot="$env:APPDATA/Example")
$ErrorActionPreference="Stop"
$jdk=Split-Path (Get-ChildItem 'C:/Program Files/Java/*/bin/javac.exe' | Select-Object -Last 1).FullName
Push-Location $PSScriptRoot
try {
 $null=New-Item -ItemType Directory -Force build/classes,build/test
 Add-Type -AssemblyName System.IO.Compression.FileSystem
 $z=[IO.Compression.ZipFile]::OpenRead("$GameRoot/game/mods/flpsvo-1.0.2.jar")
 try {
  foreach($prefix in 'emotecraft-for','player-animation-lib'){
   $entry=$z.Entries | Where-Object FullName -like "META-INF/jarjar/$prefix*.jar" | Select-Object -First 1
   [IO.Compression.ZipFileExtensions]::ExtractToFile($entry,"$PSScriptRoot/build/$prefix.jar",$true)
  }
 }finally{$z.Dispose()}
 $libs=Get-ChildItem "$GameRoot/runtime/libraries" -Recurse -Filter *.jar
 $cp="build/classes;build/emotecraft-for.jar;build/player-animation-lib.jar;"+(($libs|Where-Object Name -like 'forge-*-client.jar').FullName)+";"+(($libs|Where-Object Name -like 'client-*-srg.jar').FullName)+";"+(($libs|Where-Object Name -notmatch 'slim.jar|extra.jar').FullName -join ';')
 Set-Content -Encoding ascii build/javac.args ('-classpath "'+$cp.Replace('\','/')+'"')
 & "$jdk/javac.exe" -encoding UTF-8 --release 17 -proc:none '@build/javac.args' -d build/classes (Get-ChildItem src/*.java).FullName
 if($LASTEXITCODE){throw 'Compile error'}
 & "$jdk/javac.exe" -encoding UTF-8 --release 17 -proc:none '@build/javac.args' -d build/test test/Verify.java
 if($LASTEXITCODE){throw 'Test compilation error'}
 Set-Content -Encoding ascii build/test.args ('-classpath "build/test;'+$cp.Replace('\','/')+'"')
 & "$jdk/java.exe" '@build/test.args' example.rampage.Verify
 if($LASTEXITCODE){throw 'Animation check failed'}
 & "$jdk/jar.exe" cf build/example-rampage.jar -C build/classes . -C resources .
 if($LASTEXITCODE){throw 'Packaging error'}
}finally{Pop-Location}
