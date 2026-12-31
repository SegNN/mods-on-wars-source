$ErrorActionPreference='Stop'
$root=$PSScriptRoot
$node=(Get-Command node.exe).Source
function Test-ExampleSite([int]$Port) {
  try {
    $project=Invoke-RestMethod -Uri "http://127.0.0.1:$Port/api/site" -TimeoutSec 2
    return ($project.accountsEnabled -eq $true)
  } catch { return $false }
}
$port=4870
if (-not (Test-ExampleSite $port)) {
  if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) { $port=4880 }
  if (-not (Test-ExampleSite $port)) {
    $env:EXAMPLE_PORT="$port"
    Start-Process -FilePath $node -ArgumentList 'backend/server.mjs' -WorkingDirectory $root -WindowStyle Hidden
    Start-Sleep -Seconds 1
    if (-not (Test-ExampleSite $port)) { throw "Сервер Example недоступен на порту $port" }
  }
}
Start-Process "http://127.0.0.1:$port"
Start-Process "http://127.0.0.1:$($port+1)"
