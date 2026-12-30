param(
 [Parameter(Mandatory=$true)][string]$PackRepository,
 [Parameter(Mandatory=$true)][string[]]$Artifacts
)
$ErrorActionPreference='Stop'
function Invoke-ReleaseGit([string]$Repository,[string[]]$Arguments){
 & git -C $Repository @Arguments
 if($LASTEXITCODE){throw "Git failed in $Repository. Resolve the reported issue before publishing."}
}
$source=(Resolve-Path "$PSScriptRoot/..").Path
$pack=(Resolve-Path $PackRepository).Path
foreach($repo in @($source,$pack)){
 Invoke-ReleaseGit $repo @('fetch','origin')
 $branch=(& git -C $repo branch --show-current).Trim()
 if($branch -ne 'main'){throw "Expected main in $repo"}
 $tracked=& git -C $repo status --porcelain --untracked-files=no
 if($tracked){throw "Commit tracked changes first in $repo"}
 Invoke-ReleaseGit $repo @('merge','--ff-only','origin/main')
}
Invoke-ReleaseGit $source @('push','origin','main')
$commit=(& git -C $source rev-parse HEAD).Trim()
$files=@()
foreach($artifact in $Artifacts){
 $item=Get-Item -LiteralPath $artifact
 if($item.Extension -ne '.jar'){throw "Expected a JAR: $artifact"}
 $relative='mods/'+$item.Name
 Copy-Item -LiteralPath $item.FullName -Destination (Join-Path $pack $relative) -Force
 $files+=@{path=$relative;sha256=(Get-FileHash -LiteralPath $item.FullName -Algorithm SHA256).Hash.ToLowerInvariant()}
 Invoke-ReleaseGit $pack @('add','--',$relative)
}
$receipt=@{sourceRepository='SegNN/mods-on-wars-source';sourceCommit=$commit;files=$files}
$receipt|ConvertTo-Json -Depth 5|Set-Content -LiteralPath "$pack/example-release.json" -Encoding utf8
Invoke-ReleaseGit $pack @('add','--','example-release.json')
& git -C $pack diff --cached --quiet
if($LASTEXITCODE -eq 1){Invoke-ReleaseGit $pack @('commit','-m',"Update mods from source $commit")}
elseif($LASTEXITCODE -ne 0){throw 'Cannot inspect staged changes'}
Invoke-ReleaseGit $pack @('push','origin','main')
Write-Host 'GitHub synchronized. Publish these exact JARs to the launcher distribution.'
