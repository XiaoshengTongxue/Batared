param([Parameter(Mandatory=$true)][string]$Serial,[switch]$SettingsOnly)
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
Check (($pkg -match 'versionCode=285\s') -and ($pkg -match 'versionName=3\.0\.35')) 'installed 3.0.35/285'
Droid @('shell','am','start','-W','-n','com.batared/com.codex.xhsweb.MainActivity') | Out-Null
$t=Ui
if(!(Chosen $t '首页')){Tap $t '首页';$t=Ready '首页'}
Check ([bool](ByDesc $t '通知')) 'home bell available'
if(-not $SettingsOnly){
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
}
function ByText($tree,$txt){$tree.SelectSingleNode("//*[@text='$txt']")}
function TouchNode($n){$xy=Point $n;Droid @('shell',"input tap $xy")|Out-Null;Start-Sleep -Milliseconds 300}
function HaveText($label){for($i=0;$i -lt 4;$i++){try{$u=Ui;if(ByText $u $label){return $u}}catch{};Start-Sleep -Milliseconds 300};throw "not found: $label"}
function HomeFromSettings(){for($i=0;$i -lt 4;$i++){$u=Ui;if(Chosen $u '首页'){return $u};Droid @('shell','input','keyevent','4') | Out-Null; Start-Sleep -Milliseconds 300};throw 'Home not reached'}
function Back(){Droid @('shell','input','keyevent','4')|Out-Null;Start-Sleep -Milliseconds 250}
function OpenTools(){ $homeTree=HomeFromSettings;TouchNode (ByDesc $homeTree '打开工具箱');return HaveText '切换账号' }
$u=OpenTools
Check (([bool](ByText $u '编辑')) -and ([bool](ByDesc $u '关闭工具箱')) -and (!(ByText $u '全部设置'))) 'classic account banner and compact editable tool panel'
Check (([bool](ByText $u '沉浸浏览')) -and ([bool](ByText $u '下滑隐藏底栏'))) 'native immersive and scroll-bar toggles visible'
Check (!(ByText $u '设置') -and [bool](ByText $u '深浅模式')) 'general settings removed from visible tools'
TouchNode (ByText $u '深浅模式');$u=HaveText '浅色'
Check (([bool](ByText $u '跟随系统')) -and ([bool](ByText $u '深色'))) 'toolbox mode button opens real choices directly'
Back;$u=OpenTools
TouchNode (ByText $u '编辑');$u=HaveText '自定义工具箱'
Check (!(ByText $u '设置') -and [bool](ByText $u '深浅模式')) 'no general settings in toolbox editor'
Back;$u=HaveText '切换账号'
TouchNode (ByText $u '内容过滤');$u=HaveText '屏蔽关键词'
Check (([bool](ByText $u '屏蔽博主')) -and ([bool](ByText $u '过滤低赞笔记'))) 'real classic filter panel'
Back;$u=HaveText '内容过滤'
Check (([bool](ByText $u '设置')) -and (!(ByText $u '屏蔽关键词'))) 'filter dialog closes over its original settings row'
$u=OpenTools;TouchNode (ByText $u '外观与主题');$u=HaveText '主题色'
Check (([bool](ByText $u '外观与主题')) -and (!(ByText $u '深浅模式')) -and !(ByText $u '切换界面明暗，选择喜欢的主题色。')) 'classic palette has no mode row or redundant subtitle'
Back;$u=HaveText '外观与主题'
Check ([bool](ByText $u '深浅模式')) 'theme dialog closes at classic appearance row'
TouchNode (ByText $u '深浅模式');$u=HaveText '浅色'
Check (([bool](ByText $u '跟随系统')) -and ([bool](ByText $u '深色'))) 'system, light and dark all available'
Back
$home=HomeFromSettings;Tap $home '我的';$u=Ready '我的'
TouchNode (ByDesc $u '设置');$u=HaveText '关于应用' 
Check (([bool](ByText $u '多账号')) -and [bool](ByText $u '外观显示') -and !(ByText $u '阅读偏好')) 'old settings single page restored'
Back;$u=Ready '我的';Tap $u '发现';$u=Ready '发现';TouchNode (ByDesc $u '设置');$u=HaveText '关于应用'
Check ([bool](ByText $u '多账号')) 'classic settings also reachable through Discover'
Back;$u=Ready '发现';Tap $u '首页';$t=Ready '首页';Check (Chosen $t '首页') 'returned to Home without saving any changes' 
