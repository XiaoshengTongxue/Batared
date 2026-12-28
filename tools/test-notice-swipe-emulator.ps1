param([Parameter(Mandatory=$true)][string]$Serial,[switch]$BuildOnly)
$ErrorActionPreference='Stop'
if($Serial -notmatch '^emulator-\d+$'){throw 'Only an emulator is supported.'}
$root=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$tmp=Join-Path $root 'app\build\notice-device-test-286'
$java=Join-Path $tmp 'app\src\main\java\com\codex\xhsweb'
[void](New-Item -ItemType Directory -Force -Path $java)
Copy-Item (Join-Path $root 'app\src\main\java\com\codex\xhsweb\NoticeSwipeSurface.java'),(Join-Path $PSScriptRoot 'NoticeSwipeFixture.java') -Destination $java -Force
Copy-Item (Join-Path $root 'build.gradle'),(Join-Path $root 'gradle.properties') $tmp -Force
$enc=[Text.UTF8Encoding]::new($false)
[IO.File]::WriteAllText((Join-Path $tmp 'settings.gradle'),"rootProject.name='NoticeSwipeFixture'; include ':app'",$enc)
[IO.File]::WriteAllText((Join-Path $tmp 'app\build.gradle'),@"
apply plugin:'com.android.application'
android {
 namespace 'com.codex.xhsweb'
 compileSdk 35
 defaultConfig { applicationId 'com.batared.qa.notice286'; minSdk 24; targetSdk 34 }
 compileOptions {sourceCompatibility JavaVersion.VERSION_1_8; targetCompatibility JavaVersion.VERSION_1_8}
}
"@,$enc)
[IO.File]::WriteAllText((Join-Path $tmp 'app\src\main\AndroidManifest.xml'),'<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application android:theme="@android:style/Theme.Material.Light.NoActionBar"><activity android:name=".NoticeSwipeFixture" android:exported="true"/></application></manifest>',$enc)
& (Join-Path $root 'gradlew.bat') -p $tmp :app:assembleDebug --offline --max-workers=2 '-Dorg.gradle.jvmargs=-Xmx768m -Dfile.encoding=UTF-8'
if($LASTEXITCODE){throw 'Fixture build failed.'}
if($BuildOnly){return}
$adb=Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
& $adb -s $Serial install -r --no-streaming (Join-Path $tmp 'app\build\outputs\apk\debug\app-debug.apk')
if($LASTEXITCODE){throw 'Fixture install failed.'}
& $adb -s $Serial shell am force-stop com.batared.qa.notice286
& $adb -s $Serial shell am start -W -n com.batared.qa.notice286/com.codex.xhsweb.NoticeSwipeFixture
if($LASTEXITCODE){throw 'Fixture launch failed.'}
try {
 for($i=0;$i -lt 15;$i++){
  Start-Sleep -Seconds 1
  $pidTxt=(& $adb -s $Serial shell pidof com.batared.qa.notice286).Trim()
  if(-not $pidTxt){throw 'Fixture stopped unexpectedly.'}
  $logs=(& $adb -s $Serial logcat --pid=$pidTxt -d -s Notice286:I '*:S') -join "`n"
  if($logs.Contains('RESULT FAIL')){Write-Output $logs;throw 'Touch dispatch assertions failed.'}
  if($logs.Contains('RESULT PASS 12 assertions')){Write-Output $logs;return}
 }
 Write-Output $logs;throw 'Gesture fixture did not finish.'
} finally {& $adb -s $Serial shell am force-stop com.batared.qa.notice286}
