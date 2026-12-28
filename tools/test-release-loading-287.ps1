param([Parameter(Mandatory=$true)][string]$Serial,[switch]$TestOffline)
# UTF-8 BOM for Windows PowerShell 5.1. Only touches the dedicated test emulator.
$ErrorActionPreference='Stop'
if($Serial -notmatch '^emulator-\d+$'){throw 'A test emulator is required'}
$adb=Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
function A([string[]]$list){$r=& $adb -s $Serial @list;if($LASTEXITCODE){throw 'adb command failed'};return $r}
function Tree(){
 $s=(A @('exec-out','uiautomator','dump','/dev/tty')) -join ' ';$i=$s.IndexOf('<?xml');$j=$s.LastIndexOf('</hierarchy>')
 if($i -ge 0 -and $j -gt $i){return [xml]$s.Substring($i,$j+12-$i)};return $null
}
function WaitMatch([scriptblock]$check,[int]$count=8){for($i=0;$i -lt $count;$i++){try{$ui=Tree;if($ui){$value=& $check $ui;if($value){return $value}}}catch{};Start-Sleep -Milliseconds 500};throw 'Timed out waiting for expected native screen'}
function Tap($node){$c=[regex]::Matches($node.bounds,'-?\d+');$x=[int](([int]$c[0].Value+[int]$c[2].Value)/2);$y=[int](([int]$c[1].Value+[int]$c[3].Value)/2);A @('shell',"input tap $x $y")|Out-Null}
function StartHome(){A @('shell','am','start','-S','-W','-n','com.batared/com.codex.xhsweb.MainActivity')|Out-Null;[void](WaitMatch {param($u)$u.SelectSingleNode("//*[@content-desc='通知']")});'PASS start from actual Home'}
function HomeState($u){
 if($u.SelectSingleNode("//*[@text='去登录' or @text='去验证']")){return 'official gate'}
 if($u.SelectSingleNode("//*[@text='重新加载']") -and $u.SelectSingleNode("//*[@text='查看官方页面']")){return 'native recovery'}
 $l=$u.SelectSingleNode("//node[contains(@class,'RecyclerView')]")
 if($l -and $l.SelectSingleNode(".//node[@clickable='true'][descendant::node[string-length(@text)>0]]")){return 'content'}
 return ''
}
$p=(A @('shell','dumpsys','package','com.batared')) -join ' '
if($p -notmatch 'versionCode=287\s' -or $p -notmatch 'versionName=3\.0\.37'){throw 'Wrong APK version'}
StartHome
$condition=WaitMatch {param($u) HomeState $u} 10
"PASS home settled: $condition"
if($TestOffline){
 if($Serial -ne 'emulator-5580'){throw 'Network test restricted to dedicated emulator-5580'}
 # Restore original radio state even if any assertion fails. No app data reset, account operation or real hardware.
 $original=((A @('shell','cmd','connectivity','airplane-mode')) -join ' ').Trim()
 if($original -notin @('enabled','disabled')){throw 'Unknown initial airplane state'}
 $wifi=((A @('shell','settings','get','global','wifi_on')) -join ' ').Trim()
 if($wifi -notin @('0','1')){throw 'Unknown initial Wi-Fi state'}
 try{
   A @('shell','cmd','connectivity','airplane-mode','enable')|Out-Null
   A @('shell','svc','wifi','disable')|Out-Null
   Start-Sleep -Seconds 2
   StartHome
   $r=WaitMatch {param($u) if($u.SelectSingleNode("//*[@text='查看官方页面']")){$u.SelectSingleNode("//*[@text='重新加载']")}} 12
   $screen=Tree
   if($screen.SelectSingleNode("//*[@text='未能连接官方页面']")){'PASS native main-frame network failure is explicit'}
   elseif($screen.SelectSingleNode("//*[@text='暂未读到页面内容']")){'PASS runtime supplied no main-frame network code; neutral empty-data recovery surfaced'}
   elseif($screen.SelectSingleNode("//*[@text='当前网页内核未能显示此页']")){throw 'Offline must not be blamed on WebView syntax'}
   else{throw 'Unexpected UI during offline test'}
   Tap $r
   [void](WaitMatch {param($u) if($u.SelectSingleNode("//*[@text='查看官方页面']")){$u.SelectSingleNode("//*[@text='重新加载']")}} 12)
   'PASS user-initiated retry returns to actionable state with no permanent spinner'
 }finally{
   if($original -eq 'disabled'){A @('shell','cmd','connectivity','airplane-mode','disable')|Out-Null}
   if($wifi -eq '1'){A @('shell','svc','wifi','enable')|Out-Null}
   Start-Sleep -Seconds 2
   $restored=((A @('shell','cmd','connectivity','airplane-mode')) -join ' ').Trim()
   $wf=((A @('shell','settings','get','global','wifi_on')) -join ' ').Trim()
   if($original -ne $restored -or $wifi -ne $wf){throw 'Verify emulator radio restoration manually'}
   'PASS original test-emulator airplane/Wi-Fi states restored'
 }
}
