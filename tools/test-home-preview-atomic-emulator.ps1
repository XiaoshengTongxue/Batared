param([Parameter(Mandatory=$true)][string]$Serial)
$ErrorActionPreference='Stop'
if ($Serial -notmatch '^emulator-[0-9]+$') {throw 'Use only a disposable emulator.'}
$root=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$jdk=$env:JAVA_HOME; $sdk=$env:ANDROID_HOME
if (-not $sdk) {$sdk=$env:ANDROID_SDK_ROOT}
$platform=Join-Path $sdk 'platforms\android-35\android.jar'
$bt=Get-ChildItem (Join-Path $sdk 'build-tools') -Directory | Sort-Object Name -Descending | Where-Object {Test-Path (Join-Path $_.FullName 'lib\d8.jar')} | Select-Object -First 1
$tmp=Join-Path (Join-Path $root 'app\build') ('home-atomic-qa-'+[Guid]::NewGuid().ToString('N'))
$classes=Join-Path $tmp 'classes';[void](New-Item -Force -ItemType Directory -Path $classes)
$cache=Join-Path $root 'app\src\main\java\com\codex\xhsweb\MineCache.java'
$test=Join-Path $PSScriptRoot 'HomePreviewAtomicHarness.java'
& (Join-Path $jdk 'bin\javac.exe') -source 8 -target 8 -encoding UTF-8 -cp $platform -d $classes $cache (Join-Path (Split-Path $cache) 'StartThumbs.java') $test
if($LASTEXITCODE){throw 'javac failed'}
$jar=Join-Path $tmp 'harness.jar';$dex=Join-Path $tmp 'harness.zip'
& (Join-Path $jdk 'bin\jar.exe') cf $jar -C $classes .
if($LASTEXITCODE){throw 'jar failed'}
& (Join-Path $jdk 'bin\java.exe') -cp (Join-Path $bt.FullName 'lib\d8.jar') com.android.tools.r8.D8 --min-api 26 --lib $platform --output $dex $jar
if($LASTEXITCODE){throw 'd8 failed'}
$adb=Join-Path $sdk 'platform-tools\adb.exe';$tag=[Guid]::NewGuid().ToString('N')
$hardware=(& $adb -s $Serial shell getprop ro.hardware).Trim()
if($LASTEXITCODE -or $hardware -notmatch '^(ranchu|goldfish)'){throw 'Not a disposable Android emulator.'}
$remote="/data/local/tmp/batared-home-atomic-qa-$tag"
& $adb -s $Serial shell mkdir -p $remote
& $adb -s $Serial push $dex "$remote/harness.zip"
if($LASTEXITCODE){throw 'adb push failed'}
& $adb -s $Serial shell chmod 444 "$remote/harness.zip"
& $adb -s $Serial shell "CLASSPATH=$remote/harness.zip app_process / com.codex.xhsweb.HomePreviewAtomicHarness $remote/cache"
if($LASTEXITCODE){throw 'Android cache test failed'}
