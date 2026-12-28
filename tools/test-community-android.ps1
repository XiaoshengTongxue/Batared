param(
    [string]$Sdk = "D:\BataredAndroid\android-sdk",
    [string]$Jdk = "D:\dev-tools\jdk-17.0.2",
    [string]$Serial = "emulator-5580",
    [switch]$PrepareOnly
)
$ErrorActionPreference='Stop'
if ($Serial -notmatch '^emulator-\d+$') { throw "Use a disposable emulator" }
$root=Split-Path -Parent $PSScriptRoot
$source=Join-Path $root 'app/src/main/java/com/codex/xhsweb'
$fixture=Join-Path $root 'tools/qa/CommunityRegressionHarness.java'
$work=Join-Path $root 'build/qa-community-288'
$classes=Join-Path $work 'classes'
$dex=Join-Path $work 'dex'
New-Item -ItemType Directory -Force -Path $classes,$dex|Out-Null
$platforms=Get-ChildItem (Join-Path $Sdk 'platforms') -Directory | Where-Object {$_.Name -match '^android-\d+$'} | Sort-Object {$_.Name -replace 'android-','' -as [int]} -Descending
$android=Join-Path $platforms[0].FullName 'android.jar'
$tools=Get-ChildItem (Join-Path $Sdk 'build-tools') -Directory|Where-Object {Test-Path (Join-Path $_.FullName 'd8.bat')}|Sort-Object {[version]$_.Name} -Descending
$env:JAVA_HOME=$Jdk
$env:Path="$Jdk\bin;$env:Path"
$src=@('CommunityInfo.java','CommunityLinks.java','AnnouncementQueue.java') | ForEach-Object {Join-Path $source $_}
& (Join-Path $Jdk 'bin/javac.exe') -encoding UTF-8 -source 8 -target 8 -classpath $android -d $classes $src $fixture
if($LASTEXITCODE -ne 0){throw "javac failed"}
$compiled=Get-ChildItem -Recurse -File $classes -Filter '*.class'|ForEach-Object FullName
& (Join-Path $tools[0].FullName 'd8.bat') --lib $android --min-api 24 --output $dex $compiled
if($LASTEXITCODE -ne 0){throw "d8 failed"}
$jar=Join-Path $work 'fixture.jar'
& (Join-Path $Jdk 'bin/jar.exe') cf $jar -C $dex classes.dex
if($LASTEXITCODE -ne 0){throw "jar failed"}
if($PrepareOnly){Write-Output "Prepared standalone fixture DEX: $jar";exit 0}
$adb=Join-Path $Sdk 'platform-tools/adb.exe'
$remote="/data/local/tmp/batared-community-qa-$([guid]::NewGuid().ToString('N')).jar"
& $adb -s $Serial push $jar $remote
if($LASTEXITCODE -ne 0){throw "push failed"}
try {
   & $adb -s $Serial shell "CLASSPATH=$remote app_process /system/bin com.codex.xhsweb.CommunityRegressionHarness"
   if($LASTEXITCODE -ne 0){throw "Actual-class fixture failed"}
} finally { & $adb -s $Serial shell rm -f $remote | Out-Null }