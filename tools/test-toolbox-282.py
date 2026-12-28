"""Offline JVM regression for the exact preference code and ordering logic used by Android.
Run with JDK 17 on PATH, or set JAVA_HOME. Uses no account data, network or Android device.
"""
from pathlib import Path
from tempfile import TemporaryDirectory
import os,re,subprocess
root=Path(__file__).resolve().parents[1]
pkg=root/'app/src/main/java/com/codex/xhsweb'
def src(n):return (pkg/(n+'.java')).read_text(encoding='utf-8-sig')
shell=src('ShellHeader')
settings=src('SettingsActivity')
tool=src('Toolbox')
names=re.search(r'String\[\] names=(\{[^;]+?\});\s*Toolbox config=',shell,re.S)[1]
args=re.search(r'new Toolbox\(host,"home",names,\s*(new int\[\]\{[^)]+?\})\);',shell)[1]
assert '"设置"' not in names and '深浅模式' in names and 'dark?R.drawable.t_mode_night:R.drawable.t_mode' in shell
assert 'v.setColorFilter(ink)' in shell and 'SettingsActivity.pickMode(host,' in shell
appearance=settings[settings.index('private void showAppearanceDialog()'):settings.index('private void paintModeRow(')]
assert '切换界面明暗，选择喜欢的主题色。' not in appearance and 'hintParams' not in appearance and 'TextView hint =' not in appearance
assert '"深浅模式"' not in appearance and 'pickMode(' not in appearance and 'modeIcon' not in appearance
assert 'addPanelLabel(card, "主题色")' in appearance and 'ThemeColor.setPrimary(' in appearance

from xml.etree import ElementTree
dpath=root/'app/src/main/res/drawable'; attr='{http://schemas.android.com/apk/res/android}pathData'
sun=ElementTree.parse(dpath/'t_mode.xml').getroot().find('path').get(attr); moon=ElementTree.parse(dpath/'t_mode_night.xml').getroot().find('path').get(attr)
assert len(re.findall('M',sun))==9 and sun!=moon and 'C' in moon
# v283 deliberately restores the classic single-page layout and toolbar account banner.
assert '通知' not in names and '刷新页面' not in names and '搜索' not in names and '账号管理' not in names
assert 'press(bell,host::openNotifications)' in shell and 'press(account,' in shell
assert 'new Intent(host,DownloadManagerActivity.class)' in shell and 'host::openSettings' not in shell and 'a::openSettings' in src('NativeApp')
assert 'SettingsActivity.openClassicTool(host,"filter")' in shell
assert 'SettingsActivity.openClassicTool(host,"theme")' in shell and 'modeSummaryView=addInfoRow(displayCard,"深浅模式"' in settings
assert 'screenWidthDp<360' in shell and '?3:4' in shell and 'tool(row,names[id],icons[id],handlers[id])' in shell
assert 'AccountStore.find(' in shell and 'press(edit,()->{dialog.dismiss();config.edit(this::openPanel);})' in shell
assert 'SECTIONS=' not in settings and 'settings_section' not in settings and 'void buildSection(' not in settings
assert 'offsetDescendantRectToMyCoords' in settings and 'settingsScroll.scrollTo' in settings
assert 'getIntent().removeExtra("classic_tool")' in settings and 'else if("filter".equals(tool))showFilterDialog();' in settings
for tok in ('关于应用','外观显示','播放与媒体','交互体验','工具功能','使用与支持','app_slogan','app_intro','addEyeCareRow','showReadingDialog','appearanceSummaryView','filterSummaryView','深浅模式','DownloadManagerActivity.class','showAccountsDialog','showClearCacheDialog','addCurrentVersionRow'):
    assert tok in settings[settings.index('private LinearLayout buildScreen()'):settings.index('private void handleBrandTap(')]
