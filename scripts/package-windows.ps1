param(
    [string]$Repository = "$HOME\.m2\repository",
    [string]$Destination = "$PSScriptRoot\..\target\windows"
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..").Path
$inputDir = "$root\target\package-input"
$javaDir = "$env:JAVA_HOME\bin"
if (!(Test-Path "$javaDir\jpackage.exe")) { throw "Set JAVA_HOME to a full JDK 21 or later." }
if ($env:PROCESSOR_ARCHITECTURE -ne 'AMD64') { throw 'Windows x64 is required.' }
if ((Test-Path $inputDir) -or (Test-Path "$Destination\BLACKOUT")) {
    throw 'Run mvn clean verify first and use an empty destination.'
}
New-Item -ItemType Directory -Force -Path $inputDir,$Destination | Out-Null
$project = ([xml](Get-Content "$root\pom.xml" -Raw)).project
$version = $project.version
$gson = $project.properties.'gson.version'
$fx = $project.properties.'javafx.version'
$jar = "blackout-$version.jar"
Copy-Item "$root\target\$jar" $inputDir
Copy-Item "$Repository\com\google\code\gson\gson\$gson\gson-$gson.jar" $inputDir
foreach ($module in @("base", "graphics", "controls")) {
    Copy-Item "$Repository\org\openjfx\javafx-$module\$fx\javafx-$module-$fx-win.jar" $inputDir
}
& "$javaDir\jpackage.exe" --type app-image --name BLACKOUT --app-version $version --input $inputDir --dest $Destination `
    --vendor "NyxKepler" --description "BLACKOUT Studio - educational grid simulator" `
    --icon "$root\src\main\resources\favicon.ico" --main-jar $jar --main-class et.edu.aau.blackout.ui.Launcher `
    --add-modules java.desktop,java.logging,java.prefs,java.xml,java.scripting,jdk.unsupported,jdk.unsupported.desktop,jdk.charsets,jdk.crypto.ec --java-options "--enable-native-access=ALL-UNNAMED"
if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }
$folder = Join-Path $Destination 'BLACKOUT'
# Some Windows JDKs copy a read-only launcher, which blocks the next Maven clean.
(Get-Item -LiteralPath "$folder\BLACKOUT.exe").IsReadOnly = $false
Copy-Item "$root\README.md" $folder
Copy-Item "$root\CHANGELOG.md" $folder
New-Item -ItemType Directory -Path "$folder\docs" | Out-Null
foreach ($item in 'guide.md','model.md','build.md','images','releases') {
    Copy-Item "$root\docs\$item" "$folder\docs" -Recurse
}
Copy-Item "$root\examples" -Destination "$folder\examples" -Recurse
Write-Output "Created $folder\BLACKOUT.exe"
