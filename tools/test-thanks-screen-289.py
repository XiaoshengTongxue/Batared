"""Install the intended signed build first; exercise Settings from the launcher on a disposable emulator."""
import pathlib,re,time,subprocess,os,argparse,xml.etree.ElementTree as ET
p=argparse.ArgumentParser();p.add_argument('--serial',required=True);p.add_argument('--expect',nargs='*',default=[]);args=p.parse_args()
assert re.fullmatch('emulator-[0-9]+',args.serial)
adb=pathlib.Path(os.environ['ANDROID_HOME'])/'platform-tools'/'adb.exe'
def dev(*v,binary=False):
 b=subprocess.check_output([str(adb),'-s',args.serial,*map(str,v)],timeout=45)
 return b if binary else b.decode('utf-8','replace')
def sh(*v):return dev('shell',*v)
def nodes():
 text=dev('exec-out','uiautomator','dump','--compressed','/dev/tty')
 tree=ET.fromstring(text[text.index('<?xml'):text.rindex('</hierarchy>')+12])
 return list(tree.iter('node'))
def find(label,scroll=False,tries=5):
 for _ in range(tries):
  for n in nodes():
   if label==n.get('text') or label==n.get('content-desc'):return n
  if scroll:sh('input','swipe',535,2040,535,650,245)
  time.sleep(.45)
 raise RuntimeError('missing: '+label)
def tap(n):
 a=list(map(int,re.findall(r'\d+',n.get('bounds',''))))
 sh('input','tap',(a[0]+a[2])//2,(a[1]+a[3])//2);time.sleep(.55)
def menu():
 sh('am','start','-S','-W','-n','com.batared/com.codex.xhsweb.MainActivity')
 tap(find('我的',tries=8));tap(find('设置'));find('关于应用')
assert 'versionCode=289' in sh('dumpsys','package','com.batared')
menu()
n=find('项目鸣谢',True,7);find('查看项目');tap(n);find('搜索名单')
for name in args.expect:find(name,tries=5)
print('Native thanks opened; found '+str(len(args.expect))+' expected names',flush=True)
tap(find('搜索名单'));sh('input','text','noMatch289x9');find('没有找到匹配的名字')
print('Search empty state confirmed',flush=True)
sh('input','keyevent',4);time.sleep(.5)
if any(n.get('text')=='项目鸣谢' for n in nodes()) and not any(n.get('text')=='GitHub 项目' for n in nodes()):sh('input','keyevent',4)
n=find('使用说明与免责声明',scroll=True);tap(n);tap(find('查看《Batared 用户许可协议（EULA）》'))
for _ in range(3):
 content='\n'.join(n.get('text','') for n in nodes())
 if 'Apache License 2.0' in content and '2026 年 12 月 22 日' in content:break
 time.sleep(.4)
else:raise RuntimeError('updated EULA not found in rendered settings dialog')
print('Release EULA correctly shown from Settings',flush=True)
