param([Parameter(Mandatory=$true)][string]$Serial)
$ErrorActionPreference='Stop'
if($Serial -notmatch '^emulator-\d+$'){throw 'Only an emulator is supported.'}
$root=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$tmp=Join-Path $root 'app\build\footer-device-test'
$java=Join-Path $tmp 'app\src\main\java\com\codex\xhsweb'
$res=Join-Path $tmp 'app\src\main\res\drawable-nodpi'
[void](New-Item -ItemType Directory -Force -Path $java,$res)
Copy-Item (Join-Path $root 'app\src\main\java\com\codex\xhsweb\BrandLoading.java'),(Join-Path $root 'app\src\main\java\com\codex\xhsweb\PagingFooter.java'),(Join-Path $PSScriptRoot 'FooterFixture.java') -Destination $java -Force
Copy-Item (Join-Path $root 'app\src\main\res\drawable-nodpi\ic_brand_tuber.png') $res -Force
Copy-Item (Join-Path $root 'build.gradle'),(Join-Path $root 'gradle.properties') $tmp -Force
$enc=[Text.UTF8Encoding]::new($false)
# Exercise the same resize + card-transition methods used by the release Home UI.
$app=[IO.File]::ReadAllText((Join-Path $root 'app\src\main\java\com\codex\xhsweb\NativeApp.java')).Replace("`r`n","`n")
$first=$app.IndexOf('void animateGrid(Map<String,Rect> old,int version)')
$last=$app.IndexOf('boolean red()', $first)
if($first -lt 0 -or $last -le $first){throw 'Cannot locate production column handlers.'}
$dest=Join-Path $java 'FooterFixture.java'
[IO.File]::WriteAllText($dest,([IO.File]::ReadAllText($dest).Replace('// INSERT_GRID_METHODS',$app.Substring($first,$last-$first))),$enc)
[IO.File]::WriteAllText((Join-Path $tmp 'settings.gradle'),"rootProject.name='FooterFixture'; include ':app'",$enc)
[IO.File]::WriteAllText((Join-Path $tmp 'app\build.gradle'),@"
apply plugin:'com.android.application'
android {
 namespace 'com.codex.xhsweb'
 compileSdk 35
 defaultConfig { applicationId 'com.batared.qa.footer281'; minSdk 24; targetSdk 34 }
 compileOptions {sourceCompatibility JavaVersion.VERSION_1_8; targetCompatibility JavaVersion.VERSION_1_8}
}
dependencies {implementation 'androidx.annotation:annotation:1.9.1';implementation 'androidx.recyclerview:recyclerview:1.3.0';implementation 'androidx.core:core-ktx:1.16.0';implementation 'org.jetbrains.kotlin:kotlin-stdlib:2.0.21'}
configurations.configureEach { exclude group: 'org.jetbrains.kotlin', module: 'kotlin-stdlib-common' }
"@,$enc)
[IO.File]::WriteAllText((Join-Path $tmp 'app\src\main\AndroidManifest.xml'),'<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application android:theme="@android:style/Theme.Material.Light.NoActionBar"><activity android:name=".FooterFixture" android:exported="true"/></application></manifest>',$enc)
& (Join-Path $root 'gradlew.bat') -p $tmp :app:assembleDebug --offline --max-workers=2 '-Dorg.gradle.jvmargs=-Xmx768m -Dfile.encoding=UTF-8'
if($LASTEXITCODE){throw 'Fixture build failed.'}
$adb=Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
& $adb -s $Serial install -r --no-streaming (Join-Path $tmp 'app\build\outputs\apk\debug\app-debug.apk')
if($LASTEXITCODE){throw 'Fixture install failed.'}
foreach($mode in 'false','true'){
    & $adb -s $Serial shell am force-stop com.batared.qa.footer281
    & $adb -s $Serial shell am start -W -n com.batared.qa.footer281/com.codex.xhsweb.FooterFixture --ez linear $mode
    $size=(& $adb -s $Serial shell wm size | Select-Object -Last 1) -replace '.*: ',''
    $w,$h=$size.Trim().Split('x');$x=[int]$w/2;$y1=[int]([int]$h*.80);$y2=[int]([int]$h*.28)
    for($i=0;$i -lt 4;$i++){& $adb -s $Serial shell input swipe ([int]$x) $y1 ([int]$x) $y2 120;Start-Sleep -Milliseconds 280}
    Start-Sleep -Seconds 6
    $pidTxt=(& $adb -s $Serial shell pidof com.batared.qa.footer281).Trim()
    $logs=(& $adb -s $Serial logcat --pid=$pidTxt -d -s Footer281:I '*:S') -join "`n"
    Write-Output $logs
    if($mode -eq 'false' -and -not $logs.Contains('reflow=true')){throw 'Actual column resize did not complete while footer was present.'}
    if(-not $logs.Contains("painted fullWidth=true aboveNav=true linear=$mode") -or -not $logs.Contains('finished removed=true previousRowsIntact=true visibleWasChecked=true')){throw "Incomplete viewport check for linear=$mode"}
}
& $adb -s $Serial shell am force-stop com.batared.qa.footer281
