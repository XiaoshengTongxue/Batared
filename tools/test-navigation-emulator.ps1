param([Parameter(Mandatory=$true)][string]$Serial)
$ErrorActionPreference='Stop'
if($Serial -notmatch '^emulator-[0-9]+$'){throw 'Use only a dedicated QA emulator, never an account holder phone.'}
[Console]::OutputEncoding=[Text.UTF8Encoding]::new($false)
$adb=Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
function Droid([string[]]$A){ $x=& $adb -s $Serial @A;if($LASTEXITCODE){throw "adb returned $LASTEXITCODE"};return $x }
function Ui(){
    $r=(Droid @('exec-out','uiautomator','dump','/dev/tty')) -join ' '
    $a=$r.IndexOf('<?xml');$b=$r.LastIndexOf('</hierarchy>');if($a -lt 0 -or $b -le $a){throw 'UI hierarchy unavailable'}
    return [xml]$r.Substring($a,$b+12-$a)
}
function ByDesc($tree,$label){$tree.SelectSingleNode("//*[@content-desc='$label']")}
function Tab($tree,$label){$tree.SelectSingleNode("//*[@content-desc='$label' and @clickable='true' and contains(@class,'LinearLayout')]")}
function Point($node){if(!$node){throw 'target missing'};$m=[regex]::Matches($node.bounds,'\d+');$x=[int]( ([int]$m[0].Value+[int]$m[2].Value)/2 );$y=[int]( ([int]$m[1].Value+[int]$m[3].Value)/2 );return "$x $y"}
function Check($ok,$what){if(!$ok){throw $what};"PASS $what"}
function Tap($tree,$label){$xy=Point (Tab $tree $label);Droid @('shell',"input tap $xy") | Out-Null}
function Chosen($tree,$label){$n=Tab $tree $label;return ($n -and $n.selected -eq 'true')}
function Ready($label){for($i=0;$i -lt 4;$i++){try{$t=Ui;if(Chosen $t $label){return $t}}catch{};Start-Sleep -Milliseconds 350};throw "expected tab $label"}
$pkg=(Droid @('shell','dumpsys','package','com.batared')) -join ' '
Check (($pkg -match 'versionCode=282\s') -and ($pkg -match 'versionName=3\.0\.32')) 'installed 3.0.32/282'
Droid @('shell','am','start','-W','-n','com.batared/com.codex.xhsweb.MainActivity') | Out-Null
$t=Ui
if(!(Chosen $t '首页')){Tap $t '首页';$t=Ready '首页'}
Check ([bool](ByDesc $t '通知')) 'home bell available'
Tap $t '发现';$t=Ready '发现'
Check (!(ByDesc $t '打开完整网页版')) 'no Discover globe'
Tap $t '我的';$t=Ready '我的'
Check ((!(ByDesc $t '打开完整网页版')) -and [bool](ByDesc $t '切换账号') -and [bool](ByDesc $t '设置')) 'Mine header keeps account/settings, not globe'
Check ((!$t.SelectSingleNode("//*[@text='账号管理' or @text='下载管理' or @text='通知']"))) 'Mine quick-action row removed'
Tap $t '消息';$t=Ready '消息'
Droid @('shell','input','keyevent','4') | Out-Null;Start-Sleep -Milliseconds 400
$t=Ready '消息'
Droid @('shell','input','keyevent','4') | Out-Null;Start-Sleep -Milliseconds 400
$t=Ready '消息';Check (Chosen $t '消息') 'back twice stays in Messages, not Home'
Tap $t '首页';$t=Ready '首页'
# Actual double touch sent inside one adb shell; a separate JVM fixture checks exact request counts/selected section.
$xy=Point (Tab $t '首页');Droid @('shell',"input tap $xy; input tap $xy") | Out-Null
$t=Ready '首页';Check (Chosen $t '首页') 'real taps keep Home active'
function ByText($tree,$txt){$tree.SelectSingleNode("//*[@text='$txt']")}
function TouchNode($n){$xy=Point $n;Droid @('shell',"input tap $xy")|Out-Null;Start-Sleep -Milliseconds 300}
function HaveText($label){for($i=0;$i -lt 4;$i++){try{$u=Ui;if(ByText $u $label){return $u}}catch{};Start-Sleep -Milliseconds 300};throw "not found: $label"}
function HomeFromSettings(){for($i=0;$i -lt 4;$i++){$u=Ui;if(Chosen $u '首页'){return $u};Droid @('shell','input','keyevent','4') | Out-Null; Start-Sleep -Milliseconds 300};throw 'Home not reached'}
TouchNode (ByDesc $t '打开工具箱')
$u=HaveText '全部设置'
if(ByText $u '内容过滤'){
    TouchNode (ByText $u '内容过滤')
    $u=HaveText '屏蔽关键词'
    Check (([bool](ByText $u '屏蔽博主')) -and ([bool](ByText $u '最低点赞数'))) 'toolbox opens native filter rules'
    $t=HomeFromSettings;TouchNode (ByDesc $t '打开工具箱');$u=HaveText '全部设置'
}else{"INFO saved custom toolbox hides filter; do not change the user's ordering."}
TouchNode (ByText $u '全部设置');$u=HaveText '外观与导航'
TouchNode (ByText $u '外观与导航');$u=HaveText '深浅模式'
TouchNode (ByText $u '深浅模式');$u=HaveText '浅色'
Check (([bool](ByText $u '跟随系统')) -and ([bool](ByText $u '深色'))) 'native theme choices: system/light/dark'
Droid @('shell','input','keyevent','4')|Out-Null
$t=HomeFromSettings;Check (Chosen $t '首页') 'back to Home without changing any setting'