screen=settings[settings.index('private LinearLayout buildScreen()'):settings.index('private void handleBrandTap(')]
keys=['"外观显示"','"外观与主题"','"深浅模式"','"首页列数"','addEyeCareRow(displayCard)','"播放与媒体"','"视频源"','"视频画质"','"交互体验"','"触感反馈"','"工具功能"','"笔记工具"','"阅读增强"','"内容过滤"','"使用与支持"']
assert [screen.index(k) for k in keys]==sorted(screen.index(k) for k in keys)
assert 'addSectionTitle(linearLayout2, "浏览设置")' not in screen
assert 'AppSettings.isHideBottomBarOnScroll(a)' in src('NativeApp')
assert 'AppSettings.isImmersiveBrowsingEnabled(a)' in src('NativeReader')
assert 'AppSettings.isNightMode(this)' in src('MainActivity') and 'AppSettings.isNightMode(a)' in src('ActionPanel')
bars=src('ReadingSystemBars')
# Policy fixture; actual pixel coverage and normal mode restoration are checked by test-fullscreen-cutout-289.py.
for token in ('WindowInsets.Type.statusBars()|WindowInsets.Type.navigationBars();','BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE','ctl.show(bars)','ctl.hide(bars)','SYSTEM_UI_FLAG_IMMERSIVE_STICKY','LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS','LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES','cutout(w,prior.priorCutout)','setDecorFitsSystemWindows(!full)','in.getInsets(WindowInsets.Type.ime()).bottom'):assert token in bars
# Reading the IME inset for layout must never hide or show the user's keyboard.
import re
assert set(re.findall(r'ctl\.(?:hide|show)\(([^)]*)\)',bars))=={'bars'}
assert 'fullscreen || AppSettings.fullscreenReading(this)' in src('MainActivity')
assert 'void onWindowFocusChanged' in src('MainActivity') and 'void onWindowFocusChanged' in settings and '"全屏模式"' in settings
jhome=os.getenv('JAVA_HOME')
def java(cmd):return str(Path(jhome)/'bin'/cmd) if jhome else cmd
with TemporaryDirectory() as w:
    base=Path(w)
    def file(name,code):
        f=base/name; f.parent.mkdir(parents=True,exist_ok=True); f.write_text(code,encoding='utf-8')
    file('android/content/Context.java','''package android.content;
public class Context{public final SharedPreferences prefs=new SharedPreferences();
 final android.content.res.Resources res=new android.content.res.Resources();
 public SharedPreferences getSharedPreferences(String name,int m){return prefs;}
 public android.content.res.Resources getResources(){return res;}
}''')
    file('android/content/SharedPreferences.java','''package android.content; import java.util.*;
public class SharedPreferences{
 final Map<String,Object> values=new HashMap<>(); public SharedPreferences edit(){return this;} public void apply(){}
 public int getInt(String k,int d){return (Integer)values.getOrDefault(k,d);}
 public String getString(String k,String d){return (String)values.getOrDefault(k,d);}
 public boolean getBoolean(String k,boolean d){return (Boolean)values.getOrDefault(k,d);}
 public SharedPreferences putString(String k,String v){values.put(k,v);return this;}
 public SharedPreferences putBoolean(String k,boolean v){values.put(k,v);return this;}
 public SharedPreferences putInt(String k,int v){values.put(k,v);return this;}
 public SharedPreferences remove(String k){values.remove(k);return this;}
}''')
    file('android/content/res/Configuration.java','''package android.content.res; public class Configuration{
 public static final int UI_MODE_NIGHT_MASK=48,UI_MODE_NIGHT_YES=32; public int uiMode=16;}''')
    file('android/content/res/Resources.java','package android.content.res; public class Resources{final Configuration c=new Configuration();public Configuration getConfiguration(){return c;}}')
    file('android/app/Activity.java','package android.app; public class Activity extends android.content.Context{}')
    dest='com/codex/xhsweb/'
    file(dest+'AppSettings.java',src('AppSettings'))
    file(dest+'VideoSource.java',src('VideoSource'))
    ctor=tool[tool.index('final class Toolbox'):tool.index('    private void render()')].replace('    private ActionPanel panel;','')
    file(dest+'Toolbox.java','package com.codex.xhsweb; import android.app.Activity; import java.util.*;\n'+ctor+'}')
    file(dest+'Harness.java','''package com.codex.xhsweb;import java.util.*;import android.app.Activity;
class Harness{
 static int n;static void ck(boolean value){n++;if(!value)throw new AssertionError("case "+n);}
 public static void main(String[] a){Activity c=new Activity();String[] names=NAMES;
 ck(AppSettings.displayMode(c)==0);ck(!AppSettings.isNightMode(c));c.getResources().getConfiguration().uiMode=32;
 ck(AppSettings.isNightMode(c)); AppSettings.displayMode(c,1);ck(!AppSettings.isNightMode(c));
 AppSettings.displayMode(c,2); c.getResources().getConfiguration().uiMode=16;ck(AppSettings.isNightMode(c));
 AppSettings.displayMode(c,-1);ck(AppSettings.displayMode(c)==2);AppSettings.displayMode(c,0);ck(!AppSettings.isNightMode(c));
 Toolboard t=new Toolboard();
 Toolbox fresh=new Toolbox(c,"home",names,ARGS);ck(fresh.visible().equals(Arrays.asList(12,13,14,15,16,3,4)));
 AppSettings.tools(c,"home","2,11,-4,1,1,999,garbage,-12,3,0,7");Toolbox old=new Toolbox(c,"home",names,ARGS);
 ck(old.visible().equals(Arrays.asList(1,3,13,14,15,16)));ck(!Arrays.asList(AppSettings.tools(c,"home").split(",")).contains("7"));
 AppSettings.tools(c,"home","-7,15,7,3,-4,12,-13,16,14");Toolbox moved=new Toolbox(c,"home",names,ARGS);
 ck(moved.visible().equals(Arrays.asList(15,3,12,16,14)));
 ck(!Arrays.asList(AppSettings.tools(c,"home").split(",")).contains("-7"));ck(!Arrays.asList(AppSettings.tools(c,"home").split(",")).contains("7"));
 ck(new Toolbox(c,"home",names,ARGS).visible().equals(moved.visible()));
 AppSettings.tools(c,"home","16,-13,-12,3,15,14,-4,8,-6,9,1,-5,10,11");Toolbox custom282=new Toolbox(c,"home",names,ARGS);
 ck(custom282.visible().equals(Arrays.asList(16,3,15,14,8,9,1,10)));ck(!custom282.visible().contains(2)&&!custom282.visible().contains(11));
 AppSettings.tools(c,"home","3,-15,4,-14,12,-13,16");Toolbox hidden=new Toolbox(c,"home",names,ARGS);
 ck(hidden.visible().equals(Arrays.asList(3,4,12,16)));ck(AppSettings.tools(c,"home").startsWith("3,-15,4,-14,12,-13,16"));
 AppSettings.tools(c,"home","3,-14,4,15,12,16,-13");Toolbox mixed=new Toolbox(c,"home",names,ARGS);ck(mixed.visible().equals(Arrays.asList(3,4,15,12,16)));
 AppSettings.tools(c,"home","12,13,14,15,16,3,4,8,7");Toolbox user9=new Toolbox(c,"home",names,ARGS);
 ck(user9.visible().equals(Arrays.asList(12,13,14,15,16,3,4,8)));
 AppSettings.tools(c,"home","8,3,16,14,-12,4,-13");Toolbox from284=new Toolbox(c,"home",names,ARGS);
 ck(from284.visible().equals(Arrays.asList(8,3,16,14,15,4)));ck(AppSettings.tools(c,"home").startsWith("8,3,16,14,15,-12,4,-13"));
 ck(new Toolbox(c,"home",names,ARGS).visible().equals(from284.visible()));
 AppSettings.tools(c,"home","3,-14,-4,-12,-13,-16");Toolbox onlyDown=new Toolbox(c,"home",names,ARGS);ck(onlyDown.visible().equals(Arrays.asList(3,15)));
 AppSettings.tools(c,"home","-15,3,14,-4,-12,-13,-16");Toolbox hidden285=new Toolbox(c,"home",names,ARGS);ck(hidden285.visible().equals(Arrays.asList(3,14)));ck(!hidden285.visible().contains(7));
 AppSettings.tools(c,"note","2,-1,0");Toolbox note=new Toolbox(c,"note",new String[]{"导出","摘要","分享"});ck(note.visible().equals(Arrays.asList(2,0)));
 ck(!AppSettings.fullscreenReading(c));AppSettings.fullscreenReading(c,true);ck(AppSettings.fullscreenReading(c));ck(!AppSettings.isImmersiveBrowsingEnabled(c));
 AppSettings.setImmersiveBrowsingEnabled(c,true);AppSettings.fullscreenReading(c,false);ck(AppSettings.isImmersiveBrowsingEnabled(c));ck(!AppSettings.fullscreenReading(c));AppSettings.setImmersiveBrowsingEnabled(c,false);
 AppSettings.setImmersiveBrowsingEnabled(c,true);ck(AppSettings.isImmersiveBrowsingEnabled(c));AppSettings.setImmersiveBrowsingEnabled(c,false);ck(!AppSettings.isImmersiveBrowsingEnabled(c));
 AppSettings.setHideBottomBarOnScroll(c,false);ck(!AppSettings.isHideBottomBarOnScroll(c));AppSettings.setHideBottomBarOnScroll(c,true);ck(AppSettings.isHideBottomBarOnScroll(c));
 AppSettings.minimumLikes(c,12);ck(AppSettings.minimumLikes(c)==12);AppSettings.setFilterKeywords(c,"demo");ck(AppSettings.getFilterKeywords(c).equals("demo"));
 AppSettings.setFilterAuthors(c,"author");ck(AppSettings.getFilterAuthors(c).equals("author"));AppSettings.setFilterAdsEnabled(c,false);ck(!AppSettings.isFilterAdsEnabled(c));
 System.out.println(n+" preference and migration cases passed; classic UI, direct destinations and native actions checked.");
 }}'''.replace('Toolboard t=new Toolboard();','').replace('NAMES',names).replace('ARGS',args))
    subprocess.run([java('javac'),'-encoding','UTF-8','-d',str(base),*[str(f) for f in base.rglob('*.java')]],check=True)
    subprocess.run([java('java'),'-cp',str(base),'com.codex.xhsweb.Harness'],check=True)
