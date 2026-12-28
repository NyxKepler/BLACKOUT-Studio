param([string]$Repository = "$HOME\.m2\repository")
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..").Path
$version = ([xml](Get-Content "$root\pom.xml" -Raw)).project.version
$dist = "$root\target\dist"
$file = "BLACKOUT-Studio-$version-Windows-x64.zip"
$archive = Join-Path $dist $file
$check = "$root\target\test extraction"
if ((Test-Path $dist) -or (Test-Path $check)) { throw "Run mvn clean verify before packaging." }
& "$PSScriptRoot\package-windows.ps1" -Repository $Repository
New-Item -ItemType Directory -Path $dist | Out-Null
Add-Type -AssemblyName System.IO.Compression.FileSystem
[IO.Compression.ZipFile]::CreateFromDirectory("$root\target\windows\BLACKOUT", $archive,
    [IO.Compression.CompressionLevel]::Optimal, $true)
[IO.Compression.ZipFile]::ExtractToDirectory($archive, $check)
$app = Join-Path $check 'BLACKOUT'
if (Test-Path "$app\docs\archive") { throw 'Legacy teaching materials were included in the Studio archive.' }
foreach ($item in @("app/blackout-$version.jar", "runtime/bin/server/jvm.dll", "docs/guide.md", "examples/AAU-grid.json", "README.md")) {
    if (!(Test-Path -LiteralPath "$app\$item")) { throw "Missing $item in $file" }
}
& "$PSScriptRoot\check-package.ps1" -App "$app\BLACKOUT.exe"
$hash = (Get-FileHash $archive -Algorithm SHA256).Hash.ToLowerInvariant()
[IO.File]::WriteAllText("$dist\SHA256SUMS.txt", "$hash  $file" + [char]10, [Text.Encoding]::ASCII)
Write-Output "Verified $archive ($hash)"
