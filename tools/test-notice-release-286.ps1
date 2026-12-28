param([Parameter(Mandatory=$true)][string]$Serial)
$ErrorActionPreference='Stop'
if($Serial -notmatch '^emulator-\d+$'){throw 'Dedicated emulator only'}
[Console]::OutputEncoding=[Text.UTF8Encoding]::new($false)
$adb=Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
function Adb([string[]]$A){$out=& $adb -s $Serial @A;if($LASTEXITCODE){throw 'adb failed'};return $out}
function Ui(){
 $s=(Adb @('exec-out','uiautomator','dump','/dev/tty')) -join ' '
 $a=$s.IndexOf('<?xml');$b=$s.LastIndexOf('</hierarchy>');if($a -lt 0 -or $b -le $a){throw 'UI not ready'}
 return [xml]$s.Substring($a,$b+12-$a)
}
function TapNode($node){if(!$node){throw 'Missing control'};$n=[regex]::Matches($node.bounds,'\d+');
 $x=[int]( ([int]$n[0].Value+[int]$n[2].Value)/2 );$y=[int]( ([int]$n[1].Value+[int]$n[3].Value)/2 )
 Adb @('shell',"input tap $x $y")|Out-Null}
function WaitNode($q){for($i=0;$i -lt 4;$i++){try{$u=Ui;$n=$u.SelectSingleNode($q);if($n){return $n}}catch{};Start-Sleep -Milliseconds 250};throw "Not visible: $q"}
function Selected($name){[void](WaitNode "//*[@text='$name' and @selected='true']");"PASS active notice category: $name"}
function Swipe([double]$from,[double]$to){
 $x=[int]($w*$from);$nx=[int]($w*$to);$y=[int]($h*.46)
 Adb @('shell',"input swipe $x $y $nx $y 320")|Out-Null}
$pkg=(Adb @('shell','dumpsys','package','com.batared')) -join ' ';if($pkg -notmatch 'versionCode=286\s' -or $pkg -notmatch 'versionName=3\.0\.36'){throw 'Wrong APK'}
Adb @('shell','am','start','-S','-W','-n','com.batared/com.codex.xhsweb.MainActivity')|Out-Null
$bellNode=WaitNode "//*[@content-desc='通知']";TapNode $bellNode;Selected '赞和收藏'
$u=Ui;$n=[regex]::Matches($u.SelectSingleNode('//node[@package="com.batared"]').bounds,'\d+');$w=[int]$n[2].Value;$h=[int]$n[3].Value
Swipe .82 .18;Selected '新增关注';Swipe .82 .18;Selected '评论和@';Swipe .82 .18;Selected '评论和@'
Swipe .08 .82;Selected '新增关注';Swipe .12 .82;Selected '赞和收藏';Swipe .12 .82;Selected '赞和收藏'
TapNode (WaitNode "//*[@text='评论和@']");Selected '评论和@'
Adb @('shell','input','keyevent','4')|Out-Null
[void](WaitNode "//*[@content-desc='通知']");'PASS system back exits notifications to Home'
TapNode (WaitNode "//*[@content-desc='我的' and @clickable='true']")
TapNode (WaitNode "//*[@content-desc='设置']")
[void](WaitNode "//*[contains(@text,'官方接口') and contains(@text,'网站会话')]")
'PASS settings introduction: official interface label, web session explained'
Adb @('shell','input','keyevent','4')|Out-Null
