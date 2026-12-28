"""Full-screen edge/cutout regression. Run only against a dedicated emulator:
python tools/test-fullscreen-cutout-289.py --serial emulator-5580 [--baseline]
Requires Android 14 emulator, adb on PATH or ANDROID_HOME.
Only changes this emulator's cutout, rotation, and app's reading switch, restoring them in finally.
No logins, user data, or account operations. PNG evidence under ignored build folder.
"""
import argparse, os, pathlib, re, subprocess, time, io, xml.etree.ElementTree as ET
import struct,zlib
class RawScreenshot:
 def __init__(self,blob):
  self.rows=[];self.w,self.h,depth,kind,_,_,interlace=struct.unpack('>IIBBBBB',blob[16:29])
  assert depth==8 and kind in (2,6) and interlace==0
  self.size=(self.w,self.h);self.bpp={2:3,6:4}[kind];off=8;parts=[]
  while off+8<len(blob):
   size=struct.unpack('>I',blob[off:off+4])[0]
   if blob[off+4:off+8]==b'IDAT':parts.append(blob[off+8:off+8+size])
   off+=12+size
  self.data=zlib.decompress(b''.join(parts))
 def getpixel(self,pt):
  x,y=pt;b=self.bpp;w=b*self.w
  while len(self.rows)<=y:
   row=len(self.rows);start=row*(w+1);mode=self.data[start];v=bytearray(self.data[start+1:start+w+1]);prev=self.rows[-1] if row else bytearray(w)
   for i in range(w) if mode else ():
    a=v[i-b] if i>=b else 0;up=prev[i];c=prev[i-b] if i>=b else 0
    if mode==1:add=a
    elif mode==2:add=up
    elif mode==3:add=(a+up)//2
    elif mode==4:
     q=a+up-c; A,B,C=abs(q-a),abs(q-up),abs(q-c);add=a if A<=B and A<=C else up if B<=C else c
    else:raise ValueError('unsupported PNG filter')
    v[i]=(v[i]+add)&255
   self.rows.append(v)
  return tuple(self.rows[y][x*b:x*b+3])
p=argparse.ArgumentParser();p.add_argument('--serial',required=True);p.add_argument('--baseline',action='store_true');args=p.parse_args()
assert re.fullmatch(r'emulator-\d+',args.serial),'dedicated emulator only'
sdk=os.environ.get('ANDROID_HOME');adb=str(pathlib.Path(sdk,'platform-tools','adb.exe')) if sdk else 'adb'; serial=args.serial
target='com.batared/com.codex.xhsweb.MainActivity'; ov='com.android.internal.display.cutout.emulation.tall'
out=pathlib.Path('build/qa-cutout289', 'baseline' if args.baseline else 'final');out.mkdir(parents=True,exist_ok=True)
def dev(*argv,binary=False):
 b=subprocess.check_output([adb,'-s',serial,*map(str,argv)],timeout=50);return b if binary else b.decode('utf-8','replace').strip()
def sh(*a):return dev('shell',*a)
def swipe(x,y,X,Y):sh('input','swipe',x,y,X,Y,280);time.sleep(.35)
def ui():
 b=dev('exec-out','uiautomator','dump','--compressed','/dev/tty')
 return ET.fromstring(b[b.index('<?xml'): b.rindex('</hierarchy>')+12])
def match(tree,label):
 for n in tree.iter('node'):
  if n.get('text')==label or n.get('content-desc')==label:return n
def xy(n):
 a=list(map(int,re.findall(r'-?\d+',n.get('bounds',''))));return (a[0]+a[2])//2,(a[1]+a[3])//2
def click(n):sh('input','tap',*xy(n));time.sleep(.5)
def require(label,tries=4,scroll=False):
 for i in range(tries):
  q=ui();n=match(q,label)
  if n is not None:return q,n
  if scroll:swipe(515,1930,515,1010)
  else:time.sleep(.4)
 raise RuntimeError('missing '+label+'; last UI '+str([(v.get('text')or v.get('content-desc')) for v in q.iter('node') if v.get('text') or v.get('content-desc')][:25]))
