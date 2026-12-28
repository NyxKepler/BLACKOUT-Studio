param([string]$Repository = "$HOME\.m2\repository")
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..").Path
$versions = ([xml](Get-Content "$root\pom.xml" -Raw)).project.properties
$javafx = $versions.'javafx.version'
$gson = $versions.'gson.version'
$fx = (Get-ChildItem "$Repository\org\openjfx" -Recurse -Filter "*$javafx-win.jar").FullName -join ';'
$cp = "$root\target\classes;$root\target\test-classes;$Repository\com\google\code\gson\gson\$gson\gson-$gson.jar"
& "$env:JAVA_HOME\bin\java.exe" --module-path $fx --add-modules javafx.controls -cp $cp et.edu.aau.blackout.ui.Walkthrough
if ($LASTEXITCODE -ne 0) { throw 'JavaFX walkthrough failed.' }