def back():sh('input','keyevent','4');time.sleep(.45)
def menusettings():
 sh('am','start','-S','-W','-n',target)
 _,n=require('我的',6);click(n)
 _,n=require('设置',5);click(n)
 _,n=require('关于应用',4)
def panel():
 _,n=require('阅读增强',9,True);click(n);return require('全屏模式')[0]
def toggle(enable):
 tree=panel(); row=match(tree,'全屏模式')
 yy=xy(row)[1];switches=[n for n in tree.iter('node') if n.get('checkable')=='true']
 assert switches,'switches missing'
 sw=min(switches,key=lambda n:abs(xy(n)[1]-yy)); before=sw.get('checked')=='true'
 if before!=enable:click(sw)
 back()
 return before
def sample(key):
 time.sleep(.8); b=dev('exec-out','screencap','-p',binary=True);(out/(key+'.png')).write_bytes(b)
 im=RawScreenshot(b);w,h=im.size
 pix=[im.getpixel((int(w*f),3)) for f in (.1,.2,.3,.7,.8,.9)]
 bright=sum(min(rgb)>100 for rgb in pix)
 print(key, im.size,pix,'top bright',bright,flush=True)
 return bright,w,h
def rotate(val):
 sh('settings','put','system','accelerometer_rotation','0');sh('settings','put','system','user_rotation',val);time.sleep(1.1)
def restore_setting(name,val):
 if val in ('','null'):sh('settings','delete','system',name)
 else:sh('settings','put','system',name,val)
ovlist=sh('cmd','overlay','list','android');enabled=[v for v in ovlist.splitlines() if v.startswith('[x]') and '.display.cutout.emulation.' in v]
assert ov in ovlist and not enabled,'requires default emulator with no active simulated cutout'
auto=sh('settings','get','system','accelerometer_rotation');rot=sh('settings','get','system','user_rotation');startmode=None;restored=False
try:
 rotate(0);menusettings();startmode=toggle(True)
 sh('cmd','overlay','enable','--user','0',ov);time.sleep(1.4)
 menusettings()
 ptr,_,_=sample('settings-portrait')
 _,heading=require('设置',3);heading_y=xy(heading)[1];print('immersive settings heading center Y',heading_y,flush=True)
 if not args.baseline:assert heading_y<112,'window has not reached cutout area: header still below notch'
 info=sh('dumpsys','window','windows'); (out/'settings-full-windows.txt').write_text('\n'.join(l for l in info.splitlines() if any(x in l for x in ('mFrame=','cutoutMode','mRequestedVisibleTypes','mHasSurface','mViewVisibility='))),'utf-8')
 back();main,_,_=sample('main-portrait')
 _,n=require('设置',3);click(n)
 rotate(1);land,w,h=sample('settings-landscape');assert w>h,'rotation failed'
 # Middle of the physical cutout is unwritable; check corners outside it and left/right too.
 im=RawScreenshot((out/'settings-landscape.png').read_bytes())
 sides=[im.getpixel((x,int(h*.19))) for x in (3,w-4)];print('landscape exterior side samples',sides,flush=True)
 rotate(0);toggle(False);restored=startmode is False; _,n=require('设置',3)
 dd=sh('dumpsys','window','windows')
 print('ordinary native settings title bounds:',n.get('bounds'),flush=True)
 if not args.baseline:
  assert ptr>=5 and main>=5 and land>=5 and all(min(rgb)>100 for rgb in sides),'app lacks paint at screen edge'
  assert xy(n)[1] > heading_y+40,'normal statusbar top inset missing'
finally:
 try:
  sh('cmd','overlay','disable','--user','0',ov);rotate(0)
  if startmode is not None and not restored:
   # Settings may be on either screen after recreation. Re-enter from actual app navigation.
   menusettings();toggle(startmode);back()
 finally:
  restore_setting('user_rotation',rot);restore_setting('accelerometer_rotation',auto)
